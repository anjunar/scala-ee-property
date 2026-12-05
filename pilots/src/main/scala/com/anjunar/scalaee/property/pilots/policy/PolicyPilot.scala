package com.anjunar.scalaee.property.pilots.policy

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.pilots.Sections.*
import com.anjunar.scalaee.property.pilots.model.accounts.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.TypeToken

/** The policy pilot of phase 6c (docs/ARCHITECTURE.md 23.5): three entities, an inherited member, a nested entity with
  * rules of its own, a recursive reference and an owner rule.
  */
object PolicyPilot:
  /** The members every entity inherits, written once for their declaring class. */
  val base: TypeRules = rules[AbstractEntity] { e =>
    readable(e.id)
    readable(e.version)
    readable(e.created, Rule.admin)
  }

  val users: TypeRules = rules[User] { u =>
    ownedBy(u.id)
    readable(u.nickName)
    writable(u.nickName, Rule.owner)
    readable(u.email, Rule.owner)
    writable(u.email, Rule.owner)
    writable(u.password, Rule.owner) // write-only: no read rule, never serialised
    readable(u.info)
    readable(u.manager)
    readable(u.addresses)
    readable(u.roles, Rule.admin)
    readable(u.score)
  }

  /** The nested entity's own rules; its owner is the user it is nested in. */
  val infos: TypeRules = rules[UserInfo] { i =>
    readable(i.firstName)
    readable(i.lastName)
    readable(i.birthDate, Rule.owner)
    writable(i.birthDate, Rule.owner)
  }

  val addresses: TypeRules = rules[Address] { a =>
    readable(a.city)
    readable(a.street, Rule.owner)
  }

  /** A generic helper writes the inherited rules once for each subtype instead (23.3, 23.5). */
  def entityRules[E <: AbstractEntity: TypeToken]: TypeRules = rules[E] { e =>
    readable(e.id)
    readable(e.version)
    readable(e.created, Rule.admin)
  }

  private def address(id: Long, street: String, city: String): Address =
    val a = Address()
    a.id.set(id); a.street.set(street); a.city.set(city)
    a

  private def user(id: Long, nick: String, first: String, last: String, birth: String): User =
    val u = User()
    u.id.set(id); u.version.set(1); u.created.set("2026-01-0" + id)
    u.nickName.set(nick); u.email.set(s"$nick@example.org"); u.password.set("secret")
    u.info.get.id.set(100 + id); u.info.get.firstName.set(first); u.info.get.lastName.set(last); u.info.get.birthDate.set(birth)
    u

  def run(resolver: PropertyResolver): Unit =
    val policy = Policy.build(resolver, base, users, infos, addresses)
    val ann    = user(1, "ann", "Ann", "Lee", "1980-02-03")
    val bob    = user(2, "bob", "Bob", "Kay", "1975-06-07")
    val carl   = user(3, "carl", "Carl", "Ng", "1960-10-11")
    ann.addresses.setAll(Seq(address(11, "Elm St 2", "Shelbyville")))
    ann.roles.add("editor")
    ann.manager.set(bob)
    bob.manager.set(carl)
    val asAnn   = Identity("ann", 1, admin = false)
    val asBob   = Identity("bob", 2, admin = false)
    val asAdmin = Identity("admin", 99, admin = true)

    section("policy-model") {
      println(policy.describe)
      val userModel = resolver.resolve[User]
      val id        = userModel.property("id").get
      println(s"User.id: declared in ${id.member.declaringClass.tpe.show}, rule from ${policy.entry(userModel, "id").get.typeName}")
      println(s"UserInfo.version: rule from ${policy.entry(resolver.resolve[UserInfo], "version").get.typeName}")
      expect("the generic helper's paths for User are the selector's",
        entityRules[User].grants.map(_.path) == PropertyPath.all[User](_.id, _.version, _.created))
      expect("the base rules' paths are AbstractEntity's, unequal to User's",
        base.grants.head.path != PropertyPath[User](_.id) && base.grants.head.path == PropertyPath[AbstractEntity](_.id))
    }

    section("policy-view") {
      // the walk beside the graph: User's rules at ann, bob and carl (the recursive reference), UserInfo's and
      // Address's rules where those types appear, each object's owner the nearest user's id
      for identity <- Seq(asAnn, asBob, asAdmin) do println(s"${identity.name}: ${policy.view(identity, ann)}")
    }

    section("policy-write") {
      attempt("ann sets her email")(policy.write(asAnn, ann, "email", "ann@new.example.org"))
      attempt("bob sets ann's email")(policy.write(asBob, ann, "email", "bob@example.org"))
      attempt("admin sets ann's email")(policy.write(asAdmin, ann, "email", "ann@admin.example.org"))
      attempt("ann sets her id")(policy.write(asAnn, ann, "id", 7L))
      attempt("ann sets her password")(policy.write(asAnn, ann, "password", "s3cret"))
      attempt("ann sets her birth date, nested")(policy.write(asAnn, ann.info.get, "birthDate", "1980-02-04", outer = Some(1L)))
      attempt("bob sets ann's birth date, nested")(policy.write(asBob, ann.info.get, "birthDate", "2000-01-01", outer = Some(1L)))
      println(s"ann's email ${ann.email.get}, password ${ann.password.get}, birth date ${ann.info.get.birthDate.get}")
    }

    section("policy-failures") {
      // every path is resolved when the policy is built: a wrong rule fails at startup, not at the first request
      attempt("writable on a read-only plain member")(Policy.build(resolver, rules[User] { u => writable(u.handle) }))
      attempt("a rule two steps deep")(Policy.build(resolver, rules[User] { u => readable(u.info.get.firstName) }))
      attempt("the same rules twice")(Policy.build(resolver, users, users).describe.linesIterator.size)
    }
