//> using scala 3.9.0

// Q-P10 / Q-P41 (phase 4): the steps `ListProperty.setAll` reports, with the prefix/suffix rule of 7.4 and with a minimal
// diff (Myers' O((N+M)D) algorithm, bounded by `limit` edits, falling back to the prefix/suffix rule for the middle).
// It checks the list invariant of 7.3 (applying the steps in order to the old list gives the new one) on random lists
// with duplicates, and measures, for merge-like edits of lists of unique elements (13.5: mostly existing elements), how
// many elements the steps carry and how many rows an index-based renderer (scalajs-ui's Foreach) re-creates.
// Run: scala-cli run spikes/setall-diff/SetAllDiff.scala

import scala.util.Random

enum Step:
  case Inserted(index: Int, elements: Vector[Int])
  case Removed(index: Int, elements: Vector[Int])
  case Replaced(index: Int, old: Vector[Int], now: Vector[Int])

/** One hunk of a diff: `oldCount` elements at `oldStart` become `newCount` elements at `newStart`. */
final case class Hunk(oldStart: Int, oldCount: Int, newStart: Int, newCount: Int)

object Diff:
  /** 7.4's rule for one hunk: one Replaced if both sides have the same length, else Removed then Inserted. */
  def steps(old: Vector[Int], now: Vector[Int], hunks: Seq[Hunk]): Vector[Step] =
    hunks.toVector.flatMap { h =>
      val o = old.slice(h.oldStart, h.oldStart + h.oldCount)
      val n = now.slice(h.newStart, h.newStart + h.newCount)
      if h.oldCount == h.newCount then Vector(Step.Replaced(h.newStart, o, n))
      else
        (if h.oldCount > 0 then Vector(Step.Removed(h.newStart, o)) else Vector.empty) ++
          (if h.newCount > 0 then Vector(Step.Inserted(h.newStart, n)) else Vector.empty)
    }

  private def trim(old: Vector[Int], now: Vector[Int]): (Int, Int) =
    val n = old.length; val m = now.length
    var p = 0
    while p < n && p < m && old(p) == now(p) do p += 1
    var s = 0
    while s < n - p && s < m - p && old(n - 1 - s) == now(m - 1 - s) do s += 1
    (p, s)

  def prefixSuffix(old: Vector[Int], now: Vector[Int]): Vector[Step] =
    val (p, s) = trim(old, now)
    val oc = old.length - p - s; val nc = now.length - p - s
    if oc == 0 && nc == 0 then Vector.empty else steps(old, now, Seq(Hunk(p, oc, p, nc)))

  /** Myers' greedy forward algorithm on the middle, with the trace kept for backtracking; `None` beyond `limit`. */
  def myersHunks(a: Vector[Int], b: Vector[Int], offA: Int, offB: Int, limit: Int): Option[Vector[Hunk]] =
    val n = a.length; val m = b.length
    val max = math.min(n + m, limit)
    val v = new Array[Int](2 * max + 3)
    val off = max + 1
    val trace = new scala.collection.mutable.ArrayBuffer[Array[Int]]
    var found = -1
    var d = 0
    while found < 0 && d <= max do
      var k = -d
      while found < 0 && k <= d do
        var x = if k == -d || (k != d && v(off + k - 1) < v(off + k + 1)) then v(off + k + 1) else v(off + k - 1) + 1
        var y = x - k
        while x < n && y < m && a(x) == b(y) do { x += 1; y += 1 }
        v(off + k) = x
        if x >= n && y >= m then found = d
        k += 2
      trace += v.clone()
      d += 1
    if found < 0 then None
    else
      // Backtrack from (n, m) to (0, 0), collecting the non-diagonal moves.
      var x = n; var y = m
      val moves = scala.collection.mutable.ArrayBuffer.empty[(Int, Int, Boolean)] // (x, y, deletion) at the move's start
      var dd = found
      while dd > 0 do
        val vp = trace(dd - 1)
        val k  = x - y
        val prevK = if k == -dd || (k != dd && vp(off + k - 1) < vp(off + k + 1)) then k + 1 else k - 1
        val prevX = vp(off + prevK); val prevY = prevX - prevK
        moves += ((prevX, prevY, prevK != k + 1))
        x = prevX; y = prevY
        dd -= 1
      // moves are in reverse order; group consecutive edits into hunks
      val hs = scala.collection.mutable.ArrayBuffer.empty[Hunk]
      var cur: Hunk | Null = null
      for (mx, my, del) <- moves.reverseIterator do
        val c = cur
        if c != null && c.oldStart + c.oldCount == mx && c.newStart + c.newCount == my then
          cur = if del then c.copy(oldCount = c.oldCount + 1) else c.copy(newCount = c.newCount + 1)
        else
          if c != null then hs += c
          cur = if del then Hunk(mx, 1, my, 0) else Hunk(mx, 0, my, 1)
      if cur != null then hs += cur.nn
      Some(hs.toVector.map(h => h.copy(oldStart = h.oldStart + offA, newStart = h.newStart + offB)))

  def minimal(old: Vector[Int], now: Vector[Int], limit: Int): Vector[Step] =
    val (p, s) = trim(old, now)
    val oc = old.length - p - s; val nc = now.length - p - s
    if oc == 0 && nc == 0 then Vector.empty
    else if oc == 0 || nc == 0 then steps(old, now, Seq(Hunk(p, oc, p, nc)))
    else
      myersHunks(old.slice(p, p + oc), now.slice(p, p + nc), p, p, limit) match
        case Some(hs) => steps(old, now, hs)
        case None     => steps(old, now, Seq(Hunk(p, oc, p, nc)))

  def applySteps(old: Vector[Int], steps: Seq[Step]): Vector[Int] =
    steps.foldLeft(old) { (l, s) => s match
      case Step.Inserted(i, es)    => l.patch(i, es, 0)
      case Step.Removed(i, es)     => require(l.slice(i, i + es.length) == es, s"removed $es at $i of $l"); l.patch(i, Nil, es.length)
      case Step.Replaced(i, os, ns) => require(l.slice(i, i + os.length) == os, s"replaced $os at $i of $l"); l.patch(i, ns, os.length)
    }

  def carried(steps: Seq[Step]): Int = steps.map {
    case Step.Inserted(_, es)     => es.length
    case Step.Removed(_, es)      => es.length
    case Step.Replaced(_, os, ns) => os.length + ns.length
  }.sum

  /** Rows an index-based renderer re-creates: every removed and every inserted row (Foreach unmounts and mounts). */
  def rowsRecreated(steps: Seq[Step]): Int = steps.map {
    case Step.Inserted(_, es)     => es.length
    case Step.Removed(_, es)      => es.length
    case Step.Replaced(_, os, ns) => math.max(os.length, ns.length)
  }.sum

@main def run(): Unit =
  val rnd = new Random(41)
  // 1. The list invariant (7.3) on random lists with duplicates, for both rules and several limits.
  var cases = 0
  for _ <- 1 to 200000 do
    val old = Vector.fill(rnd.nextInt(12))(rnd.nextInt(4))
    val now = Vector.fill(rnd.nextInt(12))(rnd.nextInt(4))
    for steps <- Seq(Diff.prefixSuffix(old, now), Diff.minimal(old, now, 1), Diff.minimal(old, now, 3), Diff.minimal(old, now, 64)) do
      val r = Diff.applySteps(old, steps)
      require(r == now, s"$old -> $now: $steps gave $r")
      cases += 1
  // the minimal diff is minimal: deletions + insertions = n + m - 2 LCS
  def lcs(a: Vector[Int], b: Vector[Int]): Int =
    val t = Array.ofDim[Int](a.length + 1, b.length + 1)
    for i <- 1 to a.length; j <- 1 to b.length do
      t(i)(j) = if a(i - 1) == b(j - 1) then t(i - 1)(j - 1) + 1 else math.max(t(i - 1)(j), t(i)(j - 1))
    t(a.length)(b.length)
  for _ <- 1 to 20000 do
    val old = Vector.fill(rnd.nextInt(12))(rnd.nextInt(4))
    val now = Vector.fill(rnd.nextInt(12))(rnd.nextInt(4))
    val s = Diff.minimal(old, now, 64)
    val edits = s.map {
      case Step.Inserted(_, es) => es.length
      case Step.Removed(_, es)  => es.length
      case Step.Replaced(_, os, ns) => os.length + ns.length
    }.sum
    // a Replaced hunk counts its elements twice, like a deletion plus an insertion
    require(edits == old.length + now.length - 2 * lcs(old, now), s"not minimal: $old -> $now: $s")
  println(s"list invariant (7.3): $cases step sequences applied, each gave the target; the bounded diff is minimal on 20000 cases")

  // 2. Merge-like edits (13.5): unique elements, k random edits of four kinds.
  def edit(l: Vector[Int], k: Int, next: () => Int): Vector[Int] =
    var r = l
    for _ <- 1 to k do
      rnd.nextInt(4) match
        case 0 => r = r.patch(rnd.nextInt(r.length + 1), Seq(next()), 0)                       // insert a new element
        case 1 => if r.nonEmpty then r = r.patch(rnd.nextInt(r.length), Nil, 1)                 // remove one
        case 2 => if r.nonEmpty then r = r.updated(rnd.nextInt(r.length), next())               // replace one by a new one
        case _ => if r.length > 1 then                                                         // move one
            val i = rnd.nextInt(r.length); val e = r(i); val w = r.patch(i, Nil, 1)
            r = w.patch(rnd.nextInt(w.length + 1), Seq(e), 0)
    r
  println()
  println("merge-like edits, 2000 cases each: elements the steps carry / rows an index-based renderer re-creates / steps (means)")
  println("   n   k | prefix/suffix          | minimal, limit 64      | minimal edits (n+m-2 LCS)")
  for n <- Seq(20, 100, 1000); k <- Seq(1, 2, 4, 8) do
    var fresh = 1000000
    var ps = (0L, 0L, 0L); var mn = (0L, 0L, 0L); var minimalEdits = 0L
    val reps = 2000
    for _ <- 1 to reps do
      val old = Vector.range(0, n)
      val now = edit(old, k, () => { fresh += 1; fresh })
      val a = Diff.prefixSuffix(old, now); val b = Diff.minimal(old, now, 64)
      require(Diff.applySteps(old, a) == now && Diff.applySteps(old, b) == now)
      ps = (ps._1 + Diff.carried(a), ps._2 + Diff.rowsRecreated(a), ps._3 + a.length)
      mn = (mn._1 + Diff.carried(b), mn._2 + Diff.rowsRecreated(b), mn._3 + b.length)
      if n <= 100 then minimalEdits += old.length + now.length - 2 * lcs(old, now)
    def f(t: (Long, Long, Long)) = f"${t._1.toDouble / reps}%7.1f ${t._2.toDouble / reps}%7.1f ${t._3.toDouble / reps}%4.1f"
    val me = if n <= 100 then f"${minimalEdits.toDouble / reps}%7.1f" else "      -"
    println(f"$n%4d $k%3d | ${f(ps)} | ${f(mn)} | $me")

  // 3. Time per setAll diff (no list mutation), indicative only (no JMH): JIT warm-up, then the median of 15 runs.
  println()
  println("time per diff, microseconds (median of 15 runs of 200 diffs each, after warm-up), limit 64:")
  def time(label: String, old: Vector[Int], now: Vector[Int]): Unit =
    def once(f: => Any): Double =
      val t0 = System.nanoTime()
      for _ <- 1 to 200 do f
      (System.nanoTime() - t0) / 200.0 / 1000.0
    for _ <- 1 to 20 do { once(Diff.prefixSuffix(old, now)); once(Diff.minimal(old, now, 64)) }
    val a = (1 to 15).map(_ => once(Diff.prefixSuffix(old, now))).sorted.apply(7)
    val b = (1 to 15).map(_ => once(Diff.minimal(old, now, 64))).sorted.apply(7)
    println(f"  $label%-46s prefix/suffix $a%9.2f  minimal $b%9.2f")
  for n <- Seq(100, 1000, 10000) do
    val old = Vector.range(0, n)
    time(s"n=$n, 4 random edits", old, edit(old, 4, () => -1 - rnd.nextInt(1000000)))
    time(s"n=$n, reversed (beyond the limit)", old, old.reverse)
    time(s"n=$n, all elements new (beyond the limit)", old, Vector.range(n, 2 * n))
