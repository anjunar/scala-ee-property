//> using scala 3.9.0

// Evidence E-P2, part 3: does java.lang.ref.WeakReference link on Scala.js? (It would be needed for weak listeners.)
//
//   scala-cli run spikes/platform-semantics/weakref/WeakRef.scala --js
//   scala-cli run spikes/platform-semantics/weakref/WeakRef.scala --js --js-version 1.23.0

final class Referent

@main def weakRef(): Unit =
  val referent = Referent()
  val weak     = new java.lang.ref.WeakReference(referent)
  println(s"get-while-reachable=${weak.get() eq referent}")
