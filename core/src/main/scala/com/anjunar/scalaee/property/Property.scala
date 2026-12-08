package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.{Context, ScalarNode}

/** A writable scalar property (4.2, section 6). Thread-confined (section 16). */
final class Property[T] private (private[property] val node: ScalarNode) extends ReadOnlyProperty[T]:

  def get: T =
    val n = node
    if n.bound then n.boundGet().asInstanceOf[T] else n.value.asInstanceOf[T]

  /** Stores `value` at once if it differs by the property's equality; listeners run when the outermost write, batch or
    * delivery ends (6.3, 6.4). A listener failure reaches the caller after the value was stored and every other
    * listener ran (8.7). `BoundPropertyException` if the property is bound.
    */
  def set(value: T): Unit = node.set(value)

  /** `set(f(get))`. */
  def modify(f: T => T): Unit = node.set(f(get))

  /** Makes this property follow `source` (9.1); closing the subscription unbinds. */
  def bind(source: ReadOnlyProperty[T]): Subscription = node.bind(source.node)

  /** Takes the current value as the property's own and makes it a source again (9.1). */
  def unbind(): Unit = node.unbind()

  def isBound: Boolean = node.bound

  /** Keeps this property and `other` equal; this property adopts `other`'s value first (9.2). */
  def bindBidirectional(other: Property[T]): Subscription = node.bindBidirectional(other.node, null, null)

  /** Keeps this property and `other` equal up to the conversions; this property adopts `from(other.get)` first (9.2). */
  def bindBidirectional[U](other: Property[U], to: T => U, from: U => T): Subscription =
    node.bindBidirectional(other.node, to.asInstanceOf[Any => Any], from.asInstanceOf[Any => Any])

  /** Sets this property's containment hook (7.10, 1.1): from now on every effective write, also one through a
    * bidirectional binding, calls `left(old)` and then `entered(new)` inside the write, after the value is stored and
    * before any listener runs. One for the property's life: a second is a `PropertyException`, `null` a
    * `NullPointerException`; a bound property takes none, and a property with one cannot be bound (9.1).
    */
  def containment(hook: Containment[T]): Unit = node.containment(hook.asInstanceOf[Containment[Any]])

  override def toString: String = node.describe

object Property:
  def apply[T](initial: T): Property[T] = new Property[T](ScalarNode(initial, Equality.natural))

  def apply[T](initial: T, equality: Equality[T]): Property[T] =
    new Property[T](ScalarNode(initial, equality.asInstanceOf[Equality[Any]]))

  /** Whether the calling thread is inside `Property.batch`, a delivery to listeners or the body of a derived value:
    * where the propagation context is not empty, and where code must not suspend under JSPI (16.3) or wait for a load
    * that may suspend (7.9, XR-O2). A loader can refuse to load there; false between operations.
    */
  def inPropagation: Boolean =
    val ctx = Context.current
    ctx.batchDepth > 0 || ctx.delivering || ctx.evaluationDepth > 0

  /** Defers delivery to the end of the outermost batch (section 11). Not a transaction: nothing is rolled back, and an
    * exception of the body still delivers what changed before it propagates. Inline: no closure is allocated.
    */
  inline def batch[A](inline body: A): A =
    val ctx       = Context.current
    val outermost = ctx.enterBatch()
    var finished  = false
    try
      val result =
        try body
        catch
          // Every throwable (8.7). Untyped on purpose: this code is inlined into the caller, and Scala 3.10 warns
          // about `case t: Throwable` (E235) in the caller's build; `case t =>` catches the same and warns nowhere.
          case t =>
            finished = true
            ctx.failedInBatch(outermost, t)
      finished = true
      ctx.exitBatch(outermost)
      result
    finally if !finished then ctx.exitBatch(outermost)
