package example

// The same class as ReproCore's snippet, compiled normally: Scala 3.10.1 reports the missing member and does not crash
// (the crash is in typeCheckErrors' code action, not in the check). This file must not compile.
// Run (PowerShell): scala-cli compile -S 3.10.1 core/src/main/scala spikes/scala-next-typecheckerrors/Outside.scala
object Outside:
  val r = new com.anjunar.scalaee.property.ReadOnlyProperty[Int]:
    def get: Int = 1
