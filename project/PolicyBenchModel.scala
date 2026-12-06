import sbt.*

/** B-PP6 (docs/policy/ARCHITECTURE.md 15): a model and a policy of the application's size, generated for policy-bench.
  * `Types` final classes below one abstract base, five properties each (an owner's id, a string, an int read and written
  * by administrators, a list, an optional link to the next type), 702 logical properties in all; one section per type,
  * every second one with an `ownedBy`, and one for the base class. Generated rather than written, so that the size is a
  * parameter and the sources stay out of the repository.
  */
object PolicyBenchModel {
  val Types = 140
  private val PerFile = 10

  private def name(i: Int): String = f"T$i%03d"

  def generate(dir: File): Seq[File] = {
    val modelPackage = "com.anjunar.scalaee.property.policy.bench.model"
    val model = dir / "bench" / "model" / "Model.scala"
    IO.write(model, (Seq(
      s"package $modelPackage",
      "",
      "import java.util.UUID",
      "",
      "import com.anjunar.scalaee.property.{ListProperty, Property}",
      "",
      "abstract class Entity:",
      "  val id      = Property[UUID](null)",
      "  val version = Property(0L)",
      ""
    ) ++ (0 until Types).flatMap { i =>
      Seq(
        s"final class ${name(i)} extends Entity:",
        "  val ownerId = Property[UUID](null)",
        "  val name    = Property(\"\")",
        "  val count   = Property(0)",
        "  val tags    = ListProperty[String]()",
        s"  val next    = Property[Option[${name((i + 1) % Types)}]](None)",
        ""
      )
    }).mkString("\n"))

    val sections = (0 until Types).grouped(PerFile).zipWithIndex.map { case (group, k) =>
      val file = dir / "bench" / s"Sections$k.scala"
      IO.write(file, (Seq(
        "package com.anjunar.scalaee.property.policy.bench",
        "",
        "import java.util.UUID",
        "",
        "import com.anjunar.scalaee.property.policy.TypeRules",
        s"import $modelPackage.*",
        "",
        s"object Sections$k:",
        "  import BenchAccess.*",
        ""
      ) ++ group.flatMap { i =>
        Seq(
          s"  val ${name(i).toLowerCase}: TypeRules[BenchCaller, UUID] = rules[${name(i)}] { t =>",
          if (i % 2 == 0) "    ownedBy(t.ownerId)" else "    readable(t.id, owner)",
          "    default(write = whileNew || owner)",
          "    readable(t.ownerId, owner)",
          "    readable(t.name)",
          "    readable(t.count, administrator); writable(t.count, administrator)",
          "    readable(t.tags)",
          "    readable(t.next)",
          "  }"
        )
      } ++ Seq(
        "",
        s"  val all: Seq[TypeRules[BenchCaller, UUID]] = Seq(${group.map(i => name(i).toLowerCase).mkString(", ")})",
        ""
      )).mkString("\n"))
      file
    }.toVector

    val all = dir / "bench" / "AllSections.scala"
    IO.write(all, Seq(
      "package com.anjunar.scalaee.property.policy.bench",
      "",
      "import java.util.UUID",
      "",
      "import com.anjunar.scalaee.property.policy.TypeRules",
      "import com.anjunar.scalaee.property.policy.bench.model.Entity",
      "",
      "object AllSections:",
      "  val entity: TypeRules[BenchCaller, UUID] = BenchAccess.rules[Entity] { e => BenchAccess.readable(e.id); BenchAccess.readable(e.version) }",
      s"  def all: Seq[TypeRules[BenchCaller, UUID]] = entity +: (${sections.indices.map(k => s"Sections$k.all").mkString(" ++ ")})",
      ""
    ).mkString("\n"))

    model +: sections :+ all
  }
}
