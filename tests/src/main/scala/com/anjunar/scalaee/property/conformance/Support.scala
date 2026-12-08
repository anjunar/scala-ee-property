package com.anjunar.scalaee.property.conformance

import scala.collection.mutable.ArrayBuffer
import scala.util.boundary

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.internal.Context

/** A failure thrown on purpose by a scenario. */
final class Boom(val id: Int) extends RuntimeException(s"boom $id")

/** The event log of one scenario (22.2): numbered lines. A line containing FAIL is an expectation that was not met. */
final class Log:
  private var n = 0
  def apply(s: String): Unit =
    n += 1
    println(s"#$n $s")

/** Platform-neutral formatting of values (22.2): numbers without platform-dependent `toString`, collections without
  * class names.
  */
object Fmt:
  def apply(v: Any): String = v match
    case null                 => "null"
    case ()                   => "()" // Scala.js prints the unit value as "undefined"
    case s: String            => "\"" + s + "\""
    case i: Int               => i.toString
    case l: Long              => l.toString
    case d: Double            => double(d)
    case f: Float             => double(f.toDouble)
    case b: Boolean           => b.toString
    case c: Char              => s"'$c'"
    case Some(x)              => s"Some(${apply(x)})"
    case None                 => "None"
    case a: Array[?]          => a.map(apply).mkString("Array[", ", ", "]")
    case c: ListChange[?]     => c.steps.map(apply).mkString("[", ", ", "]")
    case ListStep.Inserted(i, es)     => s"Inserted($i, ${apply(es)})"
    case ListStep.Removed(i, es)      => s"Removed($i, ${apply(es)})"
    case ListStep.Replaced(i, os, ns) => s"Replaced($i, ${apply(os)}, ${apply(ns)})"
    case ListStep.Moved(f, t)         => s"Moved($f, $t)"
    case ListStep.Permuted(f, p)      => s"Permuted($f, ${apply(p)})"
    case SetChange(a, r)              => s"{added ${apply(a)}, removed ${apply(r)}}"
    case c: MapChange[?, ?]           => c.steps.map(apply).mkString("{", ", ", "}")
    case MapStep.Added(k, v)          => s"Added(${apply(k)}, ${apply(v)})"
    case MapStep.Removed(k, o)        => s"Removed(${apply(k)}, ${apply(o)})"
    case MapStep.Replaced(k, o, v)    => s"Replaced(${apply(k)}, ${apply(o)}, ${apply(v)})"
    case (a, b)                       => s"(${apply(a)},${apply(b)})"
    case m: collection.Map[?, ?] => m.map((k, x) => s"${apply(k)} -> ${apply(x)}").mkString("Map(", ", ", ")")
    case s: collection.Seq[?] => s.map(apply).mkString("[", ", ", "]")
    case t: Throwable         => Ex(t)
    case other                => other.toString

  private def double(d: Double): String =
    if d.isNaN then "NaN"
    else if d.isInfinite then (if d > 0 then "Infinity" else "-Infinity")
    else if d == 0.0 && 1.0 / d < 0 then "-0"
    else if d == math.rint(d) && math.abs(d) < 1e15 then d.toLong.toString
    else d.toString

/** Platform-neutral names of throwables: class names and JVM-only messages are not printed (22.2). */
object Ex:
  def name(t: Throwable): String = t match
    case _: BoundPropertyException     => "BoundPropertyException"
    case _: CycleException             => "CycleException"
    case _: PropagationLimitException  => "PropagationLimitException"
    case _: PropertyException          => "PropertyException"
    case b: Boom                       => s"Boom(${b.id})"
    case _: boundary.Break[?]          => "Break"
    case _: NumberFormatException      => "NumberFormatException"
    case _: StackOverflowError         => "StackOverflowError"
    case _: OutOfMemoryError           => "OutOfMemoryError"
    case _: IllegalArgumentException   => "IllegalArgumentException"
    case _: java.util.ConcurrentModificationException => "ConcurrentModificationException"
    case _: IndexOutOfBoundsException  => "IndexOutOfBoundsException"
    case _: NoSuchElementException     => "NoSuchElementException"
    case _: IllegalStateException      => "IllegalStateException"
    case _                             => "Throwable"

  def apply(t: Throwable): String =
    val s = t.getSuppressed
    if s.isEmpty then name(t) else name(t) + s.map(name).mkString(" suppressed=[", ", ", "]")

  /** With the message, for the core's own exceptions, whose messages name observables by `toString` (5.9). */
  def full(t: Throwable): String = t match
    case p: PropertyException => s"${apply(t)}: ${p.getMessage}"
    case _                    => apply(t)

/** A change listener that checks G1 at every event (8.2) and G2 on request. */
final class Watch[T](val name: String, p: ReadOnlyProperty[T])(using log: Log):
  var events: Int  = 0
  private var last: Any = null
  val subscription: Subscription = p.onChange { (o, n) =>
    events += 1
    val g1 = Equality.natural.equal(o, last)
    log(s"$name (${Fmt(o)}, ${Fmt(n)}) get=${Fmt(p.get)}${if g1 then "" else s" FAIL-G1 expected old ${Fmt(last)}"}")
    last = n
  }
  last = p.get

  /** G2: the last event carried the current state. */
  def g2(): Unit =
    val now = p.get
    if Equality.natural.equal(now, last) then log(s"$name G2 ok: last event carried ${Fmt(now)}")
    else log(s"FAIL $name G2: last event carried ${Fmt(last)}, get=${Fmt(now)}")

  /** After `skipPending()`, the listener's baseline is the current state. */
  def skipped(): Unit = last = p.get

object Scenarios:
  private val registry = ArrayBuffer.empty[(String, Log => Unit)]

  def scenario(name: String)(body: Log ?=> Unit): Unit = registry += name -> (l => body(using l))

  def run(): Unit =
    for (name, body) <- registry do
      println(s"=== $name")
      val log = Log()
      try body(log)
      catch case t: Throwable => log(s"FAIL unexpected ${Ex.full(t)}")
      if !Context.current.isIdle then log("FAIL the propagation context is not empty after the scenario (L-P1)")

  // --- helpers used by the scenarios

  /** Writes one line to the scenario's log. */
  def log(s: String)(using l: Log): Unit = l(s)

  def expect(label: String, actual: Any, expected: Any)(using log: Log): Unit =
    if Equality.natural.equal(actual, expected) || Fmt(actual) == Fmt(expected) then log(s"ok $label = ${Fmt(actual)}")
    else log(s"FAIL $label = ${Fmt(actual)}, expected ${Fmt(expected)}")

  /** Runs `body` and logs whether it returned or what it threw. */
  def attempt(label: String)(body: => Any)(using log: Log): Unit =
    try
      val r = body
      log(s"$label returned${r match { case () => ""; case v => s" ${Fmt(v)}" }}")
    catch case t: Throwable => log(s"$label threw ${Ex.full(t)}")

  /** Runs `body`, which must throw a throwable accepted by `accept`. */
  def expectThrow(label: String)(accept: Throwable => Boolean)(body: => Any)(using log: Log): Unit =
    try
      val r = body
      log(s"FAIL $label returned ${Fmt(r)}, expected an exception")
    catch
      case t: Throwable =>
        if accept(t) then log(s"ok $label threw ${Ex.full(t)}")
        else log(s"FAIL $label threw ${Ex.full(t)}")

  def change[T](name: String, p: ReadOnlyProperty[T])(using log: Log): Subscription =
    p.onChange((o, n) => log(s"$name (${Fmt(o)}, ${Fmt(n)}) get=${Fmt(p.get)}"))

  def invalidation(name: String, p: Observable)(using log: Log): Subscription =
    p.onInvalidate(() => log(s"$name invalidated"))

  def idle(label: String)(using log: Log): Unit = expect(s"context empty $label", Context.current.isIdle, true)

  /** Prints the per-platform marker: this scenario has a golden file per platform (22.2). */
  def perPlatform(): Unit = println("[per-platform]")

object Main:
  def main(args: Array[String]): Unit =
    EqualityScenarios.register()
    DeliveryScenarios.register()
    FailureScenarios.register()
    LimitDiagnosticsScenarios.register()
    ListenerScenarios.register()
    BindingScenarios.register()
    ComputedScenarios.register()
    CollectionScenarios.register()
    LoadingScenarios.register()
    ContainmentScenarios.register()
    Scenarios.run()
