package com.anjunar.scalaee.property

import scala.collection.mutable.ArrayBuffer

/** The examples of `docs/guide.md`, sections 1 to 8, with what the guide says they do. Section 9's example is in the
  * pilots (`GuideResolutionSuite`); the compile error of `p()` outside `computed` is checked by `NegativeCompileSuite`.
  */
class GuideSuite extends munit.FunSuite:

  test("1. scalar properties: a change notifies, an equal write does not, a closed listener is never called") {
    val out  = ArrayBuffer.empty[String]
    val name = Property("Ann")
    val sub  = name.onChange((before, after) => out += s"$before -> $after")
    name.set("Bob")
    name.set("Bob")
    name.modify(_.toUpperCase)
    sub.close()
    name.set("Cy")
    assertEquals(out.toList, List("Ann -> Bob", "Bob -> BOB"))
  }

  test("1. equality: reference and never") {
    final class Box(val n: Int)
    val b = Box(1)
    val r = Property(b, Equality.reference)
    var rc = 0
    r.onChange((_, _) => rc += 1)
    r.set(b)
    r.set(Box(1))
    assertEquals(rc, 1)
    val n = Property(1, Equality.never)
    var nc = 0
    n.onChange((_, _) => nc += 1)
    n.set(1)
    assertEquals(nc, 1)
  }

  test("2. observe is called at once, then with each new value; a group closes its members") {
    val name = Property("Ann")
    val age  = Property(1)
    val seen = ArrayBuffer.empty[String]
    var validations = 0
    val subscriptions = Subscriptions()
    subscriptions += name.observe(v => seen += v)
    subscriptions += age.onChange((_, _) => validations += 1)
    name.set("Bob")
    age.set(2)
    subscriptions.close()
    name.set("Cy")
    age.set(3)
    assertEquals(seen.toList, List("Ann", "Bob"))
    assertEquals(validations, 1)
  }

  test("2. a write made by a listener is queued: the next listener sees the value ahead of its event, then a further event") {
    val p      = Property(0)
    val events = ArrayBuffer.empty[String]
    p.onChange((_, now) => if now == 1 then p.set(2))
    p.onChange((old, now) => events += s"$old -> $now (get ${p.get})")
    p.set(1)
    assertEquals(events.toList, List("0 -> 1 (get 2)", "1 -> 2 (get 2)"))
  }

  test("2. a failing listener does not stop the others; the write throws after the value was stored") {
    val p     = Property(0)
    var other = 0
    p.onChange((_, _) => throw IllegalStateException("boom"))
    p.onChange((_, now) => other = now)
    val e = intercept[IllegalStateException](p.set(5))
    assertEquals(e.getMessage, "boom")
    assertEquals(p.get, 5)
    assertEquals(other, 5)
  }

  test("2. skipPending: the component's own write is not seen by its listener, also inside a batch; others see it") {
    val errors   = ListProperty[String]()
    var external = 0
    var others   = 0
    val sub = errors.onChange(_ => external += 1)
    errors.onChange(_ => others += 1)
    def render(messages: Seq[String]): Unit =
      Property.batch {
        errors.setAll(messages)
        sub.skipPending()
      }
    render(Seq("required"))
    Property.batch(render(Seq("too short")))
    assertEquals(external, 0)
    errors.add("from the server")
    assertEquals(external, 1)
    assertEquals(others, 3)
  }

  test("3. derived values: tracked reads, cut-off, map") {
    val first = Property("Ann")
    val last  = Property("Lee")
    val full  = computed { s"${first()} ${last()}" }
    assertEquals(full.get, "Ann Lee")
    val out = ArrayBuffer.empty[String]
    full.onChange((_, v) => out += v)
    first.set("Bo")
    assertEquals(out.toList, List("Bo Lee"))
    val length = full.map(_.length)
    assertEquals(length.get, 6)
  }

  test("3. p.get inside computed is untracked: the derived value goes stale") {
    val p       = Property(1)
    val tracked = computed { p() * 10 }
    val stale   = computed { p.get * 10 }
    assertEquals((tracked.get, stale.get), (10, 10))
    p.set(2)
    assertEquals((tracked.get, stale.get), (20, 10))
  }

  test("4. a batch delivers once, with the net change; a value written back is no change") {
    val first = Property("Ann")
    val last  = Property("Lee")
    val full  = computed { s"${first()} ${last()}" }
    val out   = ArrayBuffer.empty[String]
    full.onChange((_, v) => out += v)
    var firstChanges = 0
    first.onChange((_, _) => firstChanges += 1)
    Property.batch {
      first.set("Cy")
      last.set("Moe")
    }
    assertEquals(out.toList, List("Cy Moe"))
    Property.batch {
      first.set("X")
      first.set("Cy")
    }
    assertEquals(firstChanges, 1)
  }

  test("4. a batch is not a transaction: changes before an exception are kept and delivered") {
    val p   = Property(0)
    var got = -1
    p.onChange((_, now) => got = now)
    intercept[IllegalArgumentException] {
      Property.batch {
        p.set(7)
        throw IllegalArgumentException("stop")
      }
    }
    assertEquals((p.get, got), (7, 7))
  }

  test("5. bind: the target follows, refuses writes, and keeps its value when unbound") {
    val source = Property(1)
    val target = Property(0)
    val b      = target.bind(source)
    source.set(2)
    assertEquals(target.get, 2)
    intercept[BoundPropertyException](target.set(3))
    b.close()
    assertEquals(target.get, 2)
    target.set(3)
    assertEquals((source.get, target.get), (2, 3))
  }

  test("5. bindBidirectional with conversions: the receiver adopts first; the written side keeps its value") {
    val cents = Property(150L)
    val text  = Property("")
    val s     = text.bindBidirectional(cents, (t: String) => t.toLong, (c: Long) => c.toString)
    assertEquals(text.get, "150")
    text.set("99")
    assertEquals(cents.get, 99L)
    text.set("099")
    assertEquals((text.get, cents.get), ("099", 99L))
    text.set("0100")
    assertEquals((text.get, cents.get), ("0100", 100L))
    cents.set(7L)
    assertEquals(text.get, "7")
    s.close()
  }

  test("6. list steps") {
    val lines = ListProperty("a", "b", "c")
    val steps = ArrayBuffer.empty[ListStep[String]]
    lines.onChange(change => steps ++= change.steps)
    lines.add("d")
    lines(1) = "B"
    lines.removeAt(0)
    lines.move(0, 2)
    assertEquals(
      steps.toList,
      List(
        ListStep.Inserted(3, Vector("d")),
        ListStep.Replaced(1, Vector("b"), Vector("B")),
        ListStep.Removed(0, Vector("a")),
        ListStep.Moved(0, 2)
      )
    )
    assertEquals(lines.snapshot, Vector("c", "d", "B"))
  }

  test("6. netRemoved and netInserted leave out moved and re-inserted elements") {
    val list = ListProperty("a", "b", "c")
    var change: ListChange[String] = null
    list.onChange(c => change = c)
    Property.batch {
      list.removeAt(0)
      list.add("a")
      list.add("x")
      list.remove("b")
    }
    assertEquals((change.netRemoved, change.netInserted), (Vector("b"), Vector("x")))
  }

  test("6. setAll reports a minimal diff and keeps matched elements") {
    val ids   = ListProperty(1, 2, 3, 4)
    val steps = ArrayBuffer.empty[ListStep[Int]]
    ids.onChange(c => steps ++= c.steps)
    ids.setAll(Seq(1, 3, 4, 5))
    assertEquals(steps.toList, List(ListStep.Removed(1, Vector(2)), ListStep.Inserted(3, Vector(5))))
  }

  test("6. sets and maps: equal writes are no change; net steps per key") {
    val tags   = SetProperty("new")
    val scores = MapProperty("math" -> 90)
    var tagChanges = 0
    tags.onChange(_ => tagChanges += 1)
    val steps = ArrayBuffer.empty[MapStep[String, Int]]
    scores.onChange(c => steps ++= c.steps)
    tags.add("new")
    scores("math") = 95
    scores("art") = 70
    scores("art") = 70
    assertEquals(tagChanges, 0)
    assertEquals(steps.toList, List(MapStep.Replaced("math", 90, 95), MapStep.Added("art", 70)))
  }

  test("6. collections in derived values: lines().size is tracked, lines.size is not") {
    val lines   = ListProperty("a")
    val tracked = computed { lines().size }
    val stale   = computed { lines.size }
    assertEquals((tracked.get, stale.get), (1, 1))
    lines.add("b")
    assertEquals((tracked.get, stale.get), (2, 1))
  }

  test("6. collections that load on access: the first access loads, a listener sees the load, then the write") {
    val database = Map(7 -> Seq("pen", "ink"))
    var loads    = 0
    val lines    = ListProperty[String]()
    lines.unload { () =>
      loads += 1
      lines.fill(database(7))
    }
    val steps = ArrayBuffer.empty[ListStep[String]]
    lines.onChange(steps ++= _.steps)
    assertEquals((lines.isLoaded, lines.toString, loads), (false, "ListProperty(not loaded)", 0))
    assertEquals(lines.size, 2)
    assertEquals((lines.isLoaded, loads), (true, 1))
    lines.add("paper")
    assertEquals(
      steps.toList,
      List(ListStep.Inserted(0, Vector("pen", "ink")), ListStep.Inserted(2, Vector("paper")))
    )
    assertEquals(loads, 1)

    // A refresh: an observed list is cleared and unloaded; its listener sees it emptied, then loaded again.
    steps.clear()
    lines.clear()
    lines.unload(() => lines.fill(Seq("pen")))
    assertEquals(lines.snapshot, Vector("pen"))
    assertEquals(
      steps.toList,
      List(ListStep.Removed(0, Vector("pen", "ink", "paper")), ListStep.Inserted(0, Vector("pen")))
    )

    val refusing = ListProperty[String]()
    refusing.unload { () =>
      if Property.inPropagation then throw IllegalStateException("load before the batch")
      refusing.fill(Seq("a"))
    }
    intercept[IllegalStateException](Property.batch(refusing.size))
    assertEquals(refusing.isLoaded, false)
    assertEquals(refusing.size, 1)
  }

  test("7. a predicate that changes the collection: ConcurrentModificationException, nothing stored") {
    val list = ListProperty(1, 2, 3)
    intercept[java.util.ConcurrentModificationException] {
      list.removeIf { e => if e == 2 then list.add(9); e == 1 }
    }
    assertEquals(list.snapshot, Vector(1, 2, 3, 9))
    val it = list.iterator
    it.next()
    list.add(4)
    intercept[java.util.ConcurrentModificationException](it.next())
  }

  test("8. compare first: an unchanged primitive write is skipped") {
    val p      = Property(1000)
    var writes = 0
    p.onChange((_, _) => writes += 1)
    val v = 1000
    if p.get != v then p.set(v)
    assertEquals(writes, 0)
  }
