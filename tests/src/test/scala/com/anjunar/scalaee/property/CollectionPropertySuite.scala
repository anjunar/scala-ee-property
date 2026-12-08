package com.anjunar.scalaee.property

import scala.collection.immutable.VectorMap
import scala.collection.mutable.ArrayBuffer

import munit.ScalaCheckSuite
import org.scalacheck.{Gen, Prop}

import com.anjunar.scalaee.property.conformance.Mirrors
import com.anjunar.scalaee.property.internal.Context

/** Layer L3 of 22.1 for collections (22.3, section 21 phase 2 item 2): random operation sequences on a list, a set and
  * a map; random batch boundaries; change listeners registered, closed and skipped at random points, also inside
  * batches and inside listener callbacks, during a delivery (so that listeners of one collection have different
  * baselines); reentrant writes from listeners, both self-normalising (sort, cap) and to another collection.
  *
  * Oracles. Every listener keeps a mirror updated only from its changes. At every event: the change is applicable to
  * the mirror (7.3, 7.5, 7.6), it is not empty and, for sets and maps, net; the mirror after it equals the collection
  * as it was when the delivery began (the list invariant of 7.3 and its analogues; captured by an invalidation probe
  * registered before every other listener); `netRemoved` and `netInserted` equal the multiset difference between the
  * mirror before and after; no closed listener is called; a derived value read inside a listener equals the value
  * recomputed from the collections (no glitch, 8.4). After every top-level operation: G2 for every open listener, the
  * derived value equals the oracle, the context is empty, and no log entry is retained (5.9).
  *
  * The second property runs the same with containment hooks on the list and the set (7.10). Each hook keeps a mirror
  * of its own from its calls alone (a multiset for the list, a set for the set) and writes a count; the oracles add:
  * a list's `left` names an element its mirror holds, a set's `left` one it holds and the set no longer holds, an
  * `entered` one the holder holds now; every listener sees the count equal to the holders' sizes (the hook ran before
  * any listener); a derived value over the holders and the count never delivers (the hook's write is part of the
  * operation, 8.4); after every top-level operation the mirrors equal the holders.
  */
class CollectionPropertySuite extends ScalaCheckSuite:

  override def scalaCheckTestParameters =
    super.scalaCheckTestParameters.withMinSuccessfulTests(1000).withMaxSize(60)

  private val L = 0 // the list
  private val S = 1 // the set
  private val M = 2 // the map

  enum Op:
    case Add(e: Int)
    case Insert(i: Int, e: Int)
    case InsertAll(i: Int, es: List[Int])
    case AddAll(es: List[Int])
    case Update(i: Int, e: Int)
    case RemoveAt(i: Int)
    case RemoveRange(i: Int, n: Int)
    case Remove(e: Int)
    case RemoveIfList(e: Int)
    case Move(i: Int, j: Int)
    case Sort
    case SetAllList(es: List[Int])
    case ClearList
    case SetAdd(e: Int)
    case SetRemove(e: Int)
    case SetAddAll(es: List[Int])
    case SetRemoveAll(es: List[Int])
    case SetRemoveIf(e: Int)
    case SetSetAll(es: List[Int])
    case SetClear
    case Put(k: Int, v: Int)
    case MapRemove(k: Int)
    case PutAll(kvs: List[(Int, Int)])
    case MapRemoveIf(v: Int)
    case MapSetAll(kvs: List[(Int, Int)])
    case MapClear
    case Batch(ops: List[Op])
    case Listen(target: Int, reentrant: Int, inner: Option[Op])
    case Close(listener: Int)
    case Skip(listener: Int)

  private val elem  = Gen.choose(0, 7)
  private val index = Gen.choose(0, 12)
  private val elems = Gen.choose(0, 4).flatMap(n => Gen.listOfN(n, elem))
  private val key   = Gen.choose(0, 4)
  private val value = Gen.choose(0, 3)
  private val kvs   = Gen.choose(0, 4).flatMap(n => Gen.listOfN(n, Gen.zip(key, value)))

  /** Reentrant kinds: list 0 none, 1 sorts the list, 2 caps it at 6 elements, 3 adds its size to the set; set 0 none,
    * 1 removes the elements >= 6, 2 puts its size into the map; map 0 none, 1 removes key 4. The writes flow from the
    * list to the set to the map, and each self-normalising write converges, so that no drain reaches a limit.
    */
  /** What a listener does at the end of each of its callbacks, during the delivery: nothing, or register a listener
    * (without an action of its own), close one, or skip the pending change of one (8.8, 10.4).
    */
  private val genInner: Gen[Option[Op]] = Gen.frequency(
    6 -> Gen.const(None),
    1 -> Gen.choose(0, 2).map(t => Some(Op.Listen(t, 0, None))),
    1 -> Gen.choose(0, 40).map(i => Some(Op.Close(i))),
    1 -> Gen.choose(0, 40).map(i => Some(Op.Skip(i)))
  )

  private val genListen: Gen[Op] = Gen.choose(0, 2).flatMap {
    case 0 => Gen.zip(Gen.frequency(3 -> Gen.const(0), 1 -> Gen.choose(1, 3)), genInner).map((r, i) => Op.Listen(L, r, i))
    case 1 => Gen.zip(Gen.frequency(3 -> Gen.const(0), 1 -> Gen.choose(1, 2)), genInner).map((r, i) => Op.Listen(S, r, i))
    case _ => Gen.zip(Gen.frequency(3 -> Gen.const(0), 1 -> Gen.const(1)), genInner).map((r, i) => Op.Listen(M, r, i))
  }

  private def genOp(depth: Int): Gen[Op] =
    val simple = Gen.frequency(
      3 -> elem.map(Op.Add.apply),
      2 -> Gen.zip(index, elem).map(Op.Insert.apply),
      1 -> Gen.zip(index, elems).map(Op.InsertAll.apply),
      1 -> elems.map(Op.AddAll.apply),
      2 -> Gen.zip(index, elem).map(Op.Update.apply),
      2 -> index.map(Op.RemoveAt.apply),
      1 -> Gen.zip(index, Gen.choose(0, 3)).map(Op.RemoveRange.apply),
      1 -> elem.map(Op.Remove.apply),
      1 -> elem.map(Op.RemoveIfList.apply),
      2 -> Gen.zip(index, index).map(Op.Move.apply),
      1 -> Gen.const(Op.Sort),
      1 -> elems.map(Op.SetAllList.apply),
      1 -> Gen.const(Op.ClearList),
      3 -> elem.map(Op.SetAdd.apply),
      2 -> elem.map(Op.SetRemove.apply),
      1 -> elems.map(Op.SetAddAll.apply),
      1 -> elems.map(Op.SetRemoveAll.apply),
      1 -> elem.map(Op.SetRemoveIf.apply),
      1 -> elems.map(Op.SetSetAll.apply),
      1 -> Gen.const(Op.SetClear),
      3 -> Gen.zip(key, value).map(Op.Put.apply),
      2 -> key.map(Op.MapRemove.apply),
      1 -> kvs.map(Op.PutAll.apply),
      1 -> value.map(Op.MapRemoveIf.apply),
      1 -> kvs.map(Op.MapSetAll.apply),
      1 -> Gen.const(Op.MapClear),
      4 -> genListen,
      1 -> Gen.choose(0, 40).map(Op.Close.apply),
      2 -> Gen.choose(0, 40).map(Op.Skip.apply)
    )
    if depth >= 2 then simple
    else Gen.frequency(6 -> simple, 2 -> Gen.choose(1, 8).flatMap(n => Gen.listOfN(n, genOp(depth + 1))).map(Op.Batch.apply))

  private val genOps: Gen[List[Op]] = Gen.sized(n => Gen.choose(1, math.max(1, n)).flatMap(k => Gen.listOfN(k, genOp(0))))

  private def multiset(xs: collection.Seq[Any]): Map[Any, Int] = xs.groupMapReduce(identity)(_ => 1)(_ + _)

  /** `a` minus `b` as multisets. */
  private def minus(a: collection.Seq[Any], b: collection.Seq[Any]): Map[Any, Int] =
    val mb = multiset(b)
    multiset(a).map((k, n) => k -> (n - mb.getOrElse(k, 0))).filter(_._2 > 0)

  private final class Harness(hooked: Boolean = false):
    val failures = ArrayBuffer.empty[String]
    val list     = ListProperty[Int](1, 2)
    val set      = SetProperty[Int](1)
    val map      = MapProperty[Int, Int](0 -> 0)

    def listState: Vector[Any]          = list.snapshot
    def setState: Vector[Any]           = set.snapshot
    def mapState: VectorMap[Any, Any]   = map.snapshot.asInstanceOf[VectorMap[Any, Any]]
    def expectedSummary: Int            = list.size * 100 + set.size * 10 + map.size
    val summary: ReadOnlyProperty[Int]  = computed { list().size * 100 + set().size * 10 + map().size }

    // The probes: registered before every other listener, so that each runs first in every delivery of its collection.
    var listStart: Vector[Any]        = listState
    var setStart: Vector[Any]         = setState
    var mapStart: VectorMap[Any, Any] = mapState
    list.onInvalidate(() => listStart = listState)
    set.onInvalidate(() => setStart = setState)
    map.onInvalidate(() => mapStart = mapState)

    // The derived value is observed, so that it is hot and delivered after the sources (8.3).
    var summaryLast: Int = summary.get
    summary.onChange { (o, n) =>
      if o != summaryLast then failures += s"G1 summary: got ($o, $n), last saw $summaryLast"
      summaryLast = n
    }

    // 7.10: the hooks, their mirrors, the count they write and a derived value that must stay 0.
    val listHooked  = scala.collection.mutable.HashMap.empty[Any, Int]
    val setHooked   = scala.collection.mutable.HashSet.empty[Any]
    val hookedCount = Property(list.size + set.size)
    val balance: ReadOnlyProperty[Int] = computed(list().size + set().size - hookedCount())
    if hooked then
      list.snapshot.foreach(e => listHooked(e) = listHooked.getOrElse(e, 0) + 1)
      setHooked ++= set.snapshot
      list.containment(new Containment[Int]:
        def left(e: Int): Unit =
          listHooked.get(e) match
            case Some(n) => if n == 1 then listHooked.remove(e) else listHooked(e) = n - 1
            case None    => failures += s"list hook: left $e, which its mirror does not hold"
          hookedCount.modify(_ - 1)
        def entered(e: Int): Unit =
          if !list.contains(e) then failures += s"list hook: entered $e, which the list does not hold"
          listHooked(e) = listHooked.getOrElse(e, 0) + 1
          hookedCount.modify(_ + 1)
      )
      set.containment(new Containment[Int]:
        def left(e: Int): Unit =
          if !setHooked.remove(e) then failures += s"set hook: left $e, which its mirror does not hold"
          if set.contains(e) then failures += s"set hook: left $e, which the set still holds"
          hookedCount.modify(_ - 1)
        def entered(e: Int): Unit =
          if !setHooked.add(e) then failures += s"set hook: entered $e, which its mirror holds already"
          if !set.contains(e) then failures += s"set hook: entered $e, which the set does not hold"
          hookedCount.modify(_ + 1)
      )
      balance.onChange((o, n) => failures += s"glitch: the hook's count was behind its holders ($o, $n)")
      var countLast = hookedCount.get
      hookedCount.onChange { (o, n) =>
        if o != countLast then failures += s"G1 count: got ($o, $n), last saw $countLast"
        countLast = n
      }

    final class Listener(val id: Int, val target: Int, reentrant: Int, inner: Option[Op]):
      var open: Boolean               = true
      var sub: Subscription           = null
      var listMirror: Vector[Any]     = listState
      var setMirror: Vector[Any]      = setState
      var mapMirror: VectorMap[Any, Any] = mapState

      def reset(): Unit =
        listMirror = listState
        setMirror = setState
        mapMirror = mapState

      private def common(what: String): Unit =
        if !open then failures += s"closed listener $id called with $what"
        if hooked && hookedCount.get != list.size + set.size then
          failures += s"listener $id ran before a hook: count ${hookedCount.get}, sizes ${list.size + set.size}"
        if summary.get != expectedSummary then
          failures += s"glitch: inside listener $id summary=${summary.get} expected $expectedSummary"

      def onList(c: ListChange[Int]): Unit =
        common(c.toString)
        if c.steps.isEmpty then failures += s"listener $id: an empty list change"
        Mirrors.list(listMirror, c.steps.asInstanceOf[IndexedSeq[ListStep[Any]]]) match
          case Left(reason) => failures += s"listener $id: $reason"
          case Right(next) =>
            if next != listStart then failures += s"invariant 7.3: listener $id mirror $next, delivery began with $listStart"
            val nr = multiset(c.netRemoved)
            val ni = multiset(c.netInserted)
            if nr != minus(listMirror, next) || ni != minus(next, listMirror) then
              failures += s"listener $id: net ${c.netRemoved} / ${c.netInserted} for $listMirror -> $next"
            listMirror = next
        reentrant match
          case 1 => list.sortInPlace()
          case 2 => if list.size > 6 then list.removeRange(0, list.size - 6)
          case 3 => set.add(list.size % 8)
          case _ => ()
        inner.foreach(exec)

      def onSet(c: SetChange[Int]): Unit =
        common(c.toString)
        Mirrors.set(setMirror, c.asInstanceOf[SetChange[Any]]) match
          case Left(reason) => failures += s"listener $id: $reason"
          case Right(next) =>
            if !Mirrors.sameSet(next, setStart) then
              failures += s"set invariant: listener $id mirror $next, delivery began with $setStart"
            setMirror = next
        reentrant match
          case 1 => set.removeIf(_ >= 6)
          case 2 => map.put(set.size % 5, set.size % 4)
          case _ => ()
        inner.foreach(exec)

      def onMap(c: MapChange[Int, Int]): Unit =
        common(c.toString)
        c.steps.foreach {
          case s @ MapStep.Replaced(_, o, n) if o == n => failures += s"listener $id: $s replaces an equal value"
          case _                                       => ()
        }
        Mirrors.map(mapMirror, c.asInstanceOf[MapChange[Any, Any]]) match
          case Left(reason) => failures += s"listener $id: $reason"
          case Right(next) =>
            if !Mirrors.sameMap(next, mapStart) then
              failures += s"map invariant: listener $id mirror $next, delivery began with $mapStart"
            mapMirror = next
        if reentrant == 1 then map.remove(4)
        inner.foreach(exec)

      def g2(after: Op): Unit =
        if open then
          target match
            case 0 => if listMirror != listState then failures += s"G2 list: listener $id $listMirror, list $listState after $after"
            case 1 =>
              if !Mirrors.sameSet(setMirror, setState) then failures += s"G2 set: listener $id $setMirror, set $setState after $after"
            case _ =>
              if !Mirrors.sameMap(mapMirror, mapState) then failures += s"G2 map: listener $id $mapMirror, map $mapState after $after"

    val listeners = ArrayBuffer.empty[Listener]

    private def at(i: Int, n: Int): Int = if n == 0 then 0 else i % n

    def exec(op: Op): Unit = op match
      case Op.Add(e)           => list.add(e)
      case Op.Insert(i, e)     => list.insert(at(i, list.size + 1), e)
      case Op.InsertAll(i, es) => list.insertAll(at(i, list.size + 1), es)
      case Op.AddAll(es)       => list.addAll(es)
      case Op.Update(i, e)     => if list.size > 0 then list(at(i, list.size)) = e
      case Op.RemoveAt(i)      => if list.size > 0 then list.removeAt(at(i, list.size))
      case Op.RemoveRange(i, n) =>
        val from = at(i, list.size + 1)
        list.removeRange(from, math.min(list.size, from + n))
      case Op.Remove(e)        => list.remove(e)
      case Op.RemoveIfList(e)  => list.removeIf(_ == e)
      case Op.Move(i, j)       => if list.size > 0 then list.move(at(i, list.size), at(j, list.size))
      case Op.Sort             => list.sortInPlace()
      case Op.SetAllList(es)   => list.setAll(es)
      case Op.ClearList        => list.clear()
      case Op.SetAdd(e)        => set.add(e)
      case Op.SetRemove(e)     => set.remove(e)
      case Op.SetAddAll(es)    => set.addAll(es)
      case Op.SetRemoveAll(es) => set.removeAll(es)
      case Op.SetRemoveIf(e)   => set.removeIf(_ <= e)
      case Op.SetSetAll(es)    => set.setAll(es)
      case Op.SetClear         => set.clear()
      case Op.Put(k, v)        => map.put(k, v)
      case Op.MapRemove(k)     => map.remove(k)
      case Op.PutAll(kvs)      => map.putAll(kvs)
      case Op.MapRemoveIf(v)   => map.removeIf((_, x) => x == v)
      case Op.MapSetAll(kvs)   => map.setAll(kvs)
      case Op.MapClear         => map.clear()
      case Op.Batch(ops)       => Property.batch(ops.foreach(exec))
      case Op.Listen(t, r, inner) =>
        val l = Listener(listeners.size, t, r, inner)
        listeners += l
        l.sub = t match
          case 0 => list.onChange(l.onList)
          case 1 => set.onChange(l.onSet)
          case _ => map.onChange(l.onMap)
        l.reset()
      case Op.Close(i) =>
        if listeners.nonEmpty then
          val l = listeners(i % listeners.size)
          l.sub.close()
          l.open = false
      case Op.Skip(i) =>
        if listeners.nonEmpty then
          val l = listeners(i % listeners.size)
          l.sub.skipPending()
          l.reset()

    def checkAtDrainEnd(after: Op): Unit =
      if !Context.current.isIdle then failures += s"context not empty after $after"
      listeners.foreach(_.g2(after))
      if summary.get != expectedSummary then failures += s"summary=${summary.get} expected $expectedSummary after $after"
      if summaryLast != summary.get then failures += s"G2 summary: last saw $summaryLast, get=${summary.get} after $after"
      for (name, n) <- Seq("list" -> list.node.retainedLog, "set" -> set.node.retainedLog, "map" -> map.node.retainedLog) do
        if n > 0 then failures += s"the $name retains $n log entries after $after (5.9)"
      if hooked then
        if listHooked.toMap != multiset(list.snapshot) then
          failures += s"list hook mirror ${listHooked.toMap}, list ${list.snapshot} after $after"
        if setHooked.toSet != set.toSet.asInstanceOf[Set[Any]] then
          failures += s"set hook mirror $setHooked, set ${set.snapshot} after $after"
        if hookedCount.get != list.size + set.size then
          failures += s"count ${hookedCount.get}, sizes ${list.size + set.size} after $after"

  property("mirror invariants (7.3, 7.5, 7.6), G1, G2, net changes, no glitches, no retained log") {
    Prop.forAll(genOps) { ops =>
      val h = Harness()
      for op <- ops do
        h.exec(op)
        h.checkAtDrainEnd(op)
      Prop(h.failures.isEmpty) :| h.failures.take(5).mkString("; ")
    }
  }

  property("with containment hooks (7.10): the hooks' mirrors, called before every listener, no glitch, and the above") {
    Prop.forAll(genOps) { ops =>
      val h = Harness(hooked = true)
      for op <- ops do
        h.exec(op)
        h.checkAtDrainEnd(op)
      Prop(h.failures.isEmpty) :| h.failures.take(5).mkString("; ")
    }
  }
