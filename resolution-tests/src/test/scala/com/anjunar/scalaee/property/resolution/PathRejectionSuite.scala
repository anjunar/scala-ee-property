package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.model.paths.{Address, User, Zoo}

import scala.compiletime.testing.typeCheckErrors

/** The selector's rejections that need the core's holders (docs/ARCHITECTURE.md 23.3; criterion (3) of 23.10): each a
  * negative compile test with its message, on both Scala versions; the rejections on plain types are in the path
  * artifact's own tests.
  */
/** A class without `PrivateAccess`: selectors written where its non-public members are accessible (phase 6 review, F2). */
final class Guarded:
  private val secret    = Property(1)
  protected val guarded = Property(2)
  def errors: List[String] =
    (typeCheckErrors("PropertyPath[Guarded](_.secret)") ++ typeCheckErrors("PropertyPath[Guarded](_.guarded)"))
      .map(_.message.linesIterator.next())

class PathRejectionSuite extends munit.FunSuite:
  private inline def rejected(inline code: String): List[String] =
    typeCheckErrors(code).map(_.message.linesIterator.next()).distinct

  private def assertRejected(errors: List[String], expected: String)(using munit.Location): Unit =
    assert(errors.exists(_.contains(expected)), s"expected an error containing \"$expected\", got: ${errors.mkString(" | ")}")

  test("members of holders, Option and collections") {
    assertRejected(rejected("PropertyPath[User](_.addresses.size)"),
      "`size` is a member of com.anjunar.scalaee.property.ListProperty[")
    assertRejected(rejected("PropertyPath[User](_.name.isBound)"), "`isBound` is a member of the holder")
    assertRejected(rejected("PropertyPath[User](_.label.hashCode)"), "not of its value: a path names the value with .get")
    assertRejected(rejected("PropertyPath[User](_.quotas.size)"), "a path walks into its entries with .eachKey or .eachValue")
    assertRejected(rejected("PropertyPath[User](_.roles.contains(\"a\"))"), "`contains` is a member of com.anjunar.scalaee.property.SetProperty[")
    assertRejected(rejected("PropertyPath[User](_.label.isBound)"), "the selector does not type")
    assertRejected(rejected("PropertyPath[User](_.billing.isEmpty)"), "a path looks through an Option with .get")
    assertRejected(rejected("PropertyPath[User](_.codes.size)"), "a path walks into its elements with .each")
  }

  test("a trailing .get on an Option, a holder held as a value, standard types, unions") {
    assertRejected(rejected("PropertyPath[User](_.billing.get)"), "a path cannot end with .get on an Option")
    assertRejected(rejected("PropertyPath[User](_.shipping.get.get)"), "a path cannot end with .get on an Option")
    assertRejected(rejected("PropertyPath[User](_.pp.get.get)"), "a holder held as a value, which the engine does not unwrap")
    assertRejected(rejected("PropertyPath[User](_.name.get.length)"), "a standard library type, which Reflection does not describe")
    assertRejected(rejected("PropertyPath[User](_.home.get.street.get.trim)"), "a standard library type")
    assertRejected(rejected("PropertyPath[User](_.maybe.get)"), "a union, which the engine reports as plain")
    assertRejected(rejected("PropertyPath[User](_.##)"), "is a member of the standard library's scala.Any")
  }

  test("markers on receivers without elements or entries") {
    assertRejected(rejected("PropertyPath[User](_.buffer.each)"), "each needs a list or set property or a collection of the closed table")
    assertRejected(rejected("PropertyPath[User](_.name.each)"), "each needs a list or set property or a collection of the closed table")
    assertRejected(rejected("PropertyPath[User](_.quotas.each)"), "each needs a list or set property or a collection of the closed table")
    assertRejected(rejected("PropertyPath[User](_.addresses.eachKey)"), "eachKey and eachValue need a map property")
    assertRejected(rejected("PropertyPath[User](_.roles.eachValue)"), "eachKey and eachValue need a map property")
    assertRejected(rejected("PropertyPath[User](_.pp.get.each)"), "each needs a list or set property")
  }

  test("what is not a chain of members") {
    assertRejected(rejected("PropertyPath[User](_.home.street)"), "value street is not a member of")
    assertRejected(rejected("PropertyPath[User](u => User().name)"), "expected a property path such as _.name")
    assertRejected(rejected("PropertyPath[User](u => u.name.get.toUpperCase)"), "`toUpperCase`: a path cannot step into")
    assertRejected(rejected("PropertyPath[User](_.name): PropertyPath[User, Int]"), "Found:")
    assertRejected(rejected("PropertyPath[User](_.addresses): PropertyPath[User, List[Address]]"), "Found:")
  }

  test("what the resolver cannot resolve: the selector rejects it (phase 6 review, F2, F6)") {
    assertRejected(rejected("PropertyPath[Zoo](_.same)"), "has a singleton type")
    assertRejected(rejected("PropertyPath[Zoo](_.Config.limit)"), "is an object nested in")
    assertRejected(rejected("PropertyPath[Zoo](_.hiddenMember)"), "is annotated @unreflected")
    assertRejected(rejected("PropertyPath[Zoo](_.cage)"), "an inner class of a class or trait")
    assertRejected(rejected("PropertyPath[Zoo](_.cage.bars)"), "an inner class of a class or trait")
    assertRejected(rejected("PropertyPath[Zoo](_.pet.name)"), "an opaque type, whose members Reflection does not describe")
    assertRejected(rejected("PropertyPath[Zoo](_.refined)"), "has a refinement type")
  }

  test("non-public members of a class without PrivateAccess (phase 6 review, F2)") {
    val errors = Guarded().errors
    assertEquals(errors.count(_.contains("is not public, and Reflection describes non-public members only")), 2, errors.mkString(" | "))
  }

  test("each after .get on an Option of a collection (phase 6 review, F15)") {
    assertRejected(rejected("PropertyPath[Zoo](_.optList.get.each.name)"), "each cannot follow .get on an Option")
  }
