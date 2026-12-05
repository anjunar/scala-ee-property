package com.anjunar.scalaee.property.javafx

import java.util.{ArrayList, Collection, Collections, Comparator}
import java.util.function.{Predicate, UnaryOperator}

import javafx.beans.InvalidationListener
import javafx.beans.value.{ChangeListener, ObservableBooleanValue, ObservableDoubleValue, ObservableIntegerValue,
  ObservableLongValue, ObservableValue, ObservableValueBase}
import javafx.collections.{ListChangeListener, ObservableList, ObservableListBase}

import com.anjunar.scalaee.property.{ListChange, ListStep, Property, ReadOnlyListProperty, ReadOnlyProperty, Subscription}

/** What every crossing between the two models shares (docs/ARCHITECTURE.md 24.4, 24.5). */
private[javafx] object Crossing:
  /** Fatal as the core defines it (8.7): `VirtualMachineError` and `LinkageError`, nothing else. */
  def fatal(t: Throwable): Boolean = t.isInstanceOf[VirtualMachineError] || t.isInstanceOf[LinkageError]

  /** Reports `t` to the owner unless it is fatal (24.5, rule 9). */
  def report(scope: FxScope, t: Throwable): Unit =
    if fatal(t) then throw t
    scope.report(t)

  /** `None` as `null`, JavaFX's absence (24.5, rule 6). */
  def orNull[T](o: Option[T]): T = o match
    case Some(v) => v
    case None    => null.asInstanceOf[T]

  /** Hands the owner one subscription that runs `teardown` once. If the owner refuses it, the connection is torn down
    * and the owner's exception thrown.
    */
  def own(scope: FxScope, teardown: () => Unit): Unit =
    val s = Teardown(teardown)
    try scope.own(s)
    catch
      case t: Throwable =>
        s.unsubscribe()
        throw t

  private final class Teardown(action: () => Unit) extends javafx.util.Subscription:
    private var ended = false
    def unsubscribe(): Unit =
      if !ended then
        ended = true
        action()

/** The connections behind the adapters of 24.3. */
private[javafx] object Connections:

  /** Model to JavaFX, read-only: a mirror of the last delivered value (24.3, `asObservable` and its typed variants). */
  def observable[T, F, M <: ValueMirror[F]](p: ReadOnlyProperty[T], scope: FxScope, toFx: T => F, mirror: F => M): M =
    scope.checkThread()
    val m   = mirror(toFx(p.get))
    val sub = p.onChange { (_, v) =>
      scope.checkThread()
      val f = toFx(v)
      try m.deliver(f)
      catch case t: Throwable => Crossing.report(scope, t)
    }
    Crossing.own(scope, () => sub.close())
    m

  /** Both directions: a JavaFX property the bridge owns, kept equal to `p` (24.3, `asFxProperty` and its variants). */
  def twoWay[T, F, P <: javafx.beans.property.Property[F]](p: Property[T], scope: FxScope, fx: => P, toFx: T => F,
                                                           fromFx: F => T): P =
    scope.checkThread()
    val property = fx
    val c        = TwoWay[T, F](p, property, toFx, fromFx, scope)
    c.start()
    Crossing.own(scope, () => c.end())
    property

  /** JavaFX to the model: `p` bound to a property the bridge owns and writes from `source` (24.3, `follow`). */
  def follow[T, F](p: Property[T], source: ObservableValue[? <: F], scope: FxScope, fromFx: F => T): Unit =
    scope.checkThread()
    val own     = Property[T](fromFx(source.getValue))
    val binding = p.bind(own)
    val listener: InvalidationListener = _ =>
      scope.checkThread()
      try own.set(fromFx(source.getValue))
      catch case t: Throwable => Crossing.report(scope, t)
    source.addListener(listener)
    Crossing.own(scope, () => {
      source.removeListener(listener)
      binding.close()
    })

  /** Model to JavaFX, a list: an unmodifiable mirror updated from delivered changes (24.3, `asObservableList`). */
  def list[T](l: ReadOnlyListProperty[T], scope: FxScope): ObservableList[T] =
    scope.checkThread()
    val m   = ListMirror[T](l.iterator, l.size)
    val sub = l.onChange { change =>
      scope.checkThread()
      try m.deliver(change)
      catch case t: Throwable => Crossing.report(scope, t)
    }
    Crossing.own(scope, () => sub.close())
    m

/** The connection of `asFxProperty`. Model to JavaFX: each delivery of `p` sets the JavaFX property once (24.5, rule
  * 3). JavaFX to model: a change of the JavaFX property is written into `p` in a batch that skips the bridge's own
  * pending delivery, so it is not carried back (rule 2). The bridge's own write into JavaFX is recognised by the value
  * it writes, not by a flag alone: JavaFX delivers nested, and a JavaFX listener that changes the property again during
  * that write is a change from JavaFX, which reaches the model. The value is read from the property, not from the
  * listener's arguments, which JavaFX's later listeners receive outdated after a nested change.
  */
private[javafx] final class TwoWay[T, F](model: Property[T], fx: javafx.beans.property.Property[F], toFx: T => F,
                                         fromFx: F => T, scope: FxScope)
    extends ChangeListener[F]:
  private var writing             = false
  private var written: F          = null.asInstanceOf[F]
  private var modelSub: Subscription = Subscription.empty

  def start(): Unit =
    modelSub = model.onChange { (_, v) =>
      scope.checkThread()
      write(toFx(v))
    }
    fx.addListener(this)

  def end(): Unit =
    fx.removeListener(this)
    modelSub.close()

  /** The bridge's own write into JavaFX; a failure is reported (rule 9). */
  private def write(f: F): Unit =
    val outerWriting = writing
    val outerWritten = written
    writing = true
    written = f
    try fx.setValue(f)
    catch case t: Throwable => Crossing.report(scope, t)
    finally
      writing = outerWriting
      written = outerWritten

  def changed(observable: ObservableValue[? <: F], oldValue: F, newValue: F): Unit =
    val f = fx.getValue
    if !(writing && f == written) then
      scope.checkThread()
      try
        Property.batch {
          model.set(fromFx(f))
          modelSub.skipPending()
        }
      catch
        case t: Throwable =>
          Crossing.report(scope, t)
          // The two do not diverge (rule 9): JavaFX shows the model's value.
          val back = toFx(model.get)
          if fx.getValue != back then write(back)

/** The JavaFX value of `asObservable`: the value of the last delivery. Invalidation listeners run at every delivery,
  * change listeners when `equals` reports a difference (24.5, rule 10).
  */
private[javafx] class ValueMirror[F](initial: F) extends ObservableValueBase[F]:
  protected var current: F = initial
  def getValue: F          = current

  def deliver(value: F): Unit =
    current = value
    fireValueChangedEvent()

  override def toString: String = s"ObservableValue(bridge, $current)"

private[javafx] final class BooleanMirror(initial: java.lang.Boolean)
    extends ValueMirror[java.lang.Boolean](initial), ObservableBooleanValue:
  def get(): Boolean = current.booleanValue

private[javafx] abstract class NumberMirror(initial: Number) extends ValueMirror[Number](initial):
  def intValue(): Int       = current.intValue
  def longValue(): Long     = current.longValue
  def floatValue(): Float   = current.floatValue
  def doubleValue(): Double = current.doubleValue

private[javafx] final class IntegerMirror(initial: Number) extends NumberMirror(initial), ObservableIntegerValue:
  def get(): Int = current.intValue

private[javafx] final class LongMirror(initial: Number) extends NumberMirror(initial), ObservableLongValue:
  def get(): Long = current.longValue

private[javafx] final class DoubleMirror(initial: Number) extends NumberMirror(initial), ObservableDoubleValue:
  def get(): Double = current.doubleValue

/** The JavaFX list of `asObservableList`: a mirror of the delivered changes (24.5, rule 4), not a view of the live
  * list, read-only for JavaFX (rule 5). A delivery updates the mirror step by step and reaches JavaFX as one
  * `ListChangeListener.Change` (rule 3), which the bridge computes from the steps itself (Q-P68). JavaFX's change
  * builder (`beginChange` ... `endChange`) is not used: it builds wrong changes for some sequences of steps, on OpenJFX
  * 25 to 27 (E-P74), so A-P14 does not hold.
  *
  * The change: the steps leave a prefix and a suffix of the list untouched. Within the window between them, each
  * element of the new list either is an element of the old list that the delivery kept, or was added by it; a replaced
  * or moved element counts as removed and added, as the table of 24.5 says. If the kept elements keep their order, the
  * change has one sub-change per run of removed and added elements between two kept ones. Otherwise a permutation comes
  * first, as JavaFX orders sub-changes: it puts the kept elements in their new order and the removed ones after them,
  * and the runs follow.
  */
private[javafx] final class ListMirror[T](initial: Iterator[T], initialSize: Int) extends ObservableListBase[T]:
  private val elements = new ArrayList[T](initialSize)
  initial.foreach(e => elements.add(e))

  override def get(index: Int): T = elements.get(index)
  override def size(): Int        = elements.size

  def deliver(change: ListChange[T]): Unit =
    val steps = change.steps
    if steps.nonEmpty then
      // The window: no step touches an index below `prefix` or one of the last `suffix` elements.
      val oldSize = elements.size
      var prefix  = oldSize
      var suffix  = oldSize
      var size    = oldSize
      steps.foreach { s =>
        var start = 0
        var end   = 0
        var after = size
        s match
          case ListStep.Inserted(i, es)    => start = i; end = i; after = size + es.size
          case ListStep.Removed(i, es)     => start = i; end = i + es.size; after = size - es.size
          case ListStep.Replaced(i, _, ns) => start = i; end = i + ns.size
          case ListStep.Moved(f, t)        => start = math.min(f, t); end = math.max(f, t) + 1
          case ListStep.Permuted(f, p)     => start = f; end = f + p.size
        prefix = math.min(prefix, start)
        suffix = math.min(suffix, size - end)
        size = after
      }
      suffix = math.max(0, math.min(suffix, math.min(oldSize, size) - prefix))
      val old     = new ArrayList[T](elements.subList(prefix, oldSize - suffix))
      val origins = Origins(old.size)
      steps.foreach(step(_, prefix, origins))
      val subChanges = changeOf(old, prefix, origins)
      if !subChanges.isEmpty then fireChange(MirrorChange(this, subChanges))

  /** Applies a step of 7.3 to the mirror and to the origins of its window. */
  private def step(s: ListStep[T], prefix: Int, origins: Origins): Unit = s match
    case ListStep.Inserted(index, es) =>
      var i = 0
      while i < es.size do
        elements.add(index + i, es(i))
        i += 1
      origins.insert(index - prefix, es.size)
    case ListStep.Removed(index, es) =>
      elements.subList(index, index + es.size).clear()
      origins.remove(index - prefix, es.size)
    case ListStep.Replaced(index, _, news) =>
      var i = 0
      while i < news.size do
        elements.set(index + i, news(i))
        i += 1
      origins.added(index - prefix, news.size)
    case ListStep.Moved(from, to) =>
      // JavaFX has no move: the element counts as removed and added.
      elements.add(to, elements.remove(from))
      origins.remove(from - prefix, 1)
      origins.insert(to - prefix, 1)
    case ListStep.Permuted(from, permutation) =>
      // The element at from + i goes to from + permutation(i).
      val n   = permutation.size
      val old = new ArrayList[T](elements.subList(from, from + n))
      var i   = 0
      while i < n do
        elements.set(from + permutation(i), old.get(i))
        i += 1
      origins.permute(from - prefix, permutation)

  /** The sub-changes that turn the old window into the new one, in JavaFX's order: a permutation first, then the runs
    * of removed and added elements by their index in the new list.
    */
  private def changeOf(old: ArrayList[T], prefix: Int, origins: Origins): ArrayList[SubChange[T]] =
    val w          = old.size
    val n          = origins.length
    val subChanges = new ArrayList[SubChange[T]]()
    // order(q): the old element at position q of the list the runs apply to; at(k): the position of old element k.
    val order      = new Array[Int](w)
    val at         = new Array[Int](w)
    var increasing = true
    var last       = -1
    var j          = 0
    while j < n do
      val k = origins(j)
      if k >= 0 then
        if k < last then increasing = false
        last = k
      j += 1
    var k = 0
    if increasing then
      while k < w do
        order(k) = k
        at(k) = k
        k += 1
    else
      // A permutation: the kept elements in their new order, then the removed ones in their old order.
      java.util.Arrays.fill(at, -1)
      var q = 0
      j = 0
      while j < n do
        val kept = origins(j)
        if kept >= 0 then
          order(q) = kept
          at(kept) = q
          q += 1
        j += 1
      while k < w do
        if at(k) < 0 then
          order(q) = k
          at(k) = q
          q += 1
        k += 1
      var lo = 0
      while at(lo) == lo do lo += 1
      var hi = w
      while at(hi - 1) == hi - 1 do hi -= 1
      val perm = new Array[Int](hi - lo)
      k = lo
      while k < hi do
        perm(k - lo) = prefix + at(k)
        k += 1
      subChanges.add(SubChange(prefix + lo, prefix + hi, Collections.emptyList[T](), perm))
    // The runs between kept elements: `next` is the first position of `order` not passed yet, `from` the index of the
    // open run in the new list or -1.
    var next    = 0
    var from    = -1
    var added   = 0
    var removed = new ArrayList[T]()
    def removeUpTo(q: Int, here: Int): Unit =
      if q > next then
        if from < 0 then from = here
        while next < q do
          removed.add(old.get(order(next)))
          next += 1
    def close(): Unit =
      if from >= 0 then
        subChanges.add(SubChange(from, from + added, removed, SubChange.noPermutation))
        from = -1
        added = 0
        removed = new ArrayList[T]()
    j = 0
    while j < n do
      val kept = origins(j)
      if kept < 0 then
        if from < 0 then from = prefix + j
        added += 1
      else
        removeUpTo(at(kept), prefix + j)
        close()
        next = at(kept) + 1
      j += 1
    removeUpTo(w, prefix + n)
    close()
    subChanges

  private def readOnly(): Nothing =
    throw UnsupportedOperationException(
      "a list of asObservableList mirrors a ListProperty and is read-only: send the change to the view model (24.5, rule 5)"
    )

  override def add(e: T): Boolean                                  = readOnly()
  override def add(index: Int, e: T): Unit                         = readOnly()
  override def addAll(c: Collection[? <: T]): Boolean              = readOnly()
  override def addAll(index: Int, c: Collection[? <: T]): Boolean  = readOnly()
  override def set(index: Int, e: T): T                            = readOnly()
  override def remove(index: Int): T                               = readOnly()
  override def remove(o: Object): Boolean                          = readOnly()
  override def remove(from: Int, to: Int): Unit                    = readOnly()
  override def removeAll(c: Collection[?]): Boolean                = readOnly()
  override def retainAll(c: Collection[?]): Boolean                = readOnly()
  override def removeIf(filter: Predicate[? >: T]): Boolean        = readOnly()
  override def replaceAll(operator: UnaryOperator[T]): Unit        = readOnly()
  override def sort(c: Comparator[? >: T]): Unit                   = readOnly()
  override def setAll(c: Collection[? <: T]): Boolean              = readOnly()
  override def clear(): Unit                                       = readOnly()
  override protected def removeRange(from: Int, to: Int): Unit     = readOnly()

/** For each position of the window of `ListMirror` during one delivery: the position of its element in the window
  * before the delivery, or -1 for an element the delivery added.
  */
private[javafx] final class Origins(n: Int):
  private var slots = new Array[Int](math.max(n, 4))
  private var count = n
  private var init  = 0
  while init < n do
    slots(init) = init
    init += 1

  def length: Int         = count
  def apply(i: Int): Int  = slots(i)

  def insert(at: Int, n: Int): Unit =
    if count + n > slots.length then slots = java.util.Arrays.copyOf(slots, math.max(slots.length * 2, count + n))
    System.arraycopy(slots, at, slots, at + n, count - at)
    java.util.Arrays.fill(slots, at, at + n, -1)
    count += n

  def remove(at: Int, n: Int): Unit =
    System.arraycopy(slots, at + n, slots, at, count - at - n)
    count -= n

  def added(at: Int, n: Int): Unit = java.util.Arrays.fill(slots, at, at + n, -1)

  def permute(from: Int, permutation: IndexedSeq[Int]): Unit =
    val old = java.util.Arrays.copyOfRange(slots, from, from + permutation.size)
    var i   = 0
    while i < old.length do
      slots(from + permutation(i)) = old(i)
      i += 1

/** A sub-change of `MirrorChange`: a permutation of the indices `from` until `to`, where `perm(i - from)` is the new
  * index of the element at `i`; or, with no permutation, the removal of `removed` at `from` and the addition of the
  * elements at `from` until `to` of the new list.
  */
private[javafx] final class SubChange[T](val from: Int, val to: Int, val removed: java.util.List[T], val perm: Array[Int])

private[javafx] object SubChange:
  val noPermutation: Array[Int] = new Array[Int](0)

/** The change of one delivery to `ListMirror` (Q-P68): JavaFX's `ListChangeListener.Change` over sub-changes the
  * bridge computed.
  */
private[javafx] final class MirrorChange[T](list: ObservableList[T], subChanges: java.util.List[SubChange[T]])
    extends ListChangeListener.Change[T](list):
  private var cursor = -1

  override def next(): Boolean =
    if cursor < subChanges.size then cursor += 1
    cursor < subChanges.size

  override def reset(): Unit = cursor = -1

  private def current: SubChange[T] =
    if cursor < 0 || cursor >= subChanges.size then
      throw IllegalStateException("Invalid Change state: next() must be called before inspecting the Change.")
    subChanges.get(cursor)

  override def getFrom(): Int                          = current.from
  override def getTo(): Int                            = current.to
  override def getRemoved(): java.util.List[T]         = current.removed
  override protected def getPermutation(): Array[Int] = current.perm
