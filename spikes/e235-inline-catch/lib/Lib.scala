// Phase 5, E-P49: which form of a catch-all inside an inline method makes Scala 3.10 warn (E235) in the caller's
// build when the library is compiled separately, and which form makes 3.9 warn. Run: spikes/e235-inline-catch/run.ps1.
package lib

import scala.annotation.nowarn

object Ctx:
  def fail(t: Throwable): Nothing = throw t
  val rethrow: PartialFunction[Throwable, Nothing] = { case t: Throwable => fail(t) }

object B:
  // 1: as the core does it
  inline def v1[A](inline body: A): A =
    try body
    catch case t: Throwable => Ctx.fail(t)

  // 2: untyped catch-all pattern
  inline def v2[A](inline body: A): A =
    try body
    catch case t => Ctx.fail(t)

  // 3: a handler expression defined outside the inline method
  inline def v3[A](inline body: A): A =
    try body
    catch Ctx.rethrow

  // 4: @nowarn on the inline method
  @nowarn("id=E235")
  inline def v4[A](inline body: A): A =
    try body
    catch case t: Throwable => Ctx.fail(t)

  // 5: @nowarn on the expression
  inline def v5[A](inline body: A): A =
    (try body
    catch case t: Throwable => Ctx.fail(t)): @nowarn("id=E235")
