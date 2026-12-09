package com.anjunar.scalaee.property.policy.tests.model

import java.util.UUID

import com.anjunar.scalaee.property.*

// The policy's test model (docs/policy/ARCHITECTURE.md 18.2, PP1), modelled on the application's user feature and on
// the pilot's accounts (Prop. 23.5): the members every entity inherits, a user with nested objects that inherit his
// owner, a subtype that adds members (A-PP6), a described trait with rules of its own (A-PP5), owner paths of several
// steps through holders, `Option`, plain members and a reference wrapper (A-PP1, 5.8), and an entity per kind of the
// application's rule classes (RQ11, 11.6). Dates are text, so that no platform formats them. Principals are UUIDs.

/** The members every entity inherits (the application's `AbstractEntitySchema`). */
abstract class AbstractEntity:
  val id       = Property[UUID](null)
  val version  = Property(0L)
  val created  = Property("")
  val modified = Property("")
  val links    = ListProperty[String]()
  val tenant   = Property("")

/** A described trait with a section of its own (A-PP5). */
trait Stamped:
  val stamp: Property[String]

/** Nested in a user: no member that points back to him; it inherits his owner (5.5). */
final class UserInfo extends AbstractEntity:
  val firstName = Property("")
  val lastName  = Property("")
  val birthDate = Property("")

final class Address extends AbstractEntity:
  val street  = Property("")
  val zipCode = Property("")
  val country = Property("")

final class EMail extends AbstractEntity:
  val value = Property("")

class User extends AbstractEntity with Stamped:
  val nickName  = Property("")
  val image     = Property("")
  val password  = Property("")
  val info      = Property[UserInfo](null)
  val address   = Property[Address](null)
  val manager   = Property[User](null)
  val tags      = ListProperty[Tag]()
  val emails    = ListProperty[EMail]()
  val roles     = SetProperty[String]()
  val locked    = Property(false)
  val stamp     = Property("")
  /** Derived and read-only: `writable(u.score)` does not compile. */
  val score: ReadOnlyProperty[Int] = computed { emails().size }
  /** Plain and read-only: `writable(u.handle)` compiles and fails when the policy is built. */
  val handle: String = "user"

/** A subtype with a member of its own (A-PP6): the build must find it and ask for its member. */
final class Admin extends User:
  val permissions = SetProperty[String]()

/** A reference to an entity that may not be loaded (5.8), as the ORM's `Ref[T]`: `get` reaches the target. */
final class Ref[T] private (val refId: UUID, private var loaded: Option[T]):
  def get: T = loaded.getOrElse(throw IllegalStateException("[policy-tests] reference not loaded"))
  def isLoaded: Boolean = loaded.isDefined

object Ref:
  /** The loaded target, or null; never loads (the ReferenceSupport of 5.8). */
  def target(ref: Ref[?]): AnyRef = ref.loaded.fold(null)(_.asInstanceOf[AnyRef])
  def to[T](id: UUID, target: T): Ref[T] = new Ref[T](id, Some(target))
  def unloaded[T](id: UUID): Ref[T]       = new Ref[T](id, None)

/** Owned through a holder of a user (A-PP1): `ownedBy(c.buyer.get.id)`. Its answers inherit the buyer. */
final class Commission extends AbstractEntity:
  val buyer   = Property[User](null)
  val title   = Property("")
  val price   = Property(0L)
  val answers = ListProperty[CommissionAnswer]()

final class CommissionAnswer extends AbstractEntity:
  val text = Property("")

/** Owned through an optional holder (A-PP1): `ownedBy(g.giver.get.get.id)`. */
final class Gift extends AbstractEntity:
  val giver = Property[Option[User]](None)
  val note  = Property("")

/** Owned through a plain member that is the principal (A-PP1): `ownedBy(n.authorId)`. */
final class Note(val authorId: UUID):
  val text = Property("")
  /** Qualified-private: not described, so a path to it does not resolve (5.7, the first failure). */
  private[tests] val internal = Property("")

/** Owned through a plain optional principal (A-PP1): `ownedBy(d.ownerId)`. */
final class Draft(val ownerId: Option[UUID]):
  val body = Property("")

/** Owned through a reference wrapper (5.8): `ownedBy(p.author.get.get.id)`, the second `get` the dereferencing step. */
class Post extends AbstractEntity:
  val author = Property[Ref[User]](null)
  val title  = Property("")

/** A subtype of a type with an `ownedBy` (F11): an `ownedBy` of its own fails the build. */
final class GhostPost extends Post:
  val writer = Property[User](null)

/** The application's rule classes as grants (RQ11, 11.6): one property per rule class, owned by `ownerId`. */
final class Rulebook extends AbstractEntity:
  val ownerId                  = Property[UUID](null)
  val defaultRule              = Property("")
  val defaultWritableRule      = Property("")
  val administratorRule        = Property("")
  val accountAdministratorRule = Property("")
  val administratorOnlyRule    = Property("")
  val administratorReadOnly    = Property("")
  val administratorSecretRule  = Property("")
  val administratorCreateRule  = Property("")
  val mailTemplateIdentityRule = Property("")
  val publicCreateRule         = Property("")
  val operatorAdministrator    = Property("")
  val operatorReadOnlyRule     = Property("")
  val operatorSecretRule       = Property("")
  val moduleOfferRule          = Property("")
  val moduleOfferIdentityRule  = Property("")
  val ownerRule                = Property("")
  val ownerOrAdministratorRule = Property("")
  val privateOwnerRule         = Property("")
  val grantReadRule            = Property("")

/** `GroupBuyerRule` and `GroupRecordRule`: a seat of a group, owned by its buyer. */
final class GroupSeat extends AbstractEntity:
  val buyer       = Property[User](null)
  val seats       = Property(0)
  val contactName = Property("")

/** A class whose rules read the caller alone and whose properties hold nothing that inherits an owner: its
  * decisions are shared per session and state (F14, B-PP2).
  */
final class Tag extends AbstractEntity:
  val label = Property("")

/** A generic class: `rules[Box[User]]` and `rules[Box[Post]]` are two sections for one class (5.3, F21). */
final class Box[T]:
  val content = Property[Option[T]](None)

/** `MailTemplateStoredRule`: readable where the template is stored, a `test` on `builtIn`. */
final class MailTemplate extends AbstractEntity:
  val builtIn = Property(false)
  val subject = Property("")

/** `AudioLibraryRule`: writable by administrators where the medium belongs to the library (`visibility` set). */
final class Audio extends AbstractEntity:
  val name       = Property("")
  val visibility = Property[String](null)

/** `VideoLibraryRule`, the same test on another class. */
final class VideoAsset extends AbstractEntity:
  val name       = Property("")
  val visibility = Property[String](null)

/** The blog's row class (PP2, 8.1): no entity, owned by its author, and it shows his `nickName` under the user's own
  * setting, as `BlogPostAuthorSummary` does in the application.
  */
final class AuthorSummary(val authorId: UUID):
  val nickName = Property("")

/** A class whose rules read facts of the application's own (PP2, 7.1): read by the writer's friends, the title written by
  * his editors.
  */
final class Diary(val writerId: UUID):
  val title = Property("")
  val text  = Property("")

/** A team (PP3, 9.1): owned by its leader through a reference (5.8); its members own themselves, so the owner of a
  * member's property lies beyond a collection, where a condition cannot name it.
  */
final class Team extends AbstractEntity:
  val leader  = Property[Ref[User]](null)
  val members = ListProperty[User]()
  val name    = Property("")

/** A writer's shelf (the stack's F-C4-15): objects with rules in plain members, a Scala collection, an array, a map and
  * an `Option` of a collection, not holders, as a service's root (`Application(modules: Vector[ApplicationModule])`)
  * or a DTO holds them; `prepare` walks their elements as it walks a holder's (7.2).
  */
final class Shelf(val writerId: UUID):
  var diaries: Vector[Diary]          = Vector.empty
  var pinned: Array[Diary]            = Array.empty
  var byDay: Map[String, Diary]       = Map.empty
  var later: Option[Seq[Diary]]       = None
  var marks: Array[Int]               = Array.empty
