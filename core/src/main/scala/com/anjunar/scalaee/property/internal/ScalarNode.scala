package com.anjunar.scalaee.property.internal

import com.anjunar.scalaee.property.*

/** The node of a `Property` (5.1, 5.8): source mode while unbound, derived mode while bound, one node and one version
  * across `bind` and `unbind`.
  */
final class ScalarNode(initial: Any, val equality: Equality[Any]) extends Node:
  value = initial

  /** Derived mode: the bound source is `deps(0)`. */
  var bound: Boolean          = false
  var bindingToken: Binding   = null
  var bidis: Array[BidiBinding] = null

  /** The containment hook (7.10, 1.1), or null; set once, never on a bound property. */
  var hook: Containment[Any] = null

  def containment(h: Containment[Any]): Unit =
    if h == null then throw NullPointerException("hook")
    if hook != null then throw PropertyException(s"$describe has a containment hook already (7.10)")
    if bound then throw PropertyException(s"$describe is bound: a bound property takes no containment hook (7.10)")
    hook = h

  def derivedMode: Boolean = bound

  def equalValues(a: Any, b: Any): Boolean = equality.equal(a, b)

  def describe: String = s"Property($value)"

  def validate(): Unit = if bound then validateBound()

  def boundGet(): Any =
    validateBound()
    result

  // ------------------------------------------------------------------------------------------------------------------
  // Writing (5.5, 6.3)

  def set(v: Any): Unit =
    if bound then throw BoundPropertyException(s"$describe is bound; unbind it first (9.1)")
    if equality.equal(value, v) then return
    if records == null && dependentCount == 0 && bidis == null && hook == null then
      // Unobserved: no context access (6.3, B-P2).
      value = v
      version += 1
      invalidations += 1
    else
      val ctx = Context.current
      ctx.checkWritable(this)
      val outermost = ctx.enterBatch()
      try store(v, ctx)
      catch case t: Throwable => ctx.failedInBatch(outermost, t)
      ctx.exitBatch(outermost)

  /** The write a bidirectional binding makes into this partner within the other partner's write (5.7): `set`, inside
    * the writer's implicit batch and context, which are already open, so without a second context lookup (B-P12). The
    * write check of 5.4 was made by the writer, in the same evaluation depth.
    */
  def setFromBinding(v: Any, ctx: Context): Unit =
    if bound then throw BoundPropertyException(s"$describe is bound; unbind it first (9.1)")
    if !equality.equal(value, v) then store(v, ctx)

  private def store(v: Any, ctx: Context): Unit =
    val old = value
    value = v
    version += 1
    invalidations += 1
    if records != null then
      hasRecord = true
      ctx.enqueueSource(this)
    Node.mark(this, ctx)
    val bs = bidis
    if bs != null then
      var i = 0
      while i < bs.length do
        bs(i).propagate(this, v, ctx)
        i += 1
    // 5.5 step 7a: the containment hook, after the store, the marking and the partners, before any listener (7.10).
    val h = hook
    if h != null then
      h.left(old)
      h.entered(v)

  // ------------------------------------------------------------------------------------------------------------------
  // Unidirectional binding (5.8, 9.1)

  def bind(src: Node): Subscription =
    if bound then throw PropertyException(s"$describe is already bound; unbind it first (9.1)")
    if bidis != null then
      throw PropertyException(s"$describe takes part in a bidirectional binding and cannot be bound (9.2)")
    if hook != null then throw PropertyException(s"$describe has a containment hook and cannot be bound (7.10)")
    if src eq this then throw PropertyException(s"$describe cannot be bound to itself (9.1)")
    var s = src
    while s.isInstanceOf[ScalarNode] && s.asInstanceOf[ScalarNode].bound do
      s = s.deps(0)
      if s eq this then
        throw CycleException(s"Binding $describe to ${src.describe} would close a cycle of bound properties (9.5)")
    val ctx = Context.current
    if records != null || dependentCount > 0 then ctx.checkWritable(this)
    val token     = Binding(this)
    val outermost = ctx.enterBatch()
    try attach(src, token, ctx)
    catch
      case t: Throwable =>
        if bindingToken eq token then release()
        ctx.failedInBatch(outermost, t)
    ctx.batchDepth -= 1
    if outermost then
      try ctx.drain()
      catch
        case t: Throwable =>
          // No binding exists without a subscription that someone holds (9.1).
          if bindingToken eq token then
            if Fatal(t) then release()
            else
              try unbind()
              catch
                case cleanupFailure: Throwable =>
                  if bindingToken eq token then release()
                  if Fatal(cleanupFailure) then throw cleanupFailure
                  if cleanupFailure ne t then throw Context.carrier(Seq(t, cleanupFailure))
          throw t
    token

  private def attach(src: Node, token: Binding, ctx: Context): Unit =
    bound = true
    bindingToken = token
    depCount = 0
    appendDependency(src)
    if records != null || dependentCount > 0 then becomeHot()
    var f: Throwable = null
    try src.validate()
    catch case t: Throwable => if Fatal(t) then throw t else f = t
    var changed = true
    if f == null then
      depVersions(0) = src.version
      f = src.failure
    if f == null then
      if equality.equal(value, src.value) then changed = false else value = src.value
    if f != null then stampFailure(f, ctx)
    if changed then
      // Binding to a different value is an effective mutation of the target (5.8).
      version += 1
      invalidations += 1
      if records != null then
        hasRecord = true
        ctx.enqueueDerived(this)
      Node.mark(this, ctx)
    if hot then valid = true

  /** Takes the current value as the property's own, preserving its queue position. If the bound result is a failure,
    * publish the last good value at a new version so that dependents can discard the failure (5.8, 9.1, Q-P38).
    */
  def unbind(): Unit =
    if bound then
      validateBound()
      if failure == null then release()
      else
        val ctx = Context.current
        if records != null || dependentCount > 0 then ctx.checkWritable(this)
        val outermost = ctx.enterBatch()
        try
          release()
          store(value, ctx)
        catch case t: Throwable => ctx.failedInBatch(outermost, t)
        ctx.exitBatch(outermost)

  private def release(): Unit =
    val wasHot = hot
    val src    = if depCount > 0 then deps(0) else null
    bound = false
    bindingToken = null
    hot = false
    valid = false
    failure = null
    if depCount > 0 then
      deps(0) = null
      depCount = 0
    if wasHot && src != null then src.removeDependent(this)

  private def validateBound(): Unit =
    if inProgress then throw CycleException(s"Cycle (9.5): $describe depends on itself")
    if hot && valid then return
    inProgress = true
    try
      val src              = deps(0)
      var thrown: Throwable = null
      try src.validate()
      catch case t: Throwable => if Fatal(t) then throw t else thrown = t
      if thrown != null then boundFailure(thrown)
      else if src.version != depVersions(0) then
        depVersions(0) = src.version
        val f = src.failure
        if f != null then boundFailure(f)
        else
          var same = false
          if failure == null then
            try same = equality.equal(value, src.value)
            catch case t: Throwable => if Fatal(t) then throw t else thrown = t
          if thrown != null then boundFailure(thrown)
          else if !same then
            failure = null
            value = src.value
            version += 1
      if hot then valid = true
    finally inProgress = false

  private def boundFailure(f: Throwable): Unit =
    stampFailure(f, Context.current)
    version += 1

  private def stampFailure(f: Throwable, ctx: Context): Unit =
    failure = f
    failureContext = ctx
    failureDrain = if ctx.delivering then ctx.drainId else ctx.drainId + 1

  // ------------------------------------------------------------------------------------------------------------------
  // Bidirectional binding (5.7, 9.2)

  def bindBidirectional(other: ScalarNode, to: Any => Any, from: Any => Any): Subscription =
    if other eq this then throw PropertyException(s"$describe cannot be bound bidirectionally to itself (9.2)")
    if bound || other.bound then
      throw PropertyException(s"A bound property cannot take part in a bidirectional binding: $describe, ${other.describe} (9.2)")
    if bidis != null && bidis.exists(b => b.partnerOf(this) eq other) then
      throw PropertyException(s"$describe is already bound bidirectionally to ${other.describe} (9.2)")
    // This property adopts the other's value first; a failing conversion leaves no binding (9.2).
    val adopted   = if from == null then other.value else from(other.value)
    val ctx       = Context.current
    ctx.checkWritable(this)
    val binding   = BidiBinding(this, other, to, from)
    val outermost = ctx.enterBatch()
    try
      addBidi(binding)
      other.addBidi(binding)
      binding.updating = true
      try set(adopted)
      finally binding.updating = false
    catch
      case t: Throwable =>
        binding.close()
        ctx.failedInBatch(outermost, t)
    ctx.batchDepth -= 1
    if outermost then
      try ctx.drain()
      catch
        case t: Throwable =>
          binding.close()
          throw t
    binding

  def addBidi(b: BidiBinding): Unit =
    val bs = bidis
    if bs == null then bidis = Array(b)
    else
      val grown = new Array[BidiBinding](bs.length + 1)
      System.arraycopy(bs, 0, grown, 0, bs.length)
      grown(bs.length) = b
      bidis = grown

  def removeBidi(b: BidiBinding): Unit =
    val bs = bidis
    if bs != null then
      var i = 0
      while i < bs.length && !(bs(i) eq b) do i += 1
      if i < bs.length then
        if bs.length == 1 then bidis = null
        else
          val shrunk = new Array[BidiBinding](bs.length - 1)
          System.arraycopy(bs, 0, shrunk, 0, i)
          System.arraycopy(bs, i + 1, shrunk, i, bs.length - i - 1)
          bidis = shrunk

/** The subscription of a unidirectional binding: closing it unbinds if the property is still bound by it (9.1). */
final class Binding(target: ScalarNode) extends Subscription:
  def close(): Unit       = if target.bindingToken eq this then target.unbind()
  def isClosed: Boolean   = !(target.bindingToken eq this)
  def skipPending(): Unit = ()
  override def toString: String = s"Binding(${target.describe})"

/** A bidirectional binding (5.7): a hook in the write of each partner, not a listener. While it writes into one side,
  * it does not propagate that side's write back (echo suppression); a ring stops at the binding already writing.
  */
final class BidiBinding(val a: ScalarNode, val b: ScalarNode, to: Any => Any, from: Any => Any) extends Subscription:
  var updating: Boolean = false
  private var closed    = false

  def partnerOf(n: ScalarNode): ScalarNode = if n eq a then b else a

  def propagate(side: ScalarNode, v: Any, ctx: Context): Unit =
    if !updating && !closed then
      updating = true
      try
        if side eq a then b.setFromBinding(if to == null then v else to(v), ctx)
        else a.setFromBinding(if from == null then v else from(v), ctx)
      catch case t: Throwable => ctx.collect(t) // a fatal error is rethrown by collect
      finally updating = false

  def close(): Unit =
    if !closed then
      closed = true
      a.removeBidi(this)
      b.removeBidi(this)

  def isClosed: Boolean   = closed
  def skipPending(): Unit = ()
  override def toString: String = s"BidiBinding(${a.describe}, ${b.describe})"
