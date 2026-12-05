package com.anjunar.scalaee.property.bench.reference

import scala.collection.mutable
import scala.util.DynamicVariable

// The comparison baseline of 17.4: the scalar properties of `scalajs-ui` as they are today, ported to the JVM for
// reference (phase 5). A copy of `scalajs-ui/scala/scalajs-ui-core/src/main/scala-3/ui/core/state/` at 65e5fa3
// (`Property.scala`, `ReadOnlyProperty.scala`, `WritableProperty.scala`, `Disposable.scala`,
// `CompositeDisposable.scala`), read-only. Changes: the package; the types renamed with the prefix `Ui`, so that they
// cannot be confused with the core's; `map` and `flatMap` of `ReadOnlyProperty` and the factory `owned` left out, since
// no benchmark uses them; one doc comment and one line comment dropped. The method bodies are unchanged. `ListProperty`
// is built on `js.Array` and is not ported.

trait UiDisposable {
  def dispose(): Unit
}

object UiDisposable {
  val empty: UiDisposable = new UiDisposable {
    def dispose(): Unit = ()
  }

  def apply(run: => Unit): UiDisposable = new UiDisposable {
    private var disposed = false

    def dispose(): Unit =
      if (!disposed) {
        disposed = true
        run
      }
  }
}

final class UiCompositeDisposable extends UiDisposable {
  private val items    = mutable.ArrayBuffer.empty[UiDisposable]
  private var disposed = false

  def add(disposable: UiDisposable): Unit =
    if (disposed) disposable.dispose()
    else items += disposable

  def remove(disposable: UiDisposable): Unit = items -= disposable

  def dispose(): Unit =
    if (!disposed) {
      disposed = true
      val current = items.toSeq
      items.clear()
      var firstFailure: Throwable | Null = null
      current.foreach { disposable =>
        try disposable.dispose()
        catch {
          case error: Throwable =>
            if (firstFailure == null) firstFailure = error
        }
      }
      if (firstFailure != null) throw firstFailure
    }
}

trait UiReadOnlyProperty[V] {

  def get: V

  def observe(observer: V => Unit): UiDisposable

  def observeWithoutInitial(observer: V => Unit): UiDisposable
}

trait UiWritableProperty[V] extends UiReadOnlyProperty[V] {
  def set(value: V): Unit
  def setAlways(value: V): Unit
}

final class UiProperty[T](private var value: T) extends UiWritableProperty[T] {

  private val listeners                                     = mutable.ArrayBuffer.empty[T => Unit]
  private var disposableOwner: UiCompositeDisposable | Null = null
  private var defaultValue: T                               = value

  override def get: T =
    value

  def registerDisposableOwner(owner: UiCompositeDisposable): this.type = {
    disposableOwner = owner
    this
  }

  private[reference] def autoRegister(disposable: UiDisposable): Unit =
    if (disposableOwner != null) {
      disposableOwner.add(disposable)
    }

  private[reference] def hasSameDisposableOwnerAs(other: UiProperty[?]): Boolean =
    disposableOwner != null && disposableOwner.eq(other.disposableOwner)

  def set(newValue: T): Unit =
    if (newValue != value) {
      setAlways(newValue)
    }

  def setDefault(newValue: T): Unit =
    if (newValue != defaultValue) {
      defaultValue = newValue
    }

  def isDirty: Boolean = value != defaultValue

  def reset(): Unit =
    set(defaultValue)

  def setAlways(newValue: T): Unit = {
    UiProperty.withPropagation { propagation =>
      if (propagation.active.contains(this)) {
        throw new IllegalStateException(
          "Property propagation cycle detected while notifying observers."
        )
      }

      propagation.active += this
      try {
        value = newValue
        listeners.toVector.foreach(listener =>
          UiProperty.withPropagation(propagation)(listener(newValue))
        )
      } finally {
        propagation.active -= this
      }
    }
  }

  override def observe(listener: T => Unit): UiDisposable =
    subscribe(listener, notifyInitial = true)

  override def observeWithoutInitial(listener: T => Unit): UiDisposable =
    subscribe(listener, notifyInitial = false)

  private def subscribe(listener: T => Unit, notifyInitial: Boolean): UiDisposable = {
    var active = true
    // Another listener can dispose this subscription during the same notification snapshot.
    val guarded: T => Unit = next => if (active) listener(next)
    listeners += guarded
    val subscription = UiDisposable {
      active = false
      listeners -= guarded
    }
    if (notifyInitial) {
      try guarded(value)
      catch {
        case error: Throwable =>
          subscription.dispose()
          throw error
      }
    }
    subscription
  }

  override def toString: String =
    s"Property($get)"

}

object UiProperty {

  private final class Propagation {
    val active = mutable.HashSet.empty[UiProperty[?]]
  }

  private val propagationContext = new DynamicVariable[Propagation | Null](null)

  private def withPropagation[T](body: Propagation => T): T = {
    val propagation = Option(propagationContext.value).getOrElse(new Propagation())
    withPropagation(propagation)(body(propagation))
  }

  private def withPropagation[T](propagation: Propagation)(body: => T): T = {
    propagationContext.withValue(propagation)(body)
  }

  def apply[T](value: T): UiProperty[T] =
    new UiProperty[T](value)

  def subscribeBidirectional[T](a: UiProperty[T], b: UiProperty[T]): UiDisposable = {
    if (a.eq(b)) return () => ()

    b.set(a.get)

    var settingA = false
    var settingB = false

    val da = a.observe { value =>
      if (!settingA) {
        settingB = true
        try b.set(value)
        finally settingB = false
      }
    }

    val db = b.observe { value =>
      if (!settingB) {
        settingA = true
        try a.set(value)
        finally settingA = false
      }
    }

    val composite = new UiCompositeDisposable()
    composite.add(da)
    composite.add(db)
    a.autoRegister(composite)
    if ((b ne a) && !a.hasSameDisposableOwnerAs(b)) {
      b.autoRegister(composite)
    }
    composite
  }

}
