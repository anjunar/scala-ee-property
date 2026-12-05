package example

/** Layer L6 of 22.1: negative compile checks of ADR-P02 from outside the core's package.
  *
  * Compiled on the LTS (3.9) only: Scala 3.10.1 crashes inside `compileErrors` on this snippet, while it builds the "add
  * missing methods" code action (spikes/scala-next-typecheckerrors, E-P20). The build adds this directory for 3.9.x.
  */
class ClosedHierarchyCompileSuite extends munit.FunSuite:

  test("ReadOnlyProperty cannot be implemented outside the core (ADR-P02)") {
    val errors = compileErrors("""
      new com.anjunar.scalaee.property.ReadOnlyProperty[Int]:
        def get: Int = 1
    """)
    assert(errors.contains("private[property] def node"), errors)
  }

  test("Observable cannot be implemented outside the core (ADR-P02)") {
    val errors = compileErrors("""
      new com.anjunar.scalaee.property.Observable:
        override def onInvalidate(listener: () => Unit) = com.anjunar.scalaee.property.Subscription.empty
    """)
    assert(errors.contains("private[property] def node"), errors)
  }
