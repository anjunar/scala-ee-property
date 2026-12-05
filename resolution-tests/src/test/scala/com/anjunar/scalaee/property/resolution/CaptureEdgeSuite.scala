package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.model.capture.*
import com.anjunar.scalaee.property.resolution.model.paths.{Keyed, LongKeyed}
import com.anjunar.scalaee.reflection.TypeToken

/** Entry points inside generic code (docs/ARCHITECTURE.md 23.3, 23.5; phase 6 review, F2): a policy over a bounded type
  * parameter captures the path of the class it is called with, and resolves like the selector written for that class.
  */
class CaptureEdgeSuite extends munit.FunSuite:
  private def keyed[E <: Keyed[?]: TypeToken]: Policy[E] = policy[E] { e => readable(e.key) }

  test("a policy over a bounded type parameter captures the path of the class it is called with") {
    val rules = keyed[LongKeyed].rules
    assert(rules.map(_.path.path) == List(PropertyPath[LongKeyed](_.key)), rules.map(_.path.path.render).mkString(", "))
    val resolver = PropertyResolver()
    assert(resolver.resolve(rules.head.path.path) eq resolver.resolve(PropertyPath[LongKeyed](_.key)))
  }
