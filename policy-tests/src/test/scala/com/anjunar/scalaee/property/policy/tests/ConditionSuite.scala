package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import scala.util.Random

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.PropertyResolver

/** Phase PP3 of docs/policy/ARCHITECTURE.md (18.2) on the JVM and on Node.js: the property of 9.5 on generated worlds,
  * callers and sharings, for the test model's policy, for rules with `!` and for policies with random rules; the
  * simplifications and `strict` on random conditions; the rows of the table of 9.2; the limits of 9.1.
  */
class ConditionSuite extends munit.FunSuite:
  private val resolver = PropertyResolver()
  private val policy   = Policy.build(resolver, Access, TestReferences)(ManagedSections.all*)
  private val negated  = Policy.build(resolver, Access, TestReferences)(NegatedSections.all*)

  private def property(label: String, policies: Seq[Policy[Caller, UUID]], seeds: Range): ConditionWorlds.Tally =
    val tally = ConditionWorlds.Tally()
    for (p, i) <- policies.zipWithIndex; seed <- seeds do
      ConditionWorlds.check(p, resolver, ConditionWorlds.generate(seed), s"$label $i, world $seed", tally)
    assert(tally.disagreements == 0, s"${tally.summary}\n${tally.failures.result().mkString("\n")}")
    tally

  // ---------------------------------------------------------------------------------------------------------------
  // 9.5: the decision on the object beside the interpreter on its row

  test("9.5: the test model's policy: an exact condition holds where the decisions admit, a strict one only there") {
    val t = property("ManagedSections", Seq(policy), 1 to 30)
    assert(t.exact > 0 && t.strict > 0 && t.rows > 30000, t.summary)
  }

  test("9.5: the same for rules with ! over caller rules, owner and tests (F15)") {
    val t = property("NegatedSections", Seq(negated), 1 to 30)
    assert(t.strict > 0, t.summary)
  }

  test("9.5: the same for 40 policies with random rules, every kind of leaf, &&, || and !, each on 3 worlds") {
    val policies = (1 to 40).map(s => Policy.build(resolver, Access, TestReferences)(RandomSections.sections(s)*))
    val t        = property("random rules", policies, 1 to 3)
    assert(t.exact > 0 && t.strict > 0, t.summary)
  }

  test("9.5: the generated worlds hold rows whose owner path yields no value, and the callers one without a principal (F16, F21)") {
    val worlds = (1 to 30).map(ConditionWorlds.generate)
    assert(worlds.exists(_.users.exists(_.id.get == null)), "a user without an id")
    assert(worlds.exists(_.posts.exists(p => p.author.get != null && !p.author.get.isLoaded)), "an unloaded reference")
    assert(worlds.exists(_.posts.exists(_.author.get == null)), "a post without an author")
    assert(worlds.exists(_.commissions.exists(_.buyer.get == null)), "a commission without a buyer")
    assert(worlds.exists(_.gifts.exists(_.giver.get.isEmpty)), "a gift without a giver")
    assert(worlds.exists(_.users.exists(_.isInstanceOf[Admin])) && worlds.exists(_.posts.exists(_.isInstanceOf[GhostPost])),
      "objects of described subtypes")
    assert(ConditionWorlds.callers.exists(_.user.isEmpty))
  }

  // ---------------------------------------------------------------------------------------------------------------
  // 9.2: the algebra on random conditions; every simplification against the meaning of the unsimplified tree

  private val ownerPath = PropertyPath[User](_.id)
  private val atoms: Vector[Condition[User]] = Vector(
    Condition.OwnerIs(ownerPath, annId), Condition.OwnerIs(ownerPath, bobId), Condition.Shared(ownerPath, Profile.nickName, Some(annId)))
  private val leaves: Vector[Condition[User]] =
    atoms ++ Vector(Condition.Always(), Condition.Never(), Condition.Opaque("a"), Condition.Opaque("b"))

  /** The meaning of a condition with the atoms and the opaque parts given: the definition of 9.2, node by node. */
  private def meaning(c: Condition[User], atom: Int, opaque: Int): Boolean = c match
    case Condition.Always()   => true
    case Condition.Never()    => false
    case Condition.And(ps)    => ps.forall(meaning(_, atom, opaque))
    case Condition.Or(ps)     => ps.exists(meaning(_, atom, opaque))
    case Condition.Not(p)     => !meaning(p, atom, opaque)
    case Condition.Opaque(r)  => (opaque & (if r == "a" then 1 else 2)) != 0
    case leaf                 => (atom & (1 << atoms.indexOf(leaf))) != 0

  /** A random tree twice: built with the constructors, nothing simplified; and with `&&`, `||` and `!`, simplified. */
  private def tree(rnd: Random, depth: Int): (Condition[User], Condition[User]) =
    if depth == 0 || rnd.nextInt(4) == 0 then { val l = leaves(rnd.nextInt(leaves.size)); (l, l) }
    else
      rnd.nextInt(5) match
        case 0 | 1 =>
          val parts = Seq.fill(1 + rnd.nextInt(3))(tree(rnd, depth - 1))
          (Condition.And(parts.map(_._1)), if rnd.nextBoolean() then parts.map(_._2).reduce(_ && _) else Condition.and(parts.map(_._2)))
        case 2 | 3 =>
          val parts = Seq.fill(1 + rnd.nextInt(3))(tree(rnd, depth - 1))
          (Condition.Or(parts.map(_._1)), if rnd.nextBoolean() then parts.map(_._2).reduce(_ || _) else Condition.or(parts.map(_._2)))
        case _ =>
          val (raw, simple) = tree(rnd, depth - 1)
          (Condition.Not(raw), !simple)

  private def opaqueIn(c: Condition[User]): Boolean = c match
    case Condition.Opaque(_)  => true
    case Condition.And(ps)    => ps.exists(opaqueIn)
    case Condition.Or(ps)     => ps.exists(opaqueIn)
    case Condition.Not(p)     => opaqueIn(p)
    case _                    => false

  test("9.2: on 5,000 random conditions, the simplified one means the unsimplified one, on every row and every answer of its opaque parts") {
    val rnd = Random(7)
    for i <- 1 to 5000 do
      val (raw, simple) = tree(rnd, 5)
      for atom <- 0 until 8; opaque <- 0 until 4 do
        assertEquals(meaning(simple, atom, opaque), meaning(raw, atom, opaque),
          s"case $i, atoms $atom, opaque $opaque: ${raw.render(nameOf)} simplified to ${simple.render(nameOf)}")
      assertEquals(simple.isExact, !opaqueIn(simple), simple.render(nameOf))
  }

  test("9.2, F15: strict is exact and admits no row the condition may refuse, for every answer of its opaque parts") {
    val rnd   = Random(11)
    var below = Map(0 -> 0, 1 -> 0, 2 -> 0) // opaque parts seen below no, one and two Nots
    def count(c: Condition[User], nots: Int): Unit = c match
      case Condition.Opaque(_) => below = below.updated(nots min 2, below(nots min 2) + 1)
      case Condition.Not(p)    => count(p, nots + 1)
      case Condition.And(ps)   => ps.foreach(count(_, nots))
      case Condition.Or(ps)    => ps.foreach(count(_, nots))
      case _                   =>
    for i <- 1 to 5000 do
      val (raw, simple) = tree(rnd, 5)
      count(raw, 0)
      for c <- Seq(raw, simple) do
        val strict = c.strict
        assert(strict.isExact, s"case $i: ${strict.render(nameOf)}")
        for atom <- 0 until 8 if meaning(strict, atom, 0) do
          for opaque <- 0 until 4 do
            assert(meaning(c, atom, opaque), s"case $i, atoms $atom, opaque $opaque: ${c.render(nameOf)}, strict ${strict.render(nameOf)}")
        if c.isExact then
          for atom <- 0 until 8 do assertEquals(meaning(strict, atom, 0), meaning(c, atom, 0))
    assert(below.values.forall(_ > 100), s"opaque parts below 0, 1 and 2 Nots: $below")
  }

  // ---------------------------------------------------------------------------------------------------------------
  // The table of 9.2 and the limits of 9.1, row by row

  private def cond[E](c: Caller, path: PropertyPath[E, ?], mode: Mode = Mode.Read, p: Policy[Caller, UUID] = policy): String =
    p.session(c).condition(path, mode).render(nameOf)

  test("9.2: everyone, nobody and the caller rules are answered by the session") {
    assertEquals(cond(anonymous, PropertyPath[Post](_.title)), "always")
    assertEquals(cond(asAdmin, PropertyPath[User](_.emails), Mode.Write), "never")
    assertEquals(cond(asAnn, PropertyPath[User](_.roles)), "never")
    assertEquals(cond(asAdmin, PropertyPath[User](_.roles)), "always")
    assertEquals(cond(asAdmin, PropertyPath[Rulebook](_.operatorReadOnlyRule)), "never")
    assertEquals(cond(asOperator, PropertyPath[Rulebook](_.operatorReadOnlyRule)), "always")
  }

  test("9.2: owner is OwnerIs with the caller's principal; never for an anonymous caller and where no type has an owner") {
    assertEquals(cond(asAnn, PropertyPath[Note](_.text)), "owner(Note.authorId) = ann")
    assertEquals(cond(anonymous, PropertyPath[Note](_.text)), "never")
    assertEquals(cond(asAnn, PropertyPath[UserInfo](_.id)), "never")
    assertEquals(cond(asAnn, PropertyPath[Post](_.title), Mode.Write), "owner(Post.author.get.id) = ann")
  }

  test("9.2: whileNew is never on a stored row") {
    assertEquals(cond(asAdmin, PropertyPath[Commission](_.buyer), Mode.Write), "never")
  }

  test("9.2: managed is OwnerIs or Shared for a principal, Shared without a viewer for anonymous where public, else never") {
    assertEquals(cond(asAnn, PropertyPath[User](_.nickName)), "owner(User.id) = ann || shared(User.id, nickName, public, ann)")
    assertEquals(cond(anonymous, PropertyPath[User](_.nickName)), "shared(User.id, nickName, public, anonymous)")
    assertEquals(cond(anonymous, PropertyPath[User](_.info.get.firstName)), "never")
    assertEquals(cond(asAnn, PropertyPath[UserInfo](_.firstName)), "never")
    assertEquals(cond(asBob, PropertyPath[AuthorSummary](_.nickName)),
      "owner(AuthorSummary.authorId) = bob || shared(AuthorSummary.authorId, nickName, public, bob)")
  }

  test("9.2: test and asks are opaque; &&, || and ! are simplified") {
    assertEquals(cond(asAnn, PropertyPath[MailTemplate](_.subject)), "opaque(stored)")
    assertEquals(cond(asAnn, PropertyPath[Diary](_.title)), "owner(Diary.writerId) = ann || opaque(asks(friends))")
    assertEquals(cond(asAnn, PropertyPath[Audio](_.name), Mode.Write), "never")
    assertEquals(cond(asAdmin, PropertyPath[Audio](_.name), Mode.Write), "opaque(library)")
    assertEquals(cond(asAdmin, PropertyPath[Commission](_.price)), "always")
    assertEquals(cond(asAnn, PropertyPath[Note](_.text), p = negated), "!(owner(Note.authorId) = ann)")
    assertEquals(cond(asAdmin, PropertyPath[Note](_.text), p = negated), "never")
    assertEquals(cond(asAnn, PropertyPath[MailTemplate](_.builtIn), Mode.Write, negated), "opaque(stored)")
  }

  test("9.1: the conjunction along the path, the owner after the path to the nearest type with one, no rule for a dereference") {
    assertEquals(cond(asAnn, PropertyPath[User](_.manager.get.info.get.firstName)),
      "owner(User.manager.id) = ann || shared(User.manager.id, firstName, ann)")
    assertEquals(cond(asAnn, PropertyPath[Team](_.leader.get.get.info.get.firstName)),
      "owner(Team.leader.get.id) = ann || shared(Team.leader.get.id, firstName, ann)")
    assertEquals(cond(asAnn, PropertyPath[Gift](_.giver.get.get.nickName)),
      "owner(Gift.giver.id) = ann || shared(Gift.giver.id, nickName, public, ann)")
    assertEquals(cond(asAnn, PropertyPath[Commission](_.buyer.get.nickName)),
      "owner(Commission.buyer.id) = ann && (owner(Commission.buyer.id) = ann || shared(Commission.buyer.id, nickName, public, ann))")
    assertEquals(cond(asAnn, PropertyPath[User](_.emails.each.value)), "owner(User.id) = ann")
    assertEquals(cond(asAnn, PropertyPath[Commission](_.answers.each.text)), "owner(Commission.buyer.id) = ann")
  }

  test("9.1: the two limits give an opaque condition: the owner beyond a collection, another rule in a described subtype") {
    val beyond = policy.session(asAnn).condition(PropertyPath[Team](_.members.each.nickName))
    assert(!beyond.isExact && beyond.render.contains("beyond Team.members"), beyond.render)
    assertEquals(beyond.strict, Condition.Never[Team]())
    assertEquals(cond(asAnn, PropertyPath[Team](_.members.each.id)), "always")
    for p <- Seq(PropertyPath[AbstractEntity](_.id), PropertyPath[AbstractEntity](_.version)) do
      val c = policy.session(asAnn).condition(p)
      assert(!c.isExact && c.render.contains("a described subtype has another rule"), c.render)
    // subtypes that inherit their rules (Admin, GhostPost) change nothing
    assertEquals(cond(asAnn, PropertyPath[User](_.image)), "owner(User.id) = ann || shared(User.id, image, public, ann)")
    assertEquals(cond(asAnn, PropertyPath[Post](_.title)), "always")
  }

  test("9.1: a class without rules gives never; Mode.Input is refused; holds refuses an opaque condition") {
    assertEquals(cond(asAnn, PropertyPath[Box[User]](_.content)), "never")
    intercept[IllegalArgumentException](policy.session(asAnn).condition(PropertyPath[User](_.nickName), Mode.Input))
    val opaque = policy.session(asAnn).condition(PropertyPath[MailTemplate](_.subject))
    intercept[IllegalArgumentException](policy.holds(opaque, MailTemplate(), _ => None))
    assertEquals(policy.holds(opaque.strict, MailTemplate(), _ => None), false)
  }

  test("9.5: the interpreter reads owner paths as the decisions do: Option, a loaded reference, none through an unloaded one (F16)") {
    val (ann, _, _) = graph()
    val c       = policy.session(asAnn).condition(PropertyPath[Post](_.title), Mode.Write)
    val loaded  = Post(); loaded.author.set(Ref.to(annId, ann))
    val unloaded = Post(); unloaded.author.set(Ref.unloaded[User](annId))
    assert(policy.holds(c, loaded, _ => None))
    assert(!policy.holds(c, unloaded, _ => None))
    assert(!policy.holds(c, Post(), _ => None))
    val gift = Gift(); gift.giver.set(Some(ann))
    assert(policy.holds(policy.session(asAnn).condition(PropertyPath[Gift](_.note)), gift, _ => None))
    assert(!policy.holds(policy.session(asAnn).condition(PropertyPath[Gift](_.note)), Gift(), _ => None))
  }

  test("5.8: an owner path through the wrapper's own id finds the owner of an unloaded reference, for both evaluations") {
    import Access.*
    val byKey = rules[Post] { p =>
      ownedBy(p.author.get.refId)
      readable(p.author)
      readable(p.title); writable(p.title, owner)
    }
    val keyed    = Policy.build(resolver, Access, TestReferences)(ManagedSections.all.map(s => if s eq Sections.posts then byKey else s)*)
    val unloaded = Post(); unloaded.author.set(Ref.unloaded[User](annId))
    val title    = resolver.resolve[Post].property("title").get
    val c        = keyed.session(asAnn).condition(PropertyPath[Post](_.title), Mode.Write)
    assertEquals(c.render(nameOf), "owner(Post.author.refId) = ann")
    assert(keyed.session(asAnn).on(unloaded).mayWrite(title))
    assert(keyed.holds(c, unloaded, _ => None))
    // through the target, as Sections.posts writes it, neither evaluation finds the owner of an unloaded reference
    assert(!policy.session(asAnn).on(unloaded).mayWrite(title))
    assert(!policy.holds(policy.session(asAnn).condition(PropertyPath[Post](_.title), Mode.Write), unloaded, _ => None))
  }
