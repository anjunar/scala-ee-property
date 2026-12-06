package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.internal.DecisionsImpl
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.Out.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassKind, Reflection, Type, TypeToken}

/** The policy's conformance program (docs/policy/ARCHITECTURE.md 18.4, phases PP1 and PP2, the latter in
  * `ManagedScenarios`): one log per scenario, compared with policy-tests/golden/ on HotSpot, in a native image and on
  * Node.js after fastLinkJS and fullLinkJS. ASCII only.
  */
object Main:
  def main(args: Array[String]): Unit =
    val resolver = PropertyResolver()
    val policy   = Policy.build(resolver, Access, TestReferences)(Sections.all*)
    val viewer   = Viewer(resolver)
    def model[T](using TypeToken[T]): PropertyModel[T] = resolver.resolve[T]
    def prop[T](name: String)(using TypeToken[T]): LogicalProperty[T] = model[T].property(name).get
    def ownerOf(d: ObjectDecisions): String = nameOf(d.asInstanceOf[DecisionsImpl].owner)

    section("assumptions") {
      println("A-PP1, the owner paths as built:")
      Seq(model[Commission], model[Gift], model[Note], model[Draft], model[Post]).foreach { m =>
        val t = policy.compiled.tableOf(m.descriptor)
        println(s"  ${m.descriptor.name}: ownedBy ${t.ownerPath.text}")
      }
      println("A-PP1, owners read from objects:")
      val (ann, bob, carl) = graph()
      val s = policy.session(asAdmin)
      val commission = Commission(); commission.buyer.set(ann)
      println(s"  a commission bought by ann: ${ownerOf(s.on(commission))}")
      println(s"  a commission without buyer: ${ownerOf(s.on(Commission()))}")
      val gift = Gift(); gift.giver.set(Some(bob))
      println(s"  a gift given by Some(bob): ${ownerOf(s.on(gift))}; by None: ${ownerOf(s.on(Gift()))}")
      println(s"  a note by carl: ${ownerOf(s.on(Note(carlId)))}")
      println(s"  a draft of Some(ann): ${ownerOf(s.on(Draft(Some(annId))))}; of None: ${ownerOf(s.on(Draft(None)))}")
      val post = Post(); post.author.set(Ref.to(bobId, bob))
      val unloaded = Post(); unloaded.author.set(Ref.unloaded[User](bobId))
      println(s"  a post with a loaded reference to bob: ${ownerOf(s.on(post))}; with an unloaded one: ${ownerOf(s.on(unloaded))}")
      println(s"  a ghost post inherits Post's path: ${ownerOf(s.on({ val g = GhostPost(); g.author.set(Ref.to(annId, ann)); g }))}")
      println("A-PP5, a section for a trait:")
      val user = model[User]
      println(s"  User's linearisation lists Stamped: ${user.descriptor.baseTypes.exists(_.show.endsWith("Stamped"))}")
      val stamp = policy.compiled.tableOf(user.descriptor).entry(user.property("stamp").get)
      println(s"  User.stamp: read ${stamp.read.shown}, write ${stamp.write.shown}")
      println(s"  ann reads her stamp: ${policy.session(asAnn).on(ann).mayRead(user.property("stamp").get)}; " +
        s"writes it: ${policy.session(asAnn).on(ann).mayWrite(user.property("stamp").get)}; " +
        s"admin writes it: ${policy.session(asAdmin).on(ann).mayWrite(user.property("stamp").get)}")
      println("A-PP6, described subtypes:")
      val subtypes = Reflection.registry.subtypesOf(using new TypeToken[Any](Type.Class(user.descriptor.id))).map(_.name).sorted
      println(s"  of User: ${subtypes.mkString(", ")}")
      val entities = Reflection.registry.subtypesOf(using new TypeToken[Any](Type.Class(model[UserInfo].descriptor.baseTypes
        .flatMap(_.classSymbol).find(_.value.endsWith("AbstractEntity#")).get))).map(_.name).sorted
      println(s"  of AbstractEntity: ${entities.mkString(", ")}")
      attempt("  a policy without rules[Admin]")(Policy.build(resolver, Access, TestReferences)(Sections.all.filterNot(_ eq Sections.admins)*))
    }

    section("describe") {
      println(policy.describe)
    }

    // The pilot's four scenarios (E-P64) on the module.
    section("pilot-model") {
      val user = model[User]
      val id   = user.property("id").get
      val e    = policy.compiled.tableOf(user.descriptor).entry(id)
      println(s"User.id: declared in ${id.member.declaringClass.name}, read ${e.read.shown}")
      val v = policy.compiled.tableOf(model[UserInfo].descriptor).entry(model[UserInfo].property("version").get)
      println(s"UserInfo.version: ${v.read.shown}, the subtype's hidden ends the inherited readable")
      val helper = Access.rules[User] { u => entityMembers(u) }
      expect("the generic helper's paths for User are the selector's",
        helper.grants.map(_.path) == PropertyPath.all[User](_.id, _.version, _.created, _.modified, _.links, _.tenant))
      expect("the base section's paths are AbstractEntity's, unequal to User's",
        Sections.entities.grants.head.path != PropertyPath[User](_.id) &&
          Sections.entities.grants.head.path == PropertyPath[AbstractEntity](_.id))
    }

    section("pilot-view") {
      val (ann, _, _) = graph()
      for caller <- Seq(asAnn, asBob, asAdmin, anonymous) do println(s"${caller.name}: ${viewer.view(policy.session(caller), ann)}")
    }

    section("pilot-write") {
      val (ann, bob, _) = graph()
      def write(caller: Caller, target: AnyRef, name: String, value: Any): String =
        val m = viewer.modelOf(target).get
        val p = m.property(name).get
        if !policy.session(caller).on(target).mayWrite(p) then "refused"
        else
          p match
            case s: LogicalProperty.Scalar[Any] => s.set(target, value); "written"
            case other                          => s"allowed; a ${other.kindName} property is changed by its own operations"
      attempt("ann sets her nickName")(write(asAnn, ann, "nickName", "annie"))
      attempt("bob sets ann's nickName")(write(asBob, ann, "nickName", "bob"))
      attempt("admin sets ann's nickName (owner is the owner alone, 5.2)")(write(asAdmin, ann, "nickName", "admin"))
      attempt("ann sets her id")(write(asAnn, ann, "id", bobId))
      attempt("ann sets her password, write-only")(write(asAnn, ann, "password", "s3cret"))
      attempt("ann reads her password")(policy.session(asAnn).on(ann).mayRead(prop[User]("password")))
      val infoP = prop[User]("info")
      val birth = prop[UserInfo]("birthDate")
      def nestedWrite(caller: Caller): String =
        val info = policy.session(caller).on(ann).nested(infoP, ann.info.get, model[UserInfo], State.Existing)
        if info.mayWrite(birth) then { birth.asInstanceOf[LogicalProperty.Scalar[Any]].set(ann.info.get, "1980-02-04"); "written" }
        else "refused"
      attempt("ann sets her birth date, nested")(nestedWrite(asAnn))
      attempt("bob sets ann's birth date, nested")(nestedWrite(asBob))
      attempt("admin sets ann's roles")(write(asAdmin, ann, "roles", Set("x")))
      println(s"ann's nickName ${ann.nickName.get}, password ${ann.password.get}, birth date ${ann.info.get.birthDate.get}; bob's nickName ${bob.nickName.get}")
    }

    section("pilot-failures") {
      import Access.*
      // the pilot's failures in a section that decides nothing else: its problem, and how many properties stay undecided
      def problem(label: String)(sections: TypeRules[Caller, UUID]*): Unit =
        try { Policy.build(resolver, Access, TestReferences)(sections*); println(s"$label: built") }
        catch
          case e: PolicyException =>
            val (undecided, problems) = e.problems.partition(_.contains(" (declared in "))
            println(s"$label: ${problems.mkString("; ")} (and ${undecided.size} properties not decided)")
      problem("writable on a read-only plain member")(rules[User] { u => writable(u.handle) })
      problem("a rule two steps deep")(rules[User] { u => readable(u.info.get.firstName) })
      problem("the same rules twice")((Sections.all :+ Sections.users)*)
    }

    section("failures") {
      import Access.*
      def only(label: String)(sections: TypeRules[Caller, UUID]*): Unit =
        try
          Policy.build(resolver, Access, TestReferences)(sections*)
          println(s"$label: built")
        catch case e: PolicyException => println(s"$label:\n${e.problems.map("  " + _).mkString("\n")}")
      // each row of the table of 5.7, alone in a small policy where the rest is complete
      // decides every member of a commission, so that a row shows its own problem only
      inline def decideRest(inline c: Commission)(using Grants): Unit = { default(read = nobody, write = nobody); entityMembers(c) }
      // The DSL rejects a member Reflection does not describe at compile time (PolicyCompileSuite); a framework that has
      // names at run time builds the path from steps, and the build refuses it.
      def byName(name: String) = Grant(GrantKind.Read, PropertyPath.fromSteps(summon[TypeToken[Note]], PathStep.Member(name)), Rule.Everyone)
      only("a path that does not resolve")(
        TypeRules[Caller, UUID](Access, summon[TypeToken[Note]], List(byName("authorId"), byName("text"), byName("internal")), Nil, Nil))
      only("a grant of more than one step")(rules[Commission] { c => decideRest(c); readable(c.buyer.get.nickName) })
      only("writable on a property that cannot be written")(rules[Note] { n => readable(n.authorId); writable(n.authorId); readable(n.text) })
      only("two sections for one type")(Sections.notes, Sections.notes)
      only("two sections for one generic class")(rules[Box[User]] { b => readable(b.content) }, rules[Box[Post]] { b => readable(b.content) })
      only("two entries for one property and access")(rules[Note] { n => readable(n.authorId); readable(n.text); hidden(n.text) })
      only("a test of another type")(rules[Note] { n => readable(n.authorId); readable(n.text, stored) })
      only("an owner path through a collection")(rules[Commission] { c => decideRest(c); ownedBy(c.answers.each.id) })
      only("an ownedBy in a subtype of a type that has one (F11)")((Sections.all.filterNot(_ eq Sections.ghostPosts) :+
        rules[GhostPost] { g => ownedBy(g.writer.get.id); readable(g.writer) })*)
      only("a class that is not described")(rules[Caller] { c => readable(c.name) })
      only("a section of another vocabulary object")(Other.notes.asInstanceOf[TypeRules[Caller, UUID]])
      only("two ownedBy and two defaults")(rules[Note] { n =>
        ownedBy(n.authorId); ownedBy(n.authorId); default(read = everyone, write = owner); default(read = nobody)
      })
      only("a property nobody decided")(rules[Note] { n => ownedBy(n.authorId); readable(n.authorId) })
      only("a subtype without rules")(Sections.all.filterNot(_ eq Sections.admins)*)
      only("a default that states one access decides nothing (F5)")(rules[Note] { n => default(write = owner); readable(n.authorId) })
      only("a default that states both decides (5.7)")(rules[Note] { n => default(read = owner, write = owner); readable(n.authorId) })
      only("all problems of one build together")(rules[Note] { n => readable(n.authorId); writable(n.authorId) },
        rules[Commission] { c => decideRest(c); readable(c.buyer.get.nickName) }, rules[Caller] { c => readable(c.name) })
      // without a ReferenceSupport, Ref is an ordinary class and its `get` a member that computes its value
      try { Policy.build(resolver, Access)(Sections.all*); println("a step through a reference wrapper that is not declared: built") }
      catch case e: PolicyException => println(s"a step through a reference wrapper that is not declared:\n${e.problems.map("  " + _).mkString("\n")}")
    }

    section("rule-classes") {
      // RQ11: each of the application's rule classes as grants, for every caller, on an existing and a new object
      val book = Rulebook(); book.ownerId.set(annId)
      val m    = model[Rulebook]
      def letters(f: Caller => Boolean): String = callers.map(c => if f(c) then "y" else "-").mkString
      println("callers: anonymous, ann (the owner), bob, admin, operator")
      m.properties.filter(p => p.name.endsWith("Rule") || p.name.endsWith("ReadOnly") || p.name.endsWith("Administrator")).foreach { p =>
        val read  = letters(c => policy.session(c).on(book).mayRead(p))
        val write = letters(c => policy.session(c).on(book).mayWrite(p))
        val wNew  = letters(c => policy.session(c).root(book, m, State.New).mayWrite(p))
        println(f"  ${p.name}%-26s read $read  write $write  write new $wNew")
      }
      val (ann, bob, _) = graph()
      val commission = Commission(); commission.buyer.set(ann); commission.title.set("a portrait")
      println(s"  CommissionBuyerRule  read ${letters(c => policy.session(c).on(commission).mayRead(prop[Commission]("title")))}")
      val seat = GroupSeat(); seat.buyer.set(bob)
      println(s"  GroupBuyerRule       read ${letters(c => policy.session(c).on(seat).mayRead(prop[GroupSeat]("seats")))}")
      println(s"  GroupRecordRule      read ${letters(c => policy.session(c).on(seat).mayRead(prop[GroupSeat]("contactName")))}" +
        s"  write ${letters(c => policy.session(c).on(seat).mayWrite(prop[GroupSeat]("contactName")))}")
      val storedT = MailTemplate(); val builtIn = MailTemplate(); builtIn.builtIn.set(true)
      println(s"  MailTemplateStoredRule read, stored ${letters(c => policy.session(c).on(storedT).mayRead(prop[MailTemplate]("subject")))}" +
        s", built in ${letters(c => policy.session(c).on(builtIn).mayRead(prop[MailTemplate]("subject")))}")
      val inLibrary = Audio(); inLibrary.visibility.set("library"); val outside = Audio()
      println(s"  AudioLibraryRule     write, in the library ${letters(c => policy.session(c).on(inLibrary).mayWrite(prop[Audio]("name")))}" +
        s", outside ${letters(c => policy.session(c).on(outside).mayWrite(prop[Audio]("name")))}" +
        s", not yet constructed ${letters(c => policy.session(c).root(null, model[Audio], State.New).mayWrite(prop[Audio]("name")))}")
      val video = VideoAsset(); video.visibility.set("library")
      println(s"  VideoLibraryRule     write, in the library ${letters(c => policy.session(c).on(video).mayWrite(prop[VideoAsset]("name")))}" +
        s", outside ${letters(c => policy.session(c).on(VideoAsset()).mayWrite(prop[VideoAsset]("name")))}")
    }

    section("owners") {
      val (ann, bob, _) = graph()
      val infoP    = prop[User]("info")
      val addressP = prop[User]("address")
      val emailsP  = prop[User]("emails")
      val street   = prop[Address]("street")
      val forBob   = policy.session(asBob)
      def enter(s: PolicySession, holder: User, p: LogicalProperty[?], value: AnyRef, state: State): ObjectDecisions =
        s.on(holder).nested(p, value, viewer.modelOf(value).get, state)
      println(s"ann's info under ann: ${ownerOf(enter(forBob, ann, infoP, ann.info.get, State.Existing))}")
      println(s"bob's address under bob: ${ownerOf(enter(forBob, bob, addressP, bob.address.get, State.Existing))}")
      // F10: bob's document places ann's address under bob; bob does not hold it, so it has no owner there
      val stolen = enter(forBob, bob, addressP, ann.address.get, State.Existing)
      println(s"ann's address placed under bob: ${ownerOf(stolen)}; bob may write its street: ${stolen.mayWrite(street)}")
      println(s"bob's own address: bob may write its street: ${enter(forBob, bob, addressP, bob.address.get, State.Existing).mayWrite(street)}")
      println(s"a new address under bob: ${ownerOf(enter(forBob, bob, addressP, Address(), State.New))}; not yet constructed: " +
        ownerOf(forBob.on(bob).nested(addressP, null, model[Address], State.New)))
      println(s"an existing address under a new user: ${ownerOf(forBob.root(bob, model[User], State.New).nested(addressP, bob.address.get, model[Address], State.Existing))}")
      // a collection: elements by identity; above 16 elements one identity set per collection and call
      val many = (1 to 40).map { i => val m = EMail(); m.value.set(s"m$i"); m }
      many.foreach(ann.emails.add)
      val forAnn = policy.session(asAnn).on(ann)
      println(s"ann's 21st e-mail: ${ownerOf(forAnn.nested(emailsP, many(20), model[EMail], State.Existing))}; " +
        s"her first: ${ownerOf(forAnn.nested(emailsP, ann.emails(0), model[EMail], State.Existing))}; " +
        s"bob's under ann: ${ownerOf(forAnn.nested(emailsP, bob.emails(0), model[EMail], State.Existing))}")
      // F16: an owner path that yields no value means no owner; F21: an anonymous caller is nobody's owner
      val nobodys = User()
      println(s"a user without id: ${ownerOf(policy.session(asAnn).on(nobodys))}; ann reads its e-mails: " +
        policy.session(asAnn).on(nobodys).mayRead(emailsP))
      println(s"anonymous reads ann's e-mails: ${policy.session(anonymous).on(ann).mayRead(emailsP)}; ann does: " +
        policy.session(asAnn).on(ann).mayRead(emailsP))
      // a root that inherits its owner: whoever starts the walk there says whose it is (5.5)
      println(s"ann's info as a root without owner: ${ownerOf(policy.session(asAnn).on(ann.info.get))}; with ann: " +
        ownerOf(policy.session(asAnn).on(ann.info.get, owner = Some(annId))))
      // a reference entered at its position with its target: held through the reference (5.8, XR-PP1 point 6)
      val post = Post(); post.author.set(Ref.to(bobId, bob))
      val authorP = prop[Post]("author")
      println(s"a post's author entered through the reference: ${ownerOf(policy.session(asBob).on(post).nested(authorP, bob, model[User], State.Existing))}")
    }

    section("tests") {
      // F17: a test on an object that does not exist yet is no, without calling the function
      var calls = 0
      val counted = Access.test[MailTemplate]("counted")((_, _) => { calls += 1; true })
      import Access.*
      val p = Policy.build(resolver, Access, TestReferences)(rules[MailTemplate] { t => readable(t.builtIn); readable(t.subject, counted) },
        Sections.entities, Sections.users, Sections.stamped, Sections.admins, Sections.infos, Sections.addresses,
        Sections.emails, Sections.commissions, Sections.answers, Sections.gifts, Sections.posts, Sections.ghostPosts,
        Sections.rulebooks, Sections.seats, Sections.tags, Sections.audios, Sections.videos, Sections.teams)
      val subject = prop[MailTemplate]("subject")
      println(s"not yet constructed: ${p.session(asAnn).root(null, model[MailTemplate], State.New).mayRead(subject)}, calls $calls")
      println(s"constructed: ${p.session(asAnn).root(MailTemplate(), model[MailTemplate], State.New).mayRead(subject)}, calls $calls")
      // a caller rule is evaluated once per session
      var asked = 0
      val countedCaller = Access.caller("counted")(_ => { asked += 1; true })
      val q = Policy.build(resolver, Access, TestReferences)(rules[MailTemplate] { t => readable(t.builtIn, countedCaller); readable(t.subject, countedCaller) },
        Sections.entities, Sections.users, Sections.stamped, Sections.admins, Sections.infos, Sections.addresses,
        Sections.emails, Sections.commissions, Sections.answers, Sections.gifts, Sections.posts, Sections.ghostPosts,
        Sections.rulebooks, Sections.seats, Sections.tags, Sections.audios, Sections.videos, Sections.teams)
      val session = q.session(asAnn)
      (1 to 5).foreach(_ => session.on(MailTemplate()).mayRead(subject))
      session.on(MailTemplate()).mayRead(prop[MailTemplate]("builtIn"))
      println(s"a caller rule asked by 6 decisions in one session: evaluated $asked time(s); in a second session: " +
        s"${q.session(asAnn).on(MailTemplate()).mayRead(subject)}, evaluated $asked time(s)")
    }

    section("explain") {
      val (ann, _, _) = graph()
      val forBob = policy.session(asBob)
      println(forBob.explain(forBob.on(ann), prop[User]("nickName")))
      println(forBob.explain(forBob.on(ann), prop[User]("emails")))
      println(forBob.explain(forBob.on(ann), prop[User]("locked")))
      val forAdmin = policy.session(asAdmin)
      println(forAdmin.explain(forAdmin.on(ann), prop[User]("password")))
      println(forAdmin.explain(forAdmin.root(null, model[Audio], State.New), prop[Audio]("name")))
      println(forAdmin.explain(forAdmin.on(Note(annId)), prop[User]("nickName")))
      println(forAdmin.explain(forAdmin.on(Box[User]()), prop[Box[User]]("content")))
    }

    section("coverage") {
      // the model's classes, as a mapper binds them; Ref's companion object is described too, and is no class to bind
      val described = Reflection.registry.classes.filter(c =>
        c.fullName.startsWith("com.anjunar.scalaee.property.policy.tests.model.") && c.kind != ClassKind.Object)
      println(s"${described.size} described classes of the model; outside the policy:")
      policy.coverage(described).sortBy(_.cls.name).foreach(u => println(s"  ${u.cls.name}: ${u.reason}"))
    }

    section("sharing") {
      // F14: decisions shared per class and state only where neither the object nor its owner can matter
      val shared = policy.compiled.tables.filter(_.shareable).map(_.name).sorted
      println(s"classes whose decisions are shared: ${shared.mkString(", ")}")
      val (ann, _, _) = graph()
      val s = policy.session(asBob)
      val tagsP = prop[User]("tags")
      val t1 = Tag(); val t2 = Tag()
      val d1 = s.on(ann).nested(tagsP, t1, model[Tag], State.Existing)
      val d2 = s.on(ann).nested(tagsP, t2, model[Tag], State.Existing)
      expect("two tags entered in one session share one decisions object", d1 eq d2)
      expect("a new tag has another", !(s.on(ann).nested(tagsP, Tag(), model[Tag], State.New) eq d1))
      expect("two users do not share", !(s.on(ann) eq s.on(User())))
      println(s"bob reads a tag's label: ${d1.mayRead(prop[Tag]("label"))}, writes it: ${d1.mayWrite(prop[Tag]("label"))}")
    }

    // phase PP2: managed visibility, facts, prepare; phase PP3: conditions (ConditionScenarios); the asynchronous
    // scenario of PP2 last (ManagedScenarios)
    Platform.finish(ManagedScenarios.run(resolver, () => ConditionScenarios.run(resolver)))

/** A second vocabulary object of the same types: its sections are refused by a policy built with `Access` (F21). */
object Other extends PolicyDsl[Caller, UUID]:
  def principal(caller: Caller): Option[UUID] = caller.user
  val notes: TypeRules[Caller, UUID] = rules[Note] { n => ownedBy(n.authorId); readable(n.authorId); readable(n.text) }
