package com.anjunar.scalaee.property.internal

import scala.collection.mutable

import com.anjunar.scalaee.property.*

/** The state behind one observable for its whole life (5.1). Not API.
  *
  * A node is in source mode (a `Property` that is not bound) or in derived mode (a computed value, a `map`, a bound
  * `Property`). Derived-mode nodes have dependencies with the versions they saw, and are hot while observed (a listener
  * record or a hot dependent) and cold otherwise (5.3).
  */
abstract class Node:
  // --- listeners: a copy-on-write array of records, null while there is none (5.1, 10.3)
  var records: Array[Record] = null
  var changeListeners: Int   = 0

  // --- hot derived nodes that subscribed to this node, in subscription order (5.1)
  var dependents: Array[Node] = null
  var dependentCount: Int     = 0

  // --- derived mode: the dependencies read by the last evaluation, with the versions seen (5.3)
  var deps: Array[Node]         = null
  var depVersions: Array[Long]  = null
  var depCount: Int             = 0

  /** Increases with every effective mutation of a source and every evaluation with an unequal result (5.1). */
  var version: Long = 0L

  /** Transitions that invalidation listeners count: every effective write of a source, every valid-to-invalid
    * transition of a derived value (8.1).
    */
  var invalidations: Long = 0L

  /** The stored value of a source; the last good value of a derived value (5.3). */
  var value: Any = null

  /** The cached failure of a derived value, null for a value (5.3). Stamped with the drain that delivers it (8.7). */
  var failure: Throwable        = null
  var failureContext: Context   = null
  var failureDrain: Long        = 0L

  // --- queue state (5.1, 5.6)
  var inQueue: Boolean   = false
  var hasRecord: Boolean = false
  var queueSeq: Int      = 0
  var stampContext: Context = null
  var stampDrain: Long      = 0L
  var deliveries: Int       = 0
  var limitContext: Context = null
  var limitDrain: Long      = 0L
  private var markContext: Context = null
  private var markEpoch: Long      = 0L

  // --- derived mode flags (5.1, 5.3)
  var valid: Boolean      = false
  var hot: Boolean        = false
  var inProgress: Boolean = false

  /** Whether the node is a derived value now (a bound `Property` is; an unbound one is not). */
  def derivedMode: Boolean

  /** Brings a derived-mode node up to date (5.3); nothing for a source. Failures are results and are not thrown; only a
    * cycle at this node throws `CycleException`.
    */
  def validate(): Unit

  def equalValues(a: Any, b: Any): Boolean

  /** The observable's `toString` (5.9): never evaluates. */
  def describe: String

  /** The value, or the cached failure rethrown. */
  final def result: Any =
    val f = failure
    if f != null then throw f
    value

  // ------------------------------------------------------------------------------------------------------------------
  // Dependencies and dependents

  final def appendDependency(x: Node): Unit =
    if deps == null then
      deps = new Array[Node](4)
      depVersions = new Array[Long](4)
    else if depCount == deps.length then
      val grownDeps     = new Array[Node](depCount * 2)
      val grownVersions = new Array[Long](depCount * 2)
      System.arraycopy(deps, 0, grownDeps, 0, depCount)
      System.arraycopy(depVersions, 0, grownVersions, 0, depCount)
      deps = grownDeps
      depVersions = grownVersions
    deps(depCount) = x
    depVersions(depCount) = -1L
    depCount += 1

  final def addDependent(d: Node): Unit =
    if dependents == null then dependents = new Array[Node](4)
    else if dependentCount == dependents.length then
      val grown = new Array[Node](dependentCount * 2)
      System.arraycopy(dependents, 0, grown, 0, dependentCount)
      dependents = grown
    dependents(dependentCount) = d
    dependentCount += 1
    if derivedMode && !hot then becomeHot()

  final def removeDependent(d: Node): Unit =
    if unlinkDependent(d) then coolIfUnobserved()

  private def unlinkDependent(d: Node): Boolean =
    val ds = dependents
    var i  = 0
    while i < dependentCount && !(ds(i) eq d) do i += 1
    if i < dependentCount then
      System.arraycopy(ds, i + 1, ds, i, dependentCount - i - 1)
      dependentCount -= 1
      ds(dependentCount) = null
      true
    else false

  private def canBecomeCold: Boolean = derivedMode && hot && records == null

  private def coolIfUnobserved(): Unit =
    if canBecomeCold then
      val cooling = Node.Cooling()
      cooling.consider(this)
      cooling.finish()

  /** Something observes this node now: subscribe to the recorded dependencies (5.3). The next validation makes it
    * valid.
    */
  final def becomeHot(): Unit =
    hot = true
    valid = false
    var i = 0
    while i < depCount do
      deps(i).addDependent(this)
      i += 1

  // ------------------------------------------------------------------------------------------------------------------
  // Listener records (8.8, 10.2, 10.3)

  final def addRecord(r: Record): Unit =
    val rs = records
    if rs == null then records = Array(r)
    else
      val grown = new Array[Record](rs.length + 1)
      System.arraycopy(rs, 0, grown, 0, rs.length)
      grown(rs.length) = r
      records = grown
    if r.kind != Record.Invalidate then changeListeners += 1
    if derivedMode && !hot then becomeHot()

  final def removeRecord(r: Record): Unit =
    val rs = records
    if rs != null then
      var i = 0
      while i < rs.length && !(rs(i) eq r) do i += 1
      if i < rs.length then
        if rs.length == 1 then records = null
        else
          val shrunk = new Array[Record](rs.length - 1)
          System.arraycopy(rs, 0, shrunk, 0, i)
          System.arraycopy(rs, i + 1, shrunk, i, rs.length - i - 1)
          records = shrunk
        if r.kind != Record.Invalidate then
          changeListeners -= 1
          if changeListeners == 0 then lastChangeListenerClosed()
        coolIfUnobserved()

  /** A change listener's baseline at registration and at `skipPending()` (8.8, 10.4): for a scalar or derived value the
    * version and the value it saw; a collection overrides it with its log position (5.1).
    */
  def resetChangeBaseline(r: Record): Unit =
    r.baseVersion = version
    r.baseValue = value

  /** The last change listener closed. A collection drops its log, which exists only while it has change listeners
    * (5.9).
    */
  protected def lastChangeListenerClosed(): Unit = ()

  /** Registers a listener with its baseline at the current position, validating a derived value first (5.3, 8.8). A
    * change listener on a derived value whose validation fails is not registered: the failure is thrown.
    */
  final def register(kind: Int, listener: AnyRef): Record =
    val r = Record(this, kind, listener)
    addRecord(r)
    if derivedMode then
      try validate()
      catch
        case t: Throwable =>
          removeRecord(r)
          throw t
      if failure != null && kind != Record.Invalidate then
        removeRecord(r)
        throw failure
    r.resetBaseline()
    r

  /** `observe` (10.2): register with the current value as the baseline, then call the listener with it as a delivery.
    */
  final def observe(listener: AnyRef): Subscription =
    val r         = register(Record.Observe, listener)
    val ctx       = Context.current
    val outermost = ctx.enterBatch()
    try listener.asInstanceOf[Any => Unit](r.baseValue)
    catch
      case t: Throwable =>
        r.close()
        ctx.failedInBatch(outermost, t)
    try ctx.exitBatch(outermost)
    catch
      case t: Throwable =>
        r.close()
        throw t
    r

  /** `skipPending()` (10.4): move the record's baseline to the current position, validating a derived value first. */
  final def skip(r: Record): Unit =
    if derivedMode then validate()
    r.resetBaseline()

  // ------------------------------------------------------------------------------------------------------------------
  // Delivery (5.6)

  /** One delivery of this node (5.6). A collection overrides it with the fold of its log (5.9). */
  def deliver(ctx: Context): Unit =
    inQueue = false
    hasRecord = false
    if derivedMode && changeListeners > 0 then
      validate()
      val f = failure
      if f != null && (failureContext eq ctx) && failureDrain == ctx.drainId then ctx.collect(f)
    val rs = records
    if rs != null then
      val endVersion       = version
      val endInvalidations = invalidations
      val endValue         = value
      val failed           = derivedMode && failure != null
      var i                = 0
      while i < rs.length do
        val r = rs(i)
        if !r.closed then
          if r.kind == Record.Invalidate then
            if endInvalidations > r.baseVersion then
              try r.listener.asInstanceOf[() => Unit]()
              catch case t: Throwable => ctx.collectListenerFailure(t)
              finally if r.baseVersion < endInvalidations then r.baseVersion = endInvalidations
          else if !failed && endVersion > r.baseVersion then
            val old = r.baseValue
            var changed = true
            try changed = !equalValues(old, endValue)
            catch case t: Throwable => ctx.collectListenerFailure(t)
            try
              if changed then
                if r.kind == Record.Change then r.listener.asInstanceOf[(Any, Any) => Unit](old, endValue)
                else r.listener.asInstanceOf[Any => Unit](endValue)
            catch case t: Throwable => ctx.collectListenerFailure(t)
            finally
              if r.baseVersion < endVersion then
                r.baseVersion = endVersion
                r.baseValue = endValue
        i += 1

object Node:
  /** After removing several tracked reads, check observation against the graph with all those edges removed. */
  private[property] def detachDependencies(dependent: Node, removed: IterableOnce[Node]): Unit =
    val cooling = Cooling()
    val sources = removed.iterator
    while sources.hasNext do
      val source = sources.next()
      if source.unlinkDependent(dependent) then cooling.consider(source)
    cooling.finish()

  /** One teardown only. After the initial removals, further edges lead to nodes already known to have no observer.
    * A cached live path therefore stays live, and a node with no path cannot gain one.
    */
  private final class Cooling:
    private val pending = mutable.ArrayDeque.empty[Node]
    private var observed: mutable.HashSet[Node]   = null
    private var unobserved: mutable.HashSet[Node] = null

    def consider(n: Node): Unit = if n.canBecomeCold then pending.append(n)

    def finish(): Unit =
      while pending.nonEmpty do
        val n = pending.removeLast()
        if n.canBecomeCold && (n.dependentCount == 0 || !hasObserver(n)) then
          n.hot = false
          n.valid = false
          n.inQueue = false
          n.hasRecord = false
          var i = 0
          while i < n.depCount do
            val source = n.deps(i)
            if source.unlinkDependent(n) then consider(source)
            i += 1

    private def hasObserver(start: Node): Boolean =
      if observed != null then
        if observed.contains(start) then return true
        if unobserved.contains(start) then return false
      var i = 0
      while i < start.dependentCount do
        val d = start.dependents(i)
        if d.hot && (d.records != null || (observed != null && observed.contains(d))) then
          if observed != null then observed += start
          return true
        i += 1

      if observed == null then
        observed = mutable.HashSet.empty[Node]
        unobserved = mutable.HashSet.empty[Node]
      // Explore all unknown branches and record their actual subscription edges in reverse.
      val searching = mutable.ArrayDeque(start)
      val reverse   = mutable.HashMap(start -> mutable.ArrayBuffer.empty[Node])
      val live      = mutable.ArrayDeque.empty[Node]
      while searching.nonEmpty do
        val n = searching.removeLast()
        i = 0
        while i < n.dependentCount do
          val d = n.dependents(i)
          if d.hot && !unobserved.contains(d) then
            if d.records != null || observed.contains(d) then
              if observed.add(n) then live.append(n)
            else
              val previous = reverse.getOrElse(d, null)
              if previous != null then previous += n
              else
                reverse(d) = mutable.ArrayBuffer(n)
                searching.append(d)
          i += 1

      // Propagate from the live frontier. The rest of the explored subgraph has no path to a listener.
      while live.nonEmpty do
        val previous = reverse(live.removeLast())
        i = 0
        while i < previous.length do
          val n = previous(i)
          if observed.add(n) then live.append(n)
          i += 1
      val unknown = reverse.keysIterator
      while unknown.hasNext do
        val n = unknown.next()
        if !observed.contains(n) then unobserved += n
      observed.contains(start)

  /** Marking (5.5): invalidate the hot dependents that were valid, depth first in subscription order; queue those with
    * listeners, and requeue invalid ones that kept an undelivered record. After an interrupted drain, look through
    * each already invalid dependent once for retained records further along the graph (8.6, 8.7).
    */
  def mark(n: Node, ctx: Context): Unit =
    val ds    = n.dependents
    val count = n.dependentCount
    var i     = 0
    while i < count do
      val d = ds(i)
      if d.valid then
        d.valid = false
        d.markContext = ctx
        d.markEpoch = ctx.recoveryEpoch
        d.invalidations += 1
        if d.records != null then
          d.hasRecord = true
          ctx.enqueueDerived(d)
        mark(d, ctx)
      else
        if d.hasRecord && !d.inQueue then ctx.enqueueDerived(d)
        if (d.markContext ne ctx) || d.markEpoch != ctx.recoveryEpoch then
          d.markContext = ctx
          d.markEpoch = ctx.recoveryEpoch
          mark(d, ctx)
      i += 1

/** A listener registration with its own baseline (5.1, 8.2). For a change listener of a scalar or derived value the
  * baseline is the version and the value it last saw; for a change listener of a collection the position in the
  * collection's log it last saw (`baseVersion`); for an invalidation listener the invalidation count it last saw.
  */
final class Record(val node: Node, val kind: Int, val listener: AnyRef) extends Subscription:
  var closed: Boolean   = false
  var baseVersion: Long = 0L
  var baseValue: Any    = null

  def resetBaseline(): Unit =
    if kind == Record.Invalidate then baseVersion = node.invalidations
    else node.resetChangeBaseline(this)

  def close(): Unit =
    if !closed then
      closed = true
      node.removeRecord(this)

  def isClosed: Boolean = closed

  def skipPending(): Unit = if !closed then node.skip(this)

  override def toString: String = s"Subscription(${node.describe}${if closed then ", closed" else ""})"

object Record:
  final val Invalidate = 0
  final val Change     = 1
  final val Observe    = 2
