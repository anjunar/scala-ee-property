package com.anjunar.scalaee.property.pilots

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.pilots.model.Customer
import com.anjunar.scalaee.property.pilots.model.accounts.{User, UserInfo}
import com.anjunar.scalaee.property.resolution.*

/** The examples of `docs/guide.md`, sections 9 and 10, on the pilots' model (JVM and Node.js). */
class GuideResolutionSuite extends munit.FunSuite:
  test("9. the resolution engine: describe, then write a writable, unbound logical property") {
    val customer = Customer()
    val resolver = PropertyResolver()
    val model    = resolver.resolve[Customer]
    assert(model.describe.linesIterator.next().startsWith("com.anjunar.scalaee.property.pilots.model.Customer: 14 members"), model.describe)
    model.property("name") match
      case Some(p: LogicalProperty.Scalar[Customer]) if p.isWritable && !p.isBound(customer) =>
        p.set(customer, "Ann")
      case _ => fail("name is a writable scalar")
    assertEquals(customer.name.get, "Ann")
    assert(resolver.resolve[Customer] eq model, "the model is cached")
    intercept[IllegalArgumentException](model.property("age").get.asInstanceOf[LogicalProperty.Scalar[Customer]].set(customer, "x"))
    model.property("label") match
      case Some(p: LogicalProperty.Scalar[Customer]) => assert(!p.isWritable)
      case other                                     => fail(s"label: $other")
  }

  test("10. paths: a selector, its rendering, equality, composition and resolution") {
    val resolver = PropertyResolver()
    val city     = PropertyPath[User](_.addresses.each.city)
    val typed: PropertyPath[User, String] = city
    assertEquals(typed.render, "User.addresses[*].city")
    assertEquals(city, PropertyPath[User](_.addresses.each.city))
    val name = PropertyPath[User](_.info.get.firstName)
    val same = PropertyPath[User](_.info) / PropertyPath[UserInfo](_.firstName)
    assertEquals(same, name)
    assertEquals(name.steps, Vector(PathStep.Member("info"), PathStep.Member("firstName")))
    val resolved = resolver.resolve(city)
    assertEquals(resolved.valueType.show, "String")
    assertEquals(
      resolved.steps.map(_.describe).toList,
      List(
        "list addresses (writable) in User -> ListProperty[Address]",
        "element in ListProperty[Address] -> Address",
        "scalar city (writable) in Address -> String"
      )
    )
    assert(resolver.resolve(city) eq resolved, "the resolution is cached per path")
    val email = resolver.resolve[User].property("email").get
    val byName: PropertyPath[User, ?] = resolver.resolve(PropertyPath.root[User]).child(email).path
    assertEquals(byName, PropertyPath[User](_.email): PropertyPath[User, ?])
  }
