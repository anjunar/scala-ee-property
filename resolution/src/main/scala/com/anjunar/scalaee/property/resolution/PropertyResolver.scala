package com.anjunar.scalaee.property.resolution

import java.util.concurrent.ConcurrentHashMap

import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection, Type, TypeToken}

/** Resolves and caches the logical models of described classes (docs/ARCHITECTURE.md 12.4). The engine recognises the
  * core's eight property types by the type constructor of a member's declared type (12.3) and reports everything else
  * as plain; policy (names, inclusion, null handling, reconciliation keys) is the consumers' (12.1).
  *
  * A model is immutable and holds metadata only, never application objects; the cache is bounded by the number of
  * described classes and the applied types they are resolved for. A resolver may be shared between threads, as
  * Reflection's registry may (Refl. 9.7); the property instances a model hands out are thread-confined like every
  * property (section 16).
  */
final class PropertyResolver:
  private val cache = new ConcurrentHashMap[Type, PropertyModel[?]]()
  private val paths = new ConcurrentHashMap[PropertyPath[?, ?], ResolvedPath[?, ?]]()

  /** The canonical path `path` resolved step by step (23.3): the same instance for every later call with an equal path,
    * wherever it was written. The cache grows with the distinct paths resolved (23.3, caching); a failed resolution
    * throws `PathResolutionException` and is not cached.
    */
  def resolve[E, V](path: PropertyPath[E, V]): ResolvedPath[E, V] =
    val cached = paths.get(path)
    if cached != null then cached.asInstanceOf[ResolvedPath[E, V]]
    else
      val resolved = PathResolution.resolve(this, path)
      val prior    = paths.putIfAbsent(path, resolved)
      if prior != null then prior.asInstanceOf[ResolvedPath[E, V]] else resolved

  /** The model of `descriptor`'s class, with its own type parameters (12.3, generic classes); the same instance for
    * every later call with that class.
    */
  def resolve[T](descriptor: ClassDescriptor[T]): PropertyModel[T] = model(descriptor, Nil)

  /** The model of `T`: for an applied type such as `Box[Int]`, every member type with the class's type parameters
    * replaced by `T`'s type arguments, so that `value: Property[T]` is a scalar `Int` checked as one (Q-P43).
    * `UnknownTypeException` (Reflection's) if `T`'s class is not described.
    */
  def resolve[T](using token: TypeToken[T]): PropertyModel[T] = model(Reflection.of[T], token.tpe.typeArguments)

  private def model[T](descriptor: ClassDescriptor[T], arguments: Seq[Type]): PropertyModel[T] =
    val own    = Type.Class(descriptor.id)
    val key    = if arguments.isEmpty then own else Type.Applied(own, arguments)
    val cached = cache.get(key)
    if cached != null then cached.asInstanceOf[PropertyModel[T]]
    else
      // Resolution is a pure function of the descriptor and the arguments: two threads may both build a model, one of
      // them is kept.
      val properties = descriptor.properties.map(m => Recognition.classify[T](m, m.tpe.substitute(descriptor.id, arguments)))
      val model      = new PropertyModel[T](descriptor, arguments, properties)
      val prior      = cache.putIfAbsent(key, model)
      if prior != null then prior.asInstanceOf[PropertyModel[T]] else model

/** The logical properties of one described class, in the order of Reflection's `properties` (12.4). `typeArguments`
  * are those the model was resolved for (`Box[Int]`: `Int`); empty for a class's own model (Q-P43).
  */
final class PropertyModel[T] private[resolution] (
    val descriptor: ClassDescriptor[T],
    val typeArguments: Seq[Type],
    val properties: Seq[LogicalProperty[T]]
):
  private val byName: Map[String, LogicalProperty[T]] = properties.iterator.map(p => p.name -> p).toMap

  def property(name: String): Option[LogicalProperty[T]] = byName.get(name)

  /** A header line, then one line per member: its classification and the reason for it (12.4, phase 3 criterion 2). */
  def describe: String =
    val counts  = properties.groupMapReduce(_.kindName)(_ => 1)(_ + _)
    val summary = Seq("scalar", "list", "set", "map", "plain").flatMap(k => counts.get(k).map(n => s"$n $k")).mkString(", ")
    val header  = s"$typeName: ${properties.size} ${if properties.size == 1 then "member" else "members"}${if summary.isEmpty then "" else s" ($summary)"}"
    (header +: properties.map("  " + _.describe)).mkString("\n")

  private def typeName: String =
    descriptor.fullName + (if typeArguments.isEmpty then "" else typeArguments.map(_.show).mkString("[", ", ", "]"))

  override def toString: String = s"PropertyModel($typeName)"
