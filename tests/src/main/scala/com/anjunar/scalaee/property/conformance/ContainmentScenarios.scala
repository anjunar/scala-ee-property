package com.anjunar.scalaee.property.conformance

import com.anjunar.scalaee.property.*
import Scenarios.*

/** 7.10 (1.1, the ORM's XR-O5): containment hooks. A list, set or scalar holder calls its hook inside every operation
  * that changes its content, after the operation stored and moved the version, before any listener runs, with the
  * elements that left and then the elements that entered. The ORM keeps owned entities' `@Owner` members with it; the
  * `Child` and `OwnerHook` below are that use.
  */
object ContainmentScenarios:
  private def pe(t: Throwable): Boolean = t.isInstanceOf[PropertyException]

  /** Logs every call. */
  private final class Recorder(name: String)(using log: Log) extends Containment[Any]:
    def left(element: Any): Unit    = log(s"$name left ${Fmt(element)}")
    def entered(element: Any): Unit = log(s"$name entered ${Fmt(element)}")

  /** An owned entity with its owner pointer, as the ORM's 14.3 has it. */
  private final class Child(val name: String):
    val owner: Property[Option[String]] = Property(None)
    override def toString: String       = name

  /** The ORM's hook: sets the owner when a child enters, clears it when it leaves while it still points here. A child
    * named in `failOn` makes it throw `Boom(1)` before it writes.
    */
  private final class OwnerHook(parent: String, failOn: String = "")(using log: Log) extends Containment[Child]:
    def left(c: Child): Unit =
      log(s"hook left $c")
      if c.name == failOn then throw Boom(1)
      if c.owner.get.contains(parent) then c.owner.set(None)
    def entered(c: Child): Unit =
      log(s"hook entered $c")
      if c.name == failOn then throw Boom(1)
      c.owner.set(Some(parent))

  private def owners(cs: Child*): String = cs.map(c => s"$c:${c.owner.get.getOrElse("-")}").mkString(" ")

  /** A set element equal by key only, so that the stored instance can be told from an equal one. */
  private final class Tagged(val key: Int, val tag: String):
    override def equals(o: Any): Boolean = o match
      case i: Tagged => i.key == key
      case _       => false
    override def hashCode: Int      = key
    override def toString: String   = s"$key/$tag"

  def register(): Unit =

    scenario("containment-list-operations") {
      // What each list operation reports: entered for inserted elements, left for removed ones, both for a
      // replacement; every left before every entered; nothing for move and sort (Moved, Permuted).
      val l = ListProperty("a", "b", "c")
      l.containment(Recorder("hook"))
      def op(label: String)(body: => Any): Unit =
        log(s"-- $label")
        body
        log(s"list ${Fmt(l.snapshot)}")
      op("add(d)")(l.add("d"))
      op("addAll(e, f)")(l.addAll(Seq("e", "f")))
      op("addAll() empty")(l.addAll(Nil))
      op("insert(0, x)")(l.insert(0, "x"))
      op("insertAll(1, y z)")(l.insertAll(1, Seq("y", "z")))
      op("update(0, X)")(l(0) = "X")
      op("update(0, X) equal: no change")(l(0) = "X")
      op("removeAt(0)")(l.removeAt(0))
      op("removeRange(0, 2)")(l.removeRange(0, 2))
      op("removeRange(1, 1) empty")(l.removeRange(1, 1))
      op("remove(b)")(l.remove("b"))
      op("remove(q) absent")(l.remove("q"))
      op("removeIf(> d)")(l.removeIf(_ > "d"))
      op("removeIf(== q) nothing")(l.removeIf(_ == "q"))
      op("move(0, 2)")(l.move(0, 2))
      op("sortInPlace()")(l.sortInPlace())
      op("setAll(d c a): a reordering")(l.setAll(Seq("d", "c", "a")))
      op("setAll(c a b e)")(l.setAll(Seq("c", "a", "b", "e")))
      op("setAll(c a b e) equal: no change")(l.setAll(Seq("c", "a", "b", "e")))
      op("setAll(p a q e r): two hunks")(l.setAll(Seq("p", "a", "q", "e", "r")))
      op("clear()")(l.clear())
      op("clear() empty")(l.clear())
      idle("at the end")
    }

    scenario("containment-set-operations") {
      // A set reports the stored instance; an element equal to one present is no change and reported never: a set
      // replaces nothing (7.5, Q-P39).
      val s = SetProperty(Tagged(1, "one"))
      s.containment(Recorder("hook"))
      def op(label: String)(body: => Any): Unit =
        log(s"-- $label")
        body
        log(s"set ${Fmt(s.snapshot)}")
      op("add(2/two)")(s.add(Tagged(2, "two")))
      op("add(1/other) equal: no change")(s.add(Tagged(1, "other")))
      op("addAll(2/x, 3/three, 4/four, 3/y)")(s.addAll(Seq(Tagged(2, "x"), Tagged(3, "three"), Tagged(4, "four"), Tagged(3, "y"))))
      op("remove(1/z): the stored 1/one leaves")(s.remove(Tagged(1, "z")))
      op("remove(9/z) absent")(s.remove(Tagged(9, "z")))
      op("removeAll(2/z, 9/z)")(s.removeAll(Seq(Tagged(2, "z"), Tagged(9, "z"))))
      op("removeIf(key > 3)")(s.removeIf(_.key > 3))
      op("setAll(3/w, 5/five, 6/six)")(s.setAll(Seq(Tagged(3, "w"), Tagged(5, "five"), Tagged(6, "six"))))
      op("clear()")(s.clear())
      op("clear() empty")(s.clear())
      idle("at the end")
    }

    scenario("containment-scalar") {
      // A scalar holder (the ORM's owned to-one entity) reports left(old) and entered(new) for an effective write,
      // also one through a bidirectional binding; a bound property takes no hook, and one with a hook cannot be bound.
      val p = Property[Option[String]](None)
      p.containment(Recorder("hook"))
      log("-- set(Some(a))"); p.set(Some("a"))
      log("-- set(Some(a)) equal: no change"); p.set(Some("a"))
      log("-- set(Some(b))"); p.set(Some("b"))
      log("-- modify(_ => None)"); p.modify(_ => None)
      val q = Property[Option[String]](Some("q"))
      log("-- bindBidirectional(q): p adopts q's value")
      val sub = p.bindBidirectional(q)
      log("-- q.set(Some(r)): the binding writes p")
      q.set(Some("r"))
      sub.close()
      expect("p", p.get, Some("r"))
      expectThrow("bind a property with a hook")(pe)(p.bind(q))
      val bound = Property[Option[String]](None)
      val b     = bound.bind(q)
      expectThrow("a hook on a bound property")(pe)(bound.containment(Recorder("never")))
      b.close()
      expectThrow("a second hook")(pe)(p.containment(Recorder("second")))
      expectThrow("a null hook")(_.isInstanceOf[NullPointerException])(Property(0).containment(null))
      idle("at the end")
    }

    scenario("containment-timing") {
      // The owner is right when the operation returns, also inside a batch and a listener; listeners run afterwards,
      // the holder's before the owner's, and each sees the other's state.
      locally {
        log("-- nothing observed")
        val lines = ListProperty[Child]()
        lines.containment(OwnerHook("P"))
        val a = Child("a")
        lines.add(a)
        log(s"after add: ${owners(a)}")
      }
      locally {
        log("-- the list and the owner observed")
        val lines = ListProperty[Child]()
        lines.containment(OwnerHook("P"))
        val a  = Child("a")
        val s1 = lines.onChange(ch => log(s"lines ${Fmt(ch.steps)}, ${owners(a)}"))
        val s2 = a.owner.onChange((o, n) => log(s"a.owner (${Fmt(o)}, ${Fmt(n)}), lines size ${lines.size}"))
        lines.add(a)
        log("add returned")
        s1.close(); s2.close()
      }
      locally {
        log("-- inside Property.batch: the hook runs at once, listeners at the end; add and remove coalesce")
        val lines = ListProperty[Child]()
        lines.containment(OwnerHook("P"))
        val (a, b) = (Child("a"), Child("b"))
        val s1 = lines.onChange(ch => log(s"lines ${Fmt(ch.steps)}"))
        val s2 = a.owner.onChange((o, n) => log(s"a.owner (${Fmt(o)}, ${Fmt(n)})"))
        val s3 = b.owner.onChange((o, n) => log(s"b.owner (${Fmt(o)}, ${Fmt(n)})"))
        Property.batch {
          lines.add(a)
          log(s"in the batch after add(a): ${owners(a)}, inPropagation ${Property.inPropagation}")
          lines.add(b)
          lines.remove(a)
          log(s"in the batch after add(b), remove(a): ${owners(a, b)}")
        }
        log(s"after the batch: ${owners(a, b)}")
        s1.close(); s2.close(); s3.close()
      }
      locally {
        log("-- inside another property's listener: the hook at once, the owner's listener later in the drain")
        val trigger = Property(0)
        val lines   = ListProperty[Child]()
        lines.containment(OwnerHook("P"))
        val a  = Child("a")
        val s1 = a.owner.onChange((o, n) => log(s"a.owner (${Fmt(o)}, ${Fmt(n)})"))
        val s2 = trigger.onChange { (_, _) =>
          lines.add(a)
          log(s"in trigger's listener after add: ${owners(a)}")
        }
        trigger.set(1)
        s1.close(); s2.close()
      }
      locally {
        log("-- a reordering setAll: left and entered, the owner's listeners see no change")
        val lines = ListProperty[Child]()
        lines.containment(OwnerHook("P"))
        val (a, b, c) = (Child("a"), Child("b"), Child("c"))
        lines.addAll(Seq(a, b, c))
        val subs = Seq(a, b, c).map(x => x.owner.onChange((o, n) => log(s"$x.owner (${Fmt(o)}, ${Fmt(n)})")))
        lines.setAll(Seq(c, a, b))
        log(s"after setAll: ${owners(a, b, c)}")
        subs.foreach(_.close())
      }
      locally {
        log("-- a hot derived value over the list and the owners: one consistent recomputation (8.4)")
        val lines = ListProperty[Child]()
        lines.containment(OwnerHook("P"))
        val view = computed(lines().snapshot.map(x => s"$x:${x.owner().getOrElse("-")}").mkString(","))
        val sub  = view.onChange((o, n) => log(s"view (${Fmt(o)}, ${Fmt(n)})"))
        lines.addAll(Seq(Child("a"), Child("b")))
        sub.close()
      }
      locally {
        log("-- the hook reads a cold derived value over the list: it sees the new content")
        val lines = ListProperty[Child]()
        val count = computed(lines().size)
        log(s"count before ${count.get}")
        lines.containment(new Containment[Child]:
          def left(c: Child): Unit    = ()
          def entered(c: Child): Unit = log(s"hook entered $c: count ${count.get}, size ${lines.size}")
        )
        lines.add(Child("a"))
      }
      idle("at the end")
    }

    scenario("containment-failure") {
      // A throwing hook: the operation's change stays and is delivered, the throwable propagates from the operation,
      // the elements not yet reported are not reported (8.7).
      val lines = ListProperty[Child]()
      lines.containment(OwnerHook("P", failOn = "b"))
      val (a, b, c) = (Child("a"), Child("b"), Child("c"))
      val sub = lines.onChange(ch => log(s"lines ${Fmt(ch.steps)}"))
      attempt("addAll(a, b, c)")(lines.addAll(Seq(a, b, c)))
      log(s"list ${Fmt(lines.snapshot)}, ${owners(a, b, c)}")
      idle("after addAll")
      log("-- inside a batch")
      attempt("batch { removeAt(1); add(d) }") {
        Property.batch {
          lines.removeAt(1)
          lines.add(Child("d"))
        }
      }
      log(s"list ${Fmt(lines.snapshot)}")
      sub.close()
      log("-- a scalar holder")
      val one = Property[Option[Child]](None)
      one.containment(new Containment[Option[Child]]:
        def left(o: Option[Child]): Unit    = log(s"one left ${Fmt(o)}")
        def entered(o: Option[Child]): Unit =
          log(s"one entered ${Fmt(o)}")
          throw Boom(2)
      )
      val s2 = change("one", one)
      attempt("set(Some(a))")(one.set(Some(a)))
      expect("one", one.get, Some(a))
      s2.close()
      idle("at the end")
    }

    scenario("containment-rules") {
      val twice = ListProperty[String]()
      twice.containment(Recorder("h"))
      expectThrow("a second hook on a list")(pe)(twice.containment(Recorder("i")))
      expectThrow("a null hook on a set")(_.isInstanceOf[NullPointerException])(SetProperty[String]().containment(null))

      log("-- a write inside a derived value's body: refused before anything changes (5.4)")
      val hooked = ListProperty[String]()
      hooked.containment(Recorder("hooked"))
      val plain = ListProperty[String]()
      val body  = computed {
        val r1 = try { plain.add("x"); "plain written" } catch case t: PropertyException => "plain refused"
        val r2 = try { hooked.add("y"); "hooked written" } catch case t: PropertyException => "hooked refused"
        s"$r1, $r2"
      }
      log(s"body ${body.get}; hooked ${Fmt(hooked.snapshot)}")

      log("-- unload, fill and loading report nothing; the operation after a load reports")
      val loaded = ListProperty[String]()
      loaded.containment(Recorder("loaded"))
      loaded.unload(() => loaded.fill(Seq("a", "b")))
      loaded.add("c")
      log(s"loaded ${Fmt(loaded.snapshot)}")
      val inBody = ListProperty[String]()
      inBody.containment(Recorder("inBody"))
      inBody.unload(() => inBody.fill(Seq("a")))
      attempt("a hooked list nobody observes, loaded inside a derived value's body")(computed(inBody().size).get)
      val observed = SetProperty[String]()
      observed.containment(Recorder("observed"))
      observed.unload(() => observed.fill(Seq("x")))
      val sub = observed.onChange(ch => log(s"observed added ${Fmt(ch.added)}"))
      observed.load()
      sub.close()

      log("-- a hook that writes another hooked holder: its hook runs inside")
      val inner = ListProperty[String]()
      inner.containment(Recorder("inner"))
      val outer = ListProperty[String]()
      outer.containment(new Containment[String]:
        def left(e: String): Unit    = { log(s"outer left $e"); inner.remove(e) }
        def entered(e: String): Unit = { log(s"outer entered $e"); inner.add(e) }
      )
      val s2 = inner.onChange(ch => log(s"inner ${Fmt(ch.steps)}"))
      outer.addAll(Seq("m", "n"))
      outer.removeAt(0)
      log(s"outer ${Fmt(outer.snapshot)}, inner ${Fmt(inner.snapshot)}")
      s2.close()
      idle("at the end")
    }

    scenario("containment-occurrences") {
      // A list reports occurrences: removing one of two equal elements reports it as left. The hook runs after the
      // change and can ask the list.
      val lines = ListProperty[String]()
      lines.containment(new Containment[String]:
        def left(e: String): Unit    = log(s"left $e, still contained ${lines.contains(e)}")
        def entered(e: String): Unit = log(s"entered $e")
      )
      lines.addAll(Seq("a", "a", "b"))
      lines.removeAt(0)
      lines.update(0, "b")
      log(s"list ${Fmt(lines.snapshot)}")
      idle("at the end")
    }
