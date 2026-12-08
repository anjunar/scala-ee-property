// Scala EE Property, phase 1 (docs/ARCHITECTURE.md 3.4, 20; docs/phase1/report.md).
// projectMatrix rows for the JVM, Scala.js and Scala Native (Q-P14: Scala Native linked, run and compared), the versions
// Scala EE Reflection builds its matrix with on sbt 2.1 (Refl. 13.7). JMH on HotSpot for the budgets of 17.3.
addSbtPlugin("org.scala-js"       % "sbt-scalajs"      % "1.23.0")
addSbtPlugin("org.scala-native"   % "sbt-scala-native" % "0.5.13")
addSbtPlugin("pl.project13.scala" % "sbt-jmh"          % "0.4.8")
// Phase 3: Scala EE Reflection's published plugin (read-only, from ~/.ivy2/local), enabled only on the resolution
// engine's test project and the pilots; it is not triggered elsewhere (noTrigger), so the core stays free of it (3.2).
// Reflection 1.0 (Q-P59); since 2026-12-08 the family's 1.0.1 (docs/release.md), its snapshot until Reflection's release
// commit; the same version as reflectionV.
addSbtPlugin("com.anjunar" % "sbt-scala-ee-reflection" % "1.0.1-SNAPSHOT")
// Phase 5 (21): MiMa's plug-in resolves the published release the API is compared with (project/ApiCheck.scala).
addSbtPlugin("com.typesafe" % "sbt-mima-plugin" % "1.2.1")
// Signing for Maven Central (docs/release.md), as in Scala EE Reflection. The keys stay with the owner; nothing in this
// build signs or publishes on its own.
addSbtPlugin("com.github.sbt" % "sbt-pgp" % "2.4.0")
