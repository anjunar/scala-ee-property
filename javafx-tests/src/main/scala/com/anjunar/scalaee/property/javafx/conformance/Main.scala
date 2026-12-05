package com.anjunar.scalaee.property.javafx.conformance

import javafx.beans.InvalidationListener
import javafx.beans.property.{SimpleBooleanProperty, SimpleDoubleProperty, SimpleIntegerProperty, SimpleLongProperty,
  SimpleObjectProperty, SimpleStringProperty}
import javafx.beans.value.ChangeListener
import javafx.collections.FXCollections

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.javafx.*

/** The JavaFX bridge's conformance program (docs/ARCHITECTURE.md 24.7, criterion 2): one scenario per rule of 24.5 and
  * per element of 24.3 and 24.4, each printed as `=== <name>` and its numbered event log, compared with
  * javafx-tests/golden/ on HotSpot and in a native image (javafxCheck). Needs javafx-base only, neither JavaFX's toolkit
  * nor a display (A-P15).
  */
object Main:
  def main(args: Array[String]): Unit =
    val scenarios: Seq[(String, Log => Unit)] = Seq(
      "scope-manual"              -> scopeManual,
      "rule-01-model-wins"        -> modelWins,
      "rule-02-no-echo"           -> noEcho,
      "rule-03-one-change"        -> oneChange,
      "rule-04-list-steps"        -> listSteps,
      "rule-05-read-only-list"    -> readOnlyList,
      "rule-06-null"              -> nullAtTheCrossing,
      "rule-07-follow"            -> follow,
      "rule-08-no-leaks"          -> noLeaks,
      "rule-09-exceptions"        -> exceptions,
      "rule-10-equality"          -> equality,
      "rule-11-no-thread-changes" -> noThreadChanges,
      "typed-variants"            -> typedVariants
    )
    for (name, body) <- scenarios do
      println(s"=== $name")
      body(new Log)

  /** The listeners registered on an observable of the core (its records). */
  private def records(o: Observable): Int =
    val rs = o.node.records
    if rs == null then 0 else rs.length

  /** The JavaFX list equals the model's list, element by element. */
  private def sameAs[T](fx: java.util.List[T], l: ReadOnlyListProperty[T]): Boolean =
    fx.size == l.size && (0 until l.size).forall(i => fx.get(i) == l(i))

  /** 24.4: `FxScope.manual`: reverse order, failures, ownership after close, the owner's thread. */
  def scopeManual(log: Log): Unit =
    val scope = FxScope.manual(e => log(s"report: ${Ex(e)}"))
    scope.own(() => log("end 1"))
    scope.own(() => log("end 2"))
    scope.own(() => { log("end 3 throws"); throw Boom(3) })
    scope.own(() => { log("end 4 throws"); throw Boom(4) })
    log(s"checkThread on the owner's thread: ${Ex.of(scope.checkThread())}")
    var other = ""
    onOtherThread("worker") { other = Ex.of(scope.checkThread()) }
    log(s"checkThread on another thread: $other")
    val p = Property(1)
    onOtherThread("worker") { other = Ex.of(p.asObservable(using scope)) }
    log(s"a connection made on another thread: $other; listeners on the model: ${records(p)}")
    onOtherThread("worker") { other = Ex.of(scope.close()) }
    log(s"close on another thread: $other")
    log(s"close: ${Ex.of(scope.close())}")
    log(s"close again: ${Ex.of(scope.close())}")
    scope.own(() => log("end 5, owned after close, ended at once"))
    scope.report(Boom(6))
    val q   = Property("q")
    val obs = q.asObservable(using scope)
    log(s"a connection made after close: ${Fmt(obs.getValue)}; listeners on the model: ${records(q)}")

  /** 24.5, rule 1: an adapter starts with the model's value; a control bound with `bindBidirectional` adopts it. */
  def modelWins(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val name    = Property("model")
    val fx      = name.asFxProperty
    val control = SimpleStringProperty("control")
    control.bindBidirectional(fx)
    log(s"text: control ${Fmt(control.get)}, bridge ${Fmt(fx.getValue)}, model ${Fmt(name.get)}")
    log.check(control.get == "model" && name.get == "model", "the control adopted the model's text")
    val count   = Property(42)
    val spinner = SimpleIntegerProperty(0)
    spinner.bindBidirectional(count.asFxIntegerProperty)
    log(s"number: control ${spinner.get}, model ${count.get}")
    log.check(spinner.get == 42 && count.get == 42, "the control adopted the model's number")
    val label = SimpleStringProperty("label")
    label.bind(computed { name() + "!" }.asObservable)
    log(s"bound label: ${Fmt(label.get)}")
    name.set("changed")
    log(s"after a model write: control ${Fmt(control.get)}, label ${Fmt(label.get)}")
    scope.close()

  /** 24.5, rule 2: a value from JavaFX is written into the model and not carried back; a model listener's correction
    * reaches the control; a JavaFX listener that changes the value during the bridge's own write is a change from
    * JavaFX.
    */
  def noEcho(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val text = Property("")
    text.onChange((o, n) => log(s"model ${Fmt(o)} -> ${Fmt(n)}"))
    val fx      = text.asFxProperty
    var fxCalls = 0
    val count: ChangeListener[String] = (_, _, _) => fxCalls += 1
    fx.addListener(count)
    logChanges(log, "bridge", fx)
    val control = SimpleStringProperty("")
    control.bindBidirectional(fx)
    logChanges(log, "control", control)
    log("control.set(\"typed\")")
    control.set("typed")
    log.check(text.get == "typed" && fxCalls == 1, "the model has the typed text; the bridge's property changed once")
    text.onChange((_, n) => if n != n.trim then text.set(n.trim))
    log("control.set(\"  padded  \") with a model listener that trims")
    control.set("  padded  ")
    // Q-P69: the correction arrives while JavaFX's BidirectionalBinding still writes, and the binding ignores it (E-P75).
    log(s"model ${Fmt(text.get)}, bridge ${Fmt(fx.getValue)}, control ${Fmt(control.get)}")
    log.check(text.get == "padded" && fx.getValue == "padded" && control.get == "  padded  ",
      "the correction reached the bridge's property; the control bound with bindBidirectional keeps the typed text")
    val upper: ChangeListener[String] = (_, _, n) => if n != null && n != n.toUpperCase then fx.setValue(n.toUpperCase)
    fx.addListener(upper)
    log("text.set(\"model write\") with a JavaFX listener that upper-cases")
    text.set("model write")
    log(s"model ${Fmt(text.get)}, bridge ${Fmt(fx.getValue)}, control ${Fmt(control.get)}")
    log.check(text.get == "MODEL WRITE" && fx.getValue == "MODEL WRITE" && control.get == "MODEL WRITE",
      "the JavaFX listener's change reached the model")
    scope.close()

  /** 24.5, rule 3: one delivery, one JavaFX change; a batch's net value; a drain's further delivery. */
  def oneChange(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val n   = Property(0)
    val obs = n.asObservable
    logInvalidations(log, "value", obs)
    logChanges(log, "value", obs)
    log("batch: 1, 2, 3")
    Property.batch {
      n.set(1)
      n.set(2)
      n.set(3)
    }
    n.onChange((_, v) => if v == 5 then n.set(10))
    log("set 5, a later listener writes 10")
    n.set(5)
    log.check(obs.getValue == 10, "the value of the last delivery is 10")
    val items = ListProperty(1, 2, 3)
    val watch = ListWatch(log, "items", items.asObservableList)
    log("batch: add 4, remove at 0, insert 9 at 0")
    Property.batch {
      items.add(4)
      items.removeAt(0)
      items.insert(0, 9)
    }
    log.check(watch.changes == 1 && sameAs(watch.copy, items), "one JavaFX change; the copy equals the model")
    scope.close()

  /** 24.5, rule 4 and its table: every step, alone and mixed in one delivery. A-P14 does not hold (E-P74): a delivery
    * is cut before each permutation that follows another step, and then reaches JavaFX as consecutive changes.
    */
  def listSteps(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val l  = ListProperty("a", "b", "c", "d", "e")
    val fx = l.asObservableList
    val w  = ListWatch(log, "list", fx)
    def step(what: String)(body: => Unit): Unit =
      log(what)
      val before = w.changes
      body
      log(s"model ${Fmt(l.snapshot)}; JavaFX changes: ${w.changes - before}")
      log.check(sameAs(fx, l) && sameAs(w.copy, l), "the mirror and the copy kept from JavaFX's changes equal the model")
    step("add f")(l.add("f"))
    step("insert x, y at 1")(l.insertAll(1, Seq("x", "y")))
    step("update 0 to A")(l.update(0, "A"))
    step("remove range 1 until 3")(l.removeRange(1, 3))
    step("move 0 to 3")(l.move(0, 3))
    step("move 4 to 1")(l.move(4, 1))
    step("sort")(l.sortInPlace())
    step("setAll b, c, z, a")(l.setAll(Seq("b", "c", "z", "a")))
    step("batch: add q, sort, remove at 0, insert m at 2, sort") {
      Property.batch {
        l.add("q")
        l.sortInPlace()
        l.removeAt(0)
        l.insert(2, "m")
        l.sortInPlace()
      }
    }
    step("batch: sort descending, add 0, move 0 to 2, update 1 to k") {
      Property.batch {
        l.sortInPlace()(using Ordering[String].reverse)
        l.add("0")
        l.move(0, 2)
        l.update(1, "k")
      }
    }
    step("batch: insert n at 0, remove it again") {
      Property.batch {
        l.insert(0, "n")
        l.removeAt(0)
      }
    }
    step("removeIf < m")(l.removeIf(_ < "m"))
    step("clear")(l.clear())
    scope.close()

  /** 24.5, rule 5: JavaFX's mutators throw; the mirror and the model are unchanged. */
  def readOnlyList(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val l  = ListProperty("c", "a", "b")
    val fx = l.asObservableList
    val attempts: Seq[(String, () => Any)] = Seq(
      "add"               -> (() => fx.add("x")),
      "add at"            -> (() => fx.add(0, "x")),
      "addAll"            -> (() => fx.addAll(java.util.List.of("x", "y"))),
      "addAll varargs"    -> (() => fx.addAll("x", "y")),
      "addAll at"         -> (() => fx.addAll(0, java.util.List.of("x"))),
      "set"               -> (() => fx.set(0, "x")),
      "remove at"         -> (() => fx.remove(0)),
      "remove element"    -> (() => fx.remove("a")),
      "remove range"      -> (() => fx.remove(0, 1)),
      "removeAll"         -> (() => fx.removeAll(java.util.List.of("a"))),
      "removeAll none"    -> (() => fx.removeAll(java.util.List.of("q"))),
      "retainAll"         -> (() => fx.retainAll(java.util.List.of("a"))),
      "removeIf"          -> (() => fx.removeIf(_ == "q")),
      "replaceAll"        -> (() => fx.replaceAll(_.toUpperCase)),
      "sort"              -> (() => fx.sort(null)),
      "FXCollections.sort" -> (() => FXCollections.sort(fx)),
      "setAll"            -> (() => fx.setAll(java.util.List.of("x"))),
      "setAll varargs"    -> (() => fx.setAll("x")),
      "clear"             -> (() => fx.clear()),
      "iterator remove"   -> (() => { val i = fx.iterator(); i.next(); i.remove() }),
      "subList clear"     -> (() => fx.subList(0, 1).clear())
    )
    for (name, attempt) <- attempts do log(s"$name: ${Ex.of(attempt())}")
    log(s"mirror ${Fmt(fx)}, model ${Fmt(l.snapshot)}")
    log.check(sameAs(fx, l) && l.snapshot == Vector("c", "a", "b"), "nothing changed")
    scope.close()

  /** 24.5, rule 6: `None` is `null` in the nullable variants; elsewhere a `null` passes unchanged. */
  def nullAtTheCrossing(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val selected = Property[Option[String]](None)
    val obs      = selected.asNullableObservable
    log(s"None as a JavaFX value: ${Fmt(obs.getValue)}")
    selected.set(Some("a"))
    log(s"Some(\"a\") as a JavaFX value: ${Fmt(obs.getValue)}")
    val fx = selected.asNullableFxProperty
    fx.setValue(null)
    log(s"null from JavaFX: model ${Fmt(selected.get)}, observable ${Fmt(obs.getValue)}")
    fx.setValue("b")
    log(s"\"b\" from JavaFX: model ${Fmt(selected.get)}")
    selected.set(None)
    log(s"None from the model: JavaFX ${Fmt(fx.getValue)}")
    val plain = Property[String](null)
    log(s"a null in a Property[String] passes unchanged: ${Fmt(plain.asObservable.getValue)}")
    val source   = SimpleObjectProperty[String]("x")
    val followed = Property[Option[String]](None)
    followed.followNullable(source)
    log(s"followNullable: ${Fmt(followed.get)}")
    source.set(null)
    log(s"followNullable after null: ${Fmt(followed.get)}")
    val text = SimpleStringProperty("t")
    val raw  = Property("")
    raw.follow(text)
    text.set(null)
    log(s"follow passes a null unchanged: ${Fmt(raw.get)}")
    scope.close()

  /** 24.5, rule 7 and 24.3: `follow` binds the property; when the scope ends it is unbound and keeps its value. */
  def follow(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val zoom   = Property(1.0)
    val slider = SimpleDoubleProperty(2.5)
    zoom.onChange((o, n) => log(s"zoom $o -> $n"))
    zoom.followDouble(slider)
    log(s"zoom ${zoom.get}, bound ${zoom.isBound}")
    log(s"zoom.set(3.0): ${Ex.of(zoom.set(3.0))}")
    slider.set(4.0)
    val spinner = SimpleObjectProperty[Integer](Integer.valueOf(7))
    val count   = Property(0)
    count.followInteger(spinner)
    log(s"count ${count.get}")
    spinner.set(null)
    log(s"count after null ${count.get} (JavaFX's IntegerProperty.bind gives 0 too)")
    val big = Property(0L)
    big.followLong(SimpleLongProperty(1L << 40))
    log(s"long ${big.get}")
    val flag = Property(false)
    flag.followBoolean(SimpleBooleanProperty(true))
    log(s"flag ${flag.get}")
    val name = Property("a")
    name.follow(SimpleStringProperty("b"))
    log(s"name ${Fmt(name.get)}; follow again: ${Ex.of(name.follow(SimpleStringProperty("c")))}; name ${Fmt(name.get)}")
    scope.close()
    log(s"after close: zoom ${zoom.get}, bound ${zoom.isBound}")
    slider.set(5.0)
    log(s"slider 5.0 after close: zoom ${zoom.get}")
    zoom.set(6.0)
    log.check(zoom.get == 6.0 && !name.isBound && name.get == "b", "unbound, last values kept, writable again")

  /** 24.5, rule 8: while open, one listener per connection; a derived value seen only through the bridge is hot; when
    * the scope ends, no listener of the bridge remains on either side and the derived value is cold again.
    */
  def noLeaks(log: Log): Unit =
    val a   = Property(1)
    val b   = Property(2)
    val sum = computed { a() + b() }
    val l   = ListProperty(1, 2)
    val f   = Property("f")
    val t   = Property("t")
    log(s"before: sum hot ${sum.node.hot}")
    val scope = scopeFor(log)
    given FxScope = scope
    val obs    = sum.asObservableInteger
    val fxList = l.asObservableList
    val fx     = f.asFxProperty
    val source = SimpleStringProperty("s")
    t.follow(source)
    log(s"open: sum hot ${sum.node.hot}, listeners on sum ${records(sum)}, on the list ${records(l)}, on f ${records(f)}")
    a.set(5)
    log(s"observable ${obs.get}")
    scope.close()
    log(s"closed: sum hot ${sum.node.hot}, listeners on sum ${records(sum)}, on the list ${records(l)}, on f ${records(f)}, t bound ${t.isBound}")
    a.set(10)
    l.add(3)
    f.set("model")
    fx.setValue("javafx")
    source.set("source")
    log(s"after close: observable ${obs.get} (sum ${sum.get}), mirror ${Fmt(fxList)}, f ${Fmt(f.get)}, bridge ${Fmt(fx.getValue)}, t ${Fmt(t.get)}")
    log.check(!sum.node.hot && records(sum) == 0 && records(l) == 0 && records(f) == 0 && !t.isBound,
      "no listener of the bridge remains; the derived value is cold")

  /** 24.5, rule 9: an exception that reaches the bridge goes to `report`; a failed write from JavaFX leaves JavaFX at
    * the model's value; JavaFX's own listeners go to the thread's handler; a failed thread check is thrown.
    */
  def exceptions(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val source = Property("source")
    val target = Property("")
    target.bind(source)
    val fx = target.asFxProperty
    log("JavaFX writes a bound property")
    fx.setValue("typed")
    log(s"model ${Fmt(target.get)}, bridge ${Fmt(fx.getValue)}")
    val p = Property(0)
    p.onChange((_, v) => if v == 13 then throw Boom(13))
    val fxp = p.asFxIntegerProperty
    log("JavaFX writes 13, a model listener throws")
    fxp.set(13)
    log(s"model ${p.get}, bridge ${fxp.get}")
    val main = Thread.currentThread()
    main.setUncaughtExceptionHandler((_, e) => log(s"uncaught on the writer's thread: ${Ex(e)}"))
    val obs                         = p.asObservable
    val bad: ChangeListener[Int]    = (_, _, _) => throw Boom(7)
    obs.addListener(bad)
    log(s"p.set(1) with a throwing JavaFX listener: ${Ex.of(p.set(1))}")
    obs.removeListener(bad)
    main.setUncaughtExceptionHandler(null)
    var other = ""
    onOtherThread("worker") { other = Ex.of(p.set(2)) }
    log(s"p.set(2) on another thread: $other; model ${p.get}, observable ${obs.getValue}, bridge ${fxp.get}")
    onOtherThread("worker") {
      Thread.currentThread().setUncaughtExceptionHandler((_, e) => other = s"uncaught on the worker: ${Ex(e)}")
      fxp.set(3)
    }
    log(s"JavaFX writes 3 on another thread: $other; model ${p.get}, bridge ${fxp.get}")
    scope.close()

  /** 24.5, rule 10: JavaFX's change listeners run when `equals` reports a difference, its invalidation listeners at
    * every delivery.
    */
  def equality(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val v   = Property("a", Equality.never)
    val obs = v.asObservable
    logInvalidations(log, "never", obs)
    logChanges(log, "never", obs)
    log("set an equal value, Equality.never")
    v.set("a")
    log("set b")
    v.set("b")
    val r    = Property[AnyRef]("x", Equality.reference)
    val robs = r.asObservable
    logInvalidations(log, "reference", robs)
    logChanges(log, "reference", robs)
    log("set an equal string, Equality.reference")
    r.set(new String("x"))
    scope.close()

  /** 24.5, rule 11: the bridge delivers on the writer's thread, before the write returns. */
  def noThreadChanges(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val p      = Property(0)
    val obs    = p.asObservable
    val writer = Thread.currentThread()
    var ranOn  = "not run"
    val l: InvalidationListener = _ => ranOn = if Thread.currentThread() eq writer then "the writer's thread" else "another thread"
    obs.addListener(l)
    p.set(1)
    log(s"after set returned, the JavaFX listener had run on: $ranOn")
    scope.close()

  /** 24.3: the typed variants for JavaFX's boolean and numeric types. */
  def typedVariants(log: Log): Unit =
    val scope = scopeFor(log)
    given FxScope = scope
    val ok     = Property(true)
    val n      = Property(7)
    val big    = Property(1L << 40)
    val ratio  = Property(0.25)
    val bo     = ok.asObservableBoolean
    val io     = n.asObservableInteger
    val lo     = big.asObservableLong
    val dob    = ratio.asObservableDouble
    log(s"observables: ${bo.get}, ${io.get} (double ${io.doubleValue}), ${lo.get}, ${dob.get} (int ${dob.intValue})")
    val disable = SimpleBooleanProperty(false)
    disable.bind(computed { !ok() }.asObservableBoolean)
    val width = SimpleDoubleProperty(0)
    width.bind(n.asObservableInteger)
    ok.set(false)
    n.set(9)
    log(s"bound JavaFX properties: disable ${disable.get}, width ${width.get}")
    val check  = SimpleBooleanProperty(false)
    check.bindBidirectional(ok.asFxBooleanProperty)
    val spin   = SimpleIntegerProperty(0)
    spin.bindBidirectional(n.asFxIntegerProperty)
    val longs  = SimpleLongProperty(0)
    longs.bindBidirectional(big.asFxLongProperty)
    val slider = SimpleDoubleProperty(0)
    slider.bindBidirectional(ratio.asFxDoubleProperty)
    log(s"controls adopted: ${check.get}, ${spin.get}, ${longs.get}, ${slider.get}")
    check.set(true)
    spin.set(11)
    longs.set(5L)
    slider.set(0.75)
    log(s"models after JavaFX writes: ${ok.get}, ${n.get}, ${big.get}, ${ratio.get}")
    ok.set(false)
    n.set(12)
    big.set(6L)
    ratio.set(1.5)
    log(s"controls after model writes: ${check.get}, ${spin.get}, ${longs.get}, ${slider.get}")
    log.check(!check.get && spin.get == 12 && longs.get == 6L && slider.get == 1.5, "both directions")
    scope.close()
