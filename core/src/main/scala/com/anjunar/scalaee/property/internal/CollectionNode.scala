package com.anjunar.scalaee.property.internal

import java.util.ConcurrentModificationException

import scala.collection.immutable.ArraySeq
import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*

/** The node of a list, set or map property (5.1, 5.9): always a source. It keeps a modification count for fail-fast
  * iteration (7.2) and, while it has change listeners, a log of its effective operations from which every delivery
  * folds each listener's change, starting at the listener's own baseline, a position in the log (5.6, 8.2).
  *
  * An operation first decides what it changes, running all user code (equality, `==` and `##`, predicates, orderings)
  * before anything is stored; an operation that changes nothing returns without reaching the context, so that it is
  * neither rejected inside a computed body nor delivered (5.4, 5.5). An operation that changes something follows 5.5:
  * the write check and the implicit batch if the node is observed, the store and the log, version, marking, queueing,
  * and the drain when the operation is outermost.
  */
abstract class CollectionNode extends Node:
  /** Effective element changes; iterators and adapters compare it (7.2). */
  var modCount: Int = 0

  /** The log: `entries(i)` is the entry at absolute position `offset + i`. Null while the node has no change listener
    * (5.9); the position stays where it was, so that baselines remain comparable.
    */
  private var entries: ArrayBuffer[AnyRef] = null
  private var offset: Long                 = 0L

  final def derivedMode: Boolean = false

  /** A collection is a source: always valid (5.3). */
  final def validate(): Unit = ()

  /** Not used: collections compare elements in their operations and their folds. */
  final def equalValues(a: Any, b: Any): Boolean = a == b

  /** The position after the last log entry: the end position of a delivery that starts now (5.6). */
  final def logEnd: Long = if entries == null then offset else offset + entries.length

  /** Whether effective operations are logged now: only while change listeners exist (5.9). */
  final def logging: Boolean = changeListeners > 0

  final def log(entry: AnyRef): Unit =
    if entries == null then entries = ArrayBuffer.empty
    entries += entry

  final def entry(position: Long): AnyRef = entries((position - offset).toInt)

  /** Makes room for `n` more log entries. An operation calls it, and builds its entries, before it stores anything, so
    * that nothing allocates between a store and the append of its entry: an `OutOfMemoryError` cannot leave a stored
    * change without its entry (8.7).
    */
  final def reserve(n: Int): Unit =
    if entries == null then entries = ArrayBuffer.empty
    entries.sizeHint(entries.length + n)

  /** The entry or step `make` builds, with its log entry reserved, if the node logs; else null. Called before the store
    * (see `reserve`).
    */
  protected inline def prepared[A <: AnyRef](inline make: A): A =
    if logging then
      val a = make
      reserve(1)
      a
    else null.asInstanceOf[A]

  /** An immutable sequence of one element: an exact-size array, without a builder (B-P6, B-P11). */
  final def one[A](x: A): IndexedSeq[A] =
    val a = new Array[Any](1)
    a(0) = x
    ArraySeq.unsafeWrapArray(a).asInstanceOf[IndexedSeq[A]]

  /** The first `n` elements of `a` as an immutable sequence; `a` itself if it is full (no copy). */
  final def exact[A](a: Array[Any], n: Int): IndexedSeq[A] =
    if n == 0 then Vector.empty
    else
      var b = a
      if n != a.length then
        b = new Array[Any](n)
        System.arraycopy(a, 0, b, 0, n)
      ArraySeq.unsafeWrapArray(b).asInstanceOf[IndexedSeq[A]]

  /** The number of retained log entries; -1 if the node has no log (white-box tests of 5.9). */
  final def retainedLog: Int = if entries == null then -1 else entries.length

  override def resetChangeBaseline(r: Record): Unit = r.baseVersion = logEnd

  override protected def lastChangeListenerClosed(): Unit =
    offset = logEnd
    entries = null

  /** Records one effective element change, for iterators (7.2) and for the commit of the running operation. */
  final def touched(): Unit = modCount += 1

  // ------------------------------------------------------------------------------------------------------------------
  // Loading on access (7.9, XR-O2)

  /** The loader while the collection is not loaded; null once it is loaded, which every collection is when created. */
  private var loader: () => Unit = null
  private var loading: Boolean   = false

  /** The number of elements or entries stored now, without loading. */
  protected def stored: Int

  /** What `describe` says: the size, or that the collection is not loaded. */
  protected final def sizeText: String = if loader == null then s"size $stored" else "not loaded"

  final def isLoaded: Boolean = loader == null

  /** Every read and write of the collection's API calls it first (7.9): a collection that is not loaded calls its
    * loader, which must `fill` it. The loader runs once per access that finds the collection not loaded; while it
    * runs, an access to the collection fails. If it throws, or returns without filling, the collection stays not
    * loaded with the same loader, and the access fails with what it threw, or with a `PropertyException`.
    */
  final def ensureLoaded(): Unit = if loader != null then load()

  private def load(): Unit =
    if loading then throw PropertyException(s"$describe was read or written by its own loader (7.9)")
    val l = loader
    loading = true
    try l()
    finally loading = false
    if loader != null then throw PropertyException(s"the loader of $describe returned without filling it (7.9)")

  /** The tracked read `apply()` (5.4, 7.9). A collection that is not loaded is loaded before the dependency is
    * recorded: in the first evaluation of a hot derived value the collection is then not yet observed by it, and its
    * `fill` is not a write inside a body (5.4). If the load fails, the dependency is recorded all the same, so that the
    * derived value is computed again once the collection is loaded: a cold one because `fill` moves the version, a
    * hot one because `fill` marks it.
    */
  final def trackedRead(tracking: Tracking): Unit =
    if loader != null then
      try load()
      catch
        case t: Throwable =>
          try Tracker.read(tracking, this)
          catch case u: Throwable => if !(u eq t) then t.addSuppressed(u)
          throw t
    Tracker.read(tracking, this)

  /** `unload(loader)` (7.9): only an empty collection, as a freshly hydrated entity's (14.2) or one its owner cleared
    * (a refresh). Listeners and derived values may observe it: to them a collection that is not loaded is empty until
    * `fill` reports what it stores. Its version moves, so that a cold derived value that read it while it was empty
    * reads it again, and loads it (5.3).
    */
  final def unload(l: () => Unit): Unit =
    if l == null then throw NullPointerException("loader")
    if loading then throw PropertyException(s"$describe is being loaded; it cannot be unloaded now (7.9)")
    if loader == null then
      if stored != 0 then
        throw PropertyException(s"$describe is not empty: only an empty collection can be unloaded (7.9)")
      version += 1
    loader = l

  /** Checks that `fill` may store: the collection is not loaded (7.9). */
  protected final def checkFillable(): Unit =
    if loader == null then
      throw PropertyException(s"$describe is loaded: only a collection that is not loaded can be filled (7.9)")

  /** `fill` (7.9): the collection is loaded from now on, and `store` stores what the node's `fill` decided, before
    * this, to store into the empty collection, as an operation does (5.5). It is an ordinary write: while nobody
    * observes the collection it reaches nothing and notifies nobody, as hydration (14.2); else it is logged, delivered
    * and marks the derived values, and inside a derived value's body it fails as every such write (5.4). A fill that
    * stores nothing is a change all the same, from not loaded to loaded: the version moves, invalidation listeners and
    * derived values learn of it, a change listener receives nothing. If it fails before it stored anything, the
    * collection is not loaded again, with the same loader.
    */
  protected inline def filling(inline store: Unit): Unit =
    if (records != null || dependentCount > 0) && Context.current.evaluationDepth > 0 then
      throw PropertyException(
        s"$describe is observed and cannot be filled inside the body of a computed value: the fill is a write (5.4, 7.9)"
      )
    val l      = loader
    val before = modCount
    loader = null
    try
      mutation {
        store
        if modCount == before then touched()
      }
    catch
      case t: Throwable =>
        if modCount == before then loader = l
        throw t

  /** An operation that changes something (5.5 steps 3 to 8). `apply` stores, logs while `logging`, and calls `touched()`
    * for each element it changes. What `apply` stored before a failure is a change too: it is committed and delivered,
    * nothing is undone (8.7, 11.6). The commit runs inside the `try`, as a scalar write's store and marking do, so that
    * every throwable, also one from marking (a stack overflow on a deep chain), reaches `failedInBatch` and a fatal one
    * resets the context; a commit that was entered is not repeated.
    */
  protected inline def mutation(inline apply: Unit): Unit = operation(apply, (), false)

  /** An operation that reports to the containment hook (7.10): `report` calls it with what `apply` changed, after the
    * commit, so that the hook reads the new content and version; only if there is a hook and `apply` changed
    * something. `fill` uses `mutation`: it reports nothing, and a hook does not make it observed (7.9).
    */
  protected inline def reported(inline apply: Unit, inline report: Unit): Unit = operation(apply, report, true)

  /** `mutation` and `reported`. A holder with a hook enters the context for a reported operation as an observed one
    * does (5.5 step 3), so that the hook's writes join the operation's implicit batch and the write check of 5.4
    * applies (7.10).
    */
  protected inline def operation(inline apply: Unit, inline report: Unit, inline hooked: Boolean): Unit =
    var ctx: Context = null
    var outermost    = false
    if records != null || dependentCount > 0 || (hooked && hook != null) then
      ctx = Context.current
      ctx.checkWritable(this)
      outermost = ctx.enterBatch()
    val before    = modCount
    var committed = false
    try
      apply
      if modCount != before then
        committed = true
        commit(ctx)
        if hooked && hook != null then report
    catch
      case t: Throwable =>
        var thrown = t
        if !committed && modCount != before then
          committed = true
          try commit(ctx)
          catch
            case u: Throwable =>
              if Fatal(u) && !Fatal(t) then
                u.addSuppressed(t)
                thrown = u
              else if !(u eq t) then t.addSuppressed(u)
        if ctx == null then throw thrown else ctx.failedInBatch(outermost, thrown)
    if ctx != null then ctx.exitBatch(outermost)

  // ------------------------------------------------------------------------------------------------------------------
  // The containment hook (7.10, 1.1)

  /** The hook, or null; set once. */
  var hook: Containment[Any] = null

  final def containment(h: Containment[Any]): Unit =
    if h == null then throw NullPointerException("hook")
    if hook != null then throw PropertyException(s"$describe has a containment hook already (7.10)")
    hook = h

  final def reportLeft(es: collection.IndexedSeq[Any]): Unit =
    val h = hook
    var i = 0
    while i < es.length do
      h.left(es(i))
      i += 1

  final def reportEntered(es: collection.IndexedSeq[Any]): Unit =
    val h = hook
    var i = 0
    while i < es.length do
      h.entered(es(i))
      i += 1

  /** 5.5 steps 4 to 6 for one operation: version and invalidation count, queueing, marking. */
  final def commit(ctx: Context): Unit =
    version += 1
    invalidations += 1
    if ctx != null then
      if records != null then
        hasRecord = true
        ctx.enqueueSource(this)
      Node.mark(this, ctx)

  /** The change from log position `from` to `until` (exclusive), or null if it is empty (7.3, 7.5, 7.6). */
  protected def fold(from: Long, until: Long, ctx: Context): AnyRef

  /** 5.6 for a collection: each change listener receives the change folded from its own baseline to the delivery's end
    * position, the log position when the delivery began; consecutive listeners with the same baseline share one folded
    * change (5.9). A listener's baseline moves to the end position when its callback was entered or its change is empty.
    * A fold that fails (an element's `==` or `##` that throws) is collected (8.7) and moves nothing: the listener keeps
    * its baseline and the node its record, so that the next change that reaches the node delivers from there (G1).
    * Afterwards the log entries below the smallest baseline of the open change listeners are dropped.
    */
  override final def deliver(ctx: Context): Unit =
    inQueue = false
    hasRecord = false
    val rs = records
    if rs != null then
      val endInvalidations    = invalidations
      val endPosition         = logEnd
      var sharedFrom          = -1L
      var shared: AnyRef      = null
      var retained            = false
      var i                   = 0
      while i < rs.length do
        val r = rs(i)
        if !r.closed then
          if r.kind == Record.Invalidate then
            if endInvalidations > r.baseVersion then
              try r.listener.asInstanceOf[() => Unit]()
              catch case t: Throwable => ctx.collectListenerFailure(t)
              finally if r.baseVersion < endInvalidations then r.baseVersion = endInvalidations
          else if endPosition > r.baseVersion then
            val from           = r.baseVersion
            var change: AnyRef = null
            var folded         = true
            if from == sharedFrom then change = shared
            else
              try
                change = fold(from, endPosition, ctx)
                sharedFrom = from
                shared = change
              catch
                case t: Throwable =>
                  folded = false
                  ctx.collectListenerFailure(t) // a fatal error is rethrown by collect, with the baseline kept
            if folded then
              try if change != null then r.listener.asInstanceOf[Any => Unit](change)
              catch case t: Throwable => ctx.collectListenerFailure(t)
              finally if r.baseVersion < endPosition then r.baseVersion = endPosition
            else retained = true
        i += 1
      if retained then hasRecord = true
      trim()

  /** Drops the log entries no open change listener needs any more (5.6). */
  private def trim(): Unit =
    if entries != null then
      var min = logEnd
      val rs  = records
      if rs != null then
        var i = 0
        while i < rs.length do
          val r = rs(i)
          if !r.closed && r.kind != Record.Invalidate && r.baseVersion < min then min = r.baseVersion
          i += 1
      val drop = (min - offset).toInt
      if drop > 0 then
        if drop == entries.length then entries.clear() else entries.remove(0, drop)
        offset = min

  final def concurrentModification(): Nothing =
    throw ConcurrentModificationException(s"$describe changed while it was iterated or while user code inspected it (7.2)")

/** An iterator that fails fast when its collection changes (7.2). It has no mutation method. */
final class FailFastIterator[A](node: CollectionNode, underlying: Iterator[A]) extends collection.AbstractIterator[A]:
  private val expected = node.modCount

  def hasNext: Boolean =
    if node.modCount != expected then node.concurrentModification()
    underlying.hasNext

  def next(): A =
    if node.modCount != expected then node.concurrentModification()
    underlying.next()

/** Sorting helper: a stable merge sort of positions by an ordering of the elements (7.3, `sortInPlace`). */
object StableOrder:
  /** The old positions in sorted order: `result(j)` is the position before the sort of the element at `j` after it. */
  def apply(elements: ArrayBuffer[Any], ord: Ordering[Any]): Array[Int] =
    val n     = elements.length
    var src   = Array.tabulate(n)(identity)
    var dst   = new Array[Int](n)
    var width = 1
    while width < n do
      var lo = 0
      while lo < n do
        val mid = math.min(lo + width, n)
        val hi  = math.min(lo + 2 * width, n)
        var i   = lo
        var j   = mid
        var k   = lo
        while k < hi do
          // Stable: take from the left run while its element is not greater.
          if i < mid && (j >= hi || ord.compare(elements(src(i)), elements(src(j))) <= 0) then
            dst(k) = src(i)
            i += 1
          else
            dst(k) = src(j)
            j += 1
          k += 1
        lo += 2 * width
      val t = src
      src = dst
      dst = t
      width *= 2
    src
