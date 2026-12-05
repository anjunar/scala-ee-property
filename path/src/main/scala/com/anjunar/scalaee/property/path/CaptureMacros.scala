package com.anjunar.scalaee.property.path

import com.anjunar.scalaee.reflection.TypeToken

import scala.quoted.*

/** The macros of the capture protocol (docs/ARCHITECTURE.md 23.3). `path` classifies like the selector (one walk,
  * `PathMacros.walk`) and checks the operator's type exactly; `rooted` removes an entry point's parameters. The
  * operators expand first, whether a consumer declares its entry point `inline` or `transparent inline`: the entry
  * point expands to a call of the plain inline `rooted1` to `rooted4`, whose argument the compiler expands before the
  * call (R-P12). `path` leaves a slot marker, which `rooted` turns into `Captured`; a compiler that expanded the entry
  * point first would leave a root marker where `path` expects the parameter, and `path` reports that.
  */
private[property] object CaptureMacros:
  private val markerOwner = "com.anjunar.scalaee.property.path.CaptureMarker$"

  private def isMarker(using Quotes)(sym: quotes.reflect.Symbol, name: String): Boolean =
    sym.name == name && sym.owner.fullName == markerOwner

  /** The root of a path term: an entity parameter. */
  private def rootOf(using Quotes)(t: quotes.reflect.Term): Option[quotes.reflect.Term] =
    import quotes.reflect.*
    PathMacros.strip(t) match
      case id: Ident if id.symbol.isTerm && id.symbol.flags.is(Flags.Param)          => Some(id)
      case a @ Apply(TypeApply(fn, _), List(_, _)) if isMarker(fn.symbol, "root")      =>
        report.errorAndAbort("the entry point was expanded before this operator, either because an error reported " +
          "here stopped the operator's first expansion or because the entry point is a macro of its own: the capture " +
          "protocol needs the compiler to expand an entry point's operators first, as Scala 3.9 and 3.10 do (23.3, R-P12)",
          a.pos)
      case Select(q, _)                                                                => rootOf(q)
      case Apply(Select(q, _), Nil)                                                    => rootOf(q)
      case Apply(TypeApply(fn, _), List(r)) if fn.symbol.owner.fullName.endsWith("PathMarker$") => rootOf(r)
      case Apply(fn, List(r)) if fn.symbol.owner.fullName.endsWith("PathMarker$")      => rootOf(r)
      // a call on a path (`u.name.get.substring(1)`): the walk says why it is no path
      case Apply(Select(q, _), _)                                                      => rootOf(q)
      case Apply(TypeApply(Select(q, _), _), _)                                        => rootOf(q)
      case _                                                                           => None

  /** The name a path term starts at, when it starts at a name: for the message when that name is no parameter. */
  private def leftmost(using Quotes)(t: quotes.reflect.Term): Option[String] =
    import quotes.reflect.*
    PathMacros.strip(t) match
      case id: Ident                                                                      => Some(id.name)
      case Select(q, _)                                                                   => leftmost(q)
      case Apply(Select(q, _), Nil)                                                       => leftmost(q)
      case Apply(TypeApply(fn, _), List(r)) if fn.symbol.owner.fullName.endsWith("PathMarker$") => leftmost(r)
      case Apply(fn, List(r)) if fn.symbol.owner.fullName.endsWith("PathMarker$")         => leftmost(r)
      case Apply(Select(q, _), _)                                                         => leftmost(q)
      case Apply(TypeApply(Select(q, _), _), _)                                           => leftmost(q)
      case _                                                                              => None

  def path[V: Type](p: Expr[Any])(using Quotes): Expr[Captured[V]] =
    import quotes.reflect.*
    val term = p.asTerm
    val root = rootOf(term)
    if root.isEmpty then
      leftmost(term) match
        case Some(name) =>
          report.errorAndAbort(s"a path starts at an entity parameter of the entry point (query, policy) being built, not at `$name`", term.pos)
        case None =>
          report.errorAndAbort(s"expected a property path such as u.name or u.home.get.street, starting at an entity parameter of the entry point being built, not ${term.show}", term.pos)
    val rootType = root.get.tpe.widen
    val rootName = root.collect { case id: Ident => id.name }
    val (steps, v) = PathMacros.walk(rootType, t => root.exists(_ eq t), rootName, term)
    // the operator's type as seen from the root's type: in a generic DSL method over `E <: Keyed[?]`, `e.key` has the
    // type `e.K`, which is `E#K` seen from `E` and approximates to the path's `V`, its upper bound (23.3)
    val parameter = root.get.symbol
    def fromRoot(t: TypeRepr): TypeRepr = t match
      case tr @ TypeRef(q: TermRef, _) if q.termSymbol == parameter => q.widen.select(tr.typeSymbol)
      case AppliedType(tycon, args)                                => fromRoot(tycon).appliedTo(args.map(fromRoot))
      case AndType(a, b)                                           => AndType(fromRoot(a), fromRoot(b))
      case OrType(a, b)                                            => OrType(fromRoot(a), fromRoot(b))
      case other                                                   => other
    if !(v =:= PathMacros.approximate(fromRoot(TypeRepr.of[V]))) then
      report.errorAndAbort(
        s"the operator takes a path of type ${TypeRepr.of[V].show}, this path has type ${v.show}: an operator's type must be " +
          "exactly the path's type, so a value of another type is rejected (23.3)",
        term.pos
      )
    rootType.asType match
      case '[a] =>
        val token = Expr.summon[TypeToken[a]].getOrElse(
          report.errorAndAbort(s"no TypeToken[${rootType.show}] for the root of this path", term.pos))
        val built = '{ PropertyPath.fromSteps[a]($token, ${ Varargs(steps.map(PathMacros.stepExpr)) }*).asInstanceOf[PropertyPath[a, V]] }
        '{ CaptureMarker.slot[V](${ root.get.asExpr }, $built) }

  /** A lambda's parameters and body. */
  private def lambda(using Quotes)(t: quotes.reflect.Term): Option[(List[quotes.reflect.Symbol], quotes.reflect.Term)] =
    import quotes.reflect.*
    PathMacros.strip(t) match
      case Block(List(d: DefDef), Closure(_, _)) => d.rhs.map(body => (d.termParamss.flatMap(_.params).map(_.symbol), body))
      case Lambda(params, body)                  => Some((params.map(_.symbol), body))
      case _                                     => None

  def rooted1[A: Type, R: Type](body: Expr[Any])(using Quotes): Expr[R] = rooted[R](body, List(Type.of[A]))
  def rooted2[A: Type, B: Type, R: Type](body: Expr[Any])(using Quotes): Expr[R] = rooted[R](body, List(Type.of[A], Type.of[B]))
  def rooted3[A: Type, B: Type, C: Type, R: Type](body: Expr[Any])(using Quotes): Expr[R] =
    rooted[R](body, List(Type.of[A], Type.of[B], Type.of[C]))
  def rooted4[A: Type, B: Type, C: Type, D: Type, R: Type](body: Expr[Any])(using Quotes): Expr[R] =
    rooted[R](body, List(Type.of[A], Type.of[B], Type.of[C], Type.of[D]))

  /** `entities` are the entry point's entity types, one per parameter of the lambda. */
  private def rooted[R: Type](body: Expr[Any], entities: List[Type[?]])(using Quotes): Expr[R] =
    import quotes.reflect.*
    val arity = entities.size
    lambda(body.asTerm) match
      case Some((params, inner)) if params.size == arity =>
        // a pattern-matching lambda, `{ case u => … }`, is `x$1 => x$1 match …`: its paths start at the pattern's name
        PathMacros.strip(inner) match
          case Match(scrutinee, _) if params.exists(p => p.name.startsWith("x$") && PathMacros.strip(scrutinee).symbol == p) =>
            report.errorAndAbort("write the entry point's lambda with named parameters (u => …), not with case", body.asTerm.pos)
          case _ =>
        // a parameter declared with another type than the entry point's, `query[User] { (e: Entity) => … }`, would root
        // the captured paths at that type (a function of a supertype is a function of the subtype)
        params.zip(entities).foreach { (p, e) =>
          val declared = p.termRef.widen
          val expected = e match { case '[t] => TypeRepr.of[t] }
          if !(declared =:= expected) then
            report.errorAndAbort(s"the parameter `${p.name}` is declared as ${declared.show}, but the entry point's entity type is " +
              s"${expected.show}: declare it as ${expected.show} or leave its type out", body.asTerm.pos)
        }
        // { val scope = new PathScope(); <the body without the lambda> }: one scope per evaluation
        val sym   = Symbol.newVal(Symbol.spliceOwner, "scope", TypeRepr.of[PathScope], Flags.EmptyFlags, Symbol.noSymbol)
        val scope = ValDef(sym, Some('{ new PathScope() }.asTerm.changeOwner(sym)))
        Block(List(scope), removeParams(params, inner, Ref(sym).asExprOf[PathScope])).asExprOf[R]
      case _ =>
        report.errorAndAbort(s"expected a lambda of $arity entity parameter${if arity == 1 then "" else "s"} written here", body.asTerm.pos)

  /** Replaces each slot marker of a parameter by `Captured(scope, slot, path)` and every other use of a parameter by a
    * root marker, which fails to compile; then moves the body to the splice's owner.
    */
  private def removeParams(using Quotes)(params: List[quotes.reflect.Symbol], body: quotes.reflect.Term, scope: Expr[PathScope]): quotes.reflect.Term =
    import quotes.reflect.*
    val mapper = new TreeMap:
      override def transformTerm(tree: Term)(owner: Symbol): Term = tree match
        case Apply(TypeApply(fn, List(vt)), List(parameter, captured))
            if isMarker(fn.symbol, "slot") && params.contains(PathMacros.strip(parameter).symbol) =>
          val slot = params.indexOf(PathMacros.strip(parameter).symbol)
          vt.tpe.asType match
            case '[v] => '{ Captured[v]($scope, ${ Expr(slot) }, ${ transformTerm(captured)(owner).asExprOf[PropertyPath[?, v]] }) }.asTerm
        case id: Ident if params.contains(id.symbol) =>
          id.tpe.widen.asType match
            case '[a] => '{ CaptureMarker.root[a]($scope, ${ Expr(params.indexOf(id.symbol)) }) }.asTerm
        case t => super.transformTerm(t)(owner)
    mapper.transformTerm(body)(Symbol.spliceOwner).changeOwner(Symbol.spliceOwner)
