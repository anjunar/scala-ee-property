package com.anjunar.scalaee.property.policy.testkit

import java.util.UUID

import scala.collection.mutable
import scala.util.Random

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.testkit.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.Reflection

/** One generated world of the kit: members with their profiles, groups, and the sharings stored (8.3). */
final case class KitWorld(members: Vector[KitMember], groups: Vector[KitGroup], sharings: Map[SharingKey[UUID], Sharing[UUID]]):
  /** Who asks: nobody, every member, an administrator without and one with a member, and a member of another world. */
  def callers: Vector[KitCaller] =
    (KitCaller("anonymous", None) +: members.zipWithIndex.map((m, i) => KitCaller(s"m$i", Some(m.id.get)))) ++ Vector(
      KitCaller("administrator", None, administrator = true),
      KitCaller("administrator m0", members.headOption.map(_.id.get), administrator = true),
      KitCaller("outsider", Some(new UUID(-1L, -1L)))
    )

object KitWorld:
  val empty: KitWorld = KitWorld(Vector.empty, Vector.empty, Map.empty)

/** The kit's generated worlds: the same for a seed on every platform. */
object KitWorlds:
  def generate(seed: Int): KitWorld =
    val rnd = Random(seed.toLong)
    val members = Vector.tabulate(3 + rnd.nextInt(4)) { i =>
      val m = KitMember()
      m.id.set(new UUID(seed.toLong, i.toLong + 1))
      m.nickName.set(s"m$i"); m.birthDate.set(s"19${50 + i}-01-01"); m.email.set(s"m$i@example.org")
      if rnd.nextInt(5) != 0 then
        val p = KitProfile()
        p.firstName.set(s"First$i"); p.motto.set(s"motto $i")
        m.profile.set(p)
      m
    }
    val groups = Vector.tabulate(2 + rnd.nextInt(4)) { i =>
      val g = KitGroup()
      g.id.set(new UUID(seed.toLong, 1000L + i))
      g.name.set(s"g$i")
      g.budget.set(if rnd.nextBoolean() then 0L else 100L * (i + 1))
      if rnd.nextInt(5) != 0 then
        val leader = members(rnd.nextInt(members.size))
        g.leader.set(KitRef.to(leader.id.get, leader))
      g
    }
    val sharings = for
      m <- members
      s <- KitSettings.all
      kind = rnd.nextInt(5)
      if kind != 0
    yield
      val principals = members.filter(_ => rnd.nextInt(3) == 0).map(_.id.get).toSet
      SharingKey(m.id.get, s.name) -> (kind match
        case 1 => Sharing(true, Set.empty[UUID])
        case 2 => Sharing(false, Set.empty[UUID])
        case _ => Sharing(rnd.nextInt(4) == 0, principals))
    KitWorld(members, groups, sharings.toMap)

/** What an adapter for stores and conditions gives the kit (9.4, 9.5). */
trait ConditionAdapter:
  /** Stores `world`, replacing what was stored before: its members with their profiles, its groups with the foreign key
    * of their leader, its sharings.
    */
  def store(world: KitWorld): Unit

  /** The ids of the stored rows of `root` on which `condition` holds, as the adapter's translation selects them. The
    * condition is exact: the kit passes the strict form of one that is not.
    */
  def select[E](root: KitRoot[E], condition: Condition[E]): Set[UUID]

  /** The adapter's store of sharings, as a session's loader of the vocabulary's fact `sharing` (8.3). */
  def sharings: FactLoader[SharingKey[UUID], Sharing[UUID]]

/** The outcome of a kit run: how much was compared, and every disagreement found. */
final case class KitReport(seeds: Int, conditions: Int, exact: Int, strict: Int, rows: Int, failures: Vector[String]):
  def passed: Boolean = failures.isEmpty

  /** One line, then the first `shown` failures. */
  def summary(shown: Int = 5): String =
    val head = s"${if passed then "passed" else s"not passed, ${failures.size} disagreements"}: $seeds worlds, $conditions " +
      s"conditions ($exact exact, $strict strict), $rows decisions compared"
    (head +: failures.take(shown).map("  " + _)).mkString("\n")

/** The conformance kit of 9.5: an adapter passes it when, on generated worlds and for every caller and path, its store
  * answers what was stored, its translation of an exact condition selects exactly the rows the decisions admit, and its
  * translation of a strict condition selects none they refuse.
  */
object PolicyKit:
  def check(adapter: ConditionAdapter, seeds: Range = 1 to 30): KitReport =
    val resolver = PropertyResolver()
    val policy   = KitPolicy.build(resolver)
    val failures = Vector.newBuilder[String]
    var conditions, exact, strict, rows = 0
    for seed <- seeds do
      val world = KitWorlds.generate(seed)
      adapter.store(world)
      val keys     = (for m <- world.members; s <- KitSettings.all yield SharingKey(m.id.get, s.name)).toSet
      val loaded   = adapter.sharings.load(keys)
      val expected = world.sharings.filter((k, _) => keys(k))
      if loaded != expected then
        failures += s"world $seed: the store answers ${loaded.size} sharings for ${keys.size} questions, ${expected.size} are stored" +
          s"${(expected.keySet diff loaded.keySet).headOption.fold("")(k => s"; missing $k")}" +
          s"${expected.find((k, v) => loaded.get(k).exists(_ != v)).fold("")((k, v) => s"; $k is $v, answered ${loaded(k)}")}"
      for caller <- world.callers do
        val session = policy.session(caller).using(KitAccess.sharing, adapter.sharings)
        session.prepare(world.members, mode = Mode.Input)
        session.prepare(world.groups, mode = Mode.Input)
        for kp <- KitPaths.all do
          val k = kp.asInstanceOf[KitPath[Any]]
          conditions += 1
          val c    = session.condition(k.path, k.mode)
          val used = if c.isExact then { exact += 1; c } else { strict += 1; c.strict }
          val selected = adapter.select(k.root, used)
          for row <- k.root.rows(world) do
            val answers = PathDecisions.along(session, resolver, KitReferences, row.asInstanceOf[AnyRef], k.path, k.mode)
            if answers.nonEmpty then
              rows += 1
              val in = selected(k.root.id(row))
              val wrong = if c.isExact then answers != Set(in) else in && answers != Set(true)
              if wrong then
                failures += s"world $seed, ${caller.name}, ${kp.render}, ${k.root.name} row ${k.root.id(row)}: the decisions " +
                  s"say ${answers.toSeq.sorted.mkString("/")}, the adapter ${if in then "selects" else "does not select"} it; " +
                  s"condition ${if c.isExact then c.render else s"${used.render} (strict form of ${c.render})"}"
    KitReport(seeds.size, conditions, exact, strict, rows, failures.result())

/** The decisions of a session along a path from an object (9.5): every property on the way read (or written) as the
  * mapper's walk reaches it. The answers for the ends the path reaches: `Set(false)` where a property on the way is
  * refused, `Set(true)` where every one is allowed, empty where the path cannot be followed (a value on the way is
  * `null`, a reference is not loaded, a collection is empty); through a collection, one answer per element.
  */
object PathDecisions:
  def along(session: PolicySession, resolver: PropertyResolver, references: ReferenceSupport, root: AnyRef,
            path: PropertyPath[?, ?], mode: Mode): Set[Boolean] =
    val steps = resolver.resolve(path).steps
    def modelOf(value: AnyRef): PropertyModel[Any] | Null =
      Reflection.ofInstance(value).map(d => resolver.resolve(d).asInstanceOf[PropertyModel[Any]]).orNull
    def isReference(value: AnyRef): Boolean = Reflection.ofInstance(value).exists(references.isReference)

    // the decisions `d` of `obj`, whose property step `i` names
    def walk(d: ObjectDecisions, obj: AnyRef, i: Int): Set[Boolean] =
      val name = steps(i).step.asInstanceOf[PathStep.Member].name
      val m    = modelOf(obj)
      val p    = if m == null then null else m.nn.property(name).orNull
      if p == null then Set(false)
      else
        val allowed = if mode == Mode.Write then d.mayWrite(p.nn) else d.mayRead(p.nn)
        if !allowed then Set(false)
        else if i == steps.size - 1 then Set(true)
        else
          val value: Any = p.nn match
            case s: LogicalProperty.Scalar[Any] => s.get(obj)
            case x: LogicalProperty.Plain[Any]  => x.get(obj)
            case l: LogicalProperty.ListOf[Any] => l.instance(obj).iterator.toVector
            case s: LogicalProperty.SetOf[Any]  => s.instance(obj).iterator.toVector
            case m: LogicalProperty.MapOf[Any]  => m.instance(obj).iterator.toVector
          from(d, p.nn, value, i + 1)

    // the value `v` of `p` of the object of `holder`, at step `j`
    def from(holder: ObjectDecisions, p: LogicalProperty[?], v: Any, j: Int): Set[Boolean] =
      if j == steps.size then Set(true)
      else
        (unwrap(v), steps(j).step) match
          case (null, _) => Set.empty
          case (all: Iterable[?], PathStep.Element) => all.iterator.flatMap(e => enter(holder, p, e, j + 1)).toSet
          case (all: Iterable[?], PathStep.Value) =>
            all.iterator.flatMap { case (_, e) => enter(holder, p, e, j + 1); case e => enter(holder, p, e, j + 1) }.toSet
          case (all: Iterable[?], PathStep.Key) =>
            all.iterator.flatMap { case (k, _) => enter(holder, p, k, j + 1); case e => enter(holder, p, e, j + 1) }.toSet
          case (r: AnyRef, PathStep.Member(n)) if n == references.dereference && isReference(r) =>
            enter(holder, p, references.target(r), j + 1)
          case (o, _) => enter(holder, p, o, j)

    def enter(holder: ObjectDecisions, p: LogicalProperty[?], v: Any, k: Int): Set[Boolean] = unwrap(v) match
      case null => Set.empty
      case o: AnyRef =>
        if k == steps.size then Set(true)
        else
          val m = modelOf(o)
          if m == null then Set.empty else walk(holder.nested(p, o, m.nn, State.Existing), o, k)
      case _ => Set.empty

    walk(session.on(root), root, 0)

  private def unwrap(v: Any): Any = v match
    case Some(x) => unwrap(x)
    case None    => null
    case other   => other

/** The reference interpreter of 9.5 as an adapter: it stores the world in memory and selects with `Policy.holds`. The
  * kit passes against it; an adapter is compared with what it defines.
  */
final class InterpreterAdapter extends ConditionAdapter:
  private val policy = KitPolicy.build(PropertyResolver())
  private var world  = KitWorld.empty

  def store(world: KitWorld): Unit = this.world = world

  def select[E](root: KitRoot[E], condition: Condition[E]): Set[UUID] =
    root.rows(world).iterator.filter(r => policy.holds(condition, r, world.sharings.get)).map(root.id).toSet

  val sharings: FactLoader[SharingKey[UUID], Sharing[UUID]] = new FactLoader[SharingKey[UUID], Sharing[UUID]]:
    def load(questions: Set[SharingKey[UUID]]): Map[SharingKey[UUID], Sharing[UUID]] =
      world.sharings.filter((k, _) => questions(k))
