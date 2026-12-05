package com.anjunar.scalaee.property.path.model

// A model of plain classes, without the core (Q-P56): what an application without properties, or a consumer whose core
// may not depend on the engine, names paths over. Nothing here is ever constructed by a path.

final case class Address(street: String, city: String)

trait Named:
  def name: String

abstract class Base:
  val id: Long = 0L

final class Customer extends Base with Named:
  val name: String                                          = ""
  var nick: String                                          = ""
  val home: Address                                         = Address("", "")
  val billing: Option[Address]                              = None
  val manager: Option[Customer]                             = None // a cycle
  val addresses: List[Address]                              = Nil
  val stops: List[Option[Address]]                          = Nil
  val vector: Vector[Address]                               = Vector.empty
  val seq: Seq[Address]                                     = Nil
  val indexed: IndexedSeq[Address]                          = Vector.empty
  val iterable: Iterable[Address]                           = Nil
  val general: scala.collection.Seq[Address]                = Nil
  val roles: Set[String]                                    = Set.empty
  val generalSet: scala.collection.Set[String]              = Set.empty
  val byCode: Map[Int, Address]                             = Map.empty
  val generalMap: scala.collection.Map[String, Address]     = Map.empty
  val legacy: java.util.List[Address]                       = java.util.ArrayList()
  val collection: java.util.Collection[Address]             = java.util.ArrayList()
  val javaSet: java.util.Set[String]                        = java.util.HashSet()
  val sorted: java.util.SortedSet[String]                   = java.util.TreeSet()
  val javaMap: java.util.Map[String, Address]               = java.util.HashMap()
  val buffer: scala.collection.mutable.ArrayBuffer[Address] = scala.collection.mutable.ArrayBuffer()
  val some: Some[Address]                                   = Some(Address("", ""))
  val maybe: Address | Null                                 = null
  val both: Address & Serializable                          = Address("", "")
  def label: String                                         = name
  def greet(prefix: String): String                         = prefix + name
  def count(): Int                                          = 0

final class Box[T](val content: T)

final class Shelf:
  val box: Box[Address]          = Box(Address("", ""))
  val boxes: List[Box[Customer]] = Nil

final class Overriding:
  override def toString: String = "overriding"
