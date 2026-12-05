package com.anjunar.scalaee.property.javafx

import java.lang.ref.WeakReference

import javafx.beans.property.{SimpleDoubleProperty, SimpleStringProperty}

import com.anjunar.scalaee.property.*

/** Criterion (3) of docs/ARCHITECTURE.md 24.7 and rule 8 of 24.5, on the JVM: lifetimes come from the owner, never
  * from the garbage collector. While a scope is open, the model holds its adapters; when it ends, dropped adapters are
  * unreachable from the model, the model is unreachable from JavaFX, no listener of the bridge remains and a derived
  * value seen only through the bridge is cold.
  */
class LeakSuite extends munit.FunSuite:

  private def collected(ref: WeakReference[?]): Boolean =
    var i = 0
    while ref.get != null && i < 100 do
      System.gc()
      Thread.sleep(10)
      i += 1
    ref.get == null

  private def records(o: Observable): Int =
    val rs = o.node.records
    if rs == null then 0 else rs.length

  private def failOnReport: FxScope & AutoCloseable = FxScope.manual(e => throw AssertionError("reported", e))

  // The connections are made in methods of their own: a local variable of a frame that is still running (the
  // interpreter's in particular) keeps its object reachable, whatever the code does next.

  private def adapters(sum: ReadOnlyProperty[Int], a: Property[Int], l: ListProperty[Int], f: Property[String],
                       t: Property[String], flag: Property[Boolean])(using FxScope): Seq[WeakReference[AnyRef]] =
    Seq(
      WeakReference(sum.asObservable),
      WeakReference(sum.asObservableInteger),
      WeakReference(l.asObservableList),
      WeakReference(f.asFxProperty),
      WeakReference(a.asFxIntegerProperty),
      WeakReference(flag.asFxBooleanProperty),
      WeakReference(followed(t))
    )

  private def followed(t: Property[String])(using FxScope): AnyRef =
    val s = SimpleStringProperty("s")
    t.follow(s)
    s

  private def models(control: SimpleStringProperty, label: SimpleStringProperty, slider: SimpleDoubleProperty,
                     keep: AnyRef => Unit)(using FxScope): Seq[WeakReference[AnyRef]] =
    val text = Property("x")
    control.bindBidirectional(text.asFxProperty)
    val zoom = Property(0.0)
    zoom.followDouble(slider)
    val items = ListProperty(1, 2, 3)
    keep(items.asObservableList)
    val shown = Property(5)
    label.bind(computed { shown().toString }.asObservable)
    // The models' state, not their wrappers: a node is what a listener or a binding would keep.
    Seq(WeakReference(text.node), WeakReference(zoom.node), WeakReference(items.node), WeakReference(shown.node))

  test("while the scope is open the model holds its adapters; when it ends they are unreachable from the model") {
    val a    = Property(1)
    val sum  = computed { a() * 2 }
    val l    = ListProperty(1, 2)
    val f    = Property("f")
    val t    = Property("t")
    val flag = Property(true)
    val scope = failOnReport
    val refs  = adapters(sum, a, l, f, t, flag)(using scope)
    assert(sum.node.hot, "a derived value seen through the bridge is hot")
    assert(!collected(refs.head), "an adapter of an open scope must stay reachable: the model holds it")
    scope.close()
    refs.zipWithIndex.foreach((r, i) => assert(collected(r), s"adapter $i is still reachable after the scope ended"))
    assert(!sum.node.hot, "the derived value is cold again")
    assertEquals(Seq(records(sum), records(a), records(l), records(f), records(flag)), Seq(0, 0, 0, 0, 0))
    assert(!t.isBound)
    a.set(2)
    assertEquals(sum.get, 4)
  }

  test("when the scope ends JavaFX holds no reference to the model") {
    val control = SimpleStringProperty("")
    val label   = SimpleStringProperty("")
    val slider  = SimpleDoubleProperty(1.0)
    var mirror: AnyRef = null
    val scope = failOnReport
    val refs  = models(control, label, slider, mirror = _)(using scope)
    assert(!collected(refs(0)), "while the scope is open, its connections keep the model")
    scope.close()
    refs.zipWithIndex.foreach((r, i) => assert(collected(r), s"model $i is still reachable from JavaFX after the scope ended"))
    assert(mirror != null && control != null && label != null && slider != null)
  }
