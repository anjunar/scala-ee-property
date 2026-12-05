package review4

import scala.collection.mutable.ArrayBuffer
import scala.util.Random

import com.anjunar.scalaee.property.*

/** Phase 4 review: `setAll`'s minimal diff (7.4, Q-P41) against an oracle, on the JVM and Node.js. Elements are boxes
  * with value equality and distinct instances, so that a mirror can check by identity which instance the list keeps.
  *
  * Written by the phase 4 review (docs/phase4/report.md, section 10) and kept here to check Q-P47 and the early exit of
  * the diff (phase 4 review F4, F5). Run with the core's sources, from the repository root:
  *   scala-cli run core/src/main/scala spikes/setall-oracle/SetAllCheck.scala -S 3.9.0 --server=false -- 3000
  */
object SetAllCheck:

  final case class Box(i: Int):
    override def toString: String = i.toString

  /** A user-defined equality that counts its calls. */
  final class Counting(val name: String, pred: (Box, Box) => Boolean) extends Equality[Box]:
    var calls = 0L
    def equal(a: Box, b: Box): Boolean = { calls += 1; pred(a, b) }
    override def toString: String = name

  private var failures = 0
  private var cases    = 0L
  private def fail(msg: => String): Unit =
    failures += 1
    if failures <= 40 then println(s"FAIL $msg")

  private def same(a: Any, b: Any): Boolean = a.asInstanceOf[AnyRef] eq b.asInstanceOf[AnyRef]

  /** One step applied to a mirror; the removed and replaced elements must be the mirror's own instances. */
  def applyStep(m: Vector[Box], s: ListStep[Box]): Either[String, Vector[Box]] = s match
    case ListStep.Inserted(i, es) =>
      if i < 0 || i > m.size then Left(s"Inserted($i) outside 0..${m.size}") else Right(m.patch(i, es, 0))
    case ListStep.Removed(i, es) =>
      if i < 0 || i + es.size > m.size then Left(s"Removed($i, ${es.size}) outside ${m.size}")
      else if !m.slice(i, i + es.size).corresponds(es)(same) then Left(s"Removed($i, $es): the mirror holds ${m.slice(i, i + es.size)}")
      else Right(m.patch(i, Nil, es.size))
    case ListStep.Replaced(i, os, ns) =>
      if os.size != ns.size then Left(s"Replaced($i) with ${os.size} old and ${ns.size} new elements")
      else if i < 0 || i + os.size > m.size then Left(s"Replaced($i, ${os.size}) outside ${m.size}")
      else if !m.slice(i, i + os.size).corresponds(os)(same) then Left(s"Replaced($i, $os): the mirror holds ${m.slice(i, i + os.size)}")
      else Right(m.patch(i, ns, os.size))
    case ListStep.Moved(f, t) =>
      if f < 0 || f >= m.size || t < 0 || t >= m.size then Left(s"Moved($f, $t) outside ${m.size}")
      else
        val e = m(f)
        Right(m.patch(f, Nil, 1).patch(t, Seq(e), 0))
    case ListStep.Permuted(f, p) =>
      val out = m.toArray
      for i <- p.indices do out(f + p(i)) = m(f + i)
      Right(out.toVector)

  // ---- the oracle ---------------------------------------------------------------------------------------------------

  /** Prefix and suffix as 7.4 defines them: the prefix first, the suffix within the rest. */
  def bounds(a: Vector[Box], b: Vector[Box], eqv: (Box, Box) => Boolean): (Int, Int) =
    var p = 0
    while p < a.size && p < b.size && eqv(a(p), b(p)) do p += 1
    var s = 0
    while s < a.size - p && s < b.size - p && eqv(a(a.size - 1 - s), b(b.size - 1 - s)) do s += 1
    (p, s)

  def lcs(a: IndexedSeq[Box], b: IndexedSeq[Box], eqv: (Box, Box) => Boolean): Int =
    var prev = new Array[Int](b.size + 1)
    var cur  = new Array[Int](b.size + 1)
    for i <- 1 to a.size do
      for j <- 1 to b.size do
        cur(j) = if eqv(a(i - 1), b(j - 1)) then prev(j - 1) + 1 else math.max(prev(j), cur(j - 1))
      val t = prev; prev = cur; cur = t
    prev(b.size)

  def minus(a: Seq[Box], b: Seq[Box], eqv: (Box, Box) => Boolean): Vector[Box] =
    val left = ArrayBuffer.from(b)
    a.filter { x =>
      val j = left.indexWhere(y => eqv(x, y))
      if j >= 0 then { left.remove(j); false } else true
    }.toVector

  def multisetEq(xs: Seq[Box], ys: Seq[Box], eqv: (Box, Box) => Boolean): Boolean =
    val left = ArrayBuffer.from(ys)
    xs.forall { x =>
      val j = left.indexWhere(y => eqv(x, y))
      if j >= 0 then { left.remove(j); true } else false
    } && left.isEmpty

  def isSubsequenceByIdentity(xs: Seq[Box], of: Seq[Box]): Boolean =
    val it = of.iterator
    xs.forall(x => it.exists(y => same(x, y)))

  /** A hunk as reported: its index in the new list and the lengths of its two sides. */
  final case class Hunk(index: Int, oldCount: Int, newCount: Int)

  def hunks(steps: IndexedSeq[ListStep[Box]]): Either[String, Vector[Hunk]] =
    val out = Vector.newBuilder[Hunk]
    var i   = 0
    var err: String = null
    while err == null && i < steps.size do
      steps(i) match
        case ListStep.Replaced(k, os, ns) => out += Hunk(k, os.size, ns.size); i += 1
        case ListStep.Removed(k, os) =>
          steps.lift(i + 1) match
            case Some(ListStep.Inserted(k2, ns)) if k2 == k =>
              if os.size == ns.size then err = s"Removed + Inserted of equal lengths at $k (should be one Replaced)"
              out += Hunk(k, os.size, ns.size); i += 2
            case _ => out += Hunk(k, os.size, 0); i += 1
        case ListStep.Inserted(k, ns) => out += Hunk(k, 0, ns.size); i += 1
        case other                    => err = s"unexpected step $other"
    if err != null then Left(err) else Right(out.result())

  // ---- one case -------------------------------------------------------------------------------------------------------

  final case class Eq(name: String, make: () => Equality[Box], eqv: (Box, Box) => Boolean)

  val equalities: Seq[Eq] = Seq(
    Eq("natural", () => Equality.natural, _ == _),
    Eq("reference", () => Equality.reference.asInstanceOf[Equality[Box]], same),
    Eq("custom value", () => Counting("custom value", _ == _), _ == _),
    Eq("custom coarse (i / 2)", () => Counting("custom coarse", (a, b) => a.i / 2 == b.i / 2), (a, b) => a.i / 2 == b.i / 2),
    Eq("never", () => Equality.never.asInstanceOf[Equality[Box]], (_, _) => false)
  )

  final case class Stats(var cases: Long = 0, var minimal: Long = 0, var gaveUp: Long = 0, var maxCallsPerShorter: Double = 0)
  val stats = scala.collection.mutable.LinkedHashMap.empty[String, Stats]

  def check(before: Vector[Box], after: Vector[Box], e: Eq, label: => String): Unit =
    cases += 1
    val st       = stats.getOrElseUpdate(e.name, Stats())
    st.cases += 1
    val equality = e.make()
    val list     = ListProperty.from(before, equality)
    val quiet    = ListProperty.from(before, e.make()) // no listener: the path without steps
    var seen: ListChange[Box] = null
    var calls = 0
    list.onChange { c => calls += 1; seen = c }
    list.setAll(after)
    val callsAfterSetAll = equality match { case c: Counting => c.calls; case _ => 0L }
    quiet.setAll(after)
    val now = list.snapshot
    val eqvOrSame: (Box, Box) => Boolean = (a, b) => same(a, b) || e.eqv(a, b)
    // The list equals the target by the equality, and the path without listeners stores the same instances.
    if !now.corresponds(after)(eqvOrSame) then fail(s"$label: list $now is not $after by ${e.name}")
    if !quiet.snapshot.corresponds(now)(same) then fail(s"$label: without listeners the list holds other instances")
    val steps = if seen == null then IndexedSeq.empty else seen.steps
    if calls > 1 then fail(s"$label: $calls deliveries")
    if seen != null && steps.isEmpty then fail(s"$label: an empty change was delivered")
    // The invariant of 7.3: the mirror, by identity.
    var mirror = before
    for s <- steps do
      applyStep(mirror, s) match
        case Right(m) => mirror = m
        case Left(err) => fail(s"$label: $err; steps $steps")
    if !mirror.corresponds(now)(same) then fail(s"$label: mirror $mirror != list $now; steps $steps")
    // Minimality, hunk structure and the limit.
    val (p, s)  = bounds(before, after, e.eqv)
    val oldMid  = before.slice(p, before.size - s)
    val newMid  = after.slice(p, after.size - s)
    val d       = oldMid.size + newMid.size - 2 * lcs(oldMid, newMid, e.eqv)
    hunks(steps) match
      case Left(err) => fail(s"$label: $err; steps $steps")
      case Right(hs) =>
        val edits = hs.map(h => h.oldCount + h.newCount).sum
        for (a, b) <- hs.zip(hs.drop(1)) do
          if b.index < a.index + a.newCount + 1 then fail(s"$label: hunks $a and $b not separated by a kept element; steps $steps")
        if d <= 64 then
          st.minimal += 1
          if edits != d then fail(s"$label: ${edits} edits reported, the minimum is $d; steps $steps")
        else
          st.gaveUp += 1
          if hs != Vector(Hunk(p, oldMid.size, newMid.size)) then fail(s"$label: beyond the limit (d = $d) expected one hunk ${Hunk(p, oldMid.size, newMid.size)}, got $hs")
    // Net changes: the multiset differences by the equality, in step order.
    if seen != null then
      val removedSteps  = steps.flatMap { case ListStep.Removed(_, es) => es; case ListStep.Replaced(_, os, _) => os; case _ => Nil }
      val insertedSteps = steps.flatMap { case ListStep.Inserted(_, es) => es; case ListStep.Replaced(_, _, ns) => ns; case _ => Nil }
      val expectRemoved  = minus(before, after, e.eqv)
      val expectInserted = minus(after, before, e.eqv)
      if !multisetEq(seen.netRemoved, expectRemoved, eqvOrSame) then fail(s"$label: netRemoved ${seen.netRemoved}, expected the multiset $expectRemoved")
      if !multisetEq(seen.netInserted, expectInserted, eqvOrSame) then fail(s"$label: netInserted ${seen.netInserted}, expected the multiset $expectInserted")
      if !isSubsequenceByIdentity(seen.netRemoved, removedSteps) then fail(s"$label: netRemoved not in step order")
      if !isSubsequenceByIdentity(seen.netInserted, insertedSteps) then fail(s"$label: netInserted not in step order")
    else if before.size != after.size || !before.corresponds(after)(e.eqv) then fail(s"$label: no change delivered")
    // The cost bound of 7.4: prefix and suffix, (2 * 64 + 1) per element of the shorter middle, plus the failing ones.
    equality match
      case c: Counting =>
        val shorter = math.min(oldMid.size, newMid.size)
        val bound   = (p + s + 2) + 129L * shorter + 65L * 66 / 2 + 2
        if callsAfterSetAll > bound then fail(s"$label: $callsAfterSetAll equality calls exceed the bound $bound")
        if shorter > 0 then st.maxCallsPerShorter = math.max(st.maxCallsPerShorter, (callsAfterSetAll - p - s).toDouble / shorter)
      case _ => ()

  def randomCase(r: Random): (Vector[Box], Vector[Box]) =
    val alphabet = Seq(2, 3, 5, 10, 50, 1000)(r.nextInt(6))
    val n        = if r.nextInt(10) == 0 then r.nextInt(300) else r.nextInt(40)
    val before   = Vector.fill(n)(Box(r.nextInt(alphabet)))
    val after = r.nextInt(5) match
      case 0 => Vector.fill(r.nextInt(n + 10))(Box(r.nextInt(alphabet)))
      case 1 => // a block moved
        if n < 2 then before
        else
          val from = r.nextInt(n); val len = 1 + r.nextInt(n - from); val block = before.slice(from, from + len)
          val rest = before.patch(from, Nil, len); val to = r.nextInt(rest.size + 1)
          rest.patch(to, block, 0)
      case _ =>
        var v = before.map(b => if r.nextBoolean() then b else Box(b.i)) // equal but distinct instances
        val k = Seq(0, 1, 2, 5, 20, 31, 32, 33, 40, 70, 100)(r.nextInt(11))
        for _ <- 0 until k do
          r.nextInt(3) match
            case 0 => v = v.patch(r.nextInt(v.size + 1), Seq(Box(r.nextInt(alphabet))), 0)
            case 1 => if v.nonEmpty then v = v.patch(r.nextInt(v.size), Nil, 1)
            case _ => if v.nonEmpty then v = v.updated(r.nextInt(v.size), Box(r.nextInt(alphabet)))
        v
    (before, after)

  // ---- delivery: G1, G2 with several listeners, batches and writes by listeners ---------------------------------------

  def deliveryCheck(seed: Int): Unit =
    val r    = new Random(seed)
    val list = ListProperty.from(Vector.fill(r.nextInt(20))(Box(r.nextInt(5))))
    final class L(val name: String):
      var mirror: Vector[Box] = list.snapshot
      var sub: Subscription   = Subscription.empty
    val ls = ArrayBuffer.empty[L]
    def register(name: String, writer: Boolean): Unit =
      val l = L(name)
      l.sub = list.onChange { c =>
        if c.steps.isEmpty then fail(s"delivery $seed: $name received an empty change")
        var m = l.mirror
        for s <- c.steps do
          applyStep(m, s) match
            case Right(v)  => m = v
            case Left(err) => fail(s"delivery $seed: $name: $err")
        l.mirror = m
        if writer && list.size > 12 then list.setAll(list.snapshot.take(6) ++ Vector.fill(3)(Box(r.nextInt(5))))
      }
      ls += l
    register("first", writer = false)
    for round <- 0 until 30 do
      Property.batch {
        for _ <- 0 until 1 + r.nextInt(3) do
          r.nextInt(6) match
            case 0 | 1 =>
              val v = list.snapshot.map(b => if r.nextBoolean() then b else Box(b.i))
              var w = v
              for _ <- 0 until r.nextInt(6) do
                if r.nextBoolean() || w.isEmpty then w = w.patch(r.nextInt(w.size + 1), Seq(Box(r.nextInt(5))), 0)
                else w = w.patch(r.nextInt(w.size), Nil, 1)
              list.setAll(w)
            case 2 => list.add(Box(r.nextInt(5)))
            case 3 => if list.size > 0 then list.removeAt(r.nextInt(list.size))
            case 4 => if list.size > 1 then list.move(r.nextInt(list.size), r.nextInt(list.size))
            case _ => if ls.size < 4 then register(s"l${ls.size}", writer = r.nextBoolean())
      }
      for l <- ls do
        if !l.mirror.corresponds(list.snapshot)(same) then fail(s"delivery $seed round $round: G2: ${l.name} mirror ${l.mirror} != list ${list.snapshot}")

  // ---- the user's equality changes or fails ------------------------------------------------------------------------

  def userCodeChecks(): Unit =
    println("=== an equality that changes the list, or throws, on its k-th call (5.5, 7.4)")
    val before = Vector.tabulate(100)(Box(_))
    val after  = before.patch(40, Seq(Box(500)), 1).patch(60, Nil, 1).patch(70, Seq(Box(501)), 0)
    val probe  = Counting("probe", _ == _)
    ListProperty.from(before, probe).setAll(after)
    val total = probe.calls
    println(s"the setAll takes $total equality calls (prefix 40, suffix ${100 - 71}, the rest in the diff)")
    for k <- Seq(1L, 41L, 42L, 70L, total - 1, total) do
      for mode <- Seq("changes the list", "throws") do
        var target: ListProperty[Box] = null
        var n = 0L
        val eq = new Equality[Box]:
          def equal(a: Box, b: Box): Boolean =
            n += 1
            if n == k then
              if mode == "throws" then throw new IllegalStateException(s"call $k")
              else target.add(Box(-1))
            a == b
        target = ListProperty.from(before, eq)
        var events = Vector.empty[String]
        target.onChange(c => events :+= c.steps.map(_.toString.take(40)).mkString("; "))
        val outcome =
          try { target.setAll(after); "returned" }
          catch
            case _: java.util.ConcurrentModificationException => "ConcurrentModificationException"
            case t: IllegalStateException                     => s"IllegalStateException(${t.getMessage})"
        val stored = target.snapshot
        val expect = if mode == "throws" then before else before :+ Box(-1)
        val ok     = stored == expect
        println(s"k = $k, the equality $mode: $outcome; list ${if ok then "unchanged by setAll" else s"CHANGED: $stored"}; events ${events.size}")
        if !ok then fail(s"user code at call $k ($mode): setAll stored something")

    println("=== an equality whose answer changes between calls (not a function of its arguments)")
    var n = 0
    val flaky = new Equality[Box]:
      def equal(a: Box, b: Box): Boolean = { n += 1; n > 2 }
    val l = ListProperty.from(Vector(Box(1)), flaky)
    var steps: IndexedSeq[ListStep[Box]] = IndexedSeq.empty
    l.onChange(c => steps = c.steps)
    l.setAll(Vector(Box(2)))
    println(s"[1] setAll [2]: the list is now ${l.snapshot}, steps $steps, after $n calls")
    // Q-P47: the list ends equal to the target even so.
    cases += 1
    if l.snapshot != Vector(Box(2)) then fail(s"a flaky equality left the list at ${l.snapshot} (Q-P47)")

  // ---- the limit -------------------------------------------------------------------------------------------------------

  def limitChecks(): Unit =
    println("=== DiffLimit = 64: two hunks of 32 + 32 edits, then one edit more")
    def side(base: Int, n: Int) = Vector.tabulate(n)(i => Box(base + i))
    for extra <- Seq(0, 1) do
      val before = side(1000, 16) ++ Vector(Box(1)) ++ side(2000, 16)
      val after  = side(3000, 16) ++ Vector(Box(1)) ++ side(4000, 16 + extra)
      val list   = ListProperty.from(before)
      var steps: IndexedSeq[ListStep[Box]] = IndexedSeq.empty
      list.onChange(c => steps = c.steps)
      val kept = list(16)
      list.setAll(after)
      val shape = steps.map {
        case ListStep.Replaced(i, os, ns) => s"Replaced($i, ${os.size} -> ${ns.size})"
        case ListStep.Removed(i, os)      => s"Removed($i, ${os.size})"
        case ListStep.Inserted(i, ns)     => s"Inserted($i, ${ns.size})"
        case other                        => other.toString
      }
      println(s"${32 + 32 + extra} edits: ${shape.mkString(", ")}; the middle Box(1) kept: ${list(16) eq kept}")

  // ---- cost ------------------------------------------------------------------------------------------------------------

  def costChecks(): Unit =
    println("=== equality calls and time")
    def run(label: String, before: Vector[Box], after: Vector[Box], reps: Int): Unit =
      val c = Counting("cost", _ == _)
      ListProperty.from(before, c).setAll(after)
      // time with Equality.natural, after a warm-up
      var best = Long.MaxValue
      for _ <- 0 until reps do
        val l  = ListProperty.from(before)
        l.onChange(_ => ())
        val t0 = System.nanoTime()
        l.setAll(after)
        val t  = System.nanoTime() - t0
        if t < best then best = t
      val shorter = math.max(1, math.min(before.size, after.size))
      println(f"$label: ${c.calls} equality calls (${c.calls.toDouble / shorter}%.1f per element), best of $reps ${best / 1000.0}%.1f µs")
    for n <- Seq(1000, 10000, 100000) do
      val reps = if n >= 100000 then 5 else 20
      // Runs of equal elements: more than 64 edits needed, every diagonal has a long run of matches.
      run(s"n = $n, runs of equal elements, 104 edits (gives up)", Vector(Box(-1)) ++ Vector.fill(n)(Box(0)) ++ Vector(Box(-2)),
        Vector(Box(-3)) ++ Vector.fill(n + 100)(Box(0)) ++ Vector(Box(-4)), reps)
      // The same lists with one edit at each end: 4 edits.
      run(s"n = $n, runs of equal elements, 4 edits", Vector(Box(-1)) ++ Vector.fill(n)(Box(0)) ++ Vector(Box(-2)),
        Vector(Box(-3)) ++ Vector.fill(n)(Box(0)) ++ Vector(Box(-4)), reps)
      // Distinct elements, every one replaced: more than 64 edits, no matches.
      run(s"n = $n, distinct elements, all replaced (gives up)", Vector.tabulate(n)(Box(_)), Vector.tabulate(n)(i => Box(n + i)), reps)
      // Distinct elements, two edits in the middle.
      val base = Vector.tabulate(n)(Box(_))
      run(s"n = $n, distinct elements, 2 edits", base, base.patch(n / 3, Seq(Box(-5)), 1).patch(2 * n / 3, Nil, 1), reps)
    for n <- Seq(10, 50, 100) do
      run(s"n = $n, distinct elements, all replaced", Vector.tabulate(n)(Box(_)), Vector.tabulate(n)(i => Box(n + i)), 200)
    // The store phase: one array shift per Removed and per Inserted hunk.
    val big = Vector.tabulate(200000)(Box(_))
    run("n = 200000, 1 insertion in the middle", big, big.patch(100000, Seq(Box(-9)), 0), 10)
    run("n = 200000, 64 single insertions spread out (64 hunks)", big,
      (0 until 64).foldLeft(big)((v, i) => v.patch(1000 + i * 3001, Seq(Box(-10 - i)), 0)), 10)
    run("n = 200000, 32 single replacements spread out (32 hunks, 64 edits, in place)", big,
      (0 until 32).foldLeft(big)((v, i) => v.updated(1000 + i * 6000, Box(-10 - i))), 10)
    // Middles whose lengths differ by more than DiffLimit: no script within the limit can exist.
    for (o, m) <- Seq((10, 100), (20, 200), (100, 1000), (1000, 1100)) do
      val c = Counting("length difference", _ == _)
      ListProperty.from(Vector.tabulate(o)(Box(_)), c).setAll(Vector.tabulate(m)(i => Box(100000 + i)))
      println(f"middles of $o and $m distinct elements (length difference ${m - o} > 64): ${c.calls} equality calls")
    // A search for many calls per element: small alphabets, many edits, long lists.
    println("=== the most equality calls per element of the shorter middle found among random long lists")
    val r = new Random(7)
    var worst = 0.0
    var worstLabel = ""
    for trial <- 0 until 400 do
      val alphabet = 2 + r.nextInt(3)
      val n        = 200 + r.nextInt(800)
      val before   = Vector.fill(n)(Box(r.nextInt(alphabet)))
      var v        = before
      val k        = Seq(10, 30, 50, 64, 70, 100, 300)(r.nextInt(7))
      for _ <- 0 until k do
        r.nextInt(3) match
          case 0 => v = v.patch(r.nextInt(v.size + 1), Seq(Box(r.nextInt(alphabet))), 0)
          case 1 => if v.nonEmpty then v = v.patch(r.nextInt(v.size), Nil, 1)
          case _ => if v.nonEmpty then v = v.updated(r.nextInt(v.size), Box(r.nextInt(alphabet)))
      val after = Vector(Box(-1)) ++ v ++ Vector(Box(-2)) // no common prefix or suffix
      val b2    = Vector(Box(-3)) ++ before ++ Vector(Box(-4))
      val c     = Counting("search", _ == _)
      ListProperty.from(b2, c).setAll(after)
      val per = c.calls.toDouble / math.min(b2.size, after.size)
      if per > worst then { worst = per; worstLabel = s"alphabet $alphabet, n $n, $k random edits: ${c.calls} calls" }
    println(f"$worstLabel ($worst%.1f per element)")
    // Periodic sequences shifted against each other.
    for (period, shift) <- Seq((2, 1), (3, 1), (5, 2), (10, 3), (40, 7), (65, 1), (130, 1)) do
      val n      = 2000
      val before = Vector(Box(-3)) ++ Vector.tabulate(n)(i => Box(i % period)) ++ Vector(Box(-4))
      val after  = Vector(Box(-1)) ++ Vector.tabulate(n)(i => Box((i + shift) % period)) ++ Vector.tabulate(70)(i => Box(1000 + i)) ++ Vector(Box(-2))
      val c      = Counting("periodic", _ == _)
      ListProperty.from(before, c).setAll(after)
      println(f"periodic, period $period, shift $shift, n $n, 70 more at the end: ${c.calls} calls (${c.calls.toDouble / before.size}%.1f per element)")

  def main(args: Array[String]): Unit =
    val seeds = args.headOption.map(_.toInt).getOrElse(3000)
    println(s"=== random cases: $seeds seeds x ${equalities.size} equalities")
    for seed <- 1 to seeds do
      val r = new Random(seed)
      val (before, after) = randomCase(r)
      for e <- equalities do check(before, after, e, s"seed $seed, ${e.name}, ${before.size} -> ${after.size}")
    for (name, s) <- stats do
      println(f"$name: ${s.cases} cases, ${s.minimal} within the limit, ${s.gaveUp} beyond it; most equality calls per element of the shorter middle ${s.maxCallsPerShorter}%.1f")
    println("=== delivery: G1 (mirrors by identity), G2 (mirrors equal the list after each drain), 4 listeners, writes by listeners")
    for seed <- 1 to 500 do deliveryCheck(seed)
    limitChecks()
    userCodeChecks()
    costChecks()
    println(s"=== result: $cases cases, $failures failures")
