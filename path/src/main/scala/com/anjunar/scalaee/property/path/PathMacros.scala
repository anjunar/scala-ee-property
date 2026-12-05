package com.anjunar.scalaee.property.path

import com.anjunar.scalaee.reflection.TypeToken

import scala.quoted.*

/** The type constructors the selector classifies by name (docs/ARCHITECTURE.md 23.3): the core's holders, from the
  * closed table of 12.3, which the path artifact may not name as classes (Q-P56), and the closed table of standard
  * collections. A test in the engine, which sees both, checks the holders' names against the core's classes (R-P17).
  */
private[property] object HolderNames:
  private val core = "com.anjunar.scalaee.property."

  val scalars: Set[String]    = Set(core + "ReadOnlyProperty", core + "Property")
  val seqHolders: Set[String] = Set(core + "ReadOnlyListProperty", core + "ListProperty", core + "ReadOnlySetProperty", core + "SetProperty")
  val mapHolders: Set[String] = Set(core + "ReadOnlyMapProperty", core + "MapProperty")
  val holders: Set[String]    = scalars ++ seqHolders ++ mapHolders

  /** The closed table of standard collections (23.3), by the type constructor of the declared type, never by subtyping. */
  val seqs: Set[String] = Set(
    "scala.collection.Iterable", "scala.collection.Seq", "scala.collection.IndexedSeq",
    "scala.collection.immutable.Iterable", "scala.collection.immutable.Seq", "scala.collection.immutable.IndexedSeq",
    "scala.collection.immutable.List", "scala.collection.immutable.Vector", "scala.collection.Set",
    "scala.collection.immutable.Set", "java.util.Collection", "java.util.List", "java.util.Set", "java.util.SortedSet"
  )
  val maps: Set[String] = Set("scala.collection.Map", "scala.collection.immutable.Map", "java.util.Map")

/** The selector and marker macros (23.3). The selector follows the resolver step by step, so that `V` is the type the
  * resolver reaches and every step the resolver would refuse fails to compile, with a message that names the cause.
  * Shared with the capture protocol (`PathCapture`), which turns a captured expression into a path the same way.
  */
private[property] object PathMacros:
  /** Where a walk stands: the type the resolver has reached and how it got there. Not local to `walk`: a local enum
    * compiles to a lazily initialised object with a monitor, which 22.4 forbids in every class file.
    */
  enum At[T]:
    case Member(reached: T)      // after the root or a member step: classified by its declared type
    case HolderValue(reached: T) // after `.get` on a scalar holder: the logical value type
    case Element(reached: T)     // after a marker
    case InsideOption(inner: T)  // after `.get` on an Option: a member must follow

  /** What a type is to the resolver, decided by its type constructor as in 12.3 and 23.3. */
  enum Shape[T]:
    case Scalar(value: T)          // a scalar holder: `.get` only, as notation for its value
    case Elements(element: T)      // a list or set holder, or a collection of the closed table: `each` only
    case Entries(key: T, value: T) // a map holder, or a map of the closed table: `eachKey`, `eachValue` only
    case Optional(inner: T)        // Option: `.get` only, and only before a member
    case Entity()                  // a class the resolver looks properties up in
    case Opaque(why: String)       // a type a path cannot step into

  /** A type argument as a path reaches it: a wildcard (`Property[? <: Animal]`, `Property[?]`, a Java raw type) by its
    * upper bound, which is also what the engine's resolution of a path reaches (23.3, wildcards).
    */
  private def argument(using Quotes)(t: quotes.reflect.TypeRepr): quotes.reflect.TypeRepr =
    import quotes.reflect.*
    t match
      case TypeBounds(_, hi) => hi
      case other             => other

  /** A class nested in a class or trait: Reflection describes classes nested in objects, never inner classes of
    * instances (Refl. 7.4).
    */
  private def isInnerClass(using Quotes)(c: quotes.reflect.Symbol): Boolean =
    import quotes.reflect.*
    c.isClassDef && {
      val o = c.owner
      o.isClassDef && !o.flags.is(Flags.Module) && !o.flags.is(Flags.Package)
    }

  /** A type member selected on a type, `Identified#Id` or `E#K`, not a type parameter in scope or a stable path's. */
  private def isProjection(using Quotes)(t: quotes.reflect.TypeRepr): Boolean =
    import quotes.reflect.*
    t match
      case TypeRef(q, _) =>
        q match
          case NoPrefix() | _: TermRef | _: ThisType => false
          case _                                     => true
      case _ => false

  /** `V` with every abstract type member selected on a type replaced by its upper bound: `Identified#Id` is `Any`,
    * `Keyed[?]#K` is `Any`, `LongKeyed#K` is `Long` (23.3, generic helpers).
    */
  def approximate(using Quotes)(t: quotes.reflect.TypeRepr): quotes.reflect.TypeRepr =
    import quotes.reflect.*
    t match
      case AppliedType(tycon, args) => tycon.appliedTo(args.map(approximate))
      case AndType(a, b)            => AndType(approximate(a), approximate(b))
      case OrType(a, b)             => OrType(approximate(a), approximate(b))
      case tr @ TypeRef(q, _) if !tr.typeSymbol.isClassDef && isProjection(tr) =>
        // a class's type parameter: the argument the type gives it (`Crate[? <: Animal]#T` is `Animal`); otherwise the
        // member's bounds as seen from the type
        val sym    = tr.typeSymbol
        val owner  = sym.owner
        val index  = owner.declaredTypes.filter(_.isTypeParam).indexOf(sym)
        val viaArg = if index < 0 then None else q.baseType(owner) match
          case AppliedType(_, args) if index < args.size => Some(argument(args(index)))
          case _                                         => None
        viaArg match
          case Some(a) => approximate(a)
          case None =>
            q.memberType(sym) match
              case TypeBounds(_, hi) => approximate(hi)
              case other             => approximate(other)
      case other => other

  /** Whether `t` is or contains an inner class of a class or trait, a type that depends on an instance. */
  def mentionsInnerClass(using Quotes)(t: quotes.reflect.TypeRepr): Boolean =
    import quotes.reflect.*
    t.dealias match
      case AppliedType(tycon, args) => mentionsInnerClass(tycon) || args.exists(mentionsInnerClass)
      case AndType(a, b)            => mentionsInnerClass(a) || mentionsInnerClass(b)
      case OrType(a, b)             => mentionsInnerClass(a) || mentionsInnerClass(b)
      case TypeBounds(lo, hi)       => mentionsInnerClass(lo) || mentionsInnerClass(hi)
      case d                        => isInnerClass(d.typeSymbol)

  def shape(using Quotes)(t: quotes.reflect.TypeRepr): Shape[quotes.reflect.TypeRepr] =
    import quotes.reflect.*
    t.dealias match
      case AnnotatedType(underlying, _) => shape(underlying)
      case _: OrType                    => Shape.Opaque("a union, which the engine reports as plain")
      case _: AndType                   => Shape.Opaque("an intersection, which the engine reports as plain")
      case _: Refinement                => Shape.Opaque("a refinement type, which Reflection does not convert")
      case _: TermRef | _: ThisType     => Shape.Opaque("a singleton type, which Reflection reports as a singleton")
      case d =>
        val (ctor, args) = d match
          case AppliedType(tycon, as) => (tycon.typeSymbol, as.map(argument))
          case other                  => (other.typeSymbol, Nil)
        val name = ctor.fullName
        if ctor.flags.is(Flags.Opaque) then Shape.Opaque("an opaque type, whose members Reflection does not describe")
        else if !ctor.isClassDef && isProjection(d) then
          Shape.Opaque("an abstract type member, whose actual type the resolver cannot know from the root")
        else if !ctor.isClassDef then
          // a type parameter: classified by its first base class, its upper bound (23.5)
          d.baseClasses.headOption match
            case Some(base) if base.isClassDef && base != ctor => shape(d.baseType(base))
            case _                                             => Shape.Opaque("not a class type")
        else if isInnerClass(ctor) then
          Shape.Opaque("an inner class of a class or trait, which Reflection does not describe (Refl. 7.4)")
        else if HolderNames.scalars(name) then Shape.Scalar(args.head)
        else if HolderNames.seqHolders(name) then Shape.Elements(args.head)
        else if HolderNames.mapHolders(name) then Shape.Entries(args(0), args(1))
        else if name == "scala.Option" then Shape.Optional(args.head)
        else if HolderNames.seqs(name) then Shape.Elements(args.head)
        else if HolderNames.maps(name) then Shape.Entries(args(0), args(1))
        else if name.startsWith("scala.") || name.startsWith("java.") then
          Shape.Opaque("a standard library type, which Reflection does not describe (only Option is looked through)")
        else Shape.Entity()

  private def isHolder(using Quotes)(t: quotes.reflect.TypeRepr): Boolean =
    import quotes.reflect.*
    t.dealias match
      case AppliedType(tycon, _) => HolderNames.holders(tycon.typeSymbol.fullName)
      case other                 => HolderNames.holders(other.typeSymbol.fullName)

  def strip(using Quotes)(t: quotes.reflect.Term): quotes.reflect.Term =
    import quotes.reflect.*
    t match
      case Inlined(_, Nil, inner) => strip(inner)
      case Typed(inner, _)        => strip(inner)
      case Block(Nil, inner)      => strip(inner)
      case other                  => other

  /** `getName` gives `name`, `getURL` gives `URL`, as `java.beans.Introspector.decapitalize` and Reflection (12.3). */
  private def decapitalize(n: String): String =
    if n.length > 1 && n.charAt(0).isUpper && n.charAt(1).isUpper then n else s"${n.charAt(0).toLower}${n.substring(1)}"

  // ---- the markers --------------------------------------------------------------------------------------------------

  def each[C: Type](c: Expr[C])(using Quotes): Expr[Any] =
    import quotes.reflect.*
    shape(TypeRepr.of[C].widen) match
      case Shape.Elements(e) => e.asType match { case '[a] => '{ PathMarker.element[a]($c) } }
      case _                 => '{ PathMarker.noElements($c) }

  def entries[C: Type](c: Expr[C], key: Boolean)(using Quotes): Expr[Any] =
    import quotes.reflect.*
    shape(TypeRepr.of[C].widen) match
      case Shape.Entries(k, v) =>
        (if key then k else v).asType match
          case '[a] => if key then '{ PathMarker.key[a]($c) } else '{ PathMarker.value[a]($c) }
      case _ => '{ PathMarker.noEntries($c) }

  // ---- the selector -------------------------------------------------------------------------------------------------

  def all[E: Type](selectors: Expr[Seq[E => Any]], root: Expr[TypeToken[E]])(using Quotes): Expr[Seq[PropertyPath[E, ?]]] =
    import quotes.reflect.*
    selectors match
      case Varargs(each) => Expr.ofSeq(each.map(selector[E](_, root)))
      case other         => report.errorAndAbort("the selectors must be written where the paths are named, as inline varargs", other)

  def selector[E: Type](select: Expr[E => Any], root: Expr[TypeToken[E]])(using Quotes): Expr[PropertyPath[E, ?]] =
    import quotes.reflect.*
    val (param, body) = strip(select.asTerm) match
      case Block(List(d: DefDef), Closure(_, _)) if d.termParamss.flatMap(_.params).size == 1 && d.rhs.isDefined =>
        (d.termParamss.head.params.head.symbol, d.rhs.get)
      case other => report.errorAndAbort("expected a selector lambda such as _.name", other.pos)
    val (steps, v) = walk(TypeRepr.of[E], tree => tree match { case id: Ident => id.symbol == param; case _ => false }, Some(param.name), body)
    v.asType match
      case '[v] => '{ PropertyPath.fromSteps[E]($root, ${ Varargs(steps.map(stepExpr)) }*).asInstanceOf[PropertyPath[E, v]] }

  def stepExpr(using Quotes)(s: PathStep): Expr[PathStep] = s match
    case PathStep.Member(n) => '{ PathStep.Member(${ Expr(n) }) }
    case PathStep.Element   => '{ PathStep.Element }
    case PathStep.Key       => '{ PathStep.Key }
    case PathStep.Value     => '{ PathStep.Value }

  /** One walk over a chain of members from a root, `body`: `isRoot` recognises the root term (the selector's
    * parameter, a capture protocol's root marker); `rootName` is the parameter's name, which an untyped selector still
    * shows. Returns the steps and the type the resolver reaches, `V`; fails with a message at the step the resolver
    * would refuse.
    */
  def walk(using Quotes)(
      rootType: quotes.reflect.TypeRepr,
      isRoot: quotes.reflect.Term => Boolean,
      rootName: Option[String],
      body: quotes.reflect.Term
  ): (List[PathStep], quotes.reflect.TypeRepr) =
    import quotes.reflect.*

    def fail(message: String, t: Tree): Nothing = report.errorAndAbort(message, t.pos)

    type At = PathMacros.At[TypeRepr]

    def reachedType(at: At): TypeRepr = at match
      case At.Member(t)       => t
      case At.HolderValue(t)  => t
      case At.Element(t)      => t
      case At.InsideOption(t) => t

    /** The type the resolver reports for the walk so far: a scalar's logical value type, otherwise the declared type. */
    def resolvedV(at: At): TypeRepr = at match
      case At.Member(t) =>
        shape(t) match
          case Shape.Scalar(v) => v
          case _               => t
      case other => reachedType(other)

    /** The shape a value has where it is reached; a holder reached as a value is opaque (12.3: no recursive unwrapping). */
    def shapeAt(at: At): Shape[TypeRepr] = at match
      case At.Member(t) => shape(t)
      case At.InsideOption(t) =>
        shape(t) match
          case Shape.Entity() => Shape.Entity()
          case _              => Shape.Opaque("not a class the resolver looks properties up in")
      case other =>
        val t = reachedType(other)
        if isHolder(t) then Shape.Opaque("a holder held as a value, which the engine does not unwrap (12.3)") else shape(t)

    def markerOwner(sym: Symbol): Boolean = sym.owner.fullName == "com.anjunar.scalaee.property.path.PathMarker$"

    def marker(sym: Symbol): Option[(PathStep, String)] =
      if !markerOwner(sym) then None
      else
        sym.name match
          case "element" => Some((PathStep.Element, "each"))
          case "key"     => Some((PathStep.Key, "eachKey"))
          case "value"   => Some((PathStep.Value, "eachValue"))
          case _         => None

    def isRecord(cls: Symbol): Boolean = cls.typeRef.baseClasses.exists(_.fullName == "java.lang.Record")

    /** A record's components: the parameters of its canonical constructor, which are also its fields. */
    def isRecordComponent(sym: Symbol): Boolean =
      val cls = sym.owner
      cls.declaredFields.exists(_.name == sym.name) || cls.primaryConstructor.paramSymss.flatten.exists(_.name == sym.name)

    /** A parameterless Java method of `cls` named `name` that returns a `boolean`. */
    def booleanGetter(cls: Symbol, name: String): Boolean =
      cls.methodMember(name).exists(m => m.paramSymss == List(Nil) && (cls.typeRef.memberType(m) match
        case mt: MethodType => mt.resType =:= TypeRepr.of[Boolean]
        case _              => false))

    /** The property name of a Java member read with `()`, as Reflection names it (12.3): a record's component as
      * written; otherwise a bean getter's, `getName` gives `name`, `isActive` on a `boolean` gives `active`. A `getX`
      * beside a `boolean isX()` does not name the property `x`, which Reflection reads with `isX`.
      */
    def javaPropertyName(sym: Symbol, result: TypeRepr): Either[String, String] =
      val n   = sym.name
      val cls = sym.owner
      if isRecord(cls) then
        if isRecordComponent(sym) then Right(n)
        else Left(s"`$n` is a method of the record ${cls.name}, not one of its components, which are its properties")
      else if n.startsWith("get") && n.length > 3 && n.charAt(3).isUpper && !(result =:= TypeRepr.of[Unit]) then
        val rest = n.substring(3)
        if !(result =:= TypeRepr.of[Boolean]) && booleanGetter(cls, "is" + rest) then
          Left(s"`$n` does not name the property ${decapitalize(rest)}: Reflection reads it with the boolean `is$rest`, so a path names it so")
        else Right(decapitalize(rest))
      else if n.startsWith("is") && n.length > 2 && n.charAt(2).isUpper && result =:= TypeRepr.of[Boolean] then Right(decapitalize(n.substring(2)))
      else Left(s"`$n` is a Java method, not a bean getter (getX, isX for a boolean) or a record component")

    def isJavaAccessor(sym: Symbol): Boolean =
      sym.flags.is(Flags.JavaDefined) && sym.isDefDef && sym.paramSymss == List(Nil)

    /** The member's type as the resolver sees it in the type reached so far, `qt`: the member that `qt`'s class
      * declares or inherits (an override in a subclass, not the member of the static type it was selected on, which an
      * ascription such as `(s: Base).title` may widen), as seen from `qt`, not from the selector's parameter, so that
      * the type never refers to the instance (an abstract type member, a wildcard argument).
      */
    def memberResult(reached: TypeRepr, s: Symbol): TypeRepr =
      val qt     = reached.dealias
      val actual = qt.classSymbol match
        case Some(c) if c != s.owner =>
          val o = s.overridingSymbol(c)
          if o.exists then o else s
        case _ => s
      approximate(qt.memberType(actual) match
        case mt: MethodType => mt.resType
        case ByNameType(t)  => t
        case other          => other)

    val unreflected   = "com.anjunar.scalaee.reflection.annotation.unreflected"
    val privateAccess = "com.anjunar.scalaee.reflection.PrivateAccess"

    /** Whether the companion of `cls` holds a `PrivateAccess`, through which Reflection describes the private and
      * protected members of `cls` (Refl. ADR-027).
      */
    def derivesPrivateAccess(cls: Symbol): Boolean =
      val companion = cls.companionModule
      companion.exists && (companion.declaredFields ++ companion.declaredMethods.filter(_.paramSymss.isEmpty)).exists { d =>
        companion.termRef.memberType(d).widenByName.baseClasses.exists(_.fullName == privateAccess)
      }

    def isNonPublic(s: Symbol): Boolean =
      s.flags.is(Flags.Private) || s.flags.is(Flags.Protected) || s.privateWithin.isDefined || s.protectedWithin.isDefined

    /** A member step on the value reached so far; `name` is the property's name. */
    def member(steps: List[PathStep], at: At, sel: Select, name: Either[String, String]): (List[PathStep], At) =
      val written = sel.name
      val qt      = reachedType(at)
      shapeAt(at) match
        case Shape.Entity() =>
          val s     = sel.symbol
          val owner = s.owner.fullName
          // Reflection describes neither what the compiler generates nor the members of Any and Object (12.2)
          val universal = s.allOverriddenSymbols.find(o => o.owner == defn.AnyClass || o.owner == defn.ObjectClass)
          if owner.startsWith("scala.") || owner.startsWith("java.") then
            fail(s"`$written` is a member of the standard library's $owner, not a property of ${qt.show}", sel)
          // Scala 3.10 flags the accessors it enters for a Java record's components as Synthetic; they are the record's
          // members, which Reflection describes (12.3), so a Java member is generated only if it is an artifact
          else if (s.flags.is(Flags.Synthetic) && !s.flags.is(Flags.JavaDefined)) || s.flags.is(Flags.Artifact) || s.name.contains('$') then
            fail(s"`$written` is generated by the compiler, and Reflection does not describe it as a property of ${qt.show}", sel)
          else if universal.isDefined then
            fail(s"`$written` overrides a member of ${universal.get.owner.fullName}, which Reflection does not describe as a property", sel)
          else if s.flags.is(Flags.Module) then
            fail(s"`$written` is an object nested in ${qt.show}, not a property of it", sel)
          else if s.annotations.exists(_.tpe.typeSymbol.fullName == unreflected) then
            fail(s"`$written` is annotated @unreflected, so Reflection does not describe it as a property of ${qt.show}", sel)
          else if isNonPublic(s) && !derivesPrivateAccess(s.owner) then
            fail(s"`$written` is not public, and Reflection describes non-public members only of a class whose companion " +
              s"holds a PrivateAccess (Refl. ADR-027), which ${s.owner.name} does not", sel)
          else
            val result = memberResult(qt, s)
            result.dealias match
              case _: TermRef | _: ThisType => fail(s"`$written` has a singleton type, ${result.show}, which a path does not support", sel)
              case _: Refinement            => fail(s"`$written` has a refinement type, ${result.show}, which Reflection does not convert", sel)
              case _                        =>
            name match
              case Right(n)  => (steps :+ PathStep.Member(n), At.Member(result))
              case Left(why) => fail(why, sel)
        case other => notInto(other, qt, written, sel)

    /** The failure for a member of a value the path cannot look properties up in. */
    def notInto(shape: Shape[TypeRepr], qt: TypeRepr, written: String, at: Tree): Nothing = shape match
      case Shape.Scalar(_) =>
        fail(s"`$written` is a member of the holder ${qt.show}, not of its value: a path names the value with .get", at)
      case Shape.Optional(_)   => fail(s"`$written` is a member of ${qt.show}: a path looks through an Option with .get", at)
      case Shape.Elements(_)   => fail(s"`$written` is a member of ${qt.show}: a path walks into its elements with .each", at)
      case Shape.Entries(_, _) =>
        fail(s"`$written` is a member of ${qt.show}: a path walks into its entries with .eachKey or .eachValue", at)
      case Shape.Opaque(why) => fail(s"`$written`: a path cannot step into ${qt.show}, $why", at)
      case Shape.Entity()    => fail(s"`$written` is not a property of ${qt.show}", at)

    def go(term: Term): (List[PathStep], At) =
      strip(term) match
        case t if isRoot(t) => (Nil, At.Member(rootType))
        case sel @ Select(qualifier, name) =>
          val (steps, at) = go(qualifier)
          (shapeAt(at), at) match
            case (Shape.Scalar(v), At.Member(_)) if name == "get" => (steps, At.HolderValue(v))
            case (Shape.Optional(inner), _) if name == "get"     => (steps, At.InsideOption(inner))
            case _ =>
              val s = sel.symbol
              val name =
                if s.isValDef || (s.isDefDef && s.paramSymss.isEmpty) then Right(sel.name)
                else if isJavaAccessor(s) then Left(s"`${sel.name}` is a Java method: write it with ()")
                else Left(s"`${sel.name}` is not a parameterless member of ${reachedType(at).show}")
              member(steps, at, sel, name)
        case app @ Apply(sel @ Select(qualifier, _), Nil) if isJavaAccessor(sel.symbol) =>
          val (steps, at) = go(qualifier)
          member(steps, at, sel, javaPropertyName(sel.symbol, app.tpe.widen))
        case Apply(TypeApply(fn, _), List(receiver)) if marker(fn.symbol).isDefined =>
          val (step, word) = marker(fn.symbol).get
          val (steps, at)  = go(receiver)
          (step, shapeAt(at), at) match
            case (PathStep.Element, Shape.Elements(e), _) => (steps :+ step, At.Element(e))
            case (PathStep.Key, Shape.Entries(k, _), _)   => (steps :+ step, At.Element(k))
            case (PathStep.Value, Shape.Entries(_, v), _) => (steps :+ step, At.Element(v))
            case (_, _, At.InsideOption(_)) =>
              fail(s"$word cannot follow .get on an Option: a path looks through an Option only to a member of the class " +
                "inside it (23.3), so a collection inside an Option is not walked", receiver)
            case _ => fail(s"$word cannot be applied to ${reachedType(at).show} here", receiver)
        case Apply(fn, List(receiver)) if markerOwner(fn.symbol) =>
          val t = receiver.tpe.widen
          if fn.symbol.name == "noElements" then
            fail(s"each needs a list or set property or a collection of the closed table (23.3), not ${t.show}", receiver)
          else fail(s"eachKey and eachValue need a map property or a map of the closed table (23.3), not ${t.show}", receiver)
        case app @ Apply(Select(_, _) | TypeApply(Select(_, _), _), args) =>
          val sel = app.fun match
            case TypeApply(s: Select, _) => s
            case s: Select               => s
            case other                   => fail(s"expected a property path such as _.name, not ${other.show}", other)
          val (_, at) = go(sel.qualifier)
          val owner   = sel.symbol.owner.fullName
          shapeAt(at) match
            case Shape.Entity() if owner.startsWith("scala.") || owner.startsWith("java.") =>
              fail(s"`${sel.name}` is a member of the standard library's $owner, not a property of ${reachedType(at).show}", sel)
            case Shape.Entity() if args.isEmpty => fail(s"`${sel.name}` has a parameter list: a path names parameterless members only", app)
            case Shape.Entity()                 => fail(s"`${sel.name}` takes arguments: a path names parameterless members only", app)
            case other                          => notInto(other, reachedType(at), sel.name, sel)
        case id: Ident if rootName.contains(id.name) =>
          fail("the selector does not type; the type checker's error says why", id)
        case id: Ident =>
          fail(s"a path starts at the selector's parameter, not at `${id.name}`", id)
        case other => fail(s"expected a property path such as _.name or _.home.get.street, not ${other.show}", other)

    shape(rootType) match
      case Shape.Entity() =>
      case _ => fail(s"the root of a path must be a class the resolver looks properties up in, not ${rootType.show}", body)
    val (steps, at) = go(body)
    at match
      case At.InsideOption(_) =>
        fail("a path cannot end with .get on an Option: end it at the Option, whose type the path then has", body)
      case _ =>
    val v = approximate(resolvedV(at))
    if mentionsInnerClass(v) then
      fail(s"this path reaches ${v.show}, an inner class of a class or trait or a type that contains one: its type depends " +
        "on an instance, and Reflection does not describe inner classes (Refl. 7.4)", body)
    (steps, v)
