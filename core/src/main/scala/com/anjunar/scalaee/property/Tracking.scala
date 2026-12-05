package com.anjunar.scalaee.property

import scala.annotation.implicitNotFound
import scala.collection.mutable

import com.anjunar.scalaee.property.internal.{DerivedNode, Node}

/** Evidence of a tracked evaluation (5.4). Only `computed` creates one; it is closed when the evaluation ends. */
@implicitNotFound("A tracked read `p()` is only possible inside `computed { ... }`; use `p.get` for an untracked read.")
sealed trait Tracking

/** A derived, read-only value (9.3). Lazy; cached; cut off when its dependencies did not change. */
def computed[T](body: Tracking ?=> T): ReadOnlyProperty[T] =
  internal.DerivedProperty[T](DerivedNode(body, Equality.natural))

/** A derived value with an equality of its own (9.3), for example `Equality.reference` for a large result. */
def computedWith[T](equality: Equality[T])(body: Tracking ?=> T): ReadOnlyProperty[T] =
  internal.DerivedProperty[T](DerivedNode(body, equality.asInstanceOf[Equality[Any]]))

package internal:

  /** The tracker of one derived node (5.4). One instance per node, open only while the node's body runs: a tracked
    * read through it at any other time is rejected, which catches a tracker that escaped through a lambda, a lazy
    * collection or a stored `summon[Tracking]`. Reused across evaluations, so that an evaluation that reads the same
    * dependencies in the same order allocates nothing (A-P2).
    *
    * The reads are compared in order with the dependency list of the previous evaluation. While they agree, only the
    * versions are recorded. At the first difference the rest of the old list is put aside; every later read is appended,
    * subscribed if it is new and the node is hot, and kept if it was in the old rest. When the evaluation ends, the old
    * dependencies not read again are unsubscribed (5.3: subscribe to new dependencies at the read, unsubscribe from
    * those no longer read).
    */
  final class Tracker private[property] (val owner: DerivedNode) extends Tracking:
    private var open                                = false
    private var cursor                              = 0
    private var slow                                = false
    // Keep the index across evaluations so duplicate reads in the same order need no allocation.
    private var slots: mutable.HashMap[Node, Int]    = null
    private var oldTail: mutable.LinkedHashSet[Node] = null

    private[property] def begin(): Unit =
      open = true
      cursor = 0
      slow = false

    /** Registers a tracked read of `x` and brings `x` up to date. */
    private[property] def read(x: Node): Unit =
      if !open then
        throw PropertyException(
          s"A tracked read of ${x.describe} through a closed tracker: the tracker of ${owner.describe} escaped its evaluation (5.4)"
        )
      val n = owner
      if !slow && cursor < n.depCount && (n.deps(cursor) eq x) then
        val i = cursor
        n.depVersions(i) = -1L
        cursor = i + 1
        x.validate()
        n.depVersions(i) = x.version
      else
        val slot = recordRead(x)
        x.validate()
        if slot >= 0 then n.depVersions(slot) = x.version

    /** Finish updating the index before recursively validating the dependency. */
    private def recordRead(x: Node): Int =
      val previous = if slots == null then -1 else slots.getOrElse(x, -1)
      if previous >= 0 && (slow || previous < cursor) then return -1
      val n = owner
      if !slow then
        if slots == null then slots = mutable.HashMap.empty
        // The dependencies differ from the previous evaluation's: keep the old rest aside until the evaluation ends.
        if cursor < n.depCount then
          val tail = mutable.LinkedHashSet.empty[Node]
          var i    = cursor
          while i < n.depCount do
            val e = n.deps(i)
            tail += e
            slots -= e
            n.deps(i) = null
            i += 1
          oldTail = tail
        n.depCount = cursor
        slow = true
      val kept = oldTail != null && oldTail.remove(x)
      n.appendDependency(x)
      val slot = n.depCount - 1
      slots(x) = slot
      if n.hot && !kept then x.addDependent(n)
      slot

    /** Closes the tracker and unsubscribes from the dependencies the evaluation did not read again. */
    private[property] def end(): Unit =
      open = false
      val n = owner
      if slow then
        val tail = oldTail
        oldTail = null
        slow = false
        if tail != null && tail.nonEmpty && n.hot then Node.detachDependencies(n, tail)
      else if cursor < n.depCount then
        val from  = cursor
        val until = n.depCount
        n.depCount = from
        if n.hot then Node.detachDependencies(n, Iterator.range(from, until).map(i => n.deps(i)))
        var i = from
        while i < until do
          val e = n.deps(i)
          n.deps(i) = null
          slots -= e
          i += 1

  object Tracker:
    /** The tracked read `p()` (5.4): registers the dependency and validates it. */
    def read(tracking: Tracking, x: Node): Unit = tracking.asInstanceOf[Tracker].read(x)
