package com.anjunar.scalaee.property.pilots.saga

import java.lang.management.ManagementFactory

import com.anjunar.scalaee.property.Property

/** Allocation of the Saga pilot's per-frame path (phase 4 (d), 2.5, 17.5), measured with the allocation counter of the
  * running thread (`com.sun.management.ThreadMXBean`, test code only). `main` is run by the suite in a second JVM with
  * `-Xint`, so that the result does not depend on the JIT removing allocations (escape analysis).
  */
object SagaAllocationProbe:
  private val threads = ManagementFactory.getThreadMXBean.asInstanceOf[com.sun.management.ThreadMXBean]

  /** A HUD state with an observing renderer and the inputs of a frame. */
  final class Setup:
    val state    = HudState()
    val renderer = HudRenderer(state)
    val in       = FrameInputs()
    state.place.set("Springfield")
    state.quests.setAll(Seq("Find the ring"))
    state.inventory("arrow") = 20
    in.aimed = "Old Mill"
    in.chosen = 2
    HudLoop.frame(state, in)

  /** Bytes this thread allocated over `frames` frames in which no input changes, after `warmUp` such frames. */
  def unchanged(warmUp: Int, frames: Int): Long =
    val s = Setup()
    var i = 0
    while i < warmUp do { HudLoop.frame(s.state, s.in); i += 1 }
    val before = threads.getCurrentThreadAllocatedBytes
    i = 0
    while i < frames do { HudLoop.frame(s.state, s.in); i += 1 }
    threads.getCurrentThreadAllocatedBytes - before

  /** Bytes per unchanged frame when the `Int` input lies outside `Integer`'s cache (-128 to 127): `set` receives a new box
    * in every frame unless the JIT removes it. Not a criterion of the pilot (its inputs are small); it measures R-P3 for
    * Q-P9 (17.5).
    */
  def unchangedBoxed(warmUp: Int, frames: Int): Double =
    val s = Setup()
    s.in.chosen = 1000
    var i = 0
    while i < warmUp do { HudLoop.frame(s.state, s.in); i += 1 }
    val before = threads.getCurrentThreadAllocatedBytes
    i = 0
    while i < frames do { HudLoop.frame(s.state, s.in); i += 1 }
    (threads.getCurrentThreadAllocatedBytes - before).toDouble / frames

  /** As `unchangedBoxed`, with the per-frame path comparing before it writes the `Int` (`get` returns the stored box's
    * value, the comparison is on `Int`s), so that no box is made while the value is unchanged (17.5).
    */
  def unchangedBoxedGuarded(warmUp: Int, frames: Int): Double =
    val s = Setup()
    s.in.chosen = 1000
    var i = 0
    while i < warmUp do { guardedFrame(s.state, s.in); i += 1 }
    val before = threads.getCurrentThreadAllocatedBytes
    i = 0
    while i < frames do { guardedFrame(s.state, s.in); i += 1 }
    (threads.getCurrentThreadAllocatedBytes - before).toDouble / frames

  private def guardedFrame(state: HudState, in: FrameInputs): Unit =
    Property.batch {
      state.aimed.set(in.aimed)
      if state.chosen.get != in.chosen then state.chosen.set(in.chosen)
      state.busy.set(in.busy)
    }

  /** Bytes per frame when the mouse moves between two choices every frame: the view is rebuilt in each one. */
  def changing(warmUp: Int, frames: Int): Double =
    val s = Setup()
    var i = 0
    while i < warmUp do { s.in.chosen = i & 1; HudLoop.frame(s.state, s.in); i += 1 }
    val before = threads.getCurrentThreadAllocatedBytes
    i = 0
    while i < frames do { s.in.chosen = i & 1; HudLoop.frame(s.state, s.in); i += 1 }
    (threads.getCurrentThreadAllocatedBytes - before).toDouble / frames

  def main(args: Array[String]): Unit =
    val frames = args.headOption.map(_.toInt).getOrElse(100000)
    println(s"unchanged ${unchanged(frames / 2, frames)}")
    println(s"changing ${changing(frames / 10, frames / 10)}")
    println(s"boxed ${unchangedBoxed(frames / 2, frames)}")
    println(s"guarded ${unchangedBoxedGuarded(frames / 2, frames)}")

class SagaAllocationSuite extends munit.FunSuite:
  override val munitTimeout = scala.concurrent.duration.Duration(10, "min")

  test("frames in which no input changes allocate nothing (C2; 2.5, 17.5)") {
    val bytes = SagaAllocationProbe.unchanged(300000, 1000000)
    println(s"[saga] C2: 1,000,000 unchanged frames allocated $bytes bytes")
    assertEquals(bytes, 0L)
    val perFrame = SagaAllocationProbe.changing(100000, 100000)
    println(f"[saga] C2: a frame in which the view is rebuilt allocates $perFrame%.0f bytes")
    val boxed = SagaAllocationProbe.unchangedBoxed(300000, 1000000)
    println(f"[saga] C2: an unchanged frame whose Int input is outside Integer's cache allocates $boxed%.1f bytes")
    val guarded = SagaAllocationProbe.unchangedBoxedGuarded(300000, 1000000)
    println(f"[saga] C2: the same frame comparing before it writes the Int allocates $guarded%.1f bytes")
    assertEquals(guarded, 0.0)
  }

  test("frames in which no input changes allocate nothing, also in the interpreter (-Xint)") {
    val javaBin = java.nio.file.Paths.get(System.getProperty("java.home"), "bin", "java").toString
    val cp   = sys.props.getOrElse("scala-ee.test-classpath", System.getProperty("java.class.path"))
    val p    = new ProcessBuilder(javaBin, "-Xint", "-cp", cp, "com.anjunar.scalaee.property.pilots.saga.SagaAllocationProbe", "20000")
      .redirectErrorStream(true).start()
    val out  = scala.io.Source.fromInputStream(p.getInputStream).mkString
    assertEquals(p.waitFor(), 0, out)
    println(s"[saga] -Xint: ${out.linesIterator.mkString("; ")} (bytes over 20,000 unchanged frames; bytes per rebuilt frame; bytes per unchanged frame with an Int outside Integer's cache, without and with a comparison before the write)")
    val unchanged = out.linesIterator.collectFirst { case l if l.startsWith("unchanged ") => l.stripPrefix("unchanged ").toLong }
    assertEquals(unchanged, Some(0L), out)
    val guarded = out.linesIterator.collectFirst { case l if l.startsWith("guarded ") => l.stripPrefix("guarded ").toDouble }
    assertEquals(guarded, Some(0.0), out)
  }
