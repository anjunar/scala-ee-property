package com.anjunar.scalaee.property.resolution

import java.lang.management.ManagementFactory

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.model.paths.User

/** A cached resolution allocates nothing (criterion (4) of 23.10; B-P14), measured with the allocation counter of the
  * running thread (`com.sun.management.ThreadMXBean`, test code only); `main` runs in a second JVM with `-Xint` too, so
  * that the result does not depend on the JIT removing allocations.
  */
object PathAllocationProbe:
  private val threads = ManagementFactory.getThreadMXBean.asInstanceOf[com.sun.management.ThreadMXBean]

  /** Bytes this thread allocated over `n` cached resolutions of three paths, after `warmUp` of them. */
  def cached(warmUp: Int, n: Int): Long =
    val resolver = PropertyResolver()
    val paths    = Array[PropertyPath[?, ?]](PropertyPath[User](_.name), PropertyPath[User](_.addresses.each.city),
      PropertyPath[User](_.manager.get.home.get.street))
    paths.foreach(p => resolver.resolve(p))
    var sink = 0
    var i    = 0
    while i < warmUp do { sink += resolver.resolve(paths(i % 3)).steps.size; i += 1 }
    val before = threads.getCurrentThreadAllocatedBytes
    i = 0
    while i < n do { sink += resolver.resolve(paths(i % 3)).steps.size; i += 1 }
    val bytes = threads.getCurrentThreadAllocatedBytes - before
    if sink == 42 then println("unlikely")
    bytes

  def main(args: Array[String]): Unit = println(s"cached ${cached(10000, args.headOption.map(_.toInt).getOrElse(100000))}")

class PathAllocationSuite extends munit.FunSuite:
  test("a cached resolution allocates nothing per call") {
    // With the JIT, a run sometimes counts a few dozen bytes once (compilation, not the calls: 48 bytes over 1,000,000
    // calls in one run, 0 in others); the interpreter run below checks exactly 0.
    val bytes = PathAllocationProbe.cached(300000, 1000000)
    println(s"[paths] 1,000,000 cached resolutions allocated $bytes bytes")
    assert(bytes < 1000, s"$bytes bytes over 1,000,000 cached resolutions")
  }

  test("a cached resolution allocates nothing, also in the interpreter (-Xint)") {
    val javaBin = java.nio.file.Paths.get(System.getProperty("java.home"), "bin", "java").toString
    val cp      = sys.props.getOrElse("scala-ee.test-classpath", fail("scala-ee.test-classpath is not set"))
    val p       = new ProcessBuilder(javaBin, "-Xint", "-cp", cp, "com.anjunar.scalaee.property.resolution.PathAllocationProbe", "20000")
      .redirectErrorStream(true).start()
    val out     = scala.io.Source.fromInputStream(p.getInputStream).mkString
    assertEquals(p.waitFor(), 0, out)
    println(s"[paths] -Xint: ${out.linesIterator.filter(_.startsWith("cached ")).mkString} (bytes over 20,000 cached resolutions)")
    assertEquals(out.linesIterator.collectFirst { case l if l.startsWith("cached ") => l.stripPrefix("cached ").toLong }, Some(0L), out)
  }
