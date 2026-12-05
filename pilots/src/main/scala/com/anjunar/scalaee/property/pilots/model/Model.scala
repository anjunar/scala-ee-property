package com.anjunar.scalaee.property.pilots.model

import com.anjunar.scalaee.property.*

/** The domain model of the JSON pilot (a) and the ORM pilot (c): the only classes of the pilots that Reflection's
  * plugin describes (`reflectionInclude` in build.sbt). Amounts are cents in a `Long`, so that no `Double` is printed:
  * its text differs between the JVM and Scala.js.
  */
enum Role:
  case Admin, Editor, Viewer

final class Address:
  val id     = Property(0L)
  val street = Property("")
  val city   = Property("")

final class OrderLine:
  val id       = Property(0L)
  val product  = Property("")
  val quantity = Property(0)
  val cents    = Property(0L)

final class Order:
  val id         = Property(0L)
  val status     = Property("new")
  val lines      = ListProperty[OrderLine]()
  val tags       = SetProperty[String]()
  val attributes = MapProperty[String, String]()
  /** Derived and read-only: the sum of the lines, with tracked reads of the list and of each line (5.4). */
  val total: ReadOnlyProperty[Long] = computed { lines().iterator.map(l => l.quantity() * l.cents()).sum }

final class Customer:
  val id        = Property(0L)
  val name      = Property("")
  val email     = Property("")
  val nick      = Property("")
  val age       = Property(0)
  val vip       = Property(false)
  val phone     = Property[Option[String]](None)
  val home      = Property(Address())
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[Role]()
  val tags      = ListProperty[String]()
  val scores    = MapProperty[String, Int]()
  val orders    = ListProperty[Order]()
  /** Derived and read-only: serialised like any other property, never written by the mapper (13.2, 13.4). */
  val label: ReadOnlyProperty[String] = computed { s"${name()} <${email()}>" }
