package com.anjunar.scalaee.property

import scala.collection.immutable.VectorMap
import scala.collection.mutable.ArrayBuffer

import munit.ScalaCheckSuite
import org.scalacheck.{Gen, Prop}

import com.anjunar.scalaee.property.conformance.{Item, Mirrors}
import com.anjunar.scalaee.property.internal.Context

/** Layer L3 of 22.1 for equal but distinct instances (22.3, section 21 phase 2 item 2): a list with `Equality.natural`,
  * a list with `Equality.reference`, a set, and a map with reference value equality, over `Item`s that are equal by id
  * (eight instances, two per id). Random operations, batches, and listeners registered, closed and skipped at random
  * points.
  *
  * Oracles, as in `CollectionPropertySuite`, with instance identity where it is defined: at every event the change
  * applies to the listener's mirror, and the mirror after it equals the collection when the delivery began, instance
  * by instance for both lists (steps carry the stored instances, 7.3, 7.4) and for the map's values (reference value
  * equality, 7.6), by `==` for the set (7.5: an equal other instance is no change); `netRemoved` and `netInserted` are
  * the multiset differences by the list's equality; a map step never replaces a value by the same instance. After every
  * top-level operation: G2, an empty context, no retained log.
  */
class CollectionItemPropertySuite extends ScalaCheckSuite:

  override def scalaCheckTestParameters =
    super.scalaCheckTestParameters.withMinSuccessfulTests(500).withMaxSize(50)

  /** Ids 0 to 3, each as two instances (tags a and b) that are equal by `==`. */
  private val pool: Vector[Item] = Vector.tabulate(8)(i => Item(i % 4, if i < 4 then "a" else "b"))
  private val byId: Ordering[Item] = Ordering.by(_.id)

  enum Op:
    case ListAdd(l: Int, e: Int)
    case ListInsert(l: Int, i: Int, e: Int)
    case ListUpdate(l: Int, i: Int, e: Int)
    case ListRemoveAt(l: Int, i: Int)
    case ListRemove(l: Int, e: Int)
    case ListRemoveIf(l: Int, id: Int)
    case ListSetAll(l: Int, es: List[Int])
    case ListSort(l: Int)
    case ListMove(l: Int, i: Int, j: Int)
    case SetAdd(e: Int)
    case SetRemove(e: Int)
    case SetSetAll(es: List[Int])
    case Put(k: Int, e: Int)
    case MapRemove(k: Int)
    case MapSetAll(kvs: List[(Int, Int)])
    case Batch(ops: List[Op])
    case Listen(target: Int)
    case Close(listener: Int)
    case Skip(listener: Int)

  private val elem   = Gen.choose(0, 7)
  private val which  = Gen.choose(0, 1)
  private val index  = Gen.choose(0, 10)
  private val elems  = Gen.choose(0, 5).flatMap(n => Gen.listOfN(n, elem))
  private val key    = Gen.choose(0, 3)
  private val kvs    = Gen.choose(0, 4).flatMap(n => Gen.listOfN(n, Gen.zip(key, elem)))

  private def genOp(depth: Int): Gen[Op] =
    val simple = Gen.frequency(
      3 -> Gen.zip(which, elem).map(Op.ListAdd.apply),
      2 -> Gen.zip(which, index, elem).map(Op.ListInsert.apply),
      4 -> Gen.zip(which, index, elem).map(Op.ListUpdate.apply),
      2 -> Gen.zip(which, index).map(Op.ListRemoveAt.apply),
      2 -> Gen.zip(which, elem).map(Op.ListRemove.apply),
      1 -> Gen.zip(which, key).map(Op.ListRemoveIf.apply),
      2 -> Gen.zip(which, elems).map(Op.ListSetAll.apply),
      1 -> which.map(Op.ListSort.apply),
      1 -> Gen.zip(which, index, index).map(Op.ListMove.apply),
      3 -> elem.map(Op.SetAdd.apply),
      2 -> elem.map(Op.SetRemove.apply),
      1 -> elems.map(Op.SetSetAll.apply),
      3 -> Gen.zip(key, elem).map(Op.Put.apply),
      1 -> key.map(Op.MapRemove.apply),
      1 -> kvs.map(Op.MapSetAll.apply),
      3 -> Gen.choose(0, 3).map(Op.Listen.apply),
      1 -> Gen.choose(0, 30).map(Op.Close.apply),
      1 -> Gen.choose(0, 30).map(Op.Skip.apply)
    )
    if depth >= 2 then simple
    else Gen.frequency(6 -> simple, 2 -> Gen.choose(1, 8).flatMap(n => Gen.listOfN(n, genOp(depth + 1))).map(Op.Batch.apply))

  private val genOps: Gen[List[Op]] = Gen.sized(n => Gen.choose(1, math.max(1, n)).flatMap(k => Gen.listOfN(k, genOp(0))))

  /** A multiset key by identity, for the list with reference equality. */
  private final class Ident(val x: Any):
    override def equals(o: Any): Boolean = o match
      case i: Ident => i.x.asInstanceOf[AnyRef] eq x.asInstanceOf[AnyRef]
      case _        => false
    override def hashCode: Int = System.identityHashCode(x)

  private def multiset(xs: collection.Seq[Any], key: Any => Any): Map[Any, Int] = xs.groupMapReduce(key)(_ => 1)(_ + _)

  /** `a` minus `b` as multisets by `key`. */
  private def minus(a: collection.Seq[Any], b: collection.Seq[Any], key: Any => Any): Map[Any, Int] =
    val mb = multiset(b, key)
    multiset(a, key).map((k, n) => k -> (n - mb.getOrElse(k, 0))).filter(_._2 > 0)

  private def same(a: Any, b: Any): Boolean = a.asInstanceOf[AnyRef] eq b.asInstanceOf[AnyRef]

  private def sameInstances(a: Vector[Any], b: Vector[Any]): Boolean =
    a.length == b.length && a.indices.forall(i => same(a(i), b(i)))

  private def sameMapInstances(a: VectorMap[Any, Any], b: VectorMap[Any, Any]): Boolean =
    a.size == b.size && a.forall((k, v) => b.get(k).exists(same(_, v)))

  private final class Harness:
    val failures = ArrayBuffer.empty[String]
    val lists: Vector[ListProperty[Item]] = Vector(
      ListProperty.from(Seq(pool(0), pool(5))),
      ListProperty.from(Seq(pool(0), pool(4)), Equality.reference)
    )
    val set: SetProperty[Item]      = SetProperty.from(Seq(pool(1)))
    val map: MapProperty[Int, Item] = MapProperty.from(Seq(0 -> pool(2)), Equality.reference)

    def listState(l: Int): Vector[Any] = lists(l).snapshot
    def setState: Vector[Any]          = set.snapshot
    def mapState: VectorMap[Any, Any]  = map.snapshot.asInstanceOf[VectorMap[Any, Any]]

    // The probes, registered before every other listener (22.3).
    val listStart: Array[Vector[Any]]  = Array(listState(0), listState(1))
    var setStart: Vector[Any]          = setState
    var mapStart: VectorMap[Any, Any]  = mapState
    lists(0).onInvalidate(() => listStart(0) = listState(0))
    lists(1).onInvalidate(() => listStart(1) = listState(1))
    set.onInvalidate(() => setStart = setState)
    map.onInvalidate(() => mapStart = mapState)

    final class Listener(val id: Int, val target: Int):
      var open: Boolean                  = true
      var sub: Subscription              = null
      var listMirror: Vector[Any]        = if target < 2 then listState(target) else Vector.empty
      var setMirror: Vector[Any]         = setState
      var mapMirror: VectorMap[Any, Any] = mapState

      def reset(): Unit =
        if target < 2 then listMirror = listState(target)
        setMirror = setState
        mapMirror = mapState

      private def key: Any => Any = if target == 0 then identity else Ident(_)

      def onList(c: ListChange[Item]): Unit =
        if !open then failures += s"closed listener $id called with $c"
        Mirrors.list(listMirror, c.steps.asInstanceOf[IndexedSeq[ListStep[Any]]]) match
          case Left(reason) => failures += s"listener $id: $reason"
          case Right(next) =>
            if !sameInstances(next, listStart(target)) then
              failures += s"invariant 7.3: listener $id (list $target) mirror $next, delivery began with ${listStart(target)}"
            if multiset(c.netRemoved, key) != minus(listMirror, next, key) ||
              multiset(c.netInserted, key) != minus(next, listMirror, key)
            then failures += s"listener $id (list $target): net ${c.netRemoved} / ${c.netInserted} for $listMirror -> $next"
            listMirror = next

      def onSet(c: SetChange[Item]): Unit =
        if !open then failures += s"closed listener $id called with $c"
        Mirrors.set(setMirror, c.asInstanceOf[SetChange[Any]]) match
          case Left(reason) => failures += s"listener $id: $reason"
          case Right(next) =>
            if !Mirrors.sameSet(next, setStart) then
              failures += s"set invariant: listener $id mirror $next, delivery began with $setStart"
            setMirror = next

      def onMap(c: MapChange[Int, Item]): Unit =
        if !open then failures += s"closed listener $id called with $c"
        c.steps.foreach {
          case s @ MapStep.Replaced(_, o, n) if same(o, n) => failures += s"listener $id: $s replaces a value by itself"
          case _                                           => ()
        }
        Mirrors.map(mapMirror, c.asInstanceOf[MapChange[Any, Any]]) match
          case Left(reason) => failures += s"listener $id: $reason"
          case Right(next) =>
            if !sameMapInstances(next, mapStart) then
              failures += s"map invariant: listener $id mirror $next, delivery began with $mapStart"
            mapMirror = next

      def g2(after: Op): Unit =
        if open then
          target match
            case 0 | 1 =>
              if !sameInstances(listMirror, listState(target)) then
                failures += s"G2 list $target: listener $id $listMirror, list ${listState(target)} after $after"
            case 2 =>
              if !Mirrors.sameSet(setMirror, setState) then failures += s"G2 set: listener $id $setMirror, set $setState after $after"
            case _ =>
              if !sameMapInstances(mapMirror, mapState) then
                failures += s"G2 map: listener $id $mapMirror, map $mapState after $after"

    val listeners = ArrayBuffer.empty[Listener]

    private def at(i: Int, n: Int): Int = if n == 0 then 0 else i % n

    def exec(op: Op): Unit = op match
      case Op.ListAdd(l, e)       => lists(l).add(pool(e))
      case Op.ListInsert(l, i, e) => lists(l).insert(at(i, lists(l).size + 1), pool(e))
      case Op.ListUpdate(l, i, e) => if lists(l).size > 0 then lists(l).update(at(i, lists(l).size), pool(e))
      case Op.ListRemoveAt(l, i)  => if lists(l).size > 0 then lists(l).removeAt(at(i, lists(l).size))
      case Op.ListRemove(l, e)    => lists(l).remove(pool(e))
      case Op.ListRemoveIf(l, id) => lists(l).removeIf(_.id == id)
      case Op.ListSetAll(l, es)   => lists(l).setAll(es.map(pool))
      case Op.ListSort(l)         => lists(l).sortInPlace()(using byId)
      case Op.ListMove(l, i, j) =>
        if lists(l).size > 0 then lists(l).move(at(i, lists(l).size), at(j, lists(l).size))
      case Op.SetAdd(e)      => set.add(pool(e))
      case Op.SetRemove(e)   => set.remove(pool(e))
      case Op.SetSetAll(es)  => set.setAll(es.map(pool))
      case Op.Put(k, e)      => map.put(k, pool(e))
      case Op.MapRemove(k)   => map.remove(k)
      case Op.MapSetAll(kvs) => map.setAll(kvs.map((k, e) => k -> pool(e)))
      case Op.Batch(ops)     => Property.batch(ops.foreach(exec))
      case Op.Listen(t) =>
        val l = Listener(listeners.size, t)
        listeners += l
        l.sub = t match
          case 0 | 1 => lists(t).onChange(l.onList)
          case 2     => set.onChange(l.onSet)
          case _     => map.onChange(l.onMap)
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
      val logs = Seq("natural list" -> lists(0).node.retainedLog, "reference list" -> lists(1).node.retainedLog,
        "set" -> set.node.retainedLog, "map" -> map.node.retainedLog)
      for (name, n) <- logs do
        if n > 0 then failures += s"the $name retains $n log entries after $after (5.9)"

  property("equal but distinct instances: mirrors by instance, net changes by the list's equality, G2, no retained log") {
    Prop.forAll(genOps) { ops =>
      val h = Harness()
      for op <- ops do
        h.exec(op)
        h.checkAtDrainEnd(op)
      Prop(h.failures.isEmpty) :| h.failures.take(5).mkString("; ")
    }
  }
