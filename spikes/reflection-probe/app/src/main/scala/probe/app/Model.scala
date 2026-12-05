package probe.app

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.reflection.annotation.reflect
import scala.annotation.StaticAnnotation

/** Stand-in for a consumer's framework annotation (validation, JSON), marked @reflect as Reflection 8.2 asks. */
@reflect
final class Label(val text: String) extends StaticAnnotation

type Name = Property[String]

final class Address:
  val street = Property[String]("")

enum Role:
  case Admin, User

/** A user-defined read-only property type: its logical value type is only found through its base types. */
final class Counter extends ReadOnlyProperty[Int]:
  private var n = 0
  def get: Int        = n
  def increment(): Unit = n += 1

/** Not referenced by Person: under reflectionScope := Annotated it must stay undescribed. */
final class Unrelated:
  val x = Property(0)

@reflect // a root of reflectionScope := Annotated (Reflection 9.1; Q-38 there); without effect under All
class Person:
  @Label("Name") val name = Property[String]("")
  val age                 = Property[Int](0)
  var nick: Property[String] = Property("")          // a var holding a property: slot and property both writable
  val alias: Name         = Property("a")              // through a type alias
  val maybe               = Property[Option[String]](None)
  val home                = Property[Address](Address())
  val fullName            = computed(s"${name.get} (${age.get})")
  val counter             = Counter()
  val addresses           = ListProperty[Address]()
  val roles               = SetProperty[Role]()
  val scores              = MapProperty[String, Int]()
  var plain: Int          = 0                          // an ordinary var
  def display: String     = name.get                   // an ordinary parameterless def
