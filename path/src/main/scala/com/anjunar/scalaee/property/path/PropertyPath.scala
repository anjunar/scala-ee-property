package com.anjunar.scalaee.property.path

import com.anjunar.scalaee.reflection.TypeToken

/** One step of a canonical path (docs/ARCHITECTURE.md 23.4). Closed until 2.0: consumers match it exhaustively, so a
  * new kind of step, such as a narrowing to a subtype, is a major version (23.3).
  */
enum PathStep:
  /** A member of the type reached so far: a logical property of it, once resolved. */
  case Member(name: String)

  /** Each element of a list or set: a list or set property, or a collection of the closed table (23.3). */
  case Element

  /** Each key of a map: a map property, or a map of the closed table. */
  case Key

  /** Each value of a map: a map property, or a map of the closed table. */
  case Value

/** A canonical path: a root type and steps (docs/ARCHITECTURE.md 23.2, 23.4). Immutable and instance-free; two paths
  * are equal when their root types and their steps are equal, wherever they were written. `E` is the root's Scala
  * type; `V` is the type the resolver reaches at the last step: a scalar property's value type, otherwise the last
  * member's declared type, after `each`, `eachKey` or `eachValue` the element, key or value type (23.3).
  *
  * Application code writes paths as selectors, `PropertyPath[User](_.addresses.each.city)`; the engine resolves them
  * (`PropertyResolver.resolve(path)` in `scala-ee-property-resolution`).
  */
final class PropertyPath[E, V] private (val root: TypeToken[E], val steps: IndexedSeq[PathStep]):
  private val hash = root.hashCode * 31 + steps.hashCode

  /** This path followed by `next`, which starts where this one ends. */
  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W] = new PropertyPath[E, W](root, steps ++ next.steps)

  /** `User.addresses[*].city`, for people and logs; the root as Reflection shows its type. */
  def render: String =
    val b = new java.lang.StringBuilder(root.tpe.show)
    steps.foreach {
      case PathStep.Member(n) => b.append('.').append(n)
      case PathStep.Element   => b.append("[*]")
      case PathStep.Key       => b.append("{key}")
      case PathStep.Value     => b.append("{value}")
    }
    b.toString

  override def equals(other: Any): Boolean = other match
    case p: PropertyPath[?, ?] => (p eq this) || (p.hash == hash && p.root == root && p.steps == steps)
    case _                     => false

  override def hashCode: Int    = hash
  override def toString: String = render

object PropertyPath:
  /** The path a selector names: `PropertyPath[User](_.home.get.street)` is a `PropertyPath[User, String]`. The lambda
    * is never called; a macro turns it into steps at compile time and computes `V` (23.3). `.get` on a scalar property
    * or an `Option` is notation for its value; `each`, `eachKey` and `eachValue` walk into collections and maps. A
    * member of a property, an `Option` or a collection, a method with arguments, a standard library type other than
    * `Option` and the collections of the closed table, and anything that is not a chain of members fail to compile.
    */
  transparent inline def apply[E](inline select: E => Any)(using root: TypeToken[E]): PropertyPath[E, ?] =
    ${ PathMacros.selector[E]('select, 'root) }

  /** Several selectors at once, for a consumer's API that takes a variable number of them: its `inline` method
    * forwards its `inline` varargs here (`PropertyPath.all[E](selectors*)`).
    */
  inline def all[E](inline selectors: (E => Any)*)(using root: TypeToken[E]): Seq[PropertyPath[E, ?]] =
    ${ PathMacros.all[E]('selectors, 'root) }

  /** The empty path: the root itself, where a framework that walks models starts (23.4). */
  def root[E](using root: TypeToken[E]): PropertyPath[E, E] = new PropertyPath[E, E](root, Vector.empty)

  /** A path from steps, with `V` unknown until it is resolved. The selector macro expands to a call of it, so it is
    * binary API of every compiled selector (23.4); a framework that has names at run time checks them against the
    * model instead (`PropertyModel.property(name)` and `ResolvedPath.child`). The steps are copied into an array of
    * their own: a path is immutable even when the caller passes an array (`fromSteps(root, array*)`) and changes it
    * afterwards. `toIndexedSeq` keeps the caller's array, and so does `Vector.from` on Scala Native (E-P66).
    */
  def fromSteps[E](root: TypeToken[E], steps: PathStep*): PropertyPath[E, ?] =
    new PropertyPath[E, Any](root, scala.collection.immutable.ArraySeq.unsafeWrapArray(steps.toArray))
