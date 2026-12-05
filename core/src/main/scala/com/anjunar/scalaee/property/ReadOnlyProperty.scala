package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.{Record, Tracker}

/** A value that can be read, observed and derived from (4.2). The core's own types are the only implementations: the
  * abstract member `node` cannot be implemented outside the core (ADR-P02).
  */
trait ReadOnlyProperty[+T] extends Observable:
  /** Untracked read: a field read for a source; validates a derived value and returns its cache, or rethrows its cached
    * failure (6.1).
    */
  def get: T

  /** Tracked read inside `computed` (5.4): `get` plus registering the dependency. */
  def apply()(using tracking: Tracking): T =
    val n = node
    Tracker.read(tracking, n)
    n.result.asInstanceOf[T]

  /** `(old, new)` at each delivery where the value changed since this listener's baseline (8.2). The value may already
    * be ahead of `new` when an earlier listener of the same delivery wrote it; a further event then follows (8.5).
    */
  def onChange(listener: (T, T) => Unit): Subscription = node.register(Record.Change, listener)

  /** Calls `listener` at once with the current value, then with every new value (10.2). */
  def observe(listener: T => Unit): Subscription = node.observe(listener)

  /** `computed { f(this()) }`: cached, and notifies nobody when the result does not change (9.3). */
  def map[U](f: T => U): ReadOnlyProperty[U] = computed { f(this()) }
