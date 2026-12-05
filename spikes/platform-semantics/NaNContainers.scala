//> using scala 3.9.0

// Evidence E-P2, part 8: NaN inside containers and as set elements or map keys, as the independent review of draft
// 0.1 found. `natural` is the proposed Equality.natural (== with NaN equal to NaN at the top level only).
//
//   scala-cli run spikes/platform-semantics/NaNContainers.scala            (and --js, --native, native image)

import scala.collection.mutable

def isNaN(x: Any): Boolean = x match
  case d: Double => d.isNaN
  case f: Float  => f.isNaN
  case _         => false

def natural[T](a: T, b: T): Boolean = a == b || (isNaN(a) && isNaN(b))

@main def nanContainers(): Unit =
  val platform =
    if 1.0.toString == "1" then "scala-js"
    else s"vm=${System.getProperty("java.vm.name", "?")}"
  println(s"platform $platform")
  println(s"natural(NaN, NaN)                   = ${natural(Double.NaN, Double.NaN)}")
  println(s"natural(Some(NaN), Some(NaN))       = ${natural(Some(Double.NaN), Some(Double.NaN))}")
  println(s"natural(List(NaN), List(NaN))       = ${natural(List(Double.NaN), List(Double.NaN))}")
  println(s"natural(Map(a->NaN), Map(a->NaN))   = ${natural(Map("a" -> Double.NaN), Map("a" -> Double.NaN))}")
  val set = mutable.LinkedHashSet.empty[Any]
  set.add(Double.NaN); set.add(Double.NaN)
  println(s"LinkedHashSet add(NaN) twice: size=${set.size} contains=${set.contains(Double.NaN)} remove=${set.remove(Double.NaN)}")
  val map = mutable.LinkedHashMap.empty[Any, String]
  map.put(Double.NaN, "a"); map.put(Double.NaN, "b")
  println(s"LinkedHashMap put(NaN) twice: size=${map.size} get=${map.get(Double.NaN)}")
  val linked = mutable.LinkedHashMap.from((0 until 10).map(i => s"k$i" -> i))
  linked.remove("k3"); linked.put("k3", 3)
  println(s"LinkedHashMap order after remove+put k3: ${linked.keysIterator.mkString(" ")}")
