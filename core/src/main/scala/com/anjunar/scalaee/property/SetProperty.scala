package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.{Record, SetNode}

/** A set that can be read, iterated and observed (4.3, 7.5). Invariant, as Scala's `Set` (4.5). Elements compare by
  * `==` and `##`, as Scala's hash sets do; iteration is in insertion order on every platform (7.2, Q-P25). `NaN` as an
  * element is unsupported (6.2). Every read method other than `apply()` is untracked inside `computed` (7.8, R-P5).
  */
trait ReadOnlySetProperty[T] extends Observable:
  private[property] def node: SetNode

  def size: Int =
    node.ensureLoaded()
    node.elements.size

  def isEmpty: Boolean =
    node.ensureLoaded()
    node.elements.isEmpty

  def contains(element: T): Boolean =
    node.ensureLoaded()
    node.elements.contains(element)

  /** Tracked read inside `computed` (5.4, 7.8): the derived value depends on the whole set; returns this set. A set
    * that is not loaded is loaded first; if the load fails, the dependency is recorded all the same, so that the
    * derived value is computed again once the set is loaded (7.9).
    */
  def apply()(using tracking: Tracking): ReadOnlySetProperty[T] =
    node.trackedRead(tracking)
    this

  /** Insertion order (7.2); fails fast if the set changes during iteration. */
  def iterator: Iterator[T] = node.iterator.asInstanceOf[Iterator[T]]

  /** An immutable copy in insertion order. */
  def snapshot: Vector[T] = node.snapshot.asInstanceOf[Vector[T]]

  /** An immutable, unordered copy. */
  def toSet: Set[T] = node.toSet.asInstanceOf[Set[T]]

  /** A live, read-only adapter for Scala's collection API (7.1): no mutation method; its iterator fails fast. */
  def asSet: collection.Set[T] = node.asSet.asInstanceOf[collection.Set[T]]

  /** At each delivery where the set changed since this listener's baseline: the net additions and removals (7.5). */
  def onChange(listener: SetChange[T] => Unit): Subscription = node.register(Record.Change, listener)

  /** False while the set is not loaded (7.9): its first read or write then calls its loader. Does not load. */
  def isLoaded: Boolean = node.isLoaded

  /** Loads the set now if it is not loaded (7.9), as its first read would. */
  def load(): Unit = node.ensureLoaded()

/** A writable set property (4.3, 7.5). Adding an element equal to one present, or removing an absent one, changes
  * nothing; removing an element and adding an equal other instance is no change either (7.5). User code that an
  * operation runs (the elements' `==` and `##`, a predicate) must not change the set: the operation then throws
  * `ConcurrentModificationException` and stores nothing (5.5, 7.2). Thread-confined.
  */
final class SetProperty[T] private (private[property] val node: SetNode) extends ReadOnlySetProperty[T]:
  /** True and a change if no equal element was present. */
  def add(element: T): Boolean =
    node.ensureLoaded()
    node.add(element)

  /** The same per element; the argument is copied first. */
  def addAll(elements: IterableOnce[T]): Unit =
    node.ensureLoaded()
    node.addAll(elements)

  /** True and a change if an equal element was present. */
  def remove(element: T): Boolean =
    node.ensureLoaded()
    node.remove(element)

  /** The same per element; the argument is copied first. */
  def removeAll(elements: IterableOnce[T]): Unit =
    node.ensureLoaded()
    node.removeAll(elements)

  /** The number removed; the predicate runs for every element before anything is removed; if it changes the set,
    * `removeIf` throws `ConcurrentModificationException` and removes nothing (5.5, 7.2).
    */
  def removeIf(p: T => Boolean): Int =
    node.ensureLoaded()
    node.removeIf(p.asInstanceOf[Any => Boolean])

  /** Makes the set equal to `elements` (by `==`); elements present in both stay, with their instance and position. */
  def setAll(elements: IterableOnce[T]): Unit =
    node.ensureLoaded()
    node.setAll(elements)

  def clear(): Unit =
    node.ensureLoaded()
    node.clear()

  /** Makes this empty set not loaded (7.9, XR-O2), as `ListProperty.unload`: its first read or write calls `loader`,
    * which must `fill` it; only an empty set can be unloaded. Listeners and derived values may observe it.
    */
  def unload(loader: () => Unit): Unit = node.unload(loader)

  /** Fills a set that is not loaded with the distinct `elements` (the first of equal ones) and makes it loaded (7.9),
    * as `ListProperty.fill`: an ordinary write, which notifies nobody while nobody observes the set; else its listeners
    * receive the elements as added. `PropertyException` on a loaded set.
    */
  def fill(elements: IterableOnce[T]): Unit = node.fill(elements)

  /** Sets this holder's containment hook (7.10, 1.1): from now on every operation that changes its content calls it,
    * inside the operation, with the elements that left and entered. One for the holder's life: a second is a
    * `PropertyException`, `null` a `NullPointerException`. A holder with a hook counts as observed for the write check
    * of 5.4, except for `fill`.
    */
  def containment(hook: Containment[T]): Unit = node.containment(hook.asInstanceOf[Containment[Any]])

  override def toString: String = node.describe

object SetProperty:
  def apply[T](elements: T*): SetProperty[T] = new SetProperty[T](SetNode(elements))

  def from[T](elements: IterableOnce[T]): SetProperty[T] = new SetProperty[T](SetNode(elements))
