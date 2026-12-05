// ---- phase 6 review (target/phase6-review only): a probe project, not part of the reviewed tree ----------------------
lazy val probe = project
  .in(file("probe"))
  .enablePlugins(ScalaEeReflectionPlugin)
  .dependsOn(resolution, resolutionTests)
  .settings(
    name              := "phase6-review-probe",
    publish / skip    := true,
    reflectionInclude := Seq("probe.model.**", "probe.jmodel.**"),
    libraryDependencies += "org.scala-lang" %% "scala3-compiler" % scalaVersion.value,
    Compile / mainClass := Some("probe.Runner"),
    run / fork        := true,
    run / javaOptions += {
      val conv = fileConverter.value
      val cp   = (Runtime / fullClasspath).value.map(e => conv.toPath(e.data).toString).mkString(java.io.File.pathSeparator)
      s"-Dprobe.classpath=$cp"
    }
  )
