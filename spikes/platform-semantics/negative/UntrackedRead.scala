//> using scala 3.9.0

// Evidence E-P2, negative case: a tracked read outside `computed` must not compile, and the message must say why.
// Expected: compilation fails with the @implicitNotFound text of Tracker.
//
//   scala-cli compile spikes/platform-semantics/negative/UntrackedRead.scala

import scala.annotation.implicitNotFound

@implicitNotFound("A tracked read `p()` is only possible inside `computed { ... }`; use `p.get` for an untracked read.")
final class Tracker

final class Cell[T](var value: T):
  def get: T                       = value
  def apply()(using t: Tracker): T = value

@main def untracked(): Unit =
  val name = Cell("John")
  println(name()) // must not compile
