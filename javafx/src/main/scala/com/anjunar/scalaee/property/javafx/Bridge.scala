package com.anjunar.scalaee.property.javafx

import javafx.beans.property.{BooleanProperty, DoubleProperty, IntegerProperty, LongProperty, SimpleBooleanProperty,
  SimpleDoubleProperty, SimpleIntegerProperty, SimpleLongProperty, SimpleObjectProperty}
import javafx.beans.value.{ObservableBooleanValue, ObservableDoubleValue, ObservableIntegerValue, ObservableLongValue,
  ObservableValue}
import javafx.collections.ObservableList

import com.anjunar.scalaee.property.{Property, ReadOnlyListProperty, ReadOnlyProperty}

// The adapters of docs/ARCHITECTURE.md 24.3: each presents one observable of the core as one JavaFX type, or makes a
// property follow one JavaFX value. Each takes its owner (FxScope) as a context parameter, checks the owner's thread,
// hands the owner the teardown of its connection and returns the only object a caller keeps. The rules of 24.5 hold
// for all of them: the model's value first (1), no echo (2), one delivery one JavaFX change (3), lists on a mirror (4)
// that JavaFX cannot change (5), `None` as `null` in the nullable variants only (6), exceptions reported where one
// model calls the other (9).

extension [T](p: ReadOnlyProperty[T])
  /** A JavaFX `ObservableValue` whose value is the value of `p`'s last delivery (24.3); its invalidation and change
    * listeners are JavaFX's and run once per delivery (24.5, rule 3). For JavaFX's typed bindings of numbers and
    * booleans: `asObservableBoolean`, `asObservableInteger`, `asObservableLong`, `asObservableDouble`.
    */
  def asObservable(using scope: FxScope): ObservableValue[T] =
    Connections.observable(p, scope, (v: T) => v, (v: T) => ValueMirror[T](v))

extension [T](p: ReadOnlyProperty[Option[T]])
  /** `asObservable` with `None` as `null`, JavaFX's absence (24.5, rule 6). */
  def asNullableObservable(using scope: FxScope): ObservableValue[T] =
    Connections.observable(p, scope, Crossing.orNull[T], (v: T) => ValueMirror[T](v))

extension (p: ReadOnlyProperty[Boolean])
  /** `asObservable` as JavaFX's `ObservableBooleanValue`, which JavaFX's `BooleanProperty.bind` and `Bindings` take. */
  def asObservableBoolean(using scope: FxScope): ObservableBooleanValue =
    Connections.observable(p, scope, (v: Boolean) => java.lang.Boolean.valueOf(v), BooleanMirror(_))

extension (p: ReadOnlyProperty[Int])
  /** `asObservable` as JavaFX's `ObservableIntegerValue`, an `ObservableValue[Number]`. */
  def asObservableInteger(using scope: FxScope): ObservableIntegerValue =
    Connections.observable(p, scope, (v: Int) => Integer.valueOf(v): Number, IntegerMirror(_))

extension (p: ReadOnlyProperty[Long])
  /** `asObservable` as JavaFX's `ObservableLongValue`, an `ObservableValue[Number]`. */
  def asObservableLong(using scope: FxScope): ObservableLongValue =
    Connections.observable(p, scope, (v: Long) => java.lang.Long.valueOf(v): Number, LongMirror(_))

extension (p: ReadOnlyProperty[Double])
  /** `asObservable` as JavaFX's `ObservableDoubleValue`, an `ObservableValue[Number]`. */
  def asObservableDouble(using scope: FxScope): ObservableDoubleValue =
    Connections.observable(p, scope, (v: Double) => java.lang.Double.valueOf(v): Number, DoubleMirror(_))

extension [T](p: Property[T])
  /** A JavaFX property that the bridge owns and keeps equal to `p` in both directions (24.3). It starts with `p`'s
    * value; a control binds to it with JavaFX's `bind` or `bindBidirectional` and then adopts that value (24.5, rule
    * 1). A value written from JavaFX is written into `p` and not carried back (rule 2); a correction that a listener of
    * `p` makes reaches this property, but not a control bound to it with `bindBidirectional` whose write it corrects:
    * JavaFX's binding ignores changes while it writes (Q-P69). If the write into `p` fails (`p` is bound, a listener
    * of `p` throws), the failure is reported and this property set back to `p`'s value (rule 9); a control bound to it
    * with `bindBidirectional` keeps what it wrote, as for a correction.
    */
  def asFxProperty(using scope: FxScope): javafx.beans.property.Property[T] =
    Connections.twoWay(p, scope, SimpleObjectProperty[T](p.get), (v: T) => v, (f: T) => f)

  /** Makes `p` follow `source` (24.3, rule 7): `p` is bound (9.1) to a property the bridge owns and writes from
    * JavaFX, so a write to `p` throws `BoundPropertyException` while the scope is open; when it ends, `p` is unbound
    * and keeps its last value. A `null` from JavaFX passes unchanged (rule 6). Throws at the call, with nothing
    * connected, if `p` cannot be bound (it is bound already, or takes part in a bidirectional binding).
    */
  def follow(source: ObservableValue[? <: T])(using scope: FxScope): Unit =
    Connections.follow(p, source, scope, (f: T) => f)

extension [T](p: Property[Option[T]])
  /** `asFxProperty` with `None` as `null` and `null` as `None` (24.5, rule 6). */
  def asNullableFxProperty(using scope: FxScope): javafx.beans.property.Property[T] =
    Connections.twoWay(p, scope, SimpleObjectProperty[T](Crossing.orNull(p.get)), Crossing.orNull[T], (f: T) => Option(f))

  /** `follow` with `null` as `None` (24.5, rule 6). */
  def followNullable(source: ObservableValue[? <: T])(using scope: FxScope): Unit =
    Connections.follow(p, source, scope, (f: T) => Option(f))

extension (p: Property[Boolean])
  /** `asFxProperty` as JavaFX's `BooleanProperty`, whose `bindBidirectional` takes JavaFX's `Property[java.lang.Boolean]`
    * (24.3).
    */
  def asFxBooleanProperty(using scope: FxScope): BooleanProperty =
    Connections.twoWay(p, scope, SimpleBooleanProperty(p.get), (v: Boolean) => java.lang.Boolean.valueOf(v),
      (f: java.lang.Boolean) => f != null && f.booleanValue)

  /** `follow` for JavaFX's boolean values; `null` becomes `false`, as in JavaFX's own `BooleanProperty.bind`. */
  def followBoolean(source: ObservableValue[? <: java.lang.Boolean])(using scope: FxScope): Unit =
    Connections.follow(p, source, scope, (f: java.lang.Boolean) => f != null && f.booleanValue)

extension (p: Property[Int])
  /** `asFxProperty` as JavaFX's `IntegerProperty`, a property of `Number` (24.3). */
  def asFxIntegerProperty(using scope: FxScope): IntegerProperty =
    Connections.twoWay(p, scope, SimpleIntegerProperty(p.get), (v: Int) => Integer.valueOf(v): Number,
      (f: Number) => if f == null then 0 else f.intValue)

  /** `follow` for JavaFX's numeric values; `null` becomes 0, as in JavaFX's own `IntegerProperty.bind`. */
  def followInteger(source: ObservableValue[? <: Number])(using scope: FxScope): Unit =
    Connections.follow(p, source, scope, (f: Number) => if f == null then 0 else f.intValue)

extension (p: Property[Long])
  /** `asFxProperty` as JavaFX's `LongProperty`, a property of `Number` (24.3). */
  def asFxLongProperty(using scope: FxScope): LongProperty =
    Connections.twoWay(p, scope, SimpleLongProperty(p.get), (v: Long) => java.lang.Long.valueOf(v): Number,
      (f: Number) => if f == null then 0L else f.longValue)

  /** `follow` for JavaFX's numeric values; `null` becomes 0, as in JavaFX's own `LongProperty.bind`. */
  def followLong(source: ObservableValue[? <: Number])(using scope: FxScope): Unit =
    Connections.follow(p, source, scope, (f: Number) => if f == null then 0L else f.longValue)

extension (p: Property[Double])
  /** `asFxProperty` as JavaFX's `DoubleProperty`, a property of `Number` (24.3). */
  def asFxDoubleProperty(using scope: FxScope): DoubleProperty =
    Connections.twoWay(p, scope, SimpleDoubleProperty(p.get), (v: Double) => java.lang.Double.valueOf(v): Number,
      (f: Number) => if f == null then 0.0 else f.doubleValue)

  /** `follow` for JavaFX's numeric values; `null` becomes 0, as in JavaFX's own `DoubleProperty.bind`. */
  def followDouble(source: ObservableValue[? <: Number])(using scope: FxScope): Unit =
    Connections.follow(p, source, scope, (f: Number) => if f == null then 0.0 else f.doubleValue)

extension [T](l: ReadOnlyListProperty[T])
  /** An unmodifiable JavaFX list that mirrors `l` (24.5, rules 4 and 5): each delivery of `l` is applied to the mirror
    * step by step and reaches JavaFX as one change, which the bridge computes from the steps (24.5, the table; Q-P68);
    * JavaFX's mutators throw `UnsupportedOperationException`. A control that sorts its items in place needs a sort
    * policy that asks the model.
    */
  def asObservableList(using scope: FxScope): ObservableList[T] =
    Connections.list(l, scope)
