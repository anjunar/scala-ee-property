package com.anjunar.scalaee.property.policy

import scala.concurrent.Future

import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.property.policy.internal.{Builder, Compiled, Conditions, SessionImpl}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.ClassDescriptor
import com.anjunar.scalaee.reflection.annotation.reflect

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

  /** The resolver the policy was built with: every path of the policy is a property of its model. A consumer that
    * binds the policy to its own paths, such as the mapper's bridge, checks at startup that it uses the same one
    * (XR-PP1 point 7, F13).
    */
  def resolver: PropertyResolver = compiled.resolver

  /** The reference interpreter (9.5): whether `condition` holds on `root`, an object in memory of the condition's root
    * type, with `sharings` as the store's answers by owner and setting. It defines what each node means; an adapter's
    * translation must select the same rows. It reads owner paths as the decisions do: stored values, `Option` looked
    * through, a declared reference's loaded target; a path that yields no value gives no owner (F16). An opaque
    * condition has no answer on a row and throws; its `strict` form has one.
    */
  def holds[E](condition: Condition[E], root: E, sharings: SharingKey[K] => Option[Sharing[K]]): Boolean =
    Conditions.holds(compiled, condition, root, sharings.asInstanceOf[SharingKey[Any] => Option[Sharing[Any]]])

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
  *
  * Described by Reflection (`@reflect`), so that a producer can make one request-scoped behind CDI's client proxy (11.4,
  * A-PP3), as the mapper's `AccessControl`.
  */
@reflect trait PolicySession:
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

  /** Gives the session the loader of `fact` (7.1), usually bound to the request's database session; returns the session,
    * so that `policy.session(caller).using(Access.sharing, store)` reads as one expression. A fact no rule of the policy
    * reads is accepted and never loaded.
    */
  def using[Q, A](fact: Fact[Q, A], loader: FactLoader[Q, A]): PolicySession

  /** As `using`, with a loader that answers through a `Future`: for `prepareAsync` and `loadAsync` (7.4). */
  def using[Q, A](fact: Fact[Q, A], loader: AsyncFactLoader[Q, A]): PolicySession

  /** What a decision does that needs a fact nobody loaded (7.3); `OnMissing.Fail` until it is set. Returns the session. */
  def onMissing(mode: OnMissing): PolicySession

  /** Collects and loads what deciding on `root` will ask (7.2): one walk beside the engine's models, within `within`,
    * through the properties whose rules for `mode` are yes or open, then one loader call per fact with open questions
    * (B-PP3). `root` is an object, or a collection or array of them (a page); each is entered as `on` enters it, with
    * `state` and `owner`. An object already visited with the same owner and state is skipped; one reached under
    * another owner is walked again (5.5, F3). A second `prepare` loads only what is still open. It decides nothing.
    * Every loader it calls must be a `FactLoader`.
    */
  def prepare(root: Any, within: Bounds = Bounds.everything, mode: Mode = Mode.Read, state: State = State.Existing,
              owner: Option[Any] = None): Unit

  /** As `prepare`, with loaders of either kind: the walk happens before the call returns, the loading when the future
    * completes (7.4). The loaders of all facts are called at once.
    */
  def prepareAsync(root: Any, within: Bounds = Bounds.everything, mode: Mode = Mode.Read, state: State = State.Existing,
                   owner: Option[Any] = None): Future[Unit]

  /** Loads the questions of `fact` that are not loaded yet, for a caller that knows them (7.2): one loader call. */
  def load[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Unit

  /** As `load`, with a loader of either kind (7.4). */
  def loadAsync[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Future[Unit]

  /** Drops what the session loaded of `fact` (8.3): for a request that changes a setting and then decides again. */
  def forget(fact: Fact[?, ?]): Unit

  /** The description of one object for its caller (10): per property of its model, in the model's order, the decisions
    * for `state` and, where the caller is the object's owner and the read rule names a setting, the way to it. It takes
    * the parameters of `on`, since an object that inherits its owner has none of its own where the description starts
    * at it (F18). It decides as `mayRead` and `mayWrite` do, with the facts the session has.
    */
  def describe(target: AnyRef, state: State = State.Existing, owner: Option[Any] = None): Seq[PropertyAccess]

  /** How many accesses `OnMissing.Deny` refused for a fact that was not loaded (7.3, R-PP6). */
  def misses: Int

  /** The rows of `path`'s root type on which this session's caller may read (`Mode.Read`) or write (`Mode.Write`) the
    * property the path ends at (9.1): the conjunction of the rules of every property along the path, each with the
    * owner the decisions would find, computed from the types alone, with no object and no query. The caller's rules
    * are answered by the session; `whileNew` is never on a stored row; `test`, `asks` and the two limits of 9.1 are
    * opaque. Simplified as it is built (9.2). The dereferencing step of a declared reference wrapper asks no rule.
    */
  def condition[E, V](path: PropertyPath[E, V], mode: Mode = Mode.Read): Condition[E]

/** The decisions for one object entered by a walk (6.2): the object, its state and its owner. Described like
  * [[PolicySession]], whose methods return it.
  */
@reflect trait ObjectDecisions:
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

  /** The description of this object for the session's caller, as `session.describe` (10). */
  def describe: Seq[PropertyAccess]

/** A policy that cannot be built (5.7, 14.3): every problem of one build, each naming the type, the property and the
  * cause, never a value.
  */
final class PolicyException(val problems: Seq[String], message: String) extends RuntimeException(message)

/** A decision that needs a fact nobody loaded, under `OnMissing.Fail` (7.3, 14.3): the fact's name, the question, and
  * the type and property that asked.
  */
final class FactNotLoaded(val fact: String, val question: Any, val property: String, message: String) extends RuntimeException(message)
