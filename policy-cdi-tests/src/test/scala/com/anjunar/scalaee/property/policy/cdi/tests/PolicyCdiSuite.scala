package com.anjunar.scalaee.property.policy.cdi.tests

import java.util.UUID

import com.anjunar.scalaee.cdi.context.ContextNotActiveException
import com.anjunar.scalaee.cdi.spi.DeploymentException
import com.anjunar.scalaee.cdi.testkit.CdiTestKit
import com.anjunar.scalaee.property.policy.{PolicySession, Sharing, SharingKey}
import com.anjunar.scalaee.property.policy.cdi.{PolicyCaller, RequestPolicyCaller}
import com.anjunar.scalaee.property.policy.testkit.KitCaller
import com.anjunar.scalaee.property.policy.testkit.model.KitMember
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection}

/** scala-ee-property-policy-cdi (docs/policy/cdi-module.md, A-P3) on the JVM and on Node.js: the request's caller and
  * session as beans, the session's facts from a bean, one session per request behind the trait's client proxy, and the
  * failures: no caller, a caller of another type, no policy, two policies.
  */
class PolicyCdiSuite extends munit.FunSuite:
  private val ann = UUID.fromString("00000000-0000-0000-0000-00000000000a")
  private val bob = UUID.fromString("00000000-0000-0000-0000-00000000000b")

  private def described(fullName: String): ClassDescriptor[?] =
    Reflection.registry.find(fullName).getOrElse(throw new IllegalStateException("not described: " + fullName))

  private def module: Seq[ClassDescriptor[?]] =
    Seq(Reflection.of[RequestPolicyCaller], described("com.anjunar.scalaee.property.policy.cdi.PolicyBeans"))

  private def app(more: String*): CdiTestKit =
    CdiTestKit.of((module ++ more.map(n => described("com.anjunar.scalaee.property.policy.cdi.tests." + n)))*)

  private def annsMember: KitMember =
    val m = KitMember()
    m.id.set(ann)
    m.nickName.set("ann")
    m.birthDate.set("2000-01-01")
    m.email.set("ann@example.org")
    m

  /** `name r` or `name rw` for the properties the caller may read, in the model's order. */
  private def seen(session: PolicySession, target: AnyRef): String =
    session.describe(target).filter(_.read).map(a => a.property.name + (if a.write then " rw" else " r")).mkString(", ")

  /** The throwable or one of its causes whose message contains `text`. */
  private def causedBy(t: Throwable, text: String): Boolean =
    Iterator.iterate(t)(_.getCause).takeWhile(_ != null).exists(c => String.valueOf(c.getMessage).contains(text))

  override def beforeEach(context: BeforeEach): Unit = StoreSharings.reset()

  test("each request has its caller and its session; the facts come from the PolicyFacts bean") {
    StoreSharings.stored(SharingKey(ann, "nickName")) = Sharing(everyone = true, Set.empty)
    app("KitPolicyBean", "StoreSharings").run { c =>
      val member = annsMember
      c.inRequest {
        c.select[PolicyCaller].get.set(KitCaller("ann", Some(ann)))
        val session = c.select[PolicySession].get
        session.prepare(member)
        assertEquals(seen(session, member), "id r, nickName rw, birthDate r, email rw, profile r")
        assertEquals(StoreSharings.calls.size, 0, "the owner needs no sharing")
      }
      c.inRequest {
        assert(!c.select[PolicyCaller].get.isSet, "a new request has no caller")
        c.select[PolicyCaller].get.set(KitCaller("bob", Some(bob)))
        val session = c.select[PolicySession].get
        session.prepare(member)
        assertEquals(StoreSharings.calls.size, 1, "one loader call for the request's walk")
        assertEquals(StoreSharings.calls(0), Set(SharingKey(ann, "nickName"), SharingKey(ann, "birthDate")))
        assertEquals(seen(c.select[PolicySession].get, member), "id r, nickName r, profile r")
        session.prepare(member)
        assertEquals(StoreSharings.calls.size, 1, "the same session in the request: nothing is loaded twice")
      }
      c.inRequest {
        c.select[PolicyCaller].get.set(KitCaller("admin", None, administrator = true))
        val session = c.select[PolicySession].get
        session.prepare(member)
        assertEquals(StoreSharings.calls.size, 2, "a new session in a new request loads again")
        assertEquals(seen(session, member), "id r, nickName r, email r, profile r")
      }
    }
  }

  test("the session's proxy is the trait's; the caller is set once and not outside a request") {
    app("KitPolicyBean", "StoreSharings").run { c =>
      val caller = c.select[PolicyCaller].get
      assert(!caller.isInstanceOf[RequestPolicyCaller], "a client proxy of the trait, not the bean class")
      intercept[ContextNotActiveException](caller.isSet)
      c.inRequest {
        caller.set(KitCaller("ann", Some(ann)))
        val again = intercept[IllegalStateException](caller.set(KitCaller("bob", Some(bob))))
        assert(again.getMessage.contains("set already"), again.getMessage)
        intercept[IllegalArgumentException](caller.set(null))
      }
    }
  }

  test("a session used before the caller is set fails, naming the cause") {
    app("KitPolicyBean", "StoreSharings").run { c =>
      c.inRequest {
        val e = intercept[Exception](c.select[PolicySession].get.prepare(annsMember))
        assert(causedBy(e, "no caller is set for this request"), e.toString)
      }
    }
  }

  test("a caller the policy does not take fails at the session, with its class named (the JVM; Scala.js: undefined)") {
    // A failed cast is undefined behaviour on Scala.js (its default semantics), so the session cannot name it there.
    assume(System.getProperty("java.vm.name") != "Scala.js", "a ClassCastException exists on the JVM only")
    app("KitPolicyBean", "StoreSharings").run { c =>
      c.inRequest {
        c.select[PolicyCaller].get.set("ann")
        val e = intercept[Exception](c.select[PolicySession].get.prepare(annsMember))
        assert(causedBy(e, "the policy does not take the caller of this request, a java.lang.String"), e.toString)
      }
    }
  }

  test("without a PolicyFacts bean the session has no loader: prepare fails for a managed property of another's object") {
    app("KitPolicyBean").run { c =>
      c.inRequest {
        c.select[PolicyCaller].get.set(KitCaller("bob", Some(bob)))
        val e = intercept[Exception](c.select[PolicySession].get.prepare(annsMember))
        assert(causedBy(e, "the session has no loader for the fact sharing"), e.toString)
      }
    }
  }

  test("no Policy bean, or two, is a deployment problem of the session's producer") {
    val none = intercept[DeploymentException](app("StoreSharings").run(_ => ()))
    assert(
      none.problems.exists(p => p.render.contains("PolicyBeans.session(policy): unsatisfied dependency") && p.render.contains("Policy[?, ?]")),
      none.problems.map(_.render).mkString("\n")
    )
    val two = intercept[DeploymentException](app("KitPolicyBean", "SecondPolicyBean", "StoreSharings").run(_ => ()))
    assert(
      two.problems.exists(p => p.render.contains("PolicyBeans.session(policy): ambiguous dependency") && p.render.contains("SecondPolicyBean.produce")),
      two.problems.map(_.render).mkString("\n")
    )
  }
