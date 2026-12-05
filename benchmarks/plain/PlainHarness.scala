package com.anjunar.scalaee.property.plainbench

import com.anjunar.scalaee.property.*

/** The plain harness of 17.4 for the platforms JMH does not reach: a native image and Scala.js on Node.js (and the JVM,
  * for comparison with JMH). Information, not budget evidence: no forking, no blackhole, a fixed number of calls per
  * round, the median of nine rounds after five warm-up rounds. Every operation runs through the same loop and lambda
  * call, so the baseline rows include that overhead too.
  *
  * Run from the repository root (PowerShell, where scala-cli and native-image are on the path):
  *   scala-cli run -S 3.9.0 core/src/main/scala benchmarks/plain/PlainHarness.scala             (JVM)
  *   scala-cli run -S 3.9.0 core/src/main/scala benchmarks/plain/PlainHarness.scala --js --js-version 1.23.0 --js-mode release
  *   scala-cli --power package -S 3.9.0 core/src/main/scala benchmarks/plain/PlainHarness.scala --assembly -o target/plain.jar -f
  *   native-image --exact-reachability-metadata -jar target/plain.jar -o target/plain; target/plain.exe
  */
object PlainHarness:
  private var sink: Long = 0L
  private val A          = "a"
  private val B          = "b"

  private def loop(n: Int, op: Int => Unit): Unit =
    var i = 0
    while i < n do
      op(i)
      i += 1

  private def run(name: String, n: Int, perCall: Int)(op: Int => Unit): Unit =
    var r = 0
    while r < 5 do
      loop(n, op)
      r += 1
    val times = new Array[Double](9)
    r = 0
    while r < 9 do
      val t0 = System.nanoTime()
      loop(n, op)
      times(r) = (System.nanoTime() - t0).toDouble / (n.toDouble * perCall)
      r += 1
    java.util.Arrays.sort(times)
    def f(d: Double): String = (math.round(d * 100) / 100.0).toString
    println(s"$name: median ${f(times(4))} ns/op (min ${f(times(0))}, max ${f(times(8))})")

  final class Holder(var value: AnyRef)

  def main(args: Array[String]): Unit =
    println(s"platform: ${System.getProperty("java.vm.name", "unknown")}")
    val n = 2000000

    val holder = Holder(A)
    run("baseline field read", n, 1)(_ => sink += holder.value.hashCode)
    val source = Property(A)
    run("B-P1 get on a source", n, 1)(_ => sink += source.get.hashCode)

    run("baseline field write", n, 1)(i => holder.value = if (i & 1) == 0 then A else B)
    val unobserved = Property(A)
    run("B-P2 set, unobserved, effective", n, 1)(i => unobserved.set(if (i & 1) == 0 then A else B))
    run("B-P2 set, unobserved, suppressed", n, 1)(_ => unobserved.set(unobserved.get))

    val observed = Property(A)
    observed.onChange((_, _) => sink += 1)
    run("B-P3 set with one change listener", n, 1)(i => observed.set(if (i & 1) == 0 then A else B))

    val props = Array.fill(1000)(Property(A))
    props.foreach(_.onChange((_, _) => sink += 1))
    run("B-P4 set in a batch of 1,000 observed (per write)", n / 1000, 1000) { i =>
      val v = if (i & 1) == 0 then A else B
      Property.batch {
        var k = 0
        while k < props.length do
          props(k).set(v)
          k += 1
      }
    }

    val a   = Property(1)
    val b   = Property(3)
    val hot = computed { a() + b() }
    hot.onChange((_, _) => sink += 1)
    run("B-P5 write re-evaluating a hot computed", n, 1)(i => a.set(1 + (i & 1)))

    val s         = Property(1)
    val unchanged = computed { s() + b() }
    unchanged.get
    run("B-P9 get on a cold computed, unchanged", n, 1)(_ => sink += unchanged.get)

    val x = Property(A)
    val y = Property(A)
    x.bindBidirectional(y)
    run("B-P12 write to a bidirectionally bound property", n, 1)(i => x.set(if (i & 1) == 0 then A else B))

    val boundSource = Property(A)
    val bound       = Property(B)
    bound.bind(boundSource)
    run("B-P13 get on a cold bound property", n, 1)(_ => sink += bound.get.hashCode)

    // Phase 2: collections, each with one change listener (B-P6, B-P7, B-P8, B-P11).
    val list = ListProperty.from(Seq.tabulate(1000)(i => s"e$i"))
    list.onChange(c => sink += c.steps.length)
    run("B-P6 list add and removeAt(last), 1,000 elements (per pair)", n / 2, 1) { _ =>
      list.add(A)
      list.removeAt(list.size - 1)
    }
    val base   = Vector.tabulate(100)(i => s"e$i")
    val middle = Vector.tabulate(100)(i => if i >= 33 && i < 66 then s"m$i" else base(i))
    val target = ListProperty.from(base)
    target.onChange(c => sink += c.steps.length)
    run("B-P7 list setAll of 100, middle third replaced (per call)", n / 20, 1)(i => target.setAll(if (i & 1) == 0 then middle else base))
    val withListeners = ListProperty(A)
    var l             = 0
    while l < 10 do
      withListeners.onChange(_ => sink += 1)
      l += 1
    val registered: ListChange[String] => Unit = _ => sink += 1
    run("B-P8 register and close with 10 listeners present", n / 2, 1)(_ => withListeners.onChange(registered).close())
    val set = SetProperty.from(Seq.tabulate(1000)(i => s"e$i"))
    set.onChange(c => sink += c.added.length)
    run("B-P11 set add and remove, 1,000 elements (per pair)", n / 2, 1) { _ =>
      set.add(A)
      set.remove(A)
    }
    val map = MapProperty.from(Seq.tabulate(1000)(i => s"e$i" -> A))
    map.onChange(c => sink += c.steps.length)
    run("B-P11 map put replacing a value, 1,000 entries", n / 2, 1)(i => map.put("e0", if (i & 1) == 0 then B else A))

    println(s"(sink $sink)")
