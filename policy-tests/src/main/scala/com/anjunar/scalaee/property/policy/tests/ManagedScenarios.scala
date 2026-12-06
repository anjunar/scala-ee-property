package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import scala.collection.mutable
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success, Try}

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.Out.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.TypeToken

/** The scenarios of phase PP2 (docs/policy/ARCHITECTURE.md 7, 8, 10, 18.2): managed visibility row by row and beside
  * `ManagedRule.isVisible`, descriptions, facts of the application's own, `prepare`, and a loader that answers through a
  * `Future`. That one runs last and prints in its callbacks: on Node.js they run after `main` has returned.
  */
object ManagedScenarios:
  private val asCarl = Caller("carl", Some(carlId))
  private val asDave = Caller("dave", Some(daveId))

  /** ann's decisions in most scenarios: her first name shared with bob, her last name with everyone, her birth date and
    * her image with nobody; her nickName and street are not decided. bob's street is shared with everyone.
    */
  val sharings: Map[SharingKey[UUID], Sharing[UUID]] = Map(
    SharingKey(annId, "firstName") -> Sharing(false, Set(bobId)),
    SharingKey(annId, "lastName")  -> Sharing(true, Set.empty),
    SharingKey(annId, "birthDate") -> Sharing(false, Set.empty),
    SharingKey(annId, "image")     -> Sharing(false, Set.empty),
    SharingKey(bobId, "street")    -> Sharing(true, Set.empty)
  )

  /** The scenarios of PP2; `before` runs the later phases' synchronous scenarios ahead of the asynchronous one, which
    * has to be the last.
    */
  def run(resolver: PropertyResolver, before: () => Unit = () => ()): Future[Unit] =
    val policy = Policy.build(resolver, Access, TestReferences)(ManagedSections.all*)
    val viewer = BoundedViewer(resolver, TestReferences)
    def model[T](using TypeToken[T]): PropertyModel[T]                 = resolver.resolve[T]
    def prop[T](name: String)(using TypeToken[T]): LogicalProperty[T] = model[T].property(name).get
    /** The read line of an explanation. */
    def why(s: PolicySession, d: ObjectDecisions, p: LogicalProperty[?]): String =
      s.explain(d, p).linesIterator.map(_.trim).find(_.startsWith("read:")).get

    val nickName  = prop[User]("nickName")
    val image     = prop[User]("image")
    val infoP     = prop[User]("info")
    val addressP  = prop[User]("address")
    val firstName = prop[UserInfo]("firstName")
    val lastName  = prop[UserInfo]("lastName")
    val birthDate = prop[UserInfo]("birthDate")
    val street    = prop[Address]("street")
    val title     = prop[Diary]("title")
    val text      = prop[Diary]("text")

    section("managed-table") {
      val (ann, _, _) = graph()
      val store       = MemoryStore(sharings)
      def session(c: Caller): PolicySession = policy.session(c).using(Access.sharing, store)
      def infoOf(s: PolicySession)          = s.on(ann).nested(infoP, ann.info.get, model[UserInfo], State.Existing)
      def addressOf(s: PolicySession)       = s.on(ann).nested(addressP, ann.address.get, model[Address], State.Existing)
      def row(label: String, s: PolicySession, d: ObjectDecisions, p: LogicalProperty[?]): Unit =
        attempt(label)(d.mayRead(p))
        println(s"     ${why(s, d, p)}")

      println("rows 0 to 3 read no fact: these sessions have a store and have loaded nothing")
      val bob0 = session(asBob)
      row("0  bob, ann's info not yet constructed", bob0, bob0.root(null, model[UserInfo], State.New, Some(annId)), firstName)
      row("0  bob, ann's info new and constructed", bob0, bob0.root(UserInfo(), model[UserInfo], State.New, Some(annId)), firstName)
      row("1  bob, ann's info as a root without owner", bob0, bob0.on(ann.info.get), firstName)
      val ann0 = session(asAnn)
      row("2  ann, her own birth date, shared with nobody", ann0, infoOf(ann0), birthDate)
      val anon0 = session(anonymous)
      row("3  anonymous, ann's last name, shared with everyone", anon0, infoOf(anon0), lastName)
      println(s"loader calls so far: ${store.calls}")
      println("a decision that needs a fact nobody loaded fails (OnMissing.Fail):")
      row("   bob, ann's first name", bob0, infoOf(bob0), firstName)

      println("rows 4 and 5, each session prepared on ann:")
      def prepared(c: Caller): PolicySession =
        val s = session(c)
        s.prepare(ann)
        s
      val bob  = prepared(asBob)
      val carl = prepared(asCarl)
      val anon = prepared(anonymous)
      row("4  bob, ann's street, not decided, private", bob, addressOf(bob), street)
      row("4  bob, ann's nickName, not decided, public", bob, bob.on(ann), nickName)
      row("4  anonymous, ann's nickName, not decided, public", anon, anon.on(ann), nickName)
      row("5  bob, ann's first name, shared with bob", bob, infoOf(bob), firstName)
      row("5  carl, ann's first name, shared with bob", carl, infoOf(carl), firstName)
      row("5  carl, ann's last name, shared with everyone", carl, infoOf(carl), lastName)
      row("5  bob, ann's image, public, shared with nobody", bob, bob.on(ann), image)
      row("5  anonymous, ann's image, public, shared with nobody", anon, anon.on(ann), image)
      row("3  anonymous, ann's last name: everyone means every caller with a principal", anon, infoOf(anon), lastName)
      println(s"loader calls: ${store.calls}, one per prepare")

      // Every case of isVisible's inputs: the stored row is the fact's answer, `instance` an object that exists or not.
      println("beside ManagedRule.isVisible, written down from its source (anjunar-stack 38b80ce8):")
      val stored: Seq[Option[(Boolean, Set[UUID])]] =
        Seq(None, Some((false, Set.empty)), Some((true, Set.empty)), Some((false, Set(bobId))), Some((true, Set(bobId))))
      var cases        = 0
      var agree        = 0
      var reads        = 0
      var readsAsToday = 0
      val disagree     = mutable.ArrayBuffer.empty[String]
      for
        exists  <- Seq(true, false)
        caller  <- Seq(anonymous, asAnn, asBob, asCarl)
        owner   <- Seq(Some(annId), None)
        setting <- Seq(Profile.nickName, Profile.firstName)
        row     <- stored
      do
        cases += 1
        val data  = row.fold(Map.empty[SharingKey[UUID], Sharing[UUID]])((all, to) => Map(SharingKey(annId, setting.name) -> Sharing(all, to)))
        val s     = policy.session(caller).using(Access.sharing, MemoryStore(data))
        val state = if exists then State.Existing else State.New
        val (d, p) =
          if setting eq Profile.nickName then
            (s.root(if exists then AuthorSummary(owner.orNull) else null, model[AuthorSummary], state, owner), prop[AuthorSummary]("nickName"))
          else (s.root(if exists then UserInfo() else null, model[UserInfo], state, owner), firstName)
        var read = false
        val ours =
          try d.mayRead(p)
          catch
            case _: FactNotLoaded =>
              read = true
              s.load(Access.sharing, Seq(SharingKey(annId, setting.name)))
              d.mayRead(p)
        val today = ManagedRuleToday.isVisible(exists, caller.user, owner, setting.name, row)
        if ours == today then agree += 1
        else disagree += s"exists $exists, ${caller.name}, owner ${owner.map(nameOf)}, ${setting.name}, row $row: policy $ours, today $today"
        if read then reads += 1
        if read == ManagedRuleToday.readsRow(exists, caller.user, owner, setting.name) then readsAsToday += 1
      println(s"  $cases cases (an object or none, 4 callers, an owner or none, a public and a private setting, 5 stored rows): " +
        s"$agree agree")
      disagree.foreach(l => println(s"  FAIL $l"))
      println(s"  the fact was read in $reads cases, in $readsAsToday of $cases exactly where isVisible reaches its stored row")
      expect("every case agrees with isVisible", agree == cases)
      expect("the fact is read exactly where isVisible reads the stored row", readsAsToday == cases)
    }

    section("managed-describe") {
      val (ann, _, _) = graph()
      def show(label: String, accesses: Seq[PropertyAccess]): Unit =
        println(s"$label:")
        accesses.foreach { a =>
          val setting = a.setting.fold("")(r => s", setting ${r.setting.name} of ${nameOf(r.owner)}")
          println(s"  ${a.property.name}: read ${a.read}, write ${a.write}$setting")
        }
      def session(c: Caller, target: AnyRef, owner: Option[Any] = None): PolicySession =
        val s = policy.session(c).using(Access.sharing, MemoryStore(sharings))
        s.prepare(target, owner = owner)
        s
      show("ann describes herself", session(asAnn, ann).describe(ann))
      show("bob describes ann", session(asBob, ann).describe(ann))
      show("ann describes her info, entered with her as owner", session(asAnn, ann.info.get, Some(annId)).describe(ann.info.get, owner = Some(annId)))
      show("ann describes her info as a root without owner", session(asAnn, ann.info.get).describe(ann.info.get))
      show("ann describes a summary of hers (the user's setting nickName, 8.1)", session(asAnn, AuthorSummary(annId)).describe(AuthorSummary(annId)))
      show("ann describes a new info of hers", policy.session(asAnn).describe(UserInfo(), State.New, Some(annId)))

      // a description decides as mayRead and mayWrite do, and offers a setting to its owner and nobody else (10, 18.2)
      val summary = AuthorSummary(annId)
      val objects: Seq[(AnyRef, Option[Any])] = Seq(ann -> None, ann.info.get -> Some(annId), ann.address.get -> Some(annId), summary -> None)
      var agrees  = true
      var offered = mutable.SortedSet.empty[String]
      for caller <- callers :+ asCarl; (target, owner) <- objects do
        val s = session(caller, target, owner)
        val d = s.on(target, owner = owner)
        val accesses = s.describe(target, owner = owner)
        agrees &&= accesses.forall(a => a.read == d.mayRead(a.property) && a.write == d.mayWrite(a.property))
        if accesses.exists(_.setting.isDefined) then offered += caller.name
      expect("every description agrees with mayRead and mayWrite", agrees)
      println(s"callers offered a setting of ann's user, info, address or summary: ${offered.mkString(", ")}")
      expect("a setting is offered to its owner and nobody else", offered.toSet == Set("ann"))
    }

    section("managed-failures") {
      import Access.*
      def only(label: String)(sections: TypeRules[Caller, UUID]*): Unit =
        try
          Policy.build(resolver, Access, TestReferences)(sections*)
          println(s"$label: built")
        catch case e: PolicyException => println(s"$label:\n${e.problems.map("  " + _).mkString("\n")}")
      val others = ManagedSections.all.filterNot(s => (s eq ManagedSections.summaries) || (s eq ManagedSections.diaries))
      only("two settings with one name")((others :+ ManagedSections.diaries :+ rules[AuthorSummary] { s =>
        ownedBy(s.authorId); readable(s.authorId); readable(s.nickName, managed(Managed("nickName", public = true)))
      })*)
      only("two facts with one name")((others :+ ManagedSections.summaries :+ rules[Diary] { d =>
        ownedBy(d.writerId); readable(d.writerId)
        readable(d.title, owner || asks(Fact[UUID, Set[UUID]]("friends"))(_.owner)((_, _) => true)); writable(d.title, owner)
        readable(d.text, ManagedSections.friendsOnly); writable(d.text, owner)
      })*)
      only("a setting named with another vocabulary object")((others :+ ManagedSections.diaries :+ rules[AuthorSummary] { s =>
        ownedBy(s.authorId); readable(s.authorId); readable(s.nickName, Other.managed(Profile.nickName))
      })*)
      only("one setting in two classes, one fact in two rules")(ManagedSections.all*)
      attempt("a setting without a name")(Managed(""))
      attempt("a fact without a name")(Fact[UUID, Int](""))
      attempt("a loader for a fact no rule reads")(policy.session(asBob).using(Fact[UUID, Int]("unused"), MemoryFacts(Map.empty[UUID, Int])) ne null)
    }

    section("facts") {
      import Access.*
      // what an `asks` receives (7.1)
      var seen: Asked[Caller, UUID] | Null = null
      val probe = asks(Facts.friends)(a => { seen = a; a.owner })((a, answer) => a.principal.exists(p => answer.exists(_.contains(p))))
      val probed = Policy.build(resolver, Access, TestReferences)(
        (ManagedSections.all.filterNot(_ eq ManagedSections.diaries) :+ rules[Diary] { d =>
          ownedBy(d.writerId); readable(d.writerId)
          readable(d.title, owner || probe); writable(d.title, owner || ManagedSections.editor)
          readable(d.text, owner || probe); writable(d.text, owner)
        })*)
      val annDiary = Diary(annId); annDiary.title.set("Monday"); annDiary.text.set("rain")
      val daveDiary = Diary(daveId)
      val nobodys   = Diary(null)
      val friendsOf = Map(annId -> Set(bobId), carlId -> Set(annId))
      val editorsOf = Map(annId -> Set(carlId))
      val p = probed.session(asBob).using(Facts.friends, MemoryFacts(friendsOf))
      p.load(Facts.friends, Seq(annId))
      println(s"bob reads ann's diary title: ${p.on(annDiary).mayRead(title)}")
      seen match
        case a: Asked[Caller, UUID] =>
          println(s"the rule was asked with: caller ${a.caller.name}, principal ${a.principal.map(nameOf)}, owner ${a.owner.map(nameOf)}, " +
            s"the diary itself ${a.target eq annDiary}, property ${a.property}")
        case null => println("FAIL the rule was not asked")

      def session(c: Caller, friends: MemoryFacts[UUID, Set[UUID]] = MemoryFacts(friendsOf)): PolicySession =
        policy.session(c).using(Facts.friends, friends).using(Facts.editors, MemoryFacts(editorsOf))
      println("no data is not the same as not loaded (7.1):")
      val bob = session(asBob)
      attempt("  bob reads dave's diary title, not loaded")(bob.on(daveDiary).mayRead(title))
      bob.load(Facts.friends, Seq(daveId))
      attempt("  loaded, no data: the rule receives None")(bob.on(daveDiary).mayRead(title))
      attempt("  a diary without writer: the rule asks nothing and reads no fact")(bob.on(nobodys).mayRead(title))
      attempt("  a new diary of ann's: no, without asking (5.2)")(bob.root(Diary(annId), model[Diary], State.New).mayRead(title))

      println("what a decision does that needs a fact nobody loaded (7.3):")
      attempt("  Fail: bob reads ann's diary title")(session(asBob).on(annDiary).mayRead(title))
      val denying = session(asBob).onMissing(OnMissing.Deny)
      println(s"  Deny: bob reads ann's title ${denying.on(annDiary).mayRead(title)}, her text ${denying.on(annDiary).mayRead(text)}; " +
        s"misses ${denying.misses}")
      val friends = MemoryFacts(friendsOf)
      val loading = session(asBob, friends).onMissing(OnMissing.Load)
      println(s"  Load: bob reads ann's title ${loading.on(annDiary).mayRead(title)}, her text ${loading.on(annDiary).mayRead(text)}; " +
        s"loader calls ${friends.calls}, with ${friends.asked.map(_.size).mkString(" and ")} question")
      val later = new AsyncFactLoader[UUID, Set[UUID]]:
        def load(questions: Set[UUID]): Future[Map[UUID, Set[UUID]]] = Future.successful(friendsOf)
      attempt("  Load with a loader that answers through a Future")(
        policy.session(asBob).using(Facts.friends, later).onMissing(OnMissing.Load).on(annDiary).mayRead(title))
      attempt("  Load without a loader")(policy.session(asBob).onMissing(OnMissing.Load).on(annDiary).mayRead(title))

      println("forget, for a request that changes what a fact says and decides again (8.3):")
      val changing = MemoryFacts(friendsOf)
      val s = session(asBob, changing)
      s.load(Facts.friends, Seq(annId))
      println(s"  bob reads ann's title: ${s.on(annDiary).mayRead(title)}")
      changing.data = Map(annId -> Set.empty)
      println(s"  ann unfriends bob; without forget the session keeps what it loaded: ${s.on(annDiary).mayRead(title)}")
      s.forget(Facts.friends)
      attempt("  after forget")(s.on(annDiary).mayRead(title))
      s.load(Facts.friends, Seq(annId))
      println(s"  loaded again: ${s.on(annDiary).mayRead(title)}")

      println("prepare is incremental (7.2):")
      val counted = MemoryFacts(friendsOf)
      val inc     = session(asBob, counted)
      inc.prepare(Seq(annDiary, daveDiary, nobodys))
      println(s"  three diaries: ${counted.calls} call, questions ${counted.lastAsked}")
      inc.prepare(Seq(annDiary, daveDiary))
      println(s"  two of them again: ${counted.calls} call")
      inc.prepare(Seq(annDiary, Diary(carlId)))
      println(s"  with carl's: ${counted.calls} calls, questions ${counted.lastAsked}")
      inc.load(Facts.friends, Seq(annId, carlId))
      println(s"  load of what is loaded: ${counted.calls} calls")

      println("the mode says which rules a walk collects for (7.2):")
      for mode <- Mode.values do
        val f = MemoryFacts(friendsOf)
        val e = MemoryFacts(editorsOf)
        val m = policy.session(asCarl).using(Facts.friends, f).using(Facts.editors, e)
        m.prepare(annDiary, mode = mode)
        val decided = mode match
          case Mode.Read  => s"carl reads the title ${m.on(annDiary).mayRead(title)}"
          case Mode.Write => s"carl, her editor, writes the title ${m.on(annDiary).mayWrite(title)} and not the text ${m.on(annDiary).mayWrite(text)}"
          case Mode.Input => s"reads ${m.on(annDiary).mayRead(title)}, writes ${m.on(annDiary).mayWrite(title)}"
        println(s"  Mode.$mode: friends ${f.calls} call(s), editors ${e.calls} call(s); $decided")
    }

    section("prepare") {
      def prepared(c: Caller, root: Any, within: Bounds = Bounds.everything, owner: Option[Any] = None): (PolicySession, MemoryStore) =
        val store = MemoryStore(sharings)
        val s     = policy.session(c).using(Access.sharing, store)
        s.prepare(root, within, owner = owner)
        (s, store)
      def calls(store: MemoryStore): String = if store.calls == 1 then "1 call" else s"${store.calls} calls"

      val (ann, bob, carl) = graph()
      val page             = Seq(ann, bob, carl)
      println("a page of ann, bob and carl (ann is managed by bob, bob by carl), walked after prepare:")
      for c <- Seq(asBob, asAnn, anonymous, asAdmin) do
        val (s, store) = prepared(c, page)
        page.foreach(u => viewer.view(s, u, Bounds.everything)) // fails if a decision meets a fact that is not loaded
        println(s"  ${c.name}: ${calls(store)}, ${store.asked.lastOption.fold(0)(_.size)} questions: ${store.lastAsked}")
      val (forBob, bobStore) = prepared(asBob, page)
      println(s"  what bob sees of ann: ${viewer.view(forBob, ann, Bounds.everything)}")
      forBob.prepare(page)
      println(s"  a second prepare of the page: ${calls(bobStore)}")
      forBob.prepare(user(daveId, "dave", "Dave", "Fox", "1990-01-01"))
      println(s"  then dave: ${calls(bobStore)}, questions ${bobStore.lastAsked}")

      println("within bounds (7.2):")
      def within(c: Caller, root: AnyRef, bounds: Bounds, owner: Option[Any] = None): Unit =
        val (s, store) = prepared(c, root, bounds, owner)
        println(s"  ${c.name}, $bounds: ${calls(store)}, questions ${store.lastAsked}")
        println(s"    ${viewer.view(s, root, bounds, owner)}")
      within(asBob, ann, Bounds(PropertyPath[User](_.nickName), PropertyPath[User](_.info.get.firstName)))
      within(asAnn, ann, Bounds(PropertyPath[User](_.manager.get.address)))
      within(asBob, ann, Bounds(PropertyPath[User](_.emails.each.value), PropertyPath[User](_.tags.each.label)))
      within(asBob, ann, Bounds())

      println("an object reached under two owners is prepared for both (5.5, F3):")
      val (ann2, bob2, _) = graph()
      val shared = Address(); shared.street.set("Shared Street 2"); shared.zipCode.set("54321"); shared.country.set("AT")
      ann2.address.set(shared); bob2.address.set(shared)
      val addresses = Bounds(PropertyPath[User](_.address))
      val (s2, st2) = prepared(asCarl, Seq(ann2, bob2), addresses)
      println(s"  carl, ann's and bob's shared address: ${calls(st2)}, questions ${st2.lastAsked}")
      println(s"    under ann ${viewer.view(s2, ann2, addresses)}; under bob ${viewer.view(s2, bob2, addresses)}")

      println("references (5.8):")
      val post     = Post(); post.title.set("hello"); post.author.set(Ref.to(bobId, bob))
      val unloaded = Post(); unloaded.title.set("hello"); unloaded.author.set(Ref.unloaded[User](bobId))
      val through  = Bounds(PropertyPath[Post](_.author.get.get.nickName))
      within(anonymous, post, through)
      within(anonymous, unloaded, through)
      within(anonymous, post, Bounds(PropertyPath[Post](_.author)))

      println("the owner of a root without one of its own (5.5):")
      within(asBob, ann.info.get, Bounds.everything, Some(annId))
      within(asBob, ann.info.get, Bounds.everything)

      println("a merge (Mode.Input) and objects created by the call:")
      val f = MemoryFacts(Map(annId -> Set(bobId)))
      val e = MemoryFacts(Map(annId -> Set(carlId)))
      val forCarl = policy.session(asCarl).using(Facts.friends, f).using(Facts.editors, e)
      val diary = Diary(annId)
      forCarl.prepare(diary, mode = Mode.Input)
      println(s"  ann's diary for carl: friends ${f.calls}, editors ${e.calls} call; carl writes its title ${forCarl.on(diary).mayWrite(title)}")
      val created = Diary(annId)
      val before  = f.calls + e.calls
      forCarl.prepare(created, mode = Mode.Input, state = State.New)
      println(s"  a diary of ann's that the call creates: ${f.calls + e.calls - before} further loader calls; carl writes its title " +
        s"${forCarl.root(created, model[Diary], State.New).mayWrite(title)}, ann does ${policy.session(asAnn).root(created, model[Diary], State.New).mayWrite(title)}")

      println("what prepare refuses:")
      attempt("  a session without a loader")(policy.session(asBob).prepare(ann))
      attempt("  a loader that answers through a Future")(
        policy.session(asBob).using(Access.sharing, LaterStore(sharings)(using Platform.later)).prepare(ann))
      attempt("  nothing, an empty page and a value that is not described")(
        { val s = policy.session(asBob); s.prepare(None); s.prepare(Seq.empty); s.prepare("text"); "nothing to load" })
    }

    before()
    async(resolver, policy, viewer)

  /** A loader that answers through a `Future` (7.4): the callbacks print, one after the other. */
  private def async(resolver: PropertyResolver, policy: Policy[Caller, UUID], viewer: BoundedViewer): Future[Unit] =
    given ExecutionContext = Platform.later
    val infoModel = resolver.resolve[UserInfo]
    val infoP     = resolver.resolve[User].property("info").get
    println("=== async")
    val (ann, _, carl) = graph()
    val store = LaterStore(sharings)
    val forBob = policy.session(asBob).using(Access.sharing, store)
    def outcome(label: String)(t: Try[Any]): Try[Unit] =
      t match
        case Success(v) => println(s"$label -> $v")
        case Failure(e) => println(s"$label failed with ${e.getClass.getSimpleName}: ${e.getMessage}")
      Success(())
    forBob.prepareAsync(Seq(ann, carl)).flatMap { _ =>
      println(s"prepareAsync of ann and carl for bob: ${store.calls} loader call")
      println(s"  what bob sees of ann: ${viewer.view(forBob, ann, Bounds.everything)}")
      val forDave = policy.session(asDave).using(Access.sharing, LaterStore(sharings))
      forDave.loadAsync(Access.sharing, Seq(SharingKey(annId, "firstName"), SharingKey(annId, "lastName"))).map { _ =>
        val info = forDave.on(ann).nested(infoP, ann.info.get, infoModel, State.Existing)
        s"dave reads ann's first name ${info.mayRead(infoModel.property("firstName").get)}, " +
          s"her last name ${info.mayRead(infoModel.property("lastName").get)}"
      }
    }.transform(outcome("loadAsync of two questions for dave"))
      .flatMap { _ =>
        val sync = MemoryStore(sharings)
        val s    = policy.session(asBob).using(Access.sharing, sync)
        val f    = s.prepareAsync(ann)
        val done = f.isCompleted
        f.map(_ => s"${sync.calls} call, completed when it returned: $done").transform(outcome("a FactLoader under prepareAsync"))
      }
      .flatMap(_ => policy.session(asBob).prepareAsync(ann).transform(outcome("prepareAsync without a loader")))
      .flatMap { _ =>
        val broken = new AsyncFactLoader[SharingKey[UUID], Sharing[UUID]]:
          def load(questions: Set[SharingKey[UUID]]): Future[Map[SharingKey[UUID], Sharing[UUID]]] =
            Future.failed(IllegalStateException("[policy-tests] the store is down"))
        policy.session(asBob).using(Access.sharing, broken).prepareAsync(ann).transform(outcome("a loader whose future fails"))
      }
