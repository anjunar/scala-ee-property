// Spike E-P52: resolving a canonical path step by step through the real PropertyResolver (12.4), whose models
// are cached per described class and applied type (Q-P43). The resolved path is cached per canonical path.
package pathspike

import java.util.concurrent.ConcurrentHashMap

import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ReflectionException, Type, TypeToken}

final class PathResolutionException(message: String) extends RuntimeException(message)

/** One resolved step: where it was resolved, the logical property (for a property step) and the logical type reached. */
final case class ResolvedStep(step: PathStep, owner: Type, property: Option[LogicalProperty[?]], reached: Type):
  def describe: String =
    val what = property.fold(step.toString.toLowerCase)(p => s"${p.kindName} ${p.name}${if p.isWritable then " (writable)" else ""}")
    s"$what in ${owner.show} -> ${reached.show}"

final class ResolvedPath[E, V](val path: PropertyPath[E, V], val steps: Vector[ResolvedStep]):
  def valueType: Type = steps.lastOption.fold(path.root.tpe)(_.reached)
  def describe: String = s"${path.render}: ${valueType.show}\n" + steps.map("    " + _.describe).mkString("\n")

final class PathResolver(val resolver: PropertyResolver):
  private val cache = new ConcurrentHashMap[PropertyPath[?, ?], ResolvedPath[?, ?]]()

  def resolve[E, V](path: PropertyPath[E, V]): ResolvedPath[E, V] =
    val cached = cache.get(path)
    if cached != null then cached.asInstanceOf[ResolvedPath[E, V]]
    else
      val resolved = compute(path)
      val prior    = cache.putIfAbsent(path, resolved)
      if prior != null then prior.asInstanceOf[ResolvedPath[E, V]] else resolved

  private val Core = "com/anjunar/scalaee/property/"

  /** Element steps: the core's list and set holders and, for plain members, a closed table of standard collections. */
  private val elementOf = Set(
    s"${Core}ReadOnlyListProperty#", s"${Core}ListProperty#", s"${Core}ReadOnlySetProperty#", s"${Core}SetProperty#",
    "scala/collection/immutable/List#", "scala/collection/immutable/Seq#", "scala/collection/immutable/Vector#",
    "scala/collection/immutable/Set#", "scala/collection/immutable/IndexedSeq#", "scala/collection/Seq#",
    "scala/collection/Iterable#", "scala/collection/immutable/Iterable#", "scala/collection/Set#",
    "java/util/List#", "java/util/Set#", "java/util/Collection#", "java/util/SortedSet#"
  )

  private val mapOf = Set(s"${Core}ReadOnlyMapProperty#", s"${Core}MapProperty#", "scala/collection/immutable/Map#",
    "scala/collection/Map#", "java/util/Map#")

  private def fail(path: PropertyPath[?, ?], index: Int, message: String): Nothing =
    throw PathResolutionException(s"${path.render}, step ${index + 1}: $message")

  /** `Option[T]` is looked through, like a holder's value (23.3). */
  private def unwrap(t: Type): Type = t match
    case Type.Applied(Type.Class(sym), Seq(arg)) if sym.value == "scala/Option#" => unwrap(arg)
    case other                                                                => other

  private def modelOf(path: PropertyPath[?, ?], index: Int, t: Type): PropertyModel[?] = t match
    case Type.Class(_) | Type.Applied(Type.Class(_), _) =>
      try resolver.resolve(using new TypeToken[Any](t))
      catch case e: ReflectionException => fail(path, index, s"${t.show} is not described by Reflection (${e.getMessage})")
    case Type.Param(owner, i) =>
      fail(path, index, s"${t.show} is a type parameter of ${owner.value}; resolve the path for an applied type")
    case other => fail(path, index, s"${other.show} has no logical properties")

  private def compute[E, V](path: PropertyPath[E, V]): ResolvedPath[E, V] =
    var current: Type = path.root.tpe
    val out           = Vector.newBuilder[ResolvedStep]
    for (step, i) <- path.steps.zipWithIndex do
      step match
        case PathStep.Property(name) =>
          val owner = unwrap(current)
          val model = modelOf(path, i, owner)
          val p     = model.property(name).getOrElse(fail(path, i, s"${owner.show} has no logical property $name"))
          val next = p match
            case s: LogicalProperty.Scalar[?] => s.valueType
            case p: LogicalProperty.Plain[?]  => p.valueType
            case other                        => other.declaredType // a list, set or map holder: the collection itself
          out += ResolvedStep(step, owner, Some(p), next)
          current = next
        case PathStep.Element =>
          val next = unwrap(current) match
            case Type.Applied(Type.Class(sym), Seq(e)) if elementOf(sym.value) => e
            case other => fail(path, i, s"${other.show} is no list, set or collection the path layer knows")
          out += ResolvedStep(step, current, None, next)
          current = next
        case PathStep.Key | PathStep.Value =>
          val next = unwrap(current) match
            case Type.Applied(Type.Class(sym), Seq(k, v)) if mapOf(sym.value) => if step == PathStep.Key then k else v
            case other => fail(path, i, s"${other.show} is no map the path layer knows")
          out += ResolvedStep(step, current, None, next)
          current = next
    new ResolvedPath[E, V](path, out.result())
