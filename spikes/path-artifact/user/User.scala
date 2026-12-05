// Spike E-P58: the application, compiled against the core's sources and the path library's jar (built without the core).
package user

import com.anjunar.scalaee.property.*
import pathx.*

import scala.compiletime.testing.typeCheckErrors

final class Address:
  val street = Property("")
  val city   = Property("")

final class User:
  val name      = Property("")
  val home      = Property(Address())
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[String]()
  val quotas    = MapProperty[String, Address]()
  var nick: String                                          = ""
  val legacy: java.util.List[Address]                       = java.util.ArrayList()
  val tags: List[String]                                    = Nil
  val byCode: Map[Int, Address]                             = Map.empty
  val billing: Option[Address]                              = None
  val buffer: scala.collection.mutable.ArrayBuffer[Address] = scala.collection.mutable.ArrayBuffer()
  val shipping: Property[Option[Address]]                   = Property(None)
  val pp: Property[Property[Int]]                           = Property(Property(0))
  val maybe: Property[String] | Null                        = null
  val some: Property[Some[Address]]                         = Property(Some(Address()))
  val stops: List[Option[Address]]                          = Nil
  def label: ReadOnlyProperty[String]                       = name

abstract class Base:
  val id = Property(0L)
final class Admin extends Base:
  val level = Property(1)

// A consumer's API with a variable number of selectors, forwarded to the library (review F20).
inline def projection[E](inline selectors: (E => Any)*): Seq[PropertyPath[E, ?]] = PropertyPath.all[E](selectors*)
// A path over a type parameter with an upper bound (review F11).
def idPath[E <: Base]: PropertyPath[E, Long] = PropertyPath[E](_.id)

@main def run(): Unit =
  // Each ascription states the V the transparent macro must compute; a wrong V does not compile. V is the type the
  // resolver of 23.3 reaches: a scalar's logical value type, otherwise the declared type, after a marker the element.
  val paths: List[PropertyPath[User, ?]] = List(
    PropertyPath[User](_.name): PropertyPath[User, String],
    PropertyPath[User](_.name.get): PropertyPath[User, String],
    PropertyPath[User](_.home.get.street): PropertyPath[User, String],
    PropertyPath[User](_.home): PropertyPath[User, Address],
    PropertyPath[User](_.addresses): PropertyPath[User, ListProperty[Address]],
    PropertyPath[User](_.addresses.each.city): PropertyPath[User, String],
    PropertyPath[User](_.addresses.each): PropertyPath[User, Address],
    PropertyPath[User](_.roles.each): PropertyPath[User, String],
    PropertyPath[User](_.quotas.eachKey): PropertyPath[User, String],
    PropertyPath[User](_.quotas.eachValue.street): PropertyPath[User, String],
    PropertyPath[User](_.nick): PropertyPath[User, String],
    PropertyPath[User](_.legacy.each.city): PropertyPath[User, String],
    PropertyPath[User](_.tags): PropertyPath[User, List[String]],
    PropertyPath[User](_.tags.each): PropertyPath[User, String],
    PropertyPath[User](_.byCode.eachValue.city): PropertyPath[User, String],
    PropertyPath[User](_.billing): PropertyPath[User, Option[Address]],
    PropertyPath[User](_.billing.get.city): PropertyPath[User, String],
    PropertyPath[User](_.shipping): PropertyPath[User, Option[Address]],
    PropertyPath[User](_.shipping.get.get.street): PropertyPath[User, String],
    PropertyPath[User](_.pp): PropertyPath[User, Property[Int]],
    PropertyPath[User](_.pp.get): PropertyPath[User, Property[Int]],
    PropertyPath[User](_.maybe): PropertyPath[User, Property[String] | Null],
    PropertyPath[User](_.some): PropertyPath[User, Some[Address]],
    PropertyPath[User](_.stops.each.get.city): PropertyPath[User, String],
    PropertyPath[User](_.label.get): PropertyPath[User, String]
  )
  paths.foreach(p => println(s"  $p"))
  println("several selectors through a consumer's inline varargs:")
  projection[User](_.name, _.home.get.street, _.addresses.each.city).foreach(p => println(s"  $p"))
  println("a type parameter with an upper bound, and the subclass itself:")
  println(s"  ${idPath[Admin]}   ${PropertyPath[Admin](_.id)}")
  println("rejected (every error the type checker reports, in order):")
  def show(code: String, errors: List[scala.compiletime.testing.Error]): Unit =
    val messages = errors.map(_.message.linesIterator.next().take(150)).distinct
    println(s"  $code")
    println(if messages.isEmpty then "      ACCEPTED" else messages.map("      " + _).mkString("\n"))
  show("_.name: PropertyPath[User, Int]", typeCheckErrors("PropertyPath[User](_.name): PropertyPath[User, Int]"))
  show("_.addresses.size", typeCheckErrors("PropertyPath[User](_.addresses.size)"))
  show("_.name.isBound", typeCheckErrors("PropertyPath[User](_.name.isBound)"))
  show("_.billing.isEmpty", typeCheckErrors("PropertyPath[User](_.billing.isEmpty)"))
  show("_.billing.get", typeCheckErrors("PropertyPath[User](_.billing.get)"))
  show("_.shipping.get.get", typeCheckErrors("PropertyPath[User](_.shipping.get.get)"))
  show("_.pp.get.get", typeCheckErrors("PropertyPath[User](_.pp.get.get)"))
  show("_.some.get.get.street", typeCheckErrors("PropertyPath[User](_.some.get.get.street)"))
  show("_.maybe.get", typeCheckErrors("PropertyPath[User](_.maybe.get)"))
  show("_.tags.size", typeCheckErrors("PropertyPath[User](_.tags.size)"))
  show("_.name.get.length", typeCheckErrors("PropertyPath[User](_.name.get.length)"))
  show("_.##", typeCheckErrors("PropertyPath[User](_.##)"))
  show("_.buffer.each", typeCheckErrors("PropertyPath[User](_.buffer.each)"))
  show("_.name.each", typeCheckErrors("PropertyPath[User](_.name.each)"))
  show("_.quotas.each", typeCheckErrors("PropertyPath[User](_.quotas.each)"))
  show("_.addresses.eachKey", typeCheckErrors("PropertyPath[User](_.addresses.eachKey)"))
  show("_.home.street", typeCheckErrors("PropertyPath[User](_.home.street)"))
  show("_.home.get.street.get.length", typeCheckErrors("PropertyPath[User](_.home.get.street.get.length)"))
  show("u => u.name.get.toUpperCase", typeCheckErrors("PropertyPath[User](u => u.name.get.toUpperCase)"))
  show("u => User().name", typeCheckErrors("PropertyPath[User](u => User().name)"))
