package measure

import java.nio.file.{Files, Path, Paths}

import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

/** Measures what 100 queries in the lambda form add to a compilation (A-P12): the model and the DSL alone, then with a
  * generated file of 100 queries, each query four paths. Cold: a new JVM per compilation (`dotty.tools.dotc.Main`),
  * five alternating rounds. Warm: in this JVM, after three warm-up rounds, ten alternating rounds. Also the size of the
  * class files the queries compile to. Arguments: the directory of Model.scala and Dsl.scala.
  */
object Measure:
  private val shapes = Vector(
    (i: Int) => s"""query[Commission] { c => select(c).where(c.status === CommissionStatus.Open).where(c.buyer.name like "A$i%").orderBy(c.price.desc) }""",
    (i: Int) => s"""query[Commission] { c => select(c).where(c.price gt ${i}L).where(c.seller.manager.name === "m$i").orderBy(c.title.asc) }""",
    (i: Int) => s"""query[Commission] { c => select(c).where(c.tags.each.label === "t$i").where(c.buyer sameAs c.seller).orderBy(c.id.asc) }""",
    (i: Int) => s"""query[Commission] { c => select(c).where(c.attributes.eachKey === "k$i").where(c.attributes.eachValue === "v").orderBy(c.buyer.email.desc) }""",
    (i: Int) => s"""query[Person] { p => select(p).where(p.manager.manager.name like "B$i%").where(p.email === "e$i").orderBy(p.id.desc) }"""
  )

  def generate(n: Int): String =
    val defs = (0 until n).map(i => s"  def q$i: Select = ${shapes(i % shapes.size)(i)}")
    defs.mkString("package queries\n\nimport com.anjunar.scalaee.property.path.*\n\nobject Queries:\n", "\n", "\n")

  private def median(xs: Seq[Long]): Long = xs.sorted.apply(xs.size / 2)

  def main(args: Array[String]): Unit =
    val sources = Paths.get(args(0)).toAbsolutePath
    val work    = Files.createTempDirectory("compile-time")
    Files.writeString(work.resolve("Queries.scala"), generate(100))
    val base   = Seq(sources.resolve("Model.scala"), sources.resolve("Dsl.scala")).map(_.toString)
    val full   = base :+ work.resolve("Queries.scala").toString
    val cp     = System.getProperty("java.class.path")
    val java   = Paths.get(System.getProperty("java.home"), "bin", "java").toString
    var serial = 0

    def out(): Path =
      serial += 1
      Files.createDirectories(work.resolve(s"out-$serial"))

    def cold(files: Seq[String]): Long =
      val cmd = Seq(java, "-cp", cp, "dotty.tools.dotc.Main", "-classpath", cp, "-d", out().toString) ++ files
      val t0  = System.nanoTime()
      val code = ProcessBuilder(cmd.asJava).inheritIO().start().waitFor()
      val ms   = (System.nanoTime() - t0) / 1000000
      if code != 0 then sys.error(s"compilation failed: $code")
      ms

    def warm(files: Seq[String]): (Long, Path) =
      val dir = out()
      val t0  = System.nanoTime()
      val rep = dotty.tools.dotc.Main.process((Seq("-classpath", cp, "-d", dir.toString) ++ files).toArray)
      val ms  = (System.nanoTime() - t0) / 1000000
      if rep.hasErrors then sys.error("compilation failed")
      (ms, dir)

    println(s"compiler ${dotty.tools.dotc.config.Properties.versionNumberString}, JVM ${System.getProperty("java.version")}")
    val coldBase = ListBuffer.empty[Long]
    val coldFull = ListBuffer.empty[Long]
    for _ <- 1 to 5 do
      coldBase += cold(base)
      coldFull += cold(full)
    for _ <- 1 to 3 do { warm(base); warm(full) }
    val warmBase = ListBuffer.empty[Long]
    val warmFull = ListBuffer.empty[Long]
    var lastFull: Path = null
    for _ <- 1 to 10 do
      warmBase += warm(base)._1
      val (ms, dir) = warm(full)
      warmFull += ms
      lastFull = dir
    val queryClasses = Files.walk(lastFull.resolve("queries")).iterator.asScala
      .filter(p => p.getFileName.toString.startsWith("Queries") && p.toString.endsWith(".class")).toSeq
    val bytes = queryClasses.map(Files.size).sum
    println(s"cold, a new JVM per compilation (ms): model and DSL ${coldBase.mkString(", ")}; with 100 queries ${coldFull.mkString(", ")}")
    println(s"cold medians: ${median(coldBase.toSeq)} ms and ${median(coldFull.toSeq)} ms; 100 queries add ${median(coldFull.toSeq) - median(coldBase.toSeq)} ms")
    println(s"warm, in one JVM after three rounds (ms): model and DSL ${warmBase.mkString(", ")}; with 100 queries ${warmFull.mkString(", ")}")
    println(s"warm medians: ${median(warmBase.toSeq)} ms and ${median(warmFull.toSeq)} ms; 100 queries add ${median(warmFull.toSeq) - median(warmBase.toSeq)} ms")
    println(s"the queries' class files: ${queryClasses.size} files, $bytes bytes (${bytes / 100} bytes per query)")
