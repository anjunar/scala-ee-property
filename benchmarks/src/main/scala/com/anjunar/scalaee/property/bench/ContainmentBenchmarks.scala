package com.anjunar.scalaee.property.bench

import java.util.concurrent.TimeUnit

import scala.compiletime.uninitialized

import org.openjdk.jmh.annotations.*

import com.anjunar.scalaee.property.*

// JMH for the containment hook (7.10, 1.1): what a holder with a hook pays, next to the same operation of the budgets'
// benchmarks without one (Scalar.bp2SetUnobservedEffective, Scalar.bp3SetWithOneListener, ListMutation with n = 1000,
// ListSetAll.bp7SetAllTwoEdits with n = 100, SetMapMutation.bp11SetAddAndRemove with n = 10). Information, not a budget:
// the budgets are those of holders without a hook, measured by those classes (E-P81).

/** A hook that counts its calls, so that they are not removed. */
final class CountingHook extends Containment[Any]:
  var calls: Int                    = 0
  def left(element: Any): Unit    = calls += 1
  def entered(element: Any): Unit = calls += 1

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class Hooked:
  import Values.*
  var flip: Boolean                  = false
  var calls: Int                     = 0
  var hook: CountingHook             = uninitialized
  var unobserved: Property[String]   = uninitialized
  var observed: Property[String]     = uninitialized
  var list: ListProperty[String]     = uninitialized
  var listAlone: ListProperty[String] = uninitialized
  var merging: ListProperty[String]  = uninitialized
  var a: Vector[String]              = uninitialized
  var c: Vector[String]              = uninitialized
  var set: SetProperty[String]       = uninitialized
  val x: String                      = "x"

  @Setup def setup(): Unit =
    hook = CountingHook()
    unobserved = Property(A)
    unobserved.containment(hook)
    observed = Property(A)
    observed.onChange((_, _) => calls += 1)
    observed.containment(hook)
    list = ListProperty.from(Elements.strings(1000, "e").toSeq)
    list.onChange(_ => calls += 1)
    list.containment(hook)
    listAlone = ListProperty.from(Elements.strings(1000, "e").toSeq)
    listAlone.containment(hook)
    val base   = Elements.strings(100, "e")
    val middle = Elements.strings(100, "m")
    a = Vector.from(base)
    c = a.updated(25, middle(25)).updated(75, middle(75))
    merging = ListProperty.from(a)
    merging.onChange(_ => calls += 1)
    merging.containment(hook)
    set = SetProperty.from(Elements.strings(10, "e").toSeq)
    set.onChange(_ => calls += 1)
    set.containment(hook)

  private def next(): String =
    flip = !flip
    if flip then A else B

  /** As B-P2's write, on a property with a hook and no listener: no longer the unobserved path. */
  @Benchmark def hookedSetNoListener(): Unit = unobserved.set(next())

  /** As B-P3's write, with a hook. */
  @Benchmark def hookedSetWithOneListener(): Unit = observed.set(next())

  /** As B-P6's `bp6AddAndRemoveLast` with n = 1000, with a hook. */
  @Benchmark def hookedListAddAndRemoveLast(): Unit =
    list.add(x)
    list.removeAt(list.size - 1)

  /** The same on a list with a hook and no listener. */
  @Benchmark def hookedListAddAndRemoveLastNoListener(): Unit =
    listAlone.add(x)
    listAlone.removeAt(listAlone.size - 1)

  /** As B-P7's `bp7SetAllTwoEdits` with n = 100, with a hook: the elements that leave are collected. */
  @Benchmark def hookedSetAllTwoEdits(): Unit =
    flip = !flip
    merging.setAll(if flip then c else a)

  /** As B-P11's `bp11SetAddAndRemove` with n = 10, with a hook. */
  @Benchmark def hookedSetAddAndRemove(): Unit =
    set.add(x)
    set.remove(x)
