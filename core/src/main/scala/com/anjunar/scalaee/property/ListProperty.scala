package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.{ListNode, Record}

/** A list that can be read, iterated and observed (4.3, section 7). Covariant: a `ReadOnlyListProperty[Circle]` is a
  * `ReadOnlyListProperty[Shape]` (4.5). The core's `ListProperty` is the only implementation (ADR-P02). Every read
  * method other than `apply()` is untracked inside `computed`: `computed { lines().size }` is the tracked form (7.8,
  * R-P5). Identity is the property's: two lists with equal contents are different properties (4.5).
  */
trait ReadOnlyListProperty[+T] extends Observable:
  private[property] def node: ListNode

  def size: Int =
    node.ensureLoaded()
    node.elements.length

  def isEmpty: Boolean =
    node.ensureLoaded()
    node.elements.isEmpty

  /** The element at `index`; `IndexOutOfBoundsException` outside `0 until size`. Untracked. */
  def apply(index: Int): T =
    node.ensureLoaded()
    node.elements(index).asInstanceOf[T]

  /** Tracked read inside `computed` (5.4, 7.8): the derived value depends on the whole list; returns this list. A list
    * that is not loaded is loaded first; if the load fails, the dependency is recorded all the same, so that the
    * derived value is computed again once the list is loaded (7.9).
    */
  def apply()(using tracking: Tracking): ReadOnlyListProperty[T] =
    node.trackedRead(tracking)
    this

  /** Fails fast with `ConcurrentModificationException` if the list changes during iteration (7.2). */
  def iterator: Iterator[T] = node.iterator.asInstanceOf[Iterator[T]]

  /** The index of the first element equal to `element` by the list's equality, or -1. */
  def indexOf[B >: T](element: B): Int = node.indexOf(element)

  def contains[B >: T](element: B): Boolean = node.indexOf(element) >= 0

  /** An immutable copy, O(n). */
  def snapshot: Vector[T] = node.snapshot.asInstanceOf[Vector[T]]

  /** A live, read-only adapter for Scala's collection API (7.1): it reflects every change and has no mutation method;
    * its iterator fails fast.
    */
  def asSeq: collection.IndexedSeq[T] = node.asSeq.asInstanceOf[collection.IndexedSeq[T]]

  /** At each delivery where the list changed since this listener's baseline: the steps from the list as this listener
    * last saw it to the list as it was when the delivery began (7.3, 8.2).
    */
  def onChange(listener: ListChange[T] => Unit): Subscription = node.register(Record.Change, listener)

  /** False while the list is not loaded (7.9): its first read or write then calls its loader. Does not load. */
  def isLoaded: Boolean = node.isLoaded

  /** Loads the list now if it is not loaded (7.9), as its first read would. */
  def load(): Unit = node.ensureLoaded()

/** A writable list property (4.3, 7.3). Every operation that changes the list is delivered as the steps of 7.3; an
  * operation that changes nothing is not delivered. Thread-confined (section 16). A listener failure reaches the caller
  * after the change was stored and every other listener ran (8.7). User code that an operation runs (the equality, a
  * predicate, an ordering) must not change the list: the operation then throws `ConcurrentModificationException` and
  * stores nothing (5.5, 7.2).
  */
final class ListProperty[T] private (private[property] val node: ListNode) extends ReadOnlyListProperty[T]:

  /** `Inserted(size, [element])`. */
  def add(element: T): Unit =
    node.ensureLoaded()
    node.add(element)

  /** `Inserted(size, elements)`, one step; the argument is copied first, so `addAll(list.asSeq)` is defined. */
  def addAll(elements: IterableOnce[T]): Unit =
    node.ensureLoaded()
    node.addAll(elements)

  /** `Inserted(index, [element])`; `IndexOutOfBoundsException` outside `0 to size`. */
  def insert(index: Int, element: T): Unit =
    node.ensureLoaded()
    node.insert(index, element)

  /** `Inserted(index, elements)`, one step; the argument is copied first. */
  def insertAll(index: Int, elements: IterableOnce[T]): Unit =
    node.ensureLoaded()
    node.insertAll(index, elements)

  /** `list(i) = x`: `Replaced(index, [old], [element])`; no change if `element` equals the old element by the list's
    * equality, which then stays (7.3).
    */
  def update(index: Int, element: T): Unit =
    node.ensureLoaded()
    node.update(index, element)

  /** `Removed(index, [old])`; returns the removed element. */
  def removeAt(index: Int): T =
    node.ensureLoaded()
    node.removeAt(index).asInstanceOf[T]

  /** `Removed(from, removed)`; `IndexOutOfBoundsException` unless `0 <= from <= until <= size`. */
  def removeRange(from: Int, until: Int): Unit =
    node.ensureLoaded()
    node.removeRange(from, until)

  /** Removes the first element equal to `element` by the list's equality: `Removed(index, [stored])`. */
  def remove(element: T): Boolean =
    node.ensureLoaded()
    node.remove(element)

  /** One `Removed` per maximal run of removed elements, from the highest index down (7.3); the number removed. The
    * predicate runs for every element before anything is removed; if it changes the list, `removeIf` throws
    * `ConcurrentModificationException` and removes nothing (5.5, 7.2).
    */
  def removeIf(p: T => Boolean): Int =
    node.ensureLoaded()
    node.removeIf(p.asInstanceOf[Any => Boolean])

  /** `Moved(from, to)`: the element at `from` ends at index `to`; nothing if `from == to`. */
  def move(from: Int, to: Int): Unit =
    node.ensureLoaded()
    node.move(from, to)

  /** A stable sort: `Permuted(0, permutation)`, nothing if the order did not change. `sortInPlace()(using
    * Ordering.by(f))` sorts by a key.
    */
  def sortInPlace()(using ord: Ordering[T]): Unit =
    node.ensureLoaded()
    node.sortInPlace(ord.asInstanceOf[Ordering[Any]])

  /** Makes the list equal to `elements` with few steps (7.4, Q-P41): the common prefix and suffix by the list's
    * equality stay and produce no step; of the middle, a minimal diff within 64 edits keeps the matching elements, and
    * each run of edits becomes one `Replaced` if both sides have the same length, else a `Removed` followed by an
    * `Inserted`. A middle that needs more edits becomes one such run. Kept elements keep their stored instances.
    */
  def setAll(elements: IterableOnce[T]): Unit =
    node.ensureLoaded()
    node.setAll(elements)

  /** `Removed(0, all)`. */
  def clear(): Unit =
    node.ensureLoaded()
    node.clear()

  /** Makes this empty list not loaded (7.9, XR-O2): its next read or write, except `isLoaded`, `toString` and the
    * registration of a listener, calls `loader`, which must `fill` it. Only an empty list can be unloaded, as a freshly
    * constructed entity's during hydration (14.2), or one its owner cleared for a refresh: `if l.isLoaded then
    * l.clear(); l.unload(loader)`; else `PropertyException`. Listeners and derived values may observe it: to them it
    * is empty until `fill` reports its elements. A list that is not loaded takes the new loader.
    */
  def unload(loader: () => Unit): Unit = node.unload(loader)

  /** Fills a list that is not loaded with `elements` (7.9) and makes it loaded; its loader calls it, and may fill other
    * lists not loaded in the same load. An ordinary write into the empty list: while nobody observes the list it
    * notifies nobody, as hydration (14.2); else its listeners receive `Inserted(0, elements)` and its derived values
    * are invalidated, and inside a derived value's body it fails as every such write (5.4). Even an empty fill moves
    * the version and invalidates. `PropertyException` on a loaded list.
    */
  def fill(elements: IterableOnce[T]): Unit = node.fill(elements)

  /** Sets this holder's containment hook (7.10, 1.1): from now on every operation that changes its content calls it,
    * inside the operation, with the elements that left and entered. One for the holder's life: a second is a
    * `PropertyException`, `null` a `NullPointerException`. A holder with a hook counts as observed for the write check
    * of 5.4, except for `fill`.
    */
  def containment(hook: Containment[T]): Unit = node.containment(hook.asInstanceOf[Containment[Any]])

  override def toString: String = node.describe

object ListProperty:
  def apply[T](elements: T*): ListProperty[T] = new ListProperty[T](ListNode(elements, Equality.natural))

  /** A list with an element equality of its own (7.2), for example `Equality.reference` for entities whose `equals` is
    * by id.
    */
  def from[T](elements: IterableOnce[T], equality: Equality[T] = Equality.natural): ListProperty[T] =
    new ListProperty[T](ListNode(elements, equality.asInstanceOf[Equality[Any]]))
