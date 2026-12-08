// Scala EE Property: root build (docs/ARCHITECTURE.md section 3; phase 1 of section 20, docs/phase1/report.md).
//
// Layout
//   core/        scala-ee-property: the core (3.1); JVM, Scala.js, Scala Native (link check, Q-P14)
//   tests/       scala-ee-property-tests: the conformance scenarios (main sources, so that the same program is linked
//                and run on every platform, 22.2), unit and property-based tests (test sources, JVM and Node.js), the
//                golden logs (tests/golden/)
//   benchmarks/  scala-ee-property-benchmarks: JMH on HotSpot for the budgets of 17.3
//   path/        scala-ee-property-path: canonical property paths, the selector macro and the capture protocol
//                (section 23, phase 6); Scala EE Reflection's api only, not the core (Q-P56)
//   javafx/      scala-ee-property-javafx: the JavaFX bridge (section 24, phase 7); the core and javafx-base (Provided)
//   javafx-tests/  the bridge's conformance program (main sources, JVM and native image), its tests, its golden logs
//
// Checks (root project; see docs/phase1/report.md for the commands and their evidence files)
//   forbiddenApiCheck   22.4: the core's class files against the forbidden APIs
//   conformanceCheck    22.2: the conformance program on the JVM, on Node.js (fastLinkJS and fullLinkJS) and as a
//                       native image (--exact-reachability-metadata), every log compared with its golden file
//   nativeLinkCheck     Q-P14: the conformance program linked with Scala Native and run; its log is compared too
//   resolutionNativeCheck  Q-P57: the resolution engine's conformance program linked with Scala Native, run, compared
//   pilotsNativeCheck   phase 6c, criterion (9): the pilots' program linked with Scala Native, run, compared
//   pathForbiddenApiCheck  22.4 and Q-P56 for the path artifact: no core class, Reflection's api only
//   javafxForbiddenApiCheck  22.4 and Q-P64 for the JavaFX bridge: javafx.beans, javafx.collections and javafx.util only,
//                       no weak listeners, the core's public API only
//   javafxCheck         24.7, criterion (2): the bridge's conformance program on the JVM and as a native image, compared
//   policyForbiddenApiCheck  policy 3 (Q-PP1): the Property Policy against 22.4; Reflection's api only, no Jakarta, no
//                       framework above it
//   policyCheck         policy 18 (PP1 to PP3): the policy's conformance program on the JVM, Node.js and as a native image, compared
//   apiCheck            phase 5: MiMa and TASTy-MiMa (project/ApiCheck.scala); SCALA_EE_API_BASELINE names the published
//                       release to compare with (unset before 1.0)
//
// The Scala Next axis (3.4, 22.5): SCALA_EE_SCALA_VERSION, read when the build is loaded, sets the Scala version of the
// whole build, as in Scala EE Reflection. Default: 3.9.0 (LTS).

import com.jsuereth.sbtpgp.PgpKeys.gpgCommand

lazy val scalaV: String =
  sys.env.get("SCALA_EE_SCALA_VERSION").map(_.trim).filter(_.nonEmpty).getOrElse(ApiCheck.releaseScalaVersion)

ThisBuild / organization         := "com.anjunar"
ThisBuild / organizationName     := "Anjunar"
ThisBuild / organizationHomepage := Some(uri("https://github.com/anjunar"))
// The metadata of the published POMs (docs/release.md), as in Scala EE Reflection: the repository's address on GitHub,
// its author, and the licence of the file LICENSE, MIT, the owner's choice for every member of the family (2026-12-05).
// No e-mail address is published.
ThisBuild / description   := "Scala EE Property: observable, mutable and bindable state for Scala 3, with property paths and a resolution engine."
ThisBuild / homepage      := Some(uri("https://github.com/anjunar/scala-ee-property"))
ThisBuild / scmInfo       := Some(ScmInfo(uri("https://github.com/anjunar/scala-ee-property"), "scm:git:https://github.com/anjunar/scala-ee-property.git"))
ThisBuild / developers    := List(Developer("anjunar", "Patrick Bittner", "", uri("https://github.com/anjunar")))
ThisBuild / licenses      := List(License.MIT)
// Maven Central as in Scala EE Reflection: a release's `publishSigned` (`publishAllSigned` below) stages into
// target/sona-staging, and scripts/publish-central.ps1 zips that bundle and uploads it through the Central Portal API with
// the owner's credentials. Nothing here runs without the owner (docs/release.md).
ThisBuild / pomIncludeRepository := { _ => false }
ThisBuild / publishMavenStyle    := true
ThisBuild / publishTo := {
  if (isSnapshot.value) Some("central-snapshots" at "https://central.sonatype.com/repository/maven-snapshots/")
  else localStaging.value
}
// Signing with the owner's GnuPG: GPG_COMMAND, else the Windows default installation, else gpg on the PATH.
Global / gpgCommand := {
  val windowsDefault = file("C:/Program Files/GnuPG/bin/gpg.exe")
  sys.env.get("GPG_COMMAND")
    .orElse(if (windowsDefault.exists()) Some(windowsDefault.getAbsolutePath) else None)
    .getOrElse("gpg")
}
// Q-P48: from 1.0 on, binary and TASTy compatibility within a major version, checked by `apiCheck` against the last
// release (SCALA_EE_API_BASELINE). The owner sets the version when releasing.
ThisBuild / versionScheme := Some("early-semver")
ThisBuild / scalaVersion := scalaV
ThisBuild / scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked")

lazy val munitV = "1.2.0"

// A negative compile check that crashes Scala 3.10.1 inside `compileErrors` (spikes/scala-next-typecheckerrors, E-P20)
// is compiled on the LTS only.
lazy val ltsTestSources = Test / unmanagedSourceDirectories ++= {
  if (scalaVersion.value.startsWith("3.9.")) Seq((ThisBuild / baseDirectory).value / "tests" / "src" / "test" / "scala-lts")
  else Nil
}

// The JVM and Scala.js rows are published; the Scala.js rows are tested on Node.js. The Scala Native rows are not
// published and have no test sources: the conformance programs are linked, run and compared with the golden files
// (nativeLinkCheck, resolutionNativeCheck, pilotsNativeCheck; Q-P14, Q-P57).
lazy val jvmSettings = Seq(
  libraryDependencies += "org.scalameta" %% "munit" % munitV % Test
)
lazy val jsSettings = Seq(
  libraryDependencies += "org.scalameta" %% "munit" % munitV % Test
)
lazy val nativeSettings = Seq(
  publish / skip                    := true,
  Test / unmanagedSourceDirectories := Nil
)

// Phase 5 (21): the published modules' JVM rows (the core, the path artifact and the engine, which ship together from
// 1.0 on, Q-P60) are compared with the release SCALA_EE_API_BASELINE names (MiMa's
// plug-in resolves it; `apiCheck` runs MiMa and TASTy-MiMa on it). No release exists before 1.0. Only on the Scala
// version releases are built with: another compiler writes other generic signatures (phase 5 review, F4).
ThisBuild / mimaFailOnNoPrevious := false
lazy val apiBaselineSettings = Seq(
  mimaPreviousArtifacts := ApiCheck.releaseFor(scalaVersion.value).map(v => organization.value %% moduleName.value % v).toSet
)

lazy val coreMatrix = projectMatrix
  .in(file("core"))
  .withId("scalaEeProperty")
  .settings(name := "scala-ee-property")
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings ++ apiBaselineSettings)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)
  .nativePlatform(scalaVersions = Seq(scalaV), settings = nativeSettings)

lazy val testsMatrix = projectMatrix
  .in(file("tests"))
  .withId("scalaEePropertyTests")
  .dependsOn(coreMatrix)
  .settings(
    name               := "scala-ee-property-tests",
    publish / skip     := true,
    Compile / mainClass := Some("com.anjunar.scalaee.property.conformance.Main")
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = jvmSettings ++ Seq(
      libraryDependencies += "org.scalameta" %% "munit-scalacheck" % munitV % Test,
      ltsTestSources,
      Test / fork        := true,
      Test / javaOptions += "-Xmx1g",
      run / fork         := true
    )
  )
  .jsPlatform(
    scalaVersions = Seq(scalaV),
    settings = jsSettings ++ Seq(
      libraryDependencies += "org.scalameta" %% "munit-scalacheck" % munitV % Test,
      ltsTestSources,
      scalaJSUseMainModuleInitializer := true
    )
  )
  .nativePlatform(scalaVersions = Seq(scalaV), settings = nativeSettings)

// The resolution engine (section 12, ADR-P10): the only module that knows both the core and Scala EE Reflection. It
// consumes Reflection's published API (read-only, ~/.ivy2/local) on the JVM and on Scala.js (RR-P1); Reflection's plugin
// is not enabled here, since the engine itself describes nothing. Reflection 1.0 (Q-P59), from ~/.ivy2/local until the
// owner publishes it to Maven Central with the rest of the family. The owner's decision of 2026-12-08: the whole family
// moves to Reflection 1.0.1 at once, shortly before the publication; until Reflection's release commit sets 1.0.1, its
// snapshot (fix 0f3c37d, ADR-030 there). The release commit drops "-SNAPSHOT" here and in project/plugins.sbt.
lazy val reflectionV = "1.0.1"

// Canonical property paths (section 23, phase 6): PropertyPath, the selector macro and the capture protocol. They need
// Scala EE Reflection's api (TypeToken) and nothing else, not the core (Q-P56, 23.2 rule 6), so that a consumer whose
// core may not depend on the engine (validation's ADR-V08) can name paths. Scala Native: built, tested by the engine's
// Native row, no support promise (Q-P57). The JVM tests compile negative cases with the compiler itself.
lazy val pathMatrix = projectMatrix
  .in(file("path"))
  .withId("scalaEePropertyPath")
  .settings(
    name := "scala-ee-property-path",
    libraryDependencies += "com.anjunar" %% "scala-ee-reflection-api" % reflectionV
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = jvmSettings ++ apiBaselineSettings ++ Seq(
      libraryDependencies += "org.scala-lang" %% "scala3-compiler" % scalaVersion.value % Test,
      Test / fork := true,
      // The compiler in MarkerOutsidePathSuite needs the test class path, which the forked JVM does not see in
      // java.class.path (as in the pilots).
      Test / javaOptions += {
        val conv = fileConverter.value
        val cp   = (Test / fullClasspath).value.map(e => conv.toPath(e.data).toString).mkString(java.io.File.pathSeparator)
        s"-Dscala-ee.test-classpath=$cp"
      }
    )
  )
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)
  .nativePlatform(scalaVersions = Seq(scalaV), settings = nativeSettings)

lazy val resolutionMatrix = projectMatrix
  .in(file("resolution"))
  .withId("scalaEePropertyResolution")
  .dependsOn(coreMatrix, pathMatrix)
  .settings(
    name := "scala-ee-property-resolution",
    libraryDependencies += "com.anjunar" %% "scala-ee-reflection-api" % reflectionV
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings ++ apiBaselineSettings)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)
  .nativePlatform(scalaVersions = Seq(scalaV), settings = nativeSettings)

// The resolution engine's tests (phase 3): a domain model compiled with Reflection's plugin, as an application is, the
// conformance program `model.Main` (golden files in resolution-tests/golden/) and MUnit suites.
lazy val resolutionTestsMatrix = projectMatrix
  .in(file("resolution-tests"))
  .withId("scalaEePropertyResolutionTests")
  .dependsOn(resolutionMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name                := "scala-ee-property-resolution-tests",
    publish / skip      := true,
    // The MUnit suites need no metadata; describing them only produces Reflection's warnings about munit's members.
    reflectionExclude   := Seq("com.anjunar.scalaee.property.resolution.*Suite"),
    Compile / mainClass := Some("com.anjunar.scalaee.property.resolution.model.Main")
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = jvmSettings ++ Seq(
      Test / fork := true,
      run / fork  := true,
      // CaptureCompileSuite compiles sources with the compiler itself: @compileTimeOnly is checked after the type checker.
      libraryDependencies += "org.scala-lang" %% "scala3-compiler" % scalaVersion.value % Test,
      // PathAllocationSuite starts a second JVM (-Xint) on the test class path, as the pilots do; CaptureCompileSuite
      // compiles on it.
      Test / javaOptions += {
        val conv = fileConverter.value
        val cp   = (Test / fullClasspath).value.map(e => conv.toPath(e.data).toString).mkString(java.io.File.pathSeparator)
        s"-Dscala-ee.test-classpath=$cp"
      }
    )
  )
  .jsPlatform(
    scalaVersions = Seq(scalaV),
    // Reflection's plugin puts its runtime on Compile for the linker (since its snapshot of 2026-12-04, and in 1.0);
    // the snapshot of 2026-12-03 needed it added here (phase 3 report, finding R1; E-P37, E-P45, E-P67).
    settings = jsSettings ++ Seq(scalaJSUseMainModuleInitializer := true)
  )
  // Q-P57: linked, run and compared with the golden files (resolutionNativeCheck); no support promise.
  .nativePlatform(scalaVersions = Seq(scalaV), settings = nativeSettings)

// The consumer pilots of phase 4 (20, 21): a JSON merge on the resolution engine, the guards of scalajs-ui's forms, an
// ORM-style dirty tracker and a Saga Engine declaration state, each a part of one program `pilots.Main` (golden files
// in pilots/golden/), compared like the conformance programs. Only the pilots' domain model is described.
lazy val pilotsMatrix = projectMatrix
  .in(file("pilots"))
  .withId("scalaEePropertyPilots")
  .dependsOn(resolutionMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name                := "scala-ee-property-pilots",
    publish / skip      := true,
    reflectionInclude   := Seq("com.anjunar.scalaee.property.pilots.model.**"),
    Compile / mainClass := Some("com.anjunar.scalaee.property.pilots.Main")
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = jvmSettings ++ Seq(
      Test / fork := true,
      run / fork  := true,
      // The Saga pilot's allocation test starts a second JVM (-Xint) on the test class path, which the forked test JVM
      // does not see in java.class.path.
      Test / javaOptions += {
        val conv = fileConverter.value
        val cp   = (Test / fullClasspath).value.map(e => conv.toPath(e.data).toString).mkString(java.io.File.pathSeparator)
        s"-Dscala-ee.test-classpath=$cp"
      }
    )
  )
  .jsPlatform(
    scalaVersions = Seq(scalaV),
    settings = jsSettings ++ Seq(scalaJSUseMainModuleInitializer := true)
  )
  // Phase 6c, criterion (9): the pilots run on Scala Native too (pilotsNativeCheck); no support promise (Q-P57).
  .nativePlatform(scalaVersions = Seq(scalaV), settings = nativeSettings)

// The Property Policy (docs/policy/ARCHITECTURE.md, phase PP1; Q-PP1): who may read and write which logical property.
// A consumer above the resolution engine; of Reflection its api only (4.2). JVM and Scala.js rows, no Scala Native row
// (Q-PP10). Frozen with PP5: in apiCheck against itself, and against a release from its first one on, as the core.
lazy val policyMatrix = projectMatrix
  .in(file("policy"))
  .withId("scalaEePropertyPolicy")
  .dependsOn(resolutionMatrix)
  // PP5 (11.4, A-PP3): PolicySession and ObjectDecisions are described (@reflect), so that CDI can proxy a request-scoped
  // session; nothing else of the policy is.
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name := "scala-ee-property-policy",
    reflectionScope := ReflectionScope.Annotated,
    libraryDependencies += "com.anjunar" %% "scala-ee-reflection-api" % reflectionV
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings ++ apiBaselineSettings)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)

// The policy's tests (PP1, PP2): a domain model modelled on the application's, compiled with Reflection's plugin as an
// application is; the conformance program `policy.tests.Main` (golden files in policy-tests/golden/) and MUnit suites.
// The JVM suites compile negative cases with the compiler itself (the capture protocol's rejections, 18.4).
// B-PP6 (docs/policy/ARCHITECTURE.md 15): Policy.build for a policy of the application's size, cold and warm; model and
// sections generated by project/PolicyBenchModel.scala. Information, run on demand: sbt scalaEePropertyPolicyBench/run.
// Not aggregated, so that the root's compile and test do not generate and describe 140 classes.
lazy val policyBenchMatrix = projectMatrix
  .in(file("policy-bench"))
  .withId("scalaEePropertyPolicyBench")
  .dependsOn(policyMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name                := "scala-ee-property-policy-bench",
    publish / skip      := true,
    reflectionInclude   := Seq("com.anjunar.scalaee.property.policy.bench.model.**"),
    Compile / mainClass := Some("com.anjunar.scalaee.property.policy.bench.Main"),
    Compile / sourceGenerators += Def.task(PolicyBenchModel.generate((Compile / sourceManaged).value / "policy-bench")).taskValue
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings ++ Seq(run / fork := true))

// The policy's conformance kit for adapters (docs/policy/ARCHITECTURE.md 4.1, 9.5; PP3): a small model of its own,
// described by Reflection's plugin, generated worlds, and the check that an adapter's store and its translation of
// conditions agree with the decisions; the reference interpreter as an adapter. JVM and Scala.js rows; frozen with the
// policy (PP5) and in apiCheck like it, since adapters compile against it.
lazy val policyTestkitMatrix = projectMatrix
  .in(file("policy-testkit"))
  .withId("scalaEePropertyPolicyTestkit")
  .dependsOn(policyMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name              := "scala-ee-property-policy-testkit",
    reflectionInclude := Seq("com.anjunar.scalaee.property.policy.testkit.model.**")
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings ++ apiBaselineSettings)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)

lazy val policyTestsMatrix = projectMatrix
  .in(file("policy-tests"))
  .withId("scalaEePropertyPolicyTests")
  .dependsOn(policyMatrix, policyTestkitMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name                := "scala-ee-property-policy-tests",
    publish / skip      := true,
    reflectionInclude   := Seq("com.anjunar.scalaee.property.policy.tests.model.**"),
    Compile / mainClass := Some("com.anjunar.scalaee.property.policy.tests.Main")
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = jvmSettings ++ Seq(
      Test / fork := true,
      run / fork  := true,
      libraryDependencies += "org.scala-lang" %% "scala3-compiler" % scalaVersion.value % Test,
      Test / javaOptions += {
        val conv = fileConverter.value
        val cp   = (Test / fullClasspath).value.map(e => conv.toPath(e.data).toString).mkString(java.io.File.pathSeparator)
        s"-Dscala-ee.test-classpath=$cp"
      }
    )
  )
  .jsPlatform(
    scalaVersions = Seq(scalaV),
    settings = jsSettings ++ Seq(scalaJSUseMainModuleInitializer := true)
  )

// 1.1, the Anjunar stack plan's A-P3 (Q-PP9; docs/policy/cdi-module.md): the policy's beans for Scala EE CDI, the
// request's caller and its session from the application's one Policy bean. Scala EE CDI 1.0.0 from Maven Central (its
// api only; the tests on its runtime and test kit); CDI does not depend on Property, so the release order has no cycle.
// The client proxies of PolicyCaller and PolicySession are generated here, as the mapper's CDI module does for its SPI.
// New in 1.1: no release to compare with yet, so no apiBaselineSettings.
lazy val cdiV = "1.0.0"

lazy val policyCdiMatrix = projectMatrix
  .in(file("policy-cdi"))
  .withId("scalaEePropertyPolicyCdi")
  .dependsOn(policyMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name            := "scala-ee-property-policy-cdi",
    reflectionScope := ReflectionScope.Annotated,
    libraryDependencies ++= Seq(
      "com.anjunar" %% "scala-ee-reflection-api" % reflectionV,
      "com.anjunar" %% "scala-ee-cdi-api"        % cdiV
    ),
    reflectionProxyShapes ++= Seq(
      Seq("com.anjunar.scalaee.property.policy.cdi.PolicyCaller"),
      Seq("com.anjunar.scalaee.property.policy.PolicySession")
    )
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)

// The CDI module's suites (A-P3): deployments in CDI's test kit with the conformance kit's policy; every class of the
// fixtures described, as CDI's own suites are. Not published.
lazy val policyCdiTestsMatrix = projectMatrix
  .in(file("policy-cdi-tests"))
  .withId("scalaEePropertyPolicyCdiTests")
  .dependsOn(policyCdiMatrix, policyTestkitMatrix)
  .enablePlugins(ScalaEeReflectionPlugin)
  .settings(
    name              := "scala-ee-property-policy-cdi-tests",
    publish / skip    := true,
    reflectionExclude := Seq("com.anjunar.scalaee.property.policy.cdi.tests.*Suite"),
    libraryDependencies ++= Seq(
      "com.anjunar" %% "scala-ee-cdi-runtime" % cdiV,
      "com.anjunar" %% "scala-ee-cdi-testkit" % cdiV
    )
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings)
  .jsPlatform(scalaVersions = Seq(scalaV), settings = jsSettings)

// The JavaFX bridge (section 24, phase 7; ADR-P14, Q-P63 to Q-P66): the core's observables presented as JavaFX's types.
// A JVM row only: JavaFX runs neither on Scala.js nor on Scala Native; the native image is checked by javafxCheck
// (Q-P64). javafx-base is Provided: the application brings JavaFX's version and its platform classifier (24.2). The
// bridge is built against OpenJFX 25.0.5.1, the version scala-jfx is built against; the classifier is this machine's.
lazy val javafxV = "25.0.5.1"
lazy val javafxClassifier: String = {
  val os  = sys.props.getOrElse("os.name", "").toLowerCase
  val arm = Set("aarch64", "arm64").contains(sys.props.getOrElse("os.arch", "").toLowerCase)
  if (os.startsWith("windows")) (if (arm) "win-aarch64" else "win")
  else if (os.startsWith("mac") || os.startsWith("darwin")) (if (arm) "mac-aarch64" else "mac")
  else if (os.startsWith("linux")) (if (arm) "linux-aarch64" else "linux")
  else sys.error(s"no OpenJFX build for os.name '$os'")
}
lazy val javafxBase = ("org.openjfx" % "javafx-base" % javafxV).classifier(javafxClassifier)

lazy val javafxMatrix = projectMatrix
  .in(file("javafx"))
  .withId("scalaEePropertyJavaFx")
  .dependsOn(coreMatrix)
  .settings(
    name := "scala-ee-property-javafx",
    libraryDependencies += javafxBase % Provided,
    // Published from its first release on (Q-P66): the POM names javafx-base as provided without this machine's classifier,
    // since the application brings the classifier of its own platform (24.2).
    pomPostProcess := { (node: scala.xml.Node) =>
      new scala.xml.transform.RuleTransformer(new scala.xml.transform.RewriteRule {
        override def transform(n: scala.xml.Node): Seq[scala.xml.Node] = n match {
          case e: scala.xml.Elem if e.label == "classifier" => Nil
          case other => other
        }
      }).transform(node).head
    }
  )
  // In apiCheck against a release from its first one on (Q-P66), as the core, the path artifact and the engine.
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = apiBaselineSettings)

// The bridge's tests (phase 7, 24.7): the conformance program `conformance.Main` (golden files in javafx-tests/golden/),
// run on the JVM and as a native image by javafxCheck, and MUnit suites (mirror, property-based, leak). javafx-base is
// a compile dependency here, so that the program runs from the runtime class path.
lazy val javafxTestsMatrix = projectMatrix
  .in(file("javafx-tests"))
  .withId("scalaEePropertyJavaFxTests")
  .dependsOn(javafxMatrix)
  .settings(
    name                := "scala-ee-property-javafx-tests",
    publish / skip      := true,
    libraryDependencies += javafxBase,
    Compile / mainClass := Some("com.anjunar.scalaee.property.javafx.conformance.Main")
  )
  .jvmPlatform(
    scalaVersions = Seq(scalaV),
    settings = jvmSettings ++ Seq(
      libraryDependencies += "org.scalameta" %% "munit-scalacheck" % munitV % Test,
      Test / fork        := true,
      Test / javaOptions += "-Xmx1g",
      run / fork         := true
    )
  )

lazy val core: ProjectReference         = LocalProject("scalaEeProperty")
lazy val coreJS: ProjectReference       = LocalProject("scalaEePropertyJS")
lazy val coreNative: ProjectReference   = LocalProject("scalaEePropertyNative")
lazy val tests: ProjectReference        = LocalProject("scalaEePropertyTests")
lazy val testsJS: ProjectReference      = LocalProject("scalaEePropertyTestsJS")
lazy val testsNative: ProjectReference  = LocalProject("scalaEePropertyTestsNative")
lazy val path: ProjectReference         = LocalProject("scalaEePropertyPath")
lazy val pathJS: ProjectReference       = LocalProject("scalaEePropertyPathJS")
lazy val pathNative: ProjectReference   = LocalProject("scalaEePropertyPathNative")
lazy val resolution: ProjectReference   = LocalProject("scalaEePropertyResolution")
lazy val resolutionJS: ProjectReference = LocalProject("scalaEePropertyResolutionJS")
lazy val resolutionNative: ProjectReference  = LocalProject("scalaEePropertyResolutionNative")
lazy val resolutionTests: ProjectReference   = LocalProject("scalaEePropertyResolutionTests")
lazy val resolutionTestsJS: ProjectReference = LocalProject("scalaEePropertyResolutionTestsJS")
lazy val resolutionTestsNative: ProjectReference = LocalProject("scalaEePropertyResolutionTestsNative")
lazy val pilots: ProjectReference            = LocalProject("scalaEePropertyPilots")
lazy val pilotsJS: ProjectReference          = LocalProject("scalaEePropertyPilotsJS")
lazy val pilotsNative: ProjectReference      = LocalProject("scalaEePropertyPilotsNative")
lazy val javafx: ProjectReference            = LocalProject("scalaEePropertyJavaFx")
lazy val javafxTests: ProjectReference       = LocalProject("scalaEePropertyJavaFxTests")
lazy val policy: ProjectReference            = LocalProject("scalaEePropertyPolicy")
lazy val policyJS: ProjectReference          = LocalProject("scalaEePropertyPolicyJS")
lazy val policyTests: ProjectReference       = LocalProject("scalaEePropertyPolicyTests")
lazy val policyTestsJS: ProjectReference     = LocalProject("scalaEePropertyPolicyTestsJS")
lazy val policyTestkit: ProjectReference     = LocalProject("scalaEePropertyPolicyTestkit")
lazy val policyTestkitJS: ProjectReference   = LocalProject("scalaEePropertyPolicyTestkitJS")
lazy val policyCdi: ProjectReference         = LocalProject("scalaEePropertyPolicyCdi")
lazy val policyCdiJS: ProjectReference       = LocalProject("scalaEePropertyPolicyCdiJS")
lazy val policyCdiTests: ProjectReference    = LocalProject("scalaEePropertyPolicyCdiTests")
lazy val policyCdiTestsJS: ProjectReference  = LocalProject("scalaEePropertyPolicyCdiTestsJS")

// JMH on HotSpot (17.4): `benchmarks/Jmh/run -prof gc` (commands: docs/phase1/report.md). Not aggregated.
lazy val benchmarks = project
  .in(file("benchmarks"))
  .enablePlugins(JmhPlugin)
  .dependsOn(core)
  .settings(
    name           := "scala-ee-property-benchmarks",
    publish / skip := true
  )

// Phase 5 (21): the program that runs MiMa and TASTy-MiMa for `apiCheck` (project/ApiCheck.scala), in its own JVM.
// TASTy-MiMa reads the TASTy of Scala 3.9 and 3.10 only with tasty-query 1.10.0, whose own TASTy needs Scala 3.10 to
// compile against, so the tool is built with 3.10.1 on both axes (spikes/tasty-mima, E-P42). Not aggregated.
lazy val apiCheckTool = project
  .in(file("api-check/tool"))
  .settings(
    name           := "scala-ee-property-api-check",
    scalaVersion   := "3.10.1",
    publish / skip := true,
    libraryDependencies ++= Seq(
      "com.typesafe"  %% "mima-core"   % "1.2.1",
      "ch.epfl.scala" %% "tasty-mima"  % "1.4.1",
      "ch.epfl.scala" %% "tasty-query" % "1.10.0"
    )
  )

// The API check's self-test: two versions of one fixture, incompatible in both the class files and the TASTy.
lazy val apiFixtureV1 = project.in(file("api-check/fixtures/v1")).settings(name := "api-fixture-v1", publish / skip := true)
lazy val apiFixtureV2 = project.in(file("api-check/fixtures/v2")).settings(name := "api-fixture-v2", publish / skip := true)

// Phase 6c (23.8, criterion 10): JMH for B-P14 and B-P15 on the path artifact and the engine,
// `benchmarksPaths/Jmh/run -prof gc`; Reflection's plugin describes the benchmarks' model only. Not aggregated.
lazy val benchmarksPaths = project
  .in(file("benchmarks-paths"))
  .enablePlugins(JmhPlugin, ScalaEeReflectionPlugin)
  .dependsOn(resolution)
  .settings(
    name              := "scala-ee-property-benchmarks-paths",
    publish / skip    := true,
    reflectionInclude := Seq("com.anjunar.scalaee.property.bench.paths.model.**")
  )

lazy val publishedProjects = Seq(
  "scalaEeProperty", "scalaEePropertyJS", "scalaEePropertyPath", "scalaEePropertyPathJS",
  "scalaEePropertyResolution", "scalaEePropertyResolutionJS", "scalaEePropertyJavaFx",
  // The Property Policy and its conformance kit (docs/policy/ARCHITECTURE.md, Q-PP6), with 1.0.0: the mapper's bridge
  // scala-ee-json-mapper-policy 1.0.0 depends on the policy.
  "scalaEePropertyPolicy", "scalaEePropertyPolicyJS", "scalaEePropertyPolicyTestkit", "scalaEePropertyPolicyTestkitJS",
  // 1.1 (A-P3): the policy's beans for Scala EE CDI.
  "scalaEePropertyPolicyCdi", "scalaEePropertyPolicyCdiJS"
)

lazy val root = project
  .in(file("."))
  .aggregate(core, coreJS, coreNative, tests, testsJS, path, pathJS, pathNative, resolution, resolutionJS, resolutionNative,
    resolutionTests, resolutionTestsJS, pilots, pilotsJS, javafx, javafxTests, policy, policyJS, policyTestkit, policyTestkitJS, policyTests,
    policyTestsJS, policyCdi, policyCdiJS, policyCdiTests, policyCdiTestsJS)
  .settings(
    name           := "scala-ee-property-root",
    publish / skip := true,
    // The published rows (docs/release.md): the JVM and Scala.js rows of the core, the path artifact and the engine
    // (Q-P60), and the JavaFX bridge's JVM row from the first release after phase 7 (Q-P66); the Scala Native rows are
    // not published (Q-P57).
    addCommandAlias("publishAllLocal", publishedProjects.map(_ + "/publishLocal").mkString(";", ";", "")),
    addCommandAlias("publishAllSigned", publishedProjects.map(_ + "/publishSigned").mkString(";", ";", "")),
    // 22.4: the core's class files (JVM row) against the forbidden APIs.
    // The scanner's self-test first: the conformance program starts threads (Platform.scala), which must be found.
    Checks.forbiddenApiCheck := Def.uncached {
      val _   = (core / Compile / compile).value
      val __  = (tests / Compile / compile).value
      val out = (ThisBuild / baseDirectory).value / "target" / "phase1"
      ForbiddenApiScan.run((tests / Compile / classDirectory).value, out / "forbidden-api-scan-selftest.txt", streams.value.log, selfTest = true)
      ForbiddenApiScan.run((core / Compile / classDirectory).value, out / "forbidden-api-scan.txt", streams.value.log)
      ()
    },
    // 22.4 for the resolution engine (phase 3): the same rules, except that it may use Scala EE Reflection's API (3.2),
    // and only its API: not the SPI of its generated code, its internals or its interception (phase 3 review, F11).
    Checks.resolutionForbiddenApiCheck := Def.uncached {
      val _   = (resolution / Compile / compile).value
      val out = (ThisBuild / baseDirectory).value / "target" / "phase3"
      ForbiddenApiScan.run((resolution / Compile / classDirectory).value, out / "forbidden-api-scan-resolution.txt",
        streams.value.log, subject = "the resolution engine's class files (JVM row)",
        exempt = Set("com/anjunar/scalaee/reflection/"),
        extra = Seq("spi", "internal", "intercept").map(p =>
          s"com/anjunar/scalaee/reflection/$p/" -> "Reflection's SPI or internals: the engine uses Reflection's API only (3.1)"))
      ()
    },
    // 22.4 for the path artifact (phase 6, Q-P56): the same rules; Reflection's api allowed, its SPI and internals not, and
    // no class of the core, each named from the core's class files (the path package shares the core's prefix).
    Checks.pathForbiddenApiCheck := Def.uncached {
      val _       = (path / Compile / compile).value
      val coreDir = (core / Compile / classDirectory).value
      val _       = (core / Compile / compile).value
      val coreClasses = (coreDir ** "*.class").get().map(f => IO.relativize(coreDir, f).get.replace(java.io.File.separatorChar, '/').stripSuffix(".class"))
        .filterNot(_.contains("$")).sorted
      if (coreClasses.isEmpty) sys.error("pathForbiddenApiCheck: no class files of the core")
      val out = (ThisBuild / baseDirectory).value / "target" / "phase6"
      ForbiddenApiScan.run((path / Compile / classDirectory).value, out / "forbidden-api-scan-path.txt",
        streams.value.log, subject = s"the path artifact's class files (JVM row); ${coreClasses.size} classes of the core forbidden by name",
        exempt = Set("com/anjunar/scalaee/reflection/"),
        extra = Seq("spi", "internal", "intercept").map(p =>
          s"com/anjunar/scalaee/reflection/$p/" -> "Reflection's SPI or internals: the path artifact uses Reflection's api only (Q-P56)") ++
          coreClasses.map(c => c -> "a class of the core: the path artifact depends on Reflection's api only (Q-P56)"))
      ()
    },
    // 22.4 for the JavaFX bridge (phase 7, Q-P64): the core's rules; of JavaFX, javafx.beans, javafx.collections and
    // javafx.util only, without the JavaBean adapters (reflection) and the weak listeners (10.6); of the core, its public
    // API only. Property.batch is public and inline: it compiles the members of the internal Context that apiCheck counts
    // as API (api-check/exclusions.txt, E-P55) into every caller, so exactly those references are allowed. The scanner's
    // self-test: the conformance program, which reads the core's internals and starts a thread, must show violations.
    Checks.javafxForbiddenApiCheck := Def.uncached {
      val _   = (javafx / Compile / compile).value
      val __  = (javafxTests / Compile / compile).value
      val out = (ThisBuild / baseDirectory).value / "target" / "phase7"
      val ctx = "com/anjunar/scalaee/property/internal/Context"
      val batchApi = Set(ctx, ctx + "$") ++
        (for (c <- Seq(ctx, ctx + "$"); m <- Seq("current", "enterBatch", "exitBatch", "failedInBatch", "MODULE$")) yield s"$c.$m")
      val weak = Seq("javafx/beans/WeakListener", "javafx/beans/WeakInvalidationListener", "javafx/beans/value/WeakChangeListener",
        "javafx/collections/WeakListChangeListener", "javafx/collections/WeakSetChangeListener",
        "javafx/collections/WeakMapChangeListener", "javafx/event/WeakEventHandler")
      val extra = Seq(
        "com/anjunar/scalaee/property/internal/" -> "the core's internal package: the bridge uses the core's public API only (24.2)",
        "com/sun/javafx/"                        -> "JavaFX's internals (24.2)",
        "javafx/beans/property/adapter/"         -> "JavaFX's JavaBean adapters, which use java.lang.reflect (15.2)"
      ) ++ weak.map(_ -> "a weak listener: lifetimes come from the owner, never from the garbage collector (24.2, 10.6)")
      val restricted = Seq(("javafx/", Seq("javafx/beans/", "javafx/collections/", "javafx/util/"),
        "a JavaFX package other than javafx.beans, javafx.collections and javafx.util (24.2, Q-P64)"))
      ForbiddenApiScan.run((javafxTests / Compile / classDirectory).value, out / "forbidden-api-scan-javafx-selftest.txt",
        streams.value.log, selfTest = true, subject = "the bridge's conformance program", extra = extra,
        restricted = restricted, allowed = batchApi)
      ForbiddenApiScan.run((javafx / Compile / classDirectory).value, out / "forbidden-api-scan-javafx.txt",
        streams.value.log, subject = "the JavaFX bridge's class files (JVM row)", extra = extra, restricted = restricted,
        allowed = batchApi)
      ()
    },
    // Phase 7 (24.7, criterion 2): the bridge's conformance program on the JVM and as a native image built with
    // --exact-reachability-metadata and no metadata file (A-P15); every log compared with javafx-tests/golden/.
    Checks.javafxCheck := Def.uncached {
      val conv  = fileConverter.value
      val jvmCp = (javafxTests / Runtime / fullClasspath).value.map(e => conv.toPath(e.data).toFile)
      Conformance.run(
        jvmCp,
        "com.anjunar.scalaee.property.javafx.conformance.Main",
        Nil,
        sys.env.get("SCALA_EE_SKIP_NATIVE_IMAGE").isEmpty,
        (ThisBuild / baseDirectory).value / "javafx-tests" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase7" / "javafx",
        streams.value.log,
        title = "JavaFX bridge conformance check (docs/ARCHITECTURE.md 24.7, criterion 2): one program, its log per scenario compared with javafx-tests/golden/"
      )
    },
    // Phase PP1 (docs/policy/ARCHITECTURE.md 3, 18): the policy's class files against 22.4; Reflection's api allowed, its
    // SPI and internals not; nothing of the core's internals, of Jakarta or of the frameworks above the policy (Q-PP1).
    Checks.policyForbiddenApiCheck := Def.uncached {
      val _   = (policy / Compile / compile).value
      val out = (ThisBuild / baseDirectory).value / "target" / "policy"
      val extra =
        Seq("spi", "internal", "intercept").map(p =>
          s"com/anjunar/scalaee/reflection/$p/" -> "Reflection's SPI or internals: the policy uses Reflection's api only (3)") ++
          Seq(
            "com/anjunar/scalaee/property/internal/" -> "the core's internal package: the policy uses the core's public API only (3)",
            "jakarta/"                              -> "Jakarta: the policy knows no container (3)",
            "javax/"                                -> "javax: the policy knows no container (3)"
          ) ++
          Seq("json", "orm", "cdi", "validation", "servlet").map(p =>
            s"com/anjunar/scalaee/$p/" -> "a framework above the policy: nothing points back down (3, Q-PP1)")
      ForbiddenApiScan.run((policy / Compile / classDirectory).value, out / "forbidden-api-scan-policy.txt",
        streams.value.log, subject = "the Property Policy's class files (JVM row)",
        exempt = Set("com/anjunar/scalaee/reflection/"), extra = extra)
      // the test kit (PP3, 9.5) under the same rules, its model's generated code included
      val _ = (policyTestkit / Compile / compile).value
      ForbiddenApiScan.run((policyTestkit / Compile / classDirectory).value, out / "forbidden-api-scan-policy-testkit.txt",
        streams.value.log, subject = "the policy test kit's class files (JVM row)",
        exempt = Set("com/anjunar/scalaee/reflection/"), extra = extra)
      // 1.1 (A-P3): the CDI module, which may name CDI's api and nothing else above the policy
      val _ = (policyCdi / Compile / compile).value
      val cdiExtra =
        Seq("spi", "internal", "intercept").map(p =>
          s"com/anjunar/scalaee/reflection/$p/" -> "Reflection's SPI or internals: the CDI module uses Reflection's api only (3)") ++
          Seq(
            "com/anjunar/scalaee/property/internal/" -> "the core's internal package: the CDI module uses the core's public API only (3)",
            "com/anjunar/scalaee/cdi/runtime/"       -> "CDI's runtime: the CDI module uses CDI's api only",
            "jakarta/"                               -> "Jakarta: the CDI module uses Scala EE CDI",
            "javax/"                                 -> "javax: the CDI module uses Scala EE CDI"
          ) ++
          Seq("json", "orm", "validation", "servlet").map(p =>
            s"com/anjunar/scalaee/$p/" -> "a framework above the policy: nothing points back down (3, Q-PP1)")
      ForbiddenApiScan.run((policyCdi / Compile / classDirectory).value, out / "forbidden-api-scan-policy-cdi.txt",
        streams.value.log, subject = "the policy's CDI module's class files (JVM row)",
        exempt = Set("com/anjunar/scalaee/reflection/", "com/anjunar/scalaee/cdi/"), extra = cdiExtra)
      ()
    },
    // Phases PP1 to PP3 (docs/policy/ARCHITECTURE.md 18): the policy's conformance program on the JVM, Node.js (fastLinkJS,
    // fullLinkJS) and as a native image; every log compared with policy-tests/golden/.
    Checks.policyCheck := Def.uncached {
      val conv    = fileConverter.value
      val jvmCp   = (policyTests / Runtime / fullClasspath).value.map(e => conv.toPath(e.data).toFile)
      val _       = (policyTestsJS / Compile / fastLinkJS).value
      val fastDir = (policyTestsJS / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
      val _       = (policyTestsJS / Compile / fullLinkJS).value
      val fullDir = (policyTestsJS / Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value
      Conformance.run(
        jvmCp,
        "com.anjunar.scalaee.property.policy.tests.Main",
        Seq("js-fastLinkJS" -> fastDir / "main.js", "js-fullLinkJS" -> fullDir / "main.js"),
        sys.env.get("SCALA_EE_SKIP_NATIVE_IMAGE").isEmpty,
        (ThisBuild / baseDirectory).value / "policy-tests" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "policy" / "conformance",
        streams.value.log,
        title = "Policy conformance check (docs/policy/ARCHITECTURE.md 18, phases PP1 to PP3): one program, its log per scenario compared with policy-tests/golden/"
      )
    },
    // Phase 6c, criterion (9): the pilots' program linked with Scala Native, run and compared with pilots/golden/.
    Checks.pilotsNativeCheck := Def.uncached {
      val conv   = fileConverter.value
      val native = conv.toPath((pilotsNative / Compile / nativeLink).value).toFile
      Conformance.runNative(
        native,
        (ThisBuild / baseDirectory).value / "pilots" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase6" / "pilots",
        streams.value.log,
        title = "Scala Native run of the pilots' program (phase 6c, criterion 9)"
      )
    },
    // Phase 6 (Q-P57): the resolution engine's conformance program linked with Scala Native, run and compared.
    Checks.resolutionNativeCheck := Def.uncached {
      val conv   = fileConverter.value
      val native = conv.toPath((resolutionTestsNative / Compile / nativeLink).value).toFile
      Conformance.runNative(
        native,
        (ThisBuild / baseDirectory).value / "resolution-tests" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase6" / "resolution",
        streams.value.log,
        title = "Scala Native run of the resolution conformance program (Q-P57)"
      )
    },
    // Phase 3 (21): the resolution engine's conformance program on the JVM, Node.js and as a native image.
    Checks.resolutionCheck := Def.uncached {
      val conv    = fileConverter.value
      val jvmCp   = (resolutionTests / Runtime / fullClasspath).value.map(e => conv.toPath(e.data).toFile)
      val _       = (resolutionTestsJS / Compile / fastLinkJS).value
      val fastDir = (resolutionTestsJS / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
      val _       = (resolutionTestsJS / Compile / fullLinkJS).value
      val fullDir = (resolutionTestsJS / Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value
      Conformance.run(
        jvmCp,
        "com.anjunar.scalaee.property.resolution.model.Main",
        Seq("js-fastLinkJS" -> fastDir / "main.js", "js-fullLinkJS" -> fullDir / "main.js"),
        sys.env.get("SCALA_EE_SKIP_NATIVE_IMAGE").isEmpty,
        (ThisBuild / baseDirectory).value / "resolution-tests" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase3" / "resolution",
        streams.value.log,
        title = "Resolution conformance check (docs/ARCHITECTURE.md 12, 21 phase 3): one program, its log per scenario compared with resolution-tests/golden/"
      )
    },
    // Phase 4 (21): the pilots' program on the JVM, Node.js and as a native image.
    Checks.pilotsCheck := Def.uncached {
      val conv    = fileConverter.value
      val jvmCp   = (pilots / Runtime / fullClasspath).value.map(e => conv.toPath(e.data).toFile)
      val _       = (pilotsJS / Compile / fastLinkJS).value
      val fastDir = (pilotsJS / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
      val _       = (pilotsJS / Compile / fullLinkJS).value
      val fullDir = (pilotsJS / Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value
      Conformance.run(
        jvmCp,
        "com.anjunar.scalaee.property.pilots.Main",
        Seq("js-fastLinkJS" -> fastDir / "main.js", "js-fullLinkJS" -> fullDir / "main.js"),
        sys.env.get("SCALA_EE_SKIP_NATIVE_IMAGE").isEmpty,
        (ThisBuild / baseDirectory).value / "pilots" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase4" / "pilots",
        streams.value.log,
        title = "Pilot check (docs/ARCHITECTURE.md 20, 21 phase 4): one program, its log per scenario compared with pilots/golden/"
      )
    },
    // 22.2: the conformance program on the JVM, Node.js (fastLinkJS, fullLinkJS) and as a native image.
    Checks.conformanceCheck := Def.uncached {
      val conv    = fileConverter.value
      val jvmCp   = (tests / Runtime / fullClasspath).value.map(e => conv.toPath(e.data).toFile)
      val _       = (testsJS / Compile / fastLinkJS).value
      val fastDir = (testsJS / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
      val _       = (testsJS / Compile / fullLinkJS).value
      val fullDir = (testsJS / Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value
      Conformance.run(
        jvmCp,
        "com.anjunar.scalaee.property.conformance.Main",
        Seq("js-fastLinkJS" -> fastDir / "main.js", "js-fullLinkJS" -> fullDir / "main.js"),
        sys.env.get("SCALA_EE_SKIP_NATIVE_IMAGE").isEmpty,
        (ThisBuild / baseDirectory).value / "tests" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase1" / "conformance",
        streams.value.log
      )
    },
    // Phase 5 (21): MiMa and TASTy-MiMa: the self-test, the API against itself, the API against SCALA_EE_API_BASELINE.
    ApiCheck.apiCheck := Def.uncached {
      val conv     = fileConverter.value
      val log      = streams.value.log
      def files(cp: Classpath): Seq[File] = cp.map(e => conv.toPath(e.data).toFile)
      val tool     = files((apiCheckTool / Runtime / fullClasspath).value)
      val _        = (apiFixtureV1 / Compile / compile).value
      val _        = (apiFixtureV2 / Compile / compile).value
      val _        = (core / Compile / compile).value
      val _        = (resolution / Compile / compile).value
      val _        = (path / Compile / compile).value
      val _        = (javafx / Compile / compile).value
      val _        = (policy / Compile / compile).value
      val _        = (policyTestkit / Compile / compile).value
      val out      = (ThisBuild / baseDirectory).value / "target" / "phase5" / "api"
      val coreDir  = (core / Compile / classDirectory).value
      val coreCp   = files((core / Compile / dependencyClasspath).value)
      val resDir   = (resolution / Compile / classDirectory).value
      val resCp    = files((resolution / Compile / dependencyClasspath).value)
      val pathDir  = (path / Compile / classDirectory).value
      val pathCp   = files((path / Compile / dependencyClasspath).value)
      val fxDir    = (javafx / Compile / classDirectory).value
      val fxCp     = files((javafx / Compile / dependencyClasspath).value)
      // The Property Policy and its kit (policy 18.2, PP5): frozen like the others.
      val polDir   = (policy / Compile / classDirectory).value
      val polCp    = files((policy / Compile / dependencyClasspath).value)
      val kitDir   = (policyTestkit / Compile / classDirectory).value
      val kitCp    = files((policyTestkit / Compile / dependencyClasspath).value)
      // What is not API (the internal package, private[property] members): api-check/exclusions.txt. The fixture is
      // compared without it, so that the self-test sees every difference.
      val notApi   = ApiCheck.exclusions((ThisBuild / baseDirectory).value / "api-check" / "exclusions.txt")
      val selfTest = ApiCheck.compare(tool, "fixture", (apiFixtureV1 / Compile / classDirectory).value,
        (apiFixtureV2 / Compile / classDirectory).value, files((apiFixtureV1 / Compile / dependencyClasspath).value), Nil, out, log)
      val same = Seq(
        ApiCheck.compare(tool, "core-itself", coreDir, coreDir, coreCp, notApi, out, log),
        ApiCheck.compare(tool, "resolution-itself", resDir, resDir, resCp, notApi, out, log),
        ApiCheck.compare(tool, "path-itself", pathDir, pathDir, pathCp, notApi, out, log),
        // The JavaFX bridge (24.7, criterion 5): against itself, and against the release like the others (Q-P66).
        ApiCheck.compare(tool, "javafx-itself", fxDir, fxDir, fxCp, notApi, out, log),
        ApiCheck.compare(tool, "policy-itself", polDir, polDir, polCp, notApi, out, log),
        ApiCheck.compare(tool, "policy-testkit-itself", kitDir, kitDir, kitCp, notApi, out, log)
      )
      val corePrevious = (core / mimaPreviousClassfiles).value.values.toSeq
      val resPrevious  = (resolution / mimaPreviousClassfiles).value.values.toSeq
      val pathPrevious = (path / mimaPreviousClassfiles).value.values.toSeq
      val fxPrevious   = (javafx / mimaPreviousClassfiles).value.values.toSeq
      val polPrevious  = (policy / mimaPreviousClassfiles).value.values.toSeq
      val kitPrevious  = (policyTestkit / mimaPreviousClassfiles).value.values.toSeq
      val released =
        corePrevious.map(f => ApiCheck.compare(tool, "core-release", f, coreDir, coreCp, notApi, out, log)) ++
          resPrevious.map(f => ApiCheck.compare(tool, "resolution-release", f, resDir, resCp, notApi, out, log)) ++
          pathPrevious.map(f => ApiCheck.compare(tool, "path-release", f, pathDir, pathCp, notApi, out, log)) ++
          fxPrevious.map(f => ApiCheck.compare(tool, "javafx-release", f, fxDir, fxCp, notApi, out, log)) ++
          // The policy's and the kit's jars hold what Reflection's plug-in generates (the policy's two described traits,
          // the kit's model): descriptors (`…$$Reflection`), packed without the TASTy files their class files name, so
          // that MiMa fails on them, and a module in `reflection.generated`. None is API (the registry finds them by
          // name), and none is in the "itself" rows, which compare the compiler's classes only (policy PP5 report 2).
          Seq("policy-release" -> (polPrevious, polDir, polCp), "policy-testkit-release" -> (kitPrevious, kitDir, kitCp))
            .flatMap { case (label, (previous, dir, cp)) =>
              previous.map { f =>
                val unpacked = out / (label + "-classes")
                IO.delete(unpacked)
                IO.unzip(f, unpacked, new NameFilter {
                  def accept(n: String) = !n.contains("$$Reflection") && !n.startsWith("com/anjunar/scalaee/reflection/generated/")
                })
                ApiCheck.compare(tool, label, unpacked, dir, cp, notApi, out, log)
              }
            }
      ApiCheck.report(selfTest, same, released, notApi, scalaVersion.value, out, log)
    },
    // Q-P14: Scala Native links the conformance program (and runs it; its log is compared like the others).
    Checks.nativeLinkCheck := Def.uncached {
      val conv   = fileConverter.value
      val native = conv.toPath((testsNative / Compile / nativeLink).value).toFile
      Conformance.runNative(
        native,
        (ThisBuild / baseDirectory).value / "tests" / "golden",
        (ThisBuild / baseDirectory).value / "target" / "phase1" / "conformance",
        streams.value.log
      )
    }
  )
