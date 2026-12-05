package com.anjunar.scalaee.property.pilots.forms

import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*

/** The forms pilot (phase 4 (b); sections 2.2, 8.5, 10.4): the four hand-written guards of `scalajs-ui`, each modelled
  * without a DOM on the core, once with the guard ported literally (`Guard.Flag`) and once with its replacement
  * (`Guard.Replaced`). `scalajs-ui` stays read-only (CLAUDE.md); the models keep exactly the listener structure of
  * the files they cite.
  *
  * | Guard | File | Kind | Replacement |
  * |---|---|---|---|
  * | `renderingErrors` | `scalajs-ui-forms/.../Control.scala` | own-write filter | `skipPending()` |
  * | `syncingValueAndSelection` | `scalajs-ui-forms/.../ComboBox.scala` | own-write filter (the echo is not idempotent with several selected items) | `skipPending()` in both directions |
  * | `synchronizingControls` | `scalajs-ui-forms/.../ArrayForm.scala` | cycle workaround (the echo writes back the value just written) | none: queued delivery and equality end the echo |
  * | `syncing` | `scalajs-ui-bridge/.../MediaCodec.scala` | cycle workaround (a hand-written bidirectional binding with a conversion) | `bindBidirectional` with the conversion (5.7, 9.2) |
  */
enum Guard:
  case Flag, Replaced

/** `Control.scala`: `errors` has two sources, the control's validation and messages written from outside (a server
  * response, a direct write). The listener on `errors` takes every write it sees as an external one; `renderingErrors`
  * hides the control's own writes from it.
  */
final class ErrorControl(guard: Guard):
  val value  = Property("")
  val dirty  = Property(false)
  val errors = ListProperty[String]()

  private var validatorMessages = Vector.empty[String]
  private var externalMessages  = Vector.empty[String]
  private var renderingErrors   = false
  /** How often the listener took a write as an external one. */
  var externalWrites = 0

  private val errorsSubscription = errors.onChange { _ =>
    if guard == Guard.Replaced || !renderingErrors then
      externalWrites += 1
      setErrors(errors.snapshot)
  }
  // External messages stay until the value changes (`externalMessagesUntilEdit`).
  private val valueSubscription = value.onChange { (_, _) =>
    if externalMessages.nonEmpty then
      externalMessages = Vector.empty
      render()
  }

  def setErrors(values: Seq[String]): Unit =
    validatorMessages = Vector.empty
    externalMessages = values.filter(_.nonEmpty).toVector
    render()

  /** Validator messages show only once the control is dirty; external ones stay where they are. */
  def validate(): Unit =
    val messages = if value.get.isEmpty then Vector("required") else Vector.empty
    validatorMessages = if dirty.get then messages else Vector.empty
    render()

  private def render(): Unit =
    val next = externalMessages ++ validatorMessages
    guard match
      case Guard.Flag =>
        renderingErrors = true
        try errors.setAll(next)
        finally renderingErrors = false
      case Guard.Replaced =>
        Property.batch {
          errors.setAll(next)
          errorsSubscription.skipPending()
        }

  def state: String =
    s"errors ${errors.snapshot.mkString("[", ", ", "]")}, external ${externalMessages.mkString("[", ", ", "]")}, " +
      s"validator ${validatorMessages.mkString("[", ", ", "]")}"

/** `ComboBox.scala`: the selection (a list) and the value (its first item) follow each other. The listener on the
  * value replaces the selection by the value's item; `syncingValueAndSelection` hides each listener's write from the
  * other. A third listener validates on every value change, including the ones the selection causes. The revision
  * counter of the display text becomes a `computed` (2.2).
  */
final class Combo(multiple: Boolean, guard: Guard):
  val selection = ListProperty[String]()
  val value     = Property[Option[String]](None)
  val display: ReadOnlyProperty[String] = computed {
    val s = selection()
    if s.isEmpty then "(none)" else s.iterator.mkString(", ")
  }
  var validations = 0

  private var syncingValueAndSelection = false
  private var selectionSubscription: Subscription = Subscription.empty
  private var valueSubscription: Subscription     = Subscription.empty

  selectionSubscription = selection.onChange { _ =>
    guard match
      case Guard.Flag =>
        if !syncingValueAndSelection then
          syncingValueAndSelection = true
          try value.set(selection.snapshot.headOption)
          finally syncingValueAndSelection = false
      case Guard.Replaced =>
        Property.batch {
          value.set(selection.snapshot.headOption)
          valueSubscription.skipPending()
        }
  }
  valueSubscription = value.onChange { (_, v) =>
    def follow(): Unit = v match
      case None    => selection.clear()
      case Some(x) => selection.setAll(Seq(x))
    guard match
      case Guard.Flag =>
        if !syncingValueAndSelection then
          syncingValueAndSelection = true
          try follow()
          finally syncingValueAndSelection = false
      case Guard.Replaced =>
        Property.batch {
          follow()
          selectionSubscription.skipPending()
        }
  }
  private val validation = value.onChange((_, _) => validations += 1)

  /** A click on an item (`selectItem`). */
  def selectItem(item: String): Unit =
    if multiple then
      val i = selection.indexOf(item)
      if i >= 0 then selection.removeAt(i) else selection.add(item)
    else selection.setAll(Seq(item))

  def state: String = s"selection ${selection.snapshot.mkString("[", ", ", "]")}, value $value, display ${display.get}"

/** `ArrayForm.scala`: a list of item values, one control per item. A replaced item is written into its control; the
  * control's listener writes its value back into the list. `synchronizingControls` hides the write into the control
  * from that listener: under `scalajs-ui`'s cycle check the write back into the list, made while the list's own
  * listener ran, threw.
  */
final class ArrayFormModel(guard: Guard):
  final class ItemControl(initial: String):
    val value = Property(initial)

  val items    = ListProperty[String]()
  val controls = ArrayBuffer.empty[ItemControl]
  private val subscriptions         = Subscriptions()
  private val synchronizingControls = scala.collection.mutable.Set.empty[ItemControl]
  /** Effective writes into `items`, counted by a listener of the pilot. */
  var itemChanges = 0

  subscriptions += items.onChange { change =>
    itemChanges += 1
    for step <- change.steps do
      step match
        case ListStep.Inserted(index, elements) =>
          for (e, k) <- elements.zipWithIndex do mount(index + k, e)
        case ListStep.Replaced(index, _, elements) =>
          for (e, k) <- elements.zipWithIndex do
            val control = controls(index + k)
            guard match
              case Guard.Flag =>
                synchronizingControls += control
                try control.value.set(e)
                finally synchronizingControls -= control
              case Guard.Replaced => control.value.set(e)
        case ListStep.Removed(index, elements) => controls.remove(index, elements.size)
        case _                                 => ()
  }

  private def mount(index: Int, item: String): Unit =
    val control = new ItemControl(item)
    controls.insert(index, control)
    subscriptions += control.value.onChange { (_, v) =>
      val i = controls.indexOf(control)
      if (guard == Guard.Replaced || !synchronizingControls.contains(control)) && i >= 0 && i < items.size then
        items(i) = v
    }

  def state: String =
    s"items ${items.snapshot.mkString("[", ", ", "]")}, controls ${controls.map(_.value.get).mkString("[", ", ", "]")}"

/** `MediaCodec.scala`: a hand-written bidirectional binding between a JavaScript-side value and a `Media` model, with a
  * conversion at each edge; `syncing` keeps a conversion from echoing back. `Media` has reference equality (in
  * `scalajs-ui` it holds properties), so a converted copy is never equal to the original.
  */
final class Media(val name: String):
  override def toString: String = s"Media($name)"

object MediaCodec:
  def toJs(m: Media): Map[String, String]   = Map("name" -> m.name)
  def fromJs(js: Map[String, String]): Media = new Media(js.getOrElse("name", ""))

final class MediaBinding(guard: Guard):
  val js    = Property[Map[String, String]](Map("name" -> "logo.png"))
  val media = Property(new Media("none"))
  var conversions = 0

  private def toJs(m: Media) = { conversions += 1; MediaCodec.toJs(m) }
  private def fromJs(j: Map[String, String]) = { conversions += 1; MediaCodec.fromJs(j) }

  val subscription: Subscription = guard match
    case Guard.Flag =>
      var syncing = false
      // The model takes the JavaScript side's value when the binding starts, as in MediaCodec.subscribeBidirectional.
      media.set(fromJs(js.get))
      val fromMedia = media.onChange { (_, m) =>
        if !syncing then
          syncing = true
          try js.set(toJs(m))
          finally syncing = false
      }
      val fromJsSide = js.onChange { (_, j) =>
        if !syncing then
          syncing = true
          try media.set(fromJs(j))
          finally syncing = false
      }
      Subscription.onClose { fromMedia.close(); fromJsSide.close() }
    case Guard.Replaced =>
      // The receiver adopts the argument's value (Q-P12); propagation runs within the write, without an echo (9.2).
      media.bindBidirectional(js, toJs, fromJs)
