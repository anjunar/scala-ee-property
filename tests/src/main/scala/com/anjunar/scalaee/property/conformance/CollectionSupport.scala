package com.anjunar.scalaee.property.conformance

import scala.collection.immutable.VectorMap

import com.anjunar.scalaee.property.*

/** Mirrors updated only from delivered changes (7.3, 7.5, 7.6, 22.3). Each `apply` checks that the change is
  * applicable to the mirror and returns the new mirror, or the reason it is not applicable.
  */
object Mirrors:
  private def same(a: Any, b: Any): Boolean = Equality.natural.equal(a, b) || Fmt(a) == Fmt(b)

  private def sameSeq(a: collection.Seq[Any], b: collection.Seq[Any]): Boolean =
    a.length == b.length && a.indices.forall(i => same(a(i), b(i)))

  /** Applies the steps in order; each step's indices refer to the list as left by the step before (7.3). */
  def list(mirror: Vector[Any], steps: collection.Seq[ListStep[Any]]): Either[String, Vector[Any]] =
    var m = mirror
    val it = steps.iterator
    while it.hasNext do
      it.next() match
        case s @ ListStep.Inserted(i, es) =>
          if i < 0 || i > m.length || es.isEmpty then return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          m = m.patch(i, es, 0)
        case s @ ListStep.Removed(i, es) =>
          if i < 0 || es.isEmpty || i + es.length > m.length || !sameSeq(m.slice(i, i + es.length), es) then
            return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          m = m.patch(i, Nil, es.length)
        case s @ ListStep.Replaced(i, os, ns) =>
          if i < 0 || os.isEmpty || os.length != ns.length || i + os.length > m.length || !sameSeq(m.slice(i, i + os.length), os) then
            return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          m = m.patch(i, ns, os.length)
        case s @ ListStep.Moved(f, t) =>
          if f < 0 || f >= m.length || t < 0 || t >= m.length || f == t then return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          val e = m(f)
          m = m.patch(f, Nil, 1).patch(t, Seq(e), 0)
        case s @ ListStep.Permuted(f, p) =>
          if f < 0 || f + p.length > m.length || p.sorted != p.indices then return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          val out = m.toArray
          p.indices.foreach(i => out(f + p(i)) = m(f + i))
          m = out.toVector
    Right(m)

  /** Applies `removed` before `added`; a removed element must be present, an added one absent, and no element is both
    * (the change is net, 7.5).
    */
  def set(mirror: Vector[Any], change: SetChange[Any]): Either[String, Vector[Any]] =
    if change.added.isEmpty && change.removed.isEmpty then return Left("an empty set change was delivered")
    if change.added.exists(a => change.removed.exists(_ == a)) then return Left(s"not net: ${Fmt(change)}")
    var m  = mirror
    val rs = change.removed.iterator
    while rs.hasNext do
      val r = rs.next()
      if !m.exists(_ == r) then return Left(s"removed ${Fmt(r)} absent from ${Fmt(m)}")
      m = m.filterNot(_ == r)
    val as = change.added.iterator
    while as.hasNext do
      val a = as.next()
      if m.exists(_ == a) then return Left(s"added ${Fmt(a)} already in ${Fmt(m)}")
      m = m :+ a
    Right(m)

  /** Applies the steps per key: `Added` needs the key absent, `Removed` and `Replaced` the key with the old value; each
    * key occurs once (the change is net, 7.6).
    */
  def map(mirror: VectorMap[Any, Any], change: MapChange[Any, Any]): Either[String, VectorMap[Any, Any]] =
    if change.steps.isEmpty then return Left("an empty map change was delivered")
    val keys = change.steps.map {
      case MapStep.Added(k, _)       => k
      case MapStep.Removed(k, _)     => k
      case MapStep.Replaced(k, _, _) => k
    }
    if keys.distinct.length != keys.length then return Left(s"not net: ${Fmt(change)}")
    var m     = mirror
    val steps = change.steps.iterator
    while steps.hasNext do
      steps.next() match
        case s @ MapStep.Added(k, v) =>
          if m.contains(k) then return Left(s"inapplicable ${Fmt(s)}: key present in ${Fmt(m)}")
          m = m.updated(k, v)
        case s @ MapStep.Removed(k, o) =>
          if !m.get(k).exists(same(_, o)) then return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          m = m.removed(k)
        case s @ MapStep.Replaced(k, o, v) =>
          if !m.get(k).exists(same(_, o)) then return Left(s"inapplicable ${Fmt(s)} to ${Fmt(m)}")
          m = m.updated(k, v)
    Right(m)

  def sameSet(a: collection.Seq[Any], b: collection.Seq[Any]): Boolean =
    a.length == b.length && a.forall(x => b.exists(_ == x))

  def sameMap(a: collection.Map[Any, Any], b: collection.Map[Any, Any]): Boolean =
    a.size == b.size && a.forall((k, v) => b.get(k).exists(same(_, v)))

/** Captures the state of a collection when each of its deliveries begins (22.3): an invalidation listener registered
  * before every other listener runs first in every delivery, before any listener of that delivery could change the
  * collection.
  */
final class Probe[S](read: () => S, observable: Observable):
  var start: S = read()
  val subscription: Subscription = observable.onInvalidate(() => start = read())

/** A list listener that keeps a mirror, checks the invariant of 7.3 at every event (the mirror after the steps equals
  * the list when the delivery began) and G2 on request.
  */
final class ListWatch[T](val name: String, list: ReadOnlyListProperty[T], probe: Probe[Vector[Any]], quiet: Boolean = false)(
    using log: Log
):
  var mirror: Vector[Any] = list.snapshot
  var events: Int         = 0
  val subscription: Subscription = list.onChange { c =>
    events += 1
    Mirrors.list(mirror, c.steps) match
      case Left(reason) => log(s"$name ${Fmt(c)} FAIL $reason")
      case Right(next) =>
        val ok = next == probe.start
        if !ok then log(s"$name ${Fmt(c)} -> ${Fmt(next)} FAIL-invariant delivery began with ${Fmt(probe.start)}")
        else if !quiet then log(s"$name ${Fmt(c)} -> ${Fmt(next)}")
        mirror = next
  }

  def g2(): Unit =
    if mirror == list.snapshot then log(s"$name G2 ok: mirror ${Fmt(mirror)}")
    else log(s"FAIL $name G2: mirror ${Fmt(mirror)}, list ${Fmt(list.snapshot)}")

  def skipped(): Unit = mirror = list.snapshot

/** A set listener with a mirror (7.5); the mirror is compared as a set. */
final class SetWatch[T](val name: String, set: ReadOnlySetProperty[T], probe: Probe[Vector[Any]])(using log: Log):
  var mirror: Vector[Any] = set.snapshot
  val subscription: Subscription = set.onChange { c =>
    Mirrors.set(mirror, c.asInstanceOf[SetChange[Any]]) match
      case Left(reason) => log(s"$name ${Fmt(c)} FAIL $reason")
      case Right(next) =>
        val ok = Mirrors.sameSet(next, probe.start)
        log(s"$name ${Fmt(c)}${if ok then "" else s" FAIL-invariant delivery began with ${Fmt(probe.start)}, mirror ${Fmt(next)}"}")
        mirror = next
  }

  def g2(): Unit =
    if Mirrors.sameSet(mirror, set.snapshot) then log(s"$name G2 ok")
    else log(s"FAIL $name G2: mirror ${Fmt(mirror)}, set ${Fmt(set.snapshot)}")

  def skipped(): Unit = mirror = set.snapshot

/** A map listener with a mirror (7.6). */
final class MapWatch[K, V](val name: String, map: ReadOnlyMapProperty[K, V], probe: Probe[VectorMap[Any, Any]])(using
    log: Log
):
  var mirror: VectorMap[Any, Any] = map.snapshot.asInstanceOf[VectorMap[Any, Any]]
  val subscription: Subscription = map.onChange { c =>
    Mirrors.map(mirror, c.asInstanceOf[MapChange[Any, Any]]) match
      case Left(reason) => log(s"$name ${Fmt(c)} FAIL $reason")
      case Right(next) =>
        val ok = Mirrors.sameMap(next, probe.start)
        log(s"$name ${Fmt(c)}${if ok then "" else s" FAIL-invariant delivery began with ${Fmt(probe.start)}, mirror ${Fmt(next)}"}")
        mirror = next
  }

  def g2(): Unit =
    if Mirrors.sameMap(mirror, map.snapshot.asInstanceOf[VectorMap[Any, Any]]) then log(s"$name G2 ok")
    else log(s"FAIL $name G2: mirror ${Fmt(mirror)}, map ${Fmt(map.snapshot)}")

  def skipped(): Unit = mirror = map.snapshot.asInstanceOf[VectorMap[Any, Any]]

object Probes:
  def list[T](l: ReadOnlyListProperty[T]): Probe[Vector[Any]]         = Probe(() => l.snapshot, l)
  def set[T](s: ReadOnlySetProperty[T]): Probe[Vector[Any]]           = Probe(() => s.snapshot, s)
  def map[K, V](m: ReadOnlyMapProperty[K, V]): Probe[VectorMap[Any, Any]] =
    Probe(() => m.snapshot.asInstanceOf[VectorMap[Any, Any]], m)

/** An element whose equality is by `id` only, so that equal elements can be different instances (7.2, 7.5). */
final class Item(val id: Int, val tag: String):
  override def equals(o: Any): Boolean = o match
    case i: Item => i.id == id
    case _       => false
  override def hashCode: Int    = id
  override def toString: String = s"Item($id/$tag)"

/** An element equal by `id` whose `##` throws while `Touchy.failing` is set: a fold that hashes it fails (8.7). */
final class Touchy(val id: Int):
  override def equals(o: Any): Boolean = o match
    case t: Touchy => t.id == id
    case _         => false
  override def hashCode: Int    = if Touchy.failing then throw Boom(id) else id
  override def toString: String = s"T$id"

object Touchy:
  var failing: Boolean = false
