// Spike E-P58: can the path artifact of Q-P56 exist without the core? The library below has no dependency on
// scala-ee-property (it is compiled alone); it recognises the core's holders by the fully qualified names of their type
// constructors, from the closed table of 12.3, as the engine does. The type a selector reaches, V, and the element type
// of `each`, `eachKey` and `eachValue` are computed by transparent macros. The selector follows the resolver of 23.3
// step by step, so that V is the type the resolver reaches (review F5) and every member of a holder, an Option, a
// collection or a standard type is rejected (review F6). The root is a String here; E-P52 showed the TypeToken root.
package pathx

import scala.annotation.compileTimeOnly
import scala.quoted.*

enum PathStep:
  case Property(name: String)
  case Element
  case Key
  case Value

final class PropertyPath[E, V](val root: String, val steps: Vector[PathStep]):
  override def toString: String =
    root + steps.map {
      case PathStep.Property(n) => "." + n
      case PathStep.Element     => "[*]"
      case PathStep.Key         => "{key}"
      case PathStep.Value       => "{value}"
    }.mkString

object PropertyPath:
  transparent inline def apply[E](inline select: E => Any): PropertyPath[E, ?] = ${ PathMacros.selector[E]('select) }
  /** Several selectors at once, for a consumer's API with a variable number of them (review F20). */
  inline def all[E](inline selectors: (E => Any)*): Seq[PropertyPath[E, ?]] = ${ PathMacros.all[E]('selectors) }

/** What the markers expand to; any use that no selector consumed is a compile error. */
object PathMarker:
  @compileTimeOnly("each may only be used inside a property path")
  def element[A](c: Any): A = throw UnsupportedOperationException()
  @compileTimeOnly("eachKey may only be used inside a property path")
  def key[A](c: Any): A = throw UnsupportedOperationException()
  @compileTimeOnly("eachValue may only be used inside a property path")
  def value[A](c: Any): A = throw UnsupportedOperationException()
  // A marker on a receiver that has no elements or entries. The extension does not fail itself: a transparent extension
  // whose expansion fails is reported as "value each is not a member of ...", which hides the reason (review F22).
  @compileTimeOnly("each applies to list and set properties and to the collections of the closed table (23.3) only")
  def noElements(c: Any): Nothing = throw UnsupportedOperationException()
  @compileTimeOnly("eachKey and eachValue apply to map properties and to the maps of the closed table (23.3) only")
  def noEntries(c: Any): Nothing = throw UnsupportedOperationException()

extension [C](inline c: C)
  transparent inline def each: Any      = ${ PathMacros.each[C]('c) }
  transparent inline def eachKey: Any   = ${ PathMacros.mapSide[C]('c, true) }
  transparent inline def eachValue: Any = ${ PathMacros.mapSide[C]('c, false) }

object PathMacros:
  private val core    = "com.anjunar.scalaee.property."
  private val scalars = Set(core + "ReadOnlyProperty", core + "Property")
  private val seqHolders = Set(core + "ReadOnlyListProperty", core + "ListProperty", core + "ReadOnlySetProperty", core + "SetProperty")
  private val mapHolders = Set(core + "ReadOnlyMapProperty", core + "MapProperty")
  // The closed table of standard collections (23.3), by type constructor of the declared type, never by subtyping.
  private val seqs = Set(
    "scala.collection.Iterable", "scala.collection.Seq", "scala.collection.IndexedSeq",
    "scala.collection.immutable.Iterable", "scala.collection.immutable.Seq", "scala.collection.immutable.IndexedSeq",
    "scala.collection.immutable.List", "scala.collection.immutable.Vector", "scala.collection.Set",
    "scala.collection.immutable.Set", "java.util.Collection", "java.util.List", "java.util.Set", "java.util.SortedSet")
  private val maps = Set("scala.collection.Map", "scala.collection.immutable.Map", "java.util.Map")

  /** What a type is to the resolver, decided by its type constructor as in 12.3 and 23.3. */
  private enum Shape[T]:
    case Scalar(value: T)            // a scalar holder: `.get` only, as notation
    case Elements(element: T)        // a list or set holder, or a collection of the closed table: `each` only
    case Entries(key: T, value: T)   // a map holder, or a map of the closed table: `eachKey`, `eachValue` only
    case Optional(inner: T)          // Option: `.get` only, and only before a member
    case Entity()                    // a class the resolver looks properties up in
    case Opaque(why: String)         // a type a path cannot step into

  private def shape(using Quotes)(t: quotes.reflect.TypeRepr): Shape[quotes.reflect.TypeRepr] =
    import quotes.reflect.*
    t.dealias match
      case AnnotatedType(underlying, _) => shape(underlying)
      case _: OrType  => Shape.Opaque("a union, which the engine reports as plain")
      case _: AndType => Shape.Opaque("an intersection, which the engine reports as plain")
      case d =>
        val (ctor, args) = d match
          case AppliedType(tycon, as) => (tycon.typeSymbol, as)
          case other                  => (other.typeSymbol, Nil)
        val name = ctor.fullName
        if !ctor.isClassDef then
          // a type parameter or an abstract type: classified by its first base class, its upper bound (review F11)
          d.baseClasses.headOption match
            case Some(base) if base.isClassDef => shape(d.baseType(base))
            case _                             => Shape.Opaque("not a class type")
        else if scalars(name) then Shape.Scalar(args.head)
        else if seqHolders(name) then Shape.Elements(args.head)
        else if mapHolders(name) then Shape.Entries(args(0), args(1))
        else if name == "scala.Option" then Shape.Optional(args.head)
        else if seqs(name) then Shape.Elements(args.head)
        else if maps(name) then Shape.Entries(args(0), args(1))
        else if name.startsWith("scala.") || name.startsWith("java.") then
          Shape.Opaque("a standard library type, which Reflection does not describe (only Option is looked through)")
        else Shape.Entity()

  private def strip(using Quotes)(t: quotes.reflect.Term): quotes.reflect.Term =
    import quotes.reflect.*
    t match
      case Inlined(_, _, inner) => strip(inner)
      case Typed(inner, _)      => strip(inner)
      case Block(Nil, inner)    => strip(inner)
      case other                => other

  private def eachError(using Quotes)(t: quotes.reflect.TypeRepr): String =
    s"each needs a list or set property or a collection of the closed table (23.3), not ${t.show}"

  def each[C: Type](c: Expr[C])(using Quotes): Expr[Any] =
    import quotes.reflect.*
    val t = TypeRepr.of[C].widen
    shape(t) match
      case Shape.Elements(e) => e.asType match { case '[a] => '{ PathMarker.element[a]($c) } }
      case _                 => '{ PathMarker.noElements($c) }

  def mapSide[C: Type](c: Expr[C], key: Boolean)(using Quotes): Expr[Any] =
    import quotes.reflect.*
    val t = TypeRepr.of[C].widen
    shape(t) match
      case Shape.Entries(k, v) =>
        (if key then k else v).asType match
          case '[a] => if key then '{ PathMarker.key[a]($c) } else '{ PathMarker.value[a]($c) }
      case _ => '{ PathMarker.noEntries($c) }

  def all[E: Type](selectors: Expr[Seq[E => Any]])(using Quotes): Expr[Seq[PropertyPath[E, ?]]] =
    import quotes.reflect.*
    selectors match
      case Varargs(each) => Expr.ofSeq(each.map(selector[E](_)))
      case other         => report.errorAndAbort("the selectors must be written where the paths are named", other)

  def selector[E: Type](select: Expr[E => Any])(using Quotes): Expr[PropertyPath[E, ?]] =
    import quotes.reflect.*
    def fail(message: String, t: Tree): Nothing = report.errorAndAbort(message, t.pos)
    val (param, body) = strip(select.asTerm) match
      case Block(List(d: DefDef), Closure(_, _)) if d.termParamss.flatMap(_.params).size == 1 && d.rhs.isDefined =>
        (d.termParamss.head.params.head.symbol, d.rhs.get)
      case other => fail("expected a selector lambda such as _.name", other)

    // Where the walk stands: the type the resolver has reached, its shape, and how it got there.
    enum At:
      case Member(reached: TypeRepr)        // after the root or a member step: classified by its declared type
      case HolderValue(reached: TypeRepr)   // after `.get` on a scalar holder: the logical value type
      case Element(reached: TypeRepr)       // after a marker
      case InsideOption(inner: TypeRepr)    // after `.get` on an Option: a member must follow
    def reachedType(at: At): TypeRepr = at match
      case At.Member(t)       => t
      case At.HolderValue(t)  => t
      case At.Element(t)      => t
      case At.InsideOption(t) => t
    def resolvedV(at: At): TypeRepr = at match
      case At.Member(t) => shape(t) match
        case Shape.Scalar(v) => v      // the resolver's current: the logical value type of a scalar
        case _               => t      // a plain member's declared type, a collection holder's declared type
      case other => reachedType(other)
    // The shape a value has where it is reached; a holder reached as a value is opaque (12.3: no recursive unwrapping).
    def shapeAt(at: At): Shape[TypeRepr] = at match
      case At.Member(t) => shape(t)
      case At.InsideOption(t) => shape(t) match
        case Shape.Entity() => Shape.Entity()
        case _            => Shape.Opaque("not a class the resolver looks properties up in")
      case other => shape(reachedType(other)) match
        case Shape.Scalar(_) | Shape.Elements(_) | Shape.Entries(_, _) if isHolder(reachedType(other)) =>
          Shape.Opaque("a holder held as a value, which the engine does not unwrap (12.3)")
        case s => s
    def isHolder(t: TypeRepr): Boolean = t.dealias match
      case AppliedType(tycon, _) => tycon.typeSymbol.fullName.startsWith(core)
      case _                     => false
    def marker(sym: Symbol): Option[(PathStep, String)] =
      if sym.owner.fullName != "pathx.PathMarker$" then None
      else sym.name match
        case "element" => Some((PathStep.Element, "each"))
        case "key"     => Some((PathStep.Key, "eachKey"))
        case "value"   => Some((PathStep.Value, "eachValue"))
        case _         => None
    def stepExpr(s: PathStep): Expr[PathStep] = s match
      case PathStep.Property(n) => '{ PathStep.Property(${ Expr(n) }) }
      case PathStep.Element     => '{ PathStep.Element }
      case PathStep.Key         => '{ PathStep.Key }
      case PathStep.Value       => '{ PathStep.Value }

    def go(term: Term): (List[PathStep], At) =
      strip(term) match
        case id: Ident if id.symbol == param => (Nil, At.Member(TypeRepr.of[E]))
        case sel @ Select(qualifier, name) =>
          val (steps, at) = go(qualifier)
          val q = reachedType(at)
          (shapeAt(at), at) match
            case (Shape.Scalar(v), At.Member(_)) if name == "get" => (steps, At.HolderValue(v))
            case (Shape.Optional(inner), _) if name == "get"     => (steps, At.InsideOption(inner))
            case (Shape.Entity(), _) =>
              val s = sel.symbol
              val owner = s.owner.fullName
              if owner.startsWith("scala.") || owner.startsWith("java.") then
                fail(s"`$name` is a member of the standard library's $owner, not a property of ${q.show}", sel)
              else if s.isValDef || (s.isDefDef && s.paramSymss.isEmpty) then (steps :+ PathStep.Property(name), At.Member(sel.tpe.widenTermRefByName))
              else fail(s"`$name` is not a parameterless member of ${q.show}", sel)
            case (Shape.Scalar(_), _) =>
              fail(s"`$name` is a member of the holder ${q.show}, not of its value: a path names the value with .get", sel)
            case (Shape.Optional(_), _) =>
              fail(s"`$name` is a member of ${q.show}: a path looks through an Option with .get", sel)
            case (Shape.Elements(_), _) =>
              fail(s"`$name` is a member of ${q.show}: a path walks into its elements with .each", sel)
            case (Shape.Entries(_, _), _) =>
              fail(s"`$name` is a member of ${q.show}: a path walks into its entries with .eachKey or .eachValue", sel)
            case (Shape.Opaque(why), _) =>
              fail(s"`$name`: a path cannot step into ${q.show}, $why", sel)
        case Apply(TypeApply(fn, _), List(receiver)) if marker(fn.symbol).isDefined =>
          val (step, word) = marker(fn.symbol).get
          val (steps, at) = go(receiver)
          (step, shapeAt(at)) match
            case (PathStep.Element, Shape.Elements(e))  => (steps :+ step, At.Element(e))
            case (PathStep.Key, Shape.Entries(k, _))    => (steps :+ step, At.Element(k))
            case (PathStep.Value, Shape.Entries(_, v))  => (steps :+ step, At.Element(v))
            case _ => fail(s"$word cannot be applied to ${reachedType(at).show} here", receiver)
        case Apply(fn, List(receiver)) if fn.symbol.owner.fullName == "pathx.PathMarker$" =>
          val t = receiver.tpe.widen
          if fn.symbol.name == "noElements" then fail(eachError(t), receiver) else fail(s"eachKey and eachValue need a map property or a map of the closed table (23.3), not ${t.show}", receiver)
        case app @ Apply(sel @ Select(qualifier, name), _) =>
          val (_, at) = go(qualifier)
          shapeAt(at) match
            case Shape.Opaque(why) => fail(s"`$name`: a path cannot step into ${reachedType(at).show}, $why", sel)
            case _                 => fail(s"`$name` takes arguments: a path names parameterless members only", app)
        case id: Ident if id.name == param.name =>
          fail("the selector does not type; the type checker's error says why", id)
        case other => fail(s"expected a property path such as _.name or _.home.get.street, not ${other.show}", other)

    val (steps, at) = go(body)
    at match
      case At.InsideOption(_) =>
        fail("a path cannot end with .get on an Option: end it at the Option, whose type the path then has", body)
      case _ =>
    resolvedV(at).asType match
      case '[v] =>
        '{ new PropertyPath[E, v](${ Expr(TypeRepr.of[E].show) }, Vector(${ Varargs(steps.map(stepExpr)) }*)) }
