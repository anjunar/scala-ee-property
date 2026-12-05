package com.anjunar.scalaee.property.pilots

import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.pilots.forms.*
import com.anjunar.scalaee.property.pilots.json.{Json, JsonMapper, MergeResult, Policy}
import com.anjunar.scalaee.property.pilots.model.*
import com.anjunar.scalaee.property.pilots.orm.{PersistenceContext, Strategy}
import com.anjunar.scalaee.property.pilots.saga.{FrameInputs, HudLoop, HudRenderer, HudState}
import com.anjunar.scalaee.property.resolution.PropertyResolver

/** The consumer pilots of phase 4 (docs/ARCHITECTURE.md 20, 21; docs/phase4/report.md) as one program. It prints one
  * section per scenario (`=== <name>`), which the build compares with `pilots/golden/<name>.log` on the JVM, in a
  * native image built with `--exact-reachability-metadata` and on Node.js. A line starting with `FAIL` is an
  * expectation the program checks itself.
  */
object Main:

  private def section(name: String)(body: => Unit): Unit =
    println(s"=== $name")
    try body
    catch case t: Throwable => println(s"FAIL unexpected ${ex(t)}")

  private def expect(label: String, ok: Boolean): Unit = println(s"${if ok then "ok  " else "FAIL"} $label")

  private def ex(t: Throwable): String = t match
    case _: BoundPropertyException        => s"BoundPropertyException: ${t.getMessage}"
    case _: IllegalArgumentException      => s"IllegalArgumentException: ${t.getMessage}"
    case _: UnsupportedOperationException => s"UnsupportedOperationException: ${t.getMessage}"
    case _: IllegalStateException         => s"IllegalStateException: ${t.getMessage}"
    case _                                => s"Throwable ${t.getClass.getName}: ${t.getMessage}"

  // ---- the pilots' sample graph ----------------------------------------------------------------------------------

  private def address(id: Long, street: String, city: String): Address =
    val a = Address()
    a.id.set(id); a.street.set(street); a.city.set(city)
    a

  private def line(id: Long, product: String, quantity: Int, cents: Long): OrderLine =
    val l = OrderLine()
    l.id.set(id); l.product.set(product); l.quantity.set(quantity); l.cents.set(cents)
    l

  private def customer(): Customer =
    val c = Customer()
    c.id.set(1L); c.name.set("Ann"); c.email.set("ann@example.org"); c.nick.set("ann"); c.age.set(41)
    c.home.set(address(10L, "Main St 1", "Springfield"))
    c.addresses.setAll(Seq(address(11L, "Elm St 2", "Shelbyville"), address(12L, "Oak St 3", "Capital City")))
    c.roles.add(Role.Editor)
    c.tags.setAll(Seq("a", "b"))
    c.scores.setAll(Seq("math" -> 90, "art" -> 75))
    val o = Order()
    o.id.set(100L)
    o.lines.setAll(Seq(line(1000L, "Pen", 2, 150L), line(1001L, "Ink", 1, 300L)))
    o.tags.add("gift")
    o.attributes("color") = "blue"
    c.orders.add(o)
    c

  def main(args: Array[String]): Unit =
    val resolver = PropertyResolver()
    json(resolver)
    forms()
    orm(resolver)
    saga()
    PathPilots.run(resolver)

  // ==== (a) the JSON pilot ========================================================================================

  private def json(resolver: PropertyResolver): Unit =
    val mapper = JsonMapper(resolver)

    def show(r: MergeResult): Unit =
      println(s"merge: ${if r.ok then "ok" else "rejected"}, ${r.actions} write actions")
      for e <- r.errors do println(s"  error $e")
      for n <- r.notes do println(s"  note  $n")

    section("json-model") {
      println(resolver.resolve[Customer].describe)
      println(resolver.resolve[Order].describe)
    }

    section("json-serialise") {
      val c       = customer()
      val written = mapper.write(c)
      println(written.render)
      expect("parse(render(x)) == x", Json.parse(written.render) == written)
    }

    section("json-merge-graph") {
      val c      = customer()
      val home   = c.home.get
      val a11    = c.addresses(0)
      val a12    = c.addresses(1)
      val order  = c.orders(0)
      val l1000  = order.lines(0)
      val l1001  = order.lines(1)
      val form   = Property("")
      val events = ArrayBuffer.empty[String]
      var firstSawWholeGraph: Option[Boolean] = None
      def log(s: String): Unit =
        if firstSawWholeGraph.isEmpty then
          firstSawWholeGraph = Some(c.vip.get && c.addresses.size == 2 && order.lines.size == 3 && c.scores.size == 3)
        events += s
      val subs = Subscriptions()
      subs += form.bindBidirectional(c.nick)
      subs += c.name.onChange((a, b) => log(s"name $a -> $b"))
      subs += c.email.onChange((a, b) => log(s"email $a -> $b"))
      subs += c.nick.onChange((a, b) => log(s"nick $a -> $b"))
      subs += form.onChange((a, b) => log(s"form field $a -> $b"))
      subs += c.age.onChange((a, b) => log(s"age $a -> $b"))
      subs += c.vip.onChange((a, b) => log(s"vip $a -> $b"))
      subs += c.label.onChange((a, b) => log(s"label $a -> $b"))
      subs += c.home.onChange((_, _) => log("home replaced"))
      subs += home.street.onChange((a, b) => log(s"home.street $a -> $b"))
      subs += c.addresses.onChange(ch => log(s"addresses ${ch.steps.map(stepText).mkString(", ")}"))
      subs += a11.street.onChange((a, b) => log(s"address 11 street $a -> $b"))
      subs += a12.city.onChange((a, b) => log(s"address 12 city $a -> $b"))
      subs += c.roles.onChange(ch => log(s"roles +${ch.added.mkString(",")} -${ch.removed.mkString(",")}"))
      subs += c.tags.onChange(ch => log(s"tags ${ch.steps.size} steps"))
      subs += c.scores.onChange(ch => log(s"scores ${ch.steps.mkString(", ")}"))
      subs += c.orders.onChange(ch => log(s"orders ${ch.steps.size} steps"))
      subs += order.status.onChange((a, b) => log(s"order status $a -> $b"))
      subs += order.lines.onChange(ch => log(s"order lines ${ch.steps.map(stepText).mkString(", ")}"))
      subs += order.total.onChange((a, b) => log(s"order total $a -> $b"))
      subs += l1000.quantity.onChange((a, b) => log(s"line 1000 quantity $a -> $b"))
      subs += l1001.product.onChange((a, b) => log(s"line 1001 product $a -> $b"))
      subs += order.tags.onChange(ch => log(s"order tags +${ch.added.mkString(",")} -${ch.removed.mkString(",")}"))
      subs += order.attributes.onChange(ch => log(s"order attributes ${ch.steps.mkString(", ")}"))

      val input = Json.parse(
        """{"id": 1, "name": "Ann Smith", "email": "ann@example.org", "nick": "annie", "age": 41, "vip": true,
          | "home": {"id": 10, "street": "Main St 9"},
          | "addresses": [{"id": 12, "city": "Capital"}, {"id": 13, "street": "New St 4", "city": "Ogdenville"}],
          | "roles": ["Editor", "Admin"], "tags": ["a", "b"], "scores": {"math": 95, "art": 75, "music": 60},
          | "orders": [{"id": 100, "status": "paid",
          |   "lines": [{"id": 1000, "quantity": 3}, {"id": 1001}, {"id": 1002, "product": "Pad", "quantity": 1, "cents": 500}],
          |   "tags": ["gift"], "attributes": {"color": "red"}}]}""".stripMargin)
      show(mapper.merge(c, input))
      println(s"${events.size} listener calls, after the whole graph was written:")
      for e <- events do println(s"  $e")
      expect("the first listener saw the whole graph (one batch, 13.3)", firstSawWholeGraph.contains(true))
      expect("home merged in place: the same Address (13.6)", c.home.get eq home)
      expect("address 12 matched by id and kept (13.5)", c.addresses(0) eq a12)
      expect("order 100 and lines 1000, 1001 kept", (c.orders(0) eq order) && (order.lines(0) eq l1000) && (order.lines(1) eq l1001))
      expect("address 11 left the list and was not written", a11.street.get == "Elm St 2")
      println(s"state: ${mapper.write(c).render}")
      // Bindings and listeners survive the merge (13.3, identity).
      c.nick.set("an")
      form.set("A.")
      expect("the bidirectional binding still works both ways", c.nick.get == "A." && form.get == "A.")
      subs.close()
    }

    section("json-merge-unchanged") {
      val c      = customer()
      val input  = mapper.write(c)
      var events = 0
      val subs   = Subscriptions()
      for p <- Seq(c.name, c.email, c.nick, c.age, c.vip, c.phone, c.home, c.label) do subs += p.onInvalidate(() => events += 1)
      for p <- Seq(c.addresses, c.tags, c.orders) do subs += p.onInvalidate(() => events += 1)
      subs += c.roles.onInvalidate(() => events += 1)
      subs += c.scores.onInvalidate(() => events += 1)
      subs += c.orders(0).lines.onInvalidate(() => events += 1)
      subs += c.orders(0).total.onInvalidate(() => events += 1)
      show(mapper.merge(c, input))
      println(s"listener calls: $events")
      expect("merging an object's own JSON changes nothing and notifies nobody (13.3)", events == 0)
      subs.close()
    }

    section("json-merge-errors") {
      val c      = customer()
      var events = 0
      val s1     = c.name.onInvalidate(() => events += 1)
      val input = Json.parse(
        """{"name": "Bob", "age": "forty", "phone": 5, "email": null,
          | "addresses": [{"id": 11, "street": 7}, 3], "roles": ["Admin", "Boss"],
          | "orders": [{"id": 100, "lines": [{"id": 1000, "quantity": 99999999999}]}],
          | "scores": {"math": "high"}, "tags": {"a": 1}}""".stripMargin)
      show(mapper.merge(c, input))
      expect("nothing was written: name is still Ann and nobody was notified (13.3, phase 1)", c.name.get == "Ann" && events == 0)
      s1.close()
    }

    section("json-merge-policies") {
      def setUp(): (Customer, Property[String], Property[String], Subscription) =
        val c      = customer()
        c.phone.set(Some("555"))
        val source = Property("From the directory")
        val form   = Property("")
        c.name.bind(source)
        val b = form.bindBidirectional(c.nick)
        (c, source, form, b)
      val input = Json.parse(
        """{"label": "X", "name": "Bob", "nick": "bobby", "phone": null, "tags": null, "shoeSize": 44}""")
      for strict <- Seq(false, true) do
        println(if strict then "strict:" else "lenient (the recommended defaults of 13.4):")
        val (c, _, form, b) = setUp()
        show(JsonMapper(resolver, Policy(strict)).merge(c, input))
        println(s"  name ${c.name.get} (bound ${c.name.isBound}), nick ${c.nick.get}, form ${form.get}, phone ${c.phone.get}, " +
          s"tags ${c.tags.snapshot.mkString("[", ", ", "]")}, email ${c.email.get} (missing key)")
        b.close()
    }

    section("json-merge-nested") {
      val c      = customer()
      val home   = c.home.get
      val events = ArrayBuffer.empty[String]
      val s1     = c.home.onChange((a, b) => events += s"home ${a.id.get} -> ${b.id.get}")
      val s2     = home.city.onChange((a, b) => events += s"home.city $a -> $b")
      show(mapper.merge(c, Json.parse("""{"home": {"id": 10, "city": "Springfield West"}}""")))
      println(s"same id, merged: ${events.mkString("; ")}; same Address ${c.home.get eq home}")
      events.clear()
      show(mapper.merge(c, Json.parse("""{"home": {"id": 99, "street": "Far Rd 1", "city": "Ogdenville"}}""")))
      println(s"other id, replaced: ${events.mkString("; ")}; same Address ${c.home.get eq home}; " +
        s"new home ${c.home.get.street.get}, ${c.home.get.city.get}; old home untouched ${home.street.get}, ${home.city.get}")
      s1.close(); s2.close()
    }

    section("json-merge-listeners") {
      val c      = customer()
      val events = ArrayBuffer.empty[String]
      // A listener that normalises what the mapper wrote: its write is queued and delivered in the same drain (8.5).
      val s1 = c.email.onChange { (a, b) =>
        events += s"email $a -> $b"
        if b != b.toLowerCase then c.email.set(b.toLowerCase)
      }
      show(mapper.merge(c, Json.parse("""{"email": "ANN@EXAMPLE.ORG"}""")))
      println(s"${events.mkString("; ")}; email now ${c.email.get}")
      s1.close()
      // A failing listener: every write is made and every other listener runs; the failure surfaces at the end (11.5).
      events.clear()
      val s2 = c.name.onChange((_, _) => throw new IllegalStateException("a listener failed"))
      val s3 = c.age.onChange((a, b) => events += s"age $a -> $b")
      try
        show(mapper.merge(c, Json.parse("""{"name": "Bob", "age": 50}""")))
        println("FAIL the listener's failure did not surface")
      catch case t: Throwable => println(s"merge threw ${ex(t)}")
      println(s"name ${c.name.get}, age ${c.age.get}, other listener: ${events.mkString("; ")}")
      s2.close(); s3.close()
    }

  private def stepText(s: ListStep[Any]): String = s match
    case ListStep.Inserted(i, es)      => s"inserted at $i ${es.map(element).mkString("[", ", ", "]")}"
    case ListStep.Removed(i, es)       => s"removed at $i ${es.map(element).mkString("[", ", ", "]")}"
    case ListStep.Replaced(i, os, ns)  => s"replaced at $i ${os.map(element).mkString("[", ", ", "]")} by ${ns.map(element).mkString("[", ", ", "]")}"
    case ListStep.Moved(f, t)          => s"moved $f to $t"
    case ListStep.Permuted(f, p)       => s"permuted at $f ${p.mkString("[", ", ", "]")}"

  private def element(e: Any): String = e match
    case a: Address   => s"Address#${a.id.get}"
    case l: OrderLine => s"OrderLine#${l.id.get}"
    case o: Order     => s"Order#${o.id.get}"
    case other        => String.valueOf(other)

  // ==== (b) the forms pilot =======================================================================================

  private def forms(): Unit =
    section("forms-control-errors") {
      for guard <- Guard.values do
        println(s"$guard:")
        val top = ErrorControl(guard)
        top.dirty.set(true)
        top.validate()
        println(s"  validate at top level: ${top.state}; taken as external ${top.externalWrites}x")
        val batched = ErrorControl(guard)
        Property.batch {
          batched.dirty.set(true)
          batched.validate()
        }
        println(s"  validate in a batch: ${batched.state}; taken as external ${batched.externalWrites}x")
        batched.dirty.set(false)
        batched.validate()
        println(s"  after a reset (not dirty) and validate: ${batched.state}")
        val fromListener = ErrorControl(guard)
        val trigger      = Property(0)
        val s            = trigger.onChange((_, _) => fromListener.validate())
        fromListener.dirty.set(true)
        trigger.set(1)
        println(s"  validate from a listener: ${fromListener.state}; taken as external ${fromListener.externalWrites}x")
        s.close()
        val server = ErrorControl(guard)
        server.errors.setAll(Seq("name taken"))
        println(s"  a server's message written directly: ${server.state}; taken as external ${server.externalWrites}x")
        server.value.set("annie")
        println(s"  after an edit: ${server.state}; taken as external ${server.externalWrites}x")
    }

    section("forms-combo") {
      for guard <- Guard.values do
        println(s"$guard:")
        val single = Combo(multiple = false, guard)
        single.selectItem("a")
        println(s"  single, a picked: ${single.state}")
        single.value.set(Some("b"))
        println(s"  single, value set to b by the model: ${single.state}; validations ${single.validations}")
        val multi = Combo(multiple = true, guard)
        multi.selection.setAll(Seq("c", "d"))
        println(s"  multiple, [c, d] loaded: ${multi.state}")
        multi.selectItem("e")
        println(s"  multiple, e picked: ${multi.state}")
        multi.selectItem("c")
        println(s"  multiple, c picked again (removed): ${multi.state}")
        multi.value.set(None)
        println(s"  multiple, value cleared by the model: ${multi.state}; validations ${multi.validations}")
    }

    section("forms-array") {
      for guard <- Guard.values do
        println(s"$guard:")
        val f = ArrayFormModel(guard)
        f.items.setAll(Seq("x", "y", "z"))
        println(s"  loaded: ${f.state}")
        f.items(1) = "Y"
        println(s"  item 1 replaced in the list: ${f.state}")
        f.controls(2).value.set("Z")
        println(s"  control 2 edited: ${f.state}")
        Property.batch {
          f.items(0) = "X"
          f.items(0) = "X2"
        }
        println(s"  item 0 written twice in a batch: ${f.state}; effective list changes ${f.itemChanges}")
    }

    section("forms-media") {
      for guard <- Guard.values do
        println(s"$guard:")
        val b = MediaBinding(guard)
        println(s"  bound: media ${b.media.get}, js ${b.js.get}")
        val photo = new Media("photo.jpg")
        b.media.set(photo)
        println(s"  media set: media ${b.media.get} (the same instance: ${b.media.get eq photo}), js ${b.js.get}")
        b.js.set(Map("name" -> "scan.png"))
        println(s"  js set: media ${b.media.get}, js ${b.js.get}")
        val logo = new Media("logo.svg")
        Property.batch(b.media.set(logo))
        println(s"  media set in a batch: media ${b.media.get} (the same instance: ${b.media.get eq logo}), js ${b.js.get}; " +
          s"conversions ${b.conversions}")
        b.subscription.close()
    }

  // ==== (c) the ORM pilot =========================================================================================

  private def orm(resolver: PropertyResolver): Unit =

    def load(ctx: PersistenceContext): Customer =
      val c = ctx.hydrate[Customer]("id" -> 1L, "name" -> "Ann", "email" -> "ann@example.org", "nick" -> "ann", "age" -> 41,
        "vip" -> false, "phone" -> None)
      val o = ctx.hydrate[Order]("id" -> 100L, "status" -> "new")
      o.lines.setAll(Seq(
        ctx.hydrate[OrderLine]("id" -> 1000L, "product" -> "Pen", "quantity" -> 2, "cents" -> 150L),
        ctx.hydrate[OrderLine]("id" -> 1001L, "product" -> "Ink", "quantity" -> 1, "cents" -> 300L),
        ctx.hydrate[OrderLine]("id" -> 1002L, "product" -> "Pad", "quantity" -> 1, "cents" -> 500L)
      ))
      o.tags.setAll(Seq("gift"))
      o.attributes.setAll(Seq("color" -> "blue", "size" -> "M"))
      c.orders.setAll(Seq(o))
      c.roles.setAll(Seq(Role.Editor))
      c.tags.setAll(Seq("a"))
      c.scores.setAll(Seq("math" -> 90))
      ctx.manage(c)
      c

    def interesting(learned: String): Boolean = !learned.endsWith("[]") && !learned.endsWith("(no listeners)")

    def statements(label: String, s: Seq[String]): Unit =
      println(s"  $label: ${if s.isEmpty then "none" else ""}")
      for x <- s do println(s"    $x")

    section("orm-hydrate") {
      for strategy <- Strategy.values do
        val ctx = PersistenceContext(resolver, strategy)
        load(ctx)
        println(s"$strategy: ${ctx.size} entities managed (customer, order, 3 lines); learned ${ctx.learned.mkString("; ")}")
        statements("flush after loading", ctx.flush())
        ctx.close()
    }

    section("orm-scalars") {
      val results = Strategy.values.toVector.map { strategy =>
        val ctx = PersistenceContext(resolver, strategy)
        val c   = load(ctx)
        c.name.set("Anna")
        c.name.set("Ann") // there and back, outside a batch
        Property.batch {
          c.email.set("ann@example.com")
          c.email.set("ann@example.org") // there and back within a batch
        }
        c.age.set(42)
        c.phone.set(Some("555-0100"))
        c.orders(0).lines(0).quantity.set(5) // inside an element: the element's own UPDATE (14.4)
        println(s"$strategy:")
        for l <- ctx.learned.filter(interesting) do println(s"  learned $l")
        val first = ctx.flush()
        statements("flush", first)
        statements("second flush", ctx.flush())
        ctx.close()
        first
      }
      expect("the three strategies flush the same statements (14.3)", results.distinct.size == 1)
    }

    section("orm-collections") {
      val results = Strategy.values.toVector.map { strategy =>
        val ctx = PersistenceContext(resolver, strategy)
        val c   = load(ctx)
        val o   = c.orders(0)
        o.lines.add(ctx.hydrate[OrderLine]("id" -> 1003L, "product" -> "Cap", "quantity" -> 4, "cents" -> 50L))
        o.lines.removeAt(1)
        o.lines.move(0, 1)
        val brief = ctx.hydrate[OrderLine]("id" -> 1004L, "product" -> "Tape", "quantity" -> 1, "cents" -> 90L)
        o.lines.add(brief)
        o.lines.remove(brief) // inserted and removed again before the flush: neither
        o.tags.add("rush")
        o.tags.remove("gift")
        o.attributes("color") = "red"
        o.attributes.remove("size")
        o.attributes("note") = "fragile"
        c.tags.add("b")
        c.roles.add(Role.Admin)
        println(s"$strategy:")
        for l <- ctx.learned.filter(interesting) do println(s"  learned $l")
        val first = ctx.flush()
        statements("flush", first)
        println(s"  managed after the flush: ${ctx.size} (1003 managed, 1001 detached)")
        o.lines.iterator.find(_.id.get == 1003L).foreach(_.quantity.set(6))
        statements("an inserted line edited after the flush", ctx.flush())
        ctx.close()
        first
      }
      expect("the strategies flush the same statements; the change strategy's come from the steps (14.4)",
        results.distinct.size == 1)
    }

    section("orm-refresh") {
      // Where the refresh runs: at top level, inside a batch, or from a listener (a reload an event triggers); the flag
      // fails in the last two, which deliver after it is cleared (8.5; phase 4 review F2).
      for
        strategy <- Seq(Strategy.Invalidation, Strategy.Change)
        flag     <- Seq(false, true)
        where    <- Seq("at top level", "inside a batch", "from a listener")
      do
        val ctx = PersistenceContext(resolver, strategy, flagRefresh = flag)
        val c   = load(ctx)
        val ui  = ArrayBuffer.empty[String]
        val s1  = c.name.onChange((_, n) => ui += s"name $n")
        val s2  = c.email.onChange((_, e) => ui += s"email $e")
        c.nick.set("annie") // a local change, which the refresh discards
        def refresh(): Unit = ctx.refresh(c, "name" -> "Anna", "email" -> "anna@example.org", "nick" -> "ann")
        where match
          case "at top level"   => refresh()
          case "inside a batch" => Property.batch(refresh())
          case _ =>
            val trigger = Property(0)
            val t       = trigger.onChange((_, _) => refresh())
            trigger.set(1)
            t.close()
        println(s"$strategy, ${if flag then "flag" else "skipPending"}, $where:")
        println(s"  the UI saw ${ui.mkString("; ")}")
        println(s"  the tracker learned ${ctx.learned.head}")
        statements("flush", ctx.flush())
        s1.close(); s2.close()
        ctx.close()
    }

    section("orm-refresh-partial") {
      // A refresh that reloads some columns leaves the tracking of every other column and collection alone: their
      // unflushed local changes are still flushed (14.2, Q-P46; phase 4 review F1).
      for strategy <- Strategy.values; inBatch <- Seq(false, true) do
        val ctx = PersistenceContext(resolver, strategy)
        val c   = load(ctx)
        def body(): Unit =
          c.age.set(42)                    // a local change of a column the refresh does not reload
          c.tags.add("b")                  // and of a collection
          c.name.set("Annie")              // and of the column it reloads, which the refresh overwrites
          ctx.refresh(c, "name" -> "Anna")
        if inBatch then Property.batch(body()) else body()
        println(s"$strategy, ${if inBatch then "inside a batch" else "at top level"}: in memory name ${c.name.get}, age ${c.age.get}, " +
          s"tags ${c.tags.snapshot.mkString("[", ", ", "]")}")
        statements("flush", ctx.flush())
        ctx.close()
    }

    section("orm-bulk-detach") {
      val ctx = PersistenceContext(resolver, Strategy.Change)
      val c   = load(ctx)
      var ui  = 0
      val s   = c.age.onChange((_, _) => ui += 1)
      Property.batch {
        for i <- 1 to 100 do c.age.set(41 + i)
      }
      println(s"a bulk update of 100 writes in a batch: the UI's listener ran $ui time(s); ${ctx.learned.head}")
      statements("flush", ctx.flush())
      ctx.detach(c.orders(0))
      c.orders(0).status.set("shipped")
      statements("order detached, then written", ctx.flush())
      ctx.close()
      c.name.set("Zoe")
      c.age.set(7)
      println(s"context closed: ${ctx.size} managed; the UI's own listener still runs: ${ui == 2}")
      statements("flush", ctx.flush())
      s.close()
    }

  // ==== (d) the Saga pilot ========================================================================================

  private def saga(): Unit =
    section("saga-hud-frames") {
      val state    = HudState()
      val renderer = HudRenderer(state)
      val in       = FrameInputs()
      val rebuilt  = ArrayBuffer.empty[Int]
      for frame <- 0 until 600 do
        val before = renderer.rebuilds
        frame match
          case 100 => in.aimed = "Old Mill"
          case 160 => in.chosen = 2
          case 200 => in.busy = true
          case 230 => in.busy = false
          case 300 =>
            Property.batch { // a scene from Saga
              state.place.set("Springfield")
              state.quests.setAll(Seq("Find the ring", "Talk to the miller"))
            }
          case 400 => state.inventory("arrow") = 20
          case 450 => state.talkingTo.set("Miller")
          case 451 => state.aimed.set("Old Mill") // an equal value: nothing
          case _   => ()
        HudLoop.frame(state, in)
        if renderer.rebuilds != before then rebuilt += frame
      println(s"600 frames: the view was built ${renderer.rebuilds} times (once when observed, then in frames ${rebuilt.mkString(", ")})")
      println(s"the last view: ${renderer.last}")
      expect("a view is built only in a frame in which an input changed", rebuilt == Seq(100, 160, 200, 230, 300, 400, 450))
      renderer.close()
    }

    section("saga-hud-life") {
      val state    = HudState()
      val renderer = HudRenderer(state)
      state.aimed.set("Well")
      println(s"observed: rebuilds ${renderer.rebuilds}, title ${renderer.last.nn.title}")
      renderer.close() // the owner (the engine's Life) closes the subscription with the region
      state.aimed.set("Gate")
      println(s"closed: rebuilds ${renderer.rebuilds}; a read of the cold view still sees ${state.view.get.title}")
    }
