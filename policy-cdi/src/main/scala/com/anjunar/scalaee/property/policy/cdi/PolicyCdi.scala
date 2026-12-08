package com.anjunar.scalaee.property.policy.cdi

import com.anjunar.scalaee.cdi.context.RequestScoped
import com.anjunar.scalaee.cdi.inject.{Instance, Produces, Singleton}
import com.anjunar.scalaee.property.policy.{Policy, PolicySession}
import com.anjunar.scalaee.reflection.annotation.reflect

// scala-ee-property-policy-cdi (docs/policy/cdi-module.md; the Anjunar stack plan's A-P3, Q-PP9): the beans an
// application on Scala EE CDI would otherwise write for the policy (docs/policy/ARCHITECTURE.md 11.4): the caller of the
// request, and the request's session from the application's one `Policy` bean, its caller and its fact loaders. The
// mapper's access control over the session is the mapper's (its bridge, XR-PP-C1).

/** The caller of the current request: set once by the application's authentication (a filter, an identity store),
  * read by the request's [[PolicySession]]. A request-scoped bean of this module, reached through this trait's client
  * proxy. Untyped, since a generic bean class must be `@Dependent` (CDI S 3.1): the application's `Policy[C, K]` decides
  * what it accepts. On the JVM a caller of another type fails when the session is made, with its class named; on
  * Scala.js a failed cast is undefined behaviour, so there the authentication has to set the policy's type. A request
  * without a signed-in user sets the caller the policy's DSL gives an anonymous one.
  */
@reflect trait PolicyCaller:
  /** The caller; an `IllegalStateException` while none is set. */
  def get: Any

  /** Whether the caller of this request is set. */
  def isSet: Boolean

  /** Sets the caller of this request, once: a second call is an `IllegalStateException`, `null` an
    * `IllegalArgumentException`. The session is made at its first use, so the caller has to be set before it.
    */
  def set(caller: Any): Unit

/** What a request's session needs besides its caller: the loaders of the vocabulary's facts and the mode for a missing
  * fact (docs/policy/ARCHITECTURE.md 7). Every bean of this type binds its facts to each new session, in no defined
  * order: `session.using(Access.sharing, store.sharings)`. Its scope is the application's; a loader bound to the
  * request's database session is a request-scoped bean or reaches one.
  */
@reflect trait PolicyFacts:
  def bind(session: PolicySession): Unit

/** The bean behind [[PolicyCaller]]: one per request. */
@reflect @RequestScoped final class RequestPolicyCaller extends PolicyCaller:
  private var caller: Any      = null
  private var present: Boolean = false

  def get: Any =
    if !present then
      throw new IllegalStateException(
        "[scala-ee-property-policy-cdi] no caller is set for this request: the authentication sets PolicyCaller before the policy's session is used"
      )
    caller

  def isSet: Boolean = present

  def set(c: Any): Unit =
    if c == null then throw new IllegalArgumentException("[scala-ee-property-policy-cdi] the caller is null")
    if present then throw new IllegalStateException("[scala-ee-property-policy-cdi] the caller of this request is set already")
    caller = c
    present = true

  override def toString: String = if present then s"PolicyCaller($caller)" else "PolicyCaller(not set)"

/** The request's [[PolicySession]]: `policy.session(caller)`, then every [[PolicyFacts]] bean's `bind`. The
  * application declares its one `Policy[C, K]` bean, usually `@Produces @Singleton`; none or two are a deployment
  * problem of the injection point below.
  */
@reflect @Singleton object PolicyBeans:
  @Produces @RequestScoped
  def session(policy: Policy[?, ?], caller: PolicyCaller, facts: Instance[PolicyFacts]): PolicySession =
    val c = caller.get
    val session =
      try policy.asInstanceOf[Policy[Any, Any]].session(c)
      catch
        case e: ClassCastException =>
          throw new IllegalStateException(
            s"[scala-ee-property-policy-cdi] the policy does not take the caller of this request, a ${c.getClass.getName}: " +
              "PolicyCaller has to hold the caller type of the application's Policy bean",
            e
          )
    facts.foreach(_.bind(session))
    session
