// Spike E-P58: an application without the core on its class path at all, as validation's core would be (ADR-V08):
// plain members, Option, the standard collections of the closed table.
package plain

import pathx.*

final case class Address(street: String, city: String)

final class Customer:
  var name: String                       = ""
  val home: Address                      = Address("", "")
  val billing: Option[Address]           = None
  val addresses: List[Address]           = Nil
  val legacy: java.util.Set[Address]     = java.util.HashSet()
  val byCode: Map[String, Address]       = Map.empty

@main def plainPaths(): Unit =
  val paths: List[PropertyPath[Customer, ?]] = List(
    PropertyPath[Customer](_.name): PropertyPath[Customer, String],
    PropertyPath[Customer](_.home.city): PropertyPath[Customer, String],
    PropertyPath[Customer](_.billing.get.street): PropertyPath[Customer, String],
    PropertyPath[Customer](_.addresses.each.city): PropertyPath[Customer, String],
    PropertyPath[Customer](_.legacy.each.street): PropertyPath[Customer, String],
    PropertyPath[Customer](_.byCode.eachKey): PropertyPath[Customer, String]
  )
  paths.foreach(p => println(s"  $p"))
