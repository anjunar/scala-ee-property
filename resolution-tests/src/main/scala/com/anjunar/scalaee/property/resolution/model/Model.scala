package com.anjunar.scalaee.property.resolution.model

import scala.annotation.StaticAnnotation

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.reflection.PrivateAccess
import com.anjunar.scalaee.reflection.annotation.{reflect, unreflected}

// The domain model of the resolution tests (docs/ARCHITECTURE.md 12.3, 12.4; phase 3, criterion 1). It is compiled with
// Reflection's plugin, the core without it, as an application would be (12.2, E-P4). Every member is one case of the
// classification; the comments name the case.

/** A consumer's annotation, marked `@reflect` as Reflection asks (Refl. 8.2). The core defines none (ADR-P11). */
@reflect
final class Label(val text: String) extends StaticAnnotation

type Name = Property[String]

final class Address:
  val street = Property("")

enum Role:
  case Admin, User

/** A described trait (scope `All`): its members reach `Person` as members inherited from a described base (Refl. 7.3). */
trait Audited:
  @Label("Modified by") val modifiedBy: Property[String] = Property("") // inherited, with an annotation
  val revision: ReadOnlyProperty[Int] = Property(0)                     // read-only declared, writable instance

/** A generic class: its member's type is `Property[T]` with `T` a type parameter (12.3, generic classes). */
class Box[T](initial: T):
  val value: Property[T] = Property(initial)

final class IntBox extends Box[Int](0)

final class Person extends Audited:
  @Label("Name") val name = Property("")                                 // scalar, writable, annotated
  val age                 = Property(0)                                  // scalar Int
  var nick: Property[String] = Property("")                              // a var holding a writable holder (rule 2)
  val alias: Name         = Property("a")                                // through a type alias
  val maybe               = Property[Option[String]](None)               // Option value: unchecked by set
  val home                = Property(Address())                          // described value class
  val fullName: ReadOnlyProperty[String] = computed(s"${name()} (${age()})") // read-only
  lazy val shout: ReadOnlyProperty[String] = name.map(_.toUpperCase)    // lazy val: stable
  def label: ReadOnlyProperty[String] = computed(name() + "!")         // def: unstable (Q-P31)
  private val _total      = Property(0)                                  // private: not described
  val total: ReadOnlyProperty[Int] = _total                              // the read-only view of it (12.3)
  val nested              = Property[Property[Int]](Property(1))         // a holder of a holder
  val addresses           = ListProperty[Address]()                      // list
  val tags: ReadOnlyListProperty[String] = ListProperty("a")             // read-only list
  val roles               = SetProperty[Role]()                          // set
  val scores              = MapProperty[String, Int]()                   // map
  val optional: Option[Property[String]] = Some(Property(""))           // contains a holder: plain
  val many: List[Property[Int]] = List(Property(1))                      // contains a holder: plain
  val orNull: Property[String] | Null = Property("")                     // a union: plain
  val deferred: Tracking ?=> Int = 1                                     // not readable (Refl. R112): plain
  var plain: Int          = 0                                            // plain, writable
  def display: String     = name.get                                     // plain, read-only

  def increment(): Unit = _total.modify(_ + 1)

// ---- the cases of the phase 3 review (findings F1 to F12; docs/phase3/report.md, section 10) ------------------------

/** A value class: its type admits no `null` (12.4; F2). */
final class Meter(val value: Double) extends AnyVal

/** A trait Reflection does not describe: its members are flattened into the classes that extend it (Refl. 7.4; 12.7,
  * CDI's RR-5; F8).
  */
@unreflected
trait Undescribed:
  @Label("Flat") val flatName: Property[String] = Property("")
  def flatDef: ReadOnlyProperty[Int]             = Property(0)

final class Edges extends Undescribed:
  val annotated: Property[Int] @unchecked      = Property(0)                           // a top-level type annotation (F1)
  val innerAnnotated: Property[Int @unchecked] = Property(0)                           // an annotated argument (F1)
  val length                                   = Property(Meter(1.0))                  // a value class: null rejected (F2)
  val role                                     = Property(Role.User)                   // an enum, checked by its descriptor
  val wild: Property[?]                        = Property(1)                           // a wildcard argument: read-only (F3, Q-P42)
  val wildList: ListProperty[?]                = ListProperty(1)                       // the same for a collection
  val boxed                                    = Property(java.lang.Integer.valueOf(1)) // a Java box: checked (F5)
  val holderValue                              = Property(ListProperty(1))             // a holder as a value: checked by class (F5)
  var swap: Property[String]                   = Property("a")                         // a var the application may replace (F6, Q-P44)
  val name                                     = Property("n")
  val same: name.type                          = name                                  // a singleton type (F10)
  val observable: Observable                   = Property(1)                           // the core's Observable (F10)
  var empty: Property[String]                  = null                                  // holds null (12.4; F8)
  var count: Int                               = 0                                     // plain, for Plain.set (F12)

/** Private access: the private holder is described too, with its visibility (12.3; F7, Q-P45). */
final class Secret derives PrivateAccess:
  private val _total               = Property(0)
  val total: ReadOnlyProperty[Int] = _total

object Secret:
  /** A selector written where the private holder is accessible; Secret derives PrivateAccess, so Reflection describes
    * the holder and the selector accepts it (23.3; phase 6 review, F2).
    */
  def totalPath: PropertyPath[Secret, Int] = PropertyPath[Secret](_._total)

/** One holder per numeric type, for the platform-dependent checks of 12.4 (F9). */
final class Numbers:
  val int    = Property(0)
  val long   = Property(0L)
  val short  = Property(0.toShort)
  val byte   = Property(0.toByte)
  val double = Property(0.0)
  val float  = Property(0.0f)
  val char   = Property('a')
