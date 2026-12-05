package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.{
  ListProperty,
  MapProperty,
  Property,
  ReadOnlyListProperty,
  ReadOnlyMapProperty,
  ReadOnlyProperty,
  ReadOnlySetProperty,
  SetProperty
}
import com.anjunar.scalaee.reflection.{Annotation, ArgumentTypeException, Type, Visibility, Property as MemberProperty}

/** A member of a described class as a logical property (docs/ARCHITECTURE.md 12.4): a holder of one of the core's
  * property types (`Scalar`, `ListOf`, `SetOf`, `MapOf`) or an ordinary member (`Plain`).
  *
  * Writability is static and follows the declared type (12.4): a member declared with a writable holder type is
  * writable whether it is a `val` or a `var`, and the engine never assigns the member itself, so identity, listeners
  * and bindings survive; a member declared with a read-only holder type stays read-only even if its instance is
  * writable. The instances the methods return are the target's own, thread-confined like every property.
  */
sealed trait LogicalProperty[T]:
  /** Reflection's member. */
  def member: MemberProperty[T, ?]

  def name: String = member.name

  /** The member's declared type as Reflection reports it (dealiased; seen from the descriptor's class), with the type
    * arguments of the token substituted when the model was resolved for an applied type such as `Box[Int]` (Q-P43).
    */
  def declaredType: Type

  /** The member's effective annotations (Refl. 8.7), for consumers' policies (12.5). */
  def annotations: Seq[Annotation] = member.annotations

  /** The member's `isReadable` (Refl. 7.3): Reflection could generate its getter. An unreadable member is plain. */
  def isReadable: Boolean = member.isReadable

  /** The member's visibility (Refl. ADR-027): `Public`, or `Private` and `Protected` for the members of a class that
    * derives `PrivateAccess`. Whether a consumer includes non-public members is its policy (12.3, 13.4, Q-P45).
    */
  def visibility: Visibility = member.visibility

  /** Static logical writability (12.4). */
  def isWritable: Boolean

  /** True for a `val`, `lazy val`, `var` or Java field: every read returns the same holder, so a consumer may register
    * listeners on it. False for a member read through a method (`def`, Java bean getter or record accessor), which may
    * return a new holder on every read (12.3, Q-P31). The application can replace the holder of a `var` or a non-final
    * Java field (`member.isWritable`); the engine never does, and a consumer's listeners stay on the holder they were
    * registered on (12.4 rule 2, Q-P44).
    */
  def isStable: Boolean

  /** Why the engine classified the member as it did (12.3, 12.4). */
  def reason: String

  /** `scalar`, `list`, `set`, `map` or `plain`. */
  def kindName: String

  /** The logical type(s), shown with simple names. */
  protected def typesShown: String

  /** One line: name, classification, declared type and member kind, reason. */
  def describe: String =
    val access    = if isWritable then "writable" else "read-only"
    val stability = if isStable then "stable" else "unstable"
    val shown     = if visibility == Visibility.Public then "" else s", ${visibility.toString.toLowerCase}"
    val extra     = this match
      case s: LogicalProperty.Scalar[?] if s.isWritable => s", set checks ${s.valueCheck}"
      case _                            => ""
    s"$name: $kindName $typesShown, $access, $stability$shown$extra; declared ${declaredType.show} (${member.kind}); $reason"

  override def toString: String = s"$kindName $name"

object LogicalProperty:

  /** A member whose declared type is not one of the core's property types (12.3): its value is the member's own. */
  final class Plain[T] private[resolution] (
      val member: MemberProperty[T, ?],
      val declaredType: Type,
      val isStable: Boolean,
      val reason: String
  ) extends LogicalProperty[T]:
    def valueType: Type          = declaredType
    def isWritable: Boolean      = member.isWritable
    def kindName: String         = "plain"
    protected def typesShown     = valueType.show
    def get(target: T): Any      = Recognition.read(this, target)

    /** Through the member's setter; `UnsupportedOperationException` if the member is not writable. Reflection checks the
      * target and the value; an argument of the wrong class is reported as `IllegalArgumentException` with Reflection's
      * `ArgumentTypeException` as its cause (12.4).
      */
    def set(target: T, value: Any): Unit =
      if !isWritable then throw Recognition.readOnly(this)
      try member.setAny(target, value)
      catch case e: ArgumentTypeException => throw Recognition.wrongArgument(this, e)

  /** A member holding a `ReadOnlyProperty` or a `Property` (12.3). */
  final class Scalar[T] private[resolution] (
      val member: MemberProperty[T, ?],
      val declaredType: Type,
      val isWritable: Boolean,
      val isStable: Boolean,
      val valueType: Type,
      check: ValueCheck,
      val reason: String
  ) extends LogicalProperty[T]:
    def kindName: String     = "scalar"
    protected def typesShown = valueType.show

    /** What `set` checks a value against: `Int`, `Integer`, `String`, a holder type, a described class, or `unchecked`
      * (12.4).
      */
    def valueCheck: String = check.label

    /** The target's own property; `IllegalStateException` if the member holds `null`. */
    def instance(target: T): ReadOnlyProperty[Any] = Recognition.holder(this, target).asInstanceOf[ReadOnlyProperty[Any]]

    /** The target's own property as a writable one; `Some` only if the logical property is writable. A consumer that
      * writes through it bypasses the check of `set` (12.4).
      */
    def writable(target: T): Option[Property[Any]] =
      if isWritable then Some(instance(target).asInstanceOf[Property[Any]]) else None

    def get(target: T): Any = instance(target).get

    /** Checks `value` against the value type where the platform can (primitive types and their boxes, `String`, the
      * core's holder types, described classes) and throws `IllegalArgumentException` for a value of another class, or
      * for a target of the wrong class, then writes the target's property. A read-only logical property throws
      * `UnsupportedOperationException`; a bound property throws the core's `BoundPropertyException` (9.1).
      */
    def set(target: T, value: Any): Unit =
      if !isWritable then throw Recognition.readOnly(this)
      if !check.accepts(value) then
        throw new IllegalArgumentException(s"$name: the value is not of the class ${check.label} (12.4)")
      val holder =
        try instance(target)
        catch case e: ArgumentTypeException => throw Recognition.wrongArgument(this, e)
      holder.asInstanceOf[Property[Any]].set(value)

    /** Dynamic state (12.4): true if the logical property is writable and its instance is bound, so it refuses writes. */
    def isBound(target: T): Boolean = isWritable && instance(target).asInstanceOf[Property[Any]].isBound

  /** A member holding a `ReadOnlyListProperty` or a `ListProperty` (12.3). */
  final class ListOf[T] private[resolution] (
      val member: MemberProperty[T, ?],
      val declaredType: Type,
      val isWritable: Boolean,
      val isStable: Boolean,
      val elementType: Type,
      val reason: String
  ) extends LogicalProperty[T]:
    def kindName: String     = "list"
    protected def typesShown = s"of ${elementType.show}"

    def instance(target: T): ReadOnlyListProperty[Any] =
      Recognition.holder(this, target).asInstanceOf[ReadOnlyListProperty[Any]]

    def writable(target: T): Option[ListProperty[Any]] =
      if isWritable then Some(instance(target).asInstanceOf[ListProperty[Any]]) else None

  /** A member holding a `ReadOnlySetProperty` or a `SetProperty` (12.3). */
  final class SetOf[T] private[resolution] (
      val member: MemberProperty[T, ?],
      val declaredType: Type,
      val isWritable: Boolean,
      val isStable: Boolean,
      val elementType: Type,
      val reason: String
  ) extends LogicalProperty[T]:
    def kindName: String     = "set"
    protected def typesShown = s"of ${elementType.show}"

    def instance(target: T): ReadOnlySetProperty[Any] =
      Recognition.holder(this, target).asInstanceOf[ReadOnlySetProperty[Any]]

    def writable(target: T): Option[SetProperty[Any]] =
      if isWritable then Some(instance(target).asInstanceOf[SetProperty[Any]]) else None

  /** A member holding a `ReadOnlyMapProperty` or a `MapProperty` (12.3). */
  final class MapOf[T] private[resolution] (
      val member: MemberProperty[T, ?],
      val declaredType: Type,
      val isWritable: Boolean,
      val isStable: Boolean,
      val keyType: Type,
      val valueType: Type,
      val reason: String
  ) extends LogicalProperty[T]:
    def kindName: String     = "map"
    protected def typesShown = s"${keyType.show} -> ${valueType.show}"

    def instance(target: T): ReadOnlyMapProperty[Any, Any] =
      Recognition.holder(this, target).asInstanceOf[ReadOnlyMapProperty[Any, Any]]

    def writable(target: T): Option[MapProperty[Any, Any]] =
      if isWritable then Some(instance(target).asInstanceOf[MapProperty[Any, Any]]) else None
