// Phase 6, criterion (5) of 23.10 (E-P61): the core, the path artifact and the engine built with Scala 3.9.0, used by an
// application compiled with CONSUMER_SCALA (3.10.1; 3.9.0 for the comparison). The artifacts come from the private file
// repository SCALA_EE_SCRATCH_REPO that run.ps1 publishes them to, never from or to ~/.ivy2/local.
val scratchRepo = sys.env.getOrElse("SCALA_EE_SCRATCH_REPO", sys.error("SCALA_EE_SCRATCH_REPO is not set"))

ThisBuild / scalaVersion := sys.env.getOrElse("CONSUMER_SCALA", "3.10.1")
ThisBuild / organization := "com.anjunar.consumer"
ThisBuild / resolvers    += "scratch" at s"file:///$scratchRepo"

lazy val app = project
  .in(file("app"))
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    libraryDependencies += "com.anjunar" %% "scala-ee-property-resolution" % "1.1.0-scratch",
    Compile / mainClass := Some("consumer.Main"),
    run / fork          := true
  )
