package com.anjunar.scalaee.property.resolution.model.paths

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.reflection.TypeToken
import com.anjunar.scalaee.reflection.annotation.unreflected

// The shapes the independent review of phase 6 probed (docs/phase6/report.md, section 15; Q-P61): what the selector
// accepts resolves to the value type the selector computes (paths-value-types); what the resolver cannot resolve, the
// selector rejects (PathRejectionSuite). Compiled with Reflection's plugin, as the rest of the model.

class Animal:
  val name = Property("")

final class Dog extends Animal:
  val tricks = ListProperty[String]()

object Kinds:
  opaque type Pet <: Animal = Dog
  def pet(d: Dog): Pet = d

/** A member that a subclass overrides with a holder (a covariant override). */
abstract class Base:
  def title: Any = "base"

final class Sub extends Base:
  override val title: Property[String] = Property("sub")

/** A holder typed by a class type parameter, bound by a subclass. */
abstract class Keyed[K]:
  val key: Property[K]

final class LongKeyed extends Keyed[Long]:
  val key: Property[Long] = Property(0L)

/** A holder typed by an abstract type member, bound by a subclass. */
trait Identified:
  type Id
  val id: Property[Id]

final class Ticket extends Identified:
  type Id = Long
  val id: Property[Id] = Property(0L)

final class Zoo:
  val w: Property[? <: Animal]                     = Property(Dog())              // a wildcard scalar holder
  val ws: ListProperty[? <: Animal]                = ListProperty[Dog]()          // a wildcard list holder
  val wm: MapProperty[String, ? <: Animal]         = MapProperty[String, Dog]()   // a wildcard map holder
  val sl: List[? <: Animal]                        = Nil                          // a wildcard Scala list
  val keeper                                       = Property(Dog())
  val same: keeper.type                            = keeper                       // a singleton type
  object Config { val limit = Property(3) }                                       // a nested object
  @unreflected val hiddenMember                    = Property("")                 // excluded from Reflection
  class Cage { val bars = Property(4) }                                           // an inner class
  val cage: Cage                                   = Cage()
  val pet: Kinds.Pet                               = Kinds.pet(Dog())             // an opaque type
  val refined: Property[String] { def extra: Int } = null                         // a refinement type
  val optList: Option[List[Animal]]                = None                         // a collection inside an Option

/** Helpers over bounded type parameters: `V` is the bound's member type, an upper bound of the value type that the
  * resolver reaches for the class the helper is called with (23.3).
  */
object EdgePaths:
  def titlePath[E <: Base: TypeToken]       = PropertyPath[E](_.title)
  def keyPath[E <: Keyed[?]: TypeToken]     = PropertyPath[E](_.key)
  def idPath[E <: Identified: TypeToken]    = PropertyPath[E](_.id)
