package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.*

/** Layer L1 of 22.1: white-box tests of nodes, versions, marking, the queue and the context, on the JVM and Node.js. */
class CoreSuite extends munit.FunSuite:

  override def afterEach(context: AfterEach): Unit =
    assert(Context.current.isIdle, "the propagation context must be empty after every test (L-P1)")

  test("the version moves on effective writes only (5.1, 6.3)") {
    val p  = Property(1)
    val v0 = p.node.version
    p.set(1)
    assertEquals(p.node.version, v0)
    p.set(2)
    assertEquals(p.node.version, v0 + 1)
    p.modify(_ + 1)
    assertEquals(p.node.version, v0 + 2)
    assertEquals(p.get, 3)
  }

  test("a write nobody observes starts no drain (6.3, B-P2)") {
    val ctx    = Context.current
    val before = ctx.drainId
    val p      = Property(0)
    var i      = 0
    while i < 100 do
      p.set(i)
      i += 1
    assertEquals(ctx.drainId, before)
    val q = Property(0)
    q.onChange((_, _) => ())
    q.set(1)
    assertEquals(ctx.drainId, before + 1)
  }

  test("a cold derived value holds no subscription; registering makes the chain hot, closing cold (L-P2, 5.3)") {
    val p  = Property(1)
    val c1 = computed { p() + 1 }
    val c2 = computed { c1() * 2 }
    assertEquals(c2.get, 4)
    assertEquals(p.node.dependentCount, 0)
    assertEquals(c1.node.dependentCount, 0)
    assert(!c1.node.hot && !c2.node.hot)
    val s = c2.onChange((_, _) => ())
    assert(c1.node.hot && c2.node.hot)
    assertEquals(p.node.dependentCount, 1)
    assertEquals(c1.node.dependentCount, 1)
    s.close()
    assert(!c1.node.hot && !c2.node.hot)
    assertEquals(p.node.dependentCount, 0)
    assertEquals(c1.node.dependentCount, 0)
    assertEquals(p.node.records, null)
  }

  test("closing the only observer of a computed cycle releases its sources (L-P2, 5.3)") {
    val gate   = Property(true)
    val (a, b) = computedCycle(gate)
    val s      = a.onInvalidate(() => ())
    intercept[CycleException](a.get)
    assertEquals(gate.node.dependentCount, 1)

    s.close()
    assert(!a.node.hot && !b.node.hot)
    assertEquals(gate.node.dependentCount, 0)
    assertEquals(a.node.dependentCount, 0)
    assertEquals(b.node.dependentCount, 0)

    val resumed = a.onInvalidate(() => ())
    gate.set(false)
    assertEquals(a.get, 0)
    resumed.close()
  }

  test("a computed cycle keeps its sources while another observer can recover (L-P2, 5.3)") {
    val gate          = Property(true)
    val (a, b)        = computedCycle(gate)
    var invalidations = 0
    val first         = a.onInvalidate(() => ())
    val last          = b.onInvalidate(() => invalidations += 1)
    intercept[CycleException](b.get)

    first.close()
    assert(a.node.hot && b.node.hot)
    assertEquals(gate.node.dependentCount, 1)

    gate.set(false)
    assertEquals(invalidations, 1)
    assertEquals(b.get, 1)

    last.close()
    assert(!a.node.hot && !b.node.hot)
    assertEquals(gate.node.dependentCount, 0)
  }

  private def computedCycle(gate: Property[Boolean]): (ReadOnlyProperty[Int], ReadOnlyProperty[Int]) =
    var a: ReadOnlyProperty[Int] = null
    val b = computed { a() + 1 }
    a = computed { if gate() then b() else 0 }
    (a, b)

  test("an unobserved bound property is cold: the source holds no reference to it (9.1)") {
    val source = Property(1)
    val target = Property(0)
    target.bind(source)
    assertEquals(target.get, 1)
    assertEquals(source.node.dependentCount, 0)
    val s = target.onChange((_, _) => ())
    assertEquals(source.node.dependentCount, 1)
    s.close()
    assertEquals(source.node.dependentCount, 0)
  }

  test("marking stops at a dependent that is already invalid (B-P10, 5.5)") {
    val p  = Property(0)
    val c1 = computed { p() + 1 }
    val c2 = computed { c1() + 1 }
    c2.onInvalidate(() => ())
    val i1 = c1.node.invalidations
    val i2 = c2.node.invalidations
    p.set(1)
    assertEquals(c1.node.invalidations, i1 + 1)
    assertEquals(c2.node.invalidations, i2 + 1)
    p.set(2) // nobody read c1 or c2 since: the walk stops at c1
    assertEquals(c1.node.invalidations, i1 + 1)
    assertEquals(c2.node.invalidations, i2 + 1)
    assertEquals(c2.get, 4)
    p.set(3)
    assertEquals(c1.node.invalidations, i1 + 2)
    assertEquals(c2.node.invalidations, i2 + 2)
  }

  test("a cold derived value is not re-evaluated when no dependency changed (B-P9, R-P10)") {
    var runs = 0
    val p    = Property(1)
    val q    = Property(1)
    val c = computed {
      runs += 1
      p() * 2 + q()
    }
    c.get; c.get; c.get
    assertEquals(runs, 1)
    p.set(1)
    assertEquals(c.get, 3)
    assertEquals(runs, 1)
    p.set(2)
    assertEquals(c.get, 5)
    assertEquals(runs, 2)
  }

  test("cut-off: a dependent is not re-evaluated when its dependency's value did not change (5.3)") {
    var outer = 0
    val p     = Property(1)
    val sign  = computed { if p() >= 0 then 1 else -1 }
    val c = computed {
      outer += 1
      sign() * 10
    }
    c.onChange((_, _) => ())
    assertEquals(outer, 1)
    p.set(2)
    p.set(3)
    assertEquals(outer, 1)
    p.set(-1)
    assertEquals(outer, 2)
  }

  test("dependencies are deduplicated and follow the last evaluation (5.4)") {
    val a = Property(true)
    val b = Property(1)
    val c = Property(2)
    val d = computed { if a() then b() + b() else c() }
    d.onChange((_, _) => ())
    assertEquals(d.node.depCount, 2)
    assertEquals(b.node.dependentCount, 1)
    assertEquals(c.node.dependentCount, 0)
    a.set(false)
    assertEquals(d.get, 2)
    assertEquals(d.node.depCount, 2)
    assertEquals(b.node.dependentCount, 0)
    assertEquals(c.node.dependentCount, 1)
    a.set(true)
    assertEquals(d.get, 2)
    assertEquals(b.node.dependentCount, 1)
    assertEquals(c.node.dependentCount, 0)
  }

  test("the node queue is first in, first out and skips stale entries (5.2, 5.6)") {
    val q     = NodeQueue()
    val nodes = (0 until 40).map(i => Property(i).node)
    nodes.foreach { n =>
      n.inQueue = true
      q.add(n)
    }
    nodes(3).inQueue = false // left the queue (became cold)
    q.add(nodes(5))          // queued again: its first entry is stale now
    val polled = Iterator.continually(q.poll()).takeWhile(_ != null).toVector
    assertEquals(polled.map(_.value), ((0 until 40).filter(i => i != 3 && i != 5) :+ 5).toVector)
    assert(q.isEmpty)
    nodes.foreach(_.inQueue = false)
  }

  test("a set-aside observable is not delivered when queued again in the same drain (8.6, Q-P36)") {
    val p = Property(0)
    val trigger = Property(0)
    val events = collection.mutable.ArrayBuffer.empty[(Int, Int)]
    var beforeRequeue: Option[Int] = None
    p.onChange { (oldValue, newValue) =>
      events += ((oldValue, newValue))
      if newValue <= 100 then p.set(newValue + 1)
      // Queue the trigger after p's 101st attempt, so the trigger writes after p was set aside.
      if newValue == 100 then trigger.set(1)
    }
    trigger.onChange { (_, _) =>
      beforeRequeue = Some(p.get)
      p.set(102)
    }

    intercept[PropagationLimitException](p.set(1))
    assertEquals(beforeRequeue, Some(101))
    assertEquals(p.get, 102)
    assertEquals(events.size, 100)
    assertEquals(events.last, (99, 100))

    p.set(103)
    assertEquals(events.size, 101)
    assertEquals(events.last, (100, 103))
  }

  test("a listener failure leaves the context empty and the value stored (8.7)") {
    val p = Property(0)
    p.onChange((_, _) => throw IllegalArgumentException("x"))
    intercept[IllegalArgumentException](p.set(1))
    assertEquals(p.get, 1)
    assert(Context.current.isIdle)
  }

  test("a fatal batch retains delivery beyond an invalid intermediate node (8.6, 8.7)") {
    val input = Property(0)
    val intermediate = computed { input() * 2 }
    val output = computed { intermediate() + 1 }
    val events = collection.mutable.ArrayBuffer.empty[(Int, Int)]
    output.onChange((before, after) => events += ((before, after)))

    val fatal = OutOfMemoryError("fatal batch body")
    try
      Property.batch {
        input.set(1)
        throw fatal
      }
      fail("the batch should propagate its fatal error")
    catch case error: OutOfMemoryError => assert(error eq fatal)
    assert(Context.current.isIdle)
    assert(events.isEmpty)

    input.set(2)
    assertEquals(events.toVector, Vector((1, 5)))
    assertEquals(output.get, 5)
  }

  test("a fatal derived evaluation retains the interrupted delivery (8.6, 8.7)") {
    val input = Property(0)
    val fatal = OutOfMemoryError("fatal derived body")
    val output = computed {
      val value = input()
      if value == 1 then throw fatal
      value
    }
    val events = collection.mutable.ArrayBuffer.empty[(Int, Int)]
    output.onChange((before, after) => events += ((before, after)))

    try
      input.set(1)
      fail("the write should propagate the fatal evaluation error")
    catch case error: OutOfMemoryError => assert(error eq fatal)
    assert(Context.current.isIdle)
    assert(events.isEmpty)

    input.set(2)
    assertEquals(events.toVector, Vector((0, 2)))
    assertEquals(output.get, 2)
  }

  test("a fatal listener preserves the baselines of listeners already called (8.2, 8.7)") {
    val p = Property(0)
    val fatal = OutOfMemoryError("fatal listener")
    val first = collection.mutable.ArrayBuffer.empty[(Int, Int)]
    val second = collection.mutable.ArrayBuffer.empty[(Int, Int)]
    p.onChange { (before, after) =>
      first += ((before, after))
      if after == 1 then throw fatal
    }
    p.onChange((before, after) => second += ((before, after)))

    try
      p.set(1)
      fail("the write should propagate the fatal listener error")
    catch case error: OutOfMemoryError => assert(error eq fatal)
    assertEquals(first.toVector, Vector((0, 1)))
    assert(second.isEmpty)

    p.set(2)
    assertEquals(first.toVector, Vector((0, 1), (1, 2)))
    assertEquals(second.toVector, Vector((0, 2)))
  }

  test("the carrier is the first throwable that accepts suppressed ones (8.7)") {
    val a = IllegalStateException("a")
    val b = IllegalArgumentException("b")
    val c = IllegalStateException("c")
    assert(Context.carrier(Seq(a, b, c)) eq a)
    assertEquals(a.getSuppressed.toSeq, Seq(b, c))
    val noSuppression = new RuntimeException("n", null, false, false) {}
    val d             = IllegalStateException("d")
    assert(Context.carrier(Seq(noSuppression, d)) eq d)
    assertEquals(d.getSuppressed.toSeq, Seq(noSuppression))
  }

  test("Equality.natural: == with NaN equal to NaN (6.2, ADR-P04)") {
    val n = Equality.natural
    assert(n.equal(Double.NaN, Double.NaN))
    assert(n.equal(Float.NaN, Float.NaN))
    assert(n.equal(0.0, -0.0))
    assert(n.equal(null, null))
    assert(!n.equal(null, "a"))
    assert(!n.equal(Array(1), Array(1)))
    val box = CoreSuite.Box(1)
    assert(Equality.reference.equal(box, box))
    assert(!Equality.reference.equal(box, CoreSuite.Box(1)))
    assert(!Equality.never.equal(1, 1))
  }

  test("Subscriptions drops members closed on their own when it grows (L-P5)") {
    val g = Subscriptions()
    val s = (1 to 4).map(_ => Subscription.onClose(()))
    s.foreach(g += _)
    s(1).close()
    s(3).close()
    g += Subscription.onClose(())
    assertEquals(g.toString, "Subscriptions(size 3)")
    g.close()
    assert(s.forall(_.isClosed))
  }

  test("a closed listener is removed from the record array at once (8.8, L-P3)") {
    val p  = Property(0)
    val s1 = p.onChange((_, _) => ())
    val s2 = p.onChange((_, _) => ())
    assertEquals(p.node.records.length, 2)
    s1.close()
    assertEquals(p.node.records.length, 1)
    s2.close()
    assertEquals(p.node.records, null)
  }

  test("observe removes its registration if its outermost drain fails (10.2, L-P3)") {
    val p = Property(0)
    val failure = IllegalStateException("change listener failed")
    val seen = collection.mutable.ArrayBuffer.empty[Int]
    p.onChange((_, next) => if next == 1 then throw failure)

    val thrown = intercept[IllegalStateException] {
      p.observe { value =>
        seen += value
        if value == 0 then p.set(1)
      }
    }
    assert(thrown eq failure)
    assertEquals(seen.toVector, Vector(0, 1))

    p.set(2)
    assertEquals(seen.toVector, Vector(0, 1))
  }

  test("bind preserves its drain failures if unbinding also fails (8.7, 9.1)") {
    val failing = Property(false)
    val sourceFailure = IllegalStateException("source failed")
    val source = computed { if failing() then throw sourceFailure else 2 }
    val target = Property(1)
    val listenerFailure = IllegalStateException("bind listener failed")
    val cleanupFailure = IllegalStateException("unbind listener failed")
    target.onChange { (_, _) =>
      failing.set(true)
      throw listenerFailure
    }
    target.onInvalidate(() => if !target.isBound then throw cleanupFailure)

    val thrown = intercept[IllegalStateException](target.bind(source))
    assert(thrown eq listenerFailure)
    assertEquals(thrown.getSuppressed.toSeq, Seq(sourceFailure, cleanupFailure))
    assert(!target.isBound)
    assertEquals(target.get, 2)
  }

  test("skipPending moves the baseline to the current state (10.4)") {
    val p      = Property(0)
    val events = collection.mutable.ArrayBuffer.empty[(Int, Int)]
    val s      = p.onChange((o, n) => events += ((o, n)))
    Property.batch {
      p.set(1)
      s.skipPending()
    }
    p.set(2)
    assertEquals(events.toSeq, Seq((1, 2)))
  }

  // --------------------------------------------------------------------------------------------------------------------
  // Collections (phase 2)

  test("a collection logs only while it has change listeners, and keeps no entry after a delivery (5.9)") {
    val list = ListProperty(1, 2)
    list.add(3)
    assertEquals(list.node.retainedLog, -1)
    val inv = list.onInvalidate(() => ())
    list.add(4)
    assertEquals(list.node.retainedLog, -1, "an invalidation listener needs no log")
    val s = list.onChange(_ => ())
    Property.batch {
      list.add(5)
      list.removeAt(0)
      assertEquals(list.node.retainedLog, 2)
    }
    assertEquals(list.node.retainedLog, 0)
    s.close()
    assertEquals(list.node.retainedLog, -1)
    inv.close()
    val set = SetProperty(1)
    val ss  = set.onChange(_ => ())
    set.add(2)
    assertEquals(set.node.retainedLog, 0)
    ss.close()
    assertEquals(set.node.retainedLog, -1)
  }

  test("a write to an unobserved collection starts no drain (6.3, B-P2)") {
    val ctx    = Context.current
    val before = ctx.drainId
    val list   = ListProperty[Int]()
    val set    = SetProperty[Int]()
    val map    = MapProperty[Int, Int]()
    var i      = 0
    while i < 100 do
      list.add(i)
      set.add(i)
      map.put(i, i)
      i += 1
    list.sortInPlace()(using Ordering.Int.reverse)
    list.setAll(0 until 50)
    set.removeIf(_ % 2 == 0)
    map.setAll(Seq(1 -> 1))
    assertEquals(ctx.drainId, before)
    assertEquals(list.size, 50)
    assertEquals(set.size, 50)
    assertEquals(map.size, 1)
  }

  test("listeners with the same baseline share one folded change; others get their own (5.9, 8.2)") {
    val list = ListProperty(1)
    val seen = collection.mutable.ArrayBuffer.empty[(String, ListChange[Int])]
    list.onChange(c => seen += "a" -> c)
    list.onChange(c => seen += "b" -> c)
    Property.batch {
      list.add(2)
      list.onChange(c => seen += "c" -> c)
      list.add(3)
    }
    assertEquals(seen.map(_._1).toSeq, Seq("a", "b", "c"))
    assert(seen(0)._2 eq seen(1)._2)
    assertEquals(seen(0)._2.steps, Vector(ListStep.Inserted(1, Vector(2)), ListStep.Inserted(2, Vector(3))))
    assertEquals(seen(2)._2.steps, Vector(ListStep.Inserted(2, Vector(3))))
  }

  test("a set-aside collection keeps the log its listeners' baselines need, then delivers it (8.6)") {
    val list   = ListProperty[Int]()
    var events = 0
    list.onChange(_ => events += 1)
    val grower = list.onChange(_ => if list.size <= 100 then list.add(list.size))
    intercept[PropagationLimitException](list.add(0))
    assertEquals(events, 100)
    assertEquals(list.size, 101)
    assertEquals(list.node.retainedLog, 1, "the step after the last delivery is retained")
    grower.close()
    list.add(-1)
    assertEquals(events, 101)
    assertEquals(list.node.retainedLog, 0)
  }

  test("an operation that changes nothing does not count as a modification (7.2)") {
    val list = ListProperty(1, 2, 3)
    val set  = SetProperty(1, 2)
    val map  = MapProperty(1 -> "a")
    val (l0, s0, m0) = (list.node.modCount, set.node.modCount, map.node.modCount)
    list(0) = 1
    list.removeRange(1, 1)
    list.move(2, 2)
    list.sortInPlace()
    list.setAll(Seq(1, 2, 3))
    list.removeIf(_ > 5)
    set.add(1)
    set.remove(3)
    set.setAll(Seq(2, 1))
    map.put(1, "a")
    map.remove(2)
    map.putAll(Seq(1 -> "a"))
    assertEquals((list.node.modCount, set.node.modCount, map.node.modCount), (l0, s0, m0))
  }

  test("setAll reports a minimal diff of the middle within DiffLimit edits, one hunk beyond it (7.4, Q-P41)") {
    def steps[T](before: Seq[T], after: Seq[T], equality: Equality[T] = Equality.natural): (Vector[ListStep[T]], ListProperty[T]) =
      val list = ListProperty.from(before, equality)
      var seen: ListChange[T] = null
      list.onChange(c => seen = c)
      list.setAll(after)
      assertEquals(list.snapshot, after.toVector)
      (if seen == null then Vector.empty else seen.steps.toVector, list)
    // A merge that drops the first element and appends one: the kept element is not reported (13.5).
    assertEquals(steps(Seq(11, 12), Seq(12, 13))._1, Vector(ListStep.Removed(0, Vector(11)), ListStep.Inserted(1, Vector(13))))
    assertEquals(steps(0 until 1000, 1 until 1001)._1,
      Vector(ListStep.Removed(0, Vector(0)), ListStep.Inserted(999, Vector(1000))))
    assertEquals(steps(Seq("a", "b", "c", "d"), Seq("a", "c"))._1,
      Vector(ListStep.Removed(1, Vector("b")), ListStep.Removed(2, Vector("d"))))
    assertEquals(steps(Seq("a", "b", "c", "d"), Seq("a", "x", "c", "y"))._1,
      Vector(ListStep.Replaced(1, Vector("b"), Vector("x")), ListStep.Replaced(3, Vector("d"), Vector("y"))))
    // Beyond the limit the middle is one hunk, as with the prefix/suffix rule alone.
    val old = 0 until 100
    val now = 100 until 200
    assertEquals(steps(old, now)._1, Vector(ListStep.Replaced(0, old.toVector, now.toVector)))
    assertEquals(steps(0 until 40, (0 until 40).reverse)._1.size, 1, "a reversal needs 78 edits, more than DiffLimit")
    // A matched element keeps its stored instance, also inside the middle.
    val a2 = CoreSuite.Box(2)
    val (_, list) = steps(Seq(CoreSuite.Box(1), a2, CoreSuite.Box(3)), Seq(CoreSuite.Box(2), CoreSuite.Box(4)))
    assert(list(0) eq a2, "the stored Box(2) stays")
  }

  test("netRemoved and netInserted are the multiset differences, in order, also for large changes (7.3)") {
    // More than eight elements on each side, so that natural and reference equality take the hashed path.
    def minus(a: Seq[Int], b: Seq[Int]): List[Int] =
      val left = scala.collection.mutable.Map.from(b.groupMapReduce(identity)(_ => 1)(_ + _))
      a.toList.filter { x =>
        val n = left.getOrElse(x, 0)
        if n > 0 then { left(x) = n - 1; false } else true
      }
    val before = Vector.tabulate(40)(i => i % 13)
    val after  = Vector.tabulate(40)(i => (i * 7) % 17)
    val list   = ListProperty.from(before)
    var seen: ListChange[Int] = null
    list.onChange(c => seen = c)
    list.setAll(after)
    // The multiset differences; in the order the steps removed and inserted them (which occurrence of a duplicate a
    // minimal diff keeps is its choice, Q-P41).
    def isSubsequence(xs: Seq[Int], of: Seq[Int]): Boolean =
      val it = of.iterator
      xs.forall(x => it.exists(_ == x))
    val removedInOrder  = seen.steps.flatMap { case ListStep.Removed(_, es) => es; case ListStep.Replaced(_, os, _) => os; case _ => Nil }
    val insertedInOrder = seen.steps.flatMap { case ListStep.Inserted(_, es) => es; case ListStep.Replaced(_, _, ns) => ns; case _ => Nil }
    assertEquals(seen.netRemoved.toList.sorted, minus(before, after).sorted)
    assertEquals(seen.netInserted.toList.sorted, minus(after, before).sorted)
    assert(isSubsequence(seen.netRemoved, removedInOrder), s"netRemoved ${seen.netRemoved} in the order of $removedInOrder")
    assert(isSubsequence(seen.netInserted, insertedInOrder), s"netInserted ${seen.netInserted} in the order of $insertedInOrder")
    assert(seen.netRemoved eq seen.netRemoved, "computed once")
    // NaN cancels NaN under Equality.natural, whatever the box and the type.
    val nan: Seq[Any] = Seq(Double.NaN, Float.NaN) ++ (1 to 10).map(_.toDouble)
    val doubles       = ListProperty.from[Any](nan)
    var dc: ListChange[Any] = null
    doubles.onChange(c => dc = c)
    doubles.setAll(Seq(0.0) ++ nan.reverse)
    assertEquals(dc.netRemoved.length, 0)
    assertEquals(dc.netInserted.toList, List[Any](0.0))
    // Reference equality: equal but distinct instances do not cancel.
    val boxes  = Vector.tabulate(12)(CoreSuite.Box(_))
    val copies = Vector.tabulate(12)(CoreSuite.Box(_))
    val refs   = ListProperty.from[CoreSuite.Box](boxes, Equality.reference)
    var rc: ListChange[CoreSuite.Box] = null
    refs.onChange(c => rc = c)
    refs.setAll(copies.reverse ++ boxes.take(3))
    assert(rc.netRemoved.corresponds(boxes.drop(3))(_ eq _), s"netRemoved ${rc.netRemoved}")
    assert(rc.netInserted.corresponds(copies.reverse)(_ eq _), s"netInserted ${rc.netInserted}")
  }

object CoreSuite:
  final case class Box(i: Int)

