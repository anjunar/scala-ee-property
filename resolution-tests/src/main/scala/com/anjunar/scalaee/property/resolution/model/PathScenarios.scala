package com.anjunar.scalaee.property.resolution.model

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.path.PathStep.{Element, Key, Member}
import com.anjunar.scalaee.property.resolution.{PathResolutionException, PropertyResolver, ResolvedPath}
import com.anjunar.scalaee.property.resolution.model.paths.*
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection, Type, TypeToken}

/** The path scenarios of the conformance program (docs/ARCHITECTURE.md 23.3, 23.4; phase 6a, criteria (1), (2), (4)):
  * one section each, compared with `resolution-tests/golden/<name>.log` on every target, like the others.
  */
object PathScenarios:
  private def section(name: String)(body: => Unit): Unit =
    println(s"=== $name")
    try body
    catch case t: Throwable => println(s"FAIL unexpected ${ex(t)}")

  private def expect(label: String, ok: Boolean): Unit = println(s"${if ok then "ok  " else "FAIL"} $label")

  private def ex(t: Throwable): String = t match
    case _: PathResolutionException =>
      // Reflection's own message after "not described by Reflection" names modules; it is cut, to stay platform-neutral
      val m = t.getMessage
      val i = m.indexOf("by Reflection (")
      s"PathResolutionException: ${if i < 0 then m else m.substring(0, i + "by Reflection".length) + " (...)"}"
    case _                          => s"Throwable ${t.getClass.getName}: ${t.getMessage}"

  private def attempt(label: String)(body: => Any): Unit =
    try println(s"$label -> ${body}")
    catch case t: Throwable => println(s"$label threw ${ex(t)}")

  /** A union without its `Null` member: without explicit nulls Scala treats `T | Null` as `T` for a reference type, and
    * a `TypeToken` sees the simplified type, while Reflection describes the member's type as declared.
    */
  private def withoutNull(t: Type): Type = t match
    case Type.Union(ms) =>
      val rest = ms.filterNot { case Type.Class(sym) => sym.value == "scala/Null#"; case _ => false }
      if rest.size == 1 then rest.head else Type.Union(rest)
    case other => other

  /** `V`, the type the selector computed, against the type the resolver reaches (criterion 2). */
  private def sameType[E, V](resolver: PropertyResolver, label: String, p: PropertyPath[E, V])(using v: TypeToken[V]): Unit =
    val reached = resolver.resolve(p).valueType
    val ok      = v.tpe == reached || v.tpe == withoutNull(reached)
    val note    = if v.tpe != reached && ok then " (equal: Scala without explicit nulls treats T | Null as T)" else ""
    println(s"${if ok then "ok  " else "FAIL"} $label: V ${v.tpe.show}, valueType ${reached.show}$note")

  /** A helper over a bounded type parameter: `V` is `Any`, an upper bound of the value type reached (23.3, Q-P61). */
  private def upperBound[E, V](resolver: PropertyResolver, label: String, p: PropertyPath[E, V])(using v: TypeToken[V]): Unit =
    val reached = resolver.resolve(p).valueType
    val ok      = v.tpe == summon[TypeToken[Any]].tpe && reached != v.tpe
    println(s"${if ok then "ok  " else "FAIL"} $label: V ${v.tpe.show}, an upper bound of valueType ${reached.show}")

  private def described(name: String): ClassDescriptor[Any] =
    Reflection.registry.find("com.anjunar.scalaee.property.resolution.model.paths." + name).get.asInstanceOf[ClassDescriptor[Any]]

  def run(resolver: PropertyResolver): Unit =
    section("paths-resolve") {
      val all: Seq[PropertyPath[?, ?]] = Seq(
        PropertyPath[User](_.name),
        PropertyPath[User](_.name.get),
        PropertyPath[User](_.home.get.street),
        PropertyPath[User](_.home),
        PropertyPath[User](_.manager.get.manager.get.name),
        PropertyPath[User](_.addresses),
        PropertyPath[User](_.addresses.each),
        PropertyPath[User](_.addresses.each.city),
        PropertyPath[User](_.roles.each),
        PropertyPath[User](_.quotas.eachKey),
        PropertyPath[User](_.quotas.eachValue.street),
        PropertyPath[User](_.tags.each),
        PropertyPath[User](_.label),
        PropertyPath[User](_.label.get),
        PropertyPath[User](_.nick),
        PropertyPath[User](_.billing),
        PropertyPath[User](_.billing.get.city),
        PropertyPath[User](_.shipping),
        PropertyPath[User](_.shipping.get.get.street),
        PropertyPath[User](_.legacy.each.city),
        PropertyPath[User](_.codes.each),
        PropertyPath[User](_.byCode.eachKey),
        PropertyPath[User](_.byCode.eachValue.city),
        PropertyPath[User](_.stops.each.get.city),
        PropertyPath[User](_.pp),
        PropertyPath[User](_.pp.get),
        PropertyPath[User](_.maybe),
        PropertyPath[Crate[Address]](_.value.get.city),
        PropertyPath[Crate[Address]](_.items.each.street),
        PropertyPath[Crate[Int]](_.labels.eachValue),
        PathsElsewhere.crateValue[String],
        PropertyPath[Order](_.customer.get.home.get.city),
        PropertyPath[Order](_.lines.each.quantity),
        PathsElsewhere.idPath[Order],
        PropertyPath[Order](_.customer) / PropertyPath[User](_.addresses.each.city),
        PropertyPath.root[User]
      )
      all.foreach(p => println(resolver.resolve(p).describe))
    }

    section("paths-value-types") {
      // For every row of 23.3's table, V (the selector's type) equals the resolved valueType (criterion 2).
      sameType(resolver, "entity, scalar member", PropertyPath[User](_.name))
      sameType(resolver, "scalar with .get", PropertyPath[User](_.name.get))
      sameType(resolver, "scalar of a described class", PropertyPath[User](_.home))
      sameType(resolver, "member after .get", PropertyPath[User](_.home.get.street))
      sameType(resolver, "Long", PropertyPath[User](_.id))
      sameType(resolver, "Boolean", PropertyPath[User](_.active))
      sameType(resolver, "a cycle", PropertyPath[User](_.manager.get.manager))
      sameType(resolver, "def holder", PropertyPath[User](_.label))
      sameType(resolver, "plain member", PropertyPath[User](_.nick))
      sameType(resolver, "Option declared", PropertyPath[User](_.billing))
      sameType(resolver, "member through Option", PropertyPath[User](_.billing.get.city))
      sameType(resolver, "Option in a holder", PropertyPath[User](_.shipping))
      sameType(resolver, "member through a holder's Option", PropertyPath[User](_.shipping.get.get.street))
      sameType(resolver, "list holder", PropertyPath[User](_.addresses))
      sameType(resolver, "list holder, element", PropertyPath[User](_.addresses.each))
      sameType(resolver, "set holder, element", PropertyPath[User](_.roles.each))
      sameType(resolver, "read-only list holder, element", PropertyPath[User](_.tags.each))
      sameType(resolver, "map holder", PropertyPath[User](_.quotas))
      sameType(resolver, "map holder, key", PropertyPath[User](_.quotas.eachKey))
      sameType(resolver, "map holder, value", PropertyPath[User](_.quotas.eachValue))
      sameType(resolver, "closed table: java.util.List", PropertyPath[User](_.legacy))
      sameType(resolver, "closed table: java.util.List, element", PropertyPath[User](_.legacy.each))
      sameType(resolver, "closed table: List, element", PropertyPath[User](_.codes.each))
      sameType(resolver, "closed table: Map, key", PropertyPath[User](_.byCode.eachKey))
      sameType(resolver, "closed table: Map, value", PropertyPath[User](_.byCode.eachValue))
      sameType(resolver, "closed table, then Option", PropertyPath[User](_.stops.each))
      sameType(resolver, "holder held as a value", PropertyPath[User](_.pp))
      sameType(resolver, "holder held as a value, after .get", PropertyPath[User](_.pp.get))
      sameType(resolver, "union", PropertyPath[User](_.maybe))
      sameType(resolver, "outside the closed table", PropertyPath[User](_.buffer))
      sameType(resolver, "generic root, applied", PropertyPath[Crate[Address]](_.value))
      sameType(resolver, "generic root, list of T", PropertyPath[Crate[Address]](_.items.each))
      sameType(resolver, "generic root through a TypeToken in scope", PathsElsewhere.crateValue[String])
      sameType(resolver, "bounded type parameter", PathsElsewhere.idPath[Order])
      sameType(resolver, "inherited member", PropertyPath[Line](_.id))
      sameType(resolver, "the root itself", PropertyPath.root[User])
      // The shapes of the phase 6 review (Q-P61): a wildcard by its upper bound, an override, a bound type member.
      sameType(resolver, "wildcard scalar holder", PropertyPath[Zoo](_.w))
      sameType(resolver, "wildcard scalar holder, member", PropertyPath[Zoo](_.w.get.name))
      sameType(resolver, "wildcard list holder, element", PropertyPath[Zoo](_.ws.each))
      sameType(resolver, "wildcard map holder, value", PropertyPath[Zoo](_.wm.eachValue))
      sameType(resolver, "wildcard Scala list, element", PropertyPath[Zoo](_.sl.each))
      sameType(resolver, "a covariant override with a holder", PropertyPath[Sub](_.title))
      sameType(resolver, "a class type parameter bound by the root", PropertyPath[LongKeyed](_.key))
      sameType(resolver, "a type member bound by the root", PropertyPath[Ticket](_.id))
      upperBound(resolver, "bounded helper, an overridden member", EdgePaths.titlePath[Sub])
      upperBound(resolver, "bounded helper, a class type parameter", EdgePaths.keyPath[LongKeyed])
      upperBound(resolver, "bounded helper, a type member", EdgePaths.idPath[Ticket])
      sameType(resolver, "a private holder of a class with PrivateAccess", Secret.totalPath)
    }

    section("paths-doors") {
      // A framework that walks models: root, then child, elements, keys and values (23.4, doors into paths).
      val user    = resolver.resolve[User]
      val address = resolver.resolve[Address]
      val root    = resolver.resolve(PropertyPath.root[User])
      val walked  = root.child(user.property("addresses").get).elements.child(address.property("city").get)
      println(walked.describe)
      expect("the walked path equals the selector's path", walked.path == PropertyPath[User](_.addresses.each.city))
      expect("its steps equal the cached resolution's steps", walked.steps == resolver.resolve(PropertyPath[User](_.addresses.each.city)).steps)
      expect("child is not cached: another instance on every call", root.child(user.property("name").get) ne root.child(user.property("name").get))
      val quotas = root.child(user.property("quotas").get)
      println(quotas.keys.describe)
      println(quotas.values.child(address.property("street").get).describe)
      val billing = root.child(user.property("billing").get).child(address.property("city").get)
      println(billing.describe)
      val codes = root.child(user.property("byCode").get)
      println(codes.keys.describe)
      println(codes.values.describe)
      attempt("child with a property of another class")(root.child(address.property("city").get).describe)
      attempt("child with a property of another resolver")(root.child(PropertyResolver().resolve[User].property("name").get).describe)
      attempt("elements of a scalar")(root.child(user.property("name").get).elements.describe)
      attempt("keys of a list")(root.child(user.property("addresses").get).keys.describe)
      attempt("elements of a holder held as a value")(root.child(user.property("pp").get).elements.describe)
    }

    section("paths-equality") {
      // Equal paths written in different places are equal and hash equal, and resolve to the same object (criterion 4).
      val here  = PropertyPath[User](_.addresses.each.city)
      val steps = PropertyPath.fromSteps(summon[TypeToken[User]], Member("addresses"), Element, Member("city"))
      expect("written in another file", here == PathsElsewhere.city && here.hashCode == PathsElsewhere.city.hashCode)
      expect("built from steps", here == steps && here.hashCode == steps.hashCode)
      expect("the same resolved path for all three", (resolver.resolve(here) eq resolver.resolve(PathsElsewhere.city)) &&
        (resolver.resolve(steps) eq resolver.resolve(here)))
      expect("a generic helper's path equals the path written here", PathsElsewhere.idPath[Order] == PropertyPath[Order](_.id))
      expect("and hash equal", PathsElsewhere.idPath[Order].hashCode == PropertyPath[Order](_.id).hashCode)
      expect("a TypeToken in scope: equal to the applied root", PathsElsewhere.crateValue[String] == PropertyPath[Crate[String]](_.value))
      val array     = Array[PathStep](Member("name"))
      val fromArray = PropertyPath.fromSteps(summon[TypeToken[User]], array*)
      array(0) = Member("nick")
      expect("fromSteps copies its steps: a later change of the caller's array changes no path", fromArray == PropertyPath[User](_.name))
      expect("Crate[String] and Crate[Int] differ", PathsElsewhere.crateValue[String] != (PathsElsewhere.crateValue[Int]: PropertyPath[?, ?]))
      expect("an inherited member: Order.id and Line.id differ", PropertyPath[Order](_.id) != (PropertyPath[Line](_.id): PropertyPath[?, ?]))
      val composedStreet = PropertyPath[User](_.home) / PropertyPath[Address](_.street)
      expect("composition equals the written path", composedStreet == PropertyPath[User](_.home.get.street))
      val r = resolver.resolve(here)
      expect("a step's logical property is the engine's own object", r.steps(0).property.exists(_ eq resolver.resolve[User].property("addresses").get))
      val other = PropertyResolver().resolve(here)
      expect("another resolver: another, equal resolution", (other ne r) && other.describe == r.describe)
      println(s"render: ${here.render}")
    }

    section("paths-failures") {
      // Each kind of resolution failure of 23.3 names path, step and cause; failures are not cached (23.3, caching).
      val user = summon[TypeToken[User]]
      attempt("a class outside Reflection's scope")(resolver.resolve(PropertyPath[User](_.hidden.get.pin)).describe)
      attempt("a missing property")(resolver.resolve(PropertyPath.fromSteps(user, Member("nope"))).describe)
      attempt("a missing property, deeper")(resolver.resolve(PropertyPath.fromSteps(user, Member("home"), Member("zip"))).describe)
      attempt("a member of a holder held as a value")(resolver.resolve(PropertyPath.fromSteps(user, Member("pp"), Member("value"))).describe)
      attempt("each on a holder held as a value")(resolver.resolve(PropertyPath.fromSteps(user, Member("pp"), Element)).describe)
      attempt("a member of a standard type")(resolver.resolve(PropertyPath.fromSteps(user, Member("name"), Member("length"))).describe)
      attempt("a member of a standard type, after each and an Option")(resolver.resolve(PropertyPath.fromSteps(user, Member("stops"), Element, Member("city"), Member("x"))).describe)
      attempt("each on a collection outside the table")(resolver.resolve(PropertyPath.fromSteps(user, Member("buffer"), Element)).describe)
      attempt("each on a scalar")(resolver.resolve(PropertyPath.fromSteps(user, Member("name"), Element)).describe)
      attempt("eachKey on a list")(resolver.resolve(PropertyPath.fromSteps(user, Member("addresses"), Key)).describe)
      attempt("each on a map property")(resolver.resolve(PropertyPath.fromSteps(user, Member("quotas"), Element)).describe)
      attempt("a member of a union")(resolver.resolve(PropertyPath.fromSteps(user, Member("maybe"), Member("x"))).describe)
      val own = new TypeToken[Any](Type.Class(described("Crate").id))
      attempt("a generic class as the root, without its type arguments")(resolver.resolve(PropertyPath.fromSteps(own, Member("value"), Member("city"))).describe)
      // Roots and steps built by hand are checked before anything is resolved (phase 6 review, F14).
      attempt("a root that is no class with properties")(resolver.resolve(PropertyPath.fromSteps(summon[TypeToken[String]], Member("length"))).describe)
      attempt("a root outside Reflection's scope")(resolver.resolve(PropertyPath.fromSteps(summon[TypeToken[Hidden]], Member("pin"))).describe)
      attempt("a null step")(resolver.resolve(PropertyPath.fromSteps(user, Member("home"), null)).describe)
      val missing = PropertyPath.fromSteps(user, Member("nope"))
      val first   = try { resolver.resolve(missing); None } catch case e: PathResolutionException => Some(e)
      val second  = try { resolver.resolve(missing); None } catch case e: PathResolutionException => Some(e)
      expect("a failure is not cached: it throws again, a new exception", first.isDefined && second.isDefined && (first.get ne second.get))
    }
