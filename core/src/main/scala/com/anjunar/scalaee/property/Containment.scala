package com.anjunar.scalaee.property

/** A holder's containment hook (7.10, 1.1): told, inside every operation that changes the holder's content, which
  * elements left it and which entered it. A `ListProperty`, a `SetProperty` or a `Property` takes one, with
  * `containment(hook)`; the ORM keeps the `@Owner` members of owned entities with it (its XR-O5).
  *
  * The holder calls it after the operation stored its elements and moved the holder's version, before the operation
  * returns and before any listener runs, also inside `Property.batch` and inside a listener; the holder's operation
  * is a batch, so the hook's own writes are delivered after it and coalesce with it (11.3). Within one operation every
  * `left` comes before every `entered`. A list reports occurrences: removing one of two equal elements reports it as
  * left. `move`, `sortInPlace`, `fill` and a load report nothing; a `Property` reports `left(old)` and `entered(new)`
  * for an effective write. If the hook throws, the operation's change stays and is delivered, the throwable propagates
  * from the operation, and the elements not yet reported are not reported (8.7).
  */
trait Containment[-A]:
  /** `element` left the holder. */
  def left(element: A): Unit

  /** `element` entered the holder. */
  def entered(element: A): Unit
