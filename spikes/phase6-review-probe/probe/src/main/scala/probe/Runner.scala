package probe

import java.net.URLClassLoader
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}

import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

import com.anjunar.scalaee.property.resolution.PropertyResolver

/** The review's snippet runner (phase 6 review; target/phase6-review only).
  *
  * `probe/run <out file> <snippet file>... [--opt=<scalac option>]... [--only=<substring of a case name>]`
  *
  * A snippet file holds cases: a line `=== name`, optional top-level code, a line `---`, then the body of
  * `def run(using resolver: PropertyResolver): Any`. Each case is compiled on its own by the compiler itself, on this
  * program's class path, so the model, the DSL and the probes are compiled apart from it; the errors are printed, or
  * the case is loaded and run and its result printed.
  */
object Runner:
  private val header =
    """package snip
      |import com.anjunar.scalaee.property.*
      |import com.anjunar.scalaee.property.path.*
      |import com.anjunar.scalaee.property.resolution.*
      |import com.anjunar.scalaee.reflection.TypeToken
      |import probe.Probe.*
      |import probe.model.*
      |import probe.jmodel.*
      |""".stripMargin

  private final case class Case(name: String, top: List[String], body: List[String])

  private def parse(file: Path): List[Case] =
    val out   = ListBuffer.empty[Case]
    var name  = ""
    var lines = ListBuffer.empty[String]
    def flush(): Unit =
      if name.nonEmpty then
        val all = lines.toList
        val cut = all.indexWhere(_.trim == "---")
        val (top, body) = if cut < 0 then (Nil, all) else (all.take(cut), all.drop(cut + 1))
        out += Case(name, top, body.filter(_.trim.nonEmpty))
      lines = ListBuffer.empty
    Files.readAllLines(file, StandardCharsets.UTF_8).asScala.foreach { line =>
      if line.startsWith("=== ") then
        flush()
        name = line.drop(4).trim
      else if !line.startsWith("//#") then lines += line
    }
    flush()
    out.toList

  def main(args: Array[String]): Unit =
    val classpath = sys.props("probe.classpath")
    val options   = args.toList.filter(_.startsWith("--opt=")).map(_.drop(6))
    val only      = args.toList.filter(_.startsWith("--only=")).map(_.drop(7))
    val plain     = args.toList.filterNot(_.startsWith("--"))
    val outFile   = Paths.get(plain.head)
    val log       = ListBuffer.empty[String]
    def say(s: String): Unit =
      log += s
      println(s)
    say(s"scala ${dotty.tools.dotc.config.Properties.versionNumberString}; java ${sys.props("java.version")}; options ${options.mkString(" ")}")
    val work = Files.createTempDirectory("phase6-probe")
    var n    = 0
    for file <- plain.tail; c <- parse(Paths.get(file)) if only.isEmpty || only.exists(c.name.contains) do
      n += 1
      val dir = Files.createDirectory(work.resolve(s"c$n"))
      val src = dir.resolve("Snippet.scala")
      val text = header + c.top.mkString("\n") + "\nobject S:\n  def run(using resolver: PropertyResolver): Any =\n" +
        c.body.map("    " + _).mkString("\n") + "\n"
      Files.writeString(src, text)
      say(s"=== ${c.name}")
      (c.top ++ c.body).foreach(l => say(s"  > $l"))
      val reporter =
        try dotty.tools.dotc.Main.process((options ++ List("-classpath", classpath, "-d", dir.toString, "-color:never", src.toString)).toArray)
        catch
          case e: Throwable =>
            say(s"  COMPILER THREW ${e.getClass.getName}: ${String.valueOf(e.getMessage).linesIterator.take(6).mkString(" / ")}")
            e.getStackTrace.take(8).foreach(f => say(s"      at $f"))
            null
      if reporter != null then
        reporter.allWarnings.foreach(w => say(s"  WARNING ${w.message.linesIterator.take(6).mkString(" / ")}"))
        if reporter.hasErrors then
          reporter.allErrors.foreach(e => say(s"  ERROR ${e.message.linesIterator.take(12).mkString(" / ")}"))
        else
          val loader = new URLClassLoader(Array(dir.toUri.toURL), getClass.getClassLoader)
          try
            val module = loader.loadClass("snip.S$").getField("MODULE$").get(null)
            val result = module.getClass.getMethod("run", classOf[PropertyResolver]).invoke(module, new PropertyResolver)
            String.valueOf(result).linesIterator.foreach(l => say(s"  RESULT $l"))
          catch
            case e: java.lang.reflect.InvocationTargetException =>
              val t = e.getCause
              say(s"  THREW ${t.getClass.getName}: ${String.valueOf(t.getMessage).linesIterator.take(6).mkString(" / ")}")
              t.getStackTrace.take(5).foreach(f => say(s"      at $f"))
            case e: Throwable =>
              say(s"  LOAD FAILED ${e.getClass.getName}: ${e.getMessage}")
    Files.createDirectories(outFile.toAbsolutePath.getParent)
    Files.write(outFile, log.asJava, StandardCharsets.UTF_8)
    println(s"$n cases; results in $outFile")
