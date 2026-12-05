package com.anjunar.scalaee.property.bench

import java.util.concurrent.TimeUnit

import scala.compiletime.uninitialized

import org.openjdk.jmh.annotations.*

import com.anjunar.scalaee.property.bench.reference.UiProperty

// The comparison baseline of 17.4 (phase 5): the operations of B-P1, B-P2, B-P3 and B-P12 on the scalar properties of
// `scalajs-ui`, ported to the JVM (`reference/UiState.scala`), for reference. Not budgeted. Same shapes as `Scalar`
// and `Bidirectional`: String values, no box allocated by the caller.

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class ScalajsUiReference:
  import Values.*
  var flip: Boolean                      = false
  var calls: Int                         = 0
  var source: UiProperty[String]         = uninitialized
  var unobserved: UiProperty[String]     = uninitialized
  var unobservedSame: UiProperty[String] = uninitialized
  var observed: UiProperty[String]       = uninitialized
  var a: UiProperty[String]              = uninitialized
  var b: UiProperty[String]              = uninitialized

  @Setup def setup(): Unit =
    source = UiProperty(A)
    unobserved = UiProperty(A)
    unobservedSame = UiProperty(A)
    observed = UiProperty(A)
    observed.observeWithoutInitial(_ => calls += 1)
    a = UiProperty(A)
    b = UiProperty(A)
    UiProperty.subscribeBidirectional(a, b)

  private def next(): String =
    flip = !flip
    if flip then A else B

  // B-P1
  @Benchmark def uiGet(): String = source.get

  // B-P2
  @Benchmark def uiSetUnobservedEffective(): Unit = unobserved.set(next())
  @Benchmark def uiSetUnobservedSuppressed(): Unit =
    next()
    unobservedSame.set(A)

  // B-P3
  @Benchmark def uiSetWithOneListener(): Unit = observed.set(next())

  // B-P12
  @Benchmark def uiBidirectionalWrite(): Unit = a.set(next())
