package com.anjunar.scalaee.property

import scala.collection.immutable.ArraySeq
import scala.collection.mutable
import scala.collection.mutable.ArrayBuffer

/** The change a list listener receives (4.4, 7.3): ordered steps that turn the list as this listener last saw it (at
  * its previous event, its registration or its `skipPending()`) into the list as it was when this delivery began. Each
  * step's indices refer to the list as left by the step before it. Changes made during the delivery are the next
  * change. Equality of two changes is by their steps.
  */
final case class ListChange[+T](steps: IndexedSeq[ListStep[T]])(equality: Equality[T]):
  // Computed on first use and kept: a change is immutable (no lazy val in the core, 22.4).
  private var removedNet: IndexedSeq[Any]  = null
  private var insertedNet: IndexedSeq[Any] = null

  /** Elements removed and not re-inserted by this change, by the list's equality, in the order they were removed: the
    * multiset difference that orphan removal needs (7.3). Linear in the number of removed and inserted elements for
    * `Equality.natural` (by `##`) and `Equality.reference` (by identity hash); quadratic for other equalities.
    */
  def netRemoved: IndexedSeq[T] =
    if removedNet == null then removedNet = net(removedSide = true)
    removedNet.asInstanceOf[IndexedSeq[T]]

  /** Elements inserted and not removed by this change, by the list's equality, in the order they were inserted. */
  def netInserted: IndexedSeq[T] =
    if insertedNet == null then insertedNet = net(removedSide = false)
    insertedNet.asInstanceOf[IndexedSeq[T]]

  /** Each element of `mine` cancels the first element of `theirs` not cancelled yet that it equals; the others remain. */
  private def net(removedSide: Boolean): IndexedSeq[Any] =
    val removed  = ArrayBuffer.empty[Any]
    val inserted = ArrayBuffer.empty[Any]
    steps.foreach {
      case ListStep.Inserted(_, es)         => inserted ++= es
      case ListStep.Removed(_, es)          => removed ++= es
      case ListStep.Replaced(_, olds, news) =>
        removed ++= olds
        inserted ++= news
      case _ => // moves and permutations change no multiset
    }
    val (mine, theirs) = if removedSide then (removed, inserted) else (inserted, removed)
    val eq             = equality.asInstanceOf[Equality[Any]]
    val out            = new Array[Any](mine.length)
    var n              = 0
    val m              = theirs.length
    if m == 0 || (eq eq Equality.never) then
      while n < mine.length do
        out(n) = mine(n)
        n += 1
    else
      val natural = eq eq Equality.natural
      val hashed  = (natural || (eq eq Equality.reference)) && m > 8
      // The candidates of `theirs` not cancelled yet, as chains of ascending indices: one chain per hash if `hashed`
      // (elements equal by the equality have equal hashes), else one chain of all.
      val next  = new Array[Int](m)
      val heads = if hashed then mutable.HashMap.empty[Int, Int] else null
      var head  = -1
      var i     = m - 1
      while i >= 0 do
        if hashed then
          val h = hashOf(theirs(i), natural)
          next(i) = heads.getOrElse(h, -1)
          heads.update(h, i)
        else
          next(i) = head
          head = i
        i -= 1
      var k = 0
      while k < mine.length do
        val e    = mine(k)
        val h    = if hashed then hashOf(e, natural) else 0
        var j    = if hashed then heads.getOrElse(h, -1) else head
        var prev = -1
        while j >= 0 && !eq.equal(e, theirs(j)) do
          prev = j
          j = next(j)
        if j >= 0 then // cancelled: unlinked, so that every chain holds only candidates
          if prev >= 0 then next(prev) = next(j)
          else if hashed then heads.update(h, next(j))
          else head = next(j)
        else
          out(n) = e
          n += 1
        k += 1
    if n == 0 then Vector.empty
    else if n == out.length then ArraySeq.unsafeWrapArray(out)
    else
      val exact = new Array[Any](n)
      System.arraycopy(out, 0, exact, 0, n)
      ArraySeq.unsafeWrapArray(exact)

  /** `##` with every `NaN` alike, as `Equality.natural` compares them; the identity hash for `Equality.reference`. */
  private def hashOf(e: Any, natural: Boolean): Int =
    if natural then
      e match
        case d: Double if d.isNaN => 0x7ff80000
        case f: Float if f.isNaN  => 0x7ff80000
        case _                    => e.##
    else System.identityHashCode(e)

/** One step of a `ListChange` (4.4, 7.3). */
enum ListStep[+T]:
  /** `elements` inserted so that the first is at `index`. */
  case Inserted(index: Int, elements: IndexedSeq[T])

  /** `elements` removed from `index` on. */
  case Removed(index: Int, elements: IndexedSeq[T])

  /** `oldElements` at `index` replaced by `newElements`, which has the same length. */
  case Replaced(index: Int, oldElements: IndexedSeq[T], newElements: IndexedSeq[T])

  /** The element at `from` taken out and inserted so that its index in the resulting list is `to`. */
  case Moved(from: Int, to: Int)

  /** The element at `from + i` goes to `from + permutation(i)`. */
  case Permuted(from: Int, permutation: IndexedSeq[Int])

/** The change a set listener receives (4.4, 7.5): `added` holds the elements present now and absent at the listener's
  * baseline, `removed` those absent now and present at the baseline, each in the order of its first change, compared by
  * `==` as the set compares its elements. A mirror applies `removed` before `added`. Says nothing about iteration
  * order.
  */
final case class SetChange[T](added: IndexedSeq[T], removed: IndexedSeq[T])

/** The change a map listener receives (4.4, 7.6): the net effect per key since the listener's baseline, in the order the
  * keys first changed; values compared by the map's value equality.
  */
final case class MapChange[K, +V](steps: IndexedSeq[MapStep[K, V]])

/** One key's net change in a `MapChange` (4.4, 7.6). */
enum MapStep[K, +V]:
  case Added(key: K, value: V)
  case Removed(key: K, oldValue: V)
  case Replaced(key: K, oldValue: V, newValue: V)
