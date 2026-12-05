package com.anjunar.scalaee.property.conformance

import scala.util.boundary

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 8.6 and 8.7: propagation limits and exceptions during dispatch. */
object FailureScenarios:
  private def isLimit(t: Throwable): Boolean = t.isInstanceOf[PropagationLimitException]

  def register(): Unit =

    scenario("limit-per-observable-scalar") {
      // 8.6: an observable delivered for the 101st time in one drain is set aside and keeps its changes.
      val p       = Property(0)
      var calls   = 0
      var logging = false
      p.onChange { (o, n) =>
        calls += 1
        if logging then log(s"p ($o, $n)")
        if n < 150 then p.set(n + 1)
      }
      expectThrow("p.set(1)")(isLimit)(p.set(1))
      expect("listener calls", calls, 100)
      expect("p.get", p.get, 101)
      logging = true
      p.set(200)
      log("the kept change (101) was delivered with the next write, from the listener's baseline 100")
      expect("listener calls", calls, 101)
    }

    scenario("limit-per-observable-derived") {
      // 8.6: the same for a derived value; its kept change is queued again by the marking of the next write.
      val p       = Property(0)
      val d       = computed { p() }
      var calls   = 0
      var logging = false
      d.onChange { (o, n) =>
        calls += 1
        if logging then log(s"d ($o, $n)")
        if n < 150 then p.set(n + 1)
      }
      expectThrow("p.set(1)")(isLimit)(p.set(1))
      expect("listener calls", calls, 100)
      expect("p.get", p.get, 101)
      logging = true
      p.set(200)
      expect("listener calls", calls, 101)
    }

    scenario("limit-retains-derived-change-through-invalid-dependency") {
      def check(bodyFailure: Option[Boom]): Unit =
        val input = Property(0)
        val intermediate = computed { input() + 1 }
        val output = computed { intermediate() + 1 }
        val listenerFailure = Boom(42)
        var calls = 0
        var lastDelivery = (0, 0)

        output.onChange { (before, after) =>
          calls += 1
          lastDelivery = (before, after)
          if after <= 102 then input.set(input.get + 1)
          if calls == 1 then throw listenerFailure
        }

        bodyFailure match
          case None =>
            expectThrow("the limit carries the listener failure") { t =>
              isLimit(t) && t.getSuppressed.toVector == Vector(listenerFailure)
            }(input.set(1))
          case Some(failure) =>
            expectThrow("the batch body failure carries the limit and the listener failure") { t =>
              (t eq failure) && (t.getSuppressed.toList match
                case (_: PropagationLimitException) :: listener :: Nil => listener eq listenerFailure
                case _ => false)
            } {
              Property.batch {
                input.set(1)
                throw failure
              }
            }
        expect("deliveries before the limit", calls, 100)
        expect("input after the limit", input.get, 101)
        input.set(200)
        expect("deliveries after the next write", calls, 101)
        expect("the retained change starts from its last delivery", lastDelivery, (102, 202))

      check(None)
      check(Some(Boom(43)))
    }

    scenario("limit-per-drain") {
      // 8.6: a drain that made 100,000 repeat deliveries stops; the observables still queued keep their changes.
      val n     = 1100
      val ps    = Array.fill(n)(Property(0))
      var calls = 0
      var stop  = false
      for i <- 0 until n do
        ps(i).onChange { (_, v) =>
          calls += 1
          if !stop then ps((i + 1) % n).set(v + 1)
        }
      try
        ps(0).set(1)
        log("FAIL ps(0).set(1) returned")
      catch
        case t: PropagationLimitException =>
          log(s"ok ps(0).set(1) threw PropagationLimitException; names the drain limit: ${t.getMessage.contains("the drain stopped after 100000 repeat deliveries")}")
      expect("listener calls (1,100 first deliveries and 100,000 repeats)", calls, 101100)
      stop = true
      val stopped = 101100 % n
      log(s"the drain stopped before delivering ps($stopped) again")
      ps(stopped).set(-1)
      expect("listener calls after the next write to the stopped property", calls, 101101)
    }

    scenario("no-limit-for-a-large-batch") {
      // 8.6: only repeat deliveries count; a batch writing 100,001 observed properties meets no limit.
      val n     = 100001
      val ps    = Array.fill(n)(Property(0))
      var calls = 0
      ps.foreach(_.onChange((_, _) => calls += 1))
      attempt("batch writing 100,001 observed properties") {
        Property.batch(ps.foreach(_.set(1)))
      }
      expect("listener calls", calls, n)
    }

    scenario("no-limit-for-a-graph-handed-between-threads") {
      // 5.2, 8.6, 16.1: deliveries are stamped with the context; a graph handed between threads is never charged with
      // the other thread's deliveries. On Scala.js both parts run on the one thread (16.3).
      val p      = Property(0)
      var calls  = 0
      var target = 0
      p.onChange { (_, n) =>
        calls += 1
        if n < target then p.set(n + 1)
      }
      attempt("on a fresh thread: 60 deliveries in its first drain") {
        Platform.onFreshThread {
          target = 60
          p.set(1)
        }
      }
      attempt("on another fresh thread: 60 more in its first drain") {
        Platform.onFreshThread {
          target = 120
          p.set(61)
        }
      }
      expect("listener calls", calls, 120)
      expect("p.get", p.get, 120)
    }

    scenario("failures-collected") {
      // 8.7: listener failures are collected, the remaining listeners still run, the first carries the others.
      val p = Property(0)
      p.onChange { (_, n) =>
        log(s"L1 ($n) throws Boom(1)")
        throw Boom(1)
      }
      p.onChange { (_, n) =>
        log(s"L2 ($n) throws Boom(2)")
        throw Boom(2)
      }
      p.onChange((_, n) => log(s"L3 ($n)"))
      attempt("p.set(1)")(p.set(1))
      expect("p.get (stored, nothing undone)", p.get, 1)
    }

    scenario("failures-same-throwable-once") {
      // 8.7: the same throwable rethrown by two listeners is collected once.
      val shared = Boom(7)
      val p      = Property(0)
      p.onChange((_, _) => throw shared)
      p.onChange((_, _) => throw shared)
      attempt("p.set(1)")(p.set(1))
    }

    scenario("failures-cached-not-collected-again") {
      // 8.7: a result that a derived value cached in an earlier drain is not collected again.
      val s = Property(0)
      val y = computed { s() > 0 }
      val x = computed { if y() then throw Boom(3) else s() - 5 }
      x.onChange((o, n) => log(s"x ($o, $n)"))
      attempt("s.set(1)")(s.set(1))
      attempt("s.set(2) (y unchanged: x keeps its cached failure)")(s.set(2))
      attempt("x.get")(x.get)
      attempt("s.set(-1) (x recovers)")(s.set(-1))
    }

    scenario("failures-fatal-resets-the-context") {
      // 8.7: a fatal error stops the drain at once and resets the context; queued changes keep their records.
      val p1 = Property(0)
      val p2 = Property(0)
      p1.onChange { (_, n) =>
        log(s"p1 ($n) throws StackOverflowError")
        throw StackOverflowError("test")
      }
      val w2 = Watch("p2", p2)
      attempt("batch { p1.set(1); p2.set(1) }") {
        Property.batch {
          p1.set(1)
          p2.set(1)
        }
      }
      idle("after the fatal error")
      p2.set(2)
      log("p2's kept change was delivered with the next write")
      // A fatal error in a batch body resets without a drain (11.5).
      val p3 = Property(0)
      Watch("p3", p3)
      attempt("batch { p3.set(1); throw OutOfMemoryError }") {
        Property.batch {
          p3.set(1)
          throw OutOfMemoryError("test")
        }
      }
      idle("after the fatal body")
      p3.set(2)
      w2.g2()
    }

    scenario("failures-fatal-retain-interrupted-delivery") {
      val input = Property(0)
      val intermediate = computed { input() * 2 }
      val output = computed { intermediate() + 1 }
      val outputWatch = Watch("output", output)
      val bodyFailure = OutOfMemoryError("fatal batch body")
      expectThrow("fatal error in a batch body")(_ eq bodyFailure) {
        Property.batch {
          input.set(1)
          throw bodyFailure
        }
      }
      idle("after the fatal batch body")
      expect("output events after the fatal batch", outputWatch.events, 0)
      input.set(2)
      expect("output events after a new write through its invalid dependency", outputWatch.events, 1)
      outputWatch.g2()

      val leafInput = Property(0)
      val evaluationFailure = OutOfMemoryError("fatal derived body")
      val leaf = computed {
        val value = leafInput()
        if value == 1 then throw evaluationFailure
        value
      }
      val leafWatch = Watch("leaf", leaf)
      expectThrow("fatal error in derived validation")(_ eq evaluationFailure)(leafInput.set(1))
      idle("after the fatal validation")
      expect("leaf events after the fatal validation", leafWatch.events, 0)
      leafInput.set(2)
      expect("leaf events after recovery", leafWatch.events, 1)
      leafWatch.g2()

      val p = Property(0)
      val callbackFailure = OutOfMemoryError("fatal listener")
      var first = Vector.empty[(Int, Int)]
      p.onChange { (before, after) =>
        first :+= ((before, after))
        if after == 1 then throw callbackFailure
      }
      val second = Watch("second", p)
      expectThrow("fatal error in the first listener")(_ eq callbackFailure)(p.set(1))
      idle("after the fatal listener")
      expect("second listener events after the fatal callback", second.events, 0)
      p.set(2)
      expect("the first listener starts from the event it received", first, Vector((0, 1), (1, 2)))
      expect("second listener events after recovery", second.events, 1)
      second.g2()
    }

    scenario("failures-break-out-of-a-batch") {
      // 8.7: a boundary.break out of a batch body; with a failing listener the listener failure carries the rest.
      val p = Property(0)
      p.onChange((_, n) => log(s"p ($n)"))
      val r1 = boundary {
        Property.batch {
          p.set(1)
          boundary.break(5)
        }
        0
      }
      expect("boundary result without a failing listener", r1, 5)
      val q = Property(0)
      q.onChange { (_, n) =>
        log(s"q ($n) throws Boom(9)")
        throw Boom(9)
      }
      attempt("boundary { batch { q.set(1); break(6) } }") {
        boundary {
          Property.batch {
            q.set(1)
            boundary.break(6)
          }
          0
        }
      }
    }

    scenario("failures-batch-body") {
      // 8.7, 11.5: the body's throwable first, carrying the listener failures; the changes are delivered.
      val p = Property(0)
      Watch("p", p)
      val f = Property(0)
      f.onChange((_, _) => throw Boom(12))
      attempt("batch { p.set(1); f.set(1); throw Boom(11) }") {
        Property.batch {
          p.set(1)
          f.set(1)
          throw Boom(11)
        }
      }
      expect("p.get (nothing rolled back)", p.get, 1)
    }
