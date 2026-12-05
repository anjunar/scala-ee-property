package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 5.3, 5.4, 9.3 to 9.5, section 11: computed values, map, batches. */
object ComputedScenarios:
  def register(): Unit =

    scenario("computed-lazy-and-cached") {
      // 5.3, 9.4: evaluated only when validated and a dependency changed; no read triggers a notification.
      var evals = 0
      val p     = Property(1)
      val c = computed {
        evals += 1
        p() * 2
      }
      expect("evaluations after creation", evals, 0)
      expect("toString before evaluation", c.toString, "computed (not evaluated)")
      expect("c.get", c.get, 2)
      expect("c.get again", c.get, 2)
      expect("evaluations (cold, cached)", evals, 1)
      p.set(2)
      expect("evaluations after a write nobody observes", evals, 1)
      expect("c.get", c.get, 4)
      expect("toString", c.toString, "computed(4)")
      // A derived value with only invalidation listeners is evaluated once to learn its dependencies (9.4).
      var evals2 = 0
      val c2 = computed {
        evals2 += 1
        p() + 1
      }
      invalidation("c2", c2)
      expect("evaluations of c2 after registering an invalidation listener", evals2, 1)
      p.set(3)
      expect("evaluations of c2 after the invalidation", evals2, 1)
      expect("c2.get", c2.get, 4)
      expect("evaluations of c2 after the read", evals2, 2)
    }

    scenario("computed-conditional-dependencies") {
      // 5.4, A-P9: a read the body skips is not a dependency.
      val detailed = Property(false)
      val first    = Property("John")
      val last     = Property("Smith")
      var evals    = 0
      val shown = computed {
        evals += 1
        if detailed() then s"${first()} ${last()}" else first()
      }
      Watch("shown", shown)
      last.set("Doe")
      expect("evaluations after a write to an unread source", evals, 1)
      detailed.set(true)
      last.set("Roe")
      expect("evaluations", evals, 3)
      detailed.set(false)
      last.set("Poe")
      expect("evaluations after the source is no longer read", evals, 4)
      // The same, cold.
      var coldEvals = 0
      val cold = computed {
        coldEvals += 1
        if detailed() then last() else first()
      }
      expect("cold.get", cold.get, "John")
      last.set("Moe")
      expect("cold.get after a write to an unread source", cold.get, "John")
      expect("cold evaluations", coldEvals, 1)
    }

    scenario("computed-with-custom-equality") {
      val input = Property(11)
      val sameDecade: Equality[Int] = (left, right) => left / 10 == right / 10
      val value = computedWith(sameDecade) { input() }
      var dependentEvaluations = 0
      val dependent = computed {
        dependentEvaluations += 1
        value() * 2
      }
      val valueWatch = Watch("value", value)
      val dependentWatch = Watch("dependent", dependent)

      input.set(19)
      expect("value events for an equal result", valueWatch.events, 0)
      expect("dependent evaluations for an equal result", dependentEvaluations, 1)
      input.set(20)
      expect("value events for an unequal result", valueWatch.events, 1)
      expect("dependent events for an unequal result", dependentWatch.events, 1)
      expect("dependent evaluations for an unequal result", dependentEvaluations, 2)
      valueWatch.g2()
      dependentWatch.g2()
    }

    scenario("computed-cycle") {
      // 5.3, 9.5: detected at validation, on every attempt.
      var bRef: ReadOnlyProperty[Int] = null
      val a                           = computed { bRef() + 1 }
      val b                           = computed { a() + 1 }
      bRef = b
      expectThrow("a.get")(_.isInstanceOf[CycleException])(a.get)
      expectThrow("a.get again")(_.isInstanceOf[CycleException])(a.get)
      expectThrow("b.get")(_.isInstanceOf[CycleException])(b.get)
      expectThrow("a.onChange")(_.isInstanceOf[CycleException])(a.onChange((_, _) => ()))
      var selfRef: ReadOnlyProperty[Int] = null
      val s                              = computed { selfRef() }
      selfRef = s
      expectThrow("s.get (reads itself)")(_.isInstanceOf[CycleException])(s.get)
    }

    scenario("computed-cycle-cools-with-last-observer") {
      val gate = Property(true)
      var leftRef: ReadOnlyProperty[Int] = null
      val right = computed { leftRef() + 1 }
      val left = computed { if gate() then right() else 0 }
      leftRef = left
      val leftSubscription = left.onInvalidate(() => ())
      val rightSubscription = right.onInvalidate(() => log("right invalidated"))

      leftSubscription.close()
      expect("the remaining observer keeps the cycle hot", left.node.hot && right.node.hot, true)
      gate.set(false)
      expect("right recovers after breaking the cycle", right.get, 1)
      rightSubscription.close()
      expect("the source after both subscriptions close", gate.node.dependentCount, 0)

      gate.set(true)
      val onlySubscription = left.onInvalidate(() => ())
      expectThrow("left.get with only one observer")(_.isInstanceOf[CycleException])(left.get)
      onlySubscription.close()
      expect("the cycle is cold after its last subscription closes", left.node.hot || right.node.hot, false)
      expect("the source after the cycle cools", gate.node.dependentCount, 0)
    }

    scenario("computed-write-rejected") {
      // 5.4: a write inside a body to a property with listeners is rejected before anything is stored.
      val observed = Property(0)
      observed.onChange((o, n) => log(s"FAIL observed ($o, $n)"))
      val bad = computed {
        observed.set(1)
        1
      }
      expectThrow("bad.get")(t => t.isInstanceOf[PropertyException])(bad.get)
      expect("observed.get", observed.get, 0)
      // [U]: a write to a property nobody observes is not detected; nothing depends on it.
      val unobserved = Property(0)
      val sneaky = computed {
        unobserved.set(7)
        2
      }
      expect("sneaky.get", sneaky.get, 2)
      expect("unobserved.get (the [U] case)", unobserved.get, 7)
    }

    scenario("computed-escaped-tracker") {
      // 5.4: a tracked read through a closed tracker is rejected.
      var escaped: Tracking = null
      val p                 = Property(1)
      val c = computed {
        escaped = summon[Tracking]
        p()
      }
      expect("c.get", c.get, 1)
      expectThrow("p()(using escaped)")(_.isInstanceOf[PropertyException])(p()(using escaped))
      var lazyValues: LazyList[Int] = null
      val c2 = computed {
        lazyValues = LazyList.from(0).map(i => i + p())
        1
      }
      expect("c2.get", c2.get, 1)
      expectThrow("forcing a lazy collection built in the body")(_.isInstanceOf[PropertyException])(lazyValues.head)
    }

    scenario("map") {
      // 9.3: map is cached and notifies nobody when its result does not change.
      val p     = Property(3)
      var evals = 0
      val parity = p.map { v =>
        evals += 1
        v % 2
      }
      Watch("parity", parity)
      p.set(5)
      log("p.set(5) returned (parity unchanged: no event)")
      p.set(4)
      expect("evaluations", evals, 3)
      val label = parity.map(v => if v == 0 then "even" else "odd")
      Watch("label", label)
      p.set(7)
    }

    scenario("batch-nesting-and-result") {
      // 11.2, 11.4: nested batches are flattened; the result is returned; a batch in a listener belongs to the drain.
      val p = Property(0)
      Watch("p", p)
      val r = Property.batch {
        p.set(1)
        Property.batch {
          p.set(2)
          log("inner batch body ends")
        }
        log("outer batch body ends")
        42
      }
      expect("batch result", r, 42)
      val q = Property(0)
      Watch("q", q)
      p.onChange { (_, n) =>
        if n == 3 then
          Property.batch {
            q.set(1)
            log("the listener's batch ends (no delivery yet)")
          }
          log("the listener returns")
      }
      p.set(3)
    }

    scenario("batch-return-from-the-body") {
      // 11.2: a return out of an inline batch body still ends the batch.
      val p = Property(0)
      Watch("p", p)
      def early(): Int =
        Property.batch {
          p.set(5)
          if p.get == 5 then return 1
          0
        }
      expect("early()", early(), 1)
      idle("after the return")
    }
