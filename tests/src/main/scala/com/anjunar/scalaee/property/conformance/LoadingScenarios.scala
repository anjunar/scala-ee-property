package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 7.9 (XR-O2): collections that load on access. A list, set or map that is not loaded calls its loader at its next
  * read or write; the loader fills it with an ordinary write, which notifies nobody while nobody observes the
  * collection; `Property.inPropagation` lets a loader refuse to load inside a batch, a delivery or a derived value's
  * body (Q-O13 of Scala EE ORM).
  */
object LoadingScenarios:
  private def pe(t: Throwable): Boolean = t.isInstanceOf[PropertyException]

  /** A loader that counts its calls and fills `target` with `content`. */
  private final class Counting(target: () => Unit)(using log: Log):
    var calls = 0
    val loader: () => Unit = () =>
      calls += 1
      log(s"loader call $calls, inPropagation ${Property.inPropagation}")
      target()

  def register(): Unit =

    scenario("load-list-on-access") {
      // Listeners registered while the list is not loaded receive the load as Inserted(0, ...): to them the list was
      // empty until it was filled (7.9).
      val lines = ListProperty[String]()
      lazy val c: Counting = Counting(() => lines.fill(Seq("a", "b")))
      lines.unload(c.loader)
      expect("isLoaded after unload", lines.isLoaded, false)
      log(s"toString ${lines.toString}")
      val sub = lines.onChange(ch => log(s"listener ${Fmt(ch.steps)}"))
      val inv = lines.onInvalidate(() => log("invalidated"))
      expect("isLoaded after onChange and onInvalidate", lines.isLoaded, false)
      expect("calls before the first read", c.calls, 0)
      expect("size", lines.size, 2)
      expect("isLoaded after size", lines.isLoaded, true)
      expect("calls", c.calls, 1)
      expect("snapshot", lines.snapshot, Vector("a", "b"))
      lines.add("c")
      expect("calls after a later write", c.calls, 1)
      log(s"toString ${lines.toString}")
      sub.close()
      inv.close()
      idle("at the end")
    }

    scenario("load-list-every-read-and-write") {
      // Every read and write of the list's API loads first; the read or the write then sees the loaded elements.
      def fresh(): (ListProperty[String], Counting) =
        val l = ListProperty[String]()
        lazy val c: Counting = Counting(() => l.fill(Seq("x", "y", "z")))
        l.unload(c.loader)
        (l, c)
      def check(label: String)(op: ListProperty[String] => Any): Unit =
        val (l, c) = fresh()
        val r      = op(l)
        log(s"$label = ${Fmt(r)}: loaded ${l.isLoaded}, calls ${c.calls}, list ${Fmt(l.snapshot)}")
      check("size")(_.size)
      check("isEmpty")(_.isEmpty)
      check("apply(1)")(_(1))
      check("tracked apply() in computed")(l => computed(l().size).get)
      check("iterator.toVector")(_.iterator.toVector)
      check("indexOf(z)")(_.indexOf("z"))
      check("contains(y)")(_.contains("y"))
      check("snapshot")(_.snapshot)
      check("asSeq.length")(_.asSeq.length)
      check("asSeq(0)")(_.asSeq(0))
      check("asSeq.iterator.toVector")(_.asSeq.iterator.toVector)
      check("load()")(_.load())
      check("add(w)")(_.add("w"))
      check("addAll(v, w)")(_.addAll(Seq("v", "w")))
      check("insert(0, w)")(_.insert(0, "w"))
      check("insertAll(1, v w)")(_.insertAll(1, Seq("v", "w")))
      check("update(0, X)")(l => l(0) = "X")
      check("removeAt(0)")(_.removeAt(0))
      check("removeRange(0, 2)")(_.removeRange(0, 2))
      check("remove(y)")(_.remove("y"))
      check("removeIf(== x)")(_.removeIf(_ == "x"))
      check("move(0, 2)")(_.move(0, 2))
      check("sortInPlace() reversed")(_.sortInPlace()(using Ordering.String.reverse))
      check("setAll(x, q)")(_.setAll(Seq("x", "q")))
      check("clear()")(_.clear())
      // What does not load.
      val (l, c) = fresh()
      val seq    = l.asSeq
      log(s"isLoaded ${l.isLoaded}, toString ${l.toString}, asSeq.knownSize ${seq.knownSize}, calls ${c.calls}")
      val sub = l.onChange(_ => ())
      sub.close()
      log(s"after onChange: loaded ${l.isLoaded}, calls ${c.calls}")
      idle("at the end")
    }

    scenario("load-set-and-map-every-read-and-write") {
      def set(label: String)(op: SetProperty[String] => Any): Unit =
        val s = SetProperty[String]()
        lazy val c: Counting = Counting(() => s.fill(Seq("a", "b", "a")))
        s.unload(c.loader)
        val r = op(s)
        log(s"set $label = ${Fmt(r)}: loaded ${s.isLoaded}, calls ${c.calls}, set ${Fmt(s.snapshot)}")
      set("size")(_.size)
      set("isEmpty")(_.isEmpty)
      set("contains(b)")(_.contains("b"))
      set("tracked apply() in computed")(s => computed(s().size).get)
      set("iterator.toVector")(_.iterator.toVector)
      set("snapshot")(_.snapshot)
      set("toSet.size")(_.toSet.size)
      set("asSet.contains(a)")(_.asSet.contains("a"))
      set("asSet.size")(_.asSet.size)
      set("load()")(_.load())
      set("add(c)")(_.add("c"))
      set("addAll(c, d)")(_.addAll(Seq("c", "d")))
      set("remove(a)")(_.remove("a"))
      set("removeAll(a, b)")(_.removeAll(Seq("a", "b")))
      set("removeIf(== b)")(_.removeIf(_ == "b"))
      set("setAll(b, c)")(_.setAll(Seq("b", "c")))
      set("clear()")(_.clear())
      def map(label: String)(op: MapProperty[String, Int] => Any): Unit =
        val m = MapProperty[String, Int]()
        lazy val c: Counting = Counting(() => m.fill(Seq("a" -> 1, "b" -> 2, "a" -> 3)))
        m.unload(c.loader)
        val r = op(m)
        log(s"map $label = ${Fmt(r)}: loaded ${m.isLoaded}, calls ${c.calls}, map ${Fmt(m.snapshot)}")
      map("size")(_.size)
      map("isEmpty")(_.isEmpty)
      map("get(a)")(_.get("a"))
      map("apply(b)")(_("b"))
      map("contains(b)")(_.contains("b"))
      map("tracked apply() in computed")(m => computed(m().size).get)
      map("iterator.toVector")(_.iterator.toVector)
      map("snapshot")(_.snapshot)
      map("asMap.get(a)")(_.asMap.get("a"))
      map("asMap.contains(a)")(_.asMap.contains("a"))
      map("asMap.size")(_.asMap.size)
      map("load()")(_.load())
      map("put(c, 4)")(_.put("c", 4))
      map("update(a, 9)")(m => m("a") = 9)
      map("putAll(c 4, d 5)")(_.putAll(Seq("c" -> 4, "d" -> 5)))
      map("remove(a)")(_.remove("a"))
      map("removeIf(value > 2)")(_.removeIf((_, v) => v > 2))
      map("setAll(b 2, c 4)")(_.setAll(Seq("b" -> 2, "c" -> 4)))
      map("clear()")(_.clear())
      val s = SetProperty[String]()
      val m = MapProperty[String, Int]()
      s.unload(() => s.fill(Nil))
      m.unload(() => m.fill(Nil))
      log(
        s"toString ${s.toString} and ${m.toString}; " +
          s"asSet.knownSize ${s.asSet.knownSize}, asMap.knownSize ${m.asMap.knownSize}"
      )
      idle("at the end")
    }

    scenario("load-write-sees-the-loaded-elements") {
      // A write to a collection that is not loaded loads it first; its listener, registered before, receives the load
      // and then the write's steps relative to the loaded elements (7.9).
      val lines = ListProperty[String]()
      lines.unload(() => lines.fill(Seq("a", "b", "c")))
      val w = lines.onChange(ch => log(s"lines ${Fmt(ch.steps)}"))
      lines.setAll(Seq("a", "c", "d"))
      expect("lines", lines.snapshot, Vector("a", "c", "d"))
      val tags = SetProperty[String]()
      tags.unload(() => tags.fill(Seq("x", "y")))
      val t = tags.onChange(ch => log(s"tags added ${Fmt(ch.added)} removed ${Fmt(ch.removed)}"))
      tags.add("y")
      log("tags.add(y) on the loaded set: no event")
      tags.add("z")
      val scores = MapProperty[String, Int]()
      scores.unload(() => scores.fill(Seq("m" -> 1)))
      val s = scores.onChange(ch => log(s"scores ${Fmt(ch.steps)}"))
      scores("m") = 2
      // The same inside a batch: the load happens at the write, the delivery at the batch's end.
      val later = ListProperty[String]()
      later.unload(() => later.fill(Seq("p")))
      val l = later.onChange(ch => log(s"later ${Fmt(ch.steps)}"))
      Property.batch {
        later.add("q")
        log(s"in the batch: later ${Fmt(later.snapshot)}")
      }
      w.close(); t.close(); s.close(); l.close()
      idle("at the end")
    }

    scenario("load-rules") {
      val full = ListProperty("a")
      expectThrow("unload a list that is not empty")(pe)(full.unload(() => ()))
      val empty = ListProperty[String]()
      expectThrow("unload with a null loader")(_.isInstanceOf[NullPointerException])(empty.unload(null))
      expect("isLoaded after the refusals", (full.isLoaded, empty.isLoaded), (true, true))
      expectThrow("fill a loaded list")(pe)(full.fill(Seq("b")))
      expect("full after the refused fill", full.snapshot, Vector("a"))

      // A second unload replaces the loader.
      val replaced = ListProperty[String]()
      replaced.unload(() => replaced.fill(Seq("first")))
      replaced.unload(() => replaced.fill(Seq("second")))
      expect("replaced loader", replaced.snapshot, Vector("second"))

      // A loader that throws: the access fails, the list stays not loaded, the next access calls the loader again.
      val failing = ListProperty[String]()
      var fail    = true
      failing.unload(() => if fail then throw Boom(1) else failing.fill(Seq("ok")))
      expectThrow("read with a failing loader")(_.isInstanceOf[Boom])(failing.size)
      expect("isLoaded after the failure", failing.isLoaded, false)
      fail = false
      expect("read again", failing.snapshot, Vector("ok"))

      // A loader that returns without filling.
      val lazyLoader = ListProperty[String]()
      lazyLoader.unload(() => ())
      expectThrow("read with a loader that does not fill")(pe)(lazyLoader.size)
      expect("isLoaded after it", lazyLoader.isLoaded, false)

      // A loader that reads or unloads its own list.
      val selfReading = ListProperty[String]()
      selfReading.unload(() => selfReading.size)
      expectThrow("read with a loader that reads its own list")(pe)(selfReading.size)
      val selfUnloading = ListProperty[String]()
      selfUnloading.unload(() => selfUnloading.unload(() => ()))
      expectThrow("read with a loader that unloads its own list")(pe)(selfUnloading.size)

      // One load fills several collections (the ORM's batch of owners): the loader of the first one fills both.
      val first  = ListProperty[String]()
      val second = ListProperty[String]()
      var calls  = 0
      val both: () => Unit = () =>
        calls += 1
        if !first.isLoaded then first.fill(Seq("1a"))
        if !second.isLoaded then second.fill(Seq("2a", "2b"))
      first.unload(both)
      second.unload(both)
      expect("first", first.snapshot, Vector("1a"))
      expect("second loaded by the first's load", second.isLoaded, true)
      expect("second", second.snapshot, Vector("2a", "2b"))
      expect("loader calls", calls, 1)

      // Unloading again after a load: an empty, unobserved list can be unloaded again.
      val again = ListProperty[String]()
      again.unload(() => again.fill(Nil))
      expect("again size", again.size, 0)
      again.unload(() => again.fill(Seq("reloaded")))
      expect("again after a second unload", again.snapshot, Vector("reloaded"))
      idle("at the end")
    }

    scenario("load-in-propagation") {
      // Property.inPropagation is false between operations and true inside a batch, a delivery and a derived value's
      // body; a loader that refuses there leaves the collection not loaded, and the read after the batch loads it.
      expect("top level", Property.inPropagation, false)
      Property.batch(expect("in a batch", Property.inPropagation, true))
      val p   = Property(0)
      val sub = p.onChange((_, _) => log(s"listener: inPropagation ${Property.inPropagation}"))
      p.set(1)
      sub.close()
      expect("in a computed body", computed(Property.inPropagation).get, true)
      expect("after them", Property.inPropagation, false)

      val lines = ListProperty[String]()
      lines.unload { () =>
        if Property.inPropagation then throw PropertyException("not loaded during propagation (refused by the loader)")
        lines.fill(Seq("a"))
      }
      Property.batch {
        expectThrow("read inside a batch")(pe)(lines.size)
      }
      expect("isLoaded after the batch", lines.isLoaded, false)
      val n = computed(lines().size)
      expectThrow("tracked read inside a computed body")(pe)(n.get)
      expect("isLoaded after the computed", lines.isLoaded, false)
      expect("read at top level", lines.size, 1)
      expect("the cold computed now", n.get, 1)

      // A hot derived value whose load was refused recovers when the collection is loaded: its tracked read recorded
      // the dependency all the same, so the fill marks it (7.9).
      val hotLines = ListProperty[String]()
      hotLines.unload { () =>
        if Property.inPropagation then
          throw PropertyException("not loaded inside a derived value (refused by the loader)")
        hotLines.fill(Seq("a"))
      }
      val hn  = computed(hotLines().size)
      val hot = hn.onInvalidate(() => log("hn invalidated"))
      expectThrow("the hot computed")(pe)(hn.get)
      expect("read at top level", hotLines.size, 1)
      expect("the hot computed after the load", hn.get, 1)
      hotLines.add("b")
      expect("the hot computed after a change", hn.get, 2)
      hot.close()
      idle("at the end")
    }

    scenario("load-cold-derived-value") {
      // A cold derived value that read the list while it was empty and loaded reads it again after `unload`, and that
      // read loads it (5.3, 7.9).
      val lines = ListProperty[String]()
      val n     = computed(lines().size)
      expect("n before", n.get, 0)
      lines.unload(() => lines.fill(Seq("a", "b")))
      expect("isLoaded after unload", lines.isLoaded, false)
      expect("n after unload", n.get, 2)
      expect("isLoaded after n.get", lines.isLoaded, true)
      // Observed after the unload: the derived value becomes hot and reads the list in its body, where the list, which
      // it observes now, cannot be filled, since the fill is a write inside a body (5.4); a read at top level loads the
      // list and marks the derived value, which recovers.
      val more = ListProperty[String]()
      val m    = computed(more().size)
      expect("m before", m.get, 0)
      more.unload(() => more.fill(Seq("x")))
      val sub = m.onInvalidate(() => log("m invalidated"))
      expect("isLoaded after observing m", more.isLoaded, false)
      expectThrow("m")(pe)(m.get)
      expect("read at top level", more.size, 1)
      expect("m after the load", m.get, 1)
      more.add("y")
      sub.close()
      // A derived value observed for the first time loads a list it reads in its body: the list is loaded before the
      // dependency is recorded, so nobody observes it yet when it is filled.
      val fresh = ListProperty[String]()
      fresh.unload(() => fresh.fill(Seq("f")))
      val f    = computed(fresh().size)
      val fsub = f.onChange((o, v) => log(s"f ($o, $v)"))
      expect("isLoaded after observing f", fresh.isLoaded, true)
      expect("f", f.get, 1)
      fresh.add("g")
      fsub.close()
      idle("at the end")
    }

    scenario("load-observed") {
      // The ORM's refresh (14.2): the owner clears an observed collection and unloads it; to its listeners and derived
      // values it is empty until the fill, an ordinary write, reports what it stores (7.9). A mirror kept from the
      // changes equals the list after each delivery.
      val lines               = ListProperty("a", "b")
      var mirror: Vector[Any] = lines.snapshot
      val sub = lines.onChange { ch =>
        log(s"lines ${Fmt(ch.steps)}")
        Mirrors.list(mirror, ch.steps) match
          case Right(m)     => mirror = m
          case Left(reason) => log(s"mirror FAIL: $reason")
      }
      val inv   = lines.onInvalidate(() => log("lines invalidated"))
      val count = computed(lines().size)
      val csub  = count.onChange((o, v) => log(s"count ($o, $v)"))
      lazy val calls: Counting = Counting(() => lines.fill(Seq("c", "d", "e")))
      if lines.isLoaded then lines.clear()
      lines.unload(calls.loader)
      expect("isLoaded after the refresh", lines.isLoaded, false)
      expect("mirror after the refresh", mirror, Vector.empty[String])
      expect("count after the refresh", count.get, 0)
      expect("size", lines.size, 3)
      expect("mirror after the load", mirror, Vector("c", "d", "e"))
      expect("count after the load", count.get, 3)
      expect("loader calls", calls.calls, 1)

      // Inside a batch the load is delivered with the batch, together with the write that caused it.
      lines.clear()
      lines.unload(() => lines.fill(Seq("x")))
      Property.batch(lines.add("y"))
      expect("mirror after the batch", mirror, Vector("x", "y"))

      // A fill that stores nothing is a change all the same, from not loaded to loaded: invalidation listeners and
      // derived values learn of it, a change listener receives nothing.
      lines.clear()
      lines.unload(() => lines.fill(Nil))
      log("an empty load")
      expect("size after an empty load", lines.size, 0)

      // A loader that fails before it stores: the list stays not loaded, nobody is notified.
      var fail = true
      lines.unload(() => if fail then throw Boom(2) else lines.fill(Seq("z")))
      expectThrow("read with a failing loader")(_.isInstanceOf[Boom])(lines.size)
      expect("isLoaded after the failure", lines.isLoaded, false)
      fail = false
      expect("read again", lines.snapshot, Vector("z"))
      expect("mirror at the end", mirror, Vector("z"))

      // A set and a map: the fill is reported as added elements and entries.
      val tags = SetProperty[String]()
      val t    = tags.onChange(ch => log(s"tags added ${Fmt(ch.added)} removed ${Fmt(ch.removed)}"))
      tags.unload(() => tags.fill(Seq("p", "q", "p")))
      expect("tags", tags.size, 2)
      val scores = MapProperty[String, Int]()
      val s      = scores.onChange(ch => log(s"scores ${Fmt(ch.steps)}"))
      scores.unload(() => scores.fill(Seq("m" -> 1, "n" -> 2, "m" -> 3)))
      expect("scores", scores.snapshot, Map("m" -> 3, "n" -> 2))
      sub.close(); inv.close(); csub.close(); t.close(); s.close()
      idle("at the end")
    }
