package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.internal.Context
import Scenarios.*

/** Limit diagnostics run against an idle propagation context, even when stored values cannot be formatted. */
object LimitDiagnosticsScenarios:
  private final class Unprintable(val value: Int, failure: Throwable):
    override def toString: String =
      if !Context.current.isIdle then throw IllegalStateException("description ran before the context was idle")
      throw failure

  def register(): Unit =
    scenario("limit-diagnostics-survive-throwing-to-string") {
      val listenerFailure = Boom(1)
      val descriptionFailure = Boom(2)
      val p = Property(new Unprintable(0, descriptionFailure))
      var delivered = 0
      p.onChange { (_, next) =>
        delivered = next.value
        if next.value <= 100 then p.set(new Unprintable(next.value + 1, descriptionFailure))
        if next.value == 1 then throw listenerFailure
      }

      try
        p.set(new Unprintable(1, descriptionFailure))
        log("FAIL expected the per-observable limit")
      catch
        case t: PropagationLimitException =>
          expect("per-observable limit names the property without its value", t.getMessage.contains("Property(<description failed>)"), true)
          expect("per-observable limit retains both failures", t.getSuppressed.iterator.map(Ex.name).toVector,
            Vector("Boom(1)", "Boom(2)"))
      idle("after the per-observable limit")
      p.set(new Unprintable(200, descriptionFailure))
      expect("per-observable delivery resumes", delivered, 200)

      val ring = Array.fill(1100)(Property(0))
      var stop = false
      for i <- ring.indices do
        ring(i).onChange { (_, next) =>
          if !stop then ring((i + 1) % ring.length).set(next + 1)
        }
      val queued = computed { new Unprintable(ring(0)(), descriptionFailure) }
      var queuedDelivery = 0
      queued.onChange((_, next) => queuedDelivery = next.value)

      try
        ring(0).set(1)
        log("FAIL expected the per-drain limit")
      catch
        case t: PropagationLimitException =>
          expect("per-drain limit names the queued computed value", t.getMessage.contains("computed(<description failed>)"), true)
          expect("per-drain limit retains the description failure", t.getSuppressed.iterator.map(Ex.name).toVector,
            Vector("Boom(2)"))
      idle("after the per-drain limit")
      stop = true
      ring(0).set(-1)
      expect("the queued computed delivery resumes", queuedDelivery, -1)

      val fatal = OutOfMemoryError("fatal description")
      val fatalProperty = Property(new Unprintable(0, fatal))
      var fatalRecovery = 0
      fatalProperty.onChange { (_, next) =>
        fatalRecovery = next.value
        if next.value <= 100 then fatalProperty.set(new Unprintable(next.value + 1, fatal))
      }
      expectThrow("a fatal description failure propagates")(_ eq fatal)(fatalProperty.set(new Unprintable(1, fatal)))
      idle("after the fatal description failure")
      fatalProperty.set(new Unprintable(200, fatal))
      expect("delivery resumes after the fatal description failure", fatalRecovery, 200)
    }
