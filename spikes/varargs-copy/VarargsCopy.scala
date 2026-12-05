//> using scala 3.9.0
// Phase 6 review, F9 (docs/phase6/report.md, section 15; E-P66): does a varargs method keep the caller's array when it
// turns its argument into an immutable IndexedSeq? `PropertyPath.fromSteps(root, array*)` must not, since a path is
// immutable. Three ways, on each platform; the caller changes its array after the call.

final case class Step(name: String)

object VarargsCopy:
  def viaToIndexedSeq(steps: Step*): IndexedSeq[Step] = steps.toIndexedSeq
  def viaVectorFrom(steps: Step*): IndexedSeq[Step]   = Vector.from(steps)
  def viaToArray(steps: Step*): IndexedSeq[Step]      = scala.collection.immutable.ArraySeq.unsafeWrapArray(steps.toArray)

  private def check(label: String, call: Array[Step] => IndexedSeq[Step]): Unit =
    val array = Array(Step("a"), Step("b"))
    val seq   = call(array)
    array(0) = Step("changed")
    println(s"$label: ${if seq.head.name == "a" then "a copy" else "the caller's array"} (${seq.getClass.getSimpleName})")

  def main(args: Array[String]): Unit =
    println(s"platform: ${System.getProperty("java.vm.name", "unknown")}")
    check("steps.toIndexedSeq", a => viaToIndexedSeq(a*))
    check("Vector.from(steps)", a => viaVectorFrom(a*))
    check("ArraySeq.unsafeWrapArray(steps.toArray)", a => viaToArray(a*))
