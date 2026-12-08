package com.anjunar.scalaee.property

import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.internal.Context

/** The containment hook (7.10, 1.1) against the five requirements of the ORM's XR-O5 (19.5), one test each, on the JVM
  * and Node.js. The conformance scenarios `containment-*` print the same on every platform; the second property of
  * `CollectionPropertySuite` checks the hooks' reports against random operation sequences.
  */
class ContainmentSuite extends munit.FunSuite:

  override def afterEach(context: AfterEach): Unit =
    assert(Context.current.isIdle, "the propagation context must be empty after every test (L-P1)")

  private final class Child(val name: String):
    val owner: Property[Option[String]] = Property(None)
    override def toString: String       = name

  private final class OwnerHook(parent: String, calls: ArrayBuffer[String]) extends Containment[Child]:
    def left(c: Child): Unit =
      calls += s"-$c"
      if c.owner.get.contains(parent) then c.owner.set(None)
    def entered(c: Child): Unit =
      calls += s"+$c"
      c.owner.set(Some(parent))

  test("(1) when: inside the call, before any listener, also inside a batch and inside a listener") {
    val calls = ArrayBuffer.empty[String]
    val seen  = ArrayBuffer.empty[String]
    val lines = ListProperty[Child]()
    lines.containment(OwnerHook("P", calls))
    val (a, b) = (Child("a"), Child("b"))
    lines.onChange(_ => seen += s"lines, a.owner=${a.owner.get}")
    a.owner.onChange((_, n) => seen += s"a.owner=$n, lines.size=${lines.size}")
    lines.add(a)
    assertEquals(seen.toList, List("lines, a.owner=Some(P)", "a.owner=Some(P), lines.size=1"))
    seen.clear()
    Property.batch {
      lines.remove(a)
      assertEquals(a.owner.get, None, "inside the batch, at once")
      assert(seen.isEmpty, "no listener inside the batch")
    }
    assertEquals(seen.toList, List("lines, a.owner=None", "a.owner=None, lines.size=0"))
    val trigger = Property(0)
    var inListener: Option[String] = Some("unset")
    trigger.onChange((_, _) => { lines.add(b); inListener = b.owner.get })
    trigger.set(1)
    assertEquals(inListener, Some("P"), "inside a listener, at once")
  }

  test("(2) what: entered and left for every mutation, every left first; nothing for a move; sets replace nothing") {
    val log  = ArrayBuffer.empty[String]
    val hook = new Containment[String]:
      def left(e: String): Unit    = log += s"-$e"
      def entered(e: String): Unit = log += s"+$e"
    def calls(body: => Any): List[String] =
      log.clear()
      body
      log.toList
    val l = ListProperty("a", "b", "c")
    l.containment(hook)
    assertEquals(calls(l.add("d")), List("+d"))
    assertEquals(calls(l.insert(0, "x")), List("+x"))
    assertEquals(calls(l(0) = "y"), List("-x", "+y"))
    assertEquals(calls(l(0) = "y"), Nil)
    assertEquals(calls(l.removeAt(0)), List("-y"))
    assertEquals(calls(l.remove("b")), List("-b"))
    assertEquals(calls(l.removeIf(_ == "c")), List("-c"), "retain is removeIf with the negated predicate")
    assertEquals(calls(l.move(0, 1)), Nil)
    assertEquals(calls(l.sortInPlace()), Nil)
    assertEquals(calls(l.setAll(Seq("d", "e"))), List("-a", "+e"))
    assertEquals(calls(l.clear()), List("-d", "-e"))
    val s = SetProperty("a")
    s.containment(hook)
    assertEquals(calls(s.add("a")), Nil, "an equal element is no change: a set replaces nothing")
    assertEquals(calls(s.setAll(Seq("b", "c"))), List("-a", "+b", "+c"))
    assertEquals(calls(s.removeIf(_ == "b")), List("-b"))
    val p = Property[Option[String]](None)
    p.containment(new Containment[Option[String]]:
      def left(o: Option[String]): Unit    = log += s"-$o"
      def entered(o: Option[String]): Unit = log += s"+$o"
    )
    assertEquals(calls(p.set(Some("z"))), List("-None", "+Some(z)"))
    assertEquals(calls(p.set(Some("z"))), Nil)
  }

  test("(3) not for hydration: fill and the loader's fill report nothing, the write after the load does") {
    val calls = ArrayBuffer.empty[String]
    val lines = ListProperty[Child]()
    lines.containment(OwnerHook("P", calls))
    val (a, b) = (Child("a"), Child("b"))
    lines.unload(() => lines.fill(Seq(a)))
    lines.add(b)
    assertEquals(calls.toList, List("+b"))
    assertEquals(a.owner.get, None)
    val later = SetProperty[Child]()
    later.containment(OwnerHook("P", calls))
    later.unload(() => later.fill(Seq(Child("c"))))
    assertEquals(computed(later().size).get, 1, "a hooked set nobody observes loads inside a derived value's body")
    assertEquals(calls.toList, List("+b"))
  }

  test("(4) the hook's own write is ordinary: notified, no load, not refused under inPropagation") {
    val calls = ArrayBuffer.empty[String]
    val lines = ListProperty[Child]()
    val a     = Child("a")
    var propagating = false
    lines.containment(new Containment[Child]:
      def left(c: Child): Unit = ()
      def entered(c: Child): Unit =
        propagating = Property.inPropagation
        c.owner.set(Some("P"))
    )
    var notified = 0
    a.owner.onChange((_, _) => notified += 1)
    val view = computed(a.owner().getOrElse("-"))
    var viewSeen = ""
    view.onChange((_, n) => viewSeen = n)
    lines.add(a)
    assert(propagating, "the operation's batch is open while the hook runs")
    assertEquals(notified, 1)
    assertEquals(viewSeen, "P")
  }

  test("(5) a holder without a hook: the write check and the context as in 1.0") {
    val plain  = ListProperty[String]()
    val hooked = ListProperty[String]()
    hooked.containment(new Containment[String]:
      def left(e: String): Unit    = ()
      def entered(e: String): Unit = ()
    )
    val body = computed {
      val r1 = try { plain.add("x"); "written" } catch case _: PropertyException => "refused"
      val r2 = try { hooked.add("y"); "written" } catch case _: PropertyException => "refused"
      (r1, r2)
    }
    assertEquals(body.get, ("written", "refused"))
    assertEquals(hooked.snapshot, Vector.empty[String], "refused before anything changed")
    val ctx    = Context.current
    val before = ctx.drainId
    plain.add("z")
    Property(0).set(1)
    assertEquals(ctx.drainId, before, "an unobserved holder without a hook starts no drain")
  }

  test("registration: one hook, not null, not on a bound property, and a hooked property cannot be bound") {
    val noop = new Containment[Any]:
      def left(e: Any): Unit    = ()
      def entered(e: Any): Unit = ()
    val l = ListProperty[Int]()
    l.containment(noop)
    intercept[PropertyException](l.containment(noop))
    intercept[NullPointerException](SetProperty[Int]().containment(null))
    val src   = Property(1)
    val bound = Property(0)
    val sub   = bound.bind(src)
    intercept[PropertyException](bound.containment(noop))
    sub.close()
    val hooked = Property(0)
    hooked.containment(noop)
    intercept[PropertyException](hooked.bind(src))
  }

  test("a failing hook: the change stays and is delivered, the throwable propagates, the rest is not reported") {
    final class Boom extends RuntimeException("boom")
    val calls = ArrayBuffer.empty[String]
    val l     = ListProperty[String]()
    l.containment(new Containment[String]:
      def left(e: String): Unit = ()
      def entered(e: String): Unit =
        calls += e
        if e == "b" then throw Boom()
    )
    var delivered = Vector.empty[String]
    l.onChange(_ => delivered = l.snapshot)
    intercept[Boom](l.addAll(Seq("a", "b", "c")))
    assertEquals(l.snapshot, Vector("a", "b", "c"))
    assertEquals(delivered, Vector("a", "b", "c"))
    assertEquals(calls.toList, List("a", "b"))
  }
