//> using scala 3.9.0

// Evidence E-P2 of docs/ARCHITECTURE.md: the platform facts the core relies on, printed as lines that are compared
// across the JVM, a GraalVM native image, Scala.js on Node.js and Scala Native.
//
//   scala-cli run spikes/platform-semantics/PlatformSemantics.scala
//   scala-cli run spikes/platform-semantics/PlatformSemantics.scala --js
//   scala-cli run spikes/platform-semantics/PlatformSemantics.scala --native
//   scala-cli package spikes/platform-semantics/PlatformSemantics.scala --native-image -o target/semantics -- --no-fallback-free
//
// Nothing here is the framework: `Tracker` and `computed` exist only to show that dependency tracking through a
// context function compiles and runs on every platform without a global or thread-local variable.

import scala.annotation.implicitNotFound
import scala.collection.mutable
import scala.util.control.NonFatal

// --- 1. Generic equality, as a property's `set` would compare values of an unknown type T -------------------------
def eqOp[T](a: T, b: T): Boolean     = a == b
def eqMethod[T](a: T, b: T): Boolean = if a.asInstanceOf[AnyRef] eq null then b.asInstanceOf[AnyRef] eq null else a.asInstanceOf[AnyRef].equals(b)
def eqIdentity[T](a: T, b: T): Boolean = a.asInstanceOf[AnyRef] eq b.asInstanceOf[AnyRef]

// --- 5. Dependency tracking through a context function ------------------------------------------------------------
@implicitNotFound("A tracked read `p()` is only possible inside `computed { ... }`; use `p.get` for an untracked read.")
final class Tracker:
  val reads = mutable.ArrayBuffer.empty[String]

final class Cell[T](val name: String, var value: T):
  def get: T                         = value
  def apply()(using t: Tracker): T   = { t.reads += name; value }

def computed[T](body: Tracker ?=> T): (T, Seq[String]) =
  given t: Tracker = Tracker()
  val v = body
  (v, t.reads.toSeq)

final class Plain(val n: Int) // identity hash code, no equals override

@main def platformSemantics(): Unit =
  val platform =
    if 1.0.toString == "1" then "scala-js"
    else s"vm=${System.getProperty("java.vm.name", "?")} imagecode=${System.getProperty("org.graalvm.nativeimage.imagecode", "-")}"
  println(s"platform $platform")

  def row(label: String, a: Any, b: Any): Unit =
    println(f"  $label%-26s ==: ${eqOp(a, b)}%-5s equals: ${eqMethod(a, b)}%-5s eq: ${eqIdentity(a, b)}")
  println("1. equality of values of a generic type")
  row("NaN, NaN", Double.NaN, Double.NaN)
  row("0.0, -0.0", 0.0, -0.0)
  row("1 (Int), 1.0 (Double)", 1, 1.0)
  row("1 (Int), 1L (Long)", 1, 1L)
  row("'a', 97", 'a', 97)
  row("BigDecimal(1), 1", BigDecimal(1), 1)
  row("1000 (Int), 1000 (Int)", 1000, 1000)
  row("\"ab\", \"a\"+\"b\"", "ab", "a" + "b".toString)
  row("Array(1), Array(1)", Array(1), Array(1))
  row("Vector(1), List(1)", Vector(1), List(1))
  row("null, null", null, null)

  println("2. java.lang.ThreadLocal")
  val tl = new ThreadLocal[String]:
    override def initialValue(): String = "initial"
  val before = tl.get()
  tl.set("set")
  println(s"  initial=$before after-set=${tl.get()}")

  println("3. java.lang.ref.WeakReference: see weakref/WeakRef.scala (does not link on Scala.js)")
  val referent = new Plain(1)

  println("4. iteration order of ten objects with identity hash codes")
  val objects = (0 until 10).map(Plain(_))
  val hashed  = mutable.HashSet.from(objects)
  val linked  = mutable.LinkedHashSet.from(objects)
  println(s"  HashSet       ${hashed.iterator.map(_.n).mkString(" ")}")
  println(s"  LinkedHashSet ${linked.iterator.map(_.n).mkString(" ")}")

  println("5. dependency tracking through a context function")
  val first = Cell("first", "John")
  val last  = Cell("last", "Smith")
  val (full, reads) = computed { s"${first()} ${last()}" }
  println(s"  value=$full reads=${reads.mkString(",")}")
  val (cond, condReads) = computed { if first().isEmpty then "?" else last() }
  println(s"  conditional value=$cond reads=${condReads.mkString(",")}")

  println("6. exceptions: addSuppressed, NonFatal")
  val primary = IllegalStateException("first listener")
  primary.addSuppressed(IllegalArgumentException("second listener"))
  println(s"  suppressed=${primary.getSuppressed.map(_.getMessage).mkString(",")} nonFatal=${NonFatal(primary)}")

  println("7. identityHashCode is stable for one object")
  val h1 = System.identityHashCode(referent)
  println(s"  stable=${h1 == System.identityHashCode(referent)}")
