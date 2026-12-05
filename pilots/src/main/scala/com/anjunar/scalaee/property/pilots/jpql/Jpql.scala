package com.anjunar.scalaee.property.pilots.jpql

import scala.collection.mutable.{LinkedHashMap, ListBuffer}

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.pilots.policy.{Identity, Policy}
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.TypeToken

// A path-to-JPQL adapter and a query DSL in the lambda form on plain JPA-style entities (docs/ARCHITECTURE.md 23.6;
// phase 6c pilot). The adapter lives in the application or a Hibernate support module, never in Property; strings appear
// only inside it, produced from a path's resolved steps: a member after a singular step is a navigation, a member of a
// collection followed by an element step a join, a map followed by a key or value step a join and key() or value().

enum Pred:
  case Cmp(p: Captured[?], op: String, value: Any)
  case Like(p: Captured[String], pattern: String)
  case Same(a: Captured[?], b: Captured[?])
  case And(a: Pred, b: Pred)
  case Or(a: Pred, b: Pred)
  case Exists(q: Select)

  def &&(other: Pred): Pred = And(this, other)
  def ||(other: Pred): Pred = Or(this, other)

final case class Sort(p: Captured[?], ascending: Boolean)

final case class Select(roots: List[Captured[?]], where: List[Pred], order: List[Sort]):
  def where(p: Pred): Select     = copy(where = where :+ p)
  def orderBy(s: Sort*): Select  = copy(order = order ++ s)
  /** A sort key that is a canonical path from the first root, such as one looked up by name (`sortKey`). */
  def orderBy(path: PropertyPath[?, ?], ascending: Boolean): Select =
    copy(order = order :+ Sort(Captured(roots.head.scope, roots.head.slot, path.asInstanceOf[PropertyPath[?, Any]]), ascending))

/** The entry point: `query[Commission] { c => select(c).where(c.status === CommissionStatus.Open) }`. */
inline def query[E](inline body: E => Select): Select = PathCapture.rooted1[E, Select](body)
inline def select[E](inline root: E): Select          = Select(List(PathCapture.path[E](root)), Nil, Nil)
def exists(q: Select): Pred                           = Pred.Exists(q)

// Operators on plain types: the entities have no holders. `T` is inferred from both sides, so `c.status === 5` infers
// `CommissionStatus | Int`, which PathCapture.path's exact type check rejects (23.3).
extension [T](inline p: T)
  inline def ===(value: T): Pred           = Pred.Cmp(PathCapture.path[T](p), "=", value)
  infix inline def gt(value: T): Pred      = Pred.Cmp(PathCapture.path[T](p), ">", value)
  infix inline def sameAs(inline other: T): Pred = Pred.Same(PathCapture.path[T](p), PathCapture.path[T](other))
  inline def asc: Sort                     = Sort(PathCapture.path[T](p), true)
  inline def desc: Sort                    = Sort(PathCapture.path[T](p), false)

extension (inline p: String) infix inline def like(pattern: String): Pred = Pred.Like(PathCapture.path[String](p), pattern)

/** A sort key that arrives with a request as a name: looked up in the model and checked against the policy (23.6), as
  * `QuerySurface.isSortable` looked up the schema's rule.
  */
def sortKey[E](resolver: PropertyResolver, policy: Policy, identity: Identity, name: String)(using TypeToken[E]): Either[String, PropertyPath[E, ?]] =
  val model = resolver.resolve[E]
  model.property(name) match
    case None                                              => Left(s"$name: ${summon[TypeToken[E]].tpe.show} has no property $name")
    case Some(_) if !policy.mayRead(identity, model, name) => Left(s"$name: not readable for ${identity.name}, so not sortable")
    case Some(p)                                           => Right(resolver.resolve(PropertyPath.root[E]).child(p).path)

/** Renders a `Select` as JPQL with named parameters; aliases per scope and slot, joins per query level. */
final class Jpql(resolver: PropertyResolver):
  private final class Level:
    val joins = LinkedHashMap.empty[String, String] // "c0.tags" -> "t2"

  private val roots   = ListBuffer.empty[(PathScope, Int, String)]
  private var counter = 0
  private val params  = ListBuffer.empty[Any]

  private def fresh(name: String): String =
    val a = s"${name.head.toLower}$counter"
    counter += 1
    a

  private def rootAlias(c: Captured[?]): String =
    roots.find((s, i, _) => (s eq c.scope) && i == c.slot).map(_._3)
      .getOrElse(throw IllegalStateException(s"${c.path.render}: its root is no root of this query or an enclosing one"))

  /** The JPQL expression of a captured path at `level`; joins along collection and map steps are added to the level. */
  private def expr(c: Captured[?], level: Level): String =
    val steps   = resolver.resolve(c.path).steps
    var current = rootAlias(c)
    var i       = 0
    while i < steps.size do
      steps(i).step match
        case PathStep.Member(n) =>
          val navigation = s"$current.$n"
          steps.lift(i + 1).map(_.step) match
            case Some(PathStep.Element) =>
              current = level.joins.getOrElseUpdate(navigation, fresh(n)); i += 2
            case Some(PathStep.Key) =>
              current = s"key(${level.joins.getOrElseUpdate(navigation, fresh(n))})"; i += 2
            case Some(PathStep.Value) =>
              current = s"value(${level.joins.getOrElseUpdate(navigation, fresh(n))})"; i += 2
            case _ =>
              current = navigation; i += 1
        case other => throw IllegalStateException(s"${c.path.render}: $other without a member before it")
    current

  private def pred(p: Pred, level: Level): String = p match
    case Pred.Cmp(c, op, v)  => val e = expr(c, level); params += v; s"$e $op :p${params.size}"
    case Pred.Like(c, pat)   => val e = expr(c, level); params += pat; s"$e like :p${params.size}"
    case Pred.Same(a, b)     => s"${expr(a, level)} = ${expr(b, level)}"
    case Pred.And(a, b)      => s"${pred(a, level)} and ${pred(b, level)}"
    case Pred.Or(a, b)       => s"(${pred(a, level)} or ${pred(b, level)})"
    case Pred.Exists(q)      => s"exists (${render(q)})"

  private def render(q: Select): String =
    val level = Level()
    for r <- q.roots do roots += ((r.scope, r.slot, fresh(r.path.root.tpe.show)))
    val where = q.where.map(pred(_, level))
    val order = q.order.map(s => expr(s.p, level) + (if s.ascending then " asc" else " desc"))
    val from  = q.roots.map(r => s"${r.path.root.tpe.show} ${rootAlias(r)}").mkString(", ") +
      level.joins.map((navigation, alias) => s" join $navigation $alias").mkString
    s"select ${q.roots.map(rootAlias).mkString(", ")} from $from" +
      (if where.isEmpty then "" else where.mkString(" where ", " and ", "")) +
      (if order.isEmpty then "" else order.mkString(" order by ", ", ", ""))

  /** The adapter's `at` (23.6): the JPQL expression of a canonical path from the alias `root`, with the joins it needs. */
  def at(root: String, path: PropertyPath[?, ?]): String =
    val scope = PathScope()
    roots += ((scope, 0, root))
    val level = Level()
    val e     = expr(Captured(scope, 0, path.asInstanceOf[PropertyPath[?, Any]]), level)
    e + (if level.joins.isEmpty then "" else level.joins.map((n, a) => s"join $n $a").mkString("  (", ", ", ")"))

  /** The query's JPQL and its parameters in order; a renderer renders one query. */
  def apply(q: Select): (String, List[Any]) =
    val text = render(q)
    (text, params.toList)

