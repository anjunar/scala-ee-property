package com.anjunar.scalaee.property.internal

import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*

/** Fatal throwables (8.7): `VirtualMachineError` and `LinkageError`, nothing else. Every other throwable, also an
  * `InterruptedException` or a control-flow throwable, is collected.
  */
object Fatal:
  def apply(t: Throwable): Boolean = t.isInstanceOf[VirtualMachineError] || t.isInstanceOf[LinkageError]

/** The propagation context of one thread (5.2, ADR-P09): empty whenever no write, batch or drain is running (L-P1).
  * Not API; public only because the inline `Property.batch` expands into the caller's code. The members that expansion
  * calls, `Context.current`, `enterBatch`, `exitBatch` and `failedInBatch`, are therefore binary API of every compiled
  * caller: their signatures stay as they are within a major version, and `apiCheck` checks them (api-check/exclusions.txt;
  * phase 5 review, F1).
  */
final class Context:
  /** Explicit batches and the implicit batch of every write that reaches the context (5.5). */
  var batchDepth: Int      = 0
  var delivering: Boolean  = false
  var evaluationDepth: Int = 0
  var drainId: Long        = 0L
  /** Advances when deliveries are left pending after a fatal error or propagation limit (8.6, 8.7). */
  private[internal] var recoveryEpoch: Long = 0L
  /** Repeat deliveries made in the running drain (8.6). */
  var repeats: Int         = 0

  private val sources = NodeQueue()
  private val derived = NodeQueue()

  private val failures                     = ArrayBuffer.empty[Throwable]
  private var setAside: ArrayBuffer[Node] = null
  private var stopped: ArrayBuffer[Node]  = null

  /** Whether the context is empty, as it must be between operations (5.2, L-P1). */
  def isIdle: Boolean =
    batchDepth == 0 && !delivering && evaluationDepth == 0 && sources.isEmpty && derived.isEmpty && failures.isEmpty &&
      setAside == null && stopped == null

  def enqueueSource(n: Node): Unit =
    if !n.inQueue then
      n.inQueue = true
      sources.add(n)

  def enqueueDerived(n: Node): Unit =
    if !n.inQueue then
      n.inQueue = true
      derived.add(n)

  // ------------------------------------------------------------------------------------------------------------------
  // Batches: explicit ones and the implicit batch of a write, an observe, a binding (5.5, 11.2)

  /** Opens a batch; true if it is the outermost one, which drains when it ends. */
  def enterBatch(): Boolean =
    val outermost = batchDepth == 0 && !delivering
    batchDepth += 1
    outermost

  def exitBatch(outermost: Boolean): Unit =
    batchDepth -= 1
    if outermost then drain()

  /** The body of a batch (or a write's implicit batch) threw `t` (8.7, 11.5). A fatal error resets the context without a
    * drain; otherwise the outermost batch still drains and throws with `t` first.
    */
  def failedInBatch(outermost: Boolean, t: Throwable): Nothing =
    batchDepth -= 1
    if Fatal(t) then
      if outermost then reset()
      throw t
    if outermost then
      failures.filterInPlace(_ ne t)
      failures.prepend(t)
      bodyFirst = true
      drain()
    throw t

  /** Rejects a write inside a derived value's body before anything is stored (5.4). */
  def checkWritable(what: Node): Unit =
    if evaluationDepth > 0 then
      throw PropertyException(s"A write to ${what.describe} inside the body of a computed value is not supported (5.4)")

  // ------------------------------------------------------------------------------------------------------------------
  // Failures (8.7)

  /** Collects a non-fatal throwable once (by identity); a fatal one is thrown. */
  def collect(t: Throwable): Unit =
    if Fatal(t) then throw t
    var i = 0
    while i < failures.length do
      if failures(i) eq t then return
      i += 1
    failures += t

  def collectListenerFailure(t: Throwable): Unit = collect(t)

  // ------------------------------------------------------------------------------------------------------------------
  // The drain (5.6)

  def drain(): Unit =
    if sources.isEmpty && derived.isEmpty && failures.isEmpty then return
    delivering = true
    drainId += 1
    repeats = 0
    try
      var running = true
      while running do
        var n = sources.poll()
        if n == null then n = derived.poll()
        if n == null then running = false
        else if (n.stampContext eq this) && n.stampDrain == drainId then
          // A repeat delivery of n in this drain (8.6).
          if n.deliveries >= Context.MaxDeliveriesPerObservable then
            n.inQueue = false // set aside: hasRecord stays, delivered with the next change that reaches it
            if !((n.limitContext eq this) && n.limitDrain == drainId) then
              n.limitContext = this
              n.limitDrain = drainId
              if setAside == null then setAside = ArrayBuffer.empty
              setAside += n
          else if repeats >= Context.MaxRepeatsPerDrain then
            n.inQueue = false
            n.hasRecord = true
            if stopped == null then stopped = ArrayBuffer.empty
            stopped += n
            running = false
          else
            repeats += 1
            n.deliveries += 1
            deliverOne(n)
        else
          n.stampContext = this
          n.stampDrain = drainId
          n.deliveries = 1
          deliverOne(n)
      sources.clear(stopped)
      derived.clear(stopped)
    catch
      case t: Throwable =>
        // A fatal error can also interrupt bookkeeping. Discard queue entries without formatting them (8.7).
        reset()
        throw t
    finally delivering = false
    throwCollected()

  private def deliverOne(n: Node): Unit =
    try n.deliver(this)
    catch
      case t: Throwable =>
        if Fatal(t) && n.records != null then n.hasRecord = true
        collect(t)

  /** Resets the context after a fatal error (8.7): queued nodes keep their records, nothing is delivered. */
  def reset(): Unit =
    recoveryEpoch += 1
    bodyFirst = false
    sources.clear(null)
    derived.clear(null)
    failures.clear()
    setAside = null
    stopped = null
    delivering = false

  /** Throws the collected failures and limits when a drain ends (8.6, 8.7). */
  private def throwCollected(): Unit =
    if failures.isEmpty && setAside == null && stopped == null then return
    val all = ArrayBuffer.empty[Throwable]
    all ++= failures
    val aside = setAside
    val pending = stopped
    val limitIndex = if all.nonEmpty && bodyFirst then 1 else 0
    failures.clear()
    setAside = null
    stopped = null
    bodyFirst = false
    if aside != null || pending != null then
      recoveryEpoch += 1
      val parts = ArrayBuffer.empty[String]
      if aside != null then
        val names = aside.iterator.map(describeLimit(_, all)).mkString(", ")
        parts += s"delivered ${Context.MaxDeliveriesPerObservable} times in one drain and set aside: $names"
      if pending != null then
        val names = pending.iterator.map(describeLimit(_, all)).mkString(", ")
        parts += s"the drain stopped after ${Context.MaxRepeatsPerDrain} repeat deliveries; still queued: $names"
      val limit = PropagationLimitException(s"Propagation limit (8.6): ${parts.mkString("; ")}")
      // The batch body's throwable, if any, stays first; the limit carries the listener failures (8.6).
      all.insert(limitIndex, limit)
    throw Context.carrier(all)

  /** Format stored values only after releasing the queues and detaching the drain's failure state. */
  private def describeLimit(n: Node, all: ArrayBuffer[Throwable]): String =
    try n.describe
    catch
      case t: Throwable if !Fatal(t) =>
        if !all.exists(_ eq t) then all += t
        n match
          case _: ScalarNode  => "Property(<description failed>)"
          case _: DerivedNode => "computed(<description failed>)"
          case _              => "Observable(<description failed>)"

  /** Whether the first collected throwable is a batch body's (prepended by `failedInBatch`). */
  private var bodyFirst = false

object Context:
  final val MaxDeliveriesPerObservable = 100
  final val MaxRepeatsPerDrain         = 100000

  private val local: ThreadLocal[Context] = new ThreadLocal[Context]:
    override def initialValue(): Context = new Context

  /** The context of the current thread (5.2). */
  def current: Context = local.get()

  /** The first throwable that accepts suppressed exceptions carries the others (8.7). A throwable constructed with
    * suppression disabled (a `boundary.Break`) is never the carrier while another one can carry the rest.
    */
  def carrier(all: collection.Seq[Throwable]): Throwable =
    if all.size == 1 then return all.head
    var i = 0
    while i < all.size do
      val c      = all(i)
      val others = all.filterNot(_ eq c)
      val before = c.getSuppressed.length
      c.addSuppressed(others.head)
      if c.getSuppressed.length > before then
        others.tail.foreach(c.addSuppressed)
        return c
      i += 1
    all.head

/** A first-in-first-out queue of nodes without allocation in the steady state (5.2). Each entry carries the node's
  * queue sequence number at the time it was added, so that an entry left behind when the node became cold, or was
  * queued again, is skipped (5.3, 5.6).
  */
final class NodeQueue:
  private var nodes = new Array[Node](16)
  private var seqs  = new Array[Int](16)
  private var head  = 0
  private var size  = 0

  def isEmpty: Boolean = size == 0

  def add(n: Node): Unit =
    if size == nodes.length then grow()
    n.queueSeq += 1
    val i = (head + size) & (nodes.length - 1)
    nodes(i) = n
    seqs(i) = n.queueSeq
    size += 1

  /** The next live entry, or null. */
  def poll(): Node =
    while size > 0 do
      val n = nodes(head)
      val s = seqs(head)
      nodes(head) = null
      head = (head + 1) & (nodes.length - 1)
      size -= 1
      if n.inQueue && n.queueSeq == s then return n
    null

  /** Empties the queue; every live entry leaves it (`inQueue := false`) and keeps its record (5.6). */
  def clear(pending: ArrayBuffer[Node]): Unit =
    while size > 0 do
      val n = nodes(head)
      val s = seqs(head)
      nodes(head) = null
      head = (head + 1) & (nodes.length - 1)
      size -= 1
      if n.inQueue && n.queueSeq == s then
        n.inQueue = false
        if pending != null then pending += n
    head = 0

  private def grow(): Unit =
    val capacity = nodes.length * 2
    val ns       = new Array[Node](capacity)
    val ss       = new Array[Int](capacity)
    var i        = 0
    while i < size do
      val j = (head + i) & (nodes.length - 1)
      ns(i) = nodes(j)
      ss(i) = seqs(j)
      i += 1
    nodes = ns
    seqs = ss
    head = 0
