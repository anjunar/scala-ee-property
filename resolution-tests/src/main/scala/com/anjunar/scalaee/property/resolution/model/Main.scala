package com.anjunar.scalaee.property.resolution.model

import com.anjunar.scalaee.property.{BoundPropertyException, ListProperty, Property, Subscription}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection}

/** The resolution engine's conformance program (docs/ARCHITECTURE.md 12.3, 12.4, 22.2; phase 3). It prints one section
  * per scenario (`=== <name>`), which the build compares with `resolution-tests/golden/<name>.log` on the JVM, in a
  * native image built with `--exact-reachability-metadata` and on Node.js. A line starting with `FAIL` is an
  * expectation the program checks itself.
  */
object Main:
  private val pkg = "com.anjunar.scalaee.property.resolution.model."

  private def section(name: String)(body: => Unit): Unit =
    println(s"=== $name")
    try body
    catch case t: Throwable => println(s"FAIL unexpected ${ex(t)}")

  private def expect(label: String, ok: Boolean): Unit = println(s"${if ok then "ok  " else "FAIL"} $label")

  private def attempt(label: String)(body: => Any): Unit =
    try
      val r = body
      println(s"$label -> ${if r == (()) then "done" else String.valueOf(r)}")
    catch case t: Throwable => println(s"$label threw ${ex(t)}")

  /** Platform-neutral: the class names this program expects, with the engine's and the core's own messages. */
  private def ex(t: Throwable): String = t match
    case _: BoundPropertyException        => s"BoundPropertyException: ${t.getMessage}"
    case _: IllegalArgumentException      => s"IllegalArgumentException: ${t.getMessage}"
    case _: UnsupportedOperationException => s"UnsupportedOperationException: ${t.getMessage}"
    case _: IllegalStateException         => s"IllegalStateException: ${t.getMessage}"
    case _                                => s"Throwable ${t.getClass.getName}: ${t.getMessage}" // unexpected: a FAIL line anyway

  private def scalar(m: PropertyModel[Person], n: String) = m.property(n).get.asInstanceOf[LogicalProperty.Scalar[Person]]
  private def plain(m: PropertyModel[Person], n: String)  = m.property(n).get.asInstanceOf[LogicalProperty.Plain[Person]]

  private def described(simpleName: String): ClassDescriptor[Any] =
    Reflection.registry.find(pkg + simpleName).get.asInstanceOf[ClassDescriptor[Any]]

  def main(args: Array[String]): Unit =
    val resolver = PropertyResolver()

    section("resolution-describe-person") {
      println(resolver.resolve[Person].describe)
    }

    section("resolution-describe-others") {
      for n <- Seq("Address", "Audited", "Box", "IntBox") do println(resolver.resolve(described(n)).describe)
    }

    section("resolution-annotations") {
      val m = resolver.resolve[Person]
      for n <- Seq("name", "modifiedBy", "age") do
        val p    = m.property(n).get
        val anns = p.annotations.map(a => a.annotationType.value.split('/').last.stripSuffix("#") + "@" + a.site)
        println(s"$n: ${anns.mkString("[", ", ", "]")} typed Label: ${p.member.annotation[Label].map(_.text)}")
    }

    section("resolution-scalar-instances") {
      val m = resolver.resolve[Person]
      val p = Person()
      val name = scalar(m, "name")
      expect("name: instance is the person's own property", name.instance(p) eq p.name)
      val sub: Subscription = p.name.onChange((o, n) => println(s"  listener on person.name: '$o' -> '$n'"))
      name.set(p, "Ann")
      println(s"person.name.get after the logical set: ${p.name.get}")
      sub.close()
      val nick = scalar(m, "nick")
      expect("nick (a var): writable through the holder", nick.writable(p).exists(_ eq p.nick))
      val before = p.nick
      nick.set(p, "annie")
      expect("nick: the var still holds the same holder after the logical set", p.nick eq before)
      println(s"person.nick.get: ${p.nick.get}")
      val revision = scalar(m, "revision")
      println(s"revision (read-only declared, writable instance): writable(p) = ${revision.writable(p)}, get = ${revision.get(p)}")
      attempt("revision.set(p, 1)")(revision.set(p, 1))
      val total  = scalar(m, "total")
      val totals = total.instance(p).onChange((o, n) => println(s"  listener on total: $o -> $n"))
      p.increment()
      println(s"total after person.increment(): ${total.get(p)}")
      totals.close()
      val label = scalar(m, "label")
      println(s"label (def): stable = ${label.isStable}, two reads give the same holder: ${label.instance(p) eq label.instance(p)}, get = ${label.get(p)}")
      val shout = scalar(m, "shout")
      println(s"shout (lazy val): stable = ${shout.isStable}, two reads give the same holder: ${shout.instance(p) eq shout.instance(p)}, get = ${shout.get(p)}")
      println(s"fullName: ${scalar(m, "fullName").get(p)}")
      val nested = scalar(m, "nested")
      println(s"nested (a holder of a holder): value type ${nested.valueType.show}, value is the inner holder: ${nested.get(p).asInstanceOf[AnyRef] eq p.nested.get}")
      val alias = scalar(m, "alias")
      val binding = p.alias.bind(p.name)
      println(s"alias bound to name: isBound = ${alias.isBound(p)}, get = ${alias.get(p)}")
      attempt("alias.set(p, \"x\") while bound")(alias.set(p, "x"))
      binding.close()
      println(s"alias after closing the binding: isBound = ${alias.isBound(p)}")
      println(s"revision.isBound (read-only): ${revision.isBound(p)}")
    }

    section("resolution-collection-instances") {
      val m = resolver.resolve[Person]
      val p = Person()
      val addresses = m.property("addresses").get.asInstanceOf[LogicalProperty.ListOf[Person]]
      expect("addresses: instance is the person's own list", addresses.instance(p) eq p.addresses)
      val sub = p.addresses.onChange(c => println(s"  listener on person.addresses: ${c.steps.size} step(s), size ${p.addresses.size}"))
      addresses.writable(p).get.add(Address())
      sub.close()
      val tags = m.property("tags").get.asInstanceOf[LogicalProperty.ListOf[Person]]
      println(s"tags (read-only list): writable = ${tags.isWritable}, writable(p) = ${tags.writable(p)}, size = ${tags.instance(p).size}")
      val roles = m.property("roles").get.asInstanceOf[LogicalProperty.SetOf[Person]]
      roles.writable(p).get.add(Role.Admin)
      println(s"roles: element type ${roles.elementType.show}, person.roles contains Admin: ${p.roles.contains(Role.Admin)}")
      val scores = m.property("scores").get.asInstanceOf[LogicalProperty.MapOf[Person]]
      scores.writable(p).get.put("a", 1)
      println(s"scores: ${scores.keyType.show} -> ${scores.valueType.show}, person.scores.get(\"a\") = ${p.scores.get("a")}")
    }

    section("resolution-plain") {
      val m = resolver.resolve[Person]
      val p = Person()
      p.name.set("Ann")
      val pl = plain(m, "plain")
      pl.set(p, 7)
      println(s"plain: set through the member: person.plain = ${p.plain}, get = ${pl.get(p)}")
      val display = plain(m, "display")
      println(s"display: get = ${display.get(p)}")
      attempt("display.set(p, \"x\")")(display.set(p, "x"))
      val optional = plain(m, "optional")
      println(s"optional (contains a holder): a plain value: ${optional.get(p).isInstanceOf[Option[?]]}")
    }

    section("resolution-set-checks") {
      val m = resolver.resolve[Person]
      val p = Person()
      val age  = scalar(m, "age")
      val name = scalar(m, "name")
      val home = scalar(m, "home")
      val maybe = scalar(m, "maybe")
      attempt("age.set(p, 41)")(age.set(p, 41))
      println(s"person.age.get: ${p.age.get}")
      attempt("age.set(p, \"x\")")(age.set(p, "x"))
      attempt("age.set(p, null)")(age.set(p, null))
      attempt("age.set(p, 41L)")(age.set(p, 41L))
      attempt("age.set(p, 2.5)")(age.set(p, 2.5))
      println(s"person.age.get: ${p.age.get}")
      attempt("name.set(p, 5)")(name.set(p, 5))
      attempt("name.set(p, null)")(name.set(p, null))
      println(s"person.name.get: ${p.name.get}")
      attempt("home.set(p, \"x\")")(home.set(p, "x"))
      val a = Address()
      attempt("home.set(p, Address())")(home.set(p, a))
      expect("home holds the new address", p.home.get eq a)
      attempt("maybe.set(p, Some(\"x\"))")(maybe.set(p, Some("x")))
      // Option is not a described class: set cannot check it, the consumer must (12.4, RR-P2).
      attempt("maybe.set(p, 5) (unchecked)")(maybe.set(p, 5))
      p.maybe.set(None)
      val boxModel = resolver.resolve(described("IntBox"))
      val box      = IntBox()
      val value    = boxModel.property("value").get.asInstanceOf[LogicalProperty.Scalar[Any]]
      attempt("intBox.value.set(box, \"x\")")(value.set(box, "x"))
      attempt("intBox.value.set(box, 3)")(value.set(box, 3))
      println(s"box.value.get: ${box.value.get}")
    }

    section("resolution-cache") {
      val m = resolver.resolve[Person]
      expect("the same model on every call", resolver.resolve[Person] eq m)
      expect("the same model through the descriptor", resolver.resolve(Reflection.of[Person]) eq m)
      val other = PropertyResolver().resolve[Person]
      expect("another resolver: another, equal model", (other ne m) && other.describe == m.describe)
      println(s"property(\"nope\"): ${m.property("nope")}")
      println(s"model: $m, ${m.properties.size} members")
    }

    // ---- the cases of the phase 3 review (F1 to F12; docs/phase3/report.md, section 10) ------------------------------

    section("resolution-describe-edges") {
      println(resolver.resolve[Edges].describe)
    }

    section("resolution-edges") {
      val m = resolver.resolve[Edges]
      val e = Edges()
      def sc(n: String) = m.property(n).get.asInstanceOf[LogicalProperty.Scalar[Edges]]
      // F1: a type annotation is looked through (Type.Annotated from Reflection's snapshot of 2026-12-04 on; A-P7).
      println(s"annotated: ${m.property("annotated").get.kindName}; innerAnnotated: ${sc("innerAnnotated").valueCheck}")
      // F2: a value class admits no null.
      val length = sc("length")
      attempt("length.set(e, null)")(length.set(e, null))
      attempt("length.set(e, 2.0) (the underlying Double)")(length.set(e, 2.0))
      attempt("length.set(e, Meter(2.0))")(length.set(e, Meter(2.0)))
      expect("e.length holds Meter(2.0)", e.length.get.value == 2.0)
      val role = sc("role")
      attempt("role.set(e, Role.Admin)")(role.set(e, Role.Admin))
      attempt("role.set(e, \"Admin\")")(role.set(e, "Admin"))
      // F3, Q-P42: a wildcard argument admits no write.
      val wild = sc("wild")
      println(s"wild: writable = ${wild.isWritable}, writable(e) = ${wild.writable(e)}")
      attempt("wild.set(e, \"x\")")(wild.set(e, "x"))
      println(s"e.wild.get: ${e.wild.get}")
      // F5: Java boxes and holders as values are checked.
      val boxed = sc("boxed")
      attempt("boxed.set(e, \"x\")")(boxed.set(e, "x"))
      attempt("boxed.set(e, null)")(boxed.set(e, null))
      attempt("boxed.set(e, 2)")(boxed.set(e, 2))
      println(s"e.boxed.get: ${e.boxed.get}")
      val holderValue = sc("holderValue")
      attempt("holderValue.set(e, Property(1))")(holderValue.set(e, Property(1)))
      val list = ListProperty(2, 3)
      attempt("holderValue.set(e, ListProperty(2, 3))")(holderValue.set(e, list))
      expect("e.holderValue holds the new list", e.holderValue.get eq list)
      // F6, Q-P44: a var's holder can be replaced by the application; listeners stay on the holder they were added to.
      val swap = sc("swap")
      println(s"swap: stable = ${swap.isStable}, replaceable (member writable) = ${swap.member.isWritable}")
      val sub = swap.instance(e).onChange((o, n) => println(s"  listener on the first holder: $o -> $n"))
      swap.set(e, "b")
      e.swap = Property("c")
      swap.set(e, "d")
      println(s"after the application replaced the holder: e.swap.get = ${e.swap.get}; the listener heard nothing of it")
      sub.close()
      // 12.4: a member that holds null.
      val empty = sc("empty")
      attempt("empty.get(e)")(empty.get(e))
      attempt("empty.set(e, \"x\")")(empty.set(e, "x"))
      attempt("empty.isBound(e)")(empty.isBound(e))
      // F12: set reports an argument of the wrong class, the value or the target, as IllegalArgumentException.
      val count = m.property("count").get.asInstanceOf[LogicalProperty.Plain[Any]]
      attempt("count.set(e, \"x\") (plain, a value of the wrong class)")(count.set(e, "x"))
      attempt("count.set(Person(), 1) (plain, a target of the wrong class)")(count.set(Person(), 1))
      attempt("name.set(Person(), \"x\") (scalar, a target of the wrong class)")(
        m.property("name").get.asInstanceOf[LogicalProperty.Scalar[Any]].set(Person(), "x"))
      // F8: members flattened from an undescribed trait keep their field-site annotations.
      val flat = m.property("flatName").get
      val anns = flat.annotations.map(a => a.annotationType.value.split('/').last.stripSuffix("#") + "@" + a.site)
      println(s"flatName: inherited ${flat.member.isInherited}, declared in ${flat.member.declaringClass.name}, annotations ${anns.mkString("[", ", ", "]")}")
    }

    section("resolution-applied-types") {
      // F4, Q-P43: an applied token substitutes the class's type parameters.
      val generic = resolver.resolve(described("Box"))
      val applied = resolver.resolve[Box[Int]]
      println(applied.describe)
      println(s"Box's own model: ${generic.property("value").get.describe}")
      expect("Box[Int] has its own model", applied ne generic)
      expect("the same model for Box[Int] on every call", resolver.resolve[Box[Int]] eq applied)
      expect("Box[String] has another model", resolver.resolve[Box[String]] ne applied)
      val value = applied.property("value").get.asInstanceOf[LogicalProperty.Scalar[Box[Int]]]
      val box   = Box(1)
      attempt("Box[Int]: value.set(box, \"x\")")(value.set(box, "x"))
      attempt("Box[Int]: value.set(box, 2)")(value.set(box, 2))
      println(s"box.value.get + 1: ${box.value.get + 1}")
      println(s"model: $applied")
    }

    section("resolution-private-access") {
      // F7, Q-P45: with PrivateAccess the private holder is listed, with its visibility.
      val m = resolver.resolve[Secret]
      println(m.describe)
      for p <- m.properties do println(s"${p.name}: visibility ${p.visibility}")
      val s     = Secret()
      val total = m.property("_total").get.asInstanceOf[LogicalProperty.Scalar[Secret]]
      total.set(s, 5)
      println(s"total after a write to the private holder: ${m.property("total").get.asInstanceOf[LogicalProperty.Scalar[Secret]].get(s)}")
    }

    section("resolution-set-checks-numbers") {
      // F9: the checks are the platform's own (12.4); on Scala.js a number passes every numeric check but Long's whose
      // range holds it.
      println("[per-platform]")
      val m = resolver.resolve[Numbers]
      val n = Numbers()
      val values: Seq[(String, Any)] =
        Seq("1" -> 1, "2.0" -> 2.0, "2.5" -> 2.5, "2.5f" -> 2.5f, "3.toShort" -> 3.toShort, "4.toByte" -> 4.toByte,
          "5L" -> 5L, "'c'" -> 'c')
      for p <- m.properties do
        val s = p.asInstanceOf[LogicalProperty.Scalar[Numbers]]
        val results = values.map { (label, v) =>
          val accepted = try { s.set(n, v); true } catch case _: IllegalArgumentException => false
          s"$label ${if accepted then "accepted" else "rejected"}"
        }
        println(s"${s.name} (checks ${s.valueCheck}): ${results.mkString(", ")}")
    }

    // ---- phase 6a: canonical paths (section 23) ---------------------------------------------------------------------
    PathScenarios.run(resolver)

    // ---- phase 6b: the capture protocol (section 23) ------------------------------------------------------------------
    CaptureScenarios.run(resolver)
