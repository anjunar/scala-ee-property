package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.resolution.jmodel.{JHolder, JRecord}
import com.anjunar.scalaee.reflection.PropertyKind

/** Members declared in Java (12.3; phase 3 review, F3, F5, F6, F8.1). JVM only: Scala.js links no Java sources. */
class JavaMembersSuite extends munit.FunSuite:
  private val resolver = PropertyResolver()
  private val holder   = resolver.resolve[JHolder]

  private def p(n: String) = holder.property(n).getOrElse(fail(s"$n is not in the model: ${holder.describe}"))

  test("a Java field is stable; a non-final one is replaceable (12.3, Q-P44)") {
    assertEquals((p("field").member.kind, p("field").isStable, p("field").isWritable), (PropertyKind.JavaField, true, true))
    assert(!p("field").reason.contains("replaceable"), p("field").reason)
    assertEquals((p("mutableField").isStable, p("mutableField").member.isWritable), (true, true))
    assert(p("mutableField").reason.contains("replaceable"), p("mutableField").reason)
  }

  test("a bean getter and a record accessor are unstable (12.3)") {
    assertEquals((p("count").member.kind, p("count").isStable), (PropertyKind.JavaBean, false))
    assertEquals((p("fresh").member.kind, p("fresh").isStable, p("fresh").isWritable), (PropertyKind.JavaBean, false, false))
    val value = resolver.resolve[JRecord].property("value").get
    assertEquals((value.member.kind, value.isStable), (PropertyKind.JavaRecordComponent, false))
  }

  test("a raw Property is Property[?]: read-only (Q-P42)") {
    assertEquals((p("raw").kindName, p("raw").isWritable), ("scalar", false))
  }

  test("Property<Integer> is checked as Integer (F5)") {
    val count = p("count").asInstanceOf[LogicalProperty.Scalar[JHolder]]
    val h     = JHolder()
    assertEquals(count.valueCheck, "Integer")
    intercept[IllegalArgumentException](count.set(h, "x"))
    count.set(h, 5)
    assertEquals(h.getCount.get, Integer.valueOf(5))
  }

  test("Java bean getters and record accessors in selectors name Reflection's properties (23.3)") {
    import com.anjunar.scalaee.property.path.PropertyPath
    val count = resolver.resolve(PropertyPath[JHolder](_.getCount))
    assertEquals(count.steps.map(_.property.map(_.member.kind)), Vector(Some(PropertyKind.JavaBean)))
    assertEquals(count.valueType.show, "Integer")
    assertEquals(resolver.resolve(PropertyPath[JHolder](_.getFresh.get)).steps.head.property.map(_.name), Some("fresh"))
    assertEquals(resolver.resolve(PropertyPath[JHolder](_.field)).steps.head.property.map(_.member.kind), Some(PropertyKind.JavaField))
    val value = resolver.resolve(PropertyPath[JRecord](_.value))
    assertEquals(value.steps.head.property.map(_.member.kind), Some(PropertyKind.JavaRecordComponent))
  }
