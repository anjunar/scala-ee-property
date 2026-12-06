package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.tests.model.*

/** The test application's caller (5.1): an immutable value, built once per request after authentication. */
final case class Caller(name: String, user: Option[UUID], roles: Set[String] = Set.empty, operator: Boolean = false)

/** The vocabulary object (5.1): caller `Caller`, principal `UUID`, and the application's three caller rules. */
object Access extends PolicyDsl[Caller, UUID]:
  def principal(caller: Caller): Option[UUID] = caller.user
  val administrator = caller("administrator")(_.roles("Administrator"))
  val operator      = caller("operator")(c => c.roles("Administrator") && c.operator)
  val member        = caller("member")(_.user.isDefined)

  // The application's three tests (11.6): they read the object, so on an object that does not exist yet they are no
  // without being called (F17).
  val stored       = test[MailTemplate]("stored")((_, t) => !t.builtIn.get)
  val audioLibrary = test[Audio]("library")((_, a) => a.visibility.get != null)
  val videoLibrary = test[VideoAsset]("library")((_, v) => v.visibility.get != null)

/** The members every entity inherits, for the generic helper of 11.6: an inline method whose parameter is the
  * section's own, so that its paths start there (A-PP1).
  */
inline def entityMembers[E <: AbstractEntity](inline e: E)(using g: Grants): Unit =
  import Access.*
  readable(e.id); readable(e.version); readable(e.created); readable(e.modified); readable(e.links)
  hidden(e.tenant)

/** The test application's policy: every class of the model decided (5.7). */
object Sections:
  import Access.*

  private val own = whileNew || owner

  val entities: TypeRules[Caller, UUID] = rules[AbstractEntity] { e => entityMembers(e) }

  /** A section for a described trait (A-PP5): it applies to `User`, which implements it. */
  val stamped: TypeRules[Caller, UUID] = rules[Stamped] { s =>
    readable(s.stamp)
    writable(s.stamp, administrator)
  }

  val users: TypeRules[Caller, UUID] = rules[User] { u =>
    ownedBy(u.id)                                // a user belongs to himself
    default(write = own)                         // writing of what is decided below; decides nothing itself (5.7)
    readable(u.nickName)
    readable(u.image)
    readable(u.info)
    readable(u.address)
    readable(u.manager)
    readable(u.tags)
    readable(u.emails, owner); writable(u.emails, nobody)
    writable(u.password, owner)                  // write-only: never read
    readable(u.roles, administrator); writable(u.roles, administrator)
    hidden(u.locked)
    readable(u.score)
    readable(u.handle)
  }

  /** A subtype (A-PP6): its own member, the rest inherited from `User`. */
  val admins: TypeRules[Caller, UUID] = rules[Admin] { a =>
    readable(a.permissions, administrator)
    writable(a.permissions, administrator)
  }

  /** Nested in a user: his owner is theirs (5.5). Today's visibility of the inherited members (2.3, 12.2). */
  val infos: TypeRules[Caller, UUID] = rules[UserInfo] { i =>
    default(write = own)
    readable(i.id, owner)
    hidden(i.version); hidden(i.created); hidden(i.modified); hidden(i.links)
    readable(i.firstName)
    readable(i.lastName)
    readable(i.birthDate, owner)
  }

  val addresses: TypeRules[Caller, UUID] = rules[Address] { a =>
    default(write = own)
    readable(a.street, owner)
    readable(a.zipCode)
    readable(a.country)
  }

  val emails: TypeRules[Caller, UUID] = rules[EMail] { m =>
    default(write = own)
    readable(m.value, owner)
  }

  /** `CommissionBuyerRule`: owned by the buyer, through a holder of the user (A-PP1). */
  val commissions: TypeRules[Caller, UUID] = rules[Commission] { c =>
    ownedBy(c.buyer.get.id)
    readable(c.buyer, administrator || owner); writable(c.buyer, whileNew)
    readable(c.title, administrator || owner); writable(c.title, own)
    readable(c.price, administrator || owner); writable(c.price, administrator)
    readable(c.answers, administrator || owner); writable(c.answers, own)
  }

  /** Nested in a commission: the buyer is the answer's owner (5.5). */
  val answers: TypeRules[Caller, UUID] = rules[CommissionAnswer] { a =>
    readable(a.text, administrator || owner); writable(a.text, own)
  }

  /** Through an optional holder (A-PP1). */
  val gifts: TypeRules[Caller, UUID] = rules[Gift] { g =>
    ownedBy(g.giver.get.get.id)
    readable(g.giver)
    readable(g.note, owner); writable(g.note, owner)
  }

  /** Through a plain member that is the principal (A-PP1). */
  val notes: TypeRules[Caller, UUID] = rules[Note] { n =>
    ownedBy(n.authorId)
    readable(n.authorId)
    readable(n.text, owner); writable(n.text, owner)
  }

  /** Through a plain optional principal (A-PP1). */
  val drafts: TypeRules[Caller, UUID] = rules[Draft] { d =>
    ownedBy(d.ownerId)
    readable(d.ownerId, owner)
    readable(d.body, owner); writable(d.body, own)
  }

  /** Through a reference wrapper (5.8): the second `get` is `Ref`'s dereferencing step. */
  val posts: TypeRules[Caller, UUID] = rules[Post] { p =>
    ownedBy(p.author.get.get.id)
    readable(p.author)
    readable(p.title); writable(p.title, own)
  }

  val ghostPosts: TypeRules[Caller, UUID] = rules[GhostPost] { g =>
    readable(g.writer)
  }

  /** The application's rule classes as grants (RQ11, the table of 11.6), one property each. */
  val rulebooks: TypeRules[Caller, UUID] = rules[Rulebook] { r =>
    ownedBy(r.ownerId)
    readable(r.ownerId, administrator)
    readable(r.defaultRule)                                                          // DefaultRule
    readable(r.defaultWritableRule); writable(r.defaultWritableRule)                 // DefaultWritableRule
    readable(r.administratorRule); writable(r.administratorRule, administrator)      // AdministratorRule
    readable(r.accountAdministratorRule)                                             // AccountAdministratorRule
    writable(r.accountAdministratorRule, administrator)
    readable(r.administratorOnlyRule, administrator)                                 // AdministratorOnlyRule
    writable(r.administratorOnlyRule, administrator)
    readable(r.administratorReadOnly, administrator)                                 // AdministratorReadOnlyRule
    writable(r.administratorSecretRule, administrator)                               // AdministratorSecretRule
    readable(r.administratorCreateRule)                                              // AdministratorCreateRule
    writable(r.administratorCreateRule, whileNew && administrator)
    readable(r.mailTemplateIdentityRule)                                             // MailTemplateIdentityRule
    writable(r.mailTemplateIdentityRule, whileNew && administrator)
    readable(r.publicCreateRule); writable(r.publicCreateRule, whileNew || administrator) // PublicCreateRule
    readable(r.operatorAdministrator); writable(r.operatorAdministrator, operator)    // OperatorAdministratorRule
    readable(r.operatorReadOnlyRule, operator)                                       // OperatorReadOnlyRule
    writable(r.operatorSecretRule, operator)                                         // OperatorSecretRule
    readable(r.moduleOfferRule, administrator); writable(r.moduleOfferRule, operator) // ModuleOfferRule
    readable(r.moduleOfferIdentityRule, administrator)                               // ModuleOfferIdentityRule
    writable(r.moduleOfferIdentityRule, whileNew && operator)
    readable(r.ownerRule); writable(r.ownerRule, own)                                // OwnerRule
    readable(r.ownerOrAdministratorRule)                                             // OwnerOrAdministratorRule
    writable(r.ownerOrAdministratorRule, own || administrator)
    readable(r.privateOwnerRule, owner)                                              // PrivateOwnerRule
    readable(r.grantReadRule, administrator || owner)                                // GrantReadRule
  }

  /** `GroupBuyerRule` and `GroupRecordRule`. */
  val seats: TypeRules[Caller, UUID] = rules[GroupSeat] { s =>
    ownedBy(s.buyer.get.id)
    readable(s.buyer, administrator || owner)
    readable(s.seats, administrator || owner)                                        // GroupBuyerRule
    readable(s.contactName, administrator || owner); writable(s.contactName, administrator) // GroupRecordRule
  }

  /** Rules of the caller alone: shared decisions (F14). */
  val tags: TypeRules[Caller, UUID] = rules[Tag] { t =>
    readable(t.label); writable(t.label, administrator)
  }

  /** `MailTemplateStoredRule`: a `test` on the object. */
  val templates: TypeRules[Caller, UUID] = rules[MailTemplate] { t =>
    readable(t.builtIn, administrator)
    readable(t.subject, stored); writable(t.subject, administrator)
  }

  /** `AudioLibraryRule`. */
  val audios: TypeRules[Caller, UUID] = rules[Audio] { a =>
    readable(a.name); writable(a.name, administrator && audioLibrary)
    readable(a.visibility); writable(a.visibility, administrator)
  }

  /** `VideoLibraryRule`. */
  val videos: TypeRules[Caller, UUID] = rules[VideoAsset] { v =>
    readable(v.name); writable(v.name, administrator && videoLibrary)
    readable(v.visibility); writable(v.visibility, administrator)
  }

  /** Added for PP3 (9.1): owned through a reference; the owner of a member's property lies beyond a collection. */
  val teams: TypeRules[Caller, UUID] = rules[Team] { t =>
    ownedBy(t.leader.get.get.id)
    readable(t.leader)
    readable(t.members, member)
    readable(t.name); writable(t.name, owner || administrator)
  }

  val all: Seq[TypeRules[Caller, UUID]] = Seq(entities, stamped, users, admins, infos, addresses, emails, commissions,
    answers, gifts, notes, drafts, posts, ghostPosts, rulebooks, seats, tags, templates, audios, videos, teams)
