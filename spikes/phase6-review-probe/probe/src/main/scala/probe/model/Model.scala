package probe.model

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.reflection.TypeToken
import com.anjunar.scalaee.reflection.annotation.unreflected

// The review's probe model (phase 6 review; target/phase6-review only). Compiled with Reflection's plugin, as an
// application's model is. One member per shape the review asks about.

class Animal:
  val name = Property("")
  var age: Int = 0

final class Dog extends Animal:
  val tricks = ListProperty[String]()

object Types:
  opaque type Email = String
  opaque type Pet <: Animal = Dog
  opaque type Handle = Property[String]
  def email(s: String): Email = s
  def pet(d: Dog): Pet = d
  def handle(p: Property[String]): Handle = p

abstract class Base:
  val id = Property(0L)
  def title: Any = "base" // a subclass overrides it with a holder
  def obj: AnyRef = "x"   // a subclass overrides it with a described class

final class Sub extends Base:
  override val title: Property[String] = Property("sub")
  override val obj: Animal             = Dog()

abstract class Keyed[K]:
  val key: Property[K]

final class LongKeyed extends Keyed[Long]:
  val key: Property[Long] = Property(0L)

final class Zoo:
  val keeper                                          = Property(Dog())
  val w: Property[? <: Animal]                        = Property(Dog())             // a wildcard scalar holder
  val ws: ListProperty[? <: Animal]                   = ListProperty[Dog]()         // a wildcard list holder
  val wm: MapProperty[String, ? <: Animal]            = MapProperty[String, Dog]()  // a wildcard map holder
  val jl: java.util.List[? <: Animal]                 = java.util.ArrayList[Dog]()  // a wildcard Java list
  val sl: List[? <: Animal]                           = Nil                         // a wildcard Scala list
  val star: Property[?]                               = Property(1)                 // an unbounded wildcard
  val same: keeper.type                               = keeper                      // a singleton type of a holder
  val plainAnimal: Animal                             = Dog()
  val sameAnimal: plainAnimal.type                    = plainAnimal                 // a singleton type of an entity
  object Config { val limit = Property(3) }                                         // a nested object
  val opt: Option[Animal]                             = None
  val opt2: Option[Option[Animal]]                    = None
  val optList: Option[List[Animal]]                   = None
  val listOpt: List[Option[Animal]]                   = Nil
  val propList: Property[List[Animal]]                = Property(Nil)
  val propOpt: Property[Option[Animal]]               = Property(None)
  val mapOpt: Map[String, Option[Animal]]             = Map.empty
  val nested: ListProperty[ListProperty[Animal]]      = ListProperty()
  val lol: List[List[Animal]]                         = Nil
  val listProp: List[Property[Animal]]                = Nil
  val optProp: Option[Property[Animal]]               = None
  lazy val lazyAnimal: Animal                         = Dog()
  protected val prot                                  = Property(1)
  private val priv                                    = Property(2)
  @unreflected val hiddenMember                       = Property("")
  val pair: (Animal, Animal)                          = (Dog(), Dog())
  val either: Either[String, Animal]                  = Left("")
  val arr: Array[Animal]                              = Array.empty
  val jopt: java.util.Optional[Animal]                = java.util.Optional.empty()
  val fn: () => Animal                                = () => Dog()
  type Alias = Animal
  val aliased: Alias                                  = Dog()
  class Cage { val bars = Property(4) }
  val cage: Cage                                      = Cage()
  val email: Types.Email                              = Types.email("a@b")
  val pet: Types.Pet                                  = Types.pet(Dog())
  val handle: Types.Handle                            = Types.handle(Property("h"))
  val refined: Property[String] { def extra: Int }    = null
  val both: Animal & Serializable                     = null
  val orNull: Animal | Null                           = null
  val anyVal: Any                                     = 1
  given ctx: Animal                                   = Dog()

  /** Selectors written where the private and the protected member are accessible. */
  // rejected after the fixes (F2):   def privatePath: PropertyPath[Zoo, ?]   = PropertyPath[Zoo](_.priv)
  // rejected after the fixes (F2):   def protectedPath: PropertyPath[Zoo, ?] = PropertyPath[Zoo](_.prot)

/** A Scala entity that extends a Java bean: the getters are inherited Java members. */
final class Mixed extends probe.jmodel.JBase:
  val extra = Property(1)

final class Crate[T](initial: T):
  val value: Property[T] = Property(initial)
  val items              = ListProperty[T]()

// ---- the entities of the capture probes ------------------------------------------------------------------------------

enum Status:
  case Active, Locked

final class Address:
  val street = Property("")
  val city   = Property("")

abstract class Entity:
  val id = Property(0L)

final class User extends Entity:
  val name      = Property("")
  val active    = Property(true)
  val home      = Property(Address())
  val manager   = Property[User](null)
  val addresses = ListProperty[Address]()
  val status    = Property(Status.Active)
  var nick: String = ""
  var score: Long  = 0L

final class Order extends Entity:
  val customer = Property[User](null)
  val total    = Property(0L)

final class Account:
  var id: Long        = 0L
  var name: String    = ""
  var price: Long     = 0L
  var status: Status  = Status.Active
  var owner: Account  = null

/** Paths and helpers compiled with the model, apart from the snippets that compare with them. */
object Elsewhere:
  val city: PropertyPath[User, String] = PropertyPath[User](_.addresses.each.city)
  def titlePath[E <: Base: TypeToken]  = PropertyPath[E](_.title)
  def objPath[E <: Base: TypeToken]    = PropertyPath[E](_.obj)
  def idPath[E <: Entity: TypeToken]: PropertyPath[E, Long] = PropertyPath[E](_.id)

/** A type member in member types (the review's extra probes Y01 to Y03). */
trait Identified:
  type Id
  val id: Property[Id]

final class Ticket extends Identified:
  type Id = Long
  val id: Property[Id] = Property(0L)
  val number: Id       = 0L
  val title            = Property("")

/** Members whose names are a keyword or contain a space (Y04). */
final class Keyworded:
  val `type`       = Property("")
  val `first name` = Property("")
