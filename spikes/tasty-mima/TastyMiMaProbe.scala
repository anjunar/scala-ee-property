//> using scala 3.10.1
//> using dep ch.epfl.scala::tasty-mima:1.4.1
//> using dep ch.epfl.scala::tasty-query:1.10.0

// Phase 5 (21): can TASTy-MiMa 1.4.1, with tasty-query 1.10.0 in place of its own 1.6.1, read the TASTy of Scala 3.9
// and 3.10 and report incompatible changes? There is no sbt 2 plug-in for TASTy-MiMa, so the build would call it as a
// library. Arguments: the old and the new classpath entry, then the shared classpath (the JDK is added).
// Run (PowerShell): see docs/evidence/README.md, E-P42.

import java.nio.file.{FileSystems, Path, Paths}
import java.net.URI
import scala.jdk.CollectionConverters.*

@main def probe(oldEntry: String, newEntry: String, shared: String*): Unit =
  // The JDK: java.base only; walking all of "modules" fails on GraalVM's own modules (a MatchError in tasty-query).
  val jrt     = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("modules", "java.base")
  val cp      = jrt :: shared.map(Paths.get(_)).toList
  val oldPath = Paths.get(oldEntry)
  val newPath = Paths.get(newEntry)
  val mima: tastymima.intf.TastyMiMa = tastymima.TastyMiMa(tastymima.intf.Config())
  val t0      = System.nanoTime()
  val problems = mima.analyze((cp :+ oldPath).asJava, oldPath, (cp :+ newPath).asJava, newPath).asScala.toList
  val ms      = (System.nanoTime() - t0) / 1000000
  println(s"$oldEntry -> $newEntry: ${problems.size} problem(s) in $ms ms")
  for p <- problems.sortBy(_.getPathString) do println(s"  ${p.getKind}: ${p.getPathString}: ${p.getDescription}")
