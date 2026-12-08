package com.anjunar.scalaee.property.internal

import scala.collection.immutable.VectorMap
import scala.collection.mutable
import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.*

/** One effective operation of a set's log (5.9): `add x` or `remove x`, with the instance stored or removed. */
final class SetEntry(val added: Boolean, val element: Any)

/** One effective operation of a map's log (5.9): `put k o→v` (`hadOld` false: the key was absent) or `remove k o`. */
final class MapEntry(val key: Any, val hadOld: Boolean, val oldValue: Any, val hasNew: Boolean, val newValue: Any)

/** The fold of one set element or map key: its first and its last operation since a listener's baseline (7.5, 7.6). */
private final class Fold(val first: AnyRef):
  var last: AnyRef = first

/** The node of a `SetProperty` (5.1). The elements are the keys of a `LinkedHashMap` whose values are the stored
  * instances, which gives insertion order (7.2), membership by `==` and `##` as Scala's hash sets have it (Q-P26), and
  * the stored instance on removal, so that a change reports the instance that was in the set (Q-P39).
  *
  * An operation decides first: it runs the elements' `==` and `##` (and a predicate) and builds its plan, the log
  * entries of the effective operations, before anything is stored; if that user code changes the set, the operation
  * throws `ConcurrentModificationException` and changes nothing (5.5, 7.2).
  */
final class SetNode(initial: IterableOnce[Any]) extends CollectionNode:
  val elements: mutable.LinkedHashMap[Any, Any] = mutable.LinkedHashMap.empty
  initial.iterator.foreach(e => if !elements.contains(e) then elements.update(e, e))
  private var view: SetView = null

  def describe: String = s"SetProperty($sizeText)"

  protected def stored: Int = elements.size

  /** `fill` (7.9): the distinct elements, the first instance of equal ones, as an ordinary write into the empty set,
    * added while it is observed; afterwards the set is loaded.
    */
  def fill(source: IterableOnce[Any]): Unit =
    checkFillable()
    val mc   = modCount
    val seen = mutable.HashSet.empty[Any]
    val plan = ArrayBuffer.empty[SetEntry]
    val it   = source.iterator
    while it.hasNext do
      val e = it.next()
      if seen.add(e) then plan += SetEntry(true, e)
      if modCount != mc then concurrentModification()
    filling(if plan.nonEmpty then storePlan(plan))

  def iterator: Iterator[Any] = { ensureLoaded(); FailFastIterator(this, elements.valuesIterator) }
  def snapshot: Vector[Any]   = { ensureLoaded(); Vector.from(elements.valuesIterator) }
  def toSet: Set[Any]         = { ensureLoaded(); Set.from(elements.valuesIterator) }

  def asSet: collection.Set[Any] =
    if view == null then view = SetView(this)
    view

  // ------------------------------------------------------------------------------------------------------------------
  // Operations (7.5): the same per element; the argument is copied and checked before anything changes.

  def add(element: Any): Boolean =
    val mc      = modCount
    val present = elements.contains(element)
    if modCount != mc then concurrentModification()
    if present then false
    else
      reported({
        val entry = prepared(SetEntry(true, element))
        elements.update(element, element)
        touched()
        if entry != null then log(entry)
      }, hook.entered(element))
      true

  def remove(element: Any): Boolean =
    val mc     = modCount
    val stored = elements.get(element)
    if modCount != mc then concurrentModification()
    stored match
      case None => false
      case Some(s) =>
        reported({
          val entry = prepared(SetEntry(false, s))
          elements.remove(element)
          touched()
          if entry != null then log(entry)
        }, hook.left(s))
        true

  /** Adds the elements absent now, the first of equal ones, in the argument's order. */
  def addAll(source: IterableOnce[Any]): Unit =
    val mc   = modCount
    val seen = mutable.HashSet.empty[Any]
    val plan = ArrayBuffer.empty[SetEntry]
    val it   = source.iterator
    while it.hasNext do
      val e = it.next()
      if !elements.contains(e) && seen.add(e) then plan += SetEntry(true, e)
      if modCount != mc then concurrentModification()
    if plan.nonEmpty then applyPlan(plan)

  /** Removes the elements present now, in the argument's order. */
  def removeAll(source: IterableOnce[Any]): Unit =
    val mc   = modCount
    val seen = mutable.HashSet.empty[Any]
    val plan = ArrayBuffer.empty[SetEntry]
    val it   = source.iterator
    while it.hasNext do
      val e = it.next()
      elements.get(e) match
        case Some(stored) => if seen.add(e) then plan += SetEntry(false, stored)
        case None         =>
      if modCount != mc then concurrentModification()
    if plan.nonEmpty then applyPlan(plan)

  def removeIf(p: Any => Boolean): Int =
    val mc   = modCount
    val plan = ArrayBuffer.empty[SetEntry]
    val it   = elements.valuesIterator
    while it.hasNext do
      val e = it.next()
      if p(e) then plan += SetEntry(false, e)
      if modCount != mc then concurrentModification()
    if plan.nonEmpty then applyPlan(plan)
    plan.length

  /** Makes the set equal to the argument (by `==`): first the elements not in it are removed, in iteration order, then
    * the absent ones are added, in the argument's order. Elements present in both keep their instance and position.
    */
  def setAll(source: IterableOnce[Any]): Unit =
    val mc     = modCount
    val target = mutable.LinkedHashMap.empty[Any, Any]
    val it     = source.iterator
    while it.hasNext do
      val e = it.next()
      if !target.contains(e) then target.update(e, e)
      if modCount != mc then concurrentModification()
    val plan = ArrayBuffer.empty[SetEntry]
    val old  = elements.valuesIterator
    while old.hasNext do
      val e = old.next()
      if !target.contains(e) then plan += SetEntry(false, e)
      if modCount != mc then concurrentModification()
    val added = target.valuesIterator
    while added.hasNext do
      val e = added.next()
      if !elements.contains(e) then plan += SetEntry(true, e)
      if modCount != mc then concurrentModification()
    if plan.nonEmpty then applyPlan(plan)

  def clear(): Unit =
    if elements.nonEmpty then
      val plan = ArrayBuffer.empty[SetEntry]
      elements.valuesIterator.foreach(e => plan += SetEntry(false, e))
      applyPlan(plan)

  /** One operation: the plan's entries in order, each stored, then logged; the log is reserved before the first store. */
  private def applyPlan(plan: ArrayBuffer[SetEntry]): Unit = reported(storePlan(plan), reportPlan(plan))

  private def reportPlan(plan: ArrayBuffer[SetEntry]): Unit =
    var i = 0
    while i < plan.length do { if !plan(i).added then hook.left(plan(i).element); i += 1 }
    i = 0
    while i < plan.length do { if plan(i).added then hook.entered(plan(i).element); i += 1 }

  /** The plan's entries in order, each stored, then logged while the set logs; the log is reserved first. */
  private def storePlan(plan: ArrayBuffer[SetEntry]): Unit =
    val logs = logging
    if logs then reserve(plan.length)
    var i = 0
    while i < plan.length do
      val e = plan(i)
      if e.added then elements.update(e.element, e.element) else elements.remove(e.element)
      touched()
      if logs then log(e)
      i += 1

  // ------------------------------------------------------------------------------------------------------------------
  // Delivery (7.5): net relative to the listener's baseline. An element whose first operation since the baseline is
  // `add` was absent at the baseline; one whose last operation is `add` is present at the end position.

  protected def fold(from: Long, until: Long, ctx: Context): AnyRef =
    if until - from == 1 then
      // One operation is its own net change (B-P11).
      val e = entry(from).asInstanceOf[SetEntry]
      return if e.added then SetChange(one(e.element), Vector.empty) else SetChange(Vector.empty, one(e.element))
    val byElement = mutable.LinkedHashMap.empty[Any, Fold]
    var p         = from
    while p < until do
      val e = entry(p).asInstanceOf[SetEntry]
      byElement.get(e.element) match
        case Some(f) => f.last = e
        case None    => byElement.update(e.element, Fold(e))
      p += 1
    val added   = new Array[Any](byElement.size)
    val removed = new Array[Any](byElement.size)
    var na      = 0
    var nr      = 0
    byElement.valuesIterator.foreach { f =>
      val first = f.first.asInstanceOf[SetEntry]
      val last  = f.last.asInstanceOf[SetEntry]
      if first.added && last.added then
        added(na) = last.element
        na += 1
      else if !first.added && !last.added then
        removed(nr) = first.element
        nr += 1
    }
    if na + nr > 0 then SetChange(exact(added, na), exact(removed, nr)) else null

/** The node of a `MapProperty` (5.1): the entries in a `LinkedHashMap` (insertion order of keys, 7.2), keys by `==` and
  * `##`, values by the map's value equality. Operations decide first, as a set's do: the keys' `==` and `##`, the value
  * equality and a predicate run, and the plan of log entries is built, before anything is stored.
  */
final class MapNode(initial: IterableOnce[(Any, Any)], val valueEquality: Equality[Any]) extends CollectionNode:
  val entries: mutable.LinkedHashMap[Any, Any] = mutable.LinkedHashMap.from(initial)
  private var view: MapView                    = null

  def describe: String = s"MapProperty($sizeText)"

  protected def stored: Int = entries.size

  /** `fill` (7.9): the entries, the last value of a key given twice, as an ordinary write into the empty map, added
    * while it is observed; afterwards the map is loaded.
    */
  def fill(source: IterableOnce[(Any, Any)]): Unit =
    checkFillable()
    val mc     = modCount
    val target = mutable.LinkedHashMap.from[Any, Any](source)
    if modCount != mc then concurrentModification()
    val plan = ArrayBuffer.empty[MapEntry]
    planPuts(target, mc, plan)
    filling(if plan.nonEmpty then storePlan(plan))

  def iterator: Iterator[(Any, Any)] = { ensureLoaded(); FailFastIterator(this, entries.iterator) }
  def snapshot: VectorMap[Any, Any]  = { ensureLoaded(); VectorMap.from(entries) }

  def asMap: collection.Map[Any, Any] =
    if view == null then view = MapView(this)
    view

  // ------------------------------------------------------------------------------------------------------------------
  // Operations (7.6)

  /** Stores `value` unless the key holds an equal value by the value equality; the previous value. */
  def put(key: Any, value: Any): Option[Any] =
    val mc    = modCount
    val old   = entries.get(key)
    val equal = old.isDefined && valueEquality.equal(old.get, value)
    if modCount != mc then concurrentModification()
    if equal then old
    else
      mutation {
        val entry = prepared(MapEntry(key, old.isDefined, old.orNull, true, value))
        entries.update(key, value)
        touched()
        if entry != null then log(entry)
      }
      old

  def remove(key: Any): Option[Any] =
    val mc  = modCount
    val old = entries.get(key)
    if modCount != mc then concurrentModification()
    if old.isDefined then
      mutation {
        val entry = prepared(MapEntry(key, true, old.get, false, null))
        entries.remove(key)
        touched()
        if entry != null then log(entry)
      }
    old

  /** Copied first; for a key given twice the last value wins, at the position of its first occurrence. */
  def putAll(source: IterableOnce[(Any, Any)]): Unit =
    val mc     = modCount
    val target = mutable.LinkedHashMap.from[Any, Any](source)
    if modCount != mc then concurrentModification()
    val plan = ArrayBuffer.empty[MapEntry]
    planPuts(target, mc, plan)
    if plan.nonEmpty then applyPlan(plan)

  def removeIf(p: (Any, Any) => Boolean): Int =
    val mc   = modCount
    val plan = ArrayBuffer.empty[MapEntry]
    val it   = entries.iterator
    while it.hasNext do
      val (k, v) = it.next()
      if p(k, v) then plan += MapEntry(k, true, v, false, null)
      if modCount != mc then concurrentModification()
    if plan.nonEmpty then applyPlan(plan)
    plan.length

  /** Makes the map equal to the argument: first the keys not in it are removed, in iteration order, then the entries are
    * put in the argument's order; a key holding an equal value keeps its value instance and position.
    */
  def setAll(source: IterableOnce[(Any, Any)]): Unit =
    val mc     = modCount
    val target = mutable.LinkedHashMap.from[Any, Any](source)
    if modCount != mc then concurrentModification()
    val plan = ArrayBuffer.empty[MapEntry]
    val it   = entries.iterator
    while it.hasNext do
      val (k, v) = it.next()
      if !target.contains(k) then plan += MapEntry(k, true, v, false, null)
      if modCount != mc then concurrentModification()
    planPuts(target, mc, plan)
    if plan.nonEmpty then applyPlan(plan)

  def clear(): Unit =
    if entries.nonEmpty then
      val plan = ArrayBuffer.empty[MapEntry]
      entries.foreach((k, v) => plan += MapEntry(k, true, v, false, null))
      applyPlan(plan)

  /** Adds to `plan` the entries of `target` that change the map, decided before anything changes (5.5). */
  private def planPuts(target: mutable.LinkedHashMap[Any, Any], mc: Int, plan: ArrayBuffer[MapEntry]): Unit =
    val it = target.iterator
    while it.hasNext do
      val (k, v) = it.next()
      entries.get(k) match
        case Some(o) => if !valueEquality.equal(o, v) then plan += MapEntry(k, true, o, true, v)
        case None    => plan += MapEntry(k, false, null, true, v)
      if modCount != mc then concurrentModification()

  /** One operation: the plan's entries in order, each stored, then logged; the log is reserved before the first store. */
  private def applyPlan(plan: ArrayBuffer[MapEntry]): Unit = mutation(storePlan(plan))

  private def storePlan(plan: ArrayBuffer[MapEntry]): Unit =
    val logs = logging
    if logs then reserve(plan.length)
    var i = 0
    while i < plan.length do
      val e = plan(i)
      if e.hasNew then entries.update(e.key, e.newValue) else entries.remove(e.key)
      touched()
      if logs then log(e)
      i += 1

  // ------------------------------------------------------------------------------------------------------------------
  // Delivery (7.6): per key, from its state at the baseline (the first entry's old side) to its state at the end
  // position (the last entry's new side). A value equality that throws counts as "not equal"; its failure is collected.

  protected def fold(from: Long, until: Long, ctx: Context): AnyRef =
    if until - from == 1 then
      // One operation is its own net change: a `put` of an equal value is never logged, so a single replacement is
      // unequal without asking the value equality again (B-P11).
      val e = entry(from).asInstanceOf[MapEntry]
      val step =
        if !e.hadOld then MapStep.Added(e.key, e.newValue)
        else if !e.hasNew then MapStep.Removed(e.key, e.oldValue)
        else MapStep.Replaced(e.key, e.oldValue, e.newValue)
      return MapChange(one(step))
    val byKey = mutable.LinkedHashMap.empty[Any, Fold]
    var p     = from
    while p < until do
      val e = entry(p).asInstanceOf[MapEntry]
      byKey.get(e.key) match
        case Some(f) => f.last = e
        case None    => byKey.update(e.key, Fold(e))
      p += 1
    val steps = new Array[Any](byKey.size)
    var n     = 0
    byKey.valuesIterator.foreach { f =>
      val first = f.first.asInstanceOf[MapEntry]
      val last  = f.last.asInstanceOf[MapEntry]
      if !first.hadOld then
        if last.hasNew then
          steps(n) = MapStep.Added(first.key, last.newValue)
          n += 1
      else if !last.hasNew then
        steps(n) = MapStep.Removed(first.key, first.oldValue)
        n += 1
      else
        var equal = false
        try equal = valueEquality.equal(first.oldValue, last.newValue)
        catch case t: Throwable => ctx.collectListenerFailure(t)
        if !equal then
          steps(n) = MapStep.Replaced(first.key, first.oldValue, last.newValue)
          n += 1
    }
    if n > 0 then MapChange(exact(steps, n)) else null

/** The live, read-only `Set` adapter of a set property (7.1): no mutation method; its iterator fails fast. */
final class SetView(node: SetNode) extends collection.AbstractSet[Any]:
  def contains(elem: Any): Boolean                     = { node.ensureLoaded(); node.elements.contains(elem) }
  def iterator: Iterator[Any]                          = node.iterator
  def diff(that: collection.Set[Any]): collection.Set[Any] = collection.Set.from(iterator.filterNot(that.contains))
  override def knownSize: Int                          = if node.isLoaded then node.elements.size else -1
  override def size: Int                               = { node.ensureLoaded(); node.elements.size }
  override protected def className: String             = "SetProperty.asSet"

/** The live, read-only `Map` adapter of a map property (7.1): no mutation method; its iterator fails fast. */
final class MapView(node: MapNode) extends collection.AbstractMap[Any, Any]:
  def get(key: Any): Option[Any]               = { node.ensureLoaded(); node.entries.get(key) }
  def iterator: Iterator[(Any, Any)]           = node.iterator
  override def contains(key: Any): Boolean     = { node.ensureLoaded(); node.entries.contains(key) }
  override def knownSize: Int                  = if node.isLoaded then node.entries.size else -1
  override def size: Int                       = { node.ensureLoaded(); node.entries.size }
  override protected def className: String     = "MapProperty.asMap"

  // Required by `collection.Map` (deprecated there): immutable copies without the keys, never a mutation of the map.
  def -(key: Any): collection.Map[Any, Any] = collection.Map.from(iterator.filter(_._1 != key))
  def -(key1: Any, key2: Any, keys: Any*): collection.Map[Any, Any] =
    val gone = Set(key1, key2) ++ keys
    collection.Map.from(iterator.filter(e => !gone.contains(e._1)))
