package com.anjunar.scalaee.property

import scala.collection.mutable.ArrayBuffer

import munit.ScalaCheckSuite
import org.scalacheck.{Gen, Prop}

import com.anjunar.scalaee.property.internal.Context

/** Layer L3 of 22.1 for scalars (22.3): random operation sequences over a graph of sources, computed values (with
  * conditional dependencies) and bound properties; random batch boundaries; listeners registered and closed at random
  * points; `skipPending()`; reentrant writes from listeners (to a later source, and self-normalising ones).
  *
  * Oracles: G1 at every event (it starts where the listener's previous event ended, or at its registration or skip);
  * no event without a change; no closed listener called; inside a listener, every derived value read with `get` equals
  * the value recomputed from the sources (no glitch, 8.4); at the end of every top-level operation (the drain has
  * ended): G2 for every open listener, every derived and bound value equals the oracle, and the context is empty.
  */
class PropagationPropertySuite extends ScalaCheckSuite:

  override def scalaCheckTestParameters =
    super.scalaCheckTestParameters.withMinSuccessfulTests(1000).withMaxSize(60)

  private val S = 4 // sources 0 until S
  private val C = 5 // computed values S until S + C
  private val B = 2 // bound properties S + C until S + C + B
  private val N = S + C + B

  enum Shape:
    case Sum(a: Int, b: Int)
    case Cond(a: Int, b: Int, c: Int)
    case Scale(a: Int)

  enum Op:
    case Write(target: Int, value: Int)
    case Batch(ops: List[Op])
    case Listen(target: Int, reentrant: Int) // reentrant: -1 none; == target: self-normalising; > target: write it
    case Close(listener: Int)
    case Skip(listener: Int)
    case Read(target: Int)
    case Bind(j: Int, source: Int)
    case Unbind(j: Int)

  private def genShape(k: Int): Gen[Shape] =
    val dep = Gen.choose(0, S + k - 1)
    Gen.oneOf(
      Gen.zip(dep, dep).map(Shape.Sum.apply),
      Gen.zip(dep, dep, dep).map(Shape.Cond.apply),
      dep.map(Shape.Scale.apply)
    )

  private val genShapes: Gen[Vector[Shape]] =
    (0 until C).foldLeft(Gen.const(Vector.empty[Shape]))((acc, k) => acc.flatMap(v => genShape(k).map(v :+ _)))

  private val genWritable: Gen[Int] = Gen.frequency(5 -> Gen.choose(0, S - 1), 1 -> Gen.choose(S + C, N - 1))

  private def genOp(depth: Int): Gen[Op] =
    val simple = Gen.frequency(
      8 -> Gen.zip(genWritable, Gen.choose(0, 3)).map(Op.Write.apply),
      3 -> Gen.choose(0, N - 1).flatMap { t =>
        val re = if t < S then Gen.frequency(3 -> Gen.const(-1), 1 -> Gen.const(t), 1 -> Gen.choose(t, S - 1)) else Gen.const(-1)
        re.map(r => Op.Listen(t, r))
      },
      1 -> Gen.choose(0, 40).map(Op.Close.apply),
      1 -> Gen.choose(0, 40).map(Op.Skip.apply),
      1 -> Gen.choose(0, N - 1).map(Op.Read.apply),
      1 -> Gen.zip(Gen.choose(0, B - 1), Gen.choose(0, S + C - 1)).map(Op.Bind.apply),
      1 -> Gen.choose(0, B - 1).map(Op.Unbind.apply)
    )
    if depth >= 2 then simple
    else Gen.frequency(6 -> simple, 1 -> Gen.choose(1, 6).flatMap(n => Gen.listOfN(n, genOp(depth + 1))).map(Op.Batch.apply))

  private val genOps: Gen[List[Op]] = Gen.sized(n => Gen.choose(1, math.max(1, n)).flatMap(k => Gen.listOfN(k, genOp(0))))

  /** One run: the graph, its oracle and the recorded violations. */
  private final class Harness(shapes: Vector[Shape]):
    val failures                             = ArrayBuffer.empty[String]
    val sources: Vector[Property[Int]]       = Vector.fill(S)(Property(0))
    val computeds                            = ArrayBuffer.empty[ReadOnlyProperty[Int]]
    val bound: Vector[Property[Int]]         = Vector.fill(B)(Property(0))
    val boundTo                              = Array.fill(B)(-1)
    val own                                  = Array.fill(B)(0)

    def node(i: Int): ReadOnlyProperty[Int] =
      if i < S then sources(i) else if i < S + C then computeds(i - S) else bound(i - S - C)

    for sh <- shapes do
      computeds += (sh match
        case Shape.Sum(a, b)     => computed { (node(a)() + node(b)()) % 5 }
        case Shape.Cond(a, b, c) => computed { if node(a)() % 2 == 0 then node(b)() else node(c)() }
        case Shape.Scale(a)      => computed { node(a)() * 3 % 7 }
      )

    /** The oracle: every value recomputed from the sources. */
    def expected(i: Int): Int =
      if i < S then sources(i).get
      else if i < S + C then
        shapes(i - S) match
          case Shape.Sum(a, b)     => (expected(a) + expected(b)) % 5
          case Shape.Cond(a, b, c) => if expected(a) % 2 == 0 then expected(b) else expected(c)
          case Shape.Scale(a)      => expected(a) * 3 % 7
      else
        val j = i - S - C
        if boundTo(j) >= 0 then expected(boundTo(j)) else own(j)

    final class Listener(val id: Int, val target: Int, reentrant: Int):
      var last: Int          = node(target).get
      var open: Boolean      = true
      var sub: Subscription  = null

      def event(o: Int, n: Int): Unit =
        if !open then failures += s"closed listener $id on $target called with ($o, $n)"
        if o != last then failures += s"G1: listener $id on $target got ($o, $n), last saw $last"
        if o == n then failures += s"listener $id on $target got an event without a change ($o, $n)"
        last = n
        var i = 0
        while i < N do
          val g = node(i).get
          if g != expected(i) then failures += s"glitch: inside listener $id, node $i get=$g expected ${expected(i)}"
          i += 1
        if reentrant == target then sources(target).set(math.min(n, 2))
        else if reentrant > target then sources(reentrant).set((n + 1) % 4)

    val listeners = ArrayBuffer.empty[Listener]

    def exec(op: Op): Unit = op match
      case Op.Write(t, v) =>
        if t < S then sources(t).set(v)
        else
          val j = t - S - C
          if boundTo(j) >= 0 then
            try
              bound(j).set(v)
              failures += s"a write to bound property $j did not throw"
            catch case _: BoundPropertyException => ()
          else
            own(j) = v // before the write: its listeners run inside it
            bound(j).set(v)
      case Op.Batch(ops) => Property.batch(ops.foreach(exec))
      case Op.Listen(t, r) =>
        val l = Listener(listeners.size, t, r)
        listeners += l
        l.sub = node(t).onChange((o, n) => l.event(o, n))
        l.last = node(t).get
      case Op.Close(i) =>
        if listeners.nonEmpty then
          val l = listeners(i % listeners.size)
          l.sub.close()
          l.open = false
      case Op.Skip(i) =>
        if listeners.nonEmpty then
          val l = listeners(i % listeners.size)
          l.sub.skipPending()
          if l.open then l.last = node(l.target).get
      case Op.Read(t) =>
        val g = node(t).get
        if g != expected(t) then failures += s"read of node $t: get=$g expected ${expected(t)}"
      case Op.Bind(j, s) =>
        if boundTo(j) >= 0 then
          try
            bound(j).bind(node(s))
            failures += s"rebinding bound property $j did not throw"
          catch case _: PropertyException => ()
        else
          boundTo(j) = s // before the binding: its drain runs inside it
          bound(j).bind(node(s))
      case Op.Unbind(j) =>
        if boundTo(j) >= 0 then own(j) = expected(boundTo(j))
        boundTo(j) = -1
        bound(j).unbind()

    def checkAtDrainEnd(after: Op): Unit =
      if !Context.current.isIdle then failures += s"context not empty after $after"
      for l <- listeners if l.open do
        val now = node(l.target).get
        if now != l.last then failures += s"G2: listener ${l.id} on ${l.target} last saw ${l.last}, get=$now after $after"
      var i = 0
      while i < N do
        val g = node(i).get
        if g != expected(i) then failures += s"node $i get=$g expected ${expected(i)} after $after"
        i += 1

  property("G1, G2, no closed listener called, derived values equal the oracle, no glitches") {
    Prop.forAll(genShapes, genOps) { (shapes, ops) =>
      val h = Harness(shapes)
      for op <- ops do
        h.exec(op)
        h.checkAtDrainEnd(op)
      Prop(h.failures.isEmpty) :| h.failures.take(5).mkString("; ")
    }
  }
