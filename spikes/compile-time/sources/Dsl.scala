package queries

import com.anjunar.scalaee.property.path.*

// The lambda form of the JPQL pilot (pilots/.../jpql/Jpql.scala), without its renderer.
enum Pred:
  case Cmp(p: Captured[?], op: String, value: Any)
  case Like(p: Captured[String], pattern: String)
  case Same(a: Captured[?], b: Captured[?])
  case And(a: Pred, b: Pred)

  def &&(other: Pred): Pred = And(this, other)

final case class Sort(p: Captured[?], ascending: Boolean)

final case class Select(roots: List[Captured[?]], where: List[Pred], order: List[Sort]):
  def where(p: Pred): Select    = copy(where = where :+ p)
  def orderBy(s: Sort*): Select = copy(order = order ++ s)

inline def query[E](inline body: E => Select): Select = PathCapture.rooted1[E, Select](body)
inline def select[E](inline root: E): Select          = Select(List(PathCapture.path[E](root)), Nil, Nil)

extension [T](inline p: T)
  inline def ===(value: T): Pred                 = Pred.Cmp(PathCapture.path[T](p), "=", value)
  infix inline def gt(value: T): Pred            = Pred.Cmp(PathCapture.path[T](p), ">", value)
  infix inline def sameAs(inline other: T): Pred = Pred.Same(PathCapture.path[T](p), PathCapture.path[T](other))
  inline def asc: Sort                           = Sort(PathCapture.path[T](p), true)
  inline def desc: Sort                          = Sort(PathCapture.path[T](p), false)

extension (inline p: String) infix inline def like(pattern: String): Pred = Pred.Like(PathCapture.path[String](p), pattern)
