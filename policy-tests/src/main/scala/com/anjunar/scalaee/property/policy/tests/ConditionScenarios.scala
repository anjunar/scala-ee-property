package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.testkit.*
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.Out.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.TypeToken

/** The scenarios of phase PP3 (docs/policy/ARCHITECTURE.md 9, 18.2): the table of 9.2 caller by caller, the conditions of
  * paths and their limits (9.1), the simplifications and `strict`, the reference interpreter beside the decisions, and
  * the conformance kit against the interpreter and against adapters that are wrong on purpose.
  */
object ConditionScenarios:
  private val asCarl = Caller("carl", Some(carlId))

  def run(resolver: PropertyResolver): Unit =
    val policy  = Policy.build(resolver, Access, TestReferences)(ManagedSections.all*)
    val negated = Policy.build(resolver, Access, TestReferences)(NegatedSections.all*)
    def mode(m: Mode): String = if m == Mode.Write then "writing" else "reading"

    /** One row: the condition of `path` for each caller. */
    def row[E](label: String, path: PropertyPath[E, ?], m: Mode = Mode.Read, p: Policy[Caller, UUID] = policy,
               callers: Seq[Caller] = Seq(anonymous, asAnn, asAdmin, asOperator)): Unit =
      println(s"$label: ${path.render} (${mode(m)})")
      callers.foreach(c => println(s"  ${c.name}: ${p.session(c).condition(path, m).render(nameOf)}"))

    section("conditions-table") {
      println("the table of 9.2, one row of the test model's policy for each line of it:")
      row("everyone", PropertyPath[Post](_.title))
      row("nobody", PropertyPath[User](_.emails), Mode.Write)
      row("a caller rule (administrator)", PropertyPath[User](_.roles))
      row("a caller rule (operator)", PropertyPath[Rulebook](_.operatorReadOnlyRule))
      row("owner", PropertyPath[Note](_.text))
      row("owner, where no type on the way has an owner", PropertyPath[UserInfo](_.id))
      row("whileNew", PropertyPath[Commission](_.buyer), Mode.Write)
      row("whileNew || owner", PropertyPath[Post](_.title), Mode.Write)
      row("managed, a public setting", PropertyPath[User](_.nickName))
      row("managed, a setting that is not public", PropertyPath[User](_.info.get.firstName))
      row("managed, where no type on the way has an owner", PropertyPath[UserInfo](_.firstName))
      row("managed on a row class (8.1)", PropertyPath[AuthorSummary](_.nickName))
      row("test", PropertyPath[MailTemplate](_.subject))
      row("asks", PropertyPath[Diary](_.title))
      row("asks, in a write rule", PropertyPath[Diary](_.title), Mode.Write)
      row("&& with a test", PropertyPath[Audio](_.name), Mode.Write)
      row("|| of a caller rule and owner", PropertyPath[Commission](_.price))
      println("! (the sections of NegatedSections):")
      row("!administrator", PropertyPath[Note](_.authorId), p = negated)
      row("!(owner || administrator)", PropertyPath[Note](_.text), p = negated)
      row("!(owner && !long)", PropertyPath[Note](_.text), Mode.Write, p = negated)
      row("!stored", PropertyPath[MailTemplate](_.builtIn), p = negated)
      row("!(!stored)", PropertyPath[MailTemplate](_.builtIn), Mode.Write, p = negated)
      row("administrator || !stored", PropertyPath[MailTemplate](_.subject), p = negated)
      row("!(administrator && !stored)", PropertyPath[MailTemplate](_.subject), Mode.Write, p = negated)
    }

    section("conditions-paths") {
      println("the conjunction along the path; the owner the nearest type's ownedBy, after the path to it (9.1):")
      val two = Seq(anonymous, asAnn)
      row("a holder", PropertyPath[User](_.info.get.lastName), callers = two)
      row("a holder that has an owner of its own", PropertyPath[User](_.manager.get.nickName), callers = two)
      row("two holders", PropertyPath[User](_.manager.get.info.get.firstName), callers = two)
      row("an Option", PropertyPath[Gift](_.giver.get.get.nickName), callers = two)
      row("a reference: no rule for the dereferencing step", PropertyPath[Post](_.author.get.get.nickName), callers = two)
      row("an owner through a reference", PropertyPath[Team](_.name), Mode.Write, callers = two)
      row("a reference and a holder", PropertyPath[Team](_.leader.get.get.info.get.firstName), callers = two)
      row("a holder of a type whose owner is through a holder", PropertyPath[Commission](_.buyer.get.nickName), callers = two)
      row("a collection whose elements inherit the owner", PropertyPath[User](_.emails.each.value), callers = two)
      row("the same, nested", PropertyPath[Commission](_.answers.each.text), callers = two)
      row("a collection without owner rules", PropertyPath[User](_.tags.each.label), callers = two)
      println("the limits of 9.1:")
      row("the owner beyond a collection", PropertyPath[Team](_.members.each.nickName), callers = two)
      row("the same where no rule needs the owner", PropertyPath[Team](_.members.each.id), callers = two)
      row("a described subtype has another rule (UserInfo.id)", PropertyPath[AbstractEntity](_.id), callers = two)
      row("a described subtype hides it (UserInfo.version)", PropertyPath[AbstractEntity](_.version), callers = two)
      row("a subtype that inherits the rules (Admin)", PropertyPath[User](_.image), callers = two)
      row("the same (GhostPost)", PropertyPath[Post](_.title), callers = two)
      row("a class without rules", PropertyPath[Box[User]](_.content), callers = two)
      println("what condition refuses:")
      attempt("  Mode.Input")(policy.session(asAnn).condition(PropertyPath[User](_.nickName), Mode.Input))
      attempt("  a path that does not resolve")(
        policy.session(asAnn).condition(PropertyPath.fromSteps(summon[TypeToken[Note]], PathStep.Member("internal"))))
    }

    section("conditions-strict") {
      val owner = Condition.OwnerIs[User](PropertyPath[User](_.id), annId)
      val other = Condition.OwnerIs[User](PropertyPath[User](_.id), bobId)
      val share = Condition.Shared[User](PropertyPath[User](_.id), Profile.nickName, Some(annId))
      val dark  = Condition.Opaque[User]("stored")
      def show(label: String, c: Condition[User]): Unit = println(s"  $label = ${c.render(nameOf)}")
      println("the simplifications of 9.2:")
      show("always && owner", Condition.Always() && owner)
      show("never && owner", Condition.Never() && owner)
      show("always || owner", Condition.Always() || owner)
      show("never || owner", Condition.Never() || owner)
      show("owner && owner", owner && owner)
      show("owner || shared || owner", owner || share || owner)
      show("(owner && other) && shared", (owner && other) && share)
      show("(owner || other) || shared", (owner || other) || share)
      show("owner && (other || shared)", owner && (other || share))
      show("!(owner || shared)", !(owner || share))
      show("!!owner", !(!owner))
      show("!always", !Condition.Always[User]())
      show("!never", !Condition.Never[User]())
      show("and of nothing", Condition.and[User](Seq.empty))
      show("or of nothing", Condition.or[User](Seq.empty))
      show("owner && never && opaque", owner && Condition.Never() && dark)
      println("strict, by polarity (F15), and isExact:")
      def strict(label: String, c: Condition[User]): Unit =
        println(s"  $label: ${c.render(nameOf)}; exact ${c.isExact}; strict ${c.strict.render(nameOf)}")
      strict("no Not", dark)
      strict("one Not", !dark)
      strict("two Nots, built without simplifying", Condition.Not(Condition.Not(dark)))
      strict("two Nots, simplified", !(!dark))
      strict("owner || opaque", owner || dark)
      strict("owner && opaque", owner && dark)
      strict("!(owner || opaque)", !(owner || dark))
      strict("!(owner && !opaque)", !(owner && !dark))
      strict("!(owner && !(shared || !opaque))", !(owner && !(share || !dark)))
      strict("owner || shared", owner || share)
      println("conditions of NegatedSections and their strict forms:")
      val asked: Seq[(PropertyPath[?, ?], Mode)] = Seq(PropertyPath[Note](_.text) -> Mode.Write,
        PropertyPath[MailTemplate](_.subject) -> Mode.Read, PropertyPath[MailTemplate](_.subject) -> Mode.Write,
        PropertyPath[MailTemplate](_.builtIn) -> Mode.Read)
      for c <- Seq(asAnn, asAdmin); (path, m) <- asked do
        val cond = negated.session(c).condition(path.asInstanceOf[PropertyPath[Any, ?]], m)
        println(s"  ${c.name}, ${path.render} (${mode(m)}): ${cond.render(nameOf)}; strict ${cond.strict.render(nameOf)}")
    }

    section("conditions-interpreter") {
      println("ann's graph of the PP2 scenarios: the decision on the object beside the interpreter on its row")
      val (ann, bob, _) = graph()
      val post = Post(); post.author.set(Ref.to(annId, ann))
      val unloaded = Post(); unloaded.author.set(Ref.unloaded[User](annId))
      val team = Team(); team.leader.set(Ref.to(bobId, bob)); team.members.add(ann); team.members.add(bob)
      val sharings = ManagedScenarios.sharings
      val resolver2 = resolver
      def side[E <: AnyRef](caller: Caller, label: String, root: E, path: PropertyPath[E, ?], m: Mode = Mode.Read): Unit =
        val s = policy.session(caller).using(Access.sharing, MemoryStore(sharings)).onMissing(OnMissing.Load)
        val decided = PathDecisions.along(s, resolver2, TestReferences, root, path, m)
        val c       = s.condition(path, m)
        val holds   = if c.isExact then policy.holds(c, root, sharings.get).toString else s"opaque, strict ${policy.holds(c.strict, root, sharings.get)}"
        val shown   = if decided.isEmpty then "none" else decided.toSeq.sorted.mkString("/")
        println(s"  ${caller.name}, $label ${path.render}: decisions $shown, condition $holds")
      for caller <- Seq(anonymous, asAnn, asBob, asCarl, asAdmin) do
        side(caller, "ann", ann, PropertyPath[User](_.nickName))
        side(caller, "ann", ann, PropertyPath[User](_.info.get.firstName))
        side(caller, "ann", ann, PropertyPath[User](_.info.get.lastName))
        side(caller, "ann", ann, PropertyPath[User](_.info.get.birthDate))
        side(caller, "ann", ann, PropertyPath[User](_.manager.get.address.get.street))
        side(caller, "ann", ann, PropertyPath[User](_.emails.each.value))
        side(caller, "ann's post", post, PropertyPath[Post](_.author.get.get.info.get.lastName))
        side(caller, "a post whose reference is not loaded", unloaded, PropertyPath[Post](_.title), Mode.Write)
        side(caller, "bob's team", team, PropertyPath[Team](_.name), Mode.Write)
        side(caller, "bob's team", team, PropertyPath[Team](_.members.each.nickName))
      println("an owner path that yields no value gives no owner (F16), for the decisions as for the interpreter:")
      side(asAnn, "a post whose reference is not loaded", unloaded, PropertyPath[Post](_.title), Mode.Write)
      side(asAnn, "a post without author", Post(), PropertyPath[Post](_.title), Mode.Write)
      attempt("  holds on an opaque condition")(
        policy.holds(policy.session(asAnn).condition(PropertyPath[MailTemplate](_.subject)), MailTemplate(), sharings.get))
      println("the property of 9.5 on generated worlds (ConditionSuite runs more of them):")
      def property(label: String, policies: Seq[Policy[Caller, UUID]], seeds: Range): Unit =
        val tally = ConditionWorlds.Tally()
        for (p, i) <- policies.zipWithIndex; seed <- seeds do
          ConditionWorlds.check(p, resolver, ConditionWorlds.generate(seed), s"$label $i, world $seed", tally)
        println(s"  $label: ${seeds.size * policies.size} worlds, ${tally.summary}")
        tally.failures.result().take(3).foreach(f => println(s"    $f"))
      property("ManagedSections", Seq(policy), 1 to 4)
      property("NegatedSections", Seq(negated), 1 to 4)
      property("random rules", (1 to 4).map(s => Policy.build(resolver, Access, TestReferences)(RandomSections.sections(s)*)), 1 to 2)
    }

    section("kit") {
      println("the conformance kit (9.5) against the reference interpreter:")
      println(PolicyKit.check(InterpreterAdapter(), 1 to 10).summary())
      println("against an adapter whose translation of Shared ignores a sharing for everyone:")
      println(PolicyKit.check(WrongAdapters.ignoresEveryone, 1 to 10).summary(2))
      println("against an adapter whose store loses a private sharing without principals:")
      println(PolicyKit.check(WrongAdapters.losesEmpty, 1 to 10).summary(2))
      println("against an adapter whose translation of Shared forgets the public settings:")
      println(PolicyKit.check(WrongAdapters.ignoresPublic, 1 to 10).summary(2))
    }

/** Adapters that are wrong on purpose: the kit must find each of them. */
object WrongAdapters:
  /** `Shared` reads a sharing for everyone as one that names nobody. */
  def ignoresEveryone: ConditionAdapter = new Mutated:
    override def hold[E](c: Condition[E], row: E, sharings: SharingKey[UUID] => Option[Sharing[UUID]]): Boolean = c match
      case s: Condition.Shared[E] => policy.holds(s, row, k => sharings(k).map(_.copy(everyone = false)))
      case _                      => super.hold(c, row, sharings)

  /** `Shared` forgets that a public setting without a stored sharing is shared (8.2 row 5). */
  def ignoresPublic: ConditionAdapter = new Mutated:
    override def hold[E](c: Condition[E], row: E, sharings: SharingKey[UUID] => Option[Sharing[UUID]]): Boolean = c match
      case s: Condition.Shared[E] =>
        policy.holds(s, row, k => Some(sharings(k).getOrElse(Sharing(false, Set.empty[UUID]))))
      case _ => super.hold(c, row, sharings)

  /** The store answers nothing for a sharing that is private and names nobody. */
  def losesEmpty: ConditionAdapter = new Mutated:
    override val sharings: FactLoader[SharingKey[UUID], Sharing[UUID]] = new FactLoader[SharingKey[UUID], Sharing[UUID]]:
      def load(questions: Set[SharingKey[UUID]]): Map[SharingKey[UUID], Sharing[UUID]] =
        stored.sharings.filter((k, v) => questions(k) && (v.everyone || v.principals.nonEmpty))

  /** The interpreter's meaning, node by node, with a hook for a wrong node. */
  abstract class Mutated extends ConditionAdapter:
    protected val policy: Policy[KitCaller, UUID] = KitPolicy.build(PropertyResolver())
    protected var stored: KitWorld                = KitWorld.empty
    def store(world: KitWorld): Unit              = stored = world
    def select[E](root: KitRoot[E], condition: Condition[E]): Set[UUID] =
      root.rows(stored).iterator.filter(r => hold(condition, r, stored.sharings.get)).map(root.id).toSet
    def hold[E](c: Condition[E], row: E, sharings: SharingKey[UUID] => Option[Sharing[UUID]]): Boolean = c match
      case Condition.And(ps) => ps.forall(hold(_, row, sharings))
      case Condition.Or(ps)  => ps.exists(hold(_, row, sharings))
      case Condition.Not(p)  => !hold(p, row, sharings)
      case leaf              => policy.holds(leaf, row, sharings)
    val sharings: FactLoader[SharingKey[UUID], Sharing[UUID]] = new FactLoader[SharingKey[UUID], Sharing[UUID]]:
      def load(questions: Set[SharingKey[UUID]]): Map[SharingKey[UUID], Sharing[UUID]] =
        stored.sharings.filter((k, _) => questions(k))
