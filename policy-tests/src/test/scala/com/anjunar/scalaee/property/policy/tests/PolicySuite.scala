package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.internal.DecisionsImpl
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{Reflection, Type, TypeToken}

/** Phase PP1 of docs/policy/ARCHITECTURE.md (18.2, 18.4) on the JVM and on Node.js: the assumptions A-PP1, A-PP5 and
  * A-PP6, every failure of 5.7 with its message, and the security tests that PP1 can show without facts (14.1).
  */
class PolicySuite extends munit.FunSuite:
  import Access.*

  private val resolver = PropertyResolver()
  private val policy   = Policy.build(resolver, Access, TestReferences)(Sections.all*)

  private def model[T](using TypeToken[T]): PropertyModel[T]            = resolver.resolve[T]
  private def prop[T](name: String)(using TypeToken[T]): LogicalProperty[T] = model[T].property(name).get
  private def ownerOf(d: ObjectDecisions): Any                           = d.asInstanceOf[DecisionsImpl].owner

  /** The problems of a build of `sections`, none if it builds. */
  private def problems(sections: TypeRules[Caller, UUID]*): Seq[String] =
    try
      Policy.build(resolver, Access, TestReferences)(sections*)
      Nil
    catch case e: PolicyException => e.problems

  /** Decides every member of a commission, so that a section shows the problem under test only. */
  private inline def decideRest(inline c: Commission)(using Grants): Unit =
    default(read = nobody, write = nobody)
    entityMembers(c)

  /** Every section of the test application except those of `skip`, for a policy that replaces them. */
  private def allBut(skip: TypeRules[Caller, UUID]*): Seq[TypeRules[Caller, UUID]] = Sections.all.filterNot(s => skip.exists(_ eq s))

  // A-PP1, A-PP5, A-PP6 (18.2: first, as tests)

  test("A-PP1: an ownedBy path through holders, an Option, a plain member and a reference builds as written") {
    def path(m: PropertyModel[?]): String = policy.compiled.tableOf(m.descriptor).ownerPath.text
    assertEquals(path(model[Commission]), "Commission.buyer.id")
    assertEquals(path(model[Gift]), "Gift.giver.id")
    assertEquals(path(model[Note]), "Note.authorId")
    assertEquals(path(model[Draft]), "Draft.ownerId")
    assertEquals(path(model[Post]), "Post.author.get.id")
  }

  test("A-PP1: the owner is read from the object; no value on the way means no owner (F16)") {
    val (ann, bob, _) = graph()
    val s             = policy.session(asAdmin)
    val commission    = Commission(); commission.buyer.set(ann)
    assertEquals(ownerOf(s.on(commission)), annId)
    assertEquals(ownerOf(s.on(Commission())), null)
    val gift = Gift(); gift.giver.set(Some(bob))
    assertEquals(ownerOf(s.on(gift)), bobId)
    assertEquals(ownerOf(s.on(Gift())), null)
    assertEquals(ownerOf(s.on(Note(carlId))), carlId)
    assertEquals(ownerOf(s.on(Draft(Some(annId)))), annId)
    assertEquals(ownerOf(s.on(Draft(None))), null)
    val post = Post(); post.author.set(Ref.to(bobId, bob))
    assertEquals(ownerOf(s.on(post)), bobId)
    val unloaded = Post(); unloaded.author.set(Ref.unloaded[User](bobId))
    assertEquals(ownerOf(s.on(unloaded)), null, "an unloaded reference is not loaded to find an owner (5.8)")
    val ghost = GhostPost(); ghost.author.set(Ref.to(annId, ann))
    assertEquals(ownerOf(s.on(ghost)), annId, "a subtype inherits its base type's owner path")
  }

  test("A-PP5: a section for a described trait applies to the classes that implement it") {
    val user  = model[User]
    val stamp = policy.compiled.tableOf(user.descriptor).entry(user.property("stamp").get)
    assertEquals(stamp.read.shown, "everyone (Stamped)")
    assertEquals(stamp.write.shown, "administrator (Stamped)")
    val (ann, _, _) = graph()
    assert(policy.session(asAnn).on(ann).mayRead(user.property("stamp").get))
    assert(!policy.session(asAnn).on(ann).mayWrite(user.property("stamp").get))
    assert(policy.session(asAdmin).on(ann).mayWrite(user.property("stamp").get))
  }

  test("A-PP6: the registry lists the described subtypes, and a subtype without rules fails the build") {
    val user = model[User]
    assertEquals(Reflection.registry.subtypesOf(using new TypeToken[Any](Type.Class(user.descriptor.id))).map(_.name).toList, List("Admin"))
    assertEquals(problems(allBut(Sections.admins)*),
      Seq("Admin.permissions (declared in Admin): Admin has no rules; it inherits those of User for 19 properties"))
  }

  // 5.7: every failure, alone where the rest of its policy is complete

  test("5.7: the test application's policy builds") {
    assertEquals(problems(Sections.all*), Nil)
  }

  test("5.7: a path that does not resolve") {
    def byName(name: String) =
      Grant(GrantKind.Read, PropertyPath.fromSteps(summon[TypeToken[Note]], PathStep.Member(name)), Rule.Everyone)
    assertEquals(problems(TypeRules[Caller, UUID](Access, summon[TypeToken[Note]], List(byName("authorId"), byName("text"), byName("internal")), Nil, Nil)),
      Seq("rules[Note]: readable(Note.internal): the path does not resolve: [scala-ee-property] Note.internal, step 1 (internal): " +
        "Note has no logical property internal (23.3)"))
  }

  test("5.7: a grant of more than one step") {
    assertEquals(problems(rules[Commission] { c => decideRest(c); readable(c.buyer.get.nickName) }),
      Seq("rules[Commission]: readable(Commission.buyer.nickName) names 2 steps; a grant names one property of the section's " +
        "type, and the type of a nested object has rules of its own (5.3)"))
  }

  test("5.7: writable on a property that cannot be written") {
    assertEquals(problems(rules[Note] { n => readable(n.authorId); writable(n.authorId); readable(n.text) }),
      Seq("rules[Note]: writable(Note.authorId): Note.authorId cannot be written: not a property type: the member's own value " +
        "and writability (12.3)"))
  }

  test("5.7: two sections for one type, also for two applications of one generic class") {
    assertEquals(problems(Sections.notes, Sections.notes), Seq("rules[Note]: Note has a section already, rules[Note]; a type has one section (5.3)"))
    assertEquals(problems(rules[Box[User]] { b => readable(b.content) }, rules[Box[Post]] { b => readable(b.content) }),
      Seq("rules[Box[Post]]: Box has a section already, rules[Box[User]]; a type has one section (5.3)"))
  }

  test("5.7: two entries for one property and access; a contradiction is not settled by order") {
    assertEquals(problems(rules[Note] { n => readable(n.authorId); readable(n.text); hidden(n.text) }),
      Seq("rules[Note]: two entries for reading Note.text, readable(Note.text) and hidden(Note.text); a contradiction is not " +
        "settled by order (5.3)"))
  }

  test("5.7: a test of another type") {
    assertEquals(problems(rules[Note] { n => readable(n.authorId); readable(n.text, stored) }),
      Seq("rules[Note]: readable(Note.text): the rule stored is a test of MailTemplate, and Note is not one (5.2)"))
  }

  test("5.7: an owner path through a collection") {
    assertEquals(problems(rules[Commission] { c => decideRest(c); ownedBy(c.answers.each.id) }),
      Seq("rules[Commission]: ownedBy(Commission.answers[*].id) passes through the list property Commission.answers; an owner " +
        "path passes scalar holders, plain members and Option only (5.5)"))
  }

  test("5.7, F11: an ownedBy in a subtype of a type that has one") {
    assertEquals(problems((allBut(Sections.ghostPosts) :+ rules[GhostPost] { g => ownedBy(g.writer.get.id); readable(g.writer) })*),
      Seq("rules[GhostPost]: ownedBy(GhostPost.writer.id): GhostPost is a Post, which has ownedBy(Post.author.get.id) already; " +
        "an object has one owner path (5.7, F11)"))
  }

  test("5.7: a class that Reflection does not describe") {
    assertEquals(problems(rules[Caller] { c => readable(c.name) }),
      Seq("rules[Caller]: Caller is not described by Scala EE Reflection; a class named by a section must be (5.4)"))
  }

  test("5.7, F21: a section written with another vocabulary object") {
    assertEquals(problems(Other.notes),
      Seq("rules[Note] was written with another vocabulary object than the one the policy is built with (F21)"))
  }

  test("5.7: one default and one ownedBy per type") {
    assertEquals(problems(rules[Note] { n =>
        ownedBy(n.authorId); ownedBy(n.authorId); default(read = everyone, write = owner); default(read = nobody)
      }),
      Seq("rules[Note]: 2 defaults; a type has one (5.3)", "rules[Note]: 2 ownedBy; an object has one owner path (5.5)"))
  }

  test("5.7: a property nobody decided, and a default that states one access decides nothing (F5)") {
    val expected = Seq("Note.text (declared in Note): add readable, writable or hidden to rules[Note], or a default")
    assertEquals(problems(rules[Note] { n => ownedBy(n.authorId); readable(n.authorId) }), expected)
    assertEquals(problems(rules[Note] { n => default(write = owner); readable(n.authorId) }), expected)
    assertEquals(problems(rules[Note] { n => default(read = owner, write = owner); readable(n.authorId) }), Nil,
      "a default that states both accesses decides its class's members")
  }

  test("5.7: a default of a subtype does not decide inherited members, and the message says where to decide them") {
    assertEquals(problems((allBut(Sections.entities, Sections.answers) :+ rules[CommissionAnswer] { a =>
        default(read = everyone, write = everyone)
      })*).filter(_.startsWith("CommissionAnswer.")),
      Seq("id", "version", "created", "modified", "links", "tenant").map(p =>
        s"CommissionAnswer.$p (declared in AbstractEntity): add readable, writable or hidden to rules[CommissionAnswer]"))
  }

  test("5.7: all problems of one build are reported together, the message lists them") {
    val e = intercept[PolicyException](Policy.build(resolver, Access, TestReferences)(
      rules[Note] { n => readable(n.authorId); writable(n.authorId) },
      rules[Caller] { c => readable(c.name) }))
    assertEquals(e.problems.size, 3)
    assertEquals(e.getMessage.linesIterator.toList, List(
      "[scala-ee-property-policy] the policy cannot be built: 2 problems, and 1 property is not decided:",
      "  rules[Note]: writable(Note.authorId): Note.authorId cannot be written: not a property type: the member's own value and writability (12.3)",
      "  rules[Caller]: Caller is not described by Scala EE Reflection; a class named by a section must be (5.4)",
      "  1 property is not decided:",
      "    Note.text (declared in Note): add readable, writable or hidden to rules[Note], or a default"))
  }

  // 14.1 and 18.4: security tests without facts

  test("closed: a class without rules, a property without a grant and an object that is not described are refused") {
    val box = Box[User](); box.content.set(None)
    assert(!policy.session(asAdmin).on(box).mayRead(prop[Box[User]]("content")))
    val (ann, _, _) = graph()
    assert(!policy.session(asAnn).on(ann).mayRead(prop[User]("password")), "write-only for the owner: never read")
    val notDescribed = policy.session(asAdmin).on(Caller("x", None))
    assert(!notDescribed.mayRead(prop[User]("nickName")) && !notDescribed.mayWrite(prop[User]("nickName")))
    assert(!policy.session(asAdmin).on(ann).mayRead(prop[Note]("text")), "a property of another class is no entry here")
  }

  test("an anonymous caller reads what is public only, and is not the owner of an object without an owner (F21)") {
    val (ann, _, _) = graph()
    val d           = policy.session(anonymous).on(ann)
    assert(d.mayRead(prop[User]("nickName")))
    assert(!d.mayRead(prop[User]("emails")))
    assert(!d.mayRead(prop[User]("roles")))
    assert(!d.mayWrite(prop[User]("nickName")))
    val nobodys = Draft(None)
    assert(!policy.session(anonymous).on(nobodys).mayRead(prop[Draft]("body")), "null is no principal and no owner")
    assert(!policy.session(asAnn).on(nobodys).mayRead(prop[Draft]("body")))
  }

  test("F10: an existing object placed under a holder that does not hold it gets no owner there") {
    val (ann, bob, _) = graph()
    val addressP      = prop[User]("address")
    val street        = prop[Address]("street")
    val forBob        = policy.session(asBob).on(bob)
    val stolen        = forBob.nested(addressP, ann.address.get, model[Address], State.Existing)
    assertEquals(ownerOf(stolen), null)
    assert(!stolen.mayWrite(street) && !stolen.mayRead(street))
    assert(forBob.nested(addressP, bob.address.get, model[Address], State.Existing).mayWrite(street))
    assertEquals(ownerOf(forBob.nested(addressP, Address(), model[Address], State.New)), bobId, "a new object belongs to its holder's owner")
    assertEquals(ownerOf(forBob.nested(addressP, null, model[Address], State.New)), bobId, "so does one not yet constructed")
    assertEquals(ownerOf(policy.session(asBob).root(bob, model[User], State.New).nested(addressP, bob.address.get, model[Address],
      State.Existing)), null, "a new holder holds nothing yet")
  }

  test("F10: containment in a collection, below and above the linear limit") {
    val (ann, bob, _) = graph()
    val emailsP       = prop[User]("emails")
    val forAnn        = policy.session(asAnn).on(ann)
    assertEquals(ownerOf(forAnn.nested(emailsP, ann.emails(0), model[EMail], State.Existing)), annId)
    assertEquals(ownerOf(forAnn.nested(emailsP, bob.emails(0), model[EMail], State.Existing)), null)
    val many = (1 to 40).map { i => val m = EMail(); m.value.set(s"m$i"); m }
    many.foreach(ann.emails.add)
    val forAnnAgain = policy.session(asAnn).on(ann)
    assertEquals(ownerOf(forAnnAgain.nested(emailsP, many(30), model[EMail], State.Existing)), annId)
    assertEquals(ownerOf(forAnnAgain.nested(emailsP, bob.emails(0), model[EMail], State.Existing)), null)
  }

  test("F17: a test on an object that does not exist yet is no without being called") {
    var calls   = 0
    val counted = Access.test[MailTemplate]("counted")((_, _) => { calls += 1; true })
    val p = Policy.build(resolver, Access, TestReferences)((allBut(Sections.templates) :+
      rules[MailTemplate] { t => readable(t.builtIn); readable(t.subject, counted) })*)
    val subject = prop[MailTemplate]("subject")
    assert(!p.session(asAnn).root(null, model[MailTemplate], State.New).mayRead(subject))
    assertEquals(calls, 0)
    assert(p.session(asAnn).root(MailTemplate(), model[MailTemplate], State.New).mayRead(subject))
    assertEquals(calls, 1)
  }

  test("a caller rule is evaluated once per session, and a function that throws leaves the call (14.1, row 2)") {
    var asked   = 0
    val counted = Access.caller("counted")(_ => { asked += 1; true })
    val failing = Access.caller("failing")(_ => throw IllegalStateException("the application's function failed"))
    val p = Policy.build(resolver, Access, TestReferences)((allBut(Sections.templates) :+
      rules[MailTemplate] { t => readable(t.builtIn, counted); readable(t.subject, counted); writable(t.subject, failing) })*)
    val session = p.session(asAnn)
    (1 to 5).foreach(_ => session.on(MailTemplate()).mayRead(prop[MailTemplate]("subject")))
    session.on(MailTemplate()).mayRead(prop[MailTemplate]("builtIn"))
    assertEquals(asked, 1)
    assert(p.session(asAnn).on(MailTemplate()).mayRead(prop[MailTemplate]("subject")))
    assertEquals(asked, 2, "a second session asks again")
    val e = intercept[IllegalStateException](session.on(MailTemplate()).mayWrite(prop[MailTemplate]("subject")))
    assertEquals(e.getMessage, "the application's function failed")
  }

  test("F1: a property that may be written and not read") {
    val (ann, _, _) = graph()
    val d           = policy.session(asAnn).on(ann)
    assert(d.mayWrite(prop[User]("password")))
    assert(!d.mayRead(prop[User]("password")))
  }

  test("whileNew, the owner and the caller: the application's rule classes admit and refuse (RQ11)") {
    val book = Rulebook(); book.ownerId.set(annId)
    val m    = model[Rulebook]
    def may(caller: Caller, name: String, write: Boolean, state: State = State.Existing): Boolean =
      val d = policy.session(caller).root(book, m, state)
      if write then d.mayWrite(m.property(name).get) else d.mayRead(m.property(name).get)
    // each with a caller it admits and one it refuses
    assert(may(asAdmin, "administratorRule", write = true) && !may(asAnn, "administratorRule", write = true))
    assert(may(asOperator, "operatorSecretRule", write = true) && !may(asAdmin, "operatorSecretRule", write = true))
    assert(!may(asOperator, "operatorSecretRule", write = false), "a secret is not read")
    assert(may(asAnn, "ownerRule", write = true) && !may(asBob, "ownerRule", write = true))
    assert(may(asBob, "ownerRule", write = true, State.New), "whileNew admits everybody on a new object")
    assert(may(asAdmin, "administratorCreateRule", write = true, State.New) && !may(asAdmin, "administratorCreateRule", write = true))
    assert(may(asAnn, "privateOwnerRule", write = false) && !may(asAdmin, "privateOwnerRule", write = false))
    assert(may(asAdmin, "grantReadRule", write = false) && !may(asBob, "grantReadRule", write = false))
    assert(may(anonymous, "defaultRule", write = false) && !may(asAdmin, "defaultRule", write = true))
  }

  test("a decision by a path of one step; other paths are refused") {
    val (ann, _, _) = graph()
    val d           = policy.session(asBob).on(ann)
    assert(d.mayRead(PropertyPath[User](_.nickName)))
    assert(!d.mayWrite(PropertyPath[User](_.nickName)))
    assert(d.mayRead(PropertyPath[AbstractEntity](_.id)), "a path from a base type")
    val deep = intercept[IllegalArgumentException](d.mayRead(PropertyPath[User](_.info.get.firstName)))
    assertEquals(deep.getMessage, "[scala-ee-property-policy] User.info.firstName: a decision by path takes a path of one step")
    val other = intercept[IllegalArgumentException](d.mayRead(PropertyPath[Note](_.text)))
    assertEquals(other.getMessage, "[scala-ee-property-policy] Note.text does not start at User or a base type of it")
  }

  test("explain names the rule, its source and each leaf") {
    val (ann, _, _) = graph()
    val s           = policy.session(asBob)
    assertEquals(s.explain(s.on(ann), prop[User]("nickName")).linesIterator.toList, List(
      "User.nickName, an existing object:",
      "  read: yes, rule everyone",
      "  write: no, rule whileNew || owner (default); whileNew: no (an existing object); owner: no (the caller is not the object's owner)"))
    assertEquals(s.explain(s.on(ann), prop[User]("password")).linesIterator.toList, List(
      "User.password, an existing object:",
      "  read: no, no grant and no default (5.4, step 3)",
      "  write: no, rule owner; owner: no (the caller is not the object's owner)"))
    assertEquals(policy.session(anonymous).explain(policy.session(anonymous).on(Draft(None)), prop[Draft]("body")).linesIterator.toList, List(
      "Draft.body, an existing object:",
      "  read: no, rule owner; owner: no (an anonymous caller)",
      "  write: no, rule whileNew || owner; whileNew: no (an existing object); owner: no (an anonymous caller)"))
  }

  test("F14: decisions are shared only for classes whose rules read neither the object nor its owner") {
    val shared = policy.compiled.tables.filter(_.shareable).map(_.name).sorted.toList
    assertEquals(shared, List("AbstractEntity", "Stamped", "Tag"))
    val s = policy.session(asBob)
    assert(s.on(Tag()) eq s.on(Tag()))
    assert(!(s.on(Tag()) eq s.on(Tag(), State.New)))
    val (ann, bob, _) = graph()
    assert(!(s.on(ann) eq s.on(bob)))
  }

  test("a policy never changes: built twice from the same sections, it describes itself and decides the same") {
    val again = Policy.build(PropertyResolver(), Access, TestReferences)(Sections.all*)
    assertEquals(again.describe, policy.describe)
    val (ann, _, _) = graph()
    for caller <- callers; p <- model[User].properties do
      assertEquals(again.session(caller).on(ann).mayRead(p), policy.session(caller).on(ann).mayRead(p), s"${caller.name} ${p.name}")
      assertEquals(again.session(caller).on(ann).mayWrite(p), policy.session(caller).on(ann).mayWrite(p), s"${caller.name} ${p.name}")
  }

  test("coverage lists the described classes outside the policy") {
    val classes = Seq(model[Box[User]].descriptor, model[User].descriptor, model[Ref[User]].descriptor)
    assertEquals(policy.coverage(classes).map(_.cls.name).toList, List("Box", "Ref"))
  }

  test("5.7: classes without rules below a base type that has them, and what their messages name") {
    val inherited = "inherits those of AbstractEntity for 6 properties"
    assertEquals(problems(allBut(Sections.posts, Sections.ghostPosts)*), Seq(
      s"GhostPost.writer (declared in GhostPost): GhostPost has no rules; it $inherited",
      s"GhostPost.author (declared in Post): neither GhostPost nor Post has rules; GhostPost $inherited",
      s"GhostPost.title (declared in Post): neither GhostPost nor Post has rules; GhostPost $inherited",
      s"Post.author (declared in Post): Post has no rules; it $inherited",
      s"Post.title (declared in Post): Post has no rules; it $inherited"))
  }

  test("5.7, 5.8: a step through a reference wrapper that is not declared fails the build") {
    val e = intercept[PolicyException](Policy.build(resolver, Access)(Sections.all*))
    assertEquals(e.problems, Seq("rules[Post]: ownedBy(Post.author.get.id) reads Ref[User].get, a def, which computes its value; " +
      "an owner path reads stored values only, and the step through a reference wrapper is declared by a ReferenceSupport (5.5, 5.8)",
      "rules[Team]: ownedBy(Team.leader.get.id) reads Ref[User].get, a def, which computes its value; " +
      "an owner path reads stored values only, and the step through a reference wrapper is declared by a ReferenceSupport (5.5, 5.8)"))
  }
