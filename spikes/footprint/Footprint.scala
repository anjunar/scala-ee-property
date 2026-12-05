//> using scala 3.9.0
//> using dep org.openjdk.jol:jol-core:0.17
//> using javaOpt -Djol.magicFieldOffset=true

// Evidence E-P3 of docs/ARCHITECTURE.md: memory per property for candidate layouts, and allocation per write on the
// hot path of a candidate scalar property. HotSpot only (JOL); the numbers ground the budgets of section 17.
//
//   scala-cli run spikes/footprint/Footprint.scala
//   scala-cli run spikes/footprint/Footprint.scala --java-opt -XX:+UseCompactObjectHeaders
//
// The classes below are layouts and a minimal write path, not the framework.

import org.openjdk.jol.info.{ClassLayout, GraphLayout}
import org.openjdk.jol.vm.VM
import scala.collection.mutable

// Candidate layouts ---------------------------------------------------------------------------------------------------
final class TwoRefs(var value: AnyRef, var ext: AnyRef)                        // value + everything rare in one object
final class ThreeRefs(var value: AnyRef, var observers: AnyRef, var binding: AnyRef)
final class TwoRefsInt(var value: AnyRef, var ext: AnyRef, var flags: Int)
final class DoubleSlot(var value: Double, var ext: AnyRef)                     // a primitive specialisation
final class IntSlot(var value: Int, var ext: AnyRef)
final class ListSlot(var elements: Array[AnyRef], var size: Int, var ext: AnyRef) // own array, null while empty

// The layout of scalajs-ui's Property (ui.core.state.Property): value, eager listener buffer, owner, default value
final class UiPropertyLayout(var value: AnyRef):
  val listeners                      = mutable.ArrayBuffer.empty[AnyRef => Unit]
  var disposableOwner: AnyRef | Null = null
  var defaultValue: AnyRef           = value

// A candidate write path: observers allocated lazily, no event object, no snapshot copy ---------------------------
trait ChangeObserver[-T]:
  def changed(oldValue: T, newValue: T): Unit

final class Candidate[T](private var value: T):
  private var observer: ChangeObserver[T] | Null = null // one observer suffices to measure the path
  def get: T = value
  def set(newValue: T): Unit =
    val old = value
    if !(old == newValue) then
      value = newValue
      val o = observer
      if o != null then o.changed(old, newValue)
  def observe(o: ChangeObserver[T]): Unit = observer = o

object Alloc:
  private val bean = java.lang.management.ManagementFactory.getThreadMXBean.asInstanceOf[com.sun.management.ThreadMXBean]
  def bytes(): Long = bean.getThreadAllocatedBytes(Thread.currentThread().threadId())

@main def footprint(): Unit =
  println(s"vm: ${System.getProperty("java.vm.name")} ${System.getProperty("java.version")}")
  println(s"compact object headers: ${java.lang.management.ManagementFactory.getRuntimeMXBean.getInputArguments.contains("-XX:+UseCompactObjectHeaders")}")
  def shallow(label: String, o: AnyRef): Unit = println(f"  shallow $label%-52s ${VM.current().sizeOf(o)}%4d B")
  def deep(label: String, o: AnyRef): Unit    = println(f"  deep    $label%-52s ${GraphLayout.parseInstance(o).totalSize()}%4d B")

  println("Scalar layouts (value not counted unless stated)")
  shallow("TwoRefs (value, ext)", TwoRefs(null, null))
  shallow("ThreeRefs (value, observers, binding)", ThreeRefs(null, null, null))
  shallow("TwoRefsInt (value, ext, flags)", TwoRefsInt(null, null, 0))
  shallow("DoubleSlot (double, ext)", DoubleSlot(0.0, null))
  shallow("IntSlot (int, ext)", IntSlot(0, null))
  shallow("java.lang.Double (box)", java.lang.Double.valueOf(1.5))
  shallow("java.lang.Integer (box)", java.lang.Integer.valueOf(1000))
  deep("UiPropertyLayout with \"\" (scalajs-ui Property)", UiPropertyLayout(""))
  println("Collection layouts, empty")
  shallow("ListSlot (array, size, ext)", ListSlot(null, 0, null))
  deep("mutable.ArrayBuffer.empty", mutable.ArrayBuffer.empty[AnyRef])
  deep("new mutable.ArrayBuffer(0)", new mutable.ArrayBuffer[AnyRef](0))
  deep("mutable.LinkedHashSet.empty", mutable.LinkedHashSet.empty[AnyRef])
  deep("mutable.HashSet.empty", mutable.HashSet.empty[AnyRef])
  deep("mutable.LinkedHashMap.empty", mutable.LinkedHashMap.empty[AnyRef, AnyRef])
  deep("mutable.HashMap.empty", mutable.HashMap.empty[AnyRef, AnyRef])
  deep("java.util.ArrayList()", new java.util.ArrayList[AnyRef]())
  println("Listener objects")
  val captured = new Object
  val fn2: (AnyRef, AnyRef) => Unit = (a, b) => if a eq captured then println(b)
  shallow("Function2 lambda capturing one reference", fn2)

  // Allocation per write ----------------------------------------------------------------------------------------------
  println("Allocation per set (after warm-up; 10,000,000 writes)")
  val n = 10_000_000
  def measure(label: String)(body: Int => Unit): Unit =
    var i = 0
    while i < 2 * n do { body(i); i += 1 } // warm-up
    val before = Alloc.bytes()
    i = 0
    while i < n do { body(i); i += 1 }
    val after = Alloc.bytes()
    println(f"  $label%-60s ${(after - before).toDouble / n}%6.2f B/set")

  var sink = 0L
  val noObs = Candidate[Int](0)
  measure("Property[Int], no observer, values 0..1 (Integer cache)")(i => noObs.set(i & 1))
  val withObs = Candidate[Int](0)
  withObs.observe((o, nv) => sink += nv)
  measure("Property[Int], one observer, values 0..1 (Integer cache)")(i => withObs.set(i & 1))
  val big = Candidate[Int](0)
  measure("Property[Int], no observer, values 1000..1001 (boxed)")(i => big.set(1000 + (i & 1)))
  val dbl = Candidate[Double](0.0)
  measure("Property[Double], no observer (boxed)")(i => dbl.set((i & 1).toDouble))
  val str = Candidate[String]("a")
  val strs = Array("a", "b")
  measure("Property[String], one observer")({ str.observe((o, nv) => sink += nv.length); i => str.set(strs(i & 1)) })
  val same = Candidate[String]("a")
  same.observe((o, nv) => sink += 1)
  measure("Property[String], one observer, equal value (suppressed)")(i => same.set("a"))
  println(s"  (sink $sink)")
