//> using scala 3.9.0
//> using dep org.openjfx:javafx-base:25.0.5.1,classifier=win

// E-P75: does a correction made while JavaFX's bindBidirectional propagates a value reach the property the value came
// from? JavaFX's properties only, no bridge and no toolkit. Run: scala-cli run spikes/javafx-bidirectional-correction --server=false

import javafx.beans.property.SimpleStringProperty
import javafx.beans.value.ChangeListener

def trimming(p: SimpleStringProperty): ChangeListener[String] =
  (_, _, n) => if n != null && n != n.trim then p.set(n.trim)

object Main:
  def main(args: Array[String]): Unit =
    // 1. A control bound with bindBidirectional to a property whose listener corrects (trims) the value.
    val target  = SimpleStringProperty("")
    target.addListener(trimming(target))
    val control = SimpleStringProperty("")
    control.bindBidirectional(target)
    control.set("  typed  ")
    println(s"1 bindBidirectional, the bound property corrects: control \"${control.get}\", bound property \"${target.get}\"")

    // 2. The same correction on the control's own property, without a binding: the nested write reaches it.
    val alone = SimpleStringProperty("")
    alone.addListener(trimming(alone))
    alone.set("  typed  ")
    println(s"2 the property corrects itself: \"${alone.get}\"")

    // 3. The correction after the propagation: a later write of the bound property reaches the control.
    target.set("  later  ")
    println(s"3 a write of the bound property outside the propagation: control \"${control.get}\", bound property \"${target.get}\"")
