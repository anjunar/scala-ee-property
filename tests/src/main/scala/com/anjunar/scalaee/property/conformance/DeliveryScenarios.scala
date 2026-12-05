package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 6.4, 8.3, 8.4, 8.5, 10.4: when and in which order listeners run; reentrancy; skipPending. */
object DeliveryScenarios:
  def register(): Unit =

    scenario("delivery-timing") {
      // 6.4: outside a batch delivered before set returns; in a batch at its end; a listener's write later in the drain.
      val p = Property(0)
      val q = Property(0)
      p.onChange { (o, n) =>
        log(s"p ($o, $n)")
        if n == 1 then
          q.set(10)
          log("p's listener wrote q := 10 and returns")
      }
      q.onChange((o, n) => log(s"q ($o, $n)"))
      p.set(1)
      log("p.set(1) returned")
      Property.batch {
        p.set(2)
        log("inside the batch after p.set(2)")
      }
      log("batch returned")
    }

    scenario("order-sources-first") {
      // 8.3: sources before derived values, each queue in the order of first mutation; listeners in registration
      // order, invalidation and change listeners interleaved as registered.
      val a   = Property(0)
      val b   = Property(0)
      val c   = Property(0)
      val sum = computed { a() + b() }
      change("sum", sum)
      change("b", b)
      invalidation("a #1", a)
      change("a #2", a)
      invalidation("a #3", a)
      change("c", c)
      Property.batch {
        b.set(1)
        a.set(1)
      }
      log("batch (b then a) returned")
      // A source queued by a listener during the drain is delivered before a derived value still queued.
      a.onChange((_, n) => if n == 5 then c.set(5))
      a.set(5)
      log("a.set(5) returned")
    }

    scenario("diamond") {
      // 8.4: no glitch; d marked once, validated once.
      var evaluations = 0
      val a = Property(1)
      val b = computed { a() * 2 }
      val c = computed { a() + 1 }
      val d = computed {
        evaluations += 1
        b() + c()
      }
      d.onChange((o, n) => log(s"d $o -> $n"))
      expect("evaluations after registration", evaluations, 1)
      a.set(2)
      expect("evaluations after a.set(2)", evaluations, 2)
      Property.batch {
        a.set(3)
        a.set(4)
      }
      expect("evaluations after a batch of two writes", evaluations, 3)
    }

    scenario("cut-off") {
      // 5.3: a body runs only if a dependency's version changed; a map with an unchanged result notifies nobody (6.6).
      var flagRuns = 0
      var viewRuns = 0
      val text     = Property("")
      val flag = computed {
        flagRuns += 1
        text().isEmpty
      }
      val view = computed {
        viewRuns += 1
        if flag() then "empty" else "filled"
      }
      change("view", view)
      text.set("a")
      text.set("ab")
      text.set("abc")
      expect("flag runs", flagRuns, 4)
      expect("view runs (not re-run for keystrokes that leave flag unchanged)", viewRuns, 2)
      val nonEmpty = text.map(_.nonEmpty)
      change("map", nonEmpty)
      text.set("abcd")
      log("text.set(\"abcd\") returned (map unchanged: no event)")
      text.set("")
    }

    scenario("reentrant-dependent-reset") {
      // 8.5: a listener resets a dependent source; G1 to G3.
      val country = Property("DE")
      val city    = Property("Berlin")
      val wCountry = Watch("country", country)
      country.onChange((_, _) => city.set(""))
      val wCity  = Watch("city", city)
      val label  = computed { s"${city()}, ${country()}" }
      val wLabel = Watch("label", label)
      country.set("FR")
      wCountry.g2()
      wCity.g2()
      wLabel.g2()
      expect("label events (delivered once, after both sources: G3)", wLabel.events, 1)
      city.set("Paris")
      wLabel.g2()
    }

    scenario("reentrant-self-normalisation") {
      // 8.5: a listener normalises its own property; later listeners see get ahead of their event, then a further event.
      val name   = Property("")
      val before = Watch("before", name)
      name.onChange((_, n) => if n != n.trim then name.set(n.trim))
      val after = Watch("after", name)
      name.set("  Ann ")
      before.g2()
      after.g2()
      expect("events of the listener before", before.events, 2)
      expect("events of the listener after", after.events, 2)
    }

    scenario("flag-idiom-fails-in-batch") {
      // 8.5, 10.4: a flag around the component's own write works at top level only.
      val errors    = Property("")
      var rendering = false
      errors.onChange((_, n) => if rendering then log(s"own write filtered: $n") else log(s"taken for an external change: $n"))
      def render(m: String): Unit =
        rendering = true
        errors.set(m)
        rendering = false
      render("top level")
      Property.batch(render("in a batch"))
      val trigger = Property(0)
      trigger.onChange((_, _) => render("in a listener"))
      trigger.set(1)
      log("the last two own writes were taken for external changes: the flag idiom breaks under queued delivery")
    }

    scenario("skip-pending-replaces-flag") {
      // 10.4: skipPending() inside a batch, after the own write.
      val errors = Property("")
      val own    = errors.onChange((_, n) => log(s"own listener: external change $n"))
      val other  = Watch("other", errors)
      def render(m: String): Unit = Property.batch {
        errors.set(m)
        own.skipPending()
      }
      render("a")
      Property.batch {
        errors.set("foreign")
        render("b")
      }
      log("a foreign change in the same batch was dropped for the own listener too (10.4)")
      errors.set("c")
      val trigger = Property(0)
      trigger.onChange((_, _) => render("from a listener"))
      trigger.set(1)
      other.g2()
    }

    scenario("skip-pending-during-delivery") {
      // 5.6, 10.4: skipPending() for a later listener during a delivery: the baseline does not move back.
      val p                  = Property(0)
      var subB: Subscription = null
      p.onChange { (o, n) =>
        if n == 1 then
          log(s"A ($o, $n) calls B.skipPending()")
          subB.skipPending()
        else log(s"A ($o, $n)")
      }
      subB = p.onChange((o, n) => log(s"B ($o, $n)"))
      val c = Watch("C", p)
      p.set(1)
      p.set(2)
      c.g2()
      // On a derived value skipPending() validates first.
      val src = Property(1)
      val dbl = computed { src() * 2 }
      val sd  = dbl.onChange((o, n) => log(s"dbl ($o, $n)"))
      Property.batch {
        src.set(5)
        sd.skipPending()
      }
      log("batch with dbl's skipPending returned")
      src.set(6)
    }
