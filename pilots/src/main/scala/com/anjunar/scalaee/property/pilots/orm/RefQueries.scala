package com.anjunar.scalaee.property.pilots.orm

import scala.collection.mutable.{LinkedHashMap, ListBuffer}

import com.anjunar.scalaee.property.{Property, ReadOnlyProperty}
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.pilots.model.refs.{Loaded, Ref, Unloaded}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyResolver, ResolvedStep}
import com.anjunar.scalaee.reflection.{Type, TypeToken}

// An ORM-style query and fetch plan over `Ref`-like wrappers (docs/ARCHITECTURE.md 23.3 "Wrappers", 23.7; A-P11; phase
// 6c pilot). Queries in the ORM's own syntax through the capture protocol, `query[Order].where(o => …)`, without
// instances; fetch plans through selectors, `PropertyPath.all[Order](_.customer, _.lines.each.product.get.get.manufacturer)`.
// Property knows nothing of `Ref`: the ORM recognises its own step, the member `get` of its own type, and keeps
// everything relational (tables, columns, joins, aliases) to itself.

enum OPred:
  case Cmp(p: Captured[?], op: String, value: Any)
  case Like(p: Captured[String], pattern: String)

final case class OSort(p: Captured[?], ascending: Boolean)

/** A query being built: each `where` and `orderBy` lambda is one entry point, with a scope of its own; its slot 0 is the
  * query's entity.
  */
final class OrmQuery[E](val entity: TypeToken[E], val where: List[OPred], val order: List[OSort]):
  inline def where(inline body: E => OPred): OrmQuery[E]  = OrmQuery(entity, where :+ PathCapture.rooted1[E, OPred](body), order)
  inline def orderBy(inline body: E => OSort): OrmQuery[E] = OrmQuery(entity, where, order :+ PathCapture.rooted1[E, OSort](body))

def query[E](using entity: TypeToken[E]): OrmQuery[E] = OrmQuery(entity, Nil, Nil)

// Operators on holders, the ORM's entities being built on properties (section 14).
extension [T](inline p: Property[T])
  inline def ===(value: T): OPred = OPred.Cmp(PathCapture.path[T](p), "=", value)
  inline def asc: OSort           = OSort(PathCapture.path[T](p), true)
  inline def desc: OSort          = OSort(PathCapture.path[T](p), false)

extension (inline p: Property[String]) infix inline def like(pattern: String): OPred = OPred.Like(PathCapture.path[String](p), pattern)

object OrmPaths:
  /** The ORM's own type: a step `get` whose owner is a `Ref` is a dereference, which the ORM turns into a join or a load. */
  val RefClass = "com/anjunar/scalaee/property/pilots/model/refs/Ref#"

  def isRef(t: Type): Boolean = t match
    case Type.Applied(Type.Class(sym), _) => sym.value == RefClass
    case Type.Class(sym)                  => sym.value == RefClass
    case _                                => false

  def isDereference(s: ResolvedStep): Boolean = s.step == PathStep.Member("get") && isRef(s.owner)

  def className(t: Type): String = t match
    case Type.Applied(Type.Class(sym), _) => sym.value.split('/').last.stripSuffix("#")
    case Type.Class(sym)                  => sym.value.split('/').last.stripSuffix("#")
    case other                            => other.show

  def snake(name: String): String = name.flatMap(c => if c.isUpper then "_" + c.toLower else c.toString).stripPrefix("_")

  def table(t: Type): String = "tbl_" + snake(className(t))

  def referenced(t: Type): Type = t match
    case Type.Applied(_, Seq(arg)) => arg
    case other                     => other

/** Renders an `OrmQuery` as SQL: a reference followed by `get` is a join on its foreign key, a list a join on the
  * element table's back reference; column names are the ORM's naming (snake case), not Property's.
  */
final class OrmSql(resolver: PropertyResolver):
  import OrmPaths.*

  def apply[E](q: OrmQuery[E]): (String, List[Any]) =
    val root    = q.entity.tpe
    val joins   = LinkedHashMap.empty[String, (String, String)] // route -> (alias, clause)
    val params  = ListBuffer.empty[Any]
    var counter = 1

    def column(c: Captured[?]): String =
      val steps   = resolver.resolve(c.path).steps
      var alias   = "t0"
      var route   = ""
      var current = root
      var i       = 0
      var out     = ""
      while i < steps.size do
        val s = steps(i)
        val n = s.step match
          case PathStep.Member(m) => m
          case other              => other.toString
        if s.property.exists(_.isInstanceOf[LogicalProperty.ListOf[?]]) && steps.lift(i + 1).exists(_.step == PathStep.Element) then
          val element = steps(i + 1).reached
          route = s"$route.$n"
          alias = joins.getOrElseUpdate(route, {
            val a = s"t$counter"; counter += 1
            (a, s"join ${table(element)} $a on $a.${snake(className(current))}_id = $alias.id")
          })._1
          current = element
          i += 2
        else if isRef(s.reached) && steps.lift(i + 1).exists(isDereference) then
          val target = referenced(s.reached)
          route = s"$route.$n"
          alias = joins.getOrElseUpdate(route, {
            val a = s"t$counter"; counter += 1
            (a, s"join ${table(target)} $a on $a.id = $alias.${snake(n)}_id")
          })._1
          current = target
          i += 2
        else
          out = s"$alias.${snake(n)}"
          current = s.reached
          i += 1
      out

    val where = q.where.map {
      case OPred.Cmp(c, op, v) => val e = column(c); params += v; s"$e $op ?"
      case OPred.Like(c, p)    => val e = column(c); params += p; s"$e like ?"
    }
    val order = q.order.map(s => column(s.p) + (if s.ascending then " asc" else " desc"))
    val sql = s"select t0.* from ${table(root)} t0" + joins.values.map(j => " " + j._2).mkString +
      (if where.isEmpty then "" else where.mkString(" where ", " and ", "")) +
      (if order.isEmpty then "" else order.mkString(" order by ", ", ", ""))
    (sql, params.toList)

/** A fetch plan: canonical paths whose references the ORM loads (ORM 7). */
final class FetchPlan[E](val paths: Seq[PropertyPath[E, ?]]):
  import OrmPaths.*

  /** The plan as the ORM reads it: one line per path, a load where a reference is passed. */
  def describe(resolver: PropertyResolver): String =
    paths.map { p =>
      val steps = resolver.resolve(p).steps
      val parts = steps.indices.flatMap { i =>
        val s = steps(i)
        if isDereference(s) then None
        else
          val name = s.step match
            case PathStep.Member(m) => m
            case PathStep.Element   => "[*]"
            case other              => other.toString
          Some(if isRef(s.reached) then s"$name (load ${className(referenced(s.reached))})" else name)
      }
      s"${p.render}: ${parts.mkString(" -> ")}"
    }.mkString("\n")

  /** Loads, along every path, each reference that is not loaded, from `store`; returns the number of loads. The plan walks
    * the logical properties beside the objects; a reference is replaced in its holder by a loaded one.
    */
  def execute(resolver: PropertyResolver, roots: Seq[E], store: (Type, Long) => Any): Int =
    var loads = 0
    def walk(targets: Seq[Any], steps: List[ResolvedStep]): Unit = steps match
      case Nil => ()
      case s :: rest =>
        s.property match
          case Some(sc: LogicalProperty.Scalar[Any @unchecked]) if isRef(s.reached) =>
            val next = targets.flatMap { t =>
              val holder = sc.instance(t).asInstanceOf[Property[Ref[Any]]]
              holder.get match
                case null => None
                case u: Unloaded[?] =>
                  val e = store(referenced(s.reached), u.id)
                  holder.set(Loaded(u.id, e))
                  loads += 1
                  Some(e)
                case l: Loaded[?] => Some(l.get)
            }
            // the dereference `get` that follows is the load just made
            walk(next, if rest.headOption.exists(isDereference) then rest.tail else rest)
          case Some(l: LogicalProperty.ListOf[Any @unchecked]) =>
            walk(targets.flatMap(t => l.instance(t).iterator), if rest.headOption.exists(_.step == PathStep.Element) then rest.tail else rest)
          case Some(sc: LogicalProperty.Scalar[Any @unchecked]) => walk(targets.map(sc.get).filter(_ != null), rest)
          case Some(p: LogicalProperty.Plain[Any @unchecked])   => walk(targets.map(p.get).filter(_ != null), rest)
          case _                                                => walk(targets, rest)
    for p <- paths do walk(roots, resolver.resolve(p).steps.toList)
    loads
