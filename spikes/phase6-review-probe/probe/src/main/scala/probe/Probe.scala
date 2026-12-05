package probe

import scala.quoted.*

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.*
import com.anjunar.scalaee.reflection.TypeToken

/** The review's probes (phase 6 review; target/phase6-review only). */
object Probe:
  /** The static type of an expression, as the compiler shows it. */
  inline def staticType[T](inline x: T): String = ${ staticTypeImpl[T]('x) }

  /** A path: its rendering, its steps, its static type, the resolver's result, and whether `V` is the resolved type. */
  inline def check[P](inline p: P)(using r: PropertyResolver): String = ${ checkImpl[P]('p, 'r, '{ true }) }

  /** As `check`, without a `TypeToken` for `V` (for a `V` Reflection's macro cannot convert). */
  inline def checkPlain[P](inline p: P)(using r: PropertyResolver): String = ${ checkImpl[P]('p, 'r, '{ false }) }

  def staticTypeImpl[T: Type](x: Expr[T])(using Quotes): Expr[String] =
    import quotes.reflect.*
    Expr(x.asTerm.tpe.widen.show(using Printer.TypeReprShortCode))

  def checkImpl[P: Type](p: Expr[P], r: Expr[PropertyResolver], withToken: Expr[Boolean])(using Quotes): Expr[String] =
    import quotes.reflect.*
    val static = p.asTerm.tpe.widen
    val shown  = static.show(using Printer.TypeReprShortCode)
    val token: Expr[Option[TypeToken[?]]] =
      if !withToken.valueOrAbort then '{ None }
      else
        static.dealias match
          case AppliedType(_, List(_, v)) if (v match { case _: TypeBounds => false; case _ => true }) =>
            v.asType match
              case '[t] =>
                Expr.summon[TypeToken[t]] match
                  case Some(t) => '{ Some($t) }
                  case None    => '{ None }
          case _ => '{ None }
    '{ Probe.report(${ Expr(shown) }, $token, $p, $r) }

  def report(static: String, token: Option[TypeToken[?]], path: Any, r: PropertyResolver): String =
    path match
      case p: PropertyPath[?, ?] =>
        val steps    = p.steps.mkString("[", ", ", "]")
        val resolved = try Right(r.resolve(p)) catch case e: Throwable => Left(e)
        val verdict = (token, resolved) match
          case (Some(t), Right(rp)) =>
            if t.tpe == rp.valueType then "OK V = valueType"
            else s"DIFF V != valueType; V as Type: ${t.tpe}; valueType: ${rp.valueType}"
          case (None, Right(rp)) => s"resolved (no TypeToken for V); valueType: ${rp.valueType}"
          case (_, Left(e))      => s"UNRESOLVED ${e.getClass.getSimpleName}: ${e.getMessage}"
        s"${p.render} | steps $steps | static $static | resolved ${resolved.fold(_ => "-", _.valueType.show)} | $verdict"
      case other => s"not a path: $other (static $static)"

/** Shows which macro ran first: how the root of a path expression looks when an operator's macro runs. */
object Order:
  /** "parameter u" if the operator expands before the entry point; "root marker" if the entry point expanded first. */
  inline def rootKind(inline p: Any): String = ${ rootKindImpl('p) }

  def rootKindImpl(p: Expr[Any])(using Quotes): Expr[String] =
    import quotes.reflect.*
    def strip(t: Term): Term = t match
      case Inlined(_, _, inner) => strip(inner)
      case Typed(inner, _)      => strip(inner)
      case Block(Nil, inner)    => strip(inner)
      case other                => other
    def root(t: Term): String = strip(t) match
      case id: Ident                                                => if id.symbol.flags.is(Flags.Param) then s"parameter ${id.name}" else s"identifier ${id.name}"
      case Apply(TypeApply(fn, _), _) if fn.symbol.name == "root" => s"root marker (${fn.symbol.owner.fullName})"
      case Select(q, _)                                             => root(q)
      case Apply(Select(q, _), Nil)                                 => root(q)
      case other                                                    => "other: " + other.show
    Expr(root(p.asTerm))
