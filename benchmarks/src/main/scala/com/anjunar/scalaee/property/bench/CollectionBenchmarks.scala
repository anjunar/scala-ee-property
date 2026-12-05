package com.anjunar.scalaee.property.bench

import java.util.concurrent.TimeUnit

import scala.collection.mutable.ArrayBuffer
import scala.compiletime.uninitialized

import org.openjdk.jmh.annotations.*

import com.anjunar.scalaee.property.*

// JMH for the phase-2 budgets of 17.3 (B-P6, B-P7, B-P8, B-P11) and the list scenario of 17.4. Elements are Strings
// created in the setup, so that the caller allocates nothing: every allocation `-prof gc` reports is the core's (the
// step, the copy of the elements it carries, the change, the log entry). Run: docs/phase2/report.md.

object Elements:
  /** `count` distinct Strings, created once. */
  def strings(count: Int, prefix: String): Array[String] = Array.tabulate(count)(i => s"$prefix$i")

/** B-P6: a list mutation with one change listener; one step object and the copy of the k elements it carries. */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class ListMutation:
  @Param(Array("10", "1000", "100000"))
  var n: Int = 0

  var calls: Int                    = 0
  var list: ListProperty[String]    = uninitialized
  var plain: ArrayBuffer[String]    = uninitialized
  var listener: String => Unit      = uninitialized
  var three: Vector[String]         = uninitialized
  val x: String                     = "x"

  @Setup def setup(): Unit =
    val initial = Elements.strings(n, "e")
    list = ListProperty.from(initial.toSeq)
    list.onChange(_ => calls += 1)
    plain = ArrayBuffer.from(initial)
    listener = _ => calls += 1
    three = Vector("x", "y", "z")

  /** The baseline: the same two operations on an `ArrayBuffer` with a direct listener call each. */
  @Benchmark def baselineArrayBufferAddRemoveWithDirectCalls(): Unit =
    plain += x
    listener(x)
    val e = plain.remove(plain.length - 1)
    listener(e)

  /** Two operations, each delivered: `add` at the end and `removeAt` of the last element (O(1) each). */
  @Benchmark def bp6AddAndRemoveLast(): Unit =
    list.add(x)
    list.removeAt(list.size - 1)

  /** Two operations in the middle: O(n) for the move of the elements behind (the `ArrayBuffer`'s own cost). */
  @Benchmark def bp6InsertAndRemoveMiddle(): Unit =
    list.insert(n / 2, x)
    list.removeAt(n / 2)

  /** k = 3: `addAll` and `removeRange`, one step each, carrying a copy of the three elements. */
  @Benchmark def bp6AddAllThreeAndRemoveRange(): Unit =
    list.addAll(three)
    list.removeRange(list.size - 3, list.size)

  /** An `update` with one listener (a `Replaced` step). */
  @Benchmark def bp6Update(): Unit =
    list(0) = if list(0) eq x then "e0" else x

/** B-P7: `setAll` of n elements with one listener; O(n) time and allocation. The two targets differ in the middle
  * third, so that the prefix and suffix scan covers the whole list and the replacement is n / 3 elements.
  */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class ListSetAll:
  @Param(Array("100", "10000"))
  var n: Int = 0

  var calls: Int                 = 0
  var flip: Boolean              = false
  var list: ListProperty[String] = uninitialized
  var a: Vector[String]          = uninitialized
  var b: Vector[String]          = uninitialized
  var r: Vector[String]          = uninitialized
  var reversing: ListProperty[String] = uninitialized
  var net: Int                   = 0
  var c: Vector[String]          = uninitialized
  var merging: ListProperty[String] = uninitialized
  var d: Vector[String]          = uninitialized
  var wholesale: ListProperty[String] = uninitialized
  var e: Vector[String]          = uninitialized
  var spread: ListProperty[String] = uninitialized

  @Setup def setup(): Unit =
    val base   = Elements.strings(n, "e")
    val middle = Elements.strings(n, "m")
    a = Vector.from(base)
    b = Vector.tabulate(n)(i => if i >= n / 3 && i < 2 * n / 3 then middle(i) else base(i))
    list = ListProperty.from(a)
    list.onChange(_ => calls += 1)
    r = a.reverse
    reversing = ListProperty.from(a)
    reversing.onChange(c => net = c.netRemoved.length + c.netInserted.length)
    c = a.updated(n / 4, middle(n / 4)).updated(3 * n / 4, middle(3 * n / 4))
    merging = ListProperty.from(a)
    merging.onChange(_ => calls += 1)
    // A user-defined equality: user code, so no hashed shortcut for netRemoved, and every comparison is a call.
    val user = new Equality[String]:
      def equal(x: String, y: String): Boolean = x.length == y.length && x.equals(y)
    d = Vector.from(middle)
    wholesale = ListProperty.from(a, user)
    wholesale.onChange(_ => calls += 1)
    // 64 single insertions spread evenly over the list (64 one-sided hunks, the most within the limit).
    val at = (0 until 64).map(k => (k.toLong * n / 64).toInt).toSet
    e = Vector.from((0 until n).flatMap(i => if at(i) then Seq(middle(i), a(i)) else Seq(a(i))))
    spread = ListProperty.from(a)
    spread.onChange(_ => calls += 1)

  /** A merge that replaces two elements far apart (phase 5, Q-P41): the minimal diff reports two `Replaced` steps of
    * one element each, where the prefix/suffix rule replaced the half between them.
    */
  @Benchmark def bp7SetAllTwoEdits(): Unit =
    flip = !flip
    merging.setAll(if flip then c else a)

  /** Every element replaced, with a user-defined equality (phase 4 review F4): for a short list the search pays its
    * O(64²) term, about 2,000 calls of user code, where the prefix/suffix rule made 2.
    */
  @Benchmark def bp7SetAllWholesaleUserEquality(): Unit =
    flip = !flip
    wholesale.setAll(if flip then d else a)

  /** 64 single insertions spread over the list, then their removal (phase 4 review F4): 64 one-sided hunks, each a
    * shift of the tail in the store.
    */
  @Benchmark def bp7SetAllSpreadInsertions(): Unit =
    flip = !flip
    spread.setAll(if flip then e else a)

  /** A third of the list replaced: more than 64 edits, so the diff gives up at its limit and the middle is one hunk. */
  @Benchmark def bp7SetAllMiddleThird(): Unit =
    flip = !flip
    list.setAll(if flip then b else a)

  /** The same target again: no change, the scan only. */
  @Benchmark def bp7SetAllUnchanged(): Unit = list.setAll(a)

  /** A reordering (every element moves), with the orphan computation a consumer makes: `netRemoved` and `netInserted`
    * are empty after the reversal, computed by hash (7.3, review F5).
    */
  @Benchmark def bp7SetAllReversedWithNet(): Int =
    flip = !flip
    reversing.setAll(if flip then r else a)
    net

/** B-P8: registering and closing a listener while l listeners are present; O(l) (copy-on-write). */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class ListenerRegistration:
  @Param(Array("0", "10", "100", "1000"))
  var l: Int = 0

  var calls: Int                         = 0
  var list: ListProperty[String]         = uninitialized
  var scalar: Property[String]           = uninitialized
  var listChange: ListChange[String] => Unit = uninitialized
  var scalarChange: (String, String) => Unit = uninitialized

  @Setup def setup(): Unit =
    list = ListProperty("a")
    scalar = Property("a")
    listChange = _ => calls += 1
    scalarChange = (_, _) => calls += 1
    var i = 0
    while i < l do
      list.onChange(_ => calls += 1)
      scalar.onChange((_, _) => calls += 1)
      i += 1

  @Benchmark def bp8RegisterAndCloseOnList(): Unit = list.onChange(listChange).close()

  @Benchmark def bp8RegisterAndCloseOnScalar(): Unit = scalar.onChange(scalarChange).close()

/** B-P11: a set or map mutation with one change listener: O(1) amortised plus one log entry; the fold at delivery is
  * O(log entries).
  */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class SetMapMutation:
  @Param(Array("10", "10000"))
  var n: Int = 0

  var calls: Int                          = 0
  var flip: Boolean                       = false
  var set: SetProperty[String]            = uninitialized
  var map: MapProperty[String, String]    = uninitialized
  var plainSet: java.util.LinkedHashSet[String] = uninitialized
  var batch: Array[String]                = uninitialized
  val x: String                           = "x"
  val v1: String                          = "v1"
  val v2: String                          = "v2"
  var setListener: String => Unit         = uninitialized

  @Setup def setup(): Unit =
    val initial = Elements.strings(n, "e")
    set = SetProperty.from(initial.toSeq)
    set.onChange(_ => calls += 1)
    map = MapProperty.from(initial.toSeq.map(e => e -> v1))
    map.onChange(_ => calls += 1)
    plainSet = java.util.LinkedHashSet[String]()
    initial.foreach(plainSet.add)
    setListener = _ => calls += 1
    batch = Elements.strings(100, "b")

  /** The baseline: add and remove on a `java.util.LinkedHashSet` with a direct listener call each. */
  @Benchmark def baselineLinkedHashSetAddRemoveWithDirectCalls(): Unit =
    if plainSet.add(x) then setListener(x)
    if plainSet.remove(x) then setListener(x)

  /** Two operations, each delivered. */
  @Benchmark def bp11SetAddAndRemove(): Unit =
    set.add(x)
    set.remove(x)

  /** One `put` that replaces a value, delivered. */
  @Benchmark def bp11MapReplace(): Unit =
    flip = !flip
    map.put("e0", if flip then v2 else v1)

  /** Two operations, each delivered: a new key and its removal. */
  @Benchmark def bp11MapPutAndRemove(): Unit =
    map.put(x, v1)
    map.remove(x)

  /** 100 additions in one batch, then 100 removals in another: 200 log entries, two folds. Divide by 200. */
  @Benchmark def bp11SetBatchOf100AddsThen100Removes(): Unit =
    Property.batch {
      var i = 0
      while i < 100 do
        set.add(batch(i))
        i += 1
    }
    Property.batch {
      var i = 0
      while i < 100 do
        set.remove(batch(i))
        i += 1
    }

/** The list scenario of 17.4: 10,000 rows, 1,000 random mutations in batches of 10, and a mirror listener that applies
  * every step to an `ArrayBuffer` (what a virtualised table does). One operation is the 1,000 mutations; the sequence is
  * the same in every operation (a fixed seed), and the list's size stays near 10,000.
  */
@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class ListScenario:
  final val Rows      = 10000
  final val Mutations = 1000
  final val BatchSize = 10

  var list: ListProperty[String]  = uninitialized
  var mirror: ArrayBuffer[String] = uninitialized
  var rows: Array[String]         = uninitialized
  var kinds: Array[Int]           = uninitialized
  var a: Array[Int]               = uninitialized
  var b: Array[Int]               = uninitialized
  var steps: Long                 = 0L
  var operations: Long            = 0L

  @Setup def setup(): Unit =
    rows = Elements.strings(Rows * 2, "r")
    list = ListProperty.from(rows.toSeq.take(Rows))
    mirror = ArrayBuffer.from(list.snapshot)
    val random = scala.util.Random(42)
    kinds = Array.fill(Mutations)(random.nextInt(4))
    a = Array.fill(Mutations)(random.nextInt(Int.MaxValue))
    b = Array.fill(Mutations)(random.nextInt(Int.MaxValue))
    list.onChange { c =>
      val it = c.steps.iterator
      while it.hasNext do
        steps += 1
        it.next() match
          case ListStep.Inserted(i, es)     => mirror.insertAll(i, es)
          case ListStep.Removed(i, es)      => mirror.remove(i, es.length)
          case ListStep.Replaced(i, _, ns)  => ns.indices.foreach(k => mirror(i + k) = ns(k))
          case ListStep.Moved(f, t)         => mirror.insert(t, mirror.remove(f))
          case ListStep.Permuted(f, p)      =>
            val copy = mirror.slice(f, f + p.length)
            p.indices.foreach(k => mirror(f + p(k)) = copy(k))
    }

  @Benchmark def scenarioTenThousandRowsThousandMutations(): Unit =
    operations += 1
    var m = 0
    while m < Mutations do
      Property.batch {
        var k = 0
        while k < BatchSize do
          val size = list.size
          kinds(m) match
            case 0 => if size < Rows + 50 then list.insert(a(m) % (size + 1), rows(b(m) % rows.length)) else list.removeAt(a(m) % size)
            case 1 => if size > Rows - 50 then list.removeAt(a(m) % size) else list.add(rows(b(m) % rows.length))
            case 2 => list(a(m) % size) = rows(b(m) % rows.length)
            case _ => list.move(a(m) % size, b(m) % size)
          m += 1
          k += 1
      }

  @TearDown def check(): Unit =
    if operations > 0 then
      val same = mirror.length == list.size && mirror.indices.forall(i => mirror(i) eq list(i))
      println(f"%n[ListScenario] mirror equals the list: $same; steps per operation: ${steps.toDouble / operations}%.1f")
      if !same then throw IllegalStateException("the mirror differs from the list")
