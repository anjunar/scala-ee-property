package com.anjunar.scalaee.property.pilots.jpql

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.pilots.Sections.*
import com.anjunar.scalaee.property.pilots.model.jpa.*
import com.anjunar.scalaee.property.pilots.policy.{Identity, Policy, Rule, TypeRules, readable, rules}
import com.anjunar.scalaee.property.resolution.PropertyResolver

/** The JPQL pilot of phase 6c (docs/ARCHITECTURE.md 23.6): selections through paths, the lambda form on plain entities,
  * a correlated subquery and a sort key by name checked against the policy.
  */
object JpqlPilot:
  val commissions: TypeRules = rules[Commission] { c =>
    readable(c.id)
    readable(c.title)
    readable(c.status)
    readable(c.price)
    readable(c.note, Rule.admin)
  }

  private def show(q: Select)(using resolver: PropertyResolver): Unit =
    val (text, params) = Jpql(resolver)(q)
    println(text)
    println(s"  parameters ${params.mkString("[", ", ", "]")}")

  def run(resolver: PropertyResolver): Unit =
    given PropertyResolver = resolver

    section("jpql-at") {
      // before (E-P53): root.get(Commission.schema.buyer).get[UUID](User.schema.id.name)
      // after:          at(root, PropertyPath[Commission](_.buyer.id))
      val paths = PropertyPath.all[Commission](
        _.buyer.id, _.buyer.manager.name, _.tags.each.label, _.attributes.eachKey, _.attributes.eachValue,
        _.bids.each.bidder.name, _.status
      )
      for p <- paths do println(s"${p.render} -> ${Jpql(resolver).at("c", p)}")
    }

    section("jpql-lambda") {
      show(query[Commission] { c =>
        select(c)
          .where(c.status === CommissionStatus.Open)
          .where(c.buyer.name like "A%")
          .where((c.tags.each.label === "urgent") || (c.price gt 1000L))
          .orderBy(c.price.desc, c.title.asc)
      })
      show(query[Commission] { c =>
        select(c).where(c.attributes.eachKey === "colour").where(c.attributes.eachValue === "red").where(c.buyer sameAs c.seller)
      })
    }

    section("jpql-subquery") {
      // a correlated subquery: the bid's commission is the outer commission; its own scope, slot 0 each
      val q = query[Commission] { c =>
        select(c).where(exists(query[Bid] { b =>
          select(b).where(b.commission sameAs c).where(b.amount gt 100L).where(b.bidder.name === "Bob")
        }))
      }
      show(q)
      val Pred.Exists(inner) = q.where.head: @unchecked
      expect("the subquery has a scope of its own", !(inner.roots.head.scope eq q.roots.head.scope))
      expect("both roots are slot 0", inner.roots.head.slot == 0 && q.roots.head.slot == 0)
    }

    section("jpql-sort") {
      val policy  = Policy.build(resolver, commissions)
      val asUser  = Identity("ann", 1, admin = false)
      val asAdmin = Identity("admin", 99, admin = true)
      val base    = query[Commission] { c => select(c).where(c.status === CommissionStatus.Open) }
      for (identity, name) <- Seq(asUser -> "price", asUser -> "note", asAdmin -> "note", asUser -> "buyer", asUser -> "colour") do
        sortKey[Commission](resolver, policy, identity, name) match
          case Right(path) =>
            print(s"${identity.name} sorts by $name: ")
            show(base.orderBy(path, ascending = true))
          case Left(why) => println(s"${identity.name} sorts by $name: rejected, $why")
    }
