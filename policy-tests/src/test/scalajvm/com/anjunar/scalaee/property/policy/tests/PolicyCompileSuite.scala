package com.anjunar.scalaee.property.policy.tests

import java.nio.file.Files

/** The DSL's compile errors (docs/policy/ARCHITECTURE.md 14.3, 18.4): its own messages for `writable` on a holder
  * declared read-only and for an `ownedBy` path that does not end at the principal's type; the capture protocol's for a
  * parameter used outside a path (Prop. 23.3); the type checker's for rules and sections of another vocabulary. The
  * capture protocol's rejections are `@compileTimeOnly` errors, checked after the type checker, so the compiler itself
  * compiles each source here (Property's `CaptureCompileSuite`). JVM only.
  */
class PolicyCompileSuite extends munit.FunSuite:
  private val classpath = sys.props.getOrElse("scala-ee.test-classpath", fail("scala-ee.test-classpath is not set"))

  private val header =
    """package mistakes
      |import java.util.UUID
      |import com.anjunar.scalaee.property.policy.*
      |import com.anjunar.scalaee.property.policy.tests.*
      |import com.anjunar.scalaee.property.policy.tests.model.*
      |import com.anjunar.scalaee.property.resolution.PropertyResolver
      |import Access.*
      |object Foreign extends PolicyDsl[String, String]:
      |  def principal(caller: String): Option[String] = Some(caller)
      |  val admin = caller("admin")(_ == "admin")
      |""".stripMargin

  private def errors(body: String): List[String] =
    val dir  = Files.createTempDirectory("policy-mistake")
    val file = dir.resolve("Mistake.scala")
    Files.writeString(file, header + body + "\n")
    val reporter = dotty.tools.dotc.Main.process(Array("-classpath", classpath, "-d", dir.toString, file.toString))
    reporter.allErrors.map(_.message)

  private def assertRejected(body: String, expected: String*)(using munit.Location): Unit =
    val found = errors(body)
    assertEquals(found.size, 1, s"expected one error, got: ${found.mkString(" | ")}")
    expected.foreach(e => assert(found.head.contains(e), s"expected an error containing \"$e\", got: ${found.head}"))

  test("the DSL used correctly compiles: the test sees the compiler's verdict") {
    assertEquals(errors(
      """val users = rules[User] { u =>
        |  ownedBy(u.id); default(write = whileNew || owner)
        |  readable(u.nickName); writable(u.password, owner); readable(u.score); hidden(u.locked)
        |}
        |val gifts = rules[Gift] { g => ownedBy(g.giver.get.get.id) }
        |val notes = rules[Note] { n => ownedBy(n.authorId) }
        |val drafts = rules[Draft] { d => ownedBy(d.ownerId) }
        |val helper = rules[User] { u => entityMembers(u) }""".stripMargin), Nil)
  }

  test("writable on a holder declared read-only: the policy's own message") {
    assertRejected("val s = rules[User] { u => writable(u.score) }",
      "[scala-ee-property-policy] writable needs a writable Property; this holder is declared read-only: u.score")
    assertRejected("val s = rules[User] { u => writable(u.score, administrator) }",
      "[scala-ee-property-policy] writable needs a writable Property; this holder is declared read-only: u.score")
  }

  test("an ownedBy path that does not end at the principal's type or an Option of it: the policy's own message") {
    val message = "[scala-ee-property-policy] ownedBy needs a path that ends at the vocabulary's principal type or an Option of it"
    assertRejected("val s = rules[User] { u => ownedBy(u.version) }", message, "u.version")
    assertRejected("val s = rules[Commission] { c => ownedBy(c.buyer) }", message, "c.buyer")
    assertRejected("val s = rules[Note] { n => ownedBy(n.text) }", message, "n.text")
  }

  test("the section's parameter used outside a path: the capture protocol's message") {
    assertRejected("val s = rules[User] { u => println(u) }",
      "the entity parameter of a query or policy may only be used as the root of a property path")
    assertRejected("val s = rules[User] { u => if u.nickName.get == \"x\" then readable(u.nickName) }",
      "the entity parameter of a query or policy may only be used as the root of a property path")
  }

  test("a path that starts at another lambda's parameter: the capture protocol's message") {
    assertRejected("val s = rules[User] { u => List(Address()).foreach(a => readable(a.street)) }",
      "a property path may only start at an entity parameter of the entry point")
  }

  test("a rule of a vocabulary with another caller type does not type-check") {
    val found = errors("val s = rules[User] { u => readable(u.nickName, Foreign.admin) }")
    assert(found.nonEmpty, "a Rule[String] in a section of Access, whose caller is Caller")
  }

  test("a section of a vocabulary with another caller type cannot be passed to build") {
    val found = errors("val p = Policy.build(PropertyResolver(), Access)(Foreign.rules[Note] { n => readable(n.text) })")
    assert(found.exists(m => m.contains("TypeRules[String, String]")), found.mkString(" | "))
  }
