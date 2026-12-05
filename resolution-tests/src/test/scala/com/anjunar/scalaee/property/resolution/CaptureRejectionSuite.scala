package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.model.capture.*
import com.anjunar.scalaee.property.resolution.model.paths.{Account, Address, Entity, Order, Status, User}

import scala.compiletime.testing.typeCheckErrors

/** The capture protocol's rejections that the type checker reports (docs/ARCHITECTURE.md 23.3; criterion (6) of 23.10):
  * E-P51's mistakes N2 to N5, N9 and N10 written against the test DSL, and the exact type check of 23.3 on operators
  * that would accept a value of another type. The mistakes that only `@compileTimeOnly` rejects are in
  * `CaptureCompileSuite` (JVM). On both Scala versions and both platforms.
  */
class CaptureRejectionSuite extends munit.FunSuite:
  private inline def rejected(inline code: String): List[String] =
    typeCheckErrors(code).map(_.message.linesIterator.next()).distinct

  private def assertRejected(errors: List[String], expected: String)(using munit.Location): Unit =
    assert(errors.exists(_.contains(expected)), s"expected an error containing \"$expected\", got: ${errors.mkString(" | ")}")

  test("N2: a path held in a local value") {
    assertRejected(rejected("policy[User] { u => val n = u.name; readable(n) }"), "a path starts at")
  }

  test("N3: a value of the wrong type, on invariant holder operators (the type checker)") {
    import holders.*
    val errors = rejected("query[User] { u => select(u).where(u.status === 5) }")
    assertRejected(errors, "Found:")
    assert(!errors.exists(_.contains("an operator's type must be exactly")), errors.mkString(" | "))
  }

  test("N3: a value of the wrong type, on operators of every type and on the covariant ReadOnlyProperty (the exact check)") {
    {
      import plain.*
      assertRejected(rejected("query[Account] { a => select(a).where(a.status === 5) }"), "an operator's type must be exactly the path's type")
      assertRejected(rejected("query[Account] { a => select(a).where(a.name === 5) }"), "an operator's type must be exactly the path's type")
      assertRejected(rejected("query[Account] { a => select(a).where(a.age sameAs a.name) }"), "an operator's type must be exactly the path's type")
    }
    {
      import holders.*
      assertRejected(rejected("query[User] { u => select(u).where(u.status.isEqualTo(5)) }"),
        "an operator's type must be exactly the path's type")
    }
  }

  test("N3: the right types compile") {
    import plain.*
    assertEquals(rejected("query[Account] { a => select(a).where(a.status === Status.Locked) }"), Nil)
    assertEquals(rejected("query[Account] { a => select(a).where(a.age === 3 && (a.owner.id sameAs a.id)) }"), Nil)
  }

  test("N4: a misspelt member") {
    import holders.*
    assert(rejected("query[User] { u => select(u).where(u.nmae === \"x\") }").exists(_.contains("nmae")))
    assert(rejected("policy[User] { u => readable(u.nmae) }").exists(_.contains("nmae")))
  }

  test("N5: a method call instead of a member") {
    assertRejected(rejected("policy[User] { u => readable(u.name.get.substring(1)) }"), "`substring`: a path cannot step into java.lang.String")
    assertRejected(rejected("policy[User] { u => readable(u.home.get.street.get.substring(1)) }"), "a standard library type")
    assertRejected(rejected("policy[User] { u => readable(u.name.get.length) }"), "a standard library type")
  }

  test("N9: a path that does not start at the entry point's parameter") {
    assertRejected(rejected("{ val other = User(); policy[User] { u => readable(other.name) } }"), "a path starts at")
  }

  test("N10: an expression instead of a path") {
    assertRejected(rejected("policy[User] { u => readable(if u.active.get then u.name else u.label) }"), "expected a property path")
  }

  test("an entry point's argument must be a lambda written at the call") {
    assertRejected(rejected("{ val f: User => Query = u => select(u); query[User](f) }"), "expected a lambda of 1 entity parameter")
  }

  test("a lambda parameter must have the entry point's entity type (phase 6 review, F8)") {
    import holders.*
    assertRejected(rejected("query[Order] { (e: Entity) => select(e).where(e.id === 1L) }"),
      "but the entry point's entity type is")
    assertEquals(rejected("query[Order] { (o: Order) => select(o).where(o.id === 1L) }"), Nil)
  }

  test("a pattern-matching lambda is named as the cause (phase 6 review, F15)") {
    assertRejected(rejected("query[User] { case u => select(u) }"), "write the entry point's lambda with named parameters")
  }
