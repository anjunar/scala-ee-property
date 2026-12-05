package consumer

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.PropertyResolver

// An application compiled with Scala 3.10.1 against artifacts built with 3.9.0 (E-P61): the selector macro and the
// capture protocol's macros, compiled by 3.9.0, expand in a 3.10.1 compilation; the engine resolves the paths.

final class Address:
  val city = Property("")

final class Person:
  val name                     = Property("")
  val home                     = Property(Address())
  val friends                  = ListProperty[Person]()
  val byCode: Map[String, Address] = Map.empty
  var nick: String             = ""

/** A capture DSL written in the application, on the 3.9.0 `PathCapture`, in both expansion orders. */
final case class Selection(paths: List[Captured[?]])
inline def select[E](inline body: E => List[Captured[?]]): Selection                   = Selection(PathCapture.rooted1[E, List[Captured[?]]](body))
transparent inline def selectFirst[E](inline body: E => List[Captured[?]]): Selection = Selection(PathCapture.rooted1[E, List[Captured[?]]](body))
extension [T](inline p: Property[T]) inline def path: Captured[T] = PathCapture.path[T](p)
extension (inline p: String) inline def plainPath: Captured[String] = PathCapture.path[String](p)

// An object with a main method, not `@main`: Reflection's plugin describes the class `@main` generates, and the code it
// generates for it does not compile ("type run is not a member of consumer"), on 3.9.0 and 3.10.1 (E-P61).
object Main:
  def main(args: Array[String]): Unit =
    val resolver = PropertyResolver()
    val paths = PropertyPath.all[Person](_.name, _.home.get.city, _.friends.each.home.get.city, _.byCode.eachValue.city, _.nick)
    for p <- paths do println(resolver.resolve(p).describe)
    val composed = PropertyPath[Person](_.home) / PropertyPath[Address](_.city)
    println(s"composition equals the selector: ${composed == PropertyPath[Person](_.home.get.city)}")
    val root = resolver.resolve(PropertyPath.root[Person])
    println(root.child(resolver.resolve[Person].property("friends").get).elements.describe)
    val a = select[Person] { p => List(p.name.path, p.friends.each.home.get.city.path, p.nick.plainPath) }
    val b = selectFirst[Person] { p => List(p.name.path, p.friends.each.home.get.city.path, p.nick.plainPath) }
    println(a.paths.map(c => s"slot ${c.slot}: ${c.path.render}").mkString(", "))
    println(s"both expansion orders equal: ${a.paths.map(_.path) == b.paths.map(_.path)}")
    val n = Property(1)
    val doubled = computed { n() * 2 }
    n.set(4)
    println(s"core: n ${n.get}, computed ${doubled.get}")
