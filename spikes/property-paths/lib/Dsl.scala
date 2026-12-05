// Two consumers of the same paths, as small as the spike's questions need: a property policy and a SQL-like query DSL.
// Neither knows the other; both see only PropertyPath, Use and the capture macros.
package paths

import com.anjunar.scalaee.property.{Property, ReadOnlyProperty}

import scala.collection.mutable.ListBuffer

// ---- the property policy --------------------------------------------------------------------------------------------

enum Access:
  case Readable, Writable

final case class Rule(access: Access, path: PropertyPath[?, ?]):
  override def toString: String = s"${access.toString.toLowerCase}(${path.render})"

final class Policy[E](val rules: List[Rule])

/** Collects the rules of one `policy { ... }` call: created per call, never shared, so there is no global context. */
final class PolicyBuilder[E] private[paths] ():
  private val rules = ListBuffer.empty[Rule]
  def add(rule: Rule): Unit = rules += rule
  def result: Policy[E]     = Policy[E](rules.toList)

object PolicyBuilder:
  def create[E](): PolicyBuilder[E] = new PolicyBuilder[E]()

inline def policy[E](inline body: E => PolicyBuilder[E] ?=> Unit): Policy[E] =
  val builder = PolicyBuilder.create[E]()
  Capture.rooted1[E, PolicyBuilder[E] ?=> Unit](body)(using builder)
  builder.result

inline def readable[E](inline p: Any)(using b: PolicyBuilder[E]): Unit = b.add(Rule(Access.Readable, Capture.pathOf[E](p)))
inline def writable[E](inline p: Any)(using b: PolicyBuilder[E]): Unit = b.add(Rule(Access.Writable, Capture.pathOf[E](p)))

// ---- the query DSL --------------------------------------------------------------------------------------------------

enum Predicate:
  case Like(p: Use[String], pattern: String)
  case Equal(p: Use[?], value: Any)
  case Same(a: Use[?], b: Use[?])
  case And(a: Predicate, b: Predicate)

  def &&(other: Predicate): Predicate = And(this, other)

  def render(params: ListBuffer[Any]): String = this match
    case Like(p, pattern) => params += pattern; s"${p.render} like ?"
    case Equal(p, value)  => params += value; s"${p.render} = ?"
    case Same(a, b)       => s"${a.render} = ${b.render}"
    case And(a, b)        => s"(${a.render(params)} and ${b.render(params)})"

final case class Ordering(p: Use[?], ascending: Boolean):
  def render: String = p.render + (if ascending then " asc" else " desc")

final case class Query(roots: List[Use[?]], where: Option[Predicate], order: List[Ordering]):
  def where(p: Predicate): Query        = copy(where = Some(where.fold(p)(_ && p)))
  def orderBy(o: Ordering*): Query      = copy(order = order ++ o)
  def render: (String, List[Any]) =
    val params = ListBuffer.empty[Any]
    val from   = roots.map(r => s"${r.path.root} ${r.alias}").mkString(", ")
    val sql    = s"select ${roots.head.alias} from $from" +
      where.fold("")(w => " where " + w.render(params)) +
      (if order.isEmpty then "" else order.map(_.render).mkString(" order by ", ", ", ""))
    (sql, params.toList)

inline def query[E](inline body: E => Query): Query                 = Capture.rooted1[E, Query](body)
inline def query2[A, B](inline body: (A, B) => Query): Query        = Capture.rooted2[A, B, Query](body)

inline def select[E](inline root: E): Query                          = Query(List(Capture.value[E](root)), None, Nil)
inline def selectBoth[A, B](inline a: A, inline b: B): Query         = Query(List(Capture.value[A](a), Capture.value[B](b)), None, Nil)

// Operators on the INVARIANT Property[T]: `u.status === 5` must not compile (E-O7's finding).
extension [T](inline p: Property[T])
  inline def ===(value: T): Predicate                      = Predicate.Equal(Capture.holder[T](p), value)
  inline def sameAs(inline other: ReadOnlyProperty[T]): Predicate = Predicate.Same(Capture.holder[T](p), Capture.holder[T](other))
  inline def asc: Ordering                                 = Ordering(Capture.holder[T](p), true)
  inline def desc: Ordering                                = Ordering(Capture.holder[T](p), false)

extension (inline p: Property[String]) inline def like(pattern: String): Predicate = Predicate.Like(Capture.holder[String](p), pattern)
