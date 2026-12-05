package com.anjunar.scalaee.property.path

import java.nio.file.Files

/** A marker outside a path is a compilation that must fail (criterion 3 of 23.10). `@compileTimeOnly` is checked after
  * the type checker, so `typeCheckErrors` does not see it (E-P58): the compiler itself compiles the source here, on the
  * test class path. JVM only.
  */
class MarkerOutsidePathSuite extends munit.FunSuite:
  private val classpath = sys.props.getOrElse("scala-ee.test-classpath", fail("scala-ee.test-classpath is not set"))

  private def errors(source: String): List[String] =
    val dir  = Files.createTempDirectory("marker-outside-path")
    val file = dir.resolve("Outside.scala")
    Files.writeString(file, source)
    val reporter = dotty.tools.dotc.Main.process(Array("-classpath", classpath, "-d", dir.toString, file.toString))
    reporter.allErrors.map(_.message)

  test("each, eachKey and eachValue outside a path do not compile") {
    val found = errors(
      """package outside
        |import com.anjunar.scalaee.property.path.*
        |final class Address(val city: String)
        |def cities(xs: List[Address]): Address       = xs.each
        |def keys(m: Map[String, Address]): String    = m.eachKey
        |def values(m: Map[String, Address]): Address = m.eachValue
        |def wrong(s: String): Nothing                = s.each
        |""".stripMargin
    )
    assertEquals(found.count(_.contains("each may only be used inside a property path")), 1, found.mkString(" | "))
    assertEquals(found.count(_.contains("eachKey may only be used inside a property path")), 1, found.mkString(" | "))
    assertEquals(found.count(_.contains("eachValue may only be used inside a property path")), 1, found.mkString(" | "))
    assertEquals(found.count(_.contains("each applies to list and set properties")), 1, found.mkString(" | "))
  }

  test("the same source without the markers compiles: the test sees the compiler's verdict") {
    assertEquals(errors("package inside\nimport com.anjunar.scalaee.property.path.*\nval x = 1\n"), Nil)
  }
