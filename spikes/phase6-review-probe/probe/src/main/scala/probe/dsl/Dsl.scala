package probe.dsl

import scala.collection.mutable.ListBuffer

import com.anjunar.scalaee.property.{Property, ReadOnlyProperty}
import com.anjunar.scalaee.property.path.*
import probe.model.User

// The review's consumer DSL (phase 6 review): outside the package com.anjunar.scalaee.property, and compiled by sbt
// apart from the snippets that use it, as a consumer's DSL library is compiled apart from the application.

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

inline def query[E](inline body: E => Query): Query                                      = PathCapture.rooted1[E, Query](body)
transparent inline def queryFirst[E](inline body: E => Query): Query                     = PathCapture.rooted1[E, Query](body)
inline def query2[A, B](inline body: (A, B) => Query): Query                             = PathCapture.rooted2[A, B, Query](body)
transparent inline def query2First[A, B](inline body: (A, B) => Query): Query            = PathCapture.rooted2[A, B, Query](body)
inline def query3[A, B, C](inline body: (A, B, C) => Query): Query                       = PathCapture.rooted3[A, B, C, Query](body)
transparent inline def query3First[A, B, C](inline body: (A, B, C) => Query): Query      = PathCapture.rooted3[A, B, C, Query](body)
inline def query4[A, B, C, D](inline body: (A, B, C, D) => Query): Query                 = PathCapture.rooted4[A, B, C, D, Query](body)
transparent inline def query4First[A, B, C, D](inline body: (A, B, C, D) => Query): Query = PathCapture.rooted4[A, B, C, D, Query](body)

inline def select[E](inline root: E): Query = Query(List(PathCapture.path[E](root)), None, Nil)
inline def selectAll[A, B](inline a: A, inline b: B): Query = Query(List(PathCapture.path[A](a), PathCapture.path[B](b)), None, Nil)
def exists(q: Query): Predicate = Predicate.Exists(q)

/** A combinator: the caller supplies the predicate as a lambda over the entity. */
inline def usersWhere(inline p: User => Predicate): Query           = query[User] { u => select(u).where(p(u)) }
transparent inline def usersWhereFirst(inline p: User => Predicate): Query = queryFirst[User] { u => select(u).where(p(u)) }

object holders:
  extension [T](inline p: Property[T])
    inline def ===(value: T): Predicate                                   = Predicate.Equal(PathCapture.path[T](p), value)
    infix inline def sameAs(inline other: ReadOnlyProperty[T]): Predicate = Predicate.Same(PathCapture.path[T](p), PathCapture.path[T](other))
    inline def asc: Ordering                                              = Ordering(PathCapture.path[T](p), true)
  extension (inline p: Property[String]) infix inline def like(pattern: String): Predicate = Predicate.Like(PathCapture.path[String](p), pattern)

  /** Fragments: with an inline parameter (23.9), and with a plain one. */
  inline def isActive(inline u: User): Predicate = u.active === true
  inline def isActivePlain(u: User): Predicate   = u.active === true

object plain:
  extension [T](inline p: T)
    inline def ===(value: T): Predicate                 = Predicate.Equal(PathCapture.path[T](p), value)
    infix inline def gt(value: T): Predicate            = Predicate.Equal(PathCapture.path[T](p), value)
    infix inline def sameAs(inline other: T): Predicate = Predicate.Same(PathCapture.path[T](p), PathCapture.path[T](other))
    inline def ascending: Ordering                      = Ordering(PathCapture.path[T](p), true)

// ---- a policy with a context function, in both orders ----------------------------------------------------------------

final class Rules:
  val paths = ListBuffer.empty[Captured[?]]

inline def policy[E](inline body: E => Rules ?=> Unit): List[Captured[?]] =
  val rules = Rules()
  PathCapture.rooted1[E, Rules ?=> Unit](body)(using rules)
  rules.paths.toList

transparent inline def policyFirst[E](inline body: E => Rules ?=> Unit): List[Captured[?]] =
  val rules = Rules()
  PathCapture.rooted1[E, Rules ?=> Unit](body)(using rules)
  rules.paths.toList

inline def readable[T](inline p: ReadOnlyProperty[T])(using r: Rules): Unit = r.paths += PathCapture.path[T](p)
inline def readable[V](inline p: V)(using r: Rules): Unit                   = r.paths += PathCapture.path[V](p)

/** A generic operator that takes any path expression and names its type by the expression's static type. */
inline def col[V](inline p: V): Captured[V] = PathCapture.path[V](p)

object Show:
  def captured(c: Captured[?], scopes: ListBuffer[PathScope]): String =
    if !scopes.exists(_ eq c.scope) then scopes += c.scope
    s"s${scopes.indexWhere(_ eq c.scope)}#${c.slot}:${c.path.render}"

  def predicate(p: Predicate, scopes: ListBuffer[PathScope]): String = p match
    case Predicate.Equal(c, v) => s"${captured(c, scopes)} = $v"
    case Predicate.Like(c, v)  => s"${captured(c, scopes)} like $v"
    case Predicate.Same(a, b)  => s"${captured(a, scopes)} = ${captured(b, scopes)}"
    case Predicate.And(a, b)   => s"(${predicate(a, scopes)} and ${predicate(b, scopes)})"
    case Predicate.Exists(q)   => s"exists(${query(q, scopes)})"

  def query(q: Query, scopes: ListBuffer[PathScope] = ListBuffer.empty): String =
    s"roots ${q.roots.map(captured(_, scopes)).mkString(", ")}" + q.where.fold("")(w => " where " + predicate(w, scopes)) +
      (if q.order.isEmpty then "" else q.order.map(o => captured(o.p, scopes)).mkString(" order ", ", ", ""))
