// Spike E-P58: a marker outside a path is a compile error. @compileTimeOnly is checked after the type checker, so
// scala.compiletime.testing.typeCheckErrors does not see it; this file must fail to compile.
package outside

import com.anjunar.scalaee.property.*
import pathx.*

final class User:
  val addresses = ListProperty[String]()

@main def outsideAPath(): Unit =
  val u = User()
  val element = u.addresses.each
  println(element)
