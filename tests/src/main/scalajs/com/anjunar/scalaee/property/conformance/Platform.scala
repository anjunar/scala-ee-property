package com.anjunar.scalaee.property.conformance

/** Platform seam of the conformance program: Scala.js has one thread, so a hand-off runs inline (16.3). */
object Platform:
  val hasThreads: Boolean = false

  def onFreshThread(body: => Unit): Unit = body
