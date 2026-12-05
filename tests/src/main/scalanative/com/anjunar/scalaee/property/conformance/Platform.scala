package com.anjunar.scalaee.property.conformance

/** Platform seam of the conformance program: threads exist here. */
object Platform:
  val hasThreads: Boolean = true

  /** Runs `body` on a fresh thread and waits for it; the start and the join establish happens-before (16.1). */
  def onFreshThread(body: => Unit): Unit =
    var failure: Throwable = null
    val t = new Thread(() => try body catch { case e: Throwable => failure = e })
    t.start()
    t.join()
    if failure != null then throw failure
