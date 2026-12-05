package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.model.paths.{Crate, Order, PathsElsewhere, User}

/** Equal paths written in separately compiled code are equal and hash equal (criterion (4) of 23.10): the test sources
  * are a compilation of their own, apart from the main sources that hold `PathsElsewhere`; a path is a value of its root
  * type and steps, whatever compilation wrote it.
  */
class SeparateCompilationSuite extends munit.FunSuite:
  test("a selector in the tests equals the one compiled with the main sources") {
    val here = PropertyPath[User](_.addresses.each.city)
    assertEquals(here, PathsElsewhere.city)
    assertEquals(here.hashCode, PathsElsewhere.city.hashCode)
    val resolver = PropertyResolver()
    assert(resolver.resolve(here) eq resolver.resolve(PathsElsewhere.city))
  }

  test("a generic helper of the main sources, applied here, equals the path written here") {
    assertEquals(PathsElsewhere.idPath[Order], PropertyPath[Order](_.id))
    assertEquals(PathsElsewhere.idPath[Order].hashCode, PropertyPath[Order](_.id).hashCode)
    assertEquals(PathsElsewhere.crateValue[String], PropertyPath[Crate[String]](_.value))
    assertNotEquals[PropertyPath[?, ?], PropertyPath[?, ?]](PathsElsewhere.crateValue[String], PathsElsewhere.crateValue[Int])
  }
