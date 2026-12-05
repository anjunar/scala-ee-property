package com.anjunar.scalaee.property.bench

import java.util.concurrent.TimeUnit

import scala.compiletime.uninitialized

import org.openjdk.jmh.annotations.*

import com.anjunar.scalaee.property.*

/** The diamond-heavy scenario of 17.4 for A-P8: 100 sources and 100 layers of 100 computed values (10,000), each
  * reading two values of the layer above; one change listener on every value of the last layer keeps the whole graph
  * hot. One operation writes one source; the drain re-evaluates every affected value once (8.4). Values stay in the
  * Integer cache, so that the bodies allocate nothing.
  */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class DiamondGraph:
  final val Width                        = 100
  final val Depth                        = 100
  var sources: Array[Property[Int]]      = uninitialized
  var evaluations: Long                  = 0L
  var writes: Long                       = 0L
  var calls: Long                        = 0L
  var turn: Int                          = 0

  @Setup def setup(): Unit =
    sources = Array.tabulate(Width)(i => Property(i % 10))
    var layer: Array[ReadOnlyProperty[Int]] = sources.map(p => p: ReadOnlyProperty[Int])
    var l                                   = 0
    while l < Depth do
      val above = layer
      layer = Array.tabulate(Width) { i =>
        val left  = above(i)
        val right = above((i + 1) % Width)
        computed {
          evaluations += 1
          (left() + right()) % 100
        }
      }
      l += 1
    layer.foreach(_.onChange((_, _) => calls += 1))
    evaluations = 0L

  /** Writes one source per operation, in turn, with a value that differs from its current one. */
  @Benchmark def diamondGraphWriteOneSource(): Unit =
    val p = sources(turn)
    turn = (turn + 1) % Width
    writes += 1
    p.set((p.get + 1) % 10)

  @TearDown def report(): Unit =
    if writes > 0 then
      println(f"%n[DiamondGraph] evaluations per write: ${evaluations.toDouble / writes}%.1f (${writes} writes)")

/** The form scenario of 17.4 (phase 5): 50 model properties, each bound bidirectionally to a control's property with one
  * change listener (the renderer); a JSON merge writes all 50 model values in one batch, alternating between two value
  * sets, so that every field changes. The values are Strings created in the setup.
  */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class FormMerge:
  final val Fields                     = 50
  var model: Array[Property[String]]    = uninitialized
  var controls: Array[Property[String]] = uninitialized
  var a: Array[String]                 = uninitialized
  var b: Array[String]                 = uninitialized
  var flip: Boolean                    = false
  var renders: Long                    = 0L

  @Setup def setup(): Unit =
    a = Array.tabulate(Fields)(i => s"a$i")
    b = Array.tabulate(Fields)(i => s"b$i")
    model = Array.tabulate(Fields)(i => Property(a(i)))
    controls = Array.tabulate(Fields)(_ => Property(""))
    var i = 0
    while i < Fields do
      controls(i).bindBidirectional(model(i))
      controls(i).onChange((_, _) => renders += 1)
      i += 1

  /** One merge of 50 fields: 50 bound writes in a batch, then 50 renderer calls. */
  @Benchmark def formMergeFiftyFields(): Unit =
    flip = !flip
    val values = if flip then b else a
    Property.batch {
      var i = 0
      while i < Fields do
        model(i).set(values(i))
        i += 1
    }
