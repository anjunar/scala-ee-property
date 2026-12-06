package com.anjunar.scalaee.property.policy.tests

import scala.concurrent.duration.Duration
import scala.concurrent.{Await, ExecutionContext, Future}

/** The platform seam of the conformance program (PP2): where a loader's future completes, and how `main` waits for the
  * scenario that runs after it. On the JVM a pool thread completes it and `main` waits.
  */
object Platform:
  given later: ExecutionContext = ExecutionContext.global

  def finish(last: Future[Unit]): Unit = Await.result(last, Duration(60, "s"))
