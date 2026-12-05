package com.anjunar.scalaee.property.resolution

import java.nio.file.Files

/** The capture protocol's rejections that only `@compileTimeOnly` reports (docs/ARCHITECTURE.md 23.3; criterion (6) of
  * 23.10): E-P51's mistakes N1, N6, N7, N8, N11 and N12, through plain and transparent entry points where an entry
  * point is involved, and the refusal of the reverse expansion order (R-P12).
  * `@compileTimeOnly` is checked after the type checker, so `typeCheckErrors` does not see it (E-P58): the compiler
  * itself compiles each source here, on the test class path. JVM only.
  */
class CaptureCompileSuite extends munit.FunSuite:
  private val classpath = sys.props.getOrElse("scala-ee.test-classpath", fail("scala-ee.test-classpath is not set"))

  private val header =
    """package mistakes
      |import com.anjunar.scalaee.property.path.*
      |import com.anjunar.scalaee.property.resolution.model.capture.*
      |import com.anjunar.scalaee.property.resolution.model.capture.holders.*
      |import com.anjunar.scalaee.property.resolution.model.paths.*
      |""".stripMargin

  private def errors(body: String): List[String] =
    val dir  = Files.createTempDirectory("capture-mistake")
    val file = dir.resolve("Mistake.scala")
    Files.writeString(file, header + body + "\n")
    val reporter = dotty.tools.dotc.Main.process(Array("-classpath", classpath, "-d", dir.toString, file.toString))
    reporter.allErrors.map(_.message)

  private val outsidePath  = "the entity parameter of a query or policy may only be used as the root of a property path"
  private val outsideEntry = "a property path may only start at an entity parameter of the entry point"

  private def assertRejected(body: String, expected: String)(using munit.Location): Unit =
    val found = errors(body)
    assert(found.exists(_.contains(expected)), s"expected an error containing \"$expected\", got: ${found.mkString(" | ")}")

  test("the DSL used correctly compiles: the test sees the compiler's verdict") {
    assertEquals(errors("def q = query[User] { u => select(u).where(u.name === \"x\") }\ndef r = queryTransparent[User] { u => select(u) }"), Nil)
  }

  test("N1: reading a value through the entity parameter") {
    assertRejected("def f = policy[User] { u => println(u.name.get) }", outsidePath)
    assertRejected("def f = queryTransparent[User] { u => println(u.name.get); select(u) }", outsidePath)
  }

  test("N6: a path of another lambda's parameter inside an entry point") {
    assertRejected("def f = policy[User] { u => List(Address()).foreach(a => readable(a.street)) }", outsideEntry)
  }

  test("N7: a value of the entity inside an operator's argument") {
    assertRejected("def f = query[User] { u => select(u).where(u.name like (\"%\" + u.nick)) }", outsidePath)
    assertRejected("def f = queryTransparent[User] { u => select(u).where(u.name like (\"%\" + u.nick)) }", outsidePath)
  }

  test("N8: the parameter passed on to a function") {
    assertRejected("def f = query[User] { u => println(u); select(u) }", outsidePath)
    assertRejected("def f = queryTransparent[User] { u => println(u); select(u) }", outsidePath)
  }

  test("N11: a predicate built outside an entry point") {
    assertRejected("val p = (u: User) => u.name like \"x\"", outsideEntry)
  }

  test("N12: a path-only step outside a path") {
    assertRejected("def f(u: User): Address = u.addresses.each", "each may only be used inside a property path")
  }

  test("R-P12: an entry point that the compiler expands before its operators is refused, not captured wrongly") {
    assertRejected("def f = queryOuterFirst[User] { u => select(u).where(u.name === \"x\") }",
      "the entry point was expanded before this operator")
  }
