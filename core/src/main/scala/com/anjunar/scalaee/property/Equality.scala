package com.anjunar.scalaee.property

/** How a property decides that a write is not a change (6.2). */
trait Equality[-T]:
  def equal(a: T, b: T): Boolean

object Equality:
  /** Scala's `==`, with NaN equal to NaN (Float and Double). The default everywhere (ADR-P04). `NaN` inside a
    * container compares through the container's own `==` and is platform-dependent [U] (6.2).
    */
  val natural: Equality[Any] = new Equality[Any]:
    def equal(a: Any, b: Any): Boolean = a == b || (isNaN(a) && isNaN(b))
    override def toString              = "Equality.natural"

  /** Reference identity: for mutable values, and for large immutable values compared by identity. */
  val reference: Equality[AnyRef] = new Equality[AnyRef]:
    def equal(a: AnyRef, b: AnyRef): Boolean = a eq b
    override def toString                    = "Equality.reference"

  /** Every effective write is a change, also of an equal value; writes still coalesce within a delivery (6.3). */
  val never: Equality[Any] = new Equality[Any]:
    def equal(a: Any, b: Any): Boolean = false
    override def toString              = "Equality.never"

  private def isNaN(x: Any): Boolean = x match
    case d: Double => d.isNaN
    case f: Float  => f.isNaN
    case _         => false
