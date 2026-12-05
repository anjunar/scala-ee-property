package com.anjunar.scalaee.property.javafx

import scala.collection.mutable.ArrayBuffer
import scala.jdk.CollectionConverters.*

import javafx.beans.property.SimpleStringProperty
import javafx.beans.value.ChangeListener
import javafx.collections.ListChangeListener

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.javafx.conformance.ListWatch

/** The bridge's paths that the conformance program does not show line by line (docs/ARCHITECTURE.md 24.3 to 24.5).
  * `_root_.javafx`: the wildcard import of the core's package brings its sub-package `javafx` into scope (Q-P67).
  */
class BridgeSuite extends munit.FunSuite:

  private def records(o: Observable): Int =
    val rs = o.node.records
    if rs == null then 0 else rs.length

  test("an owner that refuses the subscription: the connection is torn down and the owner's exception thrown") {
    val refusing = new FxScope:
      def own(subscription: _root_.javafx.util.Subscription): Unit = throw IllegalStateException("refused")
      def checkThread(): Unit                               = ()
      def report(error: Throwable): Unit                    = throw AssertionError("reported", error)
    given FxScope = refusing
    val p = Property("p")
    intercept[IllegalStateException](p.asFxProperty)
    intercept[IllegalStateException](p.asObservable)
    intercept[IllegalStateException](ListProperty(1).asObservableList)
    assertEquals(records(p), 0)
    val q = Property("q")
    intercept[IllegalStateException](q.follow(SimpleStringProperty("s")))
    assert(!q.isBound, "follow left the property bound")
  }

  test("follow on a property that cannot be bound throws at the call and connects nothing") {
    val reports = ArrayBuffer.empty[Throwable]
    val scope   = FxScope.manual(reports += _)
    given FxScope = scope
    val source = Property("s")
    val p      = Property("p")
    p.bind(source)
    val fx = SimpleStringProperty("fx")
    intercept[PropertyException](p.follow(fx))
    scope.close()
    assertEquals(p.get, "s")
    assert(p.isBound, "the earlier binding is untouched")
    assert(reports.isEmpty)
  }

  test("a write from JavaFX that fails leaves JavaFX at the model's value and is reported (rule 9)") {
    val reports = ArrayBuffer.empty[Throwable]
    val scope   = FxScope.manual(reports += _)
    given FxScope = scope
    val source = Property("source")
    val target = Property("")
    target.bind(source)
    val fx     = target.asFxProperty
    val events = ArrayBuffer.empty[String]
    val l: ChangeListener[String] = (_, o, n) => events += s"$o -> $n"
    fx.addListener(l)
    fx.setValue("typed")
    assertEquals(fx.getValue, "source")
    // The bridge sets JavaFX back inside JavaFX's notification of "typed": a nested change. JavaFX's ExpressionHelper
    // then gives the listeners after the bridge the nested change first and the outer one with its new value read
    // afterwards, "source -> source"; JavaFX's own BidirectionalBinding reverts the same way.
    assertEquals(events.toList, List("typed -> source", "source -> source"))
    assert(reports.size == 1 && reports.head.isInstanceOf[BoundPropertyException])
    source.set("next")
    assertEquals(fx.getValue, "next")
    scope.close()
  }

  test("one JavaFX change per delivery, also for a drain with several rounds (rule 3)") {
    val scope = FxScope.manual(e => throw AssertionError("reported", e))
    given FxScope = scope
    val p      = Property(0)
    val obs    = p.asObservable
    val events = ArrayBuffer.empty[String]
    val l: ChangeListener[Int] = (_, o, n) => events += s"$o -> $n"
    obs.addListener(l)
    p.onChange((_, v) => if v < 3 then p.set(v + 1))
    p.set(1)
    assertEquals(events.toList, List("0 -> 1", "1 -> 2", "2 -> 3"))
    scope.close()
  }

  test("deliveries that JavaFX's change builder gets wrong reach JavaFX as one valid change (E-P74, Q-P68)") {
    val scope = FxScope.manual(e => throw AssertionError("reported", e))
    given FxScope = scope
    def check(initial: List[Int], expected: String)(ops: ListProperty[Int] => Unit): Unit =
      val l       = ListProperty.from(initial)
      val fx      = l.asObservableList
      val copy    = new java.util.ArrayList[Int](fx)
      val changes = ArrayBuffer.empty[String]
      fx.addListener(new ListChangeListener[Int]:
        def onChanged(c: ListChangeListener.Change[? <: Int]): Unit =
          changes += ListWatch.render(c)
          ListWatch.applyTo(copy, c)
      )
      Property.batch(ops(l))
      assertEquals(changes.toList, List(expected))
      assertEquals(copy.asScala.toList, l.snapshot.toList)
      assertEquals(fx.asScala.toList, l.snapshot.toList)
    // Two added elements, a permutation that separates them, a removal: JavaFX 25 to 27 throw NullPointerException.
    check(List(1, 3, 5), "{at 0 removed [1] added [0]; at 2 added [4]}") { l =>
      l.add(4); l.add(0); l.sortInPlace(); l.removeAt(1)
    }
    // Two additions, then the removal of the first added element: a wrong change from JavaFX 25 and 26.
    check(List(1, 2, 3), "{at 2 added [20]}") { l =>
      l.insertAll(1, List(10)); l.insertAll(3, List(20)); l.removeAt(1)
    }
    // A permutation with an addition; a move as a removal and an addition (24.5, the table).
    check(List(3, 1, 2), "{permuted 0..3 to [2,0,1]; at 0 added [0]}") { l => l.add(0); l.sortInPlace() }
    check(List(1, 2, 3, 4, 5, 6), "{at 1 added [5]; at 5 removed [5]}")(_.move(4, 1))
    scope.close()
  }

  test("a scope's subscriptions end once, in reverse order, also when one fails") {
    val ended = ArrayBuffer.empty[Int]
    val scope = FxScope.manual(_ => ())
    scope.own(() => ended += 1)
    scope.own(() => { ended += 2; throw IllegalStateException("2") })
    scope.own(() => ended += 3)
    val e = intercept[IllegalStateException](scope.close())
    assertEquals(e.getMessage, "2")
    scope.close()
    assertEquals(ended.toList, List(3, 2, 1))
  }
