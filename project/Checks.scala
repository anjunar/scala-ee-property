import sbt.*

/** The checks of the root project (docs/phase1/report.md, docs/phase3/report.md, docs/phase4/report.md). */
object Checks {
  @transient val forbiddenApiCheck = taskKey[Unit]("22.4: scans the core's class files for forbidden APIs")
  @transient val conformanceCheck  = taskKey[Unit]("22.2: runs the conformance program on the JVM, Node.js and as a native image and compares every log with its golden file")
  @transient val nativeLinkCheck   = taskKey[Unit]("Q-P14: links the conformance program with Scala Native, runs it and compares its logs")
  @transient val resolutionForbiddenApiCheck = taskKey[Unit]("22.4 for the resolution engine: its class files against the forbidden APIs, Scala EE Reflection allowed")
  @transient val resolutionCheck   = taskKey[Unit]("Phase 3: runs the resolution engine's conformance program on the JVM, Node.js and as a native image and compares every log with its golden file")
  @transient val pilotsCheck       = taskKey[Unit]("Phase 4: runs the consumer pilots' program on the JVM, Node.js and as a native image and compares every log with its golden file")
  @transient val pathForbiddenApiCheck = taskKey[Unit]("Phase 6 (22.4, Q-P56): the path artifact's class files against the forbidden APIs: no class of the core, Reflection's api only")
  @transient val resolutionNativeCheck = taskKey[Unit]("Phase 6 (Q-P57): links the resolution engine's conformance program with Scala Native, runs it and compares its logs")
  @transient val pilotsNativeCheck = taskKey[Unit]("Phase 6c (criterion 9): links the pilots' program with Scala Native, runs it and compares its logs")
  @transient val javafxForbiddenApiCheck = taskKey[Unit]("Phase 7 (22.4, Q-P64): the JavaFX bridge's class files against the forbidden APIs: javafx-base's javafx.beans, javafx.collections and javafx.util only, no weak listeners, the core's public API only")
  @transient val javafxCheck = taskKey[Unit]("Phase 7 (24.7, criterion 2): runs the JavaFX bridge's conformance program on the JVM and as a native image and compares every log with its golden file")
  @transient val policyForbiddenApiCheck = taskKey[Unit]("Phase PP1 (policy 3, 18): the Property Policy's class files against the forbidden APIs: Reflection's api only, no Jakarta, no sibling framework")
  @transient val policyCheck = taskKey[Unit]("Phase PP1 (policy 18): runs the policy's conformance program on the JVM, Node.js and as a native image and compares every log with its golden file")
}
