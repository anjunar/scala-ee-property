package com.anjunar.scalaee.property.path

import com.anjunar.scalaee.property.path.PathStep.Member
import com.anjunar.scalaee.property.path.jmodel.{JBean, JRecord}

import scala.compiletime.testing.typeCheckErrors

/** Java members in selectors (docs/ARCHITECTURE.md 23.3): a bean getter names the property Reflection gives the member
  * of kind JavaBean, `getX` and `isX` for a boolean, decapitalised as `java.beans.Introspector` does; a record accessor
  * and a field are named as written. JVM only: Scala.js and Scala Native compile no Java sources.
  */
class JavaGetterSuite extends munit.FunSuite:
  test("bean getters, record accessors and fields name Reflection's properties") {
    assertEquals((PropertyPath[JBean](_.getName): PropertyPath[JBean, String]).steps.toList, List(Member("name")))
    assertEquals(PropertyPath[JBean](_.getName()).steps.toList, List(Member("name")))
    assertEquals((PropertyPath[JBean](_.isActive): PropertyPath[JBean, Boolean]).steps.toList, List(Member("active")))
    assertEquals(PropertyPath[JBean](_.getURL).steps.toList, List(Member("URL")))
    assertEquals(PropertyPath[JBean](_.field).steps.toList, List(Member("field")))
    assertEquals((PropertyPath[JBean](_.getHome.getCity): PropertyPath[JBean, String]).steps.toList, List(Member("home"), Member("city")))
    assertEquals(PropertyPath[JRecord](_.value).steps.toList, List(Member("value")))
    assertEquals(PropertyPath[JRecord](_.address().getCity).steps.toList, List(Member("address"), Member("city")))
    // A record component named like a getter is named as written; a boolean isX beside a getX names the property x.
    assertEquals((PropertyPath[JRecord](_.getLabel): PropertyPath[JRecord, String]).steps.toList, List(Member("getLabel")))
    assertEquals((PropertyPath[JBean](_.isFlag): PropertyPath[JBean, Boolean]).steps.toList, List(Member("flag")))
  }

  test("Java methods that are not getters are rejected with their message") {
    def first(errors: List[scala.compiletime.testing.Error]) = errors.map(_.message.linesIterator.next()).mkString(" | ")
    assert(first(typeCheckErrors("PropertyPath[JBean](_.size)")).contains("`size` is a Java method, not a bean getter"))
    assert(first(typeCheckErrors("PropertyPath[JBean](_.getNothing)")).contains("`getNothing` is a Java method, not a bean getter"))
    assert(first(typeCheckErrors("PropertyPath[JBean](_.isBoxed)")).contains("`isBoxed` is a Java method, not a bean getter"))
    assert(first(typeCheckErrors("PropertyPath[JBean](_.getClass)")).contains("is a member of the standard library's"))
  }

  test("a record's methods that are no components, and a getX beside a boolean isX, are rejected (phase 6 review, F5)") {
    def first(errors: List[scala.compiletime.testing.Error]) = errors.map(_.message.linesIterator.next()).mkString(" | ")
    assert(first(typeCheckErrors("PropertyPath[JRecord](_.shout())")).contains("`shout` is a method of the record"))
    assert(first(typeCheckErrors("PropertyPath[JRecord](_.getUpper)")).contains("`getUpper` is a method of the record"))
    assert(first(typeCheckErrors("PropertyPath[JBean](_.getFlag)")).contains("Reflection reads it with the boolean `isFlag`"))
  }
