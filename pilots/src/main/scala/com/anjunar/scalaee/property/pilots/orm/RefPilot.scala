package com.anjunar.scalaee.property.pilots.orm

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.pilots.Sections.*
import com.anjunar.scalaee.property.pilots.model.refs.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.Type

/** The ORM-style pilot of phase 6c (docs/ARCHITECTURE.md 23.3 "Wrappers", 23.7; A-P11): a query and a fetch plan over
  * `Ref`-like wrappers, which Property passes as an ordinary member step `get`.
  */
object RefPilot:
  private def customer(id: Long, name: String): Customer =
    val c = Customer(); c.id.set(id); c.name.set(name); c

  private def manufacturer(id: Long, name: String): Manufacturer =
    val m = Manufacturer(); m.id.set(id); m.name.set(name); m

  private def product(id: Long, name: String, manufacturer: Long): Product =
    val p = Product(); p.id.set(id); p.name.set(name); p.manufacturer.set(Unloaded(manufacturer)); p

  private def line(id: Long, quantity: Int, product: Long): OrderLine =
    val l = OrderLine(); l.id.set(id); l.quantity.set(quantity); l.product.set(Unloaded(product)); l

  private def order(id: Long, customer: Long, lines: OrderLine*): Order =
    val o = Order(); o.id.set(id); o.customer.set(Unloaded(customer)); o.lines.setAll(lines); o

  def run(resolver: PropertyResolver): Unit =
    section("orm-ref-paths") {
      // A-P11: Property knows nothing of Ref; `get` on a Ref is an ordinary member, resolved in Ref's applied model
      println(resolver.resolve(PropertyPath[Order](_.customer.get.get.name)).describe)
      println(resolver.resolve(PropertyPath[Order](_.lines.each.product.get.get.manufacturer.get.get.name)).describe)
      val steps = resolver.resolve(PropertyPath[Order](_.customer.get.get.name)).steps
      println(s"the ORM's own steps: ${steps.filter(OrmPaths.isDereference).map(s => s"get in ${s.owner.show}").mkString(", ")}")
    }

    section("orm-ref-query") {
      val q = query[Order]
        .where(o => o.status === OrderStatus.Open)
        .where(o => o.customer.get.get.name like "A%")
        .orderBy(o => o.lines.each.product.get.get.name.asc)
        .orderBy(o => o.id.desc)
      val (sql, params) = OrmSql(resolver)(q)
      println(sql)
      println(s"  parameters ${params.mkString("[", ", ", "]")}")
      println(q.where.map { case OPred.Cmp(c, _, _) => c.path.render; case OPred.Like(c, _) => c.path.render }.mkString("paths: ", ", ", ""))
    }

    section("orm-ref-fetch") {
      val customers     = Map(1L -> customer(1, "Ann"), 2L -> customer(2, "Bob"))
      val manufacturers = Map(100L -> manufacturer(100, "Acme"), 101L -> manufacturer(101, "Inkwell"))
      val products      = Map(10L -> product(10, "Pen", 100), 11L -> product(11, "Ink", 101))
      def store(t: Type, id: Long): Any = OrmPaths.className(t) match
        case "Customer"     => customers(id)
        case "Product"      => products(id)
        case "Manufacturer" => manufacturers(id)
        case other          => throw IllegalArgumentException(s"no table for $other")
      val orders = Seq(order(1, 1, line(1, 2, 10), line(2, 1, 11)), order(2, 2, line(3, 5, 10)))
      val plan   = FetchPlan(PropertyPath.all[Order](_.customer, _.lines.each.product.get.get.manufacturer))
      println(plan.describe(resolver))
      println(s"loads: ${plan.execute(resolver, orders, store)}")
      for o <- orders do
        val lines = o.lines.iterator.map(l => s"${l.quantity.get} x ${l.product.get.get.name.get} by ${l.product.get.get.manufacturer.get.get.name.get}")
        println(s"order ${o.id.get} of ${o.customer.get.get.name.get}: ${lines.mkString(", ")}")
      println(s"loads on a second run: ${plan.execute(resolver, orders, store)}")
      val shallow = FetchPlan(PropertyPath.all[Order](_.customer))
      val fresh   = order(3, 2, line(4, 1, 11))
      println(s"a plan without lines: loads ${shallow.execute(resolver, Seq(fresh), store)}, the line's product loaded: ${fresh.lines(0).product.get.isInstanceOf[Loaded[?]]}")
    }
