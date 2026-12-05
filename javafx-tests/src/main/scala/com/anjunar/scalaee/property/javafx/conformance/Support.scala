package com.anjunar.scalaee.property.javafx.conformance

import java.util.ArrayList

import scala.collection.mutable.ArrayBuffer
import scala.jdk.CollectionConverters.*

import javafx.beans.InvalidationListener
import javafx.beans.value.{ChangeListener, ObservableValue}
import javafx.collections.{ListChangeListener, ObservableList}

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.javafx.FxScope

/** A failure thrown on purpose by a scenario. */
final class Boom(val id: Int) extends RuntimeException(s"boom $id")

/** The event log of one scenario (docs/ARCHITECTURE.md 22.2, 24.7): numbered lines. A line containing FAIL is an
  * expectation that was not met.
  */
final class Log:
  private var n = 0
  def apply(s: String): Unit =
    n += 1
    println(s"#$n $s")

  def check(ok: Boolean, what: String): Unit = apply(if ok then s"ok: $what" else s"FAIL: $what")

/** Values without platform-dependent formatting. */
object Fmt:
  def apply(v: Any): String = v match
    case null                  => "null"
    case s: String             => "\"" + s + "\""
    case Some(x)               => s"Some(${apply(x)})"
    case None                  => "None"
    case l: java.util.List[?]  => l.asScala.map(apply).mkString("[", ", ", "]")
    case s: collection.Seq[?]  => s.map(apply).mkString("[", ", ", "]")
    case t: Throwable          => Ex(t)
    case other                 => other.toString

/** Names of throwables without class names of the platform's library or messages. */
object Ex:
  def name(t: Throwable): String = t match
    case _: BoundPropertyException          => "BoundPropertyException"
    case _: PropertyException               => "PropertyException"
    case b: Boom                            => s"Boom(${b.id})"
    case _: UnsupportedOperationException   => "UnsupportedOperationException"
    case _: IllegalStateException           => "IllegalStateException"
    case _: IllegalArgumentException        => "IllegalArgumentException"
    case _: NullPointerException            => "NullPointerException"
    case _: RuntimeException                => "RuntimeException"
    case _                                  => "Throwable"

  def apply(t: Throwable): String =
    val s = t.getSuppressed
    if s.isEmpty then name(t) else name(t) + s.map(name).mkString(" suppressed=[", ", ", "]")

  /** The name of what `body` throws, or "no exception". */
  def of(body: => Any): String =
    try
      body
      "no exception"
    catch case t: Throwable => apply(t)

/** A scope whose reports go to the log. */
def scopeFor(log: Log): FxScope & AutoCloseable = FxScope.manual(e => log(s"report: ${Ex(e)}"))

/** Logs the change listener calls of a JavaFX value. */
def logChanges[T](log: Log, label: String, v: ObservableValue[T]): ChangeListener[T] =
  val l: ChangeListener[T] = (_, o, n) => log(s"$label changed ${Fmt(o)} -> ${Fmt(n)}")
  v.addListener(l)
  l

/** Logs the invalidation listener calls of a JavaFX value without reading it. */
def logInvalidations(log: Log, label: String, v: ObservableValue[?]): InvalidationListener =
  val l: InvalidationListener = _ => log(s"$label invalidated")
  v.addListener(l)
  l

/** JavaFX's list changes: rendered, counted and applied to a copy kept only from the changes. */
final class ListWatch[T](log: Log, label: String, list: ObservableList[T]):
  val copy: ArrayList[T] = new ArrayList[T](list)
  var changes            = 0
  private val listener = new ListChangeListener[T]:
    def onChanged(c: ListChangeListener.Change[? <: T]): Unit =
      changes += 1
      log(s"$label change ${ListWatch.render(c)}")
      ListWatch.applyTo(copy, c)
  list.addListener(listener)

  def remove(): Unit = list.removeListener(listener)

object ListWatch:
  /** One JavaFX change, sub-change by sub-change. */
  def render[T](c: ListChangeListener.Change[? <: T]): String =
    val parts = ArrayBuffer.empty[String]
    while c.next() do
      if c.wasPermutated then
        parts += s"permuted ${c.getFrom}..${c.getTo} to " + (c.getFrom until c.getTo).map(c.getPermutation).mkString("[", ",", "]")
      else if c.wasUpdated then parts += s"updated ${c.getFrom}..${c.getTo}"
      else
        val b = new StringBuilder(s"at ${c.getFrom}")
        if c.wasRemoved then b ++= s" removed ${Fmt(c.getRemoved)}"
        if c.wasAdded then b ++= s" added ${Fmt(c.getAddedSubList)}"
        parts += b.toString
    c.reset()
    parts.mkString("{", "; ", "}")

  /** Applies one JavaFX change to `target`, as a consumer of `ListChangeListener` does. */
  def applyTo[T](target: java.util.List[T], c: ListChangeListener.Change[? <: T]): Unit =
    while c.next() do
      if c.wasPermutated then
        val from = c.getFrom
        val old  = new ArrayList[T](target.subList(from, c.getTo))
        var i    = from
        while i < c.getTo do
          target.set(c.getPermutation(i), old.get(i - from))
          i += 1
      else if !c.wasUpdated then
        if c.wasRemoved then target.subList(c.getFrom, c.getFrom + c.getRemovedSize).clear()
        if c.wasAdded then target.addAll(c.getFrom, c.getAddedSubList)
    c.reset()

/** Runs `body` on a second thread and waits for it. */
def onOtherThread(name: String)(body: => Unit): Unit =
  val t = new Thread(() => body, name)
  t.start()
  t.join()
