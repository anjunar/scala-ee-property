//> using scala 3.9.0
//> using dep org.scala-js:scalajs-weakreferences_sjs1_2.13:1.0.0
//> using jsEsVersionStr es2021

// Evidence E-P2, part 3b: WeakReference on Scala.js with the separate library scalajs-weakreferences and an
// ECMAScript 2021 target (WeakRef), as the independent review of draft 0.1 found.
//
//   scala-cli run spikes/platform-semantics/weakref/WeakRefLib.scala --js

final class Referent

@main def weakRefLib(): Unit =
  val referent = Referent()
  val weak     = new java.lang.ref.WeakReference(referent)
  println(s"get-while-reachable=${weak.get() eq referent}")
