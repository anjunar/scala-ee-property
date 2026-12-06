package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import scala.util.Random

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.testkit.PathDecisions
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.PropertyResolver

/** Rules with `!` (9.2, F15): over a caller rule, over `owner`, over a `test` once and twice. Sections of `Note` and
  * `MailTemplate` in place of PP1's.
  */
object NegatedSections:
  import Access.*

  /** A test on a note (5.2): opaque in a condition. */
  val long: Rule[Caller] = test[Note]("long")((_, n) => n.text.get.length > 4)

  val notes: TypeRules[Caller, UUID] = rules[Note] { n =>
    ownedBy(n.authorId)
    readable(n.authorId, !administrator)
    readable(n.text, !(owner || administrator)); writable(n.text, !(owner && !long))
  }

  val templates: TypeRules[Caller, UUID] = rules[MailTemplate] { t =>
    readable(t.builtIn, !stored); writable(t.builtIn, !(!stored))
    readable(t.subject, administrator || !stored); writable(t.subject, !(administrator && !stored))
  }

  val all: Seq[TypeRules[Caller, UUID]] =
    ManagedSections.all.filterNot(s => (s eq Sections.notes) || (s eq Sections.templates)) ++ Seq(notes, templates)

/** Policies with random rules (9.5): the sections of the entities with a random rule for every read and every write,
  * built from every kind of leaf of 9.2 (`everyone`, `nobody`, `owner`, `whileNew`, the three caller rules,
  * `managed`, a `test` and an `asks`) with `&&`, `||` and `!`. The other sections are `ManagedSections`'.
  */
object RandomSections:
  import Access.*

  /** A test on every entity (5.2). */
  val even: Rule[Caller] = test[AbstractEntity]("even")((_, e) => e.version.get % 2 == 0)

  def rule(rnd: Random, depth: Int): Rule[Caller] =
    if depth == 0 || rnd.nextInt(3) == 0 then leaf(rnd)
    else
      rnd.nextInt(5) match
        case 0 | 1 => rule(rnd, depth - 1) && rule(rnd, depth - 1)
        case 2 | 3 => rule(rnd, depth - 1) || rule(rnd, depth - 1)
        case _     => !rule(rnd, depth - 1)

  private def leaf(rnd: Random): Rule[Caller] = rnd.nextInt(12) match
    case 0      => everyone
    case 1      => nobody
    case 2 | 3  => owner
    case 4      => whileNew
    case 5      => administrator
    case 6      => member
    case 7      => operator
    case 8 | 9  => managed(Profile.all(rnd.nextInt(Profile.all.size)))
    case 10     => even
    case _      => ManagedSections.friendsOnly

  def sections(seed: Int): Seq[TypeRules[Caller, UUID]] =
    val rnd = Random(seed.toLong)
    def r(): Rule[Caller] = rule(rnd, 3)
    val entities = rules[AbstractEntity] { e =>
      readable(e.id, r()); writable(e.id, r())
      readable(e.version, r()); writable(e.version, r())
      readable(e.created); readable(e.modified); readable(e.links)
      hidden(e.tenant)
    }
    val users = rules[User] { u =>
      ownedBy(u.id)
      readable(u.nickName, r()); writable(u.nickName, r())
      readable(u.image, r()); writable(u.image, r())
      readable(u.info, r()); writable(u.info, r())
      readable(u.address, r()); writable(u.address, r())
      readable(u.manager, r()); writable(u.manager, r())
      readable(u.tags, r()); writable(u.tags, r())
      readable(u.emails, r()); writable(u.emails, r())
      writable(u.password, r())
      readable(u.roles, r()); writable(u.roles, r())
      hidden(u.locked)
      readable(u.score)
      readable(u.handle)
    }
    val infos = rules[UserInfo] { i =>
      readable(i.id, r()); writable(i.id, r())
      hidden(i.version); hidden(i.created); hidden(i.modified); hidden(i.links)
      readable(i.firstName, r()); writable(i.firstName, r())
      readable(i.lastName, r()); writable(i.lastName, r())
      readable(i.birthDate, r()); writable(i.birthDate, r())
    }
    val addresses = rules[Address] { a =>
      readable(a.street, r()); writable(a.street, r())
      readable(a.zipCode, r()); writable(a.zipCode, r())
      readable(a.country, r()); writable(a.country, r())
    }
    val emails = rules[EMail] { m => readable(m.value, r()); writable(m.value, r()) }
    val posts = rules[Post] { p =>
      ownedBy(p.author.get.get.id)
      readable(p.author, r()); writable(p.author, r())
      readable(p.title, r()); writable(p.title, r())
    }
    val teams = rules[Team] { t =>
      ownedBy(t.leader.get.get.id)
      readable(t.leader, r()); writable(t.leader, r())
      readable(t.members, r()); writable(t.members, r())
      readable(t.name, r()); writable(t.name, r())
    }
    val commissions = rules[Commission] { c =>
      ownedBy(c.buyer.get.id)
      readable(c.buyer, r()); writable(c.buyer, r())
      readable(c.title, r()); writable(c.title, r())
      readable(c.price, r()); writable(c.price, r())
      readable(c.answers, r()); writable(c.answers, r())
    }
    val answers = rules[CommissionAnswer] { a => readable(a.text, r()); writable(a.text, r()) }
    val gifts = rules[Gift] { g =>
      ownedBy(g.giver.get.get.id)
      readable(g.giver, r()); writable(g.giver, r())
      readable(g.note, r()); writable(g.note, r())
    }
    val tags = rules[Tag] { t => readable(t.label, r()); writable(t.label, r()) }
    val replaced = Seq(Sections.entities, ManagedSections.users, ManagedSections.infos, ManagedSections.addresses,
      Sections.emails, Sections.posts, Sections.teams, Sections.commissions, Sections.answers, Sections.gifts,
      Sections.tags)
    ManagedSections.all.filterNot(s => replaced.exists(_ eq s)) ++
      Seq(entities, users, infos, addresses, emails, posts, teams, commissions, answers, gifts, tags)

/** A generated world of the test model for conditions (9.5): users (some of them `Admin`s, some without an id, so without
  * an owner, F16) with nested objects and managers, posts and teams whose references are loaded, unloaded or missing,
  * commissions, gifts, notes, drafts, diaries, row objects and templates; random sharings, friends and editors.
  */
final case class ConditionWorld(users: Vector[User], posts: Vector[Post], teams: Vector[Team],
                                commissions: Vector[Commission], gifts: Vector[Gift], notes: Vector[Note],
                                drafts: Vector[Draft], diaries: Vector[Diary], summaries: Vector[AuthorSummary],
                                templates: Vector[MailTemplate], sharings: Map[SharingKey[UUID], Sharing[UUID]],
                                friends: Map[UUID, Set[UUID]], editors: Map[UUID, Set[UUID]]):
  /** Every row of the root `AbstractEntity`: users and their infos (a subtype with other rules), posts, teams, commissions,
    * gifts, templates.
    */
  def entities: Vector[AbstractEntity] =
    users ++ users.flatMap(u => Option(u.info.get)) ++ posts ++ teams ++ commissions ++ gifts ++ templates

  /** A session of `caller` with the world's stores; a decision loads what it needs. */
  def session(policy: Policy[Caller, UUID], caller: Caller): PolicySession =
    policy.session(caller).using(Access.sharing, MemoryStore(sharings)).using(Facts.friends, MemoryFacts(friends))
      .using(Facts.editors, MemoryFacts(editors)).onMissing(OnMissing.Load)

/** A path a condition is asked for, from a root type, with the root's rows in a world. */
final case class ConditionPath[E](path: PropertyPath[E, ?], rows: ConditionWorld => Seq[E])

object ConditionWorlds:
  private val people = Vector(annId, bobId, carlId, daveId)

  /** Who asks: nobody, three users, an administrator without and one with rows of his own, an operator. */
  val callers: Seq[Caller] =
    Seq(anonymous, asAnn, asBob, Caller("carl", Some(carlId)), asAdmin, Caller("admin ann", Some(annId), Set("Administrator")),
      asOperator)

  def generate(seed: Int): ConditionWorld =
    val rnd = Random(seed.toLong)
    def one[T](xs: Vector[T]): T     = xs(rnd.nextInt(xs.size))
    def often: Boolean               = rnd.nextInt(5) != 0
    def some(xs: Vector[UUID]): Set[UUID] = xs.filter(_ => rnd.nextInt(3) == 0).toSet
    val users = people.zipWithIndex.map { (id, i) =>
      val u = if rnd.nextInt(5) == 0 then Admin() else User()
      if rnd.nextInt(8) != 0 then u.id.set(id) // a user without an id has no owner (F16)
      u.version.set(rnd.nextInt(3).toLong)
      u.nickName.set(s"nick$i"); u.image.set(s"image$i"); u.password.set("secret"); u.stamp.set(s"stamp$i")
      if often then
        val info = UserInfo()
        info.id.set(uuid(100L + i)); info.version.set(rnd.nextInt(3).toLong)
        info.firstName.set(s"First$i"); info.lastName.set(s"Last$i"); info.birthDate.set(s"19${60 + i}-01-01")
        u.info.set(info)
      if often then
        val address = Address()
        address.street.set(s"Street $i"); address.zipCode.set(s"1000$i"); address.country.set("DE")
        u.address.set(address)
      for k <- 0 until rnd.nextInt(3) do
        val mail = EMail(); mail.value.set(s"u$i.$k@example.org"); u.emails.add(mail)
      if rnd.nextBoolean() then { val t = Tag(); t.label.set(s"tag$i"); u.tags.add(t) }
      if rnd.nextBoolean() then u.roles.add("Member")
      u
    }
    users.foreach(u => if rnd.nextInt(3) == 0 then u.manager.set(one(users)))
    def reference(): Ref[User] | Null = rnd.nextInt(6) match
      case 0 => null
      case 1 => Ref.unloaded[User](one(people)) // an unloaded reference yields no owner (F16)
      case _ => val u = one(users); Ref.to(Option(u.id.get).getOrElse(uuid(60)), u)
    val posts = Vector.tabulate(3 + rnd.nextInt(3)) { i =>
      val p = if rnd.nextInt(4) == 0 then GhostPost() else Post()
      p.id.set(uuid(200L + i)); p.version.set(rnd.nextInt(3).toLong); p.title.set(s"post$i")
      p.author.set(reference())
      p
    }
    val teams = Vector.tabulate(2 + rnd.nextInt(2)) { i =>
      val t = Team()
      t.id.set(uuid(300L + i)); t.version.set(rnd.nextInt(3).toLong); t.name.set(s"team$i")
      t.leader.set(reference())
      users.foreach(u => if rnd.nextBoolean() then t.members.add(u))
      t
    }
    val commissions = Vector.tabulate(2 + rnd.nextInt(2)) { i =>
      val c = Commission()
      c.id.set(uuid(400L + i)); c.version.set(rnd.nextInt(3).toLong); c.title.set(s"commission$i"); c.price.set(10L * i)
      if often then c.buyer.set(one(users))
      for k <- 0 until rnd.nextInt(3) do { val a = CommissionAnswer(); a.text.set(s"answer$k"); c.answers.add(a) }
      c
    }
    val gifts = Vector.tabulate(2) { i =>
      val g = Gift()
      g.id.set(uuid(500L + i)); g.version.set(rnd.nextInt(3).toLong); g.note.set(s"gift$i")
      if often then g.giver.set(Some(one(users)))
      g
    }
    val notes = Vector.tabulate(3) { i =>
      val n = Note(if rnd.nextInt(4) == 0 then uuid(50) else one(people))
      n.text.set(if rnd.nextBoolean() then "short" else "a longer text")
      n
    }
    val drafts    = Vector.tabulate(2)(_ => { val d = Draft(if often then Some(one(people)) else None); d.body.set("body"); d })
    val diaries   = Vector.tabulate(2)(_ => { val d = Diary(one(people)); d.title.set("title"); d.text.set("text"); d })
    val summaries = Vector.tabulate(2)(_ => { val s = AuthorSummary(one(people)); s.nickName.set("nick"); s })
    val templates = Vector.tabulate(2) { i =>
      val t = MailTemplate()
      t.id.set(uuid(600L + i)); t.builtIn.set(rnd.nextBoolean()); t.subject.set(s"subject$i")
      t
    }
    val sharings = for
      owner   <- people
      setting <- Profile.all
      kind = rnd.nextInt(5)
      if kind != 0
    yield SharingKey(owner, setting.name) -> (kind match
      case 1 => Sharing(true, Set.empty[UUID])
      case 2 => Sharing(false, Set.empty[UUID])
      case _ => Sharing(rnd.nextInt(4) == 0, some(people)))
    val friends = people.map(p => p -> some(people)).toMap
    val editors = people.filter(_ => rnd.nextBoolean()).map(p => p -> some(people)).toMap
    ConditionWorld(users, posts, teams, commissions, gifts, notes, drafts, diaries, summaries, templates, sharings.toMap,
      friends, editors)

  /** The paths the property is checked on, each for reading and for writing: holders, `Option`, references, collections
    * whose elements inherit their owner and one whose elements have their own, a type whose subtypes have other rules.
    */
  val paths: Vector[ConditionPath[?]] = Vector(
    ConditionPath(PropertyPath[User](_.id), _.users),
    ConditionPath(PropertyPath[User](_.version), _.users),
    ConditionPath(PropertyPath[User](_.nickName), _.users),
    ConditionPath(PropertyPath[User](_.image), _.users),
    ConditionPath(PropertyPath[User](_.password), _.users),
    ConditionPath(PropertyPath[User](_.roles), _.users),
    ConditionPath(PropertyPath[User](_.stamp), _.users),
    ConditionPath(PropertyPath[User](_.info.get.firstName), _.users),
    ConditionPath(PropertyPath[User](_.info.get.birthDate), _.users),
    ConditionPath(PropertyPath[User](_.info.get.id), _.users),
    ConditionPath(PropertyPath[User](_.address.get.street), _.users),
    ConditionPath(PropertyPath[User](_.manager.get.nickName), _.users),
    ConditionPath(PropertyPath[User](_.manager.get.info.get.lastName), _.users),
    ConditionPath(PropertyPath[User](_.emails.each.value), _.users),
    ConditionPath(PropertyPath[User](_.tags.each.label), _.users),
    ConditionPath(PropertyPath[Post](_.title), _.posts),
    ConditionPath(PropertyPath[Post](_.author.get.get.nickName), _.posts),
    ConditionPath(PropertyPath[Post](_.author.get.get.info.get.firstName), _.posts),
    ConditionPath(PropertyPath[Team](_.name), _.teams),
    ConditionPath(PropertyPath[Team](_.leader.get.get.nickName), _.teams),
    ConditionPath(PropertyPath[Team](_.members.each.nickName), _.teams),
    ConditionPath(PropertyPath[Team](_.members.each.id), _.teams),
    ConditionPath(PropertyPath[Commission](_.title), _.commissions),
    ConditionPath(PropertyPath[Commission](_.price), _.commissions),
    ConditionPath(PropertyPath[Commission](_.buyer.get.nickName), _.commissions),
    ConditionPath(PropertyPath[Commission](_.answers.each.text), _.commissions),
    ConditionPath(PropertyPath[Gift](_.note), _.gifts),
    ConditionPath(PropertyPath[Gift](_.giver.get.get.nickName), _.gifts),
    ConditionPath(PropertyPath[Note](_.authorId), _.notes),
    ConditionPath(PropertyPath[Note](_.text), _.notes),
    ConditionPath(PropertyPath[Draft](_.body), _.drafts),
    ConditionPath(PropertyPath[Diary](_.title), _.diaries),
    ConditionPath(PropertyPath[AuthorSummary](_.nickName), _.summaries),
    ConditionPath(PropertyPath[MailTemplate](_.builtIn), _.templates),
    ConditionPath(PropertyPath[MailTemplate](_.subject), _.templates),
    ConditionPath(PropertyPath[AbstractEntity](_.id), _.entities),
    ConditionPath(PropertyPath[AbstractEntity](_.version), _.entities)
  )

  /** What a check compared and what disagreed. */
  final class Tally:
    var conditions, exact, strict, rows = 0
    val failures = Vector.newBuilder[String]
    private var failed = 0
    def fail(message: String): Unit = { failed += 1; if failed <= 20 then failures += message }
    def disagreements: Int = failed
    def summary: String =
      s"$conditions conditions ($exact exact, $strict not exact), $rows rows compared, $failed disagreements"

  /** The property of 9.5 on one world: for every caller, path and mode, an exact condition holds on a row exactly where the
    * decisions along the path admit it; the strict form of one that is not exact holds on no row they refuse. A row whose
    * path cannot be followed (a `null`, an unloaded reference, an empty collection) is not compared.
    */
  def check(policy: Policy[Caller, UUID], resolver: PropertyResolver, world: ConditionWorld, label: String,
            tally: Tally): Unit =
    for caller <- callers do
      val session = world.session(policy, caller)
      for cp <- paths; mode <- Seq(Mode.Read, Mode.Write) do
        val p = cp.asInstanceOf[ConditionPath[Any]]
        val c = session.condition(p.path, mode)
        tally.conditions += 1
        if c.isExact then tally.exact += 1 else tally.strict += 1
        val strict = c.strict
        for row <- p.rows(world) do
          val answers = PathDecisions.along(session, resolver, TestReferences, row.asInstanceOf[AnyRef], p.path, mode)
          if answers.nonEmpty then
            tally.rows += 1
            val wrong =
              if c.isExact then answers != Set(policy.holds(c, row, world.sharings.get))
              else policy.holds(strict, row, world.sharings.get) && answers != Set(true)
            if wrong then
              tally.fail(s"$label, ${caller.name}, ${p.path.render} (${if mode == Mode.Read then "reading" else "writing"}): " +
                s"the decisions say ${answers.toSeq.sorted.mkString("/")}, the condition " +
                s"${if c.isExact then c.render(nameOf) else s"${strict.render(nameOf)} (strict form of ${c.render(nameOf)})"} " +
                s"${if c.isExact then s"holds: ${policy.holds(c, row, world.sharings.get)}" else "holds"}")
