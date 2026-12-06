package com.anjunar.scalaee.property.policy.testkit

import java.util.UUID

import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.testkit.model.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.{ClassDescriptor, TypeToken}

/** The kit's caller: a member (or nobody) and whether he is an administrator. */
final case class KitCaller(name: String, member: Option[UUID], administrator: Boolean = false)

/** The kit's vocabulary (5.1): principal the member's id, one caller rule, one test. */
object KitAccess extends PolicyDsl[KitCaller, UUID]:
  def principal(caller: KitCaller): Option[UUID] = caller.member
  val administrator = caller("administrator")(_.administrator)

  /** Opaque in a condition (9.2): it reads the object. */
  val funded = test[KitGroup]("funded")((_, g) => g.budget.get > 0)

/** The kit's settings (8.1): their names are what an adapter stores. */
object KitSettings:
  val nickName  = Managed("nickName", public = true)
  val birthDate = Managed("birthDate")
  val firstName = Managed("firstName")
  val motto     = Managed("motto", public = true)
  val all       = Vector(nickName, birthDate, firstName, motto)

/** `KitRef` declared to the policy (5.8). */
object KitReferences extends ReferenceSupport:
  def isReference(cls: ClassDescriptor[?]): Boolean = cls.runtimeClass eq classOf[KitRef[?]]
  def dereference: String                           = "get"
  def target(reference: AnyRef): AnyRef | Null      = KitRef.target(reference.asInstanceOf[KitRef[?]])

/** The kit's policy: every kind of node of 9.2 occurs in its conditions, `!` over a caller rule and over a test included.
  */
object KitPolicy:
  import KitAccess.*

  val members: TypeRules[KitCaller, UUID] = rules[KitMember] { m =>
    ownedBy(m.id)
    readable(m.id)
    readable(m.nickName, managed(KitSettings.nickName)); writable(m.nickName, owner)
    readable(m.birthDate, managed(KitSettings.birthDate))
    readable(m.email, owner || administrator); writable(m.email, owner)
    readable(m.profile)
  }

  val profiles: TypeRules[KitCaller, UUID] = rules[KitProfile] { p =>
    readable(p.firstName, managed(KitSettings.firstName)); writable(p.firstName, owner)
    readable(p.motto, !administrator && managed(KitSettings.motto) || owner)
  }

  val groups: TypeRules[KitCaller, UUID] = rules[KitGroup] { g =>
    ownedBy(g.leader.get.get.id)
    readable(g.id)
    readable(g.leader)
    readable(g.name); writable(g.name, owner || administrator)
    readable(g.budget, administrator || owner && funded); writable(g.budget, administrator && !funded)
  }

  def build(resolver: PropertyResolver): Policy[KitCaller, UUID] =
    Policy.build(resolver, KitAccess, KitReferences)(members, profiles, groups)

/** A root type of the kit, whose rows an adapter selects: its rows in a world and a row's id. */
sealed abstract class KitRoot[E](val name: String)(using val token: TypeToken[E]):
  def rows(world: KitWorld): Vector[E]
  def id(row: E): UUID

object KitRoot:
  object Members extends KitRoot[KitMember]("members"):
    def rows(world: KitWorld): Vector[KitMember] = world.members
    def id(row: KitMember): UUID                 = row.id.get

  object Groups extends KitRoot[KitGroup]("groups"):
    def rows(world: KitWorld): Vector[KitGroup] = world.groups
    def id(row: KitGroup): UUID                 = row.id.get

/** A path the kit asks a condition for, from a root, for reading or writing. */
final case class KitPath[E](root: KitRoot[E], path: PropertyPath[E, ?], mode: Mode):
  def render: String = s"${path.render} (${if mode == Mode.Write then "writing" else "reading"})"

object KitPaths:
  val all: Vector[KitPath[?]] = Vector(
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.nickName), Mode.Read),
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.nickName), Mode.Write),
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.birthDate), Mode.Read),
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.email), Mode.Read),
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.profile.get.firstName), Mode.Read),
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.profile.get.firstName), Mode.Write),
    KitPath(KitRoot.Members, PropertyPath[KitMember](_.profile.get.motto), Mode.Read),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.name), Mode.Read),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.name), Mode.Write),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.budget), Mode.Read),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.budget), Mode.Write),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.leader.get.get.nickName), Mode.Read),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.leader.get.get.birthDate), Mode.Read),
    KitPath(KitRoot.Groups, PropertyPath[KitGroup](_.leader.get.get.profile.get.firstName), Mode.Read)
  )
