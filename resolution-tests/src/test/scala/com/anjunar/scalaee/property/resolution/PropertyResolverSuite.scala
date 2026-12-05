package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.resolution.model.*
import com.anjunar.scalaee.reflection.{PropertyKind, Reflection}

/** The classification of 12.3 and the writability rules of 12.4 as a table, checked against Reflection's plugin (phase
  * 3, criterion 1). The conformance program `model.Main` prints the same facts as lines compared across platforms.
  */
class PropertyResolverSuite extends munit.FunSuite:

  private val model = PropertyResolver().resolve[Person]

  // name -> (kind, writable, stable, logical types as shown)
  private val expected: Map[String, (String, Boolean, Boolean, String)] = Map(
    "name"       -> ("scalar", true, true, "String"),
    "age"        -> ("scalar", true, true, "Int"),
    "nick"       -> ("scalar", true, true, "String"),
    "alias"      -> ("scalar", true, true, "String"),
    "maybe"      -> ("scalar", true, true, "Option[String]"),
    "home"       -> ("scalar", true, true, "Address"),
    "fullName"   -> ("scalar", false, true, "String"),
    "shout"      -> ("scalar", false, true, "String"),
    "label"      -> ("scalar", false, false, "String"),
    "total"      -> ("scalar", false, true, "Int"),
    "nested"     -> ("scalar", true, true, "Property[Int]"),
    "addresses"  -> ("list", true, true, "Address"),
    "tags"       -> ("list", false, true, "String"),
    "roles"      -> ("set", true, true, "Role"),
    "scores"     -> ("map", true, true, "String -> Int"),
    "optional"   -> ("plain", false, true, "Option[Property[String]]"),
    "many"       -> ("plain", false, true, "List[Property[Int]]"),
    "plain"      -> ("plain", true, true, "Int"),
    "display"    -> ("plain", false, false, "String"),
    "modifiedBy" -> ("scalar", true, true, "String"),
    "revision"   -> ("scalar", false, true, "Int")
  )

  private def types(p: LogicalProperty[Person]): String = p match
    case s: LogicalProperty.Scalar[Person] => s.valueType.show
    case l: LogicalProperty.ListOf[Person] => l.elementType.show
    case s: LogicalProperty.SetOf[Person]  => s.elementType.show
    case m: LogicalProperty.MapOf[Person]  => s"${m.keyType.show} -> ${m.valueType.show}"
    case p: LogicalProperty.Plain[Person]  => p.valueType.show

  for (n, (kind, writable, stable, shown)) <- expected.toSeq.sortBy(_._1) do
    test(s"$n is $kind, ${if writable then "writable" else "read-only"}, ${if stable then "stable" else "unstable"} (12.3, 12.4)") {
      val p = model.property(n).getOrElse(fail(s"$n is not in the model: ${model.describe}"))
      assertEquals((p.kindName, p.isWritable, p.isStable, types(p)), (kind, writable, stable, shown))
    }

  test("orNull (a union with Null) is plain and never guessed (12.3)") {
    val p = model.property("orNull").get
    assertEquals(p.kindName, "plain")
    assert(p.reason.contains("contains a property type"), p.reason)
  }

  test("a member Reflection cannot read (a context function type, Refl. R112) is plain, never a holder (12.4)") {
    val p = model.property("deferred").get
    assertEquals((p.kindName, p.isReadable), ("plain", false))
    assert(p.reason.startsWith("not readable"), p.reason)
  }

  test("a private holder is not described; its read-only view is the logical property (12.3)") {
    assertEquals(model.property("_total"), None)
    assertEquals(model.property("total").map(_.isWritable), Some(false))
  }

  test("writability follows the declared type, not the member: a val holder is writable, a var is never assigned (12.4)") {
    assertEquals(model.property("name").map(_.member.isWritable), Some(false))
    assertEquals(model.property("nick").map(_.member.kind), Some(PropertyKind.Var))
    val p    = Person()
    val nick = model.property("nick").get.asInstanceOf[LogicalProperty.Scalar[Person]]
    val held = p.nick
    nick.set(p, "x")
    assert(p.nick eq held)
    assertEquals(p.nick.get, "x")
  }

  test("a generic member is reported as Reflection gives it: a type parameter on Box, Int on IntBox (12.3)") {
    val resolver = PropertyResolver()
    val box      = resolver.resolve(Reflection.registry.find("com.anjunar.scalaee.property.resolution.model.Box").get)
    val intBox   = resolver.resolve[IntBox]
    val onBox    = box.property("value").get.asInstanceOf[LogicalProperty.Scalar[?]].valueType
    val onIntBox = intBox.property("value").get.asInstanceOf[LogicalProperty.Scalar[?]].valueType
    assert(onBox.isInstanceOf[com.anjunar.scalaee.reflection.Type.Param], onBox)
    assertEquals(onIntBox.show, "Int")
  }

  test("Scalar.set rejects a value of a wrong, checkable class and stores nothing (12.4)") {
    val p   = Person()
    val age = model.property("age").get.asInstanceOf[LogicalProperty.Scalar[Person]]
    intercept[IllegalArgumentException](age.set(p, "x"))
    intercept[IllegalArgumentException](age.set(p, null))
    assertEquals(p.age.get, 0)
    age.set(p, 5)
    assertEquals(p.age.get, 5)
  }

  test("describe prints a header and one line per member (phase 3, criterion 2)") {
    val lines = model.describe.linesIterator.toVector
    assertEquals(lines.size, model.properties.size + 1)
    assert(lines.tail.forall(_.startsWith("  ")))
  }

  // ---- the cases of the phase 3 review (docs/phase3/report.md, section 10) ----------------------------------------------

  private val edges = PropertyResolver().resolve[Edges]

  private def edge(n: String) = edges.property(n).getOrElse(fail(s"$n is not in the model: ${edges.describe}"))

  test("F1: a type annotation is looked through, at the top of the declared type and in an argument (12.3)") {
    // Reflection's snapshot of 2026-12-04 (0edbb13) reports annotated types as Type.Annotated; its snapshot of
    // 2026-12-03 reported them as Unsupported, which made `annotated` plain (A-P7).
    val annotated = edge("annotated").asInstanceOf[LogicalProperty.Scalar[Edges]]
    assertEquals((annotated.kindName, annotated.isWritable, annotated.valueCheck), ("scalar", true, "Int"))
    assertEquals(edge("innerAnnotated").asInstanceOf[LogicalProperty.Scalar[Edges]].valueCheck, "Int")
    intercept[IllegalArgumentException](annotated.set(Edges(), "x"))
  }

  test("F3, Q-P42: a writable holder type with a wildcard argument is read-only") {
    for n <- Seq("wild", "wildList") do
      val p = edge(n)
      assert(!p.isWritable, p.describe)
      assert(p.reason.contains("Q-P42"), p.reason)
    intercept[UnsupportedOperationException](edge("wild").asInstanceOf[LogicalProperty.Scalar[Edges]].set(Edges(), "x"))
  }

  test("F2, F5: value classes reject null; Java boxes and holders as values are checked (12.4)") {
    val e = Edges()
    def sc(n: String) = edge(n).asInstanceOf[LogicalProperty.Scalar[Edges]]
    intercept[IllegalArgumentException](sc("length").set(e, null))
    assertEquals(sc("boxed").valueCheck, "Integer")
    intercept[IllegalArgumentException](sc("boxed").set(e, "x"))
    sc("boxed").set(e, null)
    assertEquals(e.boxed.get, null)
    assertEquals(sc("holderValue").valueCheck, "ListProperty")
    intercept[IllegalArgumentException](sc("holderValue").set(e, com.anjunar.scalaee.property.Property(1)))
  }

  test("F4, Q-P43: resolve[Box[Int]] substitutes the type argument and is cached per applied type") {
    val resolver = PropertyResolver()
    val applied  = resolver.resolve[Box[Int]]
    val value    = applied.property("value").get.asInstanceOf[LogicalProperty.Scalar[Box[Int]]]
    assertEquals((value.valueType.show, value.valueCheck, value.declaredType.show), ("Int", "Int", "Property[Int]"))
    assertEquals(applied.typeArguments.map(_.show), Seq("Int"))
    assert(resolver.resolve[Box[Int]] eq applied)
    assert(resolver.resolve[Box[String]] ne applied)
    intercept[IllegalArgumentException](value.set(Box(1), "x"))
  }

  test("F6, Q-P44: a var holder is stable and marked replaceable in its reason") {
    val p = edge("swap")
    assert(p.isStable && p.member.isWritable)
    assert(p.reason.contains("replaceable"), p.reason)
    assert(!edge("name").reason.contains("replaceable"))
  }

  test("F7, Q-P45: with PrivateAccess the private holder is listed with its visibility") {
    val secret = PropertyResolver().resolve[Secret]
    assertEquals(secret.properties.map(p => p.name -> p.visibility.toString), Seq("_total" -> "Private", "total" -> "Public"))
    assert(secret.property("_total").get.describe.contains(", private"), secret.describe)
  }

  test("F10: a singleton type and the core's Observable are plain with their own reasons (12.3)") {
    assert(edge("same").reason.startsWith("a singleton type"), edge("same").reason)
    assert(edge("observable").reason.startsWith("the core's Observable"), edge("observable").reason)
  }

  test("F12: set reports a value or a target of the wrong class as IllegalArgumentException (12.4)") {
    val count = edge("count").asInstanceOf[LogicalProperty.Plain[Any]]
    val e1 = intercept[IllegalArgumentException](count.set(Edges(), "x"))
    assert(e1.getCause.isInstanceOf[com.anjunar.scalaee.reflection.ArgumentTypeException], e1)
    intercept[IllegalArgumentException](count.set(Person(), 1))
    intercept[IllegalArgumentException](edge("name").asInstanceOf[LogicalProperty.Scalar[Any]].set(Person(), "x"))
  }

  test("12.4: a member that holds null throws IllegalStateException naming it") {
    val e = intercept[IllegalStateException](edge("empty").asInstanceOf[LogicalProperty.Scalar[Edges]].get(Edges()))
    assert(e.getMessage.startsWith("empty holds null"), e.getMessage)
  }

  test("F8: members flattened from an undescribed trait are classified and keep their annotations (Refl. 7.4)") {
    val flatName = edge("flatName")
    assertEquals((flatName.kindName, flatName.isWritable, flatName.member.isInherited), ("scalar", true, true))
    assertEquals(flatName.annotations.map(_.site.toString), Seq("Field"))
    assertEquals((edge("flatDef").kindName, edge("flatDef").isStable), ("scalar", false))
  }
