package example

// Scala 3.10.1 crashes in `scala.compiletime.testing.typeCheckErrors` (MUnit's `compileErrors`) on a snippet that
// implements ReadOnlyProperty outside the core, so that its package-private abstract member `node` is missing:
// StringIndexOutOfBoundsException ("Range [0, <offset of the call in this file>) out of bounds for length <length of
// the snippet>") in RefChecks.addMissingMethodsActionPatch, which builds the "add missing methods" code action with an
// offset of the enclosing file on the snippet's text. Braces and indentation syntax both crash. Scala 3.9.0 returns the
// errors as values. A stand-alone trait with a package-private member, in one file, did not reproduce the crash.
// Found by phase 1's negative compile tests (docs/phase1/report.md section 10, E-P20).
//
// Run (PowerShell), from the repository root:
//   scala-cli run -S 3.9.0  core/src/main/scala spikes/scala-next-typecheckerrors/ReproCore.scala
//   scala-cli run -S 3.10.1 core/src/main/scala spikes/scala-next-typecheckerrors/ReproCore.scala
object ReproCore:
  def main(args: Array[String]): Unit =
    val tracking = scala.compiletime.testing.typeCheckErrors("new com.anjunar.scalaee.property.Tracking {}")
    println("Tracking: " + tracking.map(_.message).mkString("; "))
    val braces = scala.compiletime.testing.typeCheckErrors(
      "new com.anjunar.scalaee.property.ReadOnlyProperty[Int] { def get: Int = 1 }"
    )
    println("ReadOnlyProperty, braces: " + braces.map(_.message).mkString("; "))
    val indented = scala.compiletime.testing.typeCheckErrors("""
      new com.anjunar.scalaee.property.ReadOnlyProperty[Int]:
        def get: Int = 1
    """)
    println("ReadOnlyProperty, indented: " + indented.map(_.message).mkString("; "))
