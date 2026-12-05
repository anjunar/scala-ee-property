// Spike E-P52: canonical property paths resolved through the real resolution engine on Scala EE Reflection's
// generated metadata (docs/ARCHITECTURE.md, section 23).
// engine: the repository's own core and resolution sources (unchanged, compiled here WITHOUT the Reflection plugin, as
//         the published modules are) and the spike's path type, selector macro and path resolution.
// app:    a domain model compiled WITH the plugin, as an application is, and the program that resolves its paths.
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / organization := "com.anjunar.spike"

val repo = file("../..").getCanonicalFile

lazy val engine = project.in(file("engine"))
  .settings(
    Compile / unmanagedSourceDirectories ++= Seq(repo / "core" / "src" / "main" / "scala", repo / "resolution" / "src" / "main" / "scala"),
    libraryDependencies += "com.anjunar" %% "scala-ee-reflection-api" % "0.1.0-SNAPSHOT"
  )

lazy val app = project.in(file("app")).dependsOn(engine).enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    // Secret stands for a class outside Reflection's scope: a path into it must fail when it is resolved.
    reflectionExclude   := Seq("app.Secret"),
    Compile / mainClass := Some("app.Main"),
    run / fork          := true
  )
