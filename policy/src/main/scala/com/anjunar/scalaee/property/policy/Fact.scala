package com.anjunar.scalaee.property.policy

import scala.concurrent.Future

/** A kind of data that rules read (docs/policy/ARCHITECTURE.md 7.1): a name, the type of a question and the type of an
  * answer. A decision never loads; a session is filled before the walk, by `prepare` or `load`, through the fact's
  * loader. Facts are compared by identity; the name appears in messages, so two facts with one name fail the build.
  */
final class Fact[Q, A](val name: String):
  require(name.nonEmpty, "[scala-ee-property-policy] a fact needs a name")

  override def toString: String = s"Fact($name)"

/** Answers the questions of one fact in memory or by a blocking call (7.1): one call for all open questions. A
  * question without an entry in the answer has no data, which a rule sees as `None`; that differs from not loaded.
  */
trait FactLoader[Q, A]:
  def load(questions: Set[Q]): Map[Q, A]

/** As [[FactLoader]], where the answer is a `Future` (Node.js, 7.4). Used by `prepareAsync` and `loadAsync` only. */
trait AsyncFactLoader[Q, A]:
  def load(questions: Set[Q]): Future[Map[Q, A]]

/** What the functions of an `asks` rule receive (7.1): the caller, his principal, the object's owner, the object and the
  * name of the property decided. The question is computed from these alone, never from another fact. An object that
  * does not exist before the call, new or not yet constructed, never reaches an `asks`: the rule is no there without
  * being called (5.2, 7.2).
  */
final class Asked[C, K] private[policy] (val caller: C, principalValue: Any, ownerValue: Any, val target: AnyRef, val property: String):
  /** The caller's principal; `None` for an anonymous caller. */
  def principal: Option[K] = if principalValue == null then None else Some(principalValue.asInstanceOf[K])

  /** The object's owner; `None` for an object without one (5.5). */
  def owner: Option[K] = if ownerValue == null then None else Some(ownerValue.asInstanceOf[K])

  override def toString: String = s"Asked($property, principal $principal, owner $owner)"
