package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import scala.util.Random

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.internal.DecisionsImpl
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.TypeToken

/** Phase PP2 of docs/policy/ARCHITECTURE.md (18.2) on the JVM and on Node.js: the table of 8.2 against
  * `ManagedRule.isVisible`, B-PP3, descriptions (10), and the property of 7.2 on random graphs, bounds and documents: a
  * walk after `prepare` within the same bounds never meets a fact that is not loaded, for output and for a merge.
  */
class ManagedSuite extends munit.FunSuite:
  private val resolver = PropertyResolver()
  private val policy   = Policy.build(resolver, Access, TestReferences)(ManagedSections.all*)
  private val viewer   = Viewer(resolver)
  private val walker   = BoundedViewer(resolver, TestReferences)

  private def model[T](using TypeToken[T]): PropertyModel[T]               = resolver.resolve[T]
  private def prop[T](name: String)(using TypeToken[T]): LogicalProperty[T] = model[T].property(name).get
  private def ownerOf(d: ObjectDecisions): Any                              = d.asInstanceOf[DecisionsImpl].owner

  // ---------------------------------------------------------------------------------------------------------------
  // 8.2 beside ManagedRule.isVisible

  test("8.2: every case of isVisible's inputs, and the fact is read exactly where isVisible reads its stored row") {
    val stored: Seq[Option[(Boolean, Set[UUID])]] =
      Seq(None, Some((false, Set.empty)), Some((true, Set.empty)), Some((false, Set(bobId))), Some((true, Set(bobId))),
        Some((false, Set(bobId, carlId))), Some((true, Set(annId))))
    val people = Seq(None, Some(annId), Some(bobId), Some(carlId))
    var cases  = 0
    for
      instance <- Seq("existing", "new", "none")
      caller   <- people
      owner    <- people
      setting  <- Seq(Profile.nickName, Profile.image, Profile.firstName, Profile.street)
      row      <- stored
    do
      cases += 1
      val store = MemoryStore(row.fold(Map.empty)(r => owner.fold(Map.empty)(o => Map(SharingKey(o, setting.name) -> Sharing(r._1, r._2)))))
      val s     = policy.session(Caller("c", caller)).using(Access.sharing, store)
      val state = if instance == "existing" then State.Existing else State.New
      // the setting on the class that holds it: nickName and image on User, the others on UserInfo and Address
      val chosen: (AnyRef | Null, PropertyModel[?], LogicalProperty[?]) = setting.name match
        case "nickName" | "image" =>
          val u = if instance == "none" then null else { val u = User(); u.id.set(owner.orNull); u }
          (u, model[User], prop[User](setting.name))
        case "firstName" => (if instance == "none" then null else UserInfo(), model[UserInfo], prop[UserInfo]("firstName"))
        case _           => (if instance == "none" then null else Address(), model[Address], prop[Address]("street"))
      val (target, m, p) = chosen
      val d    = s.root(target, m, state, owner)
      var read = false
      val ours =
        try d.mayRead(p)
        catch
          case _: FactNotLoaded =>
            read = true
            s.load(Access.sharing, owner.map(o => SharingKey(o, setting.name)))
            d.mayRead(p)
      // the application's `instance` is the object as it exists before the call: an object the call creates is none
      val exists = instance == "existing"
      val label  = s"$instance, caller $caller, owner $owner, ${setting.name}, row $row"
      assertEquals(ours, ManagedRuleToday.isVisible(exists, caller, owner, setting.name, row), label)
      assertEquals(read, ManagedRuleToday.readsRow(exists, caller, owner, setting.name), label)
      assertEquals(store.calls, if read then 1 else 0, label)
    assertEquals(cases, 3 * 4 * 4 * 4 * 7)
  }

  test("8.2: an administrator gets no exception; a setting is found by owner and name, shared by two classes (8.1)") {
    val (ann, _, _) = graph()
    val store       = MemoryStore(Map(SharingKey(annId, "nickName") -> Sharing(false, Set(bobId))))
    val forAdmin    = policy.session(asAdmin).using(Access.sharing, store)
    forAdmin.prepare(Seq(ann, AuthorSummary(annId)))
    assertEquals(forAdmin.on(ann).mayRead(prop[User]("nickName")), false)
    assertEquals(forAdmin.on(AuthorSummary(annId)).mayRead(prop[AuthorSummary]("nickName")), false)
    assertEquals(store.calls, 1)
    assert(store.asked.head.contains(SharingKey(annId, "nickName")), "the setting of two classes is one question")
    val forBob = policy.session(asBob).using(Access.sharing, store)
    forBob.prepare(AuthorSummary(annId))
    assert(forBob.on(AuthorSummary(annId)).mayRead(prop[AuthorSummary]("nickName")))
  }

  // ---------------------------------------------------------------------------------------------------------------
  // B-PP3

  test("B-PP3: one loader call per fact with open questions, whatever the size of the graph") {
    for n <- Seq(1, 10, 200) do
      val users = (1 to n).map(i => user(uuid(1000L + i), s"u$i", "F", "L", "2000-01-01"))
      users.zip(users.tail).foreach((a, b) => a.manager.set(b))
      val store   = MemoryStore(Map.empty)
      val friends = MemoryFacts[UUID, Set[UUID]](Map.empty)
      val s       = policy.session(asBob).using(Access.sharing, store).using(Facts.friends, friends)
      s.prepare(users ++ users.map(u => Diary(u.id.get)))
      assertEquals((store.calls, friends.calls), (1, 1), s"$n users")
      assertEquals(store.asked.head.size, n * Profile.all.size, s"$n users")
      users.foreach(u => walker.view(s, u, Bounds.everything))
      assertEquals((store.calls, friends.calls), (1, 1), s"$n users, after the walk")
  }

  test("B-PP3: no loader call where no rule on the way reads a fact") {
    val (ann, bob, carl) = graph()
    val store            = MemoryStore(Map.empty)
    // a policy without rules on facts: a loader for a fact it does not read is accepted and never called
    val plain = Policy.build(resolver, Access, TestReferences)(Sections.all*).session(asBob).using(Access.sharing, store)
    plain.prepare(Seq(ann, bob, carl))
    // within bounds that reach no rule on a fact, and for the owner, whose decisions read no fact
    val s = policy.session(asBob).using(Access.sharing, store)
    s.prepare(Seq(ann, carl), Bounds(PropertyPath[User](_.tags), PropertyPath[User](_.emails), PropertyPath[User](_.roles)))
    policy.session(asAnn).using(Access.sharing, store).prepare(ann, Bounds(PropertyPath[User](_.info), PropertyPath[User](_.address)))
    // an object the call creates
    s.prepare(Diary(annId), mode = Mode.Input, state = State.New)
    s.prepare(User(), mode = Mode.Input, state = State.New)
    assertEquals(store.calls, 0)
  }

  // ---------------------------------------------------------------------------------------------------------------
  // Descriptions (10)

  test("10: a description decides as mayRead and mayWrite, and names a setting for its owner and for nobody else") {
    for seed <- 1L to 40L do
      val w = World(seed)
      for caller <- w.callers do
        val s = w.session(caller)
        s.prepare(w.users)
        for u <- w.users do
          val holders: Seq[(AnyRef, Option[Any])] =
            Seq(u -> None) ++ Option(u.info.get).map(_ -> Option(u.id.get)) ++ Option(u.address.get).map(_ -> Option(u.id.get))
          for (target, owner) <- holders do
            s.prepare(target, owner = owner)
            val d        = s.on(target, owner = owner)
            val accesses = s.describe(target, owner = owner)
            accesses.foreach { a =>
              assertEquals(a.read, d.mayRead(a.property), s"seed $seed, ${caller.name}, ${a.property.name}")
              assertEquals(a.write, d.mayWrite(a.property), s"seed $seed, ${caller.name}, ${a.property.name}")
              a.setting.foreach { r =>
                assertEquals[Any, Any](caller.user, Some(r.owner), s"seed $seed, ${caller.name}: a setting offered to another caller")
                assertEquals(r.owner, ownerOf(d))
              }
            }
            val isOwner = caller.user.isDefined && caller.user == Option(ownerOf(d))
            assertEquals(accesses.exists(_.setting.isDefined), isOwner, s"seed $seed, ${caller.name}")
  }

  // ---------------------------------------------------------------------------------------------------------------
  // 7.2: random graphs, bounds and documents

  test("7.2: after prepare, a walk within the same bounds never meets a fact that is not loaded (output)") {
    var walks = 0
    for seed <- 1L to 150L do
      val w = World(seed)
      for _ <- 1 to 4 do
        val caller = w.pick(w.callers)
        val s      = w.session(caller)
        val (page, bounds) = w.rnd.nextInt(4) match
          case 0 | 1 => (w.users.filter(_ => w.rnd.nextBoolean()), w.bounds(Paths.user))
          case 2     => (w.posts, w.bounds(Paths.post))
          case _     => (w.summaries ++ w.diaries, Bounds.everything)
        s.prepare(page, bounds)
        w.assertOnce(s"seed $seed, ${caller.name}")
        page.foreach { root =>
          try walker.view(s, root, bounds)
          catch case e: FactNotLoaded => fail(s"seed $seed, ${caller.name}, $bounds: ${e.getMessage}")
          walks += 1
        }
        w.assertOnce(s"seed $seed, ${caller.name}, after the walk")
    assert(walks > 500, s"$walks walks")
  }

  test("7.2, F3: an object reached under two owners is prepared for both") {
    for seed <- 1L to 60L do
      val w      = World(seed)
      val shared = Address(); shared.street.set("Shared")
      w.users.take(3).foreach(_.address.set(shared))
      val mail = EMail(); mail.value.set("shared@example.org")
      w.users.take(2).foreach(_.emails.add(mail))
      for caller <- w.callers do
        val s = w.session(caller)
        s.prepare(w.users, Bounds(PropertyPath[User](_.address), PropertyPath[User](_.emails)))
        w.users.foreach(u => walker.view(s, u, Bounds(PropertyPath[User](_.address), PropertyPath[User](_.emails))))
  }

  test("7.2, F2: after prepare with Mode.Input, a merge within the same bounds never meets a fact that is not loaded") {
    var merges = 0
    for seed <- 1L to 150L do
      val w = World(seed)
      for _ <- 1 to 4 do
        val caller = w.pick(w.callers)
        val s      = w.session(caller)
        val created = w.rnd.nextInt(6) == 0
        val (root, kind, bounds) =
          if w.rnd.nextInt(3) == 0 then (if created then Diary(w.pick(w.ids)) else w.pick(w.diaries), "diary", Bounds.everything)
          else (if created then User() else w.pick(w.users), "user", w.bounds(Paths.user))
        val state = if created then State.New else State.Existing
        s.prepare(root, bounds, Mode.Input, state)
        w.assertOnce(s"seed $seed, ${caller.name}")
        if created then w.assertNone(s"seed $seed, ${caller.name}, an object the call creates")
        val doc = Docs.fields(kind, w.rnd, 0)
        try merge(s.root(root, viewer.modelOf(root).get, state), root, created, doc, bounds.tree)
        catch case e: FactNotLoaded => fail(s"seed $seed, ${caller.name}, $bounds, $kind${Doc.show(doc)}: ${e.getMessage}")
        merges += 1
        w.assertOnce(s"seed $seed, ${caller.name}, after the merge")
    assertEquals(merges, 600)
  }

  /** The mapper's merge as JM 9.2 describes it, without a resolver: for every key of the document within the bounds it
    * asks `mayRead`, then `mayWrite`; it merges into a nested object the target holds where it may write, compares it by
    * writing it where it may only read (refinement 1), and creates a new one where the target holds none.
    */
  private def merge(d: ObjectDecisions, target: AnyRef, isNew: Boolean, fields: Seq[(String, Doc)], node: Bounds.Node): Unit =
    val m = viewer.modelOf(target).get
    fields.foreach { (key, doc) =>
      val child = node.select(key)
      m.property(key) match
        case Some(p) if child != null =>
          val read  = d.mayRead(p)
          val write = d.mayWrite(p)
          def into(current: AnyRef | Null, make: () => AnyRef, sub: Seq[(String, Doc)]): Unit =
            if current != null then
              val cm = viewer.modelOf(current).get
              if write then merge(d.nested(p, current, cm, State.Existing), current, false, sub, child.nn)
              else if read then walker.view(d.nested(p, current, cm, State.Existing), current, child.nn)
            else if write then
              val fresh = make()
              merge(d.nested(p, fresh, viewer.modelOf(fresh).get, State.New), fresh, true, sub, child.nn)
          doc match
            case Doc.Leaf => ()
            case Doc.Obj(_, make, sub) =>
              val current = if isNew then null else p match
                case s: LogicalProperty.Scalar[?] => s.asInstanceOf[LogicalProperty.Scalar[Any]].get(target).asInstanceOf[AnyRef | Null]
                case _                            => null
              into(current, make, sub)
            case Doc.Items(items) =>
              val current = if isNew then Vector.empty else p match
                case l: LogicalProperty.ListOf[?] => l.asInstanceOf[LogicalProperty.ListOf[Any]].instance(target).iterator.map(_.asInstanceOf[AnyRef]).toVector
                case _                            => Vector.empty
              items.zipWithIndex.foreach((item, i) => into(if i < current.size then current(i) else null, item.make, item.fields))
        case _ => () // outside the view, or no property: the mapper does not ask
    }

  test("7.3: OnMissing.Deny refuses and counts, Load loads one question at a time, Fail names fact, question and property") {
    val (ann, _, _) = graph()
    val firstName   = prop[UserInfo]("firstName")
    def info(s: PolicySession) = s.on(ann).nested(prop[User]("info"), ann.info.get, model[UserInfo], State.Existing)
    val failing = intercept[FactNotLoaded](info(policy.session(asBob)).mayRead(firstName))
    assertEquals((failing.fact, failing.question, failing.property), ("sharing", SharingKey(annId, "firstName"), "UserInfo.firstName"))
    val denying = policy.session(asBob).onMissing(OnMissing.Deny)
    assertEquals(info(denying).mayRead(firstName), false)
    assertEquals(denying.misses, 1)
    val store   = MemoryStore(Map(SharingKey(annId, "firstName") -> Sharing(false, Set(bobId))))
    val loading = policy.session(asBob).using(Access.sharing, store).onMissing(OnMissing.Load)
    assert(info(loading).mayRead(firstName))
    assertEquals(store.asked, Vector(Set(SharingKey(annId, "firstName"))))
    assert(info(loading).mayRead(firstName))
    assertEquals(store.calls, 1)
  }

  test("7.2, the stack's F-C4-15: prepare walks the elements of a collection, an array, a map and an Option in plain members") {
    import Access.*
    val shelves = Policy.build(resolver, Access, TestReferences)(ManagedSections.diaries, rules[Shelf] { s =>
      ownedBy(s.writerId); readable(s.writerId)
      readable(s.diaries); writable(s.diaries, owner)
      readable(s.pinned); writable(s.pinned, owner)
      readable(s.byDay); writable(s.byDay, owner)
      readable(s.later); writable(s.later, owner)
      readable(s.marks); writable(s.marks, owner)
    })
    val writers               = Seq(annId, carlId, daveId, uuid(7))
    val Seq(a, c, d, e)       = writers.map(Diary(_))
    val shelf                 = Shelf(bobId)
    shelf.diaries = Vector(a); shelf.pinned = Array(c); shelf.byDay = Map("monday" -> d); shelf.later = Some(Seq(e))
    shelf.marks = Array(1, 2, 3)
    val friends = MemoryFacts(Map(annId -> Set(bobId), carlId -> Set.empty[UUID]))
    val editors = MemoryFacts(Map(daveId -> Set(bobId)))
    val s       = shelves.session(asBob).using(Facts.friends, friends).using(Facts.editors, editors)
    s.prepare(shelf, mode = Mode.Input)
    // one call per fact, every writer asked: the mapper's write meets no fact that is not loaded
    assertEquals((friends.asked, editors.asked), (Vector(writers.toSet), Vector(writers.toSet)))
    val title = prop[Diary]("title")
    val decided = Seq("diaries" -> a, "pinned" -> c, "byDay" -> d, "later" -> e).map { (member, diary) =>
      val nested = s.on(shelf).nested(prop[Shelf](member), diary, model[Diary], State.Existing)
      (nested.mayRead(title), nested.mayWrite(title))
    }
    assertEquals(decided, Seq((true, false), (false, false), (false, true), (false, false)))
    assertEquals(friends.calls + editors.calls, 2)
  }

  // ---------------------------------------------------------------------------------------------------------------
  // The random world

  /** Documents of a merge: a value, a nested object (made where the target holds none), a list of them. */
  private sealed trait Doc
  private object Doc:
    case object Leaf extends Doc
    final case class Obj(kind: String, make: () => AnyRef, fields: Seq[(String, Doc)]) extends Doc:
      override def toString: String = s"$kind${show(fields)}"
    final case class Items(items: Seq[Obj]) extends Doc:
      override def toString: String = items.mkString("[", ",", "]")
    def show(fields: Seq[(String, Doc)]): String =
      fields.map((k, d) => if d == Leaf then k else s"$k:$d").mkString("{", ",", "}")

  private object Docs:
    private val nested: Map[String, (String, () => AnyRef)] = Map(
      "info" -> ("info", () => UserInfo()), "address" -> ("address", () => Address()), "manager" -> ("user", () => User()),
      "emails" -> ("email", () => EMail()), "tags" -> ("tag", () => Tag()))
    private val keys: Map[String, Seq[String]] = Map(
      "user"    -> Seq("nickName", "image", "password", "roles", "locked", "id", "stamp", "info", "address", "manager", "emails", "tags"),
      "info"    -> Seq("firstName", "lastName", "birthDate", "id", "version"),
      "address" -> Seq("street", "zipCode", "country", "id"),
      "email"   -> Seq("value"),
      "tag"     -> Seq("label"),
      "diary"   -> Seq("title", "text", "writerId"))

    def fields(kind: String, rnd: Random, depth: Int): Seq[(String, Doc)] =
      keys(kind).filter(_ => rnd.nextInt(3) != 0).map { key =>
        nested.get(key) match
          case Some((sub, make)) if depth < 3 =>
            if key == "emails" || key == "tags" then key -> Doc.Items(Seq.fill(rnd.nextInt(3))(Doc.Obj(sub, make, fields(sub, rnd, depth + 1))))
            else key -> Doc.Obj(sub, make, fields(sub, rnd, depth + 1))
          case _ => key -> Doc.Leaf
      }

  private object Paths:
    val user: Vector[PropertyPath[?, ?]] = Vector(
      PropertyPath[User](_.nickName), PropertyPath[User](_.image), PropertyPath[User](_.password), PropertyPath[User](_.info),
      PropertyPath[User](_.info.get.firstName), PropertyPath[User](_.info.get.birthDate), PropertyPath[User](_.address),
      PropertyPath[User](_.address.get.street), PropertyPath[User](_.manager), PropertyPath[User](_.manager.get.nickName),
      PropertyPath[User](_.manager.get.info.get.lastName), PropertyPath[User](_.manager.get.manager.get.address),
      PropertyPath[User](_.emails.each.value), PropertyPath[User](_.tags.each.label), PropertyPath[User](_.roles),
      PropertyPath[User](_.id))
    val post: Vector[PropertyPath[?, ?]] = Vector(
      PropertyPath[Post](_.title), PropertyPath[Post](_.author), PropertyPath[Post](_.author.get.get.nickName),
      PropertyPath[Post](_.author.get.get.info), PropertyPath[Post](_.author.get.get.manager.get.address.get.street))

  /** Six users with random managers, shared addresses, e-mails and tags, missing nested objects; posts with loaded and
    * unloaded references; summaries and diaries; random sharings, friends and editors. The same seed gives the same
    * world on every platform (`scala.util.Random` is the same generator on the JVM and on Scala.js).
    */
  private final class World(seed: Long):
    val rnd   = Random(seed)
    val ids   = (1 to 6).map(i => uuid(i.toLong))
    val users = ids.map(id => user(id, s"n$id", "F", "L", "2000-01-01"))
    def pick[T](from: Seq[T]): T = from(rnd.nextInt(from.size))

    private val tagPool = Seq.fill(2)(Tag())
    users.foreach { u =>
      if rnd.nextInt(5) == 0 then u.info.set(null)
      rnd.nextInt(6) match
        case 0 => u.address.set(null)
        case 1 => u.address.set(pick(users).address.get)
        case _ =>
      if rnd.nextInt(3) != 0 then u.manager.set(pick(users))
      if rnd.nextInt(3) == 0 then u.tags.add(pick(tagPool))
      if rnd.nextInt(4) == 0 then u.emails.add(pick(users).emails(0))
    }
    val posts = Seq.fill(3) {
      val p = Post(); p.title.set("t")
      val author = pick(users)
      p.author.set(if rnd.nextInt(3) == 0 then Ref.unloaded[User](author.id.get) else Ref.to(author.id.get, author))
      p
    }
    val summaries = Seq.fill(3)(AuthorSummary(if rnd.nextInt(5) == 0 then null else pick(ids)))
    val diaries   = Seq.fill(3)(Diary(if rnd.nextInt(5) == 0 then null else pick(ids)))

    private def someIds: Set[UUID] = ids.filter(_ => rnd.nextInt(3) == 0).toSet
    val sharings: Map[SharingKey[UUID], Sharing[UUID]] =
      (for id <- ids; s <- Profile.all; choice = rnd.nextInt(5) if choice > 0 yield
        SharingKey(id, s.name) -> (choice match
          case 1 => Sharing(true, Set.empty[UUID])
          case 2 => Sharing(false, Set.empty[UUID])
          case _ => Sharing(false, someIds))).toMap
    val friendsOf: Map[UUID, Set[UUID]] = ids.filter(_ => rnd.nextBoolean()).map(_ -> someIds).toMap
    val editorsOf: Map[UUID, Set[UUID]] = ids.filter(_ => rnd.nextBoolean()).map(_ -> someIds).toMap

    val callers: Seq[Caller] = Seq(anonymous, asAdmin, Caller("stranger", Some(uuid(50)))) ++ ids.map(id => Caller(s"u$id", Some(id)))

    private var stores: Seq[MemoryStore | MemoryFacts[?, ?]] = Nil
    def session(caller: Caller): PolicySession =
      val store   = MemoryStore(sharings)
      val friends = MemoryFacts(friendsOf)
      val editors = MemoryFacts(editorsOf)
      stores = Seq(store, friends, editors)
      policy.session(caller).using(Access.sharing, store).using(Facts.friends, friends).using(Facts.editors, editors)

    private def calls: Seq[Int] = stores.map {
      case s: MemoryStore     => s.calls
      case f: MemoryFacts[?, ?] => f.calls
    }

    /** B-PP3: at most one call per fact for the session made last. */
    def assertOnce(label: String): Unit = assert(calls.forall(_ <= 1), s"$label: loader calls $calls")
    def assertNone(label: String): Unit = assert(calls.forall(_ == 0), s"$label: loader calls $calls")

    def bounds(paths: Vector[PropertyPath[?, ?]]): Bounds =
      if rnd.nextInt(4) == 0 then Bounds.everything else Bounds(paths.filter(_ => rnd.nextInt(3) == 0)*)
