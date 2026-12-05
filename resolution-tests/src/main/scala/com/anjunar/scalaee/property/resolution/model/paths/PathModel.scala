package com.anjunar.scalaee.property.resolution.model.paths

import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.reflection.TypeToken
import com.anjunar.scalaee.reflection.annotation.unreflected

// The model of the path scenarios (docs/ARCHITECTURE.md 23.3, 23.4; phase 6a, criteria (1), (2), (4)): one member per
// row of 23.3's table, a cycle, generic classes and an entity hierarchy. Compiled with Reflection's plugin.

/** Counts what DSL evaluation must never do (criterion (8) of 23.10): construct an entity, trigger a load. */
object Effects:
  var constructed = 0
  var loads       = 0

enum Status:
  case Active, Locked

final class Address:
  Effects.constructed += 1
  val street = Property("")
  val city   = Property("")

/** A class Reflection does not describe: a path into it compiles and fails to resolve (23.9). */
@unreflected
final class Hidden:
  val pin = Property("")

final class User:
  Effects.constructed += 1
  val id        = Property(0L)                                    // scalar
  val name      = Property("")                                    // scalar String
  val active    = Property(true)                                  // scalar Boolean
  val home      = Property(Address())                             // scalar of a described class
  val manager   = Property[User](null)                            // a cycle
  val addresses = ListProperty[Address]()                         // list holder
  val roles     = SetProperty[String]()                           // set holder
  val quotas    = MapProperty[String, Address]()                  // map holder
  val tags: ReadOnlyListProperty[String] = ListProperty("a")      // read-only list holder
  def label: ReadOnlyProperty[String]    = name                   // a def holder
  var nick: String                       = ""                     // plain
  val billing: Option[Address]           = None                   // Option, declared
  val shipping: Property[Option[Address]] = Property(None)        // Option, a holder's value
  val legacy: java.util.List[Address]    = java.util.ArrayList()  // closed table: Java list
  val codes: List[String]                = Nil                    // closed table: Scala list
  val byCode: Map[Int, Address]          = Map.empty              // closed table: Scala map
  val stops: Vector[Option[Address]]     = Vector.empty           // closed table, then Option
  val pp: Property[Property[Int]]        = Property(Property(0))  // a holder held as a value
  val maybe: Property[String] | Null     = null                   // a union
  val buffer: ArrayBuffer[Address]       = ArrayBuffer()          // outside the closed table
  val hidden                             = Property(Hidden())     // a class outside Reflection's scope
  val status                             = Property(Status.Active) // an enum
  def orders: List[Order]                = { Effects.loads += 1; Nil } // a load, if anything ever called it

/** A generic class: its members are seen through the root's type arguments (Q-P43). */
final class Crate[T](initial: T):
  val value: Property[T]  = Property(initial)
  val items               = ListProperty[T]()
  val labels: Map[String, T] = Map.empty

abstract class Entity:
  val id = Property(0L)

final class Line extends Entity:
  Effects.constructed += 1
  val quantity = Property(1)

final class Order extends Entity:
  Effects.constructed += 1
  val customer = Property[User](null)
  val lines    = ListProperty[Line]()

/** A plain entity, as the application's JPA entities are: no properties, plain members (23.6, review F21). */
final class Account:
  Effects.constructed += 1
  var id: Long            = 0L
  var name: String        = ""
  var age: Int            = 0
  var status: Status      = Status.Active
  var owner: Account      = null
  var tags: java.util.Set[String] = java.util.HashSet()

/** Paths written in this file, compiled apart from the program that compares them with its own (criterion 4). */
object PathsElsewhere:
  val city: PropertyPath[User, String] = PropertyPath[User](_.addresses.each.city)

  /** A generic helper over a bounded type parameter; its path is the one written at the call site (23.5). */
  def idPath[E <: Entity: TypeToken]: PropertyPath[E, Long] = PropertyPath[E](_.id)

  /** A generic root through a TypeToken in scope (23.3). */
  def crateValue[T: TypeToken]: PropertyPath[Crate[T], T] = PropertyPath[Crate[T]](_.value)
