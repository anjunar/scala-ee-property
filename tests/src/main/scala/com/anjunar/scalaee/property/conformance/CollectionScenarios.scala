package com.anjunar.scalaee.property.conformance

import java.util.ConcurrentModificationException

import scala.collection.mutable

import com.anjunar.scalaee.property.*
import Scenarios.*

/** Section 7 (phase 2): the steps of every list, set and map operation (7.3 to 7.6), `setAll` (7.4), baselines,
  * iterators and adapters (7.2, 7.7), collections as dependencies (7.8), and the rules of sections 8 to 11 for
  * collections. Every list, set and map watch checks the mirror invariant at each event (the mirror after the change
  * equals the collection when the delivery began) and G2 where asked.
  */
object CollectionScenarios:
  private def cme(t: Throwable): Boolean = t.isInstanceOf[ConcurrentModificationException]
  private def oob(t: Throwable): Boolean = t.isInstanceOf[IndexOutOfBoundsException]

  def register(): Unit =

    scenario("list-steps") {
      // 7.3: every operation of the table, each outside a batch and therefore its own delivery.
      val list  = ListProperty("a", "b", "c")
      val probe = Probes.list(list)
      val w     = ListWatch("w", list, probe)
      list.add("d")
      list.addAll(Seq("e", "f"))
      list.addAll(Nil)
      log("addAll(Nil): no event")
      list.insert(0, "z")
      list.insertAll(1, Seq("y", "x"))
      list(0) = "z"
      log("list(0) = \"z\" (equal): no event")
      list(0) = "Z"
      attempt("removeAt(1)")(list.removeAt(1))
      list.removeRange(0, 2)
      list.removeRange(1, 1)
      log("removeRange(1, 1): no event")
      attempt("remove(\"c\")")(list.remove("c"))
      attempt("remove(\"q\")")(list.remove("q"))
      list.addAll(Seq("a1", "a2", "b", "a3", "b2", "a4"))
      log(s"list ${Fmt(list.snapshot)}")
      attempt("removeIf(starts with a)")(list.removeIf(_.startsWith("a")))
      list.move(0, 2)
      list.move(2, 0)
      list.move(1, 1)
      log("move(1, 1): no event")
      list.sortInPlace()
      list.sortInPlace()
      log("sortInPlace() on a sorted list: no event")
      list.clear()
      list.clear()
      log("clear() on an empty list: no event")
      w.g2()
      expect("events", w.events, 14)
      idle("at the end")
    }

    scenario("list-batch-example") {
      // 7.3's example: the steps of a batch concatenated in one change.
      val lines = ListProperty("a", "b", "c")
      val probe = Probes.list(lines)
      val w     = ListWatch("w", lines, probe)
      Property.batch {
        lines.add("d")
        lines.move(0, 3)
        lines.removeAt(1)
        log(s"inside the batch: ${Fmt(lines.snapshot)}")
      }
      w.g2()
    }

    scenario("list-set-all") {
      // 7.4: prefix and suffix by the list's equality produce no step; the middle is one Replaced, or Removed + Inserted.
      def row(before: Seq[String], after: Seq[String]): Unit =
        val list  = ListProperty.from(before)
        val probe = Probes.list(list)
        var got   = false
        val w     = ListWatch("  w", list, probe)
        list.onChange { c =>
          got = true
          log(s"  netRemoved ${Fmt(c.netRemoved)} netInserted ${Fmt(c.netInserted)}")
        }
        log(s"${Fmt(before)} setAll ${Fmt(after)}")
        list.setAll(after)
        if !got then log("  no steps")
        w.g2()
      val abcd = Seq("a", "b", "c", "d")
      row(abcd, abcd)
      row(abcd, Seq("a", "b", "x", "c", "d"))
      row(abcd, Seq("a", "c", "d"))
      row(abcd, Seq("a", "x", "c", "d"))
      row(abcd, Seq("d", "c", "b", "a"))
      row(abcd, Seq("a", "c"))
      row(Seq("a", "b", "c"), Seq("x", "y"))
      row(Nil, Seq("a", "b"))
      row(Seq("a", "b"), Nil)
      // Two hunks of the same length on each side: two Replaced (7.4's table; phase 4 review F3).
      row(abcd, Seq("a", "x", "c", "y"))
      // The limit (ListNode.DiffLimit, 64 deletions and insertions): two hunks of 16 + 16 edits each are minimal; with one
      // edit more the middle is one hunk and its matching element is replaced too. Middles whose lengths differ by more
      // than the limit are one hunk without a search: the equality runs for the prefix and the suffix only (7.4).
      def limitRow(label: String, before: Vector[Item], after: Vector[Item]): Unit =
        var calls = 0
        val counting = new Equality[Item]:
          def equal(a: Item, b: Item): Boolean = { calls += 1; a == b }
        val list   = ListProperty.from(before, counting)
        val mirror = mutable.ArrayBuffer.from(before)
        val shape  = mutable.ArrayBuffer.empty[String]
        list.onChange { c =>
          for s <- c.steps do
            s match
              case ListStep.Replaced(i, os, ns) =>
                shape += s"Replaced($i, ${os.size} -> ${ns.size})"
                for k <- ns.indices do mirror(i + k) = ns(k)
              case ListStep.Removed(i, os) =>
                shape += s"Removed($i, ${os.size})"
                mirror.remove(i, os.size)
              case ListStep.Inserted(i, ns) =>
                shape += s"Inserted($i, ${ns.size})"
                mirror.insertAll(i, ns)
              case other => shape += other.toString
        }
        val middle = before.find(_.id == 1)
        list.setAll(after)
        val kept = middle.exists(m => list.asSeq.exists(_ eq m))
        log(s"$label: ${shape.mkString(", ")}; $calls equality calls; mirror equal: ${mirror == list.snapshot}; " +
          s"Item(1) kept: $kept")
      def side(base: Int, n: Int, tag: String) = Vector.tabulate(n)(i => Item(base + i, tag))
      val limitBefore = side(1000, 16, "old") ++ Vector(Item(1, "old")) ++ side(2000, 16, "old")
      limitRow("64 edits", limitBefore, side(3000, 16, "new") ++ Vector(Item(1, "new")) ++ side(4000, 16, "new"))
      limitRow("65 edits", limitBefore, side(3000, 16, "new") ++ Vector(Item(1, "new")) ++ side(4000, 17, "new"))
      limitRow("10 -> 80, lengths differing by 70", side(1000, 10, "old"), side(3000, 80, "new"))
      // The list's own adapter as the argument; equal elements keep their stored instance.
      val items = ListProperty(Item(1, "old"), Item(2, "old"))
      val probe = Probes.list(items)
      val w     = ListWatch("items", items, probe)
      items.setAll(items.asSeq)
      items.setAll(Seq(Item(1, "new"), Item(2, "new"), Item(3, "new")))
      log(s"items ${Fmt(items.snapshot)}")
      w.g2()
    }

    scenario("list-net-removed-and-inserted") {
      // 7.3: an element may be removed and inserted again in one change; netRemoved and netInserted are the multiset
      // difference by the list's equality.
      val list = ListProperty("a", "b", "c")
      list.onChange { c =>
        log(s"change ${Fmt(c)}")
        log(s"netRemoved ${Fmt(c.netRemoved)} netInserted ${Fmt(c.netInserted)}")
      }
      Property.batch {
        list.remove("b")
        list.add("b")
        list(0) = "x"
        list.add("y")
        list.remove("y")
        list.add("a")
      }
      log(s"list ${Fmt(list.snapshot)}")
      list.setAll(Seq("c", "b", "a"))
    }

    scenario("list-element-equality") {
      // 7.2, Q-P26: the list's equality decides indexOf, contains, remove, update and setAll.
      val first  = Item(1, "first")
      val second = Item(1, "second")
      val natural = ListProperty(first)
      natural.onChange(c => log(s"natural ${Fmt(c)}"))
      natural(0) = second
      log(s"natural(0) = an equal instance: no event; stored ${Fmt(natural(0))}")
      expect("natural.indexOf(Item(1/second))", natural.indexOf(second), 0)
      attempt("natural.remove(Item(1/other))")(natural.remove(Item(1, "other")))
      val reference = ListProperty.from(Seq(first), Equality.reference)
      reference.onChange(c => log(s"reference ${Fmt(c)}"))
      expect("reference.contains(Item(1/second))", reference.contains(second), false)
      expect("reference.contains(Item(1/first))", reference.contains(first), true)
      reference(0) = second
      attempt("reference.remove(Item(1/first))")(reference.remove(first))
      attempt("reference.remove(Item(1/second))")(reference.remove(second))
    }

    scenario("list-sort-and-move") {
      // 7.3: Moved per its definition; a stable sort reported as one permutation; a failing ordering changes nothing.
      val list  = ListProperty("a", "b", "c", "d")
      val probe = Probes.list(list)
      val w     = ListWatch("w", list, probe)
      list.move(0, 3)
      list.move(3, 0)
      list.move(1, 2)
      list.move(3, 1)
      val words = ListProperty("pear", "fig", "apple", "kiwi", "plum", "date")
      val wp    = Probes.list(words)
      val ww    = ListWatch("words", words, wp)
      words.sortInPlace()(using Ordering.by[String, Int](_.length))
      log(s"stable by length: ${Fmt(words.snapshot)}")
      words.sortInPlace()
      expectThrow("sortInPlace with a failing ordering")(_.isInstanceOf[Boom]) {
        words.sortInPlace()(using Ordering.fromLessThan[String]((_, _) => throw Boom(1)))
      }
      log(s"unchanged: ${Fmt(words.snapshot)}")
      w.g2()
      ww.g2()
      idle("at the end")
    }

    scenario("list-remove-if") {
      // 7.3: one Removed per maximal run, from the highest index down; the predicate runs before anything is removed.
      val list  = ListProperty(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
      val probe = Probes.list(list)
      val w     = ListWatch("w", list, probe)
      attempt("removeIf(in {1, 2, 4, 5, 6, 9})")(list.removeIf(Set(1, 2, 4, 5, 6, 9)))
      attempt("removeIf(_ > 100)")(list.removeIf(_ > 100))
      expectThrow("removeIf with a failing predicate")(_.isInstanceOf[Boom])(list.removeIf(x => if x == 7 then throw Boom(2) else x == 0))
      log(s"unchanged: ${Fmt(list.snapshot)}")
      expectThrow("removeIf whose predicate changes the list")(cme)(list.removeIf(x => { if x == 3 then list.add(99); false }))
      w.g2()
      idle("at the end")
    }

    scenario("list-invalid-arguments") {
      // Arguments are checked before anything changes; nothing is delivered.
      val list  = ListProperty("a", "b")
      val probe = Probes.list(list)
      val w     = ListWatch("w", list, probe)
      expectThrow("insert(3, x)")(oob)(list.insert(3, "x"))
      expectThrow("insert(-1, x)")(oob)(list.insert(-1, "x"))
      expectThrow("insertAll(3, [x])")(oob)(list.insertAll(3, Seq("x")))
      expectThrow("update(2, x)")(oob)(list(2) = "x")
      expectThrow("removeAt(2)")(oob)(list.removeAt(2))
      expectThrow("removeRange(1, 3)")(oob)(list.removeRange(1, 3))
      expectThrow("removeRange(2, 1)")(oob)(list.removeRange(2, 1))
      expectThrow("move(0, 2)")(oob)(list.move(0, 2))
      expectThrow("apply(5)")(oob)(list(5))
      expect("events", w.events, 0)
      log(s"list ${Fmt(list.snapshot)}")
      idle("at the end")
    }

    scenario("set-operations") {
      // 7.5: the effect per element; insertion order (7.2), also after a remove and an add again.
      val set   = SetProperty("a", "b")
      val probe = Probes.set(set)
      val w     = SetWatch("w", set, probe)
      attempt("add(c)")(set.add("c"))
      attempt("add(a)")(set.add("a"))
      attempt("remove(b)")(set.remove("b"))
      attempt("remove(q)")(set.remove("q"))
      set.addAll(Seq("d", "a", "e", "d"))
      set.removeAll(Seq("a", "q", "e"))
      set.add("a")
      log(s"insertion order: ${Fmt(set.snapshot)}")
      attempt("removeIf(_ < \"d\")")(set.removeIf(_ < "d"))
      set.setAll(Seq("x", "d", "y"))
      log(s"after setAll: ${Fmt(set.snapshot)}")
      set.setAll(Seq("y", "x", "d"))
      log("setAll of the same elements in another order: no event")
      set.clear()
      set.clear()
      expect("toSet", set.toSet, Set.empty)
      w.g2()
      idle("at the end")
    }

    scenario("set-baselines") {
      // 21, phase 2, item 3: listeners registered at different points of one batch each receive the net change from
      // their own baseline.
      val set   = SetProperty(1, 2)
      val probe = Probes.set(set)
      val w0    = SetWatch("w0", set, probe)
      var w1: SetWatch[Int] = null
      var w2: SetWatch[Int] = null
      Property.batch {
        set.add(3)
        w1 = SetWatch("w1", set, probe)
        set.remove(1)
        w2 = SetWatch("w2", set, probe)
        set.add(4)
        set.remove(3)
      }
      w0.g2()
      w1.g2()
      w2.g2()
      // An add and a remove of equal elements cancel; removing an element and adding an equal other instance is no
      // change, whatever the instances (7.5).
      val items = SetProperty(Item(1, "a"))
      val ip    = Probes.set(items)
      val wi    = SetWatch("items", items, ip)
      Property.batch {
        items.remove(Item(1, "x"))
        items.add(Item(1, "b"))
        items.add(Item(2, "c"))
        items.remove(Item(2, "d"))
      }
      log(s"no event for items; stored ${Fmt(items.snapshot)}")
      attempt("items.add(Item(1/c))")(items.add(Item(1, "c")))
      log(s"stored ${Fmt(items.snapshot)}")
      // Boxed numbers: separate boxes on HotSpot, one value on Scala.js; the same result everywhere.
      val big1: Any = java.lang.Integer.valueOf(1000)
      val big2: Any = java.lang.Integer.valueOf(1000)
      val boxes     = SetProperty[Any](big1)
      boxes.onChange(c => log(s"FAIL boxes ${Fmt(c)}"))
      Property.batch {
        boxes.remove(big2)
        boxes.add(big2)
      }
      expect("boxes.size", boxes.size, 1)
      wi.g2()
    }

    scenario("map-operations") {
      // 7.6: the net effect per key; insertion order of keys (7.2): a replaced value keeps its position, a key removed
      // and put again moves to the end.
      val map   = MapProperty("a" -> 1, "b" -> 2)
      val probe = Probes.map(map)
      val w     = MapWatch("w", map, probe)
      attempt("put(c, 3)")(map.put("c", 3))
      attempt("put(a, 1)")(map.put("a", 1))
      attempt("put(a, 10)")(map.put("a", 10))
      map("b") = 20
      attempt("remove(b)")(map.remove("b"))
      attempt("remove(q)")(map.remove("q"))
      map.put("b", 2)
      log(s"order ${Fmt(map.snapshot)}")
      map.putAll(Seq("d" -> 4, "a" -> 11, "d" -> 5))
      attempt("removeIf(value > 10)")(map.removeIf((_, v) => v > 10))
      map.setAll(Seq("c" -> 3, "e" -> 6, "b" -> 22))
      log(s"after setAll ${Fmt(map.snapshot)}")
      expect("get(e)", map.get("e"), Some(6))
      expect("get(q)", map.get("q"), None)
      expect("contains(c)", map.contains("c"), true)
      expectThrow("apply(q)")(_.isInstanceOf[NoSuchElementException])(map("q"))
      map.clear()
      map.clear()
      w.g2()
      idle("at the end")
    }

    scenario("map-baselines-and-value-equality") {
      // 7.6: per listener from its own baseline; remove and put of an equal value is no change; reference value
      // equality reports instances.
      val map   = MapProperty("a" -> 1, "b" -> 2)
      val probe = Probes.map(map)
      val w0    = MapWatch("w0", map, probe)
      var w1: MapWatch[String, Int] = null
      Property.batch {
        map.put("a", 5)
        w1 = MapWatch("w1", map, probe)
        map.remove("b")
        map.put("b", 2)
        map.put("a", 1)
        map.put("c", 3)
      }
      w0.g2()
      w1.g2()
      val first     = Item(1, "first")
      val natural   = MapProperty("k" -> first)
      val reference = MapProperty.from(Seq("k" -> first), Equality.reference)
      natural.onChange(c => log(s"natural ${Fmt(c)}"))
      reference.onChange(c => log(s"reference ${Fmt(c)}"))
      attempt("natural.put(k, Item(1/second))")(natural.put("k", Item(1, "second")))
      log(s"natural keeps ${Fmt(natural("k"))}")
      attempt("reference.put(k, Item(1/second))")(reference.put("k", Item(1, "second")))
    }

    scenario("collection-iterators-and-adapters") {
      // 7.2, 7.7, 21 phase 2 item 4: iterators fail fast; adapters are live and read-only; a collection's own adapter is
      // a defined argument of its bulk operations.
      val list = ListProperty(1, 2)
      val it   = list.iterator
      log(s"it.next() ${it.next()}")
      list.add(3)
      expectThrow("it.next() after list.add")(cme)(it.next())
      val it2 = list.iterator
      list(0) = 1
      log(s"an operation that changes nothing does not disturb an iterator: ${Fmt(it2.toList)}")
      val seq = list.asSeq
      log(s"asSeq ${Fmt(seq)} sum ${seq.sum}")
      list.add(4)
      log(s"asSeq is live: ${Fmt(seq)} length ${seq.length}")
      log(s"asSeq is a mutable.Seq: ${seq.isInstanceOf[mutable.Seq[?]]}")
      expectThrow("asSeq.foreach adding to the list")(cme)(seq.foreach(x => if x == 1 then list.add(9)))
      log(s"list ${Fmt(list.snapshot)}")
      val snap = list.snapshot
      list.addAll(list.asSeq)
      log(s"addAll(asSeq) ${Fmt(list.snapshot)}; the snapshot taken before is ${Fmt(snap)}")
      list.insertAll(1, list.asSeq.take(2))
      log(s"insertAll(1, asSeq.take(2)) ${Fmt(list.snapshot)}")
      val set = SetProperty("a", "b")
      val sit = set.iterator
      set.add("c")
      expectThrow("set iterator after add")(cme)(sit.hasNext)
      val asSet = set.asSet
      set.remove("a")
      log(s"asSet is live: contains(a) ${asSet.contains("a")} size ${asSet.size}; a mutable.Set: ${asSet.isInstanceOf[mutable.Set[?]]}")
      var setEvents = 0
      set.onChange(_ => setEvents += 1)
      set.addAll(set.asSet)
      set.setAll(set.asSet)
      expect("set events for addAll(asSet) and setAll(asSet)", setEvents, 0)
      val map = MapProperty("a" -> 1)
      val mit = map.iterator
      map.put("b", 2)
      expectThrow("map iterator after put")(cme)(mit.next())
      val asMap = map.asMap
      map.put("c", 3)
      log(s"asMap is live: ${Fmt(asMap.toSeq)}; a mutable.Map: ${asMap.isInstanceOf[mutable.Map[?, ?]]}")
      var mapEvents = 0
      map.onChange(_ => mapEvents += 1)
      map.putAll(map.asMap)
      map.setAll(map.asMap)
      expect("map events for putAll(asMap) and setAll(asMap)", mapEvents, 0)
      log(s"map ${Fmt(map.snapshot)}")
      idle("at the end")
    }

    scenario("collection-computed") {
      // 7.8: `lines()` makes a derived value depend on the whole collection; other reads are untracked (R-P5).
      val lines = ListProperty("a")
      val count = computed { lines().size }
      val stale = computed { lines.size }
      change("count", count)
      log(s"stale.get ${stale.get}")
      lines.add("b")
      log(s"stale.get after lines.add: ${stale.get} (untracked read, R-P5)")
      val tags  = SetProperty(1)
      val size  = computed { tags().size }
      change("tags size", size)
      tags.add(1)
      log("tags.add(1) changes nothing: no evaluation, no event")
      tags.add(2)
      val scores = MapProperty("a" -> 1)
      var runs   = 0
      val a = computed {
        runs += 1
        scores().get("a")
      }
      change("scores(a)", a)
      scores.put("b", 2)
      log(s"scores.put(b, 2): evaluated again (runs $runs), same value, no event")
      scores.put("a", 5)
      invalidation("lines", lines)
      Property.batch {
        lines.add("c")
        lines.remove("c")
      }
      log(s"count ${count.get} after a batch that added and removed c")
      val joined = computed { lines().snapshot.mkString("+") }
      log(s"cold joined ${joined.get}")
      lines(0) = "z"
      log(s"cold joined after lines(0) = z: ${joined.get}")
    }

    scenario("collection-reentrant") {
      // 8.5 for collections: a listener that keeps its own list sorted; later listeners may see the list ahead of their
      // event; G1 and G2 hold for every mirror.
      val tags  = ListProperty("a", "c")
      val probe = Probes.list(tags)
      val w1    = ListWatch("w1", tags, probe)
      val sorter = tags.onChange { _ =>
        log(s"sorter sees ${Fmt(tags.snapshot)}")
        tags.sortInPlace()
      }
      val w2 = ListWatch("w2", tags, probe)
      val counts = MapProperty[String, Int]()
      tags.onChange(_ => counts.put("size", tags.size))
      counts.onChange(c => log(s"counts ${Fmt(c)}"))
      tags.add("b")
      w1.g2()
      w2.g2()
      Property.batch {
        tags.add("0")
        tags.insert(0, "z")
      }
      w1.g2()
      w2.g2()
      sorter.close()
    }

    scenario("collection-skip-pending") {
      // 10.4 for collections: a component's own write dropped for its own listener only, inside a batch.
      val errors = ListProperty[String]()
      val probe  = Probes.list(errors)
      val mirror = ListWatch("mirror", errors, probe)
      val own    = errors.onChange(c => log(s"own listener ${Fmt(c)}"))
      def render(messages: Seq[String]): Unit =
        Property.batch {
          errors.setAll(messages)
          own.skipPending()
        }
      render(Seq("x", "y"))
      errors.add("z")
      Property.batch {
        errors.add("foreign")
        render(Seq("only"))
      }
      log("the foreign add in the same batch is dropped for the own listener too (10.4)")
      mirror.g2()
      val roles = SetProperty("user")
      val rs    = roles.onChange(c => log(s"roles ${Fmt(c)}"))
      Property.batch {
        roles.add("admin")
        rs.skipPending()
        roles.remove("user")
      }
      val names = MapProperty(1 -> "one")
      val ns    = names.onChange(c => log(s"names ${Fmt(c)}"))
      Property.batch {
        names.put(1, "uno")
        ns.skipPending()
        names.put(2, "two")
      }
    }

    scenario("collection-listener-set-during-delivery") {
      // 8.8 for collections: a closed listener is never called again; one registered during a delivery is not called
      // in it.
      val list                     = ListProperty(1)
      var late: Subscription       = null
      var registered: Subscription = null
      list.onChange { c =>
        log(s"first ${Fmt(c)}")
        if late != null && !late.isClosed then
          late.close()
          log("first closed late")
        if registered == null then
          registered = list.onChange(c2 => log(s"registered during a delivery ${Fmt(c2)}"))
          log("first registered a listener")
      }
      late = list.onChange(c => log(s"FAIL late ${Fmt(c)}"))
      list.add(2)
      list.add(3)
      registered.close()
      list.add(4)
    }

    scenario("collection-failures") {
      // 8.7 for collections: a failing listener is collected, the others still run, nothing is undone.
      val list = ListProperty(1)
      list.onChange(_ => throw Boom(1))
      list.onChange(c => log(s"second ${Fmt(c)}"))
      list.onChange(_ => throw Boom(2))
      expectThrow("list.add(2)")(_.isInstanceOf[Boom])(list.add(2))
      log(s"list ${Fmt(list.snapshot)}")
      val set = SetProperty(1)
      set.onChange(_ => throw Boom(3))
      expectThrow("set.add(2)")(_.isInstanceOf[Boom])(set.add(2))
      expect("set contains 2", set.contains(2), true)
      val failing = new Equality[Int]:
        def equal(a: Int, b: Int): Boolean = throw Boom(4)
      val map = MapProperty.from(Seq("k" -> 1), failing)
      map.onChange(c => log(s"FAIL map ${Fmt(c)}"))
      expectThrow("map.put(k, 2) with a failing value equality")(_.isInstanceOf[Boom])(map.put("k", 2))
      expect("map(k)", map("k"), 1)
      idle("at the end")
    }

    scenario("collection-limit") {
      // 8.6 for collections: a list delivered 100 times in one drain is set aside and keeps its steps; the next change
      // delivers them from each listener's baseline.
      val list   = ListProperty[Int]()
      val probe  = Probes.list(list)
      val w      = ListWatch("w", list, probe, quiet = true)
      val grower = list.onChange(_ => if list.size < 150 then list.add(list.size))
      expectThrow("list.add(0)")(_.isInstanceOf[PropagationLimitException])(list.add(0))
      log(s"events ${w.events}, mirror size ${w.mirror.size}, list size ${list.size}")
      list.add(-1)
      log(s"events ${w.events}, mirror size ${w.mirror.size}, list size ${list.size}")
      w.g2()
      grower.close()
      idle("at the end")
    }

    scenario("collection-write-in-computed") {
      // 5.4 for collections: an effective operation on an observed collection inside a body is rejected before
      // anything is stored; an operation that changes nothing is not.
      val list = ListProperty(1)
      list.onChange(c => log(s"FAIL list ${Fmt(c)}"))
      val writer = computed {
        list.add(9)
        0
      }
      expectThrow("writer.get")(_.isInstanceOf[PropertyException])(writer.get)
      log(s"list ${Fmt(list.snapshot)}")
      val set = SetProperty(1)
      set.onChange(c => log(s"FAIL set ${Fmt(c)}"))
      val noop = computed {
        set.add(1)
        set.remove(5)
        set.size
      }
      expect("noop.get", noop.get, 1)
      idle("at the end")
    }

    scenario("collection-fold-failure") {
      // 8.7, G1: a fold that fails (an element's `##` throws while two operations are folded) is collected and moves
      // nothing: the listener keeps its baseline and the collection its record; the next change delivers from there.
      val set   = SetProperty(Touchy(1))
      val probe = Probes.set(set)
      val w     = SetWatch("w", set, probe)
      expectThrow("batch { add(T2); add(T3) }, folded while ## throws")(_.isInstanceOf[Boom]) {
        Property.batch {
          set.add(Touchy(2))
          set.add(Touchy(3))
          Touchy.failing = true
        }
      }
      Touchy.failing = false
      log(s"set ${Fmt(set.snapshot)}; w has received nothing; retained log ${set.node.retainedLog}")
      idle("after the failed fold")
      set.add(Touchy(4))
      w.g2()
      log(s"retained log ${set.node.retainedLog}")
      // A map folds by key in the same way; a plain listener, since the probe would hash the keys too.
      val map = MapProperty(Touchy(1) -> "a")
      map.onChange(c => log(s"map ${Fmt(c)}"))
      expectThrow("batch { put(T2, b); put(T1, c) }, folded while ## throws")(_.isInstanceOf[Boom]) {
        Property.batch {
          map.put(Touchy(2), "b")
          map.put(Touchy(1), "c")
          Touchy.failing = true
        }
      }
      Touchy.failing = false
      map.remove(Touchy(2))
      log(s"map ${Fmt(map.snapshot)}")
      idle("at the end")
    }

    scenario("collection-user-code-changes-the-collection") {
      // 5.5, 7.2: user code that an operation runs before it stores (the equality, `==` and `##`, a predicate) and that
      // changes the collection makes the operation throw ConcurrentModificationException; the operation stores nothing.
      var list: ListProperty[Int] = null
      val meddling = new Equality[Int]:
        def equal(a: Int, b: Int): Boolean =
          if b == 7 then list.add(list.size * 10)
          a == b
      list = ListProperty.from(Seq(1, 2), meddling)
      list.onChange(c => log(s"list ${Fmt(c)}"))
      expectThrow("list(0) = 7, with an equality that adds to the list")(cme)(list(0) = 7)
      expectThrow("list.indexOf(7)")(cme)(list.indexOf(7))
      expectThrow("list.setAll([7, 2, 20])")(cme)(list.setAll(Seq(7, 2, 20)))
      log(s"list ${Fmt(list.snapshot)}: only the equality's own adds happened")
      var scores: MapProperty[String, Int] = null
      var puts                             = 0
      val putting = new Equality[Int]:
        def equal(a: Int, b: Int): Boolean =
          if b == 7 then
            puts += 1
            scores.put(s"x$puts", puts)
          a == b
      scores = MapProperty.from(Seq("k" -> 1, "j" -> 2), putting)
      scores.onChange(c => log(s"map ${Fmt(c)}"))
      expectThrow("map.put(k, 7), with a value equality that puts another key")(cme)(scores.put("k", 7))
      expectThrow("map.setAll([j -> 7])")(cme)(scores.setAll(Seq("j" -> 7)))
      log(s"map ${Fmt(scores.snapshot)}")
      val tags = SetProperty[Any]("a")
      tags.onChange(c => log(s"set ${Fmt(c)}"))
      var hashes = 0
      final class Meddler:
        override def hashCode: Int =
          hashes += 1
          tags.add(s"m$hashes")
          0
        override def toString: String = "Meddler"
      expectThrow("set.add(Meddler)")(cme)(tags.add(Meddler()))
      expectThrow("set.addAll([c, Meddler])")(cme)(tags.addAll(Seq("c", Meddler())))
      expectThrow("set.removeIf(adds to the set)")(cme)(tags.removeIf(e => { if e == "a" then tags.add("z"); false }))
      log(s"set ${Fmt(tags.snapshot)}: c was not added")
      idle("at the end")
    }

    scenario("collection-fatal-error") {
      // 8.7: a fatal error in a collection listener stops the drain and resets the context; a listener not reached keeps
      // its baseline and receives the change with the next delivery. A fatal error in a batch body resets without a
      // drain (11.5); what the body stored stays and is delivered with the next change.
      val list  = ListProperty(1)
      val probe = Probes.list(list)
      val fatal = OutOfMemoryError("fatal list listener")
      var armed = true
      list.onChange { c =>
        log(s"first ${Fmt(c)}")
        if armed then
          armed = false
          throw fatal
      }
      val w = ListWatch("w", list, probe)
      expectThrow("list.add(2) with a fatal first listener")(_ eq fatal)(list.add(2))
      idle("after the fatal listener")
      expect("w events after the fatal listener", w.events, 0)
      list.add(3)
      w.g2()
      val set  = SetProperty(1)
      val sp   = Probes.set(set)
      val sw   = SetWatch("set", set, sp)
      val body = OutOfMemoryError("fatal batch body")
      expectThrow("batch { set.add(2); throw a fatal error }")(_ eq body) {
        Property.batch {
          set.add(2)
          throw body
        }
      }
      idle("after the fatal batch body")
      set.add(3)
      sw.g2()
      val map   = MapProperty(1 -> "a")
      val mp    = Probes.map(map)
      val mw    = MapWatch("map", map, mp)
      val total = computed { map().size }
      val oom   = OutOfMemoryError("fatal derived listener")
      total.onChange((_, n) => if n == 2 then throw oom)
      expectThrow("map.put(2, b) with a fatal listener of a derived value")(_ eq oom)(map.put(2, "b"))
      idle("after the fatal derived listener")
      map.put(3, "c")
      mw.g2()
    }

    scenario("collection-limit-per-drain") {
      // 8.6: a drain that made 100,000 repeat deliveries stops; the list still queued keeps its steps and delivers them
      // with its next change.
      val n         = 1100
      val ls        = Array.fill(n)(ListProperty[Int]())
      var calls     = 0
      var lastSteps = 0
      var stop      = false
      for i <- 0 until n do
        ls(i).onChange { c =>
          calls += 1
          lastSteps = c.steps.length
          if !stop then ls((i + 1) % n).add(calls)
        }
      try
        ls(0).add(0)
        log("FAIL ls(0).add(0) returned")
      catch
        case t: PropagationLimitException =>
          log(s"ok ls(0).add(0) threw PropagationLimitException; names the drain limit: ${t.getMessage.contains("the drain stopped after 100000 repeat deliveries")}")
      expect("listener calls", calls, 101100)
      idle("after the stop")
      stop = true
      val stopped = 101100 % n
      log(s"the drain stopped before delivering ls($stopped) again; its log retains ${ls(stopped).node.retainedLog} entries")
      ls(stopped).add(-1)
      expect("listener calls after the next write to the stopped list", calls, 101101)
      expect("steps in that delivery (the kept add and the new one)", lastSteps, 2)
      expect("ls(stopped) retains no log entry", ls(stopped).node.retainedLog, 0)
    }

    scenario("collection-adapters-by-index") {
      // 7.1, 7.2: the adapters are read-only views; traversals that go through the iterator fail fast, and those that
      // read by index read the live list. A structural change during an index-based traversal is unsupported [U].
      val list = ListProperty(3, 1, 2)
      val seq  = list.asSeq
      log(s"map ${Fmt(seq.map(_ * 10))} foldLeft ${seq.foldLeft(0)(_ + _)} reverse ${Fmt(seq.reverse)}")
      log(s"zipWithIndex ${Fmt(seq.zipWithIndex)} slice(1, 3) ${Fmt(seq.slice(1, 3))} sorted ${Fmt(seq.sorted)}")
      log(s"view.map ${Fmt(seq.view.map(_ + 1).toList)} indexWhere(_ == 2) ${seq.indexWhere(_ == 2)}")
      list(1) = 5
      log(s"after list(1) = 5: map ${Fmt(seq.map(_ * 10))}")
      expectThrow("iterator-based traversal adding to the list")(cme)(seq.iterator.foreach(x => if x == 3 then list.add(9)))
      val set = SetProperty("b", "a")
      log(s"asSet filter ${Fmt(set.asSet.filter(_ < "b").toList)} map ${Fmt(set.asSet.map(_.toUpperCase).toList.sorted)}")
      val map = MapProperty("a" -> 1, "b" -> 2)
      log(s"asMap view.mapValues ${Fmt(map.asMap.view.mapValues(_ * 2).toList)} keys ${Fmt(map.asMap.keys.toList)}")
      expectThrow("asMap foreach putting a new key")(cme)(map.asMap.foreach((k, _) => if k == "a" then map.put("c", 3)))
      idle("at the end")
    }

    scenario("collection-order-sources-first") {
      // 8.3: sources (scalars and collections) by their first mutation, then derived values.
      val a     = Property(0)
      val list  = ListProperty[Int]()
      val map   = MapProperty[String, Int]()
      val total = computed { list().size + a() + map().size }
      change("total", total)
      a.onChange((o, n) => log(s"a ($o, $n)"))
      map.onChange(c => log(s"map ${Fmt(c)}"))
      list.onChange(c => log(s"list ${Fmt(c)}"))
      Property.batch {
        list.add(1)
        a.set(1)
        map.put("x", 1)
        list.add(2)
      }
    }
