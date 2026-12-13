package com.anjunar.scalaee.property.policy.tests

import java.lang.management.ManagementFactory

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.internal.{DecisionsImpl, SessionImpl}
import com.anjunar.scalaee.property.policy.tests.Fixture.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.TypeToken

/** B-PP1, B-PP2 and B-PP4 (docs/policy/ARCHITECTURE.md 15): a decision allocates nothing, whatever its rule reads (the
  * caller, the owner, the state, the object, a loaded sharing); entering an object of a class marked shareable allocates
  * nothing, entering any other one object, the containment check included. Measured with the allocation counter of the
  * running thread (`com.sun.management.ThreadMXBean`, test code only); `main` runs in a second JVM with `-Xint` too, so
  * that the result does not depend on the JIT removing allocations. The times are information (B-PP1); B-PP4 compares
  * two times of the same page.
  */
object PolicyAllocationProbe:
  private val threads = ManagementFactory.getThreadMXBean.asInstanceOf[com.sun.management.ThreadMXBean]

  private val resolver = PropertyResolver()
  private val policy   = Policy.build(resolver, Access, TestReferences)(Sections.all*)
  private val managedPolicy = Policy.build(resolver, Access, TestReferences)(ManagedSections.all*)

  private def model[T](using TypeToken[T]): PropertyModel[T]               = resolver.resolve[T]
  private def prop[T](name: String)(using TypeToken[T]): LogicalProperty[T] = model[T].property(name).get

  final case class Result(bytes: Long, nanos: Long, operations: Long)

  /** The round with the fewest bytes of up to three: what an operation allocates shows in every round, what the JVM
    * allocates once on this thread while it compiles shows in one (GitHub's Linux runners, 2026-12-08: 15,536 bytes in
    * one round of a million decisions, less than a byte per decision).
    */
  private def measure(warmUp: Int, n: Int)(body: Int => Int): Result =
    var sink = 0
    var i    = 0
    while i < warmUp do { sink += body(i); i += 1 }
    def round(): Result =
      val before = threads.getCurrentThreadAllocatedBytes
      val start  = System.nanoTime()
      var j      = 0
      while j < n do { sink += body(j); j += 1 }
      val nanos = System.nanoTime() - start
      Result(threads.getCurrentThreadAllocatedBytes - before, nanos, n.toLong)
    var best   = round()
    var rounds = 1
    while best.bytes > 0 && rounds < 3 do
      val next = round()
      if next.bytes < best.bytes then best = next
      rounds += 1
    if sink == 42 then println("unlikely")
    best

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

  /** Decisions of `managed` with the sharing loaded (B-PP1, A-PP4): the rows 2 to 5 of 8.2, public and private settings,
    * on decisions entered once.
    */
  def managed(warmUp: Int, n: Int): Result =
    val (ann, _, _) = graph()
    def prepared(c: Caller): PolicySession =
      val s = managedPolicy.session(c).using(Access.sharing, MemoryStore(ManagedScenarios.sharings))
      s.prepare(ann)
      s
    val forBob  = prepared(asBob)
    val forAnn  = prepared(asAnn)
    val forAnon = prepared(anonymous)
    def info(s: PolicySession)    = s.on(ann).nested(prop[User]("info"), ann.info.get, model[UserInfo], State.Existing)
    def address(s: PolicySession) = s.on(ann).nested(prop[User]("address"), ann.address.get, model[Address], State.Existing)
    val asks: Array[(ObjectDecisions, LogicalProperty[?])] = Array(
      (info(forBob), prop[UserInfo]("firstName")),  // 5: shared with bob
      (info(forBob), prop[UserInfo]("lastName")),   // 5: shared with everyone
      (info(forBob), prop[UserInfo]("birthDate")),  // 5: shared with nobody
      (address(forBob), prop[Address]("street")),   // 4: not decided, private
      (forBob.on(ann), prop[User]("nickName")),     // 4: not decided, public
      (info(forAnn), prop[UserInfo]("birthDate")),  // 2: the owner
      (info(forAnon), prop[UserInfo]("firstName")), // 3: anonymous, private
      (forAnon.on(ann), prop[User]("image"))        // 5: anonymous, public, shared with nobody
    )
    measure(warmUp, n) { i =>
      val (d, p) = asks(i % asks.length)
      if d.mayRead(p) then 1 else 0
    }

  /** A decision of an `asks` with its fact loaded: information, not a budget. The rule hands the application's functions
    * an `Asked`, and the functions return an `Option` (7.1).
    */
  def asked(warmUp: Int, n: Int): Result =
    val diary = Diary(annId)
    val s     = managedPolicy.session(asBob).using(Facts.friends, MemoryFacts(Map(annId -> Set(bobId))))
    s.prepare(diary)
    val d     = s.on(diary)
    val title = prop[Diary]("title")
    measure(warmUp, n)(_ => if d.mayRead(title) then 1 else 0)

  /** B-PP4: `prepare` of a page of `size` users, each with info, address and e-mail, in a session of its own, against the
    * walk that decides and renders the same page after it (`BoundedViewer`, the stand-in for the mapper's `write`). Medians
    * in nanoseconds per page over the rounds after the first half, which is the warm-up. It has to be long: after 300
    * rounds the JIT has not settled, both times are about four times the settled ones, and the ratio moves with the machine
    * (0.66 to 1.11 on GitHub's runners, 2026-12-12 and 13). With 20,000 rounds in all it was 0.58 to 0.62 in eight JVMs.
    */
  def prepareAgainstWalk(size: Int, rounds: Int): (Long, Long) =
    val page = (1 to size).map(i => user(uuid(2000L + i), s"u$i", "First", "Last", "2000-01-01"))
    val data = page.flatMap(u => Seq(SharingKey(u.id.get, "firstName") -> Sharing(false, Set(bobId)),
      SharingKey(u.id.get, "street") -> Sharing(true, Set.empty[java.util.UUID]))).toMap
    val viewer   = BoundedViewer(resolver, TestReferences)
    val prepares = new Array[Long](rounds)
    val walks    = new Array[Long](rounds)
    var sink     = 0
    for r <- 0 until rounds do
      val s  = managedPolicy.session(asBob).using(Access.sharing, MemoryStore(data))
      val t0 = System.nanoTime()
      s.prepare(page)
      val t1 = System.nanoTime()
      page.foreach(u => sink += viewer.view(s, u, Bounds.everything).length)
      val t2 = System.nanoTime()
      prepares(r) = t1 - t0
      walks(r) = t2 - t1
    if sink == 42 then println("unlikely")
    def median(a: Array[Long]): Long = a.drop(rounds / 2).sorted.apply((rounds - rounds / 2) / 2)
    (median(prepares), median(walks))

  /** Entering a nested object: a tag (shareable), a user's info (inherits its owner through a scalar holder) and a
    * user's e-mail (inherits it through a list of up to 16 elements).
    */
  def entering(kind: String, warmUp: Int, n: Int): Result =
    val (ann, _, _) = graph()
    val onAnn       = policy.session(asAnn).on(ann)
    val chosen: (LogicalProperty[?], AnyRef, PropertyModel[?]) = kind match
      case "shared" => (prop[User]("tags"), ann.tags(0), model[Tag])
      case "info"   => (prop[User]("info"), ann.info.get, model[UserInfo])
      case "email"  => (prop[User]("emails"), ann.emails(0), model[EMail])
    val (p, value, m) = chosen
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

  /** B-PP7 (information): `session.condition(path)` for paths of one, two and three steps, through a holder, a reference
    * and a collection, by a caller with a principal.
    */
  def conditions(warmUp: Int, n: Int): Result =
    val session = managedPolicy.session(asAnn)
    val paths: Array[PropertyPath[Any, ?]] = Array(
      PropertyPath[User](_.nickName), PropertyPath[User](_.info.get.firstName), PropertyPath[Post](_.author.get.get.nickName),
      PropertyPath[Team](_.members.each.nickName)).map(_.asInstanceOf[PropertyPath[Any, ?]])
    val keep = new Array[AnyRef](1024)
    measure(warmUp, n) { i =>
      val c = session.condition(paths(i % paths.length))
      keep(i & 1023) = c
      if c.isExact then 1 else 0
    }

  def main(args: Array[String]): Unit =
    val n = args.headOption.map(_.toInt).getOrElse(100000)
    println(s"decisions ${decisions(1000, n).bytes}")
    println(s"managed ${managed(1000, n).bytes}")
    println(s"asks ${asked(1000, n).bytes}")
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

  test("B-PP1: a decision of managed with its sharing loaded allocates nothing (A-PP4); an asks for information") {
    val r = managed(300000, 1000000)
    println(s"[policy] B-PP1, managed: 1,000,000 decisions of the rows 2 to 5: ${show(r)}")
    assert(r.bytes < 1000, s"${r.bytes} bytes over 1,000,000 decisions of managed")
    val a = asked(300000, 1000000)
    println(s"[policy] an asks with its fact loaded (information): 1,000,000 decisions: ${show(a)}, ${a.bytes / a.operations} bytes each")
  }

  test("B-PP4: prepare of a page of 50 users is cheaper than the walk that decides and renders the page") {
    val (prepare, walk) = prepareAgainstWalk(50, 20000)
    println(f"[policy] B-PP4: 50 users with info, address and e-mail, median of 10,000 rounds: prepare ${prepare / 1000.0}%.1f us, " +
      f"the walk ${walk / 1000.0}%.1f us, ratio ${prepare.toDouble / walk}%.2f")
    assert(prepare < walk, s"prepare $prepare ns, the walk $walk ns")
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

  test("B-PP7 (information): session.condition(path)") {
    val r = conditions(20000, 200000)
    println(s"[policy] B-PP7: 200,000 conditions of 4 paths (one to three steps; a holder, a reference, a collection): ${show(r)}, " +
      s"${r.bytes / r.operations} bytes each")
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
    assertEquals(values.get("managed"), Some(0L), out)
    assertEquals(values.get("shared"), Some(0L), out)
    assert(values("object") > 0, out)
    assertEquals(values.get("info"), values.get("object"), out)
    assertEquals(values.get("email"), values.get("object"), out)
  }
