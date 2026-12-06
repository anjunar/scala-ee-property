package com.anjunar.scalaee.property.policy.testkit.model

import java.util.UUID

import com.anjunar.scalaee.property.*

// The conformance kit's model (docs/policy/ARCHITECTURE.md 9.5): small, and with every shape a condition takes. An
// adapter maps it to its tables: a member owns himself, his profile is nested and inherits him, a group belongs to the
// member its leader reference names (5.8), and every setting is stored as a sharing by owner and setting name (8.3).

/** A member: owned by himself (`ownedBy(m.id)`). */
final class KitMember:
  val id        = Property[UUID](null)
  val nickName  = Property("")
  val birthDate = Property("")
  val email     = Property("")
  val profile   = Property[KitProfile](null)

/** Nested in a member, without an id of its own: it inherits the member's owner (5.5). An adapter stores it in the
  * member's row or in a table keyed by the member.
  */
final class KitProfile:
  val firstName = Property("")
  val motto     = Property("")

/** A group: owned by the member its leader names, through a reference (`ownedBy(g.leader.get.get.id)`); a group without a
  * leader has no owner (F16).
  */
final class KitGroup:
  val id     = Property[UUID](null)
  val leader = Property[KitRef[KitMember]](null)
  val name   = Property("")
  val budget = Property(0L)

/** A reference to a member, as an ORM's `Ref[T]` (5.8): `get` reaches the target, which the kit's graphs always load. An
  * adapter compares the foreign key `refId`.
  */
final class KitRef[T] private (val refId: UUID, target: T):
  def get: T = target

object KitRef:
  def to[T](id: UUID, target: T): KitRef[T] = new KitRef[T](id, target)

  /** The target, or null; never loads (the kit's `ReferenceSupport`). */
  def target(ref: KitRef[?]): AnyRef = ref.get.asInstanceOf[AnyRef]
