package com.anjunar.scalaee.property.resolution.model.capture

import scala.quoted.*

/** What an entry point's macro finds in its lambda when it runs (criterion (7) of 23.10, R-P12): slot markers left by
  * operators that expanded first, or the parameter itself where the macro expands first. Test code: `plain` has the
  * shape of `rooted1`, `viaTransparent` the shape of a consumer's transparent entry point (a transparent method that
  * calls a plain inline macro), `transparentMacro` the shape no consumer can give `rooted1` to `rooted4`.
  */
object OrderProbe:
  inline def plain[E](inline body: E => Any): String                        = ${ inspect('body) }
  transparent inline def viaTransparent[E](inline body: E => Any): String   = plain[E](body)
  transparent inline def transparentMacro[E](inline body: E => Any): String = ${ inspect('body) }

  /** The implementation of `queryOuterFirst` (Dsl.scala): `rooted1`'s macro, called from a method that is not inline,
    * since a splice of the internal `CaptureMacros` inside an inline method makes the compiler add an inline accessor.
    */
  def outerFirst[E: Type](body: Expr[Any])(using Quotes): Expr[Query] =
    com.anjunar.scalaee.property.path.CaptureMacros.rooted1[E, Query](body)

  def inspect(body: Expr[Any])(using Quotes): Expr[String] =
    import quotes.reflect.*
    def strip(t: Term): Term = t match
      case Inlined(_, _, inner) => strip(inner)
      case Block(Nil, inner)    => strip(inner)
      case other                => other
    val (param, rhs) = strip(body.asTerm) match
      case Block(List(d: DefDef), _) => (d.termParamss.head.params.head.symbol, d.rhs.get)
      case other                     => report.errorAndAbort("expected a lambda", other.pos)
    var slots = 0
    var uses  = 0
    new TreeTraverser:
      override def traverseTree(tree: Tree)(owner: Symbol): Unit = tree match
        case Apply(TypeApply(fn, _), List(arg, _)) if fn.symbol.name == "slot" && fn.symbol.owner.fullName.endsWith("CaptureMarker$") =>
          slots += 1
        case id: Ident if id.symbol == param => uses += 1
        case t                               => super.traverseTree(t)(owner)
    .traverseTree(rhs)(Symbol.spliceOwner)
    Expr(s"${param.name}: $slots slot marker(s) of expanded paths, $uses other use(s) of the parameter")
