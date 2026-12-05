package com.anjunar.scalaee.property.pilots.model.refs

import com.anjunar.scalaee.property.*

// The ORM-style pilot's entities (docs/ARCHITECTURE.md 23.3 "Wrappers", 23.7; A-P11; phase 6c): properties whose values
// are references in the manner of the ORM's `Ref[T]` (ORM 3.2), loaded or not. Property knows nothing of `Ref`: a path
// passes it by an ordinary member step `get`, resolved in Ref's applied model (Q-P43).

/** A reference to an entity, loaded or not; `get` on one that is not loaded fails, as a lazy proxy's would. */
sealed trait Ref[T]:
  def id: Long
  def get: T

final class Loaded[T](val id: Long, value: T) extends Ref[T]:
  def get: T = value

final class Unloaded[T](val id: Long) extends Ref[T]:
  def get: T = throw IllegalStateException(s"reference $id is not loaded")

enum OrderStatus:
  case Open, Shipped

final class Manufacturer:
  val id   = Property(0L)
  val name = Property("")

final class Product:
  val id           = Property(0L)
  val name         = Property("")
  val manufacturer = Property[Ref[Manufacturer]](null)

final class OrderLine:
  val id       = Property(0L)
  val quantity = Property(0)
  val product  = Property[Ref[Product]](null)

final class Customer:
  val id   = Property(0L)
  val name = Property("")

final class Order:
  val id       = Property(0L)
  val status   = Property(OrderStatus.Open)
  val customer = Property[Ref[Customer]](null)
  val lines    = ListProperty[OrderLine]()
