package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import scala.concurrent.{ExecutionContext, Future}

import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}

/** The application's settings (docs/policy/ARCHITECTURE.md 8.1, 12.2): their names are stored data. `number` is left
  * out, since the test model's address has none.
  */
object Profile:
  val nickName  = Managed("nickName", public = true)
  val image     = Managed("image", public = true)
  val firstName = Managed("firstName")
  val lastName  = Managed("lastName")
  val birthDate = Managed("birthDate")
  val street    = Managed("street")
  val zipCode   = Managed("zipCode")
  val country   = Managed("country")
  val all       = Seq(nickName, image, firstName, lastName, birthDate, street, zipCode, country)

/** Facts of the test application's own (7.1): an owner's friends and his editors. */
object Facts:
  val friends = Fact[UUID, Set[UUID]]("friends")
  val editors = Fact[UUID, Set[UUID]]("editors")

/** The policy of phase PP2: PP1's sections, with the user feature's sections as in 12.2 (managed visibility), the blog's
  * row class and a class whose rules read facts of the application's own.
  */
object ManagedSections:
  import Access.*

  private val own = whileNew || owner

  val friendsOnly: Rule[Caller] = asks(Facts.friends)(_.owner)((asked, answer) => asked.principal.exists(p => answer.exists(_.contains(p))))
  val editor: Rule[Caller]      = asks(Facts.editors)(_.owner)((asked, answer) => asked.principal.exists(p => answer.exists(_.contains(p))))

  val users: TypeRules[Caller, UUID] = rules[User] { u =>
    ownedBy(u.id)
    default(write = own)
    readable(u.nickName, managed(Profile.nickName))
    readable(u.image, managed(Profile.image))
    readable(u.info)
    readable(u.address)
    readable(u.manager)
    readable(u.tags)
    readable(u.emails, owner); writable(u.emails, nobody)
    writable(u.password, owner)
    readable(u.roles, administrator); writable(u.roles, administrator)
    hidden(u.locked)
    readable(u.score)
    readable(u.handle)
  }

  /** Nested in a user: his owner is theirs (5.5); today's visibility of the inherited members (2.3, F7). */
  val infos: TypeRules[Caller, UUID] = rules[UserInfo] { i =>
    default(write = own)
    readable(i.id, owner)
    hidden(i.version); hidden(i.created); hidden(i.modified); hidden(i.links)
    readable(i.firstName, managed(Profile.firstName))
    readable(i.lastName, managed(Profile.lastName))
    readable(i.birthDate, managed(Profile.birthDate))
  }

  val addresses: TypeRules[Caller, UUID] = rules[Address] { a =>
    default(write = own)
    readable(a.street, managed(Profile.street))
    readable(a.zipCode, managed(Profile.zipCode))
    readable(a.country, managed(Profile.country))
  }

  /** The row class shares the user's setting `nickName` (8.1): both grants name `Profile.nickName`. */
  val summaries: TypeRules[Caller, UUID] = rules[AuthorSummary] { s =>
    ownedBy(s.authorId)
    readable(s.authorId)
    readable(s.nickName, managed(Profile.nickName))
  }

  /** Rules on facts of the application's own (7.1): the title is written by the writer or his editors. */
  val diaries: TypeRules[Caller, UUID] = rules[Diary] { d =>
    ownedBy(d.writerId)
    readable(d.writerId)
    readable(d.title, owner || friendsOnly); writable(d.title, owner || editor)
    readable(d.text, owner || friendsOnly); writable(d.text, owner)
  }

  val all: Seq[TypeRules[Caller, UUID]] =
    Sections.all.filterNot(s => (s eq Sections.users) || (s eq Sections.infos) || (s eq Sections.addresses)) ++
      Seq(users, infos, addresses, summaries, diaries)

/** A store in memory (8.3): one call per `load`, answering every question asked; it counts calls and questions. */
final class MemoryStore(var data: Map[SharingKey[UUID], Sharing[UUID]] = Map.empty) extends FactLoader[SharingKey[UUID], Sharing[UUID]]:
  var calls                                   = 0
  var asked: Vector[Set[SharingKey[UUID]]]    = Vector.empty
  def load(questions: Set[SharingKey[UUID]]): Map[SharingKey[UUID], Sharing[UUID]] =
    calls += 1
    asked :+= questions
    data.filter((k, _) => questions(k))

  /** The questions of the last call, sorted, owners by name. */
  def lastAsked: String =
    asked.lastOption.fold("none")(qs => qs.toSeq.map(k => s"${Fixture.nameOf(k.owner)}.${k.setting}").sorted.mkString(", "))

/** A loader of a fact of the application's own, in memory, counting calls. */
final class MemoryFacts[Q, A](var data: Map[Q, A]) extends FactLoader[Q, A]:
  var calls                 = 0
  var asked: Vector[Set[Q]] = Vector.empty
  def load(questions: Set[Q]): Map[Q, A] =
    calls += 1
    asked :+= questions
    data.filter((k, _) => questions(k))

  /** The questions of the last call, sorted, principals by name. */
  def lastAsked: String = asked.lastOption.fold("none")(_.toSeq.map(Fixture.nameOf).sorted.mkString(", "))

/** A store whose answer arrives later, through a `Future` (7.4): on Node.js after the current turn. */
final class LaterStore(data: Map[SharingKey[UUID], Sharing[UUID]])(using later: ExecutionContext)
    extends AsyncFactLoader[SharingKey[UUID], Sharing[UUID]]:
  var calls = 0
  def load(questions: Set[SharingKey[UUID]]): Future[Map[SharingKey[UUID], Sharing[UUID]]] =
    calls += 1
    Future(data.filter((k, _) => questions(k)))

/** `ManagedRule.isVisible` of the application (anjunar-stack 38b80ce8,
  * `features/user/domain/src/main/scala/com/anjunar/stack/user/ManagedRule.scala`), written down from its source case by
  * case: `instance` is whether the object exists, `caller` the authenticated user's id, `owner` the id of
  * `instance.owner()`, `row` the stored `ManagedProperty` as `visibleForAll` and the ids of `users`.
  * `defaultVisibleForAll` is `ManagedProperty.defaultVisibleForAll`: `nickName` and `image`.
  */
object ManagedRuleToday:
  def defaultVisibleForAll(propertyName: String): Boolean = propertyName == "nickName" || propertyName == "image"

  def isVisible(instance: Boolean, caller: Option[UUID], owner: Option[UUID], propertyName: String,
                row: Option[(Boolean, Set[UUID])]): Boolean =
    val authenticated  = caller.isDefined
    val defaultVisible = defaultVisibleForAll(propertyName)
    if !instance || (!authenticated && !defaultVisible) then false
    else if owner.isEmpty then false
    else if authenticated && caller == owner then true
    else
      row match
        case None                        => defaultVisible
        case Some((visibleForAll, users)) => visibleForAll || (authenticated && users.contains(caller.get))

  /** Whether `isVisible` reaches the stored row: past its first three cases. */
  def readsRow(instance: Boolean, caller: Option[UUID], owner: Option[UUID], propertyName: String): Boolean =
    val authenticated = caller.isDefined
    instance && (authenticated || defaultVisibleForAll(propertyName)) && owner.isDefined && !(authenticated && caller == owner)

/** A walk that decides as the mapper's write does (JM 11.1), within bounds: it reads a property where `mayRead` allows
  * and descends into its value; it renders what it read. A stand-in for the mapper in PP2, where the bridge (J5b) does
  * not exist yet.
  */
final class BoundedViewer(resolver: PropertyResolver, references: ReferenceSupport):
  private val viewer = Viewer(resolver)

  def view(session: PolicySession, root: AnyRef, within: Bounds, owner: Option[Any] = None): String =
    val model = viewer.modelOf(root).get
    obj(session.root(root, model, State.Existing, owner), model, root, within.tree, 0)

  /** The same walk from decisions already entered, below the node of the bounds `node`: a merge's comparison of a subtree
    * it may not write (JM 9.2, refinement 1).
    */
  def view(d: ObjectDecisions, target: AnyRef, node: Bounds.Node): String = obj(d, viewer.modelOf(target).get, target, node, 0)

  private def obj(d: ObjectDecisions, model: PropertyModel[Any], target: AnyRef, node: Bounds.Node, depth: Int): String =
    model.properties.flatMap { p =>
      node.select(p.name) match
        case null => None
        case below =>
          if !d.mayRead(p) then None
          else
            val shown = p match
              case s: LogicalProperty.Scalar[Any] => value(d, p, s.get(target), below, depth)
              case l: LogicalProperty.ListOf[Any] => l.instance(target).iterator.map(value(d, p, _, below, depth)).mkString("[", ",", "]")
              case s: LogicalProperty.SetOf[Any]  => s.instance(target).iterator.map(value(d, p, _, below, depth)).toSeq.sorted.mkString("[", ",", "]")
              case m: LogicalProperty.MapOf[Any]  => m.instance(target).iterator.map((k, v) => s"$k:${value(d, p, v, below, depth)}").mkString("{", ",", "}")
              case x: LogicalProperty.Plain[Any]  => value(d, p, x.get(target), below, depth)
            Some(s"${p.name}:$shown")
    }.mkString("{", ",", "}")

  private def value(holder: ObjectDecisions, p: LogicalProperty[?], v: Any, node: Bounds.Node, depth: Int): String = v match
    case null      => "null"
    case s: String => "\"" + s + "\""
    case u: UUID   => Fixture.nameOf(u)
    case Some(x)   => value(holder, p, x, node, depth)
    case None      => "none"
    case r: Ref[?] =>
      (Ref.target(r), node.select(references.dereference)) match
        case (null, _)        => "ref(not loaded)"
        case (_, null)        => "ref"
        case (target, below)  => "ref" + value(holder, p, target, below, depth)
    case r: AnyRef =>
      viewer.modelOf(r) match
        case Some(m) if depth < 4 => obj(holder.nested(p, r, m, State.Existing), m, r, node, depth + 1)
        case Some(_)              => "..."
        case None                 => r.toString
    case other => other.toString
