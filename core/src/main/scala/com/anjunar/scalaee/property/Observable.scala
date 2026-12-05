package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.{Fatal, Node, Record}

/** Anything a listener or a derived value can depend on (8.1). Instances are created by the core only (ADR-P02). */
trait Observable:
  private[property] def node: Node

  /** Called at a delivery when this observable may have changed since the listener's last call (8.1, 8.2). For a
    * source that means its version moved; for a derived value, that it went from valid to invalid, after which it is
    * not invalidated again until something reads it.
    */
  def onInvalidate(listener: () => Unit): Subscription = node.register(Record.Invalidate, listener)

/** A registration. Closing it twice is harmless; a closed listener is never called again (8.8). */
trait Subscription extends AutoCloseable:
  def close(): Unit
  def isClosed: Boolean

  /** Forget the changes pending for this listener: its next event starts from the current state (10.4). Use it inside
    * `Property.batch`, after the component's own write.
    */
  def skipPending(): Unit

object Subscription:
  /** A subscription that holds nothing; closing it does nothing. */
  val empty: Subscription = new Subscription:
    def close(): Unit        = ()
    def isClosed: Boolean    = true
    def skipPending(): Unit  = ()
    override def toString    = "Subscription.empty"

  /** A subscription that runs `action` on its first close. */
  def onClose(action: => Unit): Subscription = new OnClose(() => action)

  private final class OnClose(action: () => Unit) extends Subscription:
    private var closed = false
    def close(): Unit =
      if !closed then
        closed = true
        action()
    def isClosed: Boolean   = closed
    def skipPending(): Unit = ()

/** A group of subscriptions closed together, for example by a component or a bean's `@PreDestroy` (10.1). Members
  * closed on their own are dropped when the group next grows (L-P5). Confined to one thread, like every property.
  */
final class Subscriptions extends Subscription:
  private var members: Array[Subscription] = new Array[Subscription](4)
  private var count                       = 0
  private var closed                      = false

  /** Adds `subscription`; closes it at once if the group is closed. */
  def +=(subscription: Subscription): this.type =
    if closed then subscription.close()
    else
      if count == members.length then
        // The group grows: drop members that were closed on their own first (10.1, L-P5).
        var kept = 0
        var i    = 0
        while i < count do
          val m = members(i)
          if !m.isClosed then
            members(kept) = m
            kept += 1
          i += 1
        while i > kept do
          i -= 1
          members(i) = null
        count = kept
        if count == members.length then
          val grown = new Array[Subscription](members.length * 2)
          System.arraycopy(members, 0, grown, 0, count)
          members = grown
      members(count) = subscription
      count += 1
    this

  /** Removes `subscription` from the group without closing it. */
  def -=(subscription: Subscription): this.type =
    var i = count - 1
    while i >= 0 do
      if members(i) eq subscription then
        System.arraycopy(members, i + 1, members, i, count - i - 1)
        count -= 1
        members(count) = null
      i -= 1
    this

  /** Closes every member in reverse order of addition; continues after a failure and rethrows the first, with the
    * others suppressed.
    */
  def close(): Unit =
    if !closed then
      closed = true
      var first: Throwable = null
      var i                = count - 1
      while i >= 0 do
        val m = members(i)
        members(i) = null
        try m.close()
        catch
          case t: Throwable =>
            if Fatal(t) then throw t
            if first == null then first = t
            else if first ne t then first.addSuppressed(t)
        i -= 1
      count = 0
      if first != null then throw first

  def isClosed: Boolean = closed

  /** Calls `skipPending()` on every member. */
  def skipPending(): Unit =
    var i = 0
    while i < count do
      members(i).skipPending()
      i += 1

  override def toString: String = s"Subscriptions(size $count${if closed then ", closed" else ""})"
