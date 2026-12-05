package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 8.1, 8.8, 10.1, 10.2: listener kinds, the listener set during dispatch, observe, subscriptions. */
object ListenerScenarios:
  def register(): Unit =

    scenario("close-during-delivery") {
      // 8.8: closing takes effect at once, also within the running delivery.
      val p                  = Property(0)
      var subB: Subscription = null
      p.onChange { (o, n) =>
        log(s"A ($o, $n) closes B")
        subB.close()
      }
      subB = p.onChange((o, n) => log(s"B ($o, $n)"))
      p.onChange((o, n) => log(s"C ($o, $n)"))
      p.set(1)
      subB.close()
      expect("B closed (closing twice is harmless)", subB.isClosed, true)
      p.set(2)
    }

    scenario("register-during-a-pending-batch-and-delivery") {
      // 8.8: a listener registered while changes are pending receives only what changed after its baseline; one
      // registered during the delivery of its own observable is not called in that delivery.
      val p     = Property(0)
      val early = Watch("early", p)
      Property.batch {
        p.set(1)
        Watch("late", p)
        p.set(2)
      }
      var added = false
      p.onChange { (o, n) =>
        if !added then
          added = true
          log(s"registrar ($o, $n) registers D")
          p.onChange((o2, n2) => log(s"D ($o2, $n2)"))
      }
      p.set(3)
      log("p.set(3) returned (D not called in that delivery)")
      p.set(4)
      early.g2()
    }

    scenario("register-on-a-stale-derived-value-in-a-batch") {
      // 5.3, 21: batch { a.set(2); d.onChange(L); a.set(3) } delivers (4, 6) to L.
      val a = Property(1)
      val d = computed { a() * 2 }
      Property.batch {
        a.set(2)
        d.onChange((o, n) => log(s"L ($o, $n)"))
        a.set(3)
      }
      // The same with d already hot and queued when L registers.
      val a2 = Property(1)
      val d2 = computed { a2() * 2 }
      d2.onChange((o, n) => log(s"M ($o, $n)"))
      Property.batch {
        a2.set(2)
        d2.onChange((o, n) => log(s"L2 ($o, $n)"))
        a2.set(3)
      }
    }

    scenario("cold-hot-cold-while-queued") {
      // 5.3, 5.6: a derived value that becomes cold while queued leaves a stale queue entry, which the drain skips; when
      // it becomes hot again it starts from its validated value.
      val s                = Property(0)
      val c                = computed { s() * 10 }
      var l: Subscription  = null
      var l2: Subscription = null
      s.onChange { (_, n) =>
        if n == 1 then
          log("A closes L (c becomes cold) and registers L2 (c becomes hot again)")
          l.close()
          l2 = c.onChange((o, v) => log(s"L2 ($o, $v)"))
        else if n == 3 then
          log("A closes L2 (c becomes cold and stays cold)")
          l2.close()
      }
      l = c.onChange((o, v) => log(s"L ($o, $v)"))
      s.set(1)
      log("s.set(1) returned (stale entry skipped; L2's baseline is 10)")
      s.set(2)
      s.set(3)
      log("s.set(3) returned")
      expect("c.get (cold)", c.get, 30)
    }

    scenario("derived-failure-and-recovery") {
      // 5.3, 6.6: a failing validation at delivery is collected; change listeners keep their baselines; events carry
      // values, never failures.
      val a = Property(1)
      val d = computed { if a() < 0 then throw Boom(4) else a() * 10 }
      d.onChange((o, n) => log(s"d ($o, $n)"))
      invalidation("d", d)
      a.set(2)
      attempt("a.set(-1)")(a.set(-1))
      attempt("d.get")(d.get)
      attempt("a.set(-2)")(a.set(-2))
      a.set(3)
      log("the listener that last saw 20 received (20, 30)")
    }

    scenario("skip-pending-on-a-failed-derived-value") {
      val input = Property(1)
      val failure = Boom(40)
      val derived = computed {
        val value = input()
        if value < 0 then throw failure else value * 10
      }
      var skippedEvents = Vector.empty[(Int, Int)]
      val skips = derived.onChange((before, after) => skippedEvents :+= ((before, after)))
      val unskipped = Watch("unskipped", derived)

      expectThrow("the batch drain reports the validation failure")(_ eq failure) {
        Property.batch {
          input.set(2)
          expect("last good value before delivery", derived.get, 20)
          input.set(-1)
          skips.skipPending()
          log("skipPending returned after failed validation")
        }
      }
      expect("skipping listener events before recovery", skippedEvents.size, 0)
      input.set(3)
      expect("skipping listener events after recovery", skippedEvents, Vector((20, 30)))
      unskipped.g2()
    }

    scenario("invalidation-listener-on-an-invalid-derived-value") {
      // 8.1: called once per valid-to-invalid transition; registration validates.
      val a  = Property(0)
      val d  = computed { a() + 1 }
      d.onInvalidate(() => log("I1"))
      a.set(1)
      a.set(2)
      log("a.set(2) returned (d still invalid: not invalidated again until read)")
      d.onInvalidate(() => log("I2"))
      log("I2 registered (validates d)")
      a.set(3)
      expect("d.get", d.get, 4)
      a.set(4)
      // Invalidation listeners of a source: once per delivery in which the version moved.
      val s = Property(0)
      invalidation("s", s)
      Property.batch {
        s.set(1)
        s.set(2)
      }
    }

    scenario("observe") {
      // 10.2: register, then call at once with the current value, as a delivery.
      val p = Property(1)
      p.observe(v => log(s"observe p $v"))
      p.set(2)
      // A first call that writes: queued, delivered after it.
      val q = Property(0)
      Watch("q", q)
      q.observe { v =>
        if v == 0 then
          log("first call writes q := 5")
          q.set(5)
        else log(s"observe q $v")
      }
      log("q.observe returned")
      // Inside a batch the first call runs at once; its writes are delivered at the batch's end.
      val r = Property(0)
      Watch("r", r)
      Property.batch {
        r.observe { v =>
          log(s"r observer $v")
          if v == 0 then r.set(1)
        }
        log("still in the batch")
      }
      // A failing first call: the registration is closed, the queued writes are still delivered, the failure propagates.
      val f = Property(1)
      Watch("f", f)
      attempt("f.observe(failing first call)") {
        f.observe { v =>
          f.set(2)
          throw Boom(5)
        }
      }
      f.set(3)
      log("f.set(3) returned (the failed observer was closed)")
      // On a derived value whose validation fails, observe fails with that exception.
      val bad = computed[Int](throw Boom(6))
      attempt("bad.observe")(bad.observe(v => log(s"bad $v")))
    }

    scenario("observe-closes-after-its-drain-fails") {
      val p = Property(0)
      val failure = Boom(41)
      p.onChange((_, next) => if next == 1 then throw failure)
      var seen = Vector.empty[Int]

      expectThrow("the drain started by observe fails")(_ eq failure) {
        p.observe { value =>
          seen :+= value
          if value == 0 then p.set(1)
        }
      }
      expect("observe calls before its drain ends", seen, Vector(0, 1))
      p.set(2)
      expect("observe calls after a later write", seen, Vector(0, 1))
    }

    scenario("subscriptions-group") {
      // 10.1: reverse order, continue after a failure, rethrow the first with the others suppressed.
      val group = Subscriptions()
      group += Subscription.onClose(log("close 1"))
      group += Subscription.onClose {
        log("close 2 throws Boom(21)")
        throw Boom(21)
      }
      group += Subscription.onClose {
        log("close 3 throws Boom(22)")
        throw Boom(22)
      }
      group += Subscription.onClose(log("close 4"))
      attempt("group.close()")(group.close())
      expect("group.isClosed", group.isClosed, true)
      group += Subscription.onClose(log("added to a closed group: closed at once"))
      group.close()
      log("group.close() again returned")
      // -= removes without closing.
      val g2 = Subscriptions()
      val s  = Subscription.onClose(log("FAIL s was closed"))
      g2 += s
      g2 -= s
      g2.close()
      expect("s.isClosed", s.isClosed, false)
      // Members closed on their own are dropped when the group next grows (L-P5).
      val g3 = Subscriptions()
      val p  = Property(0)
      val members = (1 to 4).map(i => p.onChange((_, n) => log(s"member $i ($n)")))
      members.foreach(g3 += _)
      members(0).close()
      members(2).close()
      g3 += p.onChange((_, n) => log(s"member 5 ($n)"))
      expect("group after growing", g3.toString, "Subscriptions(size 3)")
      p.set(1)
      // skipPending on every member.
      Property.batch {
        p.set(2)
        g3.skipPending()
      }
      log("batch with g3.skipPending() returned (no member called)")
      g3.close()
      p.set(3)
      log("p.set(3) returned (all members closed)")
      // Subscription.empty and onClose.
      expect("Subscription.empty.isClosed", Subscription.empty.isClosed, true)
      Subscription.empty.close()
      val once = Subscription.onClose(log("onClose action"))
      once.close()
      once.close()
      expect("onClose ran once; isClosed", once.isClosed, true)
    }
