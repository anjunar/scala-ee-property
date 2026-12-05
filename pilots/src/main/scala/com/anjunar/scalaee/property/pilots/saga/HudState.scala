package com.anjunar.scalaee.property.pilots.saga

import com.anjunar.scalaee.property.*

/** What the HUD shows, held whole and compared by value, as the Saga Engine's `Hud` (2.5): properties inside it would
  * break its equality.
  */
final case class HudView(place: String, title: String, chosen: Int, waiting: Boolean, quests: Vector[String], items: Vector[String])

/** The Saga pilot (phase 4 (d); sections 2.5, 16, 17.5): the declaration state of the HUD on properties. In the engine
  * the HUD is rebuilt from its inputs every frame (`Hud.of`, `saga-player/.../Hud.scala`) and compared with the last
  * one by equality; here the inputs are properties, the view is a `computed` value, and the renderer observes it, so a
  * new view is built only in a frame in which an input changed.
  *
  * The inputs are declaration state: what the player aims at, which choice the mouse points at, whether an answer is on
  * its way, the scene's place and quests (when Saga sends a scene), the inventory. Values that change every frame (the
  * fade of a journey, the wheel's position, name plates) stay plain fields of the engine (2.5, 17.5): a `Float` in a
  * property would be boxed on every write.
  */
final class HudState:
  val place     = Property("")
  val aimed     = Property("")
  val talkingTo = Property("")
  val chosen    = Property(-1)
  val busy      = Property(false)
  val quests    = ListProperty[String]()
  val inventory = MapProperty[String, Int]()

  val view: ReadOnlyProperty[HudView] = computed {
    HudView(
      place(),
      if talkingTo().nonEmpty then talkingTo() else aimed(),
      chosen(),
      busy(),
      quests().snapshot,
      inventory().iterator.map((k, n) => s"$k x$n").toVector
    )
  }

/** The values the game thread computes per frame: plain fields, as in the engine. */
final class FrameInputs:
  var aimed: String   = ""
  var chosen: Int     = -1
  var busy: Boolean   = false

object HudLoop:
  /** The per-frame path: three writes in a batch, no closure (`batch` is `inline`), no collection, no search by name.
    * A write of an equal value stores nothing and notifies nobody; the `Int` is in `Integer`'s cache (-1 to 8), the
    * `Boolean` is one of two instances.
    */
  inline def frame(state: HudState, in: FrameInputs): Unit =
    Property.batch {
      state.aimed.set(in.aimed)
      state.chosen.set(in.chosen)
      state.busy.set(in.busy)
    }

/** The renderer's side: it rebuilds its tree from the view when the view changes, and owns its subscription the way
  * the engine's `Life` owns resources (10.1).
  */
final class HudRenderer(state: HudState) extends AutoCloseable:
  var rebuilds = 0
  var last: HudView | Null = null
  private val subscriptions = Subscriptions()
  subscriptions += state.view.observe { v =>
    rebuilds += 1
    last = v
  }
  def close(): Unit = subscriptions.close()
