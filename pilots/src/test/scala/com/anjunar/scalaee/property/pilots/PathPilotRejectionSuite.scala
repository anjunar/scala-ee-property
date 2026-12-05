package com.anjunar.scalaee.property.pilots

import com.anjunar.scalaee.property.pilots.model.accounts.User
import com.anjunar.scalaee.property.pilots.model.jpa.{Commission, CommissionStatus}

import scala.compiletime.testing.typeCheckErrors

/** What the phase 6c pilots reject at compile time (docs/ARCHITECTURE.md 23.5, 23.6): `writable` on a read-only holder,
  * and a value of another type in the lambda form on plain entities, by the exact type check of 23.3.
  */
class PathPilotRejectionSuite extends munit.FunSuite:
  private inline def rejected(inline code: String): List[String] =
    typeCheckErrors(code).map(_.message.linesIterator.next()).distinct

  test("writable on a ReadOnlyProperty does not compile; on a Property it does") {
    import com.anjunar.scalaee.property.pilots.policy.*
    assertEquals(rejected("rules[User] { u => writable(u.score) }"), List("writable needs a writable Property; this holder is read-only (23.5)"))
    assertEquals(rejected("rules[User] { u => writable(u.email) }"), Nil)
    // compiles, and fails when the policy is built (policy-failures)
    assertEquals(rejected("rules[User] { u => writable(u.handle) }"), Nil)
  }

  test("c.status === 5 is rejected by the exact type check on plain entities") {
    import com.anjunar.scalaee.property.pilots.jpql.*
    val errors = rejected("query[Commission] { c => select(c).where(c.status === 5) }")
    assert(errors.exists(_.contains("an operator's type must be exactly the path's type")), errors.mkString(" | "))
    assertEquals(rejected("query[Commission] { c => select(c).where(c.status === CommissionStatus.Closed) }"), Nil)
    assert(rejected("query[Commission] { c => select(c).where(c.price gt \"a\") }").nonEmpty)
  }
