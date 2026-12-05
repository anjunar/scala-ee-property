package com.anjunar.scalaee.property.javafx

import java.util.ArrayList

import scala.collection.mutable.ArrayBuffer

import javafx.collections.ListChangeListener
import munit.ScalaCheckSuite
import org.scalacheck.{Gen, Prop}

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.javafx.conformance.ListWatch

/** Criterion (1) of docs/ARCHITECTURE.md 24.7 and A-P14: for random sequences of the core's list operations, batches
  * and reentrant writes, a copy updated only from JavaFX's `ListChangeListener.Change`s equals the core's list when each
  * drain ends, and after each delivery; each delivery reaches JavaFX as at most one change, and as one when it changes
  * the list. The bridge computes the change itself (Q-P68): JavaFX's change builder fails on some deliveries (E-P74).
  *
  * Listeners on the list, in this order: a writer that removes every 13 (a reentrant write before the bridge), the
  * bridge, a checker with the bridge's baseline (it receives the same deliveries, right after the bridge), a writer
  * that shortens a list longer than 12 (a reentrant write after the bridge).
  */
class ListMirrorPropertySuite extends ScalaCheckSuite:

  override def scalaCheckTestParameters =
    super.scalaCheckTestParameters.withMinSuccessfulTests(1000).withMaxSize(40)

  enum Op:
    case Add(v: Int)
    case Insert(at: Int, vs: List[Int])
    case Update(at: Int, v: Int)
    case RemoveAt(at: Int)
    case RemoveRange(at: Int, n: Int)
    case Move(from: Int, to: Int)
    case Sort(descending: Boolean)
    case SetAll(vs: List[Int])
    case RemoveIf(odd: Boolean)
    case Clear
    case Batch(ops: List[Op])

  private val value  = Gen.choose(0, 15)
  private val values = Gen.choose(0, 6).flatMap(n => Gen.listOfN(n, value))
  private val pos    = Gen.choose(0, 1000)

  private val simple: Gen[Op] = Gen.frequency(
    4 -> value.map(Op.Add(_)),
    3 -> Gen.zip(pos, values).map(Op.Insert(_, _)),
    3 -> Gen.zip(pos, value).map(Op.Update(_, _)),
    3 -> pos.map(Op.RemoveAt(_)),
    2 -> Gen.zip(pos, Gen.choose(0, 4)).map(Op.RemoveRange(_, _)),
    3 -> Gen.zip(pos, pos).map(Op.Move(_, _)),
    3 -> Gen.oneOf(true, false).map(Op.Sort(_)),
    2 -> values.map(Op.SetAll(_)),
    1 -> Gen.oneOf(true, false).map(Op.RemoveIf(_)),
    1 -> Gen.const(Op.Clear)
  )
  private val op: Gen[Op] = Gen.frequency(
    5 -> simple,
    2 -> Gen.choose(2, 6).flatMap(n => Gen.listOfN(n, simple)).map(Op.Batch(_))
  )

  /** Positions are taken modulo the valid range, so that every operation applies to every list. */
  private def run(l: ListProperty[Int], o: Op): Unit = o match
    case Op.Add(v)       => l.add(v)
    case Op.Insert(a, vs) => l.insertAll(a % (l.size + 1), vs)
    case Op.Update(a, v) => if l.size > 0 then l.update(a % l.size, v)
    case Op.RemoveAt(a)  => if l.size > 0 then l.removeAt(a % l.size)
    case Op.RemoveRange(a, n) =>
      val from = a % (l.size + 1)
      l.removeRange(from, math.min(l.size, from + n))
    case Op.Move(f, t)   => if l.size > 0 then l.move(f % l.size, t % l.size)
    case Op.Sort(d)      => if d then l.sortInPlace()(using Ordering.Int.reverse) else l.sortInPlace()
    case Op.SetAll(vs)   => l.setAll(vs)
    case Op.RemoveIf(odd) => l.removeIf(v => (v % 2 == 1) == odd)
    case Op.Clear        => l.clear()
    case Op.Batch(ops)   => Property.batch(ops.foreach(run(l, _)))

  /** The steps of 7.3 applied to a buffer: what a listener of the core does with its changes. */
  private def applySteps(b: ArrayBuffer[Int], c: ListChange[Int]): Unit = c.steps.foreach {
    case ListStep.Inserted(i, es)     => b.insertAll(i, es)
    case ListStep.Removed(i, es)      => b.remove(i, es.size)
    case ListStep.Replaced(i, _, ns)  => ns.indices.foreach(k => b(i + k) = ns(k))
    case ListStep.Moved(f, t)         => b.insert(t, b.remove(f))
    case ListStep.Permuted(f, p)      =>
      val old = b.slice(f, f + p.size)
      p.indices.foreach(k => b(f + p(k)) = old(k))
  }

  private def javaList(b: collection.Seq[Int]): java.util.List[Int] =
    val a = new ArrayList[Int](b.size)
    b.foreach(a.add)
    a

  property("a copy kept from JavaFX's changes equals the list after every drain; one change per delivery (rule 3)") {
    Prop.forAll(values, Gen.choose(1, 25).flatMap(n => Gen.listOfN(n, op))) { (initial, ops) =>
      val l      = ListProperty.from(initial)
      val scope  = FxScope.manual(e => throw AssertionError("reported: " + e, e))
      val errors = ArrayBuffer.empty[String]
      l.onChange(_ => if l.contains(13) then l.removeIf(_ == 13))
      val fx        = l.asObservableList(using scope)
      var jfx       = 0
      val copy      = new ArrayList[Int](fx)
      val listener  = new ListChangeListener[Int]:
        def onChanged(c: ListChangeListener.Change[? <: Int]): Unit =
          jfx += 1
          ListWatch.applyTo(copy, c)
      fx.addListener(listener)
      val checked   = ArrayBuffer.from(l.snapshot)
      var seen      = 0
      var deliveries = 0
      l.onChange { c =>
        deliveries += 1
        val before = checked.toVector
        applySteps(checked, c)
        val n = jfx - seen
        seen = jfx
        if n > 1 then errors += s"delivery $deliveries reached JavaFX as $n changes: $c"
        if n == 0 && before != checked.toVector then errors += s"delivery $deliveries changed the list but reached JavaFX as no change: $c"
        if copy != javaList(checked) then errors += s"after delivery $deliveries the copy is $copy, the listener's state $checked: $c"
        if fx != javaList(checked) then errors += s"after delivery $deliveries the mirror is $fx, the listener's state $checked: $c"
      }
      l.onChange(_ => if l.size > 12 then l.removeRange(0, 2))
      ops.foreach { o =>
        run(l, o)
        val now = javaList(l.snapshot)
        if copy != now then errors += s"after $o the copy is $copy, the list $now"
        if fx != now then errors += s"after $o the mirror is $fx, the list $now"
      }
      scope.close()
      Prop(errors.isEmpty) :| errors.take(3).mkString("\n")
    }
  }
