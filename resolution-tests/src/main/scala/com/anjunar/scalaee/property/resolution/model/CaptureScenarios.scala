package com.anjunar.scalaee.property.resolution.model

import scala.collection.mutable.ListBuffer

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.property.resolution.model.capture.*
import com.anjunar.scalaee.property.resolution.model.paths.*

/** The capture scenarios of the conformance program (docs/ARCHITECTURE.md 23.3, 23.4; phase 6b, criteria (6) to (8)):
  * a policy and a query written with the test DSL, compared with the selector form, through plain and transparent entry points, nested,
  * on plain entities, and without any entity being constructed or loaded.
  */
object CaptureScenarios:
  private def section(name: String)(body: => Unit): Unit =
    println(s"=== $name")
    try body
    catch case t: Throwable => println(s"FAIL unexpected ${t.getClass.getName}: ${t.getMessage}")

  private def expect(label: String, ok: Boolean): Unit = println(s"${if ok then "ok  " else "FAIL"} $label")

  private def rules(p: Policy[?]): Unit =
    val r = Renderer()
    for rule <- p.rules do println(s"${rule.access} ${r.captured(rule.path)}")

  private def sql(q: Query): String =
    val params = ListBuffer.empty[Any]
    val text   = Renderer().query(q, params)
    s"$text ${params.mkString("[", ", ", "]")}"

  private def paths(q: Query): List[Captured[?]] =
    def of(p: Predicate): List[Captured[?]] = p match
      case Predicate.Equal(c, _) => List(c)
      case Predicate.Like(c, _)  => List(c)
      case Predicate.Same(a, b)  => List(a, b)
      case Predicate.And(a, b)   => of(a) ++ of(b)
      case Predicate.Exists(q)   => paths(q)
    q.roots ++ q.where.toList.flatMap(of) ++ q.order.map(_.p)

  // Defined as methods: each call is one evaluation of the entry point, with a scope of its own.
  private def byName(name: String): Query =
    import holders.*
    query[User] { u => select(u).where(u.name === name).orderBy(u.id.asc) }

  private def byNameTransparent(name: String): Query =
    import holders.*
    queryTransparent[User] { u => select(u).where(u.name === name).orderBy(u.id.asc) }

  def run(resolver: PropertyResolver): Unit =
    val constructed = Effects.constructed
    val loads       = Effects.loads

    section("capture-policy") {
      val p = policy[User] { u =>
        readable(u.name)
        readable(u.label)
        readable(u.nick)
        writable(u.home.get.street)
        readable(u.addresses.each.city)
        readable(u.quotas.eachValue.city)
        writable(u.billing.get.city)
        readable(u.addresses)
      }
      rules(p)
      val selectors: Seq[PropertyPath[User, ?]] = PropertyPath.all[User](
        _.name, _.label, _.nick, _.home.get.street, _.addresses.each.city, _.quotas.eachValue.city, _.billing.get.city,
        _.addresses
      )
      expect("every rule's path equals the selector's", p.rules.map(_.path.path) == selectors)
      expect("every rule's path resolves to the selector's resolved path",
        p.rules.map(r => resolver.resolve(r.path.path)).zip(selectors.map(resolver.resolve(_))).forall(_ eq _))
      println(resolver.resolve(p.rules(3).path.path).describe)
    }

    section("capture-query") {
      import holders.*
      val q = query[User] { u =>
        select(u)
          .where(u.name like "A%")
          .where(u.home.get.city === "Berlin")
          .where(u.addresses.each.street === "Main")
          .where(u.orders.each.id === 7L)
          .orderBy(u.name.asc, u.id.desc)
      }
      println(sql(q))
      val expected: Seq[PropertyPath[User, ?]] =
        PropertyPath.all[User](_.name, _.home.get.city, _.addresses.each.street, _.orders.each.id, _.name, _.id)
      expect("the query's paths equal the selector's", paths(q).drop(1).map(_.path) == expected)
      expect("the query's root is the empty path", paths(q).head.path == PropertyPath.root[User])
    }

    section("capture-self-join") {
      import holders.*
      val q = query2[User, User] { (u, m) =>
        selectAll(u, m).where(u.manager.get.id sameAs m.id).where(m.active === true)
      }
      println(sql(q))
      val cs = paths(q)
      expect("one scope for both parameters", cs.forall(_.scope eq cs.head.scope))
      println(cs.map(c => s"slot ${c.slot}: ${c.path.render}").mkString(", "))
    }

    section("capture-subquery") {
      import holders.*
      val q = query[User] { u =>
        select(u).where(exists(query[Order] { o => select(o).where(o.customer.get.id sameAs u.id) }))
      }
      println(sql(q))
      val outer = q.roots.head
      val Predicate.Exists(inner) = q.where.get: @unchecked
      val Predicate.Same(a, b)    = inner.where.get: @unchecked
      expect("the subquery has a scope of its own", !(inner.roots.head.scope eq outer.scope))
      expect("both roots have slot 0", outer.slot == 0 && inner.roots.head.slot == 0)
      expect("the correlated path belongs to the outer scope", b.scope eq outer.scope)
      expect("the subquery's path belongs to its scope", a.scope eq inner.roots.head.scope)
    }

    section("capture-orders") {
      import holders.*
      println(s"plain entry point:       ${OrderProbe.plain[User] { u => u.name === "x" }}")
      println(s"transparent entry point: ${OrderProbe.viaTransparent[User] { u => u.name === "x" }}")
      println(s"a transparent macro:     ${OrderProbe.transparentMacro[User] { u => u.name === "x" }}")
      val a = query[User] { u => select(u).where(u.home.get.street === "s").orderBy(u.addresses.each.city.asc) }
      val b = queryTransparent[User] { u => select(u).where(u.home.get.street === "s").orderBy(u.addresses.each.city.asc) }
      println(s"plain:       ${sql(a)}")
      println(s"transparent: ${sql(b)}")
      expect("plain and transparent entry points capture the same paths", paths(a).map(_.path) == paths(b).map(_.path))
      expect("plain and transparent entry points capture the same slots", paths(a).map(_.slot) == paths(b).map(_.slot))
      val j1 = query2[User, Order] { (u, o) => selectAll(u, o).where(o.customer.get.id sameAs u.id) }
      val j2 = query2Transparent[User, Order] { (u, o) => selectAll(u, o).where(o.customer.get.id sameAs u.id) }
      expect("two parameters: plain and transparent agree", paths(j1).map(c => (c.slot, c.path)) == paths(j2).map(c => (c.slot, c.path)))
      val s1 = query[User] { u => select(u).where(exists(queryTransparent[Order] { o => select(o).where(o.customer.get.id sameAs u.id) })) }
      val s2 = queryTransparent[User] { u => select(u).where(exists(query[Order] { o => select(o).where(o.customer.get.id sameAs u.id) })) }
      println(s"plain outside, transparent inside: ${sql(s1)}")
      println(s"transparent outside, plain inside: ${sql(s2)}")
      expect("nested plain and transparent entry points capture the same paths", paths(s1).map(c => (c.slot, c.path)) == paths(s2).map(c => (c.slot, c.path)))
    }

    section("capture-plain") {
      import plain.*
      val q = query[Account] { a =>
        select(a)
          .where(a.name like "A%")
          .where(a.status === Status.Locked)
          .where(a.owner.id sameAs a.id)
          .orderBy(a.age.ascending)
      }
      println(sql(q))
      val p = policy[Account] { a =>
        readable(a.name)
        writable(a.owner.name)
      }
      rules(p)
      for c <- paths(q).drop(1) do println(resolver.resolve(c.path).describe)
    }

    section("capture-arity") {
      import holders.*
      val q3 = query3[User, Order, Line] { (u, o, l) =>
        Query(List(PathCapture.path[User](u), PathCapture.path[Order](o), PathCapture.path[Line](l)), None, Nil)
          .where(o.customer.get.id sameAs u.id)
          .where(l.quantity === 2)
      }
      println(sql(q3))
      val q4 = query4[User, Order, Line, Address] { (u, o, l, a) =>
        Query(List(PathCapture.path[User](u), PathCapture.path[Order](o), PathCapture.path[Line](l), PathCapture.path[Address](a)), None, Nil)
          .where(u.home.get.city sameAs a.city)
          .where(l.id sameAs o.id)
      }
      println(sql(q4))
      println(paths(q4).map(c => s"slot ${c.slot}: ${c.path.render}").mkString(", "))
    }

    section("capture-scopes") {
      val first  = byName("a")
      val second = byName("b")
      val third  = byNameTransparent("c")
      expect("each evaluation has a scope of its own",
        !(first.roots.head.scope eq second.roots.head.scope) && !(second.roots.head.scope eq third.roots.head.scope))
      expect("the paths of all evaluations are equal", paths(first).map(_.path) == paths(second).map(_.path) && paths(second).map(_.path) == paths(third).map(_.path))
      expect("the scopes are not equal to each other", first.roots.head.scope != second.roots.head.scope)
      println(sql(second))
    }

    section("capture-effects") {
      println(s"entities constructed while the scenarios ran: ${Effects.constructed - constructed}")
      println(s"loads triggered while the scenarios ran: ${Effects.loads - loads}")
    }
