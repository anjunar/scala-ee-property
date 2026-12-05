//> using scala 3.9.0

// Evidence E-P12 of docs/ARCHITECTURE.md: the public signatures of section 4 (draft 0.2) and the examples of 4.6
// compile with Scala 3.9.0, on the JVM and on Scala.js. Bodies are `???`: this checks types, variance and overload
// resolution, nothing else.
//
//   scala-cli compile spikes/api-signatures/Api.scala
//   scala-cli compile spikes/api-signatures/Api.scala --js

package com.anjunar.scalaee.property:

  import scala.annotation.implicitNotFound

  trait Observable:
    def onInvalidate(listener: () => Unit): Subscription

  trait Subscription extends AutoCloseable:
    def close(): Unit
    def isClosed: Boolean
    def skipPending(): Unit

  object Subscription:
    val empty: Subscription                       = ???
    def onClose(action: => Unit): Subscription    = ???

  final class Subscriptions extends Subscription:
    def +=(subscription: Subscription): this.type = ???
    def -=(subscription: Subscription): this.type = ???
    def close(): Unit                             = ???
    def isClosed: Boolean                         = ???
    def skipPending(): Unit                       = ???

  trait Equality[-T]:
    def equal(a: T, b: T): Boolean

  object Equality:
    val natural: Equality[Any]      = ???
    val reference: Equality[AnyRef] = ???
    val never: Equality[Any]        = ???

  @implicitNotFound("A tracked read `p()` is only possible inside `computed { ... }`; use `p.get` for an untracked read.")
  sealed trait Tracking

  def computed[T](body: Tracking ?=> T): ReadOnlyProperty[T]                              = ???
  def computedWith[T](equality: Equality[T])(body: Tracking ?=> T): ReadOnlyProperty[T]  = ???

  class PropertyException(message: String) extends IllegalStateException(message)
  final class BoundPropertyException(message: String) extends PropertyException(message)
  final class CycleException(message: String) extends PropertyException(message)
  final class PropagationLimitException(message: String) extends PropertyException(message)

  trait ReadOnlyProperty[+T] extends Observable:
    def get: T
    def apply()(using Tracking): T
    def onChange(listener: (T, T) => Unit): Subscription
    def observe(listener: T => Unit): Subscription
    def map[U](f: T => U): ReadOnlyProperty[U]

  final class Property[T] private () extends ReadOnlyProperty[T]:
    def get: T                                                = ???
    def apply()(using Tracking): T                            = ???
    def onInvalidate(listener: () => Unit): Subscription      = ???
    def onChange(listener: (T, T) => Unit): Subscription      = ???
    def observe(listener: T => Unit): Subscription            = ???
    def map[U](f: T => U): ReadOnlyProperty[U]                = ???
    def set(value: T): Unit                                   = ???
    def modify(f: T => T): Unit                               = ???
    def bind(source: ReadOnlyProperty[T]): Subscription       = ???
    def unbind(): Unit                                        = ???
    def isBound: Boolean                                      = ???
    def bindBidirectional(other: Property[T]): Subscription   = ???
    def bindBidirectional[U](other: Property[U], to: T => U, from: U => T): Subscription = ???

  object Property:
    def apply[T](initial: T): Property[T]                        = ???
    def apply[T](initial: T, equality: Equality[T]): Property[T] = ???
    inline def batch[A](inline body: A): A                       = body

  trait ReadOnlyListProperty[+T] extends Observable:
    def size: Int
    def isEmpty: Boolean
    def apply(index: Int): T
    def apply()(using Tracking): ReadOnlyListProperty[T]
    def iterator: Iterator[T]
    def indexOf[B >: T](element: B): Int
    def contains[B >: T](element: B): Boolean
    def snapshot: Vector[T]
    def asSeq: collection.IndexedSeq[T]
    def onChange(listener: ListChange[T] => Unit): Subscription

  final class ListProperty[T] private () extends ReadOnlyListProperty[T]:
    def size: Int                                               = ???
    def isEmpty: Boolean                                        = ???
    def apply(index: Int): T                                    = ???
    def apply()(using Tracking): ReadOnlyListProperty[T]        = ???
    def iterator: Iterator[T]                                   = ???
    def indexOf[B >: T](element: B): Int                        = ???
    def contains[B >: T](element: B): Boolean                   = ???
    def snapshot: Vector[T]                                     = ???
    def asSeq: collection.IndexedSeq[T]                         = ???
    def onInvalidate(listener: () => Unit): Subscription        = ???
    def onChange(listener: ListChange[T] => Unit): Subscription = ???
    def add(element: T): Unit                                   = ???
    def addAll(elements: IterableOnce[T]): Unit                 = ???
    def insert(index: Int, element: T): Unit                    = ???
    def insertAll(index: Int, elements: IterableOnce[T]): Unit  = ???
    def update(index: Int, element: T): Unit                    = ???
    def removeAt(index: Int): T                                 = ???
    def removeRange(from: Int, until: Int): Unit                = ???
    def remove(element: T): Boolean                             = ???
    def removeIf(p: T => Boolean): Int                          = ???
    def move(from: Int, to: Int): Unit                          = ???
    def sortInPlace()(using Ordering[T]): Unit                  = ???
    def setAll(elements: IterableOnce[T]): Unit                 = ???
    def clear(): Unit                                           = ???

  object ListProperty:
    def apply[T](elements: T*): ListProperty[T]                                                        = ???
    def from[T](elements: IterableOnce[T], equality: Equality[T] = Equality.natural): ListProperty[T] = ???

  trait ReadOnlySetProperty[T] extends Observable:
    def size: Int
    def isEmpty: Boolean
    def contains(element: T): Boolean
    def apply()(using Tracking): ReadOnlySetProperty[T]
    def iterator: Iterator[T]
    def snapshot: Vector[T]
    def toSet: Set[T]
    def asSet: collection.Set[T]
    def onChange(listener: SetChange[T] => Unit): Subscription

  final class SetProperty[T] private () extends ReadOnlySetProperty[T]:
    def size: Int                                              = ???
    def isEmpty: Boolean                                       = ???
    def contains(element: T): Boolean                          = ???
    def apply()(using Tracking): ReadOnlySetProperty[T]        = ???
    def iterator: Iterator[T]                                  = ???
    def snapshot: Vector[T]                                    = ???
    def toSet: Set[T]                                          = ???
    def asSet: collection.Set[T]                               = ???
    def onInvalidate(listener: () => Unit): Subscription       = ???
    def onChange(listener: SetChange[T] => Unit): Subscription = ???
    def add(element: T): Boolean                               = ???
    def addAll(elements: IterableOnce[T]): Unit                = ???
    def remove(element: T): Boolean                            = ???
    def removeAll(elements: IterableOnce[T]): Unit             = ???
    def removeIf(p: T => Boolean): Int                         = ???
    def setAll(elements: IterableOnce[T]): Unit                = ???
    def clear(): Unit                                          = ???

  object SetProperty:
    def apply[T](elements: T*): SetProperty[T]               = ???
    def from[T](elements: IterableOnce[T]): SetProperty[T]   = ???

  trait ReadOnlyMapProperty[K, +V] extends Observable:
    def size: Int
    def isEmpty: Boolean
    def get(key: K): Option[V]
    def apply(key: K): V
    def contains(key: K): Boolean
    def apply()(using Tracking): ReadOnlyMapProperty[K, V]
    def iterator: Iterator[(K, V)]
    def snapshot: collection.immutable.VectorMap[K, V]
    def asMap: collection.Map[K, V]
    def onChange(listener: MapChange[K, V] => Unit): Subscription

  final class MapProperty[K, V] private () extends ReadOnlyMapProperty[K, V]:
    def size: Int                                                 = ???
    def isEmpty: Boolean                                          = ???
    def get(key: K): Option[V]                                    = ???
    def apply(key: K): V                                          = ???
    def contains(key: K): Boolean                                 = ???
    def apply()(using Tracking): ReadOnlyMapProperty[K, V]        = ???
    def iterator: Iterator[(K, V)]                                = ???
    def snapshot: collection.immutable.VectorMap[K, V]            = ???
    def asMap: collection.Map[K, V]                               = ???
    def onInvalidate(listener: () => Unit): Subscription          = ???
    def onChange(listener: MapChange[K, V] => Unit): Subscription = ???
    def put(key: K, value: V): Option[V]                          = ???
    def update(key: K, value: V): Unit                            = ???
    def putAll(entries: IterableOnce[(K, V)]): Unit               = ???
    def remove(key: K): Option[V]                                 = ???
    def removeIf(p: (K, V) => Boolean): Int                       = ???
    def setAll(entries: IterableOnce[(K, V)]): Unit               = ???
    def clear(): Unit                                             = ???

  object MapProperty:
    def apply[K, V](entries: (K, V)*): MapProperty[K, V] = ???
    def from[K, V](entries: IterableOnce[(K, V)], valueEquality: Equality[V] = Equality.natural): MapProperty[K, V] = ???

  final case class ListChange[+T](steps: IndexedSeq[ListStep[T]])(equality: Equality[T]):
    def netRemoved: IndexedSeq[T]  = ???
    def netInserted: IndexedSeq[T] = ???

  enum ListStep[+T]:
    case Inserted(index: Int, elements: IndexedSeq[T])
    case Removed(index: Int, elements: IndexedSeq[T])
    case Replaced(index: Int, oldElements: IndexedSeq[T], newElements: IndexedSeq[T])
    case Moved(from: Int, to: Int)
    case Permuted(from: Int, permutation: IndexedSeq[Int])

  final case class SetChange[T](added: IndexedSeq[T], removed: IndexedSeq[T])
  final case class MapChange[K, +V](steps: IndexedSeq[MapStep[K, V]])

  enum MapStep[K, +V]:
    case Added(key: K, value: V)
    case Removed(key: K, oldValue: V)
    case Replaced(key: K, oldValue: V, newValue: V)

package examples:

  import com.anjunar.scalaee.property.*
  import java.util.Locale

  final class Customer
  final class OrderLine
  trait View:
    def insertRows(i: Int, es: IndexedSeq[OrderLine]): Unit
    def removeRows(i: Int, n: Int): Unit
    def updateRows(i: Int, es: IndexedSeq[OrderLine]): Unit
    def moveRow(from: Int, to: Int): Unit
    def reorder(from: Int, p: IndexedSeq[Int]): Unit
  final class Badge:
    var text = ""

  final class Order:
    val customer = Property[Option[Customer]](None)
    val lines    = ListProperty[OrderLine]()
    val tags     = SetProperty[String]()
    val notes    = MapProperty[Locale, String]()
    private val _total = Property(BigDecimal(0))
    val total: ReadOnlyProperty[BigDecimal] = _total
    val lineCount = computed { lines().size }

  def usage(order: Order, view: View, badge: Badge): Unit =
    val subs = Subscriptions()
    subs += order.lines.onChange { change =>
      change.steps.foreach {
        case ListStep.Inserted(i, es)    => view.insertRows(i, es)
        case ListStep.Removed(i, es)     => view.removeRows(i, es.size)
        case ListStep.Replaced(i, _, es) => view.updateRows(i, es)
        case ListStep.Moved(from, to)    => view.moveRow(from, to)
        case ListStep.Permuted(from, p)  => view.reorder(from, p)
      }
    }
    subs += order.lineCount.observe(n => badge.text = n.toString)
    subs.close()

    val first = Property("John"); val last = Property("Smith")
    val full  = computed { s"${first()} ${last()}" }
    val label = Property("")
    label.bind(full.map(_.toUpperCase))
    val age     = Property(0)
    val ageText = Property("")
    ageText.bindBidirectional(age, to = _.toInt, from = _.toString)

    // variance: read-only exposure without a copy
    val shapes: ReadOnlyListProperty[AnyRef] = order.lines
    val anyTotal: ReadOnlyProperty[Any]      = order.total
    // assignment sugar: list(i) = x and map(k) = v use update
    order.notes(Locale.GERMAN) = "Hallo"
    age.modify(_ + 1)
    val n = Property.batch { first.set("Jane"); 42 }
    // a context function helper
    def initials(using Tracking): String = first().take(1) + last().take(1)
    val badgeText = computed { initials }
    val custom    = computedWith(Equality.reference)(Vector(first()))
    val cleanup   = Subscription.onClose(println("closed"))
    ()
