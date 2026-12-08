//> using scala 3.9.0
//> using options -deprecation -feature

// XR-O5 model: the containment hook prototyped on a copy of Property's core (the model's MODEL markers), run against
// the scenarios its design has to settle. Each scenario prints what code and listeners observe, then checks it.

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.internal.Context

final class Parent(val name: String):
  override def toString: String = name

final class Child(val name: String):
  val owner: Property[Option[Parent]] = Property(None)
  override def toString: String = name

/** The ORM's hook: sets the owner when a child enters, clears it when it leaves, and records the calls. */
final class OwnerHook(parent: Parent, calls: StringBuilder, failOn: String = null) extends Containment[Child]:
  def left(c: Child): Unit =
    calls ++= s" -$c"
    if c.name == failOn then throw IllegalStateException(s"hook failed on $c")
    c.owner.set(None)
  def entered(c: Child): Unit =
    calls ++= s" +$c"
    if c.name == failOn then throw IllegalStateException(s"hook failed on $c")
    c.owner.set(Some(parent))

object Model:
  private var failures = 0
  private def check(what: String, ok: Boolean, detail: => String = ""): Unit =
    println(s"  ${if ok then "ok  " else "FAIL"} $what${if ok then "" else s" ($detail)"}")
    if !ok then failures += 1

  private def owners(cs: Child*): String = cs.map(c => s"$c:${c.owner.get.fold("-")(_.name)}").mkString(" ")

  def main(args: Array[String]): Unit =
    val p = Parent("P")

    println("== 1 add, nothing observed: the owner is right when add returns")
    locally {
      val calls = StringBuilder()
      val l     = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      val a = Child("a")
      l.add(a)
      check("owner set at return", a.owner.get.contains(p), owners(a))
      check("hook called once", calls.toString == " +a", calls.toString)
      check("context idle", Context.current.isIdle)
    }

    println("== 2 add, list and owner observed: listeners after the operation, the list's first")
    locally {
      val calls = StringBuilder()
      val seen  = StringBuilder()
      val l     = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      val a = Child("a")
      l.onChange(ch => seen ++= s" list(${ch.steps.size} step, owner ${owners(a)})")
      a.owner.onChange((o, n) => seen ++= s" owner($o->$n, list size ${l.size})")
      l.add(a)
      check("both listeners ran, list first, each saw the other's state", seen.toString == " list(1 step, owner a:P) owner(None->Some(P), list size 1)", seen.toString)
    }

    println("== 3 inside Property.batch: add then remove, the owner listener sees no change")
    locally {
      val calls = StringBuilder()
      val seen  = StringBuilder()
      val l     = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      val a = Child("a")
      a.owner.onChange((o, n) => seen ++= s" owner($o->$n)")
      var inside = ""
      Property.batch {
        l.add(a)
        inside = owners(a)
        l.remove(a)
      }
      check("owner set inside the batch", inside == "a:P", inside)
      check("hook +a -a", calls.toString == " +a -a", calls.toString)
      check("no owner delivery (coalesced to its baseline)", seen.isEmpty, seen.toString)
    }

    println("== 4 inside another property's listener: the write is queued, the owner already right")
    locally {
      val calls   = StringBuilder()
      val seen    = StringBuilder()
      val trigger = Property(0)
      val l       = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      val a = Child("a")
      a.owner.onChange((o, n) => seen ++= s" owner($o->$n)")
      trigger.onChange { (_, _) =>
        l.add(a)
        seen ++= s" after-add(${owners(a)})"
      }
      trigger.set(1)
      check("owner right right after add, listener later in the same drain", seen.toString == " after-add(a:P) owner(None->Some(P))", seen.toString)
    }

    println("== 5 setAll that reorders: left and entered for the moved, no owner delivery")
    locally {
      val calls = StringBuilder()
      val seen  = StringBuilder()
      val (a, b, c) = (Child("a"), Child("b"), Child("c"))
      val l = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      l.addAll(Seq(a, b, c))
      calls.clear()
      Seq(a, b, c).foreach(x => x.owner.onChange((o, n) => seen ++= s" $x($o->$n)"))
      l.setAll(Seq(c, a, b))
      check("all owners set", owners(a, b, c) == "a:P b:P c:P", owners(a, b, c))
      println(s"  info hook calls for [a,b,c] -> [c,a,b]:$calls")
      check("no owner delivery", seen.isEmpty, seen.toString)
    }

    println("== 6 move and sortInPlace: no hook calls")
    locally {
      val calls = StringBuilder()
      val (a, b, c) = (Child("a"), Child("b"), Child("c"))
      val l = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      l.addAll(Seq(c, b, a))
      calls.clear()
      l.move(0, 2)
      given Ordering[Child] = Ordering.by(_.name)
      l.sortInPlace()
      check("no calls", calls.isEmpty, calls.toString)
      check("order", l.snapshot.mkString == "abc", l.snapshot.mkString)
    }

    println("== 7 fill and the loader's filling: no hook calls; a write after a load: calls")
    locally {
      val calls = StringBuilder()
      val (a, b) = (Child("a"), Child("b"))
      val l = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      l.unload(() => l.fill(Seq(a)))
      l.add(b) // loads (fill a), then adds b
      check("only +b", calls.toString == " +b", calls.toString)
      check("a's owner untouched by fill", a.owner.get.isEmpty, owners(a))
    }

    println("== 8 the hook throws on the second element of addAll: stored, delivered, rethrown")
    locally {
      val calls = StringBuilder()
      val seen  = StringBuilder()
      val (a, b, c) = (Child("a"), Child("b"), Child("c"))
      val l = ListProperty[Child]()
      l.contain(OwnerHook(p, calls, failOn = "b"))
      l.onChange(ch => seen ++= s" list(${ch.steps})")
      val thrown =
        try { l.addAll(Seq(a, b, c)); "nothing" }
        catch case t: Throwable => t.getMessage
      check("rethrown", thrown == "hook failed on b", thrown)
      check("all three stored", l.snapshot.mkString == "abc", l.snapshot.mkString)
      check("the list's change delivered", seen.toString.contains("Inserted(0,Vector(a, b, c))"), seen.toString)
      check("a set, b and c not", owners(a, b, c) == "a:P b:- c:-", owners(a, b, c))
      check("context idle", Context.current.isIdle)
    }

    println("== 9 a hot derived value over the list and the owners: one consistent recomputation (G3)")
    locally {
      val calls = StringBuilder()
      val seen  = StringBuilder()
      val (a, b) = (Child("a"), Child("b"))
      val l = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      val view = computed { l().snapshot.map(x => s"$x:${x.owner().fold("-")(_.name)}").mkString(",") }
      view.onChange((_, n) => seen ++= s" [$n]")
      l.addAll(Seq(a, b))
      check("one delivery, owners included", seen.toString == " [a:P,b:P]", seen.toString)
    }

    println("== 10 a hooked, otherwise unobserved list written inside a computed body")
    locally {
      val calls = StringBuilder()
      val l     = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      val plain = ListProperty[Child]()
      val body  = computed {
        val r1 = try { plain.add(Child("x")); "plain ok" } catch case t: PropertyException => "plain refused"
        val r2 = try { l.add(Child("y")); "hooked ok" } catch case t: PropertyException => "hooked refused"
        s"$r1, $r2"
      }
      val r = body.get
      println(s"  info $r")
      check("a hooked list counts as observed (5.4)", r == "plain ok, hooked refused", r)
    }

    println("== 11 to-one holder: set, replace, clear")
    locally {
      val calls = StringBuilder()
      val (a, b) = (Child("a"), Child("b"))
      val one = Property[Option[Child]](None)
      one.contain(new Containment[Option[Child]]:
        def left(o: Option[Child]): Unit = o.foreach { c => calls ++= s" -$c"; c.owner.set(None) }
        def entered(o: Option[Child]): Unit = o.foreach { c => calls ++= s" +$c"; c.owner.set(Some(p)) }
      )
      one.set(Some(a))
      val s1 = owners(a, b)
      one.set(Some(b))
      val s2 = owners(a, b)
      one.set(None)
      val s3 = owners(a, b)
      check("set", s1 == "a:P b:-", s1)
      check("replace", s2 == "a:- b:P", s2)
      check("clear", s3 == "a:- b:-", s3)
      check("calls", calls.toString == " +a -a +b -b", calls.toString)
    }

    println("== 12 set: add, an equal add, remove, setAll, clear")
    locally {
      val calls = StringBuilder()
      val (a, b, c) = (Child("a"), Child("b"), Child("c"))
      val s = SetProperty[Child]()
      s.contain(OwnerHook(p, calls))
      s.add(a)
      s.add(a) // present: no change, no call
      s.addAll(Seq(b, c))
      s.remove(b)
      s.setAll(Seq(a, b))
      val before = owners(a, b, c)
      s.clear()
      check("owners after setAll", before == "a:P b:P c:-", before)
      check("calls", calls.toString == " +a +b +c -b -c +b -a -b", calls.toString)
      check("owners after clear", owners(a, b, c) == "a:- b:- c:-", owners(a, b, c))
    }

    println("== 13 a child twice in a list: removing one occurrence reports it as left")
    locally {
      val calls = StringBuilder()
      val a     = Child("a")
      val l     = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      l.addAll(Seq(a, a))
      l.removeAt(0)
      println(s"  info list ${l.snapshot.mkString}, ${owners(a)}, calls$calls")
      check("documented limitation: owner cleared although still contained", a.owner.get.isEmpty)
    }

    println("== 14 a second hook is refused")
    locally {
      val l = ListProperty[Child]()
      l.contain(OwnerHook(p, StringBuilder()))
      val r = try { l.contain(OwnerHook(p, StringBuilder())); "accepted" } catch case t: PropertyException => "refused"
      check("refused", r == "refused", r)
    }

    println("== 15 where the hook runs: a cold derived value over the list, read inside the hook")
    for first <- Seq(false, true) do
      com.anjunar.scalaee.property.internal.XrO5.reportFirst = first
      val l     = ListProperty[Child]()
      val count = computed { l().size }
      count.get // evaluated once, cold: it validates by the list's version later (5.3)
      var inHook = -1
      l.contain(new Containment[Child]:
        def left(c: Child): Unit = ()
        def entered(c: Child): Unit = inHook = count.get
      )
      l.add(Child("a"))
      val where = if first then "before the commit" else "after the commit"
      println(s"  info hook $where reads count = $inHook (list size ${l.size})")
      if !first then check("after the commit the hook reads the new content through a derived value", inHook == 1, inHook.toString)
      else check("before the commit a derived value would be stale (why the hook runs after it)", inHook == 0, inHook.toString)
    com.anjunar.scalaee.property.internal.XrO5.reportFirst = false

    println("== 16 a hook that writes into another hooked collection (a grandchild moves with its parent)")
    locally {
      val calls = StringBuilder()
      val seen  = StringBuilder()
      val (a, b) = (Child("a"), Child("b"))
      val outer  = ListProperty[Child]()
      val inner  = ListProperty[Child]()
      inner.contain(OwnerHook(p, calls))
      outer.contain(new Containment[Child]:
        def left(c: Child): Unit = inner.remove(c)
        def entered(c: Child): Unit = inner.add(c)
      )
      inner.onChange(ch => seen ++= s" inner(${ch.steps.size})")
      a.owner.onChange((o, n) => seen ++= s" a($o->$n)")
      outer.addAll(Seq(a, b))
      check("nested hooks ran inside the call", owners(a, b) == "a:P b:P" && inner.snapshot.mkString == "ab", owners(a, b))
      check("each listener once, after the operation (two adds, two steps)", seen.toString == " inner(2) a(None->Some(P))", seen.toString)
      check("context idle", Context.current.isIdle)
    }

    println("== 17 a hooked collection that is not loaded, read first inside a computed body: the load works (7.9)")
    locally {
      val calls = StringBuilder()
      val a     = Child("a")
      val l     = ListProperty[Child]()
      l.contain(OwnerHook(p, calls))
      l.unload(() => l.fill(Seq(a)))
      val size = computed { l().size }
      val r    = try size.get.toString catch case t: PropertyException => s"refused: ${t.getMessage}"
      check("loaded inside the body, no hook call", r == "1" && calls.isEmpty, s"$r,$calls")
      check("context idle", Context.current.isIdle)
    }

    println(s"== ${if failures == 0 then "all checks passed" else s"$failures FAILED"}")
    if failures != 0 then throw AssertionError(s"$failures checks failed")
