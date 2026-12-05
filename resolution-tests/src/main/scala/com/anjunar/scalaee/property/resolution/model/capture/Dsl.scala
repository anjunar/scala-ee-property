package com.anjunar.scalaee.property.resolution.model.capture

import scala.collection.mutable.ListBuffer

import com.anjunar.scalaee.property.{Property, ReadOnlyProperty}
import com.anjunar.scalaee.property.path.*

// A test DSL on the capture protocol (docs/ARCHITECTURE.md 23.3, 23.4; phase 6b): a property policy and a SQL-like
// query, as small as the criteria need, in the test sources and not shipped. Neither consumer knows the other; both see
// only PathCapture, Captured and PathScope.

// ---- the policy -----------------------------------------------------------------------------------------------------

enum Access:
  case Readable, Writable

final case class Rule(access: Access, path: Captured[?])

final class Policy[E](val rules: List[Rule])

/** Collects the rules of one `policy { … }` evaluation: created per evaluation, never shared. */
final class PolicyBuilder[E]:
  private val rules = ListBuffer.empty[Rule]
  def add(rule: Rule): Unit = rules += rule
  def result: Policy[E]     = Policy[E](rules.toList)

inline def policy[E](inline body: E => PolicyBuilder[E] ?=> Unit): Policy[E] =
  val builder = PolicyBuilder[E]()
  PathCapture.rooted1[E, PolicyBuilder[E] ?=> Unit](body)(using builder)
  builder.result

// An operator's type is the path's type exactly (23.3): a holder's value type for holders, the static type otherwise.
inline def readable[T](inline p: ReadOnlyProperty[T])(using b: PolicyBuilder[?]): Unit = b.add(Rule(Access.Readable, PathCapture.path[T](p)))
inline def readable[V](inline p: V)(using b: PolicyBuilder[?]): Unit                   = b.add(Rule(Access.Readable, PathCapture.path[V](p)))
inline def writable[T](inline p: ReadOnlyProperty[T])(using b: PolicyBuilder[?]): Unit = b.add(Rule(Access.Writable, PathCapture.path[T](p)))
inline def writable[V](inline p: V)(using b: PolicyBuilder[?]): Unit                   = b.add(Rule(Access.Writable, PathCapture.path[V](p)))

// ---- the query ------------------------------------------------------------------------------------------------------

enum Predicate:
  case Equal(p: Captured[?], value: Any)
  case Like(p: Captured[String], pattern: String)
  case Same(a: Captured[?], b: Captured[?])
  case And(a: Predicate, b: Predicate)
  case Exists(q: Query)

  def &&(other: Predicate): Predicate = And(this, other)

final case class Ordering(p: Captured[?], ascending: Boolean)

final case class Query(roots: List[Captured[?]], where: Option[Predicate], order: List[Ordering]):
  def where(p: Predicate): Query   = copy(where = Some(where.fold(p)(_ && p)))
  def orderBy(o: Ordering*): Query = copy(order = order ++ o)

// Entry points, plain inline and transparent inline: in both the operators expand first, since the entry point expands
// to a call of the plain inline rooted1 to rooted4, whose argument the compiler expands before the call (23.3, R-P12).
inline def query[E](inline body: E => Query): Query                         = PathCapture.rooted1[E, Query](body)
transparent inline def queryTransparent[E](inline body: E => Query): Query        = PathCapture.rooted1[E, Query](body)
inline def query2[A, B](inline body: (A, B) => Query): Query                = PathCapture.rooted2[A, B, Query](body)
transparent inline def query2Transparent[A, B](inline body: (A, B) => Query): Query = PathCapture.rooted2[A, B, Query](body)
inline def query3[A, B, C](inline body: (A, B, C) => Query): Query          = PathCapture.rooted3[A, B, C, Query](body)
inline def query4[A, B, C, D](inline body: (A, B, C, D) => Query): Query    = PathCapture.rooted4[A, B, C, D, Query](body)

inline def select[E](inline root: E): Query = Query(List(PathCapture.path[E](root)), None, Nil)
inline def selectAll[A, B](inline a: A, inline b: B): Query = Query(List(PathCapture.path[A](a), PathCapture.path[B](b)), None, Nil)
def exists(q: Query): Predicate = Predicate.Exists(q)

/** Operators on holders: on the invariant `Property`, so that `u.status === 5` does not type (N3). */
object holders:
  extension [T](inline p: Property[T])
    inline def ===(value: T): Predicate                              = Predicate.Equal(PathCapture.path[T](p), value)
    infix inline def sameAs(inline other: ReadOnlyProperty[T]): Predicate = Predicate.Same(PathCapture.path[T](p), PathCapture.path[T](other))
    inline def asc: Ordering                                         = Ordering(PathCapture.path[T](p), true)
    inline def desc: Ordering                                        = Ordering(PathCapture.path[T](p), false)

  extension (inline p: Property[String]) infix inline def like(pattern: String): Predicate = Predicate.Like(PathCapture.path[String](p), pattern)

  /** On the covariant `ReadOnlyProperty`, `T` can be inferred as a union; the exact type check rejects it (review F21). */
  extension [T](inline p: ReadOnlyProperty[T]) inline def isEqualTo(value: T): Predicate = Predicate.Equal(PathCapture.path[T](p), value)

/** Operators on plain types, for plain entities: `a.status === 5` infers `Status | Int`, which the exact check rejects. */
object plain:
  extension [T](inline p: T)
    inline def ===(value: T): Predicate               = Predicate.Equal(PathCapture.path[T](p), value)
    infix inline def sameAs(inline other: T): Predicate     = Predicate.Same(PathCapture.path[T](p), PathCapture.path[T](other))
    inline def ascending: Ordering                    = Ordering(PathCapture.path[T](p), true)

  extension (inline p: String) infix inline def like(pattern: String): Predicate = Predicate.Like(PathCapture.path[String](p), pattern)

// ---- rendering, with aliases per scope and slot ---------------------------------------------------------------------

/** Renders queries and rules; scopes are named s1, s2, … and aliases t0, t1, … in the order they appear. */
final class Renderer:
  private val scopes  = ListBuffer.empty[PathScope]
  private val aliases = ListBuffer.empty[(PathScope, Int)]

  def scope(s: PathScope): String =
    if !scopes.exists(_ eq s) then scopes += s
    s"s${scopes.indexWhere(_ eq s) + 1}"

  def alias(c: Captured[?]): String =
    scope(c.scope)
    if !aliases.exists((s, i) => (s eq c.scope) && i == c.slot) then aliases += ((c.scope, c.slot))
    s"t${aliases.indexWhere((s, i) => (s eq c.scope) && i == c.slot)}"

  def path(c: Captured[?]): String = alias(c) + c.path.render.stripPrefix(c.path.root.tpe.show)

  def captured(c: Captured[?]): String = s"${path(c)} [scope ${scope(c.scope)}, slot ${c.slot}, ${c.path.render}]"

  def predicate(p: Predicate, params: ListBuffer[Any]): String = p match
    case Predicate.Equal(c, v)  => params += v; s"${path(c)} = ?"
    case Predicate.Like(c, pat) => params += pat; s"${path(c)} like ?"
    case Predicate.Same(a, b)   => s"${path(a)} = ${path(b)}"
    case Predicate.And(a, b)    => s"(${predicate(a, params)} and ${predicate(b, params)})"
    case Predicate.Exists(q)    => s"exists (${query(q, params)})"

  def query(q: Query, params: ListBuffer[Any] = ListBuffer.empty): String =
    val from = q.roots.map(r => s"${r.path.root.tpe.show} ${alias(r)}").mkString(", ")
    s"select ${q.roots.map(alias).mkString(", ")} from $from" +
      q.where.fold("")(w => " where " + predicate(w, params)) +
      (if q.order.isEmpty then "" else q.order.map(o => path(o.p) + (if o.ascending then " asc" else " desc")).mkString(" order by ", ", ", ""))

// Test only: an entry point that is itself a transparent macro, which the compiler expands before the operators inside
// its argument. No consumer can write one (rooted1 to rooted4 are plain inline and CaptureMacros is internal); it shows
// that the capture protocol refuses the reverse order with a message instead of capturing wrongly (CaptureCompileSuite).
transparent inline def queryOuterFirst[E](inline body: E => Query): Query = ${ OrderProbe.outerFirst[E]('body) }
