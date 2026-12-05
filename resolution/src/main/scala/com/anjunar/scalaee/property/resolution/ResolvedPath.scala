package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.reflection.{Reflection, ReflectionException, Type, TypeToken}

/** A path the engine could not resolve (docs/ARCHITECTURE.md 23.3): the message names the path, the step and the cause;
  * Reflection's exception, where it was the cause, is chained. Resolutions that fail are not cached; consumers resolve
  * their paths when they build them (R-P14).
  */
final class PathResolutionException(message: String, cause: Throwable) extends RuntimeException(s"[scala-ee-property] $message", cause):
  def this(message: String) = this(message, null)

/** One resolved step (23.4): the type it was resolved in, the logical property for a `Member` step, the type reached:
  * a scalar's or plain member's logical value type, a list, set or map property's declared holder type, an element,
  * key or value type; a wildcard (`Property[? <: Animal]`) by its upper bound, as the selector types it (23.3).
  */
final case class ResolvedStep(step: PathStep, owner: Type, property: Option[LogicalProperty[?]], reached: Type):
  /** `scalar name (writable) in User -> String`, `element in ListProperty[Address] -> Address`. */
  def describe: String =
    val what = property match
      case Some(p) => s"${p.kindName} ${p.name}${if p.isWritable then " (writable)" else ""}"
      case None =>
        step match
          case PathStep.Element => "element"
          case PathStep.Key     => "key"
          case PathStep.Value   => "value"
          case PathStep.Member(n) => n
    s"$what in ${owner.show} -> ${reached.show}"

/** A canonical path resolved against the engine's models (23.3, 23.4): its steps with their logical properties, and the
  * type it reaches. `resolve(path)` caches it per canonical path; `child`, `elements`, `keys` and `values` extend it
  * without caching, for a framework that walks a model from `PropertyPath.root` (23.4, doors into paths).
  */
final class ResolvedPath[E, V] private[resolution] (
    val path: PropertyPath[E, V],
    val steps: IndexedSeq[ResolvedStep],
    resolver: PropertyResolver
):
  /** The type reached: `V` as Reflection's `Type`; the root's type for the empty path. */
  val valueType: Type = if steps.isEmpty then path.root.tpe else steps.last.reached

  /** This path extended by the logical property `p`, which must belong to the type reached (through an `Option`). */
  def child(p: LogicalProperty[?]): ResolvedPath[E, ?] = PathResolution.extend(resolver, this, PathStep.Member(p.name), Some(p))

  /** This path extended by an `Element` step: it must reach a list or set property or a collection of the closed table. */
  def elements: ResolvedPath[E, ?] = PathResolution.extend(resolver, this, PathStep.Element, None)

  /** This path extended by a `Key` step: it must reach a map property or a map of the closed table. */
  def keys: ResolvedPath[E, ?] = PathResolution.extend(resolver, this, PathStep.Key, None)

  /** This path extended by a `Value` step: it must reach a map property or a map of the closed table. */
  def values: ResolvedPath[E, ?] = PathResolution.extend(resolver, this, PathStep.Value, None)

  /** The path and the type it reaches, then one line per step. */
  def describe: String = (s"${path.render}: ${valueType.show}" +: steps.map("    " + _.describe)).mkString("\n")

  override def toString: String = s"ResolvedPath(${path.render}: ${valueType.show})"

/** The resolution of 23.3, step by step; each step resolves one model, cached by the resolver, never an object graph. */
private[resolution] object PathResolution:
  private val Core = "com/anjunar/scalaee/property/"

  private val listOrSetHolders = Set("ReadOnlyListProperty#", "ListProperty#", "ReadOnlySetProperty#", "SetProperty#").map(Core + _)
  private val mapHolders       = Set("ReadOnlyMapProperty#", "MapProperty#").map(Core + _)
  private val holders          = listOrSetHolders ++ mapHolders ++ Set(Core + "ReadOnlyProperty#", Core + "Property#")

  /** The closed table of standard collections (23.3), as the selector macro has it; a test compares the two (R-P17). */
  val collections: Set[String] = Set(
    "scala/collection/Iterable#", "scala/collection/Seq#", "scala/collection/IndexedSeq#",
    "scala/collection/immutable/Iterable#", "scala/collection/immutable/Seq#", "scala/collection/immutable/IndexedSeq#",
    "scala/collection/immutable/List#", "scala/collection/immutable/Vector#", "scala/collection/Set#",
    "scala/collection/immutable/Set#", "java/util/Collection#", "java/util/List#", "java/util/Set#", "java/util/SortedSet#"
  )
  val maps: Set[String] = Set("scala/collection/Map#", "scala/collection/immutable/Map#", "java/util/Map#")

  private val OptionClass = "scala/Option#"

  private def stripped(t: Type): Type = t match
    case Type.Annotated(u, _) => stripped(u)
    case other                => other

  private def constructor(t: Type): Option[String] = stripped(t) match
    case Type.Class(sym)                  => Some(sym.value)
    case Type.Applied(Type.Class(sym), _) => Some(sym.value)
    case _                                => None

  private def arguments(t: Type): Seq[Type] = stripped(t) match
    case Type.Applied(_, args) => args
    case _                     => Nil

  /** What a path reaches at a wildcard: its upper bound, the type the selector gives `V` (23.3). */
  private def upper(t: Type): Type = t match
    case Type.Wildcard(_, hi)       => upper(hi)
    case Type.Annotated(u, _)       => upper(u)
    case other                      => other

  /** The root of a path: a class Reflection describes, applied to as many type arguments as the class takes, as the
    * selector requires (23.3); a path built by hand (`fromSteps`) is checked here.
    */
  private def checkRoot(path: PropertyPath[?, ?]): Unit =
    val t = path.root.tpe
    def refuse(why: String): Nothing =
      throw new PathResolutionException(s"${path.render}: the root ${t.show} $why (23.3)")
    stripped(t) match
      case Type.Class(_) | Type.Applied(Type.Class(_), _) =>
        val c = constructor(t).get
        if holders(c) || c == OptionClass || collections(c) || maps(c) || c.startsWith("scala/") || c.startsWith("java/") then
          refuse("is no class the resolver looks properties up in")
        val described =
          try Reflection.of[Any](using new TypeToken[Any](t))
          catch case e: ReflectionException => throw new PathResolutionException(s"${path.render}: the root ${t.show} is not described by Reflection (${e.getMessage}) (23.3)", e)
        val given_ = arguments(t).size
        val takes  = described.typeParameters.size
        if given_ != takes then refuse(s"has $given_ type argument${if given_ == 1 then "" else "s"}, its class takes $takes")
      case _ => refuse("is no class the resolver looks properties up in")

  def resolve[E, V](resolver: PropertyResolver, path: PropertyPath[E, V]): ResolvedPath[E, V] =
    checkRoot(path)
    val out = IndexedSeq.newBuilder[ResolvedStep]
    var previous: Option[ResolvedStep] = None
    var current: Type                   = path.root.tpe
    var i                               = 0
    while i < path.steps.size do
      if path.steps(i) == null then fail(path, i, "the step is null")
      val r = step(resolver, path, i, current, previous, path.steps(i), None)
      out += r
      previous = Some(r)
      current = r.reached
      i += 1
    new ResolvedPath[E, V](path, out.result(), resolver)

  def extend[E](resolver: PropertyResolver, base: ResolvedPath[E, ?], next: PathStep, known: Option[LogicalProperty[?]]): ResolvedPath[E, ?] =
    val path = PropertyPath.fromSteps(base.path.root, base.path.steps :+ next*)
    val r    = step(resolver, path, base.steps.size, base.valueType, base.steps.lastOption, next, known)
    new ResolvedPath[E, Any](path.asInstanceOf[PropertyPath[E, Any]], base.steps :+ r, resolver)

  private def fail(path: PropertyPath[?, ?], index: Int, cause: String, thrown: Throwable = null): Nothing =
    val shown = path.steps(index) match
      case null               => "null"
      case PathStep.Member(n) => n
      case PathStep.Element   => "each"
      case PathStep.Key       => "eachKey"
      case PathStep.Value     => "eachValue"
    val rendered = if path.steps.contains(null) then s"${path.root.tpe.show} with ${path.steps.size} steps" else path.render
    throw new PathResolutionException(s"$rendered, step ${index + 1} ($shown): $cause (23.3)", thrown)

  /** Resolves step `index` of `path` in `current`, the type the steps before it reached. */
  private def step(
      resolver: PropertyResolver,
      path: PropertyPath[?, ?],
      index: Int,
      current: Type,
      previous: Option[ResolvedStep],
      s: PathStep,
      known: Option[LogicalProperty[?]]
  ): ResolvedStep =
    def holderHeld = s"${current.show} is a property held as a value, which the engine does not unwrap"
    val heldBy     = previous.flatMap(_.property)
    s match
      case PathStep.Member(name) =>
        // Option is looked through, once; the type must be a class Reflection describes
        val owner = stripped(current) match
          case Type.Applied(Type.Class(sym), Seq(inner)) if sym.value == OptionClass => stripped(inner)
          case other                                                               => other
        val model = modelOf(resolver, path, index, owner)
        val p = known match
          case Some(g) =>
            model.property(g.name) match
              case Some(own) if own eq g => own
              case Some(_) =>
                fail(path, index, s"the logical property ${g.name} given belongs to another model (a base class's, or another " +
                  s"resolver's); pass the one of ${owner.show}'s model in this resolver")
              case None =>
                fail(path, index, s"${owner.show} has no logical property ${g.name}: the one given belongs to another class's model")
          case None => model.property(name).getOrElse(fail(path, index, s"${owner.show} has no logical property $name"))
        val reached = p match
          case s: LogicalProperty.Scalar[?] => upper(s.valueType)
          case p: LogicalProperty.Plain[?]  => upper(p.valueType)
          case other                        => other.declaredType // a list, set or map property: its holder type
        ResolvedStep(s, owner, Some(p), reached)
      case PathStep.Element =>
        val fromHolder = heldBy.collect {
          case l: LogicalProperty.ListOf[?] => l.elementType
          case l: LogicalProperty.SetOf[?]  => l.elementType
        }
        val element = fromHolder.getOrElse {
          if heldBy.exists(_.isInstanceOf[LogicalProperty.MapOf[?]]) then
            fail(path, index, s"${current.show} is a map property: a path walks into it with eachKey or eachValue")
          constructor(current) match
            case Some(c) if collections(c) && arguments(current).size == 1 => arguments(current).head
            case Some(c) if holders(c) => fail(path, index, holderHeld)
            case _ =>
              fail(path, index, s"${current.show} is no list or set property and no collection of the closed table")
        }
        ResolvedStep(s, current, None, upper(element))
      case PathStep.Key | PathStep.Value =>
        val fromHolder = heldBy.collect { case m: LogicalProperty.MapOf[?] =>
          if s == PathStep.Key then m.keyType else m.valueType
        }
        val side = fromHolder.getOrElse {
          if heldBy.exists(p => p.isInstanceOf[LogicalProperty.ListOf[?]] || p.isInstanceOf[LogicalProperty.SetOf[?]]) then
            fail(path, index, s"${current.show} is a ${heldBy.get.kindName} property: a path walks into it with each")
          constructor(current) match
            case Some(c) if maps(c) && arguments(current).size == 2 =>
              if s == PathStep.Key then arguments(current)(0) else arguments(current)(1)
            case Some(c) if holders(c) => fail(path, index, holderHeld)
            case _                     => fail(path, index, s"${current.show} is no map property and no map of the closed table")
        }
        ResolvedStep(s, current, None, upper(side))

  /** The model of the class `t` names; a failure that says why `t` has no logical properties. */
  private def modelOf(resolver: PropertyResolver, path: PropertyPath[?, ?], index: Int, t: Type): PropertyModel[?] =
    t match
      case Type.Class(_) | Type.Applied(Type.Class(_), _) =>
        val c = constructor(t).get
        if holders(c) then fail(path, index, s"${t.show} is a property held as a value, which the engine does not unwrap")
        else if c.startsWith("scala/") || c.startsWith("java/") then
          fail(path, index, s"${t.show} is a standard library type, which Reflection does not describe: it has no logical properties")
        else
          try resolver.resolve(using new TypeToken[Any](t))
          catch case e: ReflectionException => fail(path, index, s"${t.show} is not described by Reflection (${e.getMessage})", e)
      case Type.Param(owner, _) =>
        val name = owner.value.split('/').last.stripSuffix("#")
        fail(path, index, s"${t.show} is a type parameter of ${name}; resolve the path for an applied type")
      case Type.Union(_)        => fail(path, index, s"${t.show} is a union: it has no logical properties")
      case Type.Intersection(_) => fail(path, index, s"${t.show} is an intersection: it has no logical properties")
      case Type.Singleton(_)    => fail(path, index, s"${t.show} is a singleton type: it has no logical properties")
      case Type.Opaque(_, _)    => fail(path, index, s"${t.show} is an opaque type, whose members Reflection does not describe")
      case Type.Member(_, _)    => fail(path, index, s"${t.show} is an abstract type member: it has no logical properties")
      case other                => fail(path, index, s"${other.show} has no logical properties")
