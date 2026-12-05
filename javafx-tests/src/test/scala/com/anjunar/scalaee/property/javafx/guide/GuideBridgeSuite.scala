package com.anjunar.scalaee.property.javafx.guide

import scala.collection.mutable.ArrayBuffer
import scala.jdk.CollectionConverters.*

import javafx.beans.property.{SimpleDoubleProperty, SimpleObjectProperty, SimpleStringProperty}
import javafx.collections.{ListChangeListener, ObservableList}

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.javafx.*

/** The examples of `docs/guide.md`, section 11, the JavaFX bridge (JVM). The package is an application's, outside the
  * bridge's: JavaFX is imported before the core's package, whose sub-package `javafx` would hide JavaFX's (Q-P67). The
  * tests have `javafx-base` only, so a JavaFX property stands for each control's property.
  */
class GuideBridgeSuite extends munit.FunSuite:

  test("11. values: two-way, read-only, follow with Option, and the end of the scope") {
    val errors = ArrayBuffer.empty[Throwable]
    val scope  = FxScope.manual(errors += _)
    given FxScope = scope

    val name = Property("Ann")
    val text = SimpleStringProperty("")         // textField.textProperty()
    text.bindBidirectional(name.asFxProperty)   // the control adopts "Ann"
    assertEquals(text.get, "Ann")
    text.set("Bob")                             // the user types
    assertEquals(name.get, "Bob")
    name.set("Cid")                             // the view model writes
    assertEquals(text.get, "Cid")

    val greeting = computed { s"Hello, ${name()}" }
    val label    = SimpleStringProperty("")     // label.textProperty()
    label.bind(greeting.asObservable)
    assertEquals(label.get, "Hello, Cid")

    val selection = SimpleObjectProperty[String]()   // listView.getSelectionModel.selectedItemProperty
    val selected  = Property(Option.empty[String])
    selected.followNullable(selection)
    selection.set("b.txt")
    assertEquals(selected.get, Some("b.txt"))
    intercept[BoundPropertyException](selected.set(None))
    selection.set(null)
    assertEquals(selected.get, None)

    val volume = Property(0.5)
    val slider = SimpleDoubleProperty(0)        // slider.valueProperty()
    slider.bindBidirectional(volume.asFxDoubleProperty)
    assertEquals(slider.get, 0.5)
    slider.set(0.75)
    assertEquals(volume.get, 0.75)

    scope.close()                               // ends every connection, in reverse order
    name.set("Dee")
    assertEquals(text.get, "Cid")               // an adapter keeps the value of its last delivery
    assertEquals(label.get, "Hello, Cid")
    assert(!selected.isBound, "follow's binding ends with the scope")
    selected.set(Some("a.txt"))
    assert(errors.isEmpty, errors.toString)
  }

  test("11. lists: an unmodifiable mirror that receives one change per delivery") {
    val scope = FxScope.manual(e => throw e)
    given FxScope = scope

    val files                        = ListProperty("b.txt", "a.txt")
    val items: ObservableList[String] = files.asObservableList   // listView.setItems(items)
    var changes = 0
    items.addListener(new ListChangeListener[String]:
      def onChanged(c: ListChangeListener.Change[? <: String]): Unit = changes += 1
    )
    Property.batch {
      files.add("c.txt")
      files.sortInPlace()
    }
    assertEquals(items.asScala.toList, List("a.txt", "b.txt", "c.txt"))
    assertEquals(changes, 1)
    intercept[UnsupportedOperationException](items.add("d.txt"))
    assertEquals(files.size, 3)
    scope.close()
  }

  test("11. a refused write from JavaFX: reported, the bridge's property set back, the control keeps its text") {
    val errors = ArrayBuffer.empty[Throwable]
    val scope  = FxScope.manual(errors += _)
    given FxScope = scope

    val source = Property("model")
    val shown  = Property("")
    shown.bind(source)                          // a bound property refuses writes (9.1)
    val fx   = shown.asFxProperty
    val text = SimpleStringProperty("")         // textField.textProperty()
    text.bindBidirectional(fx)
    text.set("typed")                           // the user types
    assertEquals(errors.map(_.getClass.getSimpleName).toList, List("BoundPropertyException"))
    assertEquals(shown.get, "model")
    assertEquals(fx.getValue, "model")          // the bridge's property is set back (24.5, rule 9)
    assertEquals(text.get, "typed")             // the control keeps its text: JavaFX's binding was writing (Q-P69)
    source.set("next")
    assertEquals(text.get, "next")              // a later change of the model reaches the control
    scope.close()
  }
