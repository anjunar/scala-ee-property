package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 5.7, 5.8, 9.1, 9.2, 9.5: unidirectional and bidirectional bindings. */
object BindingScenarios:
  private def isProperty(t: Throwable): Boolean =
    t.isInstanceOf[PropertyException] && !t.isInstanceOf[CycleException] && !t.isInstanceOf[BoundPropertyException]

  def register(): Unit =

    scenario("bind-basic") {
      // 9.1: the target follows its source; set throws; the change at bind is delivered; closing unbinds.
      val source = Property("x")
      val target = Property("t")
      val w      = Watch("target", target)
      val sub    = target.bind(source)
      expect("target.isBound", target.isBound, true)
      expectThrow("target.set(\"y\")")(_.isInstanceOf[BoundPropertyException])(target.set("y"))
      source.set("y")
      sub.close()
      expect("target.isBound after closing", target.isBound, false)
      source.set("z")
      log("source.set(\"z\") returned (target unbound: no event)")
      target.set("own")
      // Closing an old subscription does not unbind a later binding.
      val s2 = target.bind(source)
      target.unbind()
      val s3 = target.bind(source)
      s2.close()
      expect("still bound after closing the old subscription", target.isBound, true)
      s3.close()
      expect("unbound after closing the current one", target.isBound, false)
      w.g2()
      // Binding to a computed value; modify on a bound property throws.
      val n      = Property(2)
      val square = Property(0)
      Watch("square", square)
      square.bind(n.map(v => v * v))
      n.set(3)
      expectThrow("square.modify(_ + 1)")(_.isInstanceOf[BoundPropertyException])(square.modify(_ + 1))
    }

    scenario("bind-unbind-with-an-undelivered-change") {
      // 5.8: unbind keeps the version; a change that was not yet delivered stays and is delivered as the property's.
      val source = Property(0)
      val target = Property(0)
      Watch("target", target)
      target.bind(source)
      Property.batch {
        source.set(1)
        target.unbind()
        log(s"unbound inside the batch, target.get=${target.get}")
      }
      expect("target.isBound", target.isBound, false)
      source.set(2)
      log("source.set(2) returned (no event for the unbound target)")
    }

    scenario("bind-cold-computed-no-stale-value") {
      // 5.8, 21: a cold computed over a property that is bound, written through its source and unbound.
      val source = Property(1)
      val target = Property(0)
      target.bind(source)
      val c = computed { target() * 100 }
      expect("c.get", c.get, 100)
      source.set(2)
      target.unbind()
      expect("target.get after unbind", target.get, 2)
      expect("c.get (no stale value)", c.get, 200)
      target.set(3)
      expect("c.get after a write to the unbound target", c.get, 300)
    }

    scenario("unbind-recovers-from-a-bound-failure") {
      val value   = Property(1)
      val failing = Property(false)
      val source  = computed { if failing() then throw Boom(38) else value() }
      val target  = Property(0)
      val binding = target.bind(source)
      val cold    = computed { target() + 1 }
      val hot     = computed { target() + 1 }
      val watch   = Watch("hot", hot)
      expect("cold.get before the failure", cold.get, 2)

      Property.batch {
        value.set(2)
        expect("target.get (last good value)", target.get, 2)
        failing.set(true)
        expectThrow("cold.get when bound source fails")(_.isInstanceOf[Boom])(cold.get)
        expectThrow("hot.get when bound source fails")(_.isInstanceOf[Boom])(hot.get)
        binding.close()
        expect("target.get after unbind", target.get, 2)
        expect("cold.get after unbind", cold.get, 3)
        expect("hot.get after unbind", hot.get, 3)
        expect("hot change events inside the batch", watch.events, 0)
      }

      expect("hot change events after the batch", watch.events, 1)
      watch.g2()
    }

    scenario("bind-rejections-and-cycles") {
      // 9.1, 9.5: rebind, self, cycles of bound properties, bidirectional exclusion; cycles through computed values.
      val a = Property(1)
      val b = Property(2)
      val c = Property(3)
      a.bind(b)
      expectThrow("a.bind(c) (already bound)")(isProperty)(a.bind(c))
      expectThrow("c.bind(c)")(isProperty)(c.bind(c))
      expectThrow("b.bind(a)")(_.isInstanceOf[CycleException])(b.bind(a))
      expect("b.isBound after the rejected bind", b.isBound, false)
      b.bind(c)
      expectThrow("c.bind(a) (a -> b -> c -> a)")(_.isInstanceOf[CycleException])(c.bind(a))
      expect("a.get", a.get, 3)
      val x = Property(0)
      val y = Property(0)
      x.bindBidirectional(y)
      expectThrow("x.bind(c) (x is bound bidirectionally)")(isProperty)(x.bind(c))
      expectThrow("a.bindBidirectional(x) (a is bound)")(isProperty)(a.bindBidirectional(x))
      // A cycle through a computed value is detected at validation, on every read.
      val m = Property(0)
      val n = Property(0)
      m.bind(computed { n() + 1 })
      n.bind(m)
      expectThrow("n.get")(_.isInstanceOf[CycleException])(n.get)
      expectThrow("n.get again")(_.isInstanceOf[CycleException])(n.get)
      expectThrow("m.get")(_.isInstanceOf[CycleException])(m.get)
      n.unbind()
      expect("m.get after n.unbind()", m.get, 1)
    }

    scenario("bind-and-bind-bidirectional-with-a-failing-listener") {
      // 9.1, 9.2: if the drain started by the binding throws, the binding is undone; values are kept.
      val source = Property(1)
      val target = Property(0)
      target.onChange((_, _) => throw Boom(8))
      attempt("target.bind(source)")(target.bind(source))
      expect("target.isBound", target.isBound, false)
      expect("target.get (kept)", target.get, 1)
      source.set(5)
      expect("target.get after source.set(5)", target.get, 1)
      val a = Property(0)
      val b = Property(1)
      a.onChange((_, _) => throw Boom(10))
      attempt("a.bindBidirectional(b)")(a.bindBidirectional(b))
      expect("a.get (adopted, kept)", a.get, 1)
      b.set(2)
      expect("a.get after b.set(2) (binding closed)", a.get, 1)
    }

    scenario("bind-drain-and-cleanup-both-fail") {
      val failing = Property(false)
      val sourceFailure = Boom(39)
      val source = computed { if failing() then throw sourceFailure else 2 }
      val target = Property(1)
      val listenerFailure = Boom(40)
      val cleanupFailure = Boom(41)
      target.onChange { (_, _) =>
        failing.set(true)
        throw listenerFailure
      }
      target.onInvalidate(() => if !target.isBound then throw cleanupFailure)

      expectThrow("bind keeps its original and cleanup failures") { thrown =>
        (thrown eq listenerFailure) && thrown.getSuppressed.toSeq == Seq(sourceFailure, cleanupFailure)
      }(target.bind(source))
      expect("target.isBound", target.isBound, false)
      expect("target.get (last good value)", target.get, 2)
    }

    scenario("bidirectional-basic") {
      // 9.2: a adopts b's value; a write to either side writes the other within the call; closing keeps the values.
      val a = Property("a")
      val b = Property("b")
      Watch("a", a)
      Watch("b", b)
      val sub = a.bindBidirectional(b)
      a.set("x")
      b.set("y")
      a.set("y")
      log("a.set(\"y\") returned (equal: suppressed)")
      sub.close()
      a.set("z")
      expect("b.get after closing", b.get, "y")
    }

    scenario("bidirectional-batch-last-write-wins") {
      // 9.2: both sides written in one batch: the last write wins; each listener once.
      val a = Property(0)
      val b = Property(0)
      a.bindBidirectional(b)
      Watch("a", a)
      Watch("b", b)
      Property.batch {
        a.set(1)
        b.set(2)
        log(s"inside the batch: a=${a.get} b=${b.get}")
      }
      expect("a.get", a.get, 2)
      expect("b.get", b.get, 2)
    }

    scenario("bidirectional-correction-through-the-partner") {
      // 9.2: a listener of a that corrects a through b writes a within that call; the pair never diverges.
      val a = Property(0)
      val b = Property(0)
      a.bindBidirectional(b)
      a.onChange { (_, n) =>
        if n < 0 then
          b.set(0)
          log(s"a's listener corrected through b: a=${a.get} b=${b.get}")
      }
      val wa = Watch("a", a)
      val wb = Watch("b", b)
      a.set(-5)
      wa.g2()
      wb.g2()
    }

    scenario("bidirectional-conversion-007") {
      // 9.2: echo suppression: "007" is not rewritten to "7" while the user types.
      val age     = Property(0)
      val ageText = Property("")
      Watch("age", age)
      Watch("ageText", ageText)
      ageText.bindBidirectional(age, to = _.toInt, from = _.toString)
      ageText.set("007")
      expect("ageText.get", ageText.get, "007")
      age.set(8)
      ageText.set("08")
      expect("age.get", age.get, 8)
    }

    scenario("bidirectional-conversion-failure") {
      // 9.2: the written side keeps its new value, the other its old one; the failure reaches the writer.
      val age     = Property(3)
      val ageText = Property("")
      ageText.bindBidirectional(age, to = _.toInt, from = _.toString)
      Watch("age", age)
      Watch("ageText", ageText)
      attempt("ageText.set(\"x\")")(ageText.set("x"))
      expect("ageText.get", ageText.get, "x")
      expect("age.get", age.get, 3)
      ageText.set("4")
      expect("age.get after a valid write", age.get, 4)
      // A failing conversion at the start: no binding.
      val t = Property("y")
      val n = Property(0)
      attempt("n.bindBidirectional(t, _.toString, _.toInt)")(n.bindBidirectional(t, _.toString, _.toInt))
      t.set("1")
      expect("n.get (no binding)", n.get, 0)
    }

    scenario("bidirectional-chains-and-rings") {
      // 9.2: chains propagate within one write; rings stop at the binding already writing.
      val a = Property(0)
      val b = Property(0)
      val c = Property(0)
      a.bindBidirectional(b)
      b.bindBidirectional(c)
      Watch("a", a)
      Watch("c", c)
      a.set(1)
      c.set(2)
      expect("b.get", b.get, 2)
      // A ring whose conversions do not round-trip terminates.
      val x = Property(0)
      val y = Property(0)
      val z = Property(0)
      y.bindBidirectional(x, to = _ - 1, from = _ + 1)
      z.bindBidirectional(y, to = _ - 1, from = _ + 1)
      x.bindBidirectional(z, to = _ - 1, from = _ + 1)
      log(s"after binding the ring: x=${x.get} y=${y.get} z=${z.get}")
      x.set(10)
      log(s"after x.set(10): x=${x.get} y=${y.get} z=${z.get}")
    }

    scenario("bidirectional-rejections") {
      val a = Property(0)
      val b = Property(0)
      expectThrow("a.bindBidirectional(a)")(isProperty)(a.bindBidirectional(a))
      a.bindBidirectional(b)
      expectThrow("a.bindBidirectional(b) again")(isProperty)(a.bindBidirectional(b))
      expectThrow("b.bindBidirectional(a)")(isProperty)(b.bindBidirectional(a))
    }
