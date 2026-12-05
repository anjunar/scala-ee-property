// The run of spike E-P51 (the model is in Model.scala).
package user

import paths.*

object Main:
  def main(args: Array[String]): Unit =
    // 1. The selector form: the whole lambda body is one path.
    val selectors: List[PropertyPath[?, ?]] = List(
      PropertyPath[User](_.name),
      PropertyPath[User](_.home.get.street),
      PropertyPath[User](_.addresses.each.city),
      PropertyPath[User](_.roles.each),
      PropertyPath[User](_.scores.eachKey),
      PropertyPath[User](_.scores.eachValue),
      PropertyPath[User](_.manager.get.manager.get.name),
      PropertyPath[User](_.nick),
      PropertyPath[User](_.tags.each),
      PropertyPath[User](_.orders.each.street),
      PropertyPath[Box[Int]](_.value),
      PropertyPath[Box[Address]](_.items.each.street)
    )
    selectors.foreach(p => println(s"selector  ${p.render}   (root found as ${p.via})"))

    // The value types the compiler infers: a holder's logical value, a plain member's own type.
    val name: PropertyPath[User, String]          = PropertyPath[User](_.name)
    val street: PropertyPath[User, String]        = PropertyPath[User](_.home.get.street)
    val city: PropertyPath[User, String]          = PropertyPath[User](_.addresses.each.city)
    val score: PropertyPath[User, Int]            = PropertyPath[User](_.scores.eachValue)
    val nick: PropertyPath[User, String]          = PropertyPath[User](_.nick)
    val boxed: PropertyPath[Box[Int], Int]        = PropertyPath[Box[Int]](_.value)
    val home: PropertyPath[User, Address]         = PropertyPath[User](_.home)
    val composed: PropertyPath[User, String]      = home / PropertyPath[Address](_.street)
    println(s"typed     ${List(name, street, city, score, nick, boxed, composed).map(_.render).mkString(", ")}")
    println(s"equal     composed == street: ${composed == street}; hash equal: ${composed.hashCode == street.hashCode}")

    // 2. The property policy, in the requested syntax.
    val userPolicy = policy[User] { u =>
      readable(u.id)
      writable(u.name)
      writable(u.email)
      readable(u.home.get.street)
      writable(u.addresses.each.city)
      readable(u.nick)
    }
    println(s"policy    ${userPolicy.rules.mkString(", ")}   (roots found as ${userPolicy.rules.map(_.path.asInstanceOf[PropertyPath[?, ?]].via).distinct.mkString(", ")})")

    // 3. The query DSL, in the requested syntax.
    val q = query[User] { u =>
      select(u)
        .where(
          u.name.like("%test") &&
            u.active === true
        )
        .orderBy(u.name.asc)
    }
    println(s"query     ${q.render}   (roots found as ${(q.roots ++ q.order.map(_.p)).map(_.path.via).distinct.mkString(", ")})")

    // 4. A self-join: one canonical path, two contextual uses (the aliases u and m).
    val selfJoin = query2[User, User] { (u, m) =>
      selectBoth(u, m)
        .where(u.manager.get.id.sameAs(m.id) && m.name.like("A%"))
        .orderBy(m.name.asc, u.name.desc)
    }
    println(s"self-join ${selfJoin.render}")
    val (left, right) = selfJoin.where.get match
      case Predicate.And(Predicate.Same(a, b), _) => (a, b)
      case other                                  => sys.error(other.toString)
    println(s"contexts  slot ${left.slot} (${left.alias}): ${left.path.render} and slot ${right.slot} (${right.alias}): ${right.path.render}; canonical paths equal to the selector form: ${right.path == PropertyPath[User](_.id)}")

    // 5. Nothing was constructed, nothing was read, nothing was loaded.
    println(s"effects   entities constructed: ${Effects.constructed}; lazy loads: ${Effects.loads}")

    // 6. Cost: building the query of 3 (the path values included), and the policy of 3 rules (crude, no JMH).
    var sink = 0
    var i    = 0
    val n    = 200000
    var t0   = System.nanoTime()
    while i < n do
      val built = query[User] { u => select(u).where(u.name.like("%test") && u.active === true).orderBy(u.name.asc) }
      sink += built.order.size
      i += 1
    val queryNs = (System.nanoTime() - t0).toDouble / n
    i = 0
    t0 = System.nanoTime()
    while i < n do
      val built = policy[User] { u => readable(u.id); writable(u.name); writable(u.email) }
      sink += built.rules.size
      i += 1
    val policyNs = (System.nanoTime() - t0).toDouble / n
    println(f"cost      query of 3: $queryNs%.0f ns; policy of 3: $policyNs%.0f ns (crude, $n iterations, sink $sink)")
