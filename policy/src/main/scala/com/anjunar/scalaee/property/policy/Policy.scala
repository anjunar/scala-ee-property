package com.anjunar.scalaee.property.policy

import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.property.policy.internal.{Builder, Compiled, SessionImpl}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.ClassDescriptor

/** A compiled policy (docs/policy/ARCHITECTURE.md 5.7, 6.1): immutable after `build`, shared by all threads. What
  * belongs to a request is a [[PolicySession]].
  */
final class Policy[C, K] private[policy] (private[policy] val compiled: Compiled, dsl: PolicyDsl[C, K]):
  /** A session for one caller and one request (6.1); nothing is evaluated until it is asked. */
  def session(caller: C): PolicySession = new SessionImpl(compiled, caller, dsl.principal(caller).getOrElse(null))

  /** The compiled policy, one line per class and property, classes sorted by name, properties in the model's order,
    * with the class each rule comes from where it is not the line's own (6.3). An application pins it as a golden file.
    */
  def describe: String = compiled.describe

  /** The classes among `classes` that are outside the policy: neither they nor a base type has a section, so every
    * access to them is refused (5.7). The mapper's bridge compares it with the bound classes at startup (11.2).
    */
  def coverage(classes: Iterable[ClassDescriptor[?]]): Seq[Uncovered] = compiled.coverage(classes)

object Policy:
  /** Resolves every path of `sections` through `resolver`, compiles them into a table per class, and checks them (5.7):
    * every failure of one build is reported together in one [[PolicyException]]. `references` declares the reference
    * wrappers whose dereferencing step an owner path passes (5.8).
    */
  def build[C, K](resolver: PropertyResolver, dsl: PolicyDsl[C, K], references: ReferenceSupport = ReferenceSupport.none)(
      sections: TypeRules[C, K]*
  ): Policy[C, K] =
    new Policy[C, K](Builder.build(resolver, dsl, references, sections), dsl)

/** A class outside the policy, and why (5.7). */
final case class Uncovered(cls: ClassDescriptor[?], reason: String)

/** One caller's decisions for one request (6.1, 6.2): one per caller and request, confined to it. It holds the caller,
  * his principal and the answers of the caller's rules; it holds no object of the application beyond a call.
  */
trait PolicySession:
  /** Enters the root of a walk: `target` may be `null` for an object the caller is about to create (5.6). `owner` is the
    * owner of an object whose type has no `ownedBy` (5.5); an object whose type has one finds its owner itself.
    */
  def root(target: AnyRef | Null, model: PropertyModel[?], state: State = State.Existing, owner: Option[Any] = None): ObjectDecisions

  /** As `root`, with the model of `target`'s own class, found through Reflection's registry (6.2). */
  def on(target: AnyRef, state: State = State.Existing, owner: Option[Any] = None): ObjectDecisions

  /** Why the decisions for `property` came out as they did: the rule, where it comes from, and the leaves that were
    * evaluated (6.3). For logs and tests, never for a response.
    */
  def explain(decisions: ObjectDecisions, property: LogicalProperty[?]): String

/** The decisions for one object entered by a walk (6.2): the object, its state and its owner. */
trait ObjectDecisions:
  /** May the caller read `property` of this object? */
  def mayRead(property: LogicalProperty[?]): Boolean

  /** May the caller write `property` of this object? What a write allows is the mapper's table (JM 11.1). */
  def mayWrite(property: LogicalProperty[?]): Boolean

  /** Enters `value`, held by `property` of this object: its owner is its own (`ownedBy`), or this object's where this
    * object holds it before the call or it is new (5.5, F10). `value` may be `null` for an object not yet constructed.
    */
  def nested(property: LogicalProperty[?], value: AnyRef | Null, model: PropertyModel[?], state: State): ObjectDecisions

  /** `mayRead` for a one-step path, for callers without a model: `session.on(user).mayRead(PropertyPath[User](_.image))`. */
  def mayRead[E, V](path: PropertyPath[E, V]): Boolean

  /** `mayWrite` for a one-step path. */
  def mayWrite[E, V](path: PropertyPath[E, V]): Boolean

/** A policy that cannot be built (5.7, 14.3): every problem of one build, each naming the type, the property and the
  * cause, never a value.
  */
final class PolicyException(val problems: Seq[String], message: String) extends RuntimeException(message)
