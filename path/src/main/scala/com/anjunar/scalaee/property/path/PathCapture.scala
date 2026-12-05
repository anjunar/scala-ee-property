package com.anjunar.scalaee.property.path

import scala.annotation.compileTimeOnly

/** One evaluation of a consumer DSL's entry point (docs/ARCHITECTURE.md 23.3, nested entry points): a subquery's
  * parameters have a scope of their own, so that slot 0 of the outer query and slot 0 of the inner one stay apart.
  * Compared by identity; neither a thread-local nor a global. Its constructor is binary API: every entry point
  * expands to a call of it (23.4).
  */
final class PathScope:
  override def toString: String = "PathScope@" + Integer.toHexString(System.identityHashCode(this))

/** A path captured inside an entry point (23.3, 23.4): the scope of the evaluation, the position of the entity
  * parameter it starts at, and the canonical path, equal to the one the selector form gives. `apply` is binary API.
  */
final case class Captured[V](scope: PathScope, slot: Int, path: PropertyPath[?, V])

/** The capture protocol, for authors of consumer DSLs, not for application code (23.3). A DSL's operators are `inline`
  * and pass their path argument to `path`; its entry point is `inline` (or `transparent inline`) and passes its lambda
  * to `rooted1` to `rooted4`, which remove the lambda's parameters: the body runs without any entity. Any use of an
  * entity parameter that is not the root of a captured path fails to compile, and so does a parameter declared with
  * another type than the entry point's.
  */
object PathCapture:
  /** The path `p` names, starting at an entity parameter of the entry point being built. `V` must be exactly the type
    * the path reaches (23.3): an operator defined on every type, or on the covariant `ReadOnlyProperty`, that infers
    * `Status | Int` for `u.status === 5` is rejected.
    */
  inline def path[V](inline p: Any): Captured[V] = ${ CaptureMacros.path[V]('p) }

  /** A DSL's entry point with one entity parameter: `query[User] { u => … }`. */
  inline def rooted1[A, R](inline body: A => R): R = ${ CaptureMacros.rooted1[A, R]('body) }

  /** An entry point with two entity parameters, a self-join: `query2[User, User] { (u, m) => … }`. */
  inline def rooted2[A, B, R](inline body: (A, B) => R): R = ${ CaptureMacros.rooted2[A, B, R]('body) }

  /** An entry point with three entity parameters. */
  inline def rooted3[A, B, C, R](inline body: (A, B, C) => R): R = ${ CaptureMacros.rooted3[A, B, C, R]('body) }

  /** An entry point with four entity parameters. */
  inline def rooted4[A, B, C, D, R](inline body: (A, B, C, D) => R): R =
    ${ CaptureMacros.rooted4[A, B, C, D, R]('body) }

/** The markers between `path` and the entry points (23.3). Whatever survives expansion is a compile error. */
private[property] object CaptureMarker:
  /** `path` found a path at a parameter and leaves it for the entry point, which supplies scope and slot. It survives only where no entry point declares the parameter: a predicate built outside a query, a path at a
    * parameter of another lambda, a fragment that is a plain method.
    */
  @compileTimeOnly("a property path may only start at an entity parameter of the entry point (query, policy) being built")
  def slot[V](parameter: Any, path: PropertyPath[?, V]): Captured[V] =
    throw UnsupportedOperationException("a property path outside an entry point")

  /** Any use of an entity parameter that is no path (reading a value, passing the entity on): the entry point replaces
    * the parameter by it, and it fails to compile.
    */
  @compileTimeOnly("the entity parameter of a query or policy may only be used as the root of a property path")
  def root[A](scope: PathScope, slot: Int): A = throw UnsupportedOperationException("an entity parameter outside a path")
