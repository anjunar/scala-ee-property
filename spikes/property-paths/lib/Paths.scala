// Spike E-P51: typed property paths from selector lambdas whose parameter is the entity type itself.
//
// Questions (docs/ARCHITECTURE.md, section 23, drafted from this spike):
//  1. Can `u.name` inside `policy[User] { u => ... }` and `query[User] { u => ... }` denote a canonical property path
//     without an entity instance, without reading a value, without a global context, on the JVM, Scala.js and Scala
//     Native, and with separate compilation?
//  2. In which order does Scala 3 expand an outer macro (`policy`, `query`) and the inline calls in its argument
//     (`readable(u.id)`, `u.name.like(...)`)? The design must work in the order the compiler really uses.
//  3. Which mistakes does the compiler reject?
//
// Everything here is a stand-in: the real path type would hold Reflection's TypeToken for the root and be resolved
// through the PropertyResolver; the policy and SQL DSLs are the consumers' and are only as large as the questions need.
package paths

import com.anjunar.scalaee.property.{ListProperty, MapProperty, ReadOnlyListProperty, ReadOnlyMapProperty, ReadOnlyProperty, ReadOnlySetProperty, SetProperty}

import scala.annotation.compileTimeOnly
import scala.quoted.*

// ---- the canonical path: instance-free, immutable, typed by root E and value V --------------------------------------

enum Step:
  case Member(name: String) // a logical property of the current type (a holder's logical value or a plain member)
  case Element              // the elements of a list or set
  case Key                  // the keys of a map
  case Value                // the values of a map

final class PropertyPath[E, V] private[paths] (val root: String, val steps: Vector[Step], val via: String):
  /** Appends a path that starts where this one ends (a fetch plan crossing a reference composes so). */
  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W] = new PropertyPath(root, steps ++ next.steps, via)

  def render: String =
    root + steps.map {
      case Step.Member(n) => "." + n
      case Step.Element   => "[*]"
      case Step.Key       => "{key}"
      case Step.Value     => "{value}"
    }.mkString

  override def equals(other: Any): Boolean = other match
    case p: PropertyPath[?, ?] => p.root == root && p.steps == steps
    case _                     => false

  override def hashCode: Int = root.hashCode * 31 + steps.hashCode

  override def toString: String = render

object PropertyPath:
  /** Used by the macros' output only. `via` records how the root was recognised (spike only). */
  def unsafe[E, V](root: String, steps: Vector[Step], via: String): PropertyPath[E, V] =
    new PropertyPath[E, V](root, steps, via)

  def apply[E]: Selector[E] = new Selector[E]

/** `PropertyPath[User](_.name)`: the selector form, whose whole body is one path. */
final class Selector[E]:
  @scala.annotation.targetName("holder")
  inline def apply[T](inline select: E => ReadOnlyProperty[T]): PropertyPath[E, T] = ${ Macros.selector[E, T]('select) }

  inline def apply[V](inline select: E => V): PropertyPath[E, V] = ${ Macros.selector[E, V]('select) }

// ---- path-only steps: they say "the elements", "the keys", "the values"; never run ----------------------------------
// @compileTimeOnly: a reference that survives macro expansion, i.e. a use outside a property path, is a compile error.

private val pathOnly = "may only be used inside a property path"

extension [A](list: ReadOnlyListProperty[A])
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [A](set: ReadOnlySetProperty[A])
  @scala.annotation.targetName("eachOfSet")
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [A](items: Iterable[A])
  @scala.annotation.targetName("eachOfIterable")
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [K, V](map: ReadOnlyMapProperty[K, V])
  @compileTimeOnly("eachKey may only be used inside a property path") def eachKey: K   = throw UnsupportedOperationException(pathOnly)
  @compileTimeOnly("eachValue may only be used inside a property path") def eachValue: V = throw UnsupportedOperationException(pathOnly)

/** Markers between the capture macros and the outer macro (`policy`, `query`) that declares the entity parameters.
  *
  * A capture macro that finds a path rooted at a lambda parameter emits `slot(parameter)`; the outer macro replaces it
  * by the parameter's position and every other use of the parameter by `root[E](position)`. Whatever survives is a
  * compile error: a path rooted at a parameter that no outer macro declares (a predicate built outside a query, a
  * parameter of a nested lambda), or a use of the parameter that is no path (reading a value).
  */
object PathRoot:
  @compileTimeOnly("the entity parameter of a selector may only be used as the root of a property path")
  def root[E](slot: Int): E = throw UnsupportedOperationException("root")

  @compileTimeOnly("a property path may only start at an entity parameter of the query or policy that is being built")
  def slot(root: Any): Int = throw UnsupportedOperationException("slot")

  def at[E](slot: Int, path: PropertyPath[E, ?]): PropertyPath[E, ?] = path

// ---- a contextual use of a canonical path: the root slot it is used under -------------------------------------------

final case class Use[V](slot: Int, path: PropertyPath[?, V]):
  def alias: String  = s"t$slot"
  def render: String = alias + path.render.drop(path.root.length)
  override def toString: String = s"$alias:${path.render}"

object Capture:
  /** The path that `p` denotes, with the slot of its root: for the operators of a consumer's DSL. */
  inline def holder[T](inline p: ReadOnlyProperty[T]): Use[T] = ${ Macros.use[T]('p) }
  inline def value[V](inline p: V): Use[V]                    = ${ Macros.use[V]('p) }

  /** The path that `p` denotes; its root must be the entity parameter of type `E` (a policy for `E`). */
  inline def pathOf[E](inline p: Any): PropertyPath[E, ?] = ${ Macros.pathOf[E]('p) }

  /** Removes the entity parameters of `f` (one or two): slots become positions, other uses `PathRoot.root`. */
  inline def rooted1[E, R](inline f: E => R): R              = ${ Macros.rooted1[E, R]('f) }
  inline def rooted2[A, B, R](inline f: (A, B) => R): R      = ${ Macros.rooted2[A, B, R]('f) }

// ---- the macros ------------------------------------------------------------------------------------------------------

object Macros:

  private val holderGet = Set("get")

  /** Strips the wrappers inlining leaves around a tree. */
  private def strip(using Quotes)(t: quotes.reflect.Term): quotes.reflect.Term =
    import quotes.reflect.*
    t match
      case Inlined(_, _, inner) => strip(inner)
      case Typed(inner, _)      => strip(inner)
      case Block(Nil, inner)    => strip(inner)
      case other                => other

  /** A lambda's parameters and body: `Block(List(DefDef), Closure)`, possibly inside `Inlined`. */
  private def lambda(using Quotes)(t: quotes.reflect.Term): Option[(List[quotes.reflect.Symbol], quotes.reflect.Term)] =
    import quotes.reflect.*
    strip(t) match
      case Block(List(d: DefDef), Closure(_, _)) =>
        d.rhs.map(body => (d.termParamss.flatMap(_.params).map(_.symbol), body))
      case Lambda(params, body) => Some((params.map(_.symbol), body))
      case _                    => None

  /** Where a path starts: the selector's own parameter, a lambda parameter to be slotted by the outer macro (`fresh`),
    * or a slot the outer macro already assigned (if it ran first).
    */
  private enum Root:
    case Own
    case Fresh(parameter: Any) // a quotes.reflect.Ident
    case Slot(index: Int)

  private final case class Walked(rootType: String, root: Root, steps: Vector[String], via: String)

  /** Walks a path tree from its end to its root. `own`: the selector lambda's parameter, if any. */
  private def walk(using Quotes)(t: quotes.reflect.Term, own: List[quotes.reflect.Symbol]): Either[String, Walked] =
    import quotes.reflect.*
    val readOnly = TypeRepr.of[ReadOnlyProperty[Any]]
    def stepName(sym: Symbol): Option[String] =
      if sym.owner.fullName.startsWith("paths.Paths$package") then
        sym.name match
          case "each" | "eachOfSet" | "eachOfIterable" => Some("*")
          case "eachKey"                               => Some("{key}")
          case "eachValue"                             => Some("{value}")
          case _                                       => None
      else None
    def rootOf(tpe: TypeRepr): String = tpe.widen.dealias.show
    def go(term: Term): Either[String, Walked] =
      strip(term) match
        case id: Ident if own.contains(id.symbol) =>
          Right(Walked(rootOf(id.tpe), Root.Own, Vector.empty, "the selector's own parameter"))
        case id: Ident if id.symbol.flags.is(Flags.Param) && id.symbol.owner.isAnonymousFunction =>
          Right(Walked(rootOf(id.tpe), Root.Fresh(id), Vector.empty, "a lambda parameter, slotted by the outer macro"))
        case Apply(TypeApply(fn, List(tpt)), List(Literal(IntConstant(slot))))
            if fn.symbol.name == "root" && fn.symbol.owner.fullName == "paths.PathRoot$" =>
          Right(Walked(tpt.tpe.dealias.show, Root.Slot(slot), Vector.empty, "PathRoot.root"))
        case sel @ Select(qualifier, name) =>
          val sym = sel.symbol
          if holderGet(name) && qualifier.tpe.widen <:< readOnly then go(qualifier) // a holder's value: no step
          else if sym.isTerm && (sym.isValDef || (sym.isDefDef && sym.paramSymss.isEmpty)) then
            go(qualifier).map(w => w.copy(steps = w.steps :+ name))
          else Left(s"`$name` is not a parameterless member")
        case Apply(fn, List(receiver)) if stepName(fn.symbol).isDefined =>
          go(receiver).map(w => w.copy(steps = w.steps :+ stepName(fn.symbol).get))
        case Apply(TypeApply(fn, _), List(receiver)) if stepName(fn.symbol).isDefined =>
          go(receiver).map(w => w.copy(steps = w.steps :+ stepName(fn.symbol).get))
        case other => Left(s"not a property path: ${other.show}")
    go(t)

  private def steps(using Quotes)(w: Walked): Expr[Vector[Step]] =
    val each = w.steps.map {
      case "*"       => '{ Step.Element }
      case "{key}"   => '{ Step.Key }
      case "{value}" => '{ Step.Value }
      case name      => '{ Step.Member(${ Expr(name) }) }
    }
    '{ Vector(${ Varargs(each) }*) }

  /** The slot expression of a walked root: a literal, or `PathRoot.slot(parameter)` for the outer macro. */
  private def slotOf(using Quotes)(w: Walked): Expr[Int] =
    import quotes.reflect.*
    w.root match
      case Root.Slot(i)   => Expr(i)
      case Root.Fresh(id) => '{ PathRoot.slot(${ id.asInstanceOf[Term].asExpr }) }
      case Root.Own       => Expr(0)

  private def fail(using Quotes)(message: String, t: quotes.reflect.Term): Nothing =
    quotes.reflect.report.errorAndAbort(message, t.pos)

  def selector[E: Type, V: Type](select: Expr[E => Any])(using Quotes): Expr[PropertyPath[E, V]] =
    import quotes.reflect.*
    lambda(select.asTerm) match
      case Some((List(param), body)) =>
        walk(body, List(param)) match
          case Right(w) if w.root == Root.Own =>
            '{ PropertyPath.unsafe[E, V](${ Expr(Type.show[E]) }, ${ steps(w) }, ${ Expr(w.via) }) }
          case Right(_) => fail("a selector's path must start at its own parameter", body)
          case Left(m)  => fail(s"expected a property path such as _.name or _.home.get.street; $m", body)
      case _ => fail("expected a selector lambda such as _.name", select.asTerm)

  def use[V: Type](p: Expr[Any])(using Quotes): Expr[Use[V]] =
    import quotes.reflect.*
    walk(p.asTerm, Nil) match
      case Right(w) => '{ Use[V](${ slotOf(w) }, PropertyPath.unsafe[Any, V](${ Expr(w.rootType) }, ${ steps(w) }, ${ Expr(w.via) })) }
      case Left(m)  => fail(s"expected a property path of an entity parameter; $m", p.asTerm)

  def pathOf[E: Type](p: Expr[Any])(using Quotes): Expr[PropertyPath[E, ?]] =
    import quotes.reflect.*
    walk(p.asTerm, Nil) match
      case Right(w) if w.rootType == TypeRepr.of[E].dealias.show =>
        '{ PathRoot.at[E](${ slotOf(w) }, PropertyPath.unsafe[E, Any](${ Expr(w.rootType) }, ${ steps(w) }, ${ Expr(w.via) })) }
      case Right(w) => fail(s"the path starts at ${w.rootType}, not at ${Type.show[E]}", p.asTerm)
      case Left(m)  => fail(s"expected a property path of the policy's entity parameter; $m", p.asTerm)

  /** Replaces `PathRoot.slot(p)` by the position of `p` and every other use of `p` by `PathRoot.root[T](position)`,
    * for each parameter `p` of `params`, and moves the body to the splice's owner.
    */
  private def removeParams(using Quotes)(params: List[quotes.reflect.Symbol], body: quotes.reflect.Term): quotes.reflect.Term =
    import quotes.reflect.*
    var slotted = 0
    var other   = 0
    val mapper = new TreeMap:
      override def transformTerm(tree: Term)(owner: Symbol): Term = tree match
        case Apply(fn, List(arg))
            if fn.symbol.name == "slot" && fn.symbol.owner.fullName == "paths.PathRoot$" && params.contains(strip(arg).symbol) =>
          slotted += 1
          Literal(IntConstant(params.indexOf(strip(arg).symbol)))
        case id: Ident if params.contains(id.symbol) =>
          other += 1
          id.tpe.widen.asType match
            case '[t] => '{ PathRoot.root[t](${ Expr(params.indexOf(id.symbol)) }) }.asTerm
        case t => super.transformTerm(t)(owner)
    val result = mapper.transformTerm(body)(Symbol.spliceOwner).changeOwner(Symbol.spliceOwner)
    // Evidence of the expansion order: what the outer macro found of its parameters when it ran.
    if sys.env.contains("PATHS_TRACE") then
      report.info(
        s"E-P51 trace: ${params.map(_.name).mkString(", ")}: $slotted slot marker(s) of expanded paths, $other other use(s)",
        body.pos
      )
    result

  def rooted1[E: Type, R: Type](f: Expr[E => R])(using Quotes): Expr[R] =
    import quotes.reflect.*
    lambda(f.asTerm) match
      case Some((params @ List(_), body)) => removeParams(params, body).asExprOf[R]
      case _                              => fail("expected a lambda of one entity parameter", f.asTerm)

  def rooted2[A: Type, B: Type, R: Type](f: Expr[(A, B) => R])(using Quotes): Expr[R] =
    import quotes.reflect.*
    lambda(f.asTerm) match
      case Some((params @ List(_, _), body)) => removeParams(params, body).asExprOf[R]
      case _                                 => fail("expected a lambda of two entity parameters", f.asTerm)
