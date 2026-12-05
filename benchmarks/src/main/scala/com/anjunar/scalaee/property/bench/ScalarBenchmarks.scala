package com.anjunar.scalaee.property.bench

import java.util.concurrent.TimeUnit

import scala.compiletime.uninitialized

import org.openjdk.jmh.annotations.*

import com.anjunar.scalaee.property.*

// JMH for the phase-1 budgets of 17.3 (B-P1 to B-P5, B-P9, B-P10, B-P12, B-P13), with the baselines of 17.4: a plain
// field read and write, and a direct listener call, so that budgets read as overheads. Values are Strings or Ints in
// the Integer cache, so that no box is allocated by the caller (17.2, 17.5): every allocation `-prof gc` reports is the
// core's own. Run: docs/phase1/report.md.

/** A plain holder: the baselines' field. */
final class Holder(var value: AnyRef)

object Values:
  final val A = "a"
  final val B = "b"

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class Scalar:
  import Values.*
  var flip: Boolean                          = false
  var holder: Holder                         = uninitialized
  var calls: Int                             = 0
  var listener: (AnyRef, AnyRef) => Unit     = uninitialized
  var source: Property[String]               = uninitialized
  var unobserved: Property[String]           = uninitialized
  var unobservedSame: Property[String]       = uninitialized
  var observed: Property[String]             = uninitialized

  @Setup def setup(): Unit =
    holder = Holder(A)
    listener = (_, _) => calls += 1
    source = Property(A)
    unobserved = Property(A)
    unobservedSame = Property(A)
    observed = Property(A)
    observed.onChange((_, _) => calls += 1)

  private def next(): String =
    flip = !flip
    if flip then A else B

  // B-P1: get on a source property
  @Benchmark def baselineFieldRead(): AnyRef = holder.value
  @Benchmark def bp1GetSource(): String     = source.get

  // B-P2: set on an unobserved property, effective or suppressed
  @Benchmark def baselineFieldWrite(): Unit        = holder.value = next()
  @Benchmark def bp2SetUnobservedEffective(): Unit = unobserved.set(next())
  @Benchmark def bp2SetUnobservedSuppressed(): Unit =
    next()
    unobservedSame.set(A)

  // B-P3: set with one change listener, outside a batch
  @Benchmark def baselineWriteAndDirectListenerCall(): Unit =
    val v   = next()
    val old = holder.value
    if !(old eq v) then
      holder.value = v
      listener(old, v)
  @Benchmark def bp3SetWithOneListener(): Unit = observed.set(next())

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class Batch:
  import Values.*
  final val N                               = 1000
  var flip: Boolean                         = false
  var calls: Int                            = 0
  var props: Array[Property[String]]        = uninitialized
  var holders: Array[Holder]                = uninitialized
  var listener: (AnyRef, AnyRef) => Unit    = uninitialized

  @Setup def setup(): Unit =
    props = Array.fill(N)(Property(A))
    props.foreach(_.onChange((_, _) => calls += 1))
    holders = Array.fill(N)(Holder(A))
    listener = (_, _) => calls += 1

  // B-P4: set inside a batch of 1,000 writes to 1,000 observed properties, delivery included (per write)
  @Benchmark @OperationsPerInvocation(1000) def bp4BatchOf1000ObservedWrites(): Unit =
    flip = !flip
    val v = if flip then A else B
    Property.batch {
      var i = 0
      while i < N do
        props(i).set(v)
        i += 1
    }

  @Benchmark @OperationsPerInvocation(1000) def baseline1000WritesAndDirectListenerCalls(): Unit =
    flip = !flip
    val v = if flip then A else B
    var i = 0
    while i < N do
      val h   = holders(i)
      val old = h.value
      h.value = v
      listener(old, v)
      i += 1

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class Derived:
  var flip: Boolean                   = false
  var calls: Int                      = 0
  var a: Property[Int]                = uninitialized
  var b: Property[Int]                = uninitialized
  var hot: ReadOnlyProperty[Int]      = uninitialized
  var alone: Property[Int]            = uninitialized
  var ca: Property[Int]               = uninitialized
  var cb: Property[Int]               = uninitialized
  var cold: ReadOnlyProperty[Int]     = uninitialized
  var s: Property[Int]                = uninitialized
  var unchanged: ReadOnlyProperty[Int] = uninitialized
  var chain10: ReadOnlyProperty[Int]  = uninitialized
  var boundSource: Property[String]   = uninitialized
  var boundCold: Property[String]     = uninitialized
  var boundComputed: Property[Int]    = uninitialized

  @Setup def setup(): Unit =
    a = Property(1)
    b = Property(3)
    hot = computed { a() + b() }
    hot.onChange((_, _) => calls += 1)
    alone = Property(1)
    alone.onChange((_, _) => calls += 1)
    ca = Property(1)
    cb = Property(3)
    cold = computed { ca() + cb() }
    s = Property(1)
    unchanged = computed { s() + b() }
    var c: ReadOnlyProperty[Int] = computed { s() + 1 }
    var k                        = 1
    while k < 10 do
      val prev = c
      c = computed { prev() + 1 }
      k += 1
    chain10 = c
    boundSource = Property(Values.A)
    boundCold = Property(Values.B)
    boundCold.bind(boundSource)
    boundComputed = Property(0)
    boundComputed.bind(unchanged)
    unchanged.get
    chain10.get

  private def next(): Int =
    flip = !flip
    if flip then 1 else 2

  // B-P5: re-evaluation of a hot computed value with unchanged dependencies (write + marking + drain + body + listener);
  // compare with the same write to a property with one listener (baseline) and with the body alone.
  @Benchmark def baselineIntSetWithOneListener(): Unit = alone.set(next())
  @Benchmark def baselineBodyAlone(): Int =
    next()
    ca.get + cb.get
  @Benchmark def bp5HotReevaluation(): Unit = a.set(next())
  @Benchmark def bp5ColdReevaluation(): Int =
    ca.set(next())
    cold.get

  // B-P9: get on a cold derived value whose dependencies did not change
  @Benchmark def baselineSourceGet(): Int       = s.get
  @Benchmark def bp9ColdGetUnchanged(): Int     = unchanged.get
  @Benchmark def bp9ColdGetUnchangedChain10(): Int = chain10.get

  // B-P13: get on a cold bound property
  @Benchmark def baselineBoundSourceGet(): String = boundSource.get
  @Benchmark def bp13ColdBoundGet(): String        = boundCold.get
  @Benchmark def bp13ColdBoundToComputedGet(): Int = boundComputed.get
  @Benchmark def baselineComputedGet(): Int        = unchanged.get

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class Marking:
  @Param(Array("10", "100", "1000"))
  var k: Int                               = uninitialized
  var flip: Boolean                        = false
  var calls: Int                           = 0
  var fan: Property[Int]                   = uninitialized
  var dependents: Array[ReadOnlyProperty[Int]] = uninitialized
  var chainSource: Property[Int]           = uninitialized

  @Setup def setup(): Unit =
    fan = Property(0)
    dependents = Array.tabulate(k)(i => computed { fan() + (i & 63) })
    dependents.foreach(_.onInvalidate(() => calls += 1))
    chainSource = Property(0)
    var c: ReadOnlyProperty[Int] = computed { chainSource() + 1 }
    var i                        = 1
    while i < k do
      val prev = c
      c = computed { prev() + 1 }
      i += 1
    c.onInvalidate(() => calls += 1) // the whole chain is hot
    chainSource.set(1)               // now invalid along the chain, and never read again

  private def next(): Int =
    flip = !flip
    if flip then 1 else 2

  // B-P10: marking k valid hot dependents (each then delivered to its invalidation listener and read again); divide by
  // k: the cost per dependent must not grow with k.
  @Benchmark def bp10FanOutOfValidDependents(): Int =
    fan.set(next())
    var sum = 0
    var i   = 0
    while i < dependents.length do
      sum += dependents(i).get
      i += 1
    sum

  // B-P10: a dependent already invalid stops the walk: the cost must not depend on the chain's length k.
  @Benchmark def bp10ChainAlreadyInvalid(): Unit = chainSource.set(next())

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class Bidirectional:
  import Values.*
  var flip: Boolean               = false
  var calls: Int                  = 0
  var a: Property[String]         = uninitialized
  var b: Property[String]         = uninitialized
  var x: Property[String]         = uninitialized
  var y: Property[String]         = uninitialized
  var la: Property[String]        = uninitialized
  var lb: Property[String]        = uninitialized
  var single: Property[String]    = uninitialized
  var ia: Property[Int]           = uninitialized
  var ib: Property[Int]           = uninitialized

  @Setup def setup(): Unit =
    a = Property(A)
    b = Property(A)
    a.bindBidirectional(b)
    x = Property(A)
    y = Property(A)
    la = Property(A)
    lb = Property(A)
    la.bindBidirectional(lb)
    la.onChange((_, _) => calls += 1)
    lb.onChange((_, _) => calls += 1)
    single = Property(A)
    single.onChange((_, _) => calls += 1)
    ia = Property(1)
    ib = Property(0)
    ia.bindBidirectional(ib, to = _ - 1, from = _ + 1)

  private def next(): String =
    flip = !flip
    if flip then A else B

  // B-P12: a write to a bidirectionally bound property, against twice a plain set
  @Benchmark def baselineTwoUnobservedSets(): Unit =
    val v = next()
    x.set(v)
    y.set(v)
  @Benchmark def bp12BidirectionalWrite(): Unit = a.set(next())
  @Benchmark def bp12BidirectionalWriteWithConversion(): Unit =
    flip = !flip
    ia.set(if flip then 1 else 2)
  @Benchmark def baselineSetWithOneListener(): Unit = single.set(next())
  @Benchmark def bp12BidirectionalWriteWithListeners(): Unit = la.set(next())
