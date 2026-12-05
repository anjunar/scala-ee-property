package com.anjunar.scalaee.property.internal

import com.anjunar.scalaee.property.*

/** The node of a computed value or a `map` (5.3): lazy, cached, cut off by version stamps; hot while observed. */
final class DerivedNode(body: Tracking ?=> Any, val equality: Equality[Any]) extends Node:
  val tracker: Tracker = Tracker(this)
  var hasResult: Boolean = false
  var hasGood: Boolean   = false

  def derivedMode: Boolean = true

  def equalValues(a: Any, b: Any): Boolean = equality.equal(a, b)

  def describe: String = if hasGood then s"computed($value)" else "computed (not evaluated)"

  def get: Any =
    validate()
    result

  /** 5.3: walk the recorded dependencies in the order they were read; run the body only if one of them changed. */
  def validate(): Unit =
    if inProgress then throw CycleException(s"Cycle (9.5): $describe reads itself")
    if hot && valid then return
    inProgress = true
    try
      var changed = !hasResult
      var i       = 0
      while !changed && i < depCount do
        val d                = deps(i)
        var thrown: Throwable = null
        try d.validate()
        catch case t: Throwable => if Fatal(t) then throw t else thrown = t
        if thrown != null then
          // A validation that meets a cycle fails; the failure becomes the result (5.3).
          fail(thrown, Context.current)
          if hot then valid = true
          return
        if d.version != depVersions(i) then changed = true
        i += 1
      if changed then evaluate()
      else if hot then valid = true
    finally inProgress = false

  private def evaluate(): Unit =
    val ctx = Context.current
    val t   = tracker
    t.begin()
    ctx.evaluationDepth += 1
    var result: Any       = null
    var thrown: Throwable = null
    try result = body(using t)
    catch case e: Throwable => thrown = e
    finally
      ctx.evaluationDepth -= 1
      t.end()
    if thrown != null then
      if Fatal(thrown) then
        hasResult = false
        valid = false
        throw thrown
      fail(thrown, ctx)
    else
      var same = false
      if hasResult && failure == null then
        try same = equality.equal(value, result)
        catch
          case e: Throwable =>
            if Fatal(e) then throw e
            thrown = e
      if thrown != null then fail(thrown, ctx)
      else if !same then
        value = result
        hasGood = true
        failure = null
        version += 1
    hasResult = true
    if hot then valid = true

  /** A failure is a result and always differs from the previous one (5.3). */
  private def fail(t: Throwable, ctx: Context): Unit =
    failure = t
    failureContext = ctx
    failureDrain = if ctx.delivering then ctx.drainId else ctx.drainId + 1
    hasResult = true
    version += 1

/** The read-only property of a computed value or a `map`. */
final class DerivedProperty[+T](private[property] val node: DerivedNode) extends ReadOnlyProperty[T]:
  def get: T = node.get.asInstanceOf[T]
  override def toString: String = node.describe
