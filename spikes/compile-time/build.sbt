// Phase 6c, criterion (11) of 23.10 (A-P12, E-P62): the compile time of a file with 100 queries in the lambda form, on
// CONSUMER_SCALA (3.10.1 or 3.9.0). The path artifact (built with 3.9.0) comes from the private file repository that
// spikes/scala-next-consumer/run.ps1 publishes to (SCALA_EE_SCRATCH_REPO), never from or to ~/.ivy2/local.
val scratchRepo = sys.env.getOrElse("SCALA_EE_SCRATCH_REPO", sys.error("SCALA_EE_SCRATCH_REPO is not set"))

ThisBuild / scalaVersion := sys.env.getOrElse("CONSUMER_SCALA", "3.10.1")
ThisBuild / organization := "com.anjunar.compiletime"
ThisBuild / resolvers    += "scratch" at s"file:///$scratchRepo"

lazy val measure = project
  .in(file("measure"))
  .settings(
    libraryDependencies ++= Seq(
      "com.anjunar"    %% "scala-ee-property-path" % "1.1.0-scratch",
      "org.scala-lang" %% "scala3-compiler"        % scalaVersion.value
    ),
    Compile / mainClass := Some("measure.Measure"),
    run / fork          := true
  )
