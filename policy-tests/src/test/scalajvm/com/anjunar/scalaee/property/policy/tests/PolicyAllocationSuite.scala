package com.anjunar.scalaee.property.policy.tests

import java.lang.management.ManagementFactory

import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.internal.{DecisionsImpl, SessionImpl}
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.TypeToken

/** B-PP1 and B-PP2 (docs/policy/ARCHITECTURE.md 15): a decision allocates nothing, whatever its rule reads (the caller,
  * the owner, the state, the object); entering an object of a class marked shareable allocates nothing, entering any
  * other one object, the containment check included. Measured with the allocation counter of the running thread
  * (`com.sun.management.ThreadMXBean`, test code only); `main` runs in a second JVM with `-Xint` too, so that the result
  * does not depend on the JIT removing allocations. The times are information (B-PP1).
  */
object PolicyAllocationProbe:
  private val threads = ManagementFactory.getThreadMXBean.asInstanceOf[com.sun.management.ThreadMXBean]

  private val resolver = PropertyResolver()
  private val policy   = Policy.build(resolver, Access, TestReferences)(Sections.all*)

  private def model[T](using TypeToken[T]): PropertyModel[T]               = resolver.resolve[T]
  private def prop[T](name: String)(using TypeToken[T]): LogicalProperty[T] = model[T].property(name).get

  final case class Result(bytes: Long, nanos: Long, operations: Long)

  private def measure(warmUp: Int, n: Int)(body: Int => Int): Result =
    var sink = 0
    var i    = 0
    while i < warmUp do { sink += body(i); i += 1 }
    val before = threads.getCurrentThreadAllocatedBytes
    val start  = System.nanoTime()
    i = 0
    while i < n do { sink += body(i); i += 1 }
    val nanos = System.nanoTime() - start
    val bytes = threads.getCurrentThreadAllocatedBytes - before
    if sink == 42 then println("unlikely")
    Result(bytes, nanos, n.toLong)

  /** Decisions whose rules read the caller (`administrator`), the owner, the state (`whileNew || owner`), the object (a
    * `test`) and nothing (`everyone`), on decisions entered once.
    */
  def decisions(warmUp: Int, n: Int): Result =
    val (ann, _, _) = graph()
    val template    = MailTemplate()
    val session     = policy.session(asBob)
    val onAnn       = session.on(ann)
    val onNewAnn    = session.on(ann, State.New)
    val onTemplate  = session.on(template)
    val asks: Array[(ObjectDecisions, LogicalProperty[?], Boolean)] = Array(
      (onAnn, prop[User]("roles"), false),        // administrator: the caller
      (onAnn, prop[User]("emails"), false),       // owner
      (onAnn, prop[User]("nickName"), true),      // whileNew || owner, existing
      (onNewAnn, prop[User]("nickName"), true),   // whileNew || owner, new
      (onTemplate, prop[MailTemplate]("subject"), false), // stored: a test of the object
      (onAnn, prop[User]("id"), false),           // everyone, inherited from AbstractEntity
      (onAnn, prop[User]("stamp"), true)          // administrator, from a trait's section
    )
    measure(warmUp, n) { i =>
      val (d, p, write) = asks(i % asks.length)
      if (if write then d.mayWrite(p) else d.mayRead(p)) then 1 else 0
    }

  /** Entering a nested object: a tag (shareable), a user's info (inherits its owner through a scalar holder) and a
    * user's e-mail (inherits it through a list of up to 16 elements).
    */
  def entering(kind: String, warmUp: Int, n: Int): Result =
    val (ann, _, _) = graph()
    val onAnn       = policy.session(asAnn).on(ann)
    val (p, value, m): (LogicalProperty[?], AnyRef, PropertyModel[?]) = kind match
      case "shared" => (prop[User]("tags"), ann.tags(0), model[Tag])
      case "info"   => (prop[User]("info"), ann.info.get, model[UserInfo])
      case "email"  => (prop[User]("emails"), ann.emails(0), model[EMail])
    val first = m.properties.head
    measure(warmUp, n)(_ => if onAnn.nested(p, value, m, State.Existing).mayRead(first) then 1 else 0)

  /** One decisions object constructed and kept, so that no escape analysis removes it: the size of "one object" in
    * B-PP2.
    */
  def oneObject(warmUp: Int, n: Int): Result =
    val session = policy.session(asAnn).asInstanceOf[SessionImpl]
    val keep    = new Array[AnyRef](1024)
    measure(warmUp, n) { i =>
      val d = new DecisionsImpl(session, null, null, null, null, false)
      keep(i & 1023) = d
      if d.isNew then 1 else 0
    }

  def main(args: Array[String]): Unit =
    val n = args.headOption.map(_.toInt).getOrElse(100000)
    println(s"decisions ${decisions(1000, n).bytes}")
    println(s"shared ${entering("shared", 1000, n).bytes}")
    println(s"info ${entering("info", 1000, n).bytes}")
    println(s"email ${entering("email", 1000, n).bytes}")
    println(s"object ${oneObject(1000, n).bytes}")

class PolicyAllocationSuite extends munit.FunSuite:
  import PolicyAllocationProbe.*

  private def show(r: Result): String = f"${r.bytes}%d bytes, ${r.nanos.toDouble / r.operations}%.1f ns each"

  test("B-PP1: a decision allocates nothing, whatever its rule reads") {
    val r = decisions(300000, 1000000)
    println(s"[policy] B-PP1: 1,000,000 decisions: ${show(r)}")
    assert(r.bytes < 1000, s"${r.bytes} bytes over 1,000,000 decisions")
  }

  test("B-PP2: entering an object of a shareable class allocates nothing, any other one object") {
    val shared = entering("shared", 300000, 1000000)
    val info   = entering("info", 300000, 1000000)
    val email  = entering("email", 300000, 1000000)
    val one    = oneObject(300000, 1000000)
    println(s"[policy] B-PP2: 1,000,000 entries: a tag (shared) ${show(shared)}; an info ${show(info)}; an e-mail ${show(email)}; " +
      s"1,000,000 decisions objects alone ${show(one)}")
    assert(shared.bytes < 1000, s"${shared.bytes} bytes for shared decisions")
    // With the JIT, escape analysis may remove the object; it never adds one.
    assert(info.bytes <= one.bytes + 1000, s"an info: ${info.bytes} bytes, one object each: ${one.bytes}")
    assert(email.bytes <= one.bytes + 1000, s"an e-mail: ${email.bytes} bytes, one object each: ${one.bytes}")
  }

  test("B-PP1 and B-PP2 in the interpreter (-Xint): exactly nothing, and exactly one object") {
    val javaBin = java.nio.file.Paths.get(System.getProperty("java.home"), "bin", "java").toString
    val cp      = sys.props.getOrElse("scala-ee.test-classpath", fail("scala-ee.test-classpath is not set"))
    val p = new ProcessBuilder(javaBin, "-Xint", "-cp", cp, "com.anjunar.scalaee.property.policy.tests.PolicyAllocationProbe", "20000")
      .redirectErrorStream(true).start()
    val out = scala.io.Source.fromInputStream(p.getInputStream).mkString
    assertEquals(p.waitFor(), 0, out)
    val values = out.linesIterator.flatMap(l => l.split(' ') match
      case Array(k, v) if v.forall(_.isDigit) => Some(k -> v.toLong)
      case _                                  => None).toMap
    println(s"[policy] -Xint, bytes over 20,000 operations: $values")
    assertEquals(values.get("decisions"), Some(0L), out)
    assertEquals(values.get("shared"), Some(0L), out)
    assert(values("object") > 0, out)
    assertEquals(values.get("info"), values.get("object"), out)
    assertEquals(values.get("email"), values.get("object"), out)
  }
