package com.anjunar.scalaee.property

import scala.collection.immutable.VectorMap

import com.anjunar.scalaee.property.internal.{MapNode, Record}

/** A map that can be read, iterated and observed (4.3, 7.6). Invariant in its key, covariant in its value (4.5). Keys
  * compare by `==` and `##`, values by the map's value equality; iteration is in insertion order of the keys (7.2).
  * `NaN` as a key is unsupported (6.2). Every read method other than `apply()` is untracked inside `computed` (7.8).
  */
trait ReadOnlyMapProperty[K, +V] extends Observable:
  private[property] def node: MapNode

  def size: Int =
    node.ensureLoaded()
    node.entries.size

  def isEmpty: Boolean =
    node.ensureLoaded()
    node.entries.isEmpty

  def get(key: K): Option[V] =
    node.ensureLoaded()
    node.entries.get(key).asInstanceOf[Option[V]]

  /** The value of `key`; `NoSuchElementException` if absent. Untracked. */
  def apply(key: K): V =
    node.ensureLoaded()
    node.entries(key).asInstanceOf[V]

  def contains(key: K): Boolean =
    node.ensureLoaded()
    node.entries.contains(key)

  /** Tracked read inside `computed` (5.4, 7.8): the derived value depends on the whole map; returns this map. A map
    * that is not loaded is loaded first; if the load fails, the dependency is recorded all the same, so that the
    * derived value is computed again once the map is loaded (7.9).
    */
  def apply()(using tracking: Tracking): ReadOnlyMapProperty[K, V] =
    node.trackedRead(tracking)
    this

  /** Insertion order of the keys (7.2); fails fast if the map changes during iteration. */
  def iterator: Iterator[(K, V)] = node.iterator.asInstanceOf[Iterator[(K, V)]]

  /** An immutable copy that keeps the insertion order. */
  def snapshot: VectorMap[K, V] = node.snapshot.asInstanceOf[VectorMap[K, V]]

  /** A live, read-only adapter for Scala's collection API (7.1): no mutation method; its iterator fails fast. */
  def asMap: collection.Map[K, V] = node.asMap.asInstanceOf[collection.Map[K, V]]

  /** At each delivery where the map changed since this listener's baseline: the net change per key (7.6). */
  def onChange(listener: MapChange[K, V] => Unit): Subscription = node.register(Record.Change, listener)

  /** False while the map is not loaded (7.9): its first read or write then calls its loader. Does not load. */
  def isLoaded: Boolean = node.isLoaded

  /** Loads the map now if it is not loaded (7.9), as its first read would. */
  def load(): Unit = node.ensureLoaded()

/** A writable map property (4.3, 7.6). Putting a value equal to the stored one by the value equality changes nothing
  * and keeps the stored value. User code that an operation runs (the keys' `==` and `##`, the value equality, a
  * predicate) must not change the map: the operation then throws `ConcurrentModificationException` and stores nothing
  * (5.5, 7.2). Thread-confined.
  */
final class MapProperty[K, V] private (private[property] val node: MapNode) extends ReadOnlyMapProperty[K, V]:
  /** The previous value; no change if it equals `value` by the value equality. A new key goes to the end of the
    * iteration order, a replaced value keeps the key's position (7.2).
    */
  def put(key: K, value: V): Option[V] =
    node.ensureLoaded()
    node.put(key, value).asInstanceOf[Option[V]]

  /** `map(k) = v`: `put` without its result. */
  def update(key: K, value: V): Unit =
    node.ensureLoaded()
    node.put(key, value)

  /** The same per entry; the argument is copied first; for a key given twice the last value wins. */
  def putAll(entries: IterableOnce[(K, V)]): Unit =
    node.ensureLoaded()
    node.putAll(entries)

  /** The previous value, if any. */
  def remove(key: K): Option[V] =
    node.ensureLoaded()
    node.remove(key).asInstanceOf[Option[V]]

  /** The number removed; the predicate runs for every entry before anything is removed; if it changes the map,
    * `removeIf` throws `ConcurrentModificationException` and removes nothing (5.5, 7.2).
    */
  def removeIf(p: (K, V) => Boolean): Int =
    node.ensureLoaded()
    node.removeIf(p.asInstanceOf[(Any, Any) => Boolean])

  /** Makes the map equal to `entries`; a key whose value is equal by the value equality keeps its value and position. */
  def setAll(entries: IterableOnce[(K, V)]): Unit =
    node.ensureLoaded()
    node.setAll(entries)

  def clear(): Unit =
    node.ensureLoaded()
    node.clear()

  /** Makes this empty map not loaded (7.9, XR-O2), as `ListProperty.unload`: its first read or write calls `loader`,
    * which must `fill` it; only an empty map can be unloaded. Listeners and derived values may observe it.
    */
  def unload(loader: () => Unit): Unit = node.unload(loader)

  /** Fills a map that is not loaded with `entries` (the last value of a key given twice) and makes it loaded (7.9),
    * as `ListProperty.fill`: an ordinary write, which notifies nobody while nobody observes the map; else its listeners
    * receive one `Added` per key. `PropertyException` on a loaded map.
    */
  def fill(entries: IterableOnce[(K, V)]): Unit = node.fill(entries)

  override def toString: String = node.describe

object MapProperty:
  def apply[K, V](entries: (K, V)*): MapProperty[K, V] = new MapProperty[K, V](MapNode(entries, Equality.natural))

  /** A map with a value equality of its own (7.6), for example `Equality.reference` when value instances matter. */
  def from[K, V](entries: IterableOnce[(K, V)], valueEquality: Equality[V] = Equality.natural): MapProperty[K, V] =
    new MapProperty[K, V](MapNode(entries, valueEquality.asInstanceOf[Equality[Any]]))
