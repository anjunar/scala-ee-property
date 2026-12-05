package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 6.2 and 6.3: equality and suppression. */
object EqualityScenarios:
  final case class Box(n: Int)

  def register(): Unit =

    scenario("equality-natural-rows") {
      // The rows of 6.2: Equality.natural gives the same answer on every platform.
      def row(label: String, a: Any, b: Any, expected: Boolean)(using log: Log): Unit =
        val r = Equality.natural.equal(a, b)
        log(s"$label: natural=$r ${if r == expected then "ok" else s"FAIL expected $expected"}")
      row("NaN, NaN", Double.NaN, Double.NaN, true)
      row("Float NaN, Float NaN", Float.NaN, Float.NaN, true)
      row("0.0, -0.0", 0.0, -0.0, true)
      row("1 (Int), 1.0 (Double)", 1, 1.0, true)
      row("1000, 1000 (boxed separately)", Integer.valueOf(1000), Integer.valueOf(1000), true)
      row("Array(1), Array(1)", Array(1), Array(1), false)
      row("Vector(1), List(1)", Vector(1), List(1), true)
      row("null, null", null, null, true)
      row("null, \"a\"", null, "a", false)
      row("\"a\", \"b\"", "a", "b", false)
    }

    scenario("equality-writes") {
      // 6.2, consequences: NaN over NaN, -0.0 over 0.0 and 1.0 over 1 are no changes; a new array is one.
      val p = Property[Any](Double.NaN)
      change("p", p)
      invalidation("p", p)
      p.set(Double.NaN)
      log("set(NaN) over NaN returned")
      p.set(0.0)
      p.set(-0.0)
      log("set(-0.0) over 0.0 returned")
      p.set(1)
      p.set(1.0)
      log("set(1.0) over 1 returned")
      p.set(Array(1))
      p.set(Array(1))
      log("set(Array(1)) twice returned")
      // 6.5: null is a value like any other, compared null-safely.
      p.set(null)
      p.set(null)
      log("set(null) twice returned")
      p.set("a")
    }

    scenario("equality-reference-and-never") {
      val r = Property(Box(1), Equality.reference)
      change("reference", r)
      r.set(Box(1))
      val same = r.get
      r.set(same)
      log("reference: the same instance again returned")
      val nat = Property(Box(1))
      change("natural", nat)
      nat.set(Box(1))
      log("natural: an equal instance returned")
      val never = Property(0, Equality.never)
      change("never", never)
      invalidation("never", never)
      never.set(0)
      log("never: set(0) over 0 returned")
      Property.batch {
        never.set(1)
        never.set(2)
      }
      log("never: batch of two writes returned (one event: writes coalesce)")
      Property.batch {
        never.set(5)
        never.set(2)
      }
      log("never: batch 2 -> 5 -> 2 returned")
    }

    scenario("equality-custom-throwing") {
      // 6.2: a custom Equality that throws makes the write throw before anything is stored.
      val throwing = new Equality[Int]:
        def equal(a: Int, b: Int): Boolean = if b == 13 then throw Boom(13) else a == b
      val p = Property(1, throwing)
      change("p", p)
      expectThrow("p.set(13)")(_.isInstanceOf[Boom])(p.set(13))
      expect("p.get after the failed write", p.get, 1)
      p.set(2)
    }

    scenario("equality-nan-in-containers") {
      // 6.2 [U]: NaN inside a container compares through the container's own ==; pinned per platform (22.2).
      perPlatform()
      def row(label: String, a: Any, b: Any)(using log: Log): Unit =
        log(s"$label: natural=${Equality.natural.equal(a, b)}")
      row("Some(NaN), Some(NaN)", Some(Double.NaN), Some(Double.NaN))
      row("List(NaN), List(NaN)", List(Double.NaN), List(Double.NaN))
      row("Map(a -> NaN), Map(a -> NaN)", Map("a" -> Double.NaN), Map("a" -> Double.NaN))
      row("(NaN, 1), (NaN, 1)", (Double.NaN, 1), (Double.NaN, 1))
      val p = Property[Option[Double]](Some(Double.NaN))
      change("p", p)
      p.set(Some(Double.NaN))
      log("set(Some(NaN)) over Some(NaN) returned")
    }

    scenario("write-suppression") {
      // 6.3: an equal write is suppressed; an effective write is stored at once and delivered before set returns.
      val p = Property("a")
      change("p", p)
      invalidation("p", p)
      p.set("a")
      log("set(\"a\") over \"a\" returned")
      p.set("b")
      log("set(\"b\") returned")
      p.modify(_ + "c")
      log("modify(_ + \"c\") returned")
      val unobserved = Property(0)
      unobserved.set(1)
      expect("unobserved.get", unobserved.get, 1)
      expect("toString", p.toString, "Property(bc)")
    }

    scenario("coalescing-a-b-a") {
      // 6.3, 8.2 rule 4: A -> B -> A is no change for change listeners; invalidation listeners are called.
      val p = Property("A")
      change("change", p)
      invalidation("invalidation", p)
      Property.batch {
        p.set("B")
        p.set("A")
      }
      log("batch A -> B -> A returned")
      Property.batch {
        p.set("B")
        p.set("C")
      }
      log("batch A -> B -> C returned")
    }
