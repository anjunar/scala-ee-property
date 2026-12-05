package com.anjunar.scalaee.property.javafx

/** The owner of the bridge's connections (docs/ARCHITECTURE.md 24.4): the smallest contract between the bridge and a
  * UI library's lifecycle. Every adapter takes its owner as a context parameter and hands it the teardown of its
  * connection; when the owner ends, it ends what it owns, and the adapter keeps the value of its last delivery.
  *
  * An application writes the instance for its UI library; for `scala-jfx` it is four lines (24.4). `FxScope.manual` is
  * a scope for tests and for JavaFX code without a UI library.
  */
trait FxScope:
  /** Takes over the teardown of one connection. The owner calls `unsubscribe()` when it ends; a second call does
    * nothing.
    */
  def own(subscription: javafx.util.Subscription): Unit

  /** Throws unless called on the owner's thread. The bridge calls it when a connection is made and before each
    * crossing between the two models; its exception is not reported but thrown, to reach the writer (24.4, 24.5 rule
    * 9).
    */
  def checkThread(): Unit

  /** Receives an exception caught where one model calls the other (24.5, rule 9). */
  def report(error: Throwable): Unit

object FxScope:
  /** A scope for tests and for JavaFX code without a UI library: `close()` ends what it owns, in reverse order, and
    * rethrows the first failure with the others suppressed; what it is given after `close()` is ended at once. Its
    * thread is the one that created it; `checkThread()` throws `IllegalStateException` on any other.
    */
  def manual(report: Throwable => Unit): FxScope & AutoCloseable = new Manual(report)

  private final class Manual(reportTo: Throwable => Unit) extends FxScope, AutoCloseable:
    private val owner                                   = Thread.currentThread()
    private var owned: Array[javafx.util.Subscription] = new Array[javafx.util.Subscription](4)
    private var count                                   = 0
    private var closed                                  = false

    def own(subscription: javafx.util.Subscription): Unit =
      if subscription == null then throw NullPointerException("subscription")
      if closed then subscription.unsubscribe()
      else
        if count == owned.length then
          val grown = new Array[javafx.util.Subscription](count * 2)
          System.arraycopy(owned, 0, grown, 0, count)
          owned = grown
        owned(count) = subscription
        count += 1

    def checkThread(): Unit =
      val current = Thread.currentThread()
      if current ne owner then
        throw IllegalStateException(
          s"FxScope.manual: used on thread \"${current.getName}\", but it belongs to \"${owner.getName}\" (24.4)"
        )

    def report(error: Throwable): Unit = reportTo(error)

    def close(): Unit =
      checkThread()
      if !closed then
        closed = true
        var first: Throwable = null
        var i                = count - 1
        while i >= 0 do
          val s = owned(i)
          owned(i) = null
          try s.unsubscribe()
          catch
            case t: Throwable =>
              if Crossing.fatal(t) then throw t
              if first == null then first = t
              else if first ne t then first.addSuppressed(t)
          i -= 1
        count = 0
        if first != null then throw first

    override def toString: String = s"FxScope.manual(owns $count${if closed then ", closed" else ""})"
