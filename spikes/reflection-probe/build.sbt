// Reflection probe for the Scala EE Property architecture document (evidence E-P4).
// propstub: stand-ins for the proposed core types, compiled WITHOUT the Reflection plugin, as the real core would be
//           (a library that does not depend on Reflection and carries no metadata).
// app:      domain classes with property members and the probe main; reflectionScope All (the default)
// scoped:   the same sources with reflectionScope := Annotated, to see what a root-driven scope describes
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / organization := "com.anjunar.probe"

lazy val propstub = project.in(file("propstub"))

lazy val app = project.in(file("app")).dependsOn(propstub).enablePlugins(ScalaEeReflectionPlugin)
  .settings(Compile / mainClass := Some("probe.app.Probe"), run / fork := true)

lazy val scoped = project.in(file("scoped")).dependsOn(propstub).enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    Compile / unmanagedSourceDirectories := Seq((ThisBuild / baseDirectory).value / "app" / "src" / "main" / "scala"),
    reflectionScope := ReflectionScope.Annotated,
    Compile / mainClass := Some("probe.app.Probe"),
    run / fork := true
  )

// Writes the run-time class path of app to target/native-cp.txt, for a native-image build of the probe.
lazy val writeClasspath = taskKey[Unit]("Writes the run-time class path of app to target/native-cp.txt.")
writeClasspath := Def.uncached {
  val conv = fileConverter.value
  val cp   = (app / Runtime / fullClasspath).value.map(a => conv.toPath(a.data).toAbsolutePath.toString)
  IO.write((ThisBuild / baseDirectory).value / "target" / "native-cp.txt", cp.mkString(java.io.File.pathSeparator))
}
