// The application side of spike E-P51: entities with property members, compiled against the library's jar.
package user

import com.anjunar.scalaee.property.{ListProperty, MapProperty, Property, SetProperty}
import paths.*

object Effects:
  var constructed = 0 // every entity constructor counts itself
  var loads       = 0 // a "lazy-loading" getter counts its calls

enum Status:
  case Open, Closed

final class Address:
  Effects.constructed += 1
  val street = Property("")
  val city   = Property("")

final class User:
  Effects.constructed += 1
  val id        = Property(0L)
  val name      = Property("")
  val email     = Property("")
  val active    = Property(true)
  val status    = Property(Status.Open)
  val home      = Property(new Address)
  val manager   = Property[User](null)
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[String]()
  val scores    = MapProperty[String, Int]()
  var nick      = ""                         // a plain member
  val tags      = List.empty[String]         // a plain collection
  def orders: List[Address] = { Effects.loads += 1; Nil } // stands for a getter that would load lazily

final class Box[T](initial: T):
  Effects.constructed += 1
  val value = Property[T](initial)
  val items = ListProperty[T]()

