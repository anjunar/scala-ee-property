package com.anjunar.scalaee.property.policy.cdi.tests

import java.util.UUID

import scala.collection.mutable

import com.anjunar.scalaee.cdi.inject.{Produces, Singleton}
import com.anjunar.scalaee.property.policy.{FactLoader, Policy, PolicySession, Sharing, SharingKey}
import com.anjunar.scalaee.property.policy.cdi.PolicyFacts
import com.anjunar.scalaee.property.policy.testkit.{KitAccess, KitCaller, KitPolicy}
import com.anjunar.scalaee.property.resolution.PropertyResolver

// The application's side of a deployment with scala-ee-property-policy-cdi (docs/policy/cdi-module.md): its one policy,
// built from the conformance kit's vocabulary and sections, and its store's sharings as the session's fact loader.

/** The application's policy, `@Singleton` as docs/policy/ARCHITECTURE.md 11.4 has it. */
@Singleton object KitPolicyBean:
  val resolver: PropertyResolver           = PropertyResolver()
  val policy: Policy[KitCaller, UUID]      = KitPolicy.build(resolver)
  @Produces @Singleton def produce: Policy[KitCaller, UUID] = policy

/** A second policy: two are a deployment problem of the session's producer. */
@Singleton object SecondPolicyBean:
  @Produces @Singleton def produce: Policy[KitCaller, UUID] = KitPolicyBean.policy

/** The store's sharings (the vocabulary's fact `sharing`), bound to each request's session; the loader's calls are
  * recorded, one set of questions per call. A question without a stored sharing is answered "shared with nobody".
  */
@Singleton object StoreSharings extends PolicyFacts:
  val stored: mutable.Map[SharingKey[UUID], Sharing[UUID]] = mutable.Map.empty
  val calls: mutable.ArrayBuffer[Set[SharingKey[UUID]]]    = mutable.ArrayBuffer.empty

  private val loader = new FactLoader[SharingKey[UUID], Sharing[UUID]]:
    def load(questions: Set[SharingKey[UUID]]): Map[SharingKey[UUID], Sharing[UUID]] =
      calls += questions
      questions.iterator.map(q => q -> stored.getOrElse(q, Sharing(everyone = false, Set.empty))).toMap

  def bind(session: PolicySession): Unit =
    val _ = session.using(KitAccess.sharing, loader)

  def reset(): Unit =
    stored.clear()
    calls.clear()
