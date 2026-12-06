package com.anjunar.scalaee.property.policy.tests

import scala.concurrent.{ExecutionContext, Future}
import scala.scalajs.concurrent.JSExecutionContext

/** The platform seam of the conformance program (PP2): where a loader's future completes, and how `main` waits for the
  * scenario that runs after it. On Node.js the future completes in a later turn of the event loop, after `main` has
  * returned; Node.js stays until it has.
  */
object Platform:
  given later: ExecutionContext = JSExecutionContext.queue

  def finish(last: Future[Unit]): Unit = ()
