package com.anjunar.scalaee.property.internal

import scala.collection.immutable.ArraySeq
import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*

/** The node of a `ListProperty` (5.1): the elements in an `ArrayBuffer`, the element equality, and while it has change
  * listeners a log of `ListStep`s; a listener's change is the slice of the log from its baseline (7.3).
  *
  * Every operation records the steps of the table in 7.3. Their indices refer to the list as left by the step before,
  * so that applying the steps in order to a listener's mirror yields the list as it was when the delivery began.
  *
  * User code (the equality, a predicate, an ordering) runs before anything is stored; if it changes the list, the
  * operation throws `ConcurrentModificationException` and changes nothing (5.5, 7.2). Each operation builds its steps
  * and reserves their log entries before it stores, so that nothing allocates between a store and its log entry (8.7).
  */
final class ListNode(initial: IterableOnce[Any], val equality: Equality[Any]) extends CollectionNode:
  val elements: ArrayBuffer[Any] = ArrayBuffer.from(initial)
  private var view: ListView     = null

  def describe: String = s"ListProperty($sizeText)"

  protected def stored: Int = elements.length

  /** `fill` (7.9): the elements as given, as an ordinary write into the empty list, `Inserted(0, elements)` while it is
    * observed; afterwards the list is loaded.
    */
  def fill(source: IterableOnce[Any]): Unit =
    checkFillable()
    val es = Vector.from(source)
    filling {
      if es.nonEmpty then
        val step = prepared(ListStep.Inserted(0, es))
        elements.insertAll(0, es)
        touched()
        if step != null then log(step)
    }

  // ------------------------------------------------------------------------------------------------------------------
  // Reading (7.1, 7.2)

  def indexOf(element: Any): Int =
    ensureLoaded()
    val mc = modCount
    var i  = 0
    while i < elements.length do
      val equal = equality.equal(elements(i), element)
      if modCount != mc then concurrentModification()
      if equal then return i
      i += 1
    -1

  def iterator: Iterator[Any] =
    ensureLoaded()
    FailFastIterator(this, elements.iterator)

  def snapshot: Vector[Any] =
    ensureLoaded()
    Vector.from(elements)

  def asSeq: collection.IndexedSeq[Any] =
    if view == null then view = ListView(this)
    view

  private def outOfBounds(index: Int, what: String): Nothing =
    throw IndexOutOfBoundsException(s"$what $index out of bounds for $describe")

  /** A copy of the elements in `[from, until)` for a step: an exact-size array, without a builder (B-P6). */
  private def slice(from: Int, until: Int): IndexedSeq[Any] =
    val a = new Array[Any](until - from)
    var i = 0
    while i < a.length do
      a(i) = elements(from + i)
      i += 1
    exact(a, a.length)

  private def checkIndex(index: Int): Unit =
    if index < 0 || index >= elements.length then outOfBounds(index, "index")

  private def checkInsertionIndex(index: Int): Unit =
    if index < 0 || index > elements.length then outOfBounds(index, "insertion index")

  // ------------------------------------------------------------------------------------------------------------------
  // Operations (7.3)

  def insert(index: Int, element: Any): Unit =
    checkInsertionIndex(index)
    reported({
      val step = prepared(ListStep.Inserted(index, one(element)))
      elements.insert(index, element)
      touched()
      if step != null then log(step)
    }, hook.entered(element))

  def add(element: Any): Unit = insert(elements.length, element)

  /** `addAll` and `insertAll`: the argument is copied first, so that the list's own adapter is a defined argument
    * (5.9); one `Inserted` step for all elements.
    */
  def insertAll(index: Int, source: IterableOnce[Any]): Unit =
    val es = Vector.from(source)
    checkInsertionIndex(index)
    if es.nonEmpty then
      reported({
        val step = prepared(ListStep.Inserted(index, es))
        elements.insertAll(index, es)
        touched()
        if step != null then log(step)
      }, reportEntered(es))

  def addAll(source: IterableOnce[Any]): Unit =
    val es = Vector.from(source)
    if es.nonEmpty then
      val index = elements.length
      reported({
        val step = prepared(ListStep.Inserted(index, es))
        elements.insertAll(index, es)
        touched()
        if step != null then log(step)
      }, reportEntered(es))

  /** `list(i) = e`: none if `e` equals the old element by the list's equality (7.3); the old element then stays. */
  def update(index: Int, element: Any): Unit =
    checkIndex(index)
    val mc    = modCount
    val old   = elements(index)
    val equal = equality.equal(old, element)
    if modCount != mc then concurrentModification()
    if !equal then
      reported({
        val step = prepared(ListStep.Replaced(index, one(old), one(element)))
        elements(index) = element
        touched()
        if step != null then log(step)
      }, { hook.left(old); hook.entered(element) })

  def removeAt(index: Int): Any =
    checkIndex(index)
    val old = elements(index)
    reported({
      val step = prepared(ListStep.Removed(index, one(old)))
      elements.remove(index)
      touched()
      if step != null then log(step)
    }, hook.left(old))
    old

  def removeRange(from: Int, until: Int): Unit =
    if from < 0 || until > elements.length || from > until then
      throw IndexOutOfBoundsException(s"range [$from, $until) out of bounds for $describe")
    if from < until then
      val gone = if hook != null then slice(from, until) else null
      reported({
        val step = prepared(ListStep.Removed(from, slice(from, until)))
        elements.remove(from, until - from)
        touched()
        if step != null then log(step)
      }, reportLeft(gone))

  /** The first occurrence by the list's equality; the stored element is reported (7.3). */
  def remove(element: Any): Boolean =
    val i = indexOf(element)
    if i < 0 then false
    else
      removeAt(i)
      true

  /** One `Removed` per maximal run of removed elements, from the highest index down, so that each index is also the
    * index in the list before the operation (7.3). The predicate runs for every element before anything is removed.
    */
  def removeIf(p: Any => Boolean): Int =
    val n     = elements.length
    val mc    = modCount
    val marks = new Array[Boolean](n)
    var count = 0
    var runs  = 0
    var i     = 0
    while i < n do
      if p(elements(i)) then
        marks(i) = true
        count += 1
        if i == 0 || !marks(i - 1) then runs += 1
      if modCount != mc then concurrentModification()
      i += 1
    if count > 0 then
      var gone: ArrayBuffer[Any] = null
      if hook != null then
        gone = ArrayBuffer.empty
        var g = 0
        while g < n do
          if marks(g) then gone += elements(g)
          g += 1
      reported({
        if logging then reserve(runs)
        var hi = n - 1
        while hi >= 0 do
          if marks(hi) then
            var lo = hi
            while lo > 0 && marks(lo - 1) do lo -= 1
            val step = if logging then ListStep.Removed(lo, slice(lo, hi + 1)) else null
            elements.remove(lo, hi - lo + 1)
            touched()
            if step != null then log(step)
            hi = lo - 1
          else hi -= 1
      }, reportLeft(gone))
    count

  /** `Moved(from, to)`: the element at `from` is taken out and inserted so that its index in the resulting list is
    * `to`; none if `from == to` (7.3).
    */
  def move(from: Int, to: Int): Unit =
    checkIndex(from)
    checkIndex(to)
    if from != to then
      mutation {
        val step = prepared(ListStep.Moved(from, to))
        val e    = elements.remove(from)
        elements.insert(to, e) // no growth: the buffer has the room the removal left
        touched()
        if step != null then log(step)
      }

  /** A stable sort; `Permuted(0, permutation)`, none if the order did not change (7.3). The ordering runs before
    * anything is moved.
    */
  def sortInPlace(ord: Ordering[Any]): Unit =
    val n     = elements.length
    val mc    = modCount
    val order = StableOrder(elements, ord)
    if modCount != mc then concurrentModification()
    val permutation = new Array[Int](n)
    var unchanged   = true
    var j           = 0
    while j < n do
      permutation(order(j)) = j
      if order(j) != j then unchanged = false
      j += 1
    if !unchanged then
      mutation {
        val sorted = Array.tabulate[Any](n)(k => elements(order(k)))
        val step   = prepared(ListStep.Permuted(0, ArraySeq.unsafeWrapArray(permutation)))
        var k      = 0
        while k < n do
          elements(k) = sorted(k)
          k += 1
        touched()
        if step != null then log(step)
      }

  /** 7.4 (Q-P41): elements that match by the list's equality produce no step and keep their stored instances. First
    * the common prefix and suffix; then a minimal diff of the middle (Myers), if it needs at most `ListNode.DiffLimit`
    * deletions and insertions. Each run of deletions and insertions between matching elements (a hunk) becomes one
    * `Replaced` if both sides have the same length, else a `Removed` followed by an `Inserted` at the same index. A
    * middle that needs more edits is one hunk; so is a middle whose lengths differ by more than the limit, without a
    * search, since every script needs at least that many edits. A middle that the diff finds equal although the prefix
    * and suffix did not is one hunk too: an equality that is not a function of its arguments cannot leave the list
    * unequal to the target (7.4, Q-P47). The equality runs before anything is stored; every step is built and its log
    * entry reserved before the first store.
    */
  def setAll(source: IterableOnce[Any]): Unit =
    val target = Vector.from(source)
    val n      = elements.length
    val m      = target.length
    val mc     = modCount
    var prefix = 0
    while prefix < n && prefix < m && equality.equal(elements(prefix), target(prefix)) do
      if modCount != mc then concurrentModification()
      prefix += 1
    if modCount != mc then concurrentModification()
    var suffix = 0
    while suffix < n - prefix && suffix < m - prefix && equality.equal(elements(n - 1 - suffix), target(m - 1 - suffix)) do
      if modCount != mc then concurrentModification()
      suffix += 1
    if modCount != mc then concurrentModification()
    val oldCount = n - prefix - suffix
    val newCount = m - prefix - suffix
    if oldCount > 0 || newCount > 0 then
      val minimal =
        if oldCount > 0 && newCount > 0 && math.abs(oldCount - newCount) <= ListNode.DiffLimit then
          minimalHunks(target, prefix, oldCount, newCount, mc)
        else null
      val hunks = if minimal != null && minimal.length > 0 then minimal else Array(prefix, oldCount, prefix, newCount)
      var goneL: ArrayBuffer[Any] = null
      var cameL: ArrayBuffer[Any] = null
      if hook != null then
        goneL = ArrayBuffer.empty
        cameL = ArrayBuffer.empty
        var h = 0
        while h < hunks.length do
          var k = 0
          while k < hunks(h + 1) do { goneL += elements(hunks(h) + k); k += 1 }
          k = 0
          while k < hunks(h + 3) do { cameL += target(hunks(h + 2) + k); k += 1 }
          h += 4
      reported({
        // The steps of all hunks, before anything is stored (8.7). A hunk's index is its start in the new list: the
        // hunks before it have already made the list equal to the target up to there.
        var steps: Array[AnyRef] = null
        if logging then
          steps = new Array[AnyRef](hunks.length / 2)
          var s = 0
          var j = 0
          while j < hunks.length do
            val os       = hunks(j)
            val oc       = hunks(j + 1)
            val ns       = hunks(j + 2)
            val nc       = hunks(j + 3)
            val inserted = if nc > 0 then target.slice(ns, ns + nc) else null
            if oc == nc then
              steps(s) = ListStep.Replaced(ns, slice(os, os + oc), inserted)
              s += 1
            else
              if oc > 0 then
                steps(s) = ListStep.Removed(ns, slice(os, os + oc))
                s += 1
              if nc > 0 then
                steps(s) = ListStep.Inserted(ns, inserted)
                s += 1
            j += 4
          reserve(s)
        if m > n then elements.sizeHint(m)
        var s = 0
        var j = 0
        while j < hunks.length do
          val oc = hunks(j + 1)
          val ns = hunks(j + 2)
          val nc = hunks(j + 3)
          if oc == nc then
            var k = 0
            while k < nc do
              elements(ns + k) = target(ns + k)
              k += 1
            touched()
            if steps != null then { log(steps(s)); s += 1 }
          else
            if oc > 0 then
              elements.remove(ns, oc)
              touched()
              if steps != null then { log(steps(s)); s += 1 }
            if nc > 0 then
              if steps != null then
                val step = steps(s).asInstanceOf[ListStep.Inserted[Any]]
                elements.insertAll(ns, step.elements)
                touched()
                log(step)
                s += 1
              else
                elements.insertAll(ns, target.slice(ns, ns + nc))
                touched()
          j += 4
      }, { reportLeft(goneL); reportEntered(cameL) })

  /** The hunks of a minimal diff of the middles: `oldCount` stored elements and `newCount` elements of `target`, both
    * from `from`. Myers' greedy algorithm, which finds a shortest edit script in O((N + M) D) time, with the furthest
    * points of each round kept for the way back; null if the middles need more than `ListNode.DiffLimit` edits. A hunk
    * is four numbers, old start, old count, new start and new count, in the indices of the whole lists.
    */
  private def minimalHunks(target: Vector[Any], from: Int, oldCount: Int, newCount: Int, mc: Int): Array[Int] =
    val max   = math.min(oldCount + newCount, ListNode.DiffLimit)
    val off   = max + 1
    val v     = new Array[Int](2 * max + 3) // the furthest x on each diagonal k = x - y, at v(off + k)
    val trace = new Array[Array[Int]](max + 1)
    var found = -1
    var d     = 0
    while found < 0 && d <= max do
      var k = -d
      while found < 0 && k <= d do
        var x = if k == -d || (k != d && v(off + k - 1) < v(off + k + 1)) then v(off + k + 1) else v(off + k - 1) + 1
        var y = x - k
        var matching = true
        while matching && x < oldCount && y < newCount do
          matching = equality.equal(elements(from + x), target(from + y))
          if modCount != mc then concurrentModification()
          if matching then
            x += 1
            y += 1
        v(off + k) = x
        if x >= oldCount && y >= newCount then found = d
        k += 2
      val row = new Array[Int](2 * d + 1) // round d's furthest points, diagonal k at k + d
      System.arraycopy(v, off - d, row, 0, 2 * d + 1)
      trace(d) = row
      d += 1
    if found < 0 then null
    else
      // Back from the end: edit i (in forward order) starts at (ex(i), ey(i)) and deletes or inserts one element.
      val ex  = new Array[Int](found)
      val ey  = new Array[Int](found)
      val del = new Array[Boolean](found)
      var x   = oldCount
      var y   = newCount
      var dd  = found
      while dd > 0 do
        val row   = trace(dd - 1)
        val base  = dd - 1
        val k     = x - y
        val down  = k == -dd || (k != dd && row(k - 1 + base) < row(k + 1 + base))
        val prevK = if down then k + 1 else k - 1
        val prevX = row(prevK + base)
        ex(dd - 1) = prevX
        ey(dd - 1) = prevX - prevK
        del(dd - 1) = !down
        x = prevX
        y = prevX - prevK
        dd -= 1
      // Consecutive edits form a hunk: an edit that starts where the hunk ends extends it.
      val hunks = new Array[Int](4 * found)
      var h     = 0
      var i     = 0
      while i < found do
        if h > 0 && hunks(h - 4) + hunks(h - 3) == ex(i) && hunks(h - 2) + hunks(h - 1) == ey(i) then
          if del(i) then hunks(h - 3) += 1 else hunks(h - 1) += 1
        else
          hunks(h) = ex(i)
          hunks(h + 1) = if del(i) then 1 else 0
          hunks(h + 2) = ey(i)
          hunks(h + 3) = if del(i) then 0 else 1
          h += 4
        i += 1
      val result = new Array[Int](h)
      var j      = 0
      while j < h do
        result(j) = hunks(j) + from
        result(j + 1) = hunks(j + 1)
        result(j + 2) = hunks(j + 2) + from
        result(j + 3) = hunks(j + 3)
        j += 4
      result

  def clear(): Unit =
    if elements.nonEmpty then
      val gone = if hook != null then slice(0, elements.length) else null
      reported({
        val step = prepared(ListStep.Removed(0, slice(0, elements.length)))
        elements.clear()
        touched()
        if step != null then log(step)
      }, reportLeft(gone))

  // ------------------------------------------------------------------------------------------------------------------
  // Delivery (7.3)

  protected def fold(from: Long, until: Long, ctx: Context): AnyRef =
    val n     = (until - from).toInt
    val steps = new Array[Any](n)
    var i     = 0
    while i < n do
      steps(i) = entry(from + i)
      i += 1
    ListChange(exact[ListStep[Any]](steps, n))(equality)

/** The live, read-only `IndexedSeq` adapter of a list (7.1). It has no mutation method. Its iterator fails fast, and so
  * do the traversals that use it; traversals by index (`map`, folds, views) read the list at each index (7.2).
  */
final class ListView(node: ListNode) extends collection.AbstractSeq[Any] with collection.IndexedSeq[Any]:
  def length: Int                       = { node.ensureLoaded(); node.elements.length }
  def apply(i: Int): Any                = { node.ensureLoaded(); node.elements(i) }
  override def iterator: Iterator[Any]  = node.iterator
  override def knownSize: Int           = if node.isLoaded then node.elements.length else -1
  override protected def className: String = "ListProperty.asSeq"

object ListNode:
  /** The most deletions and insertions `setAll` looks for in a minimal diff of the middle (7.4, Q-P41). It bounds the
    * search to (2 · DiffLimit + 1) matching comparisons per element of the shorter middle (one run per diagonal and
    * element) plus O(DiffLimit²) failing ones, and the trace to O(DiffLimit²) integers, so `setAll` stays linear (B-P7).
    */
  final val DiffLimit = 64
