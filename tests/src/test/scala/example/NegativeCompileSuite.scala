package example

/** Layer L6 of 22.1: negative compile checks, from outside the core's package. */
class NegativeCompileSuite extends munit.FunSuite:

  test("an untracked read p() outside computed does not compile (5.4)") {
    val errors = compileErrors("""
      val p = com.anjunar.scalaee.property.Property(1)
      p()
    """)
    assert(errors.contains("only possible inside `computed"), errors)
  }

  test("Tracking cannot be implemented outside the core (5.4)") {
    val errors = compileErrors("new com.anjunar.scalaee.property.Tracking {}")
    assert(errors.nonEmpty, errors)
  }

  // "ReadOnlyProperty cannot be implemented outside the core (ADR-P02)" is in src/test/scala-lts: its snippet crashes
  // Scala 3.10.1 inside `compileErrors` (spikes/scala-next-typecheckerrors, E-P20).

  test("Property is final and its constructor private (ADR-P02)") {
    assert(compileErrors("class P extends com.anjunar.scalaee.property.Property[Int](null)").nonEmpty)
    assert(compileErrors("new com.anjunar.scalaee.property.Property[Int](null)").nonEmpty)
  }

  test("a tracked read through a Tracking outside a body compiles only with an explicit Tracking (5.4)") {
    // The compiler cannot see an escaped tracker; the run-time check rejects it (conformance: computed-escaped-tracker).
    assert(compileErrors("""
      import com.anjunar.scalaee.property.*
      def f(using Tracking): Int = Property(1)()
    """).isEmpty)
  }
