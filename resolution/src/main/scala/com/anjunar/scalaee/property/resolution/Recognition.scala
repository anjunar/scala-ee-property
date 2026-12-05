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
import com.anjunar.scalaee.reflection.{ArgumentTypeException, PropertyKind, Reflection, SymbolId, Type, Property as MemberProperty}

/** What `Scalar.set` checks a value against (12.4): the run-time class of a primitive type or its Java box, `String`, one
  * of the core's holder types, or a described class. `null` passes where the type admits it (6.5). The checks are the
  * platform's own: on Scala.js every number is one JavaScript number, so a number passes the check of every numeric type
  * but `Long` whose range holds it there (`2.0` for an `Int`), and fails it on the JVM, where it would fail when the
  * property is read.
  */
private[resolution] final class ValueCheck(val label: String, admitsNull: Boolean, test: Any => Boolean):
  def accepts(value: Any): Boolean = if value == null then admitsNull else test(value)

/** The recognition table of 12.3 and the classification of a member into a logical property. */
private[resolution] object Recognition:

  private enum Shape:
    case Scalar, ListOf, SetOf, MapOf

  private final case class Holder(shape: Shape, writable: Boolean, arity: Int)

  private val Core = "com/anjunar/scalaee/property/"

  /** The closed table of 12.3: the core's hierarchy is closed (ADR-P02), so no other class can be a property. */
  private val table: Map[String, Holder] = Map(
    s"${Core}ReadOnlyProperty#"     -> Holder(Shape.Scalar, false, 1),
    s"${Core}Property#"             -> Holder(Shape.Scalar, true, 1),
    s"${Core}ReadOnlyListProperty#" -> Holder(Shape.ListOf, false, 1),
    s"${Core}ListProperty#"         -> Holder(Shape.ListOf, true, 1),
    s"${Core}ReadOnlySetProperty#"  -> Holder(Shape.SetOf, false, 1),
    s"${Core}SetProperty#"          -> Holder(Shape.SetOf, true, 1),
    s"${Core}ReadOnlyMapProperty#"  -> Holder(Shape.MapOf, false, 2),
    s"${Core}MapProperty#"          -> Holder(Shape.MapOf, true, 2)
  )

  private val observable = s"${Core}Observable#"

  /** A type annotation does not change what the type is: `Property[Int] @unchecked` is a `Property[Int]` (12.3). The
    * published Reflection reports annotated types as `Unsupported`; `Annotated` comes with its phase 4 (Refl. 6.3).
    */
  private def stripped(t: Type): Type = t match
    case Type.Annotated(u, _) => stripped(u)
    case other                => other

  private def holderOf(t: Type): Option[(Holder, Seq[Type])] = t match
    case Type.Applied(Type.Class(sym), args) =>
      table.get(sym.value).filter(_.arity == args.length).map(_ -> args)
    case _ => None

  /** True if a core property type occurs anywhere inside `t`. */
  private def mentionsHolder(t: Type): Boolean = t match
    case Type.Class(sym)            => table.contains(sym.value)
    case Type.Applied(c, args)      => mentionsHolder(c) || args.exists(mentionsHolder)
    case Type.Wildcard(lo, hi)      => mentionsHolder(lo) || mentionsHolder(hi)
    case Type.Union(ms)             => ms.exists(mentionsHolder)
    case Type.Intersection(ms)      => ms.exists(mentionsHolder)
    case Type.Opaque(_, args)       => args.exists(mentionsHolder)
    case Type.Member(prefix, _)     => mentionsHolder(prefix)
    case Type.Lambda(_, body)       => mentionsHolder(body)
    case Type.ByName(u)             => mentionsHolder(u)
    case Type.Repeated(e)           => mentionsHolder(e)
    case Type.Annotated(u, _)       => mentionsHolder(u)
    case _                          => false

  /** `val`, `lazy val`, `var` and Java fields are read as fields: the same holder on every read, until the application
    * assigns a `var` or a non-final field, which the engine never does (12.3, Q-P44).
    */
  private def stable(kind: PropertyKind): Boolean = kind match
    case PropertyKind.Val | PropertyKind.Var | PropertyKind.LazyVal | PropertyKind.JavaField => true
    case _                                                                                    => false

  private def unstableNote(kind: PropertyKind): String = kind match
    case PropertyKind.Def => "; unstable: a def may return a new holder on every read, register no listener on it (12.3, Q-P31)"
    case _                => "; unstable: read through a method that may return a new holder on every read (12.3)"

  private val replaceableNote =
    "; replaceable: the application may assign the member another holder, which listeners registered on this one do " +
      "not follow; the engine never assigns it (12.4 rule 2, Q-P44)"

  /** Classifies `member`, whose declared type as seen from the model's class is `declared` (Reflection's `tpe`, with the
    * type arguments of an applied token substituted, Q-P43).
    */
  def classify[T](member: MemberProperty[T, ?], declared: Type): LogicalProperty[T] =
    val kind     = member.kind
    val isStable = stable(kind)
    val tpe      = stripped(declared)
    if !member.isReadable then
      // Reflection could not generate a getter (Refl. R112: a context function type, an erased member, ...): the
      // instance cannot be obtained, so the member is never classified as a holder (12.4, readability).
      return new LogicalProperty.Plain[T](member, declared, isStable,
        "not readable: Reflection generated no getter; never classified as a holder (12.4)")
    holderOf(tpe) match
      case Some((h, args)) =>
        // A wildcard argument admits no write: `Property[?]`'s `set` takes a captured type (Q-P42). A Java raw type
        // arrives as the same wildcard.
        val wildcard = args.exists(a => stripped(a).isInstanceOf[Type.Wildcard])
        val writable = h.writable && !wildcard
        val base =
          if wildcard && h.writable then
            "a writable holder type with a wildcard argument: the declared type admits no write, so read-only (12.4 rule 3, Q-P42)"
          else if h.writable then "a writable holder type: writes go through the holder (12.4 rule 1)"
          else "a read-only holder type: writability follows the declared type, never the instance's class (12.4 rule 3)"
        val reason =
          if !isStable then base + unstableNote(kind)
          else if member.isWritable then base + replaceableNote
          else base
        h.shape match
          case Shape.Scalar =>
            new LogicalProperty.Scalar[T](member, declared, writable, isStable, args(0), valueCheck(args(0)), reason)
          case Shape.ListOf => new LogicalProperty.ListOf[T](member, declared, writable, isStable, args(0), reason)
          case Shape.SetOf  => new LogicalProperty.SetOf[T](member, declared, writable, isStable, args(0), reason)
          case Shape.MapOf  => new LogicalProperty.MapOf[T](member, declared, writable, isStable, args(0), args(1), reason)
      case None =>
        val reason = tpe match
          case Type.Unsupported(_)           => "a type Reflection does not model: plain, never guessed (12.3, [U])"
          case Type.Opaque(_, _)             => "an opaque type: the engine does not look through it (12.3)"
          case Type.Singleton(_)             =>
            "a singleton type: its value is the object the path names, classified where it is declared; plain (12.3)"
          case Type.Class(sym) if sym.value == observable =>
            "the core's Observable: a supertype without a value; plain (12.3)"
          case t if mentionsHolder(t)        =>
            "the declared type contains a property type but is none: plain, never guessed (12.3, [U])"
          case _                             => "not a property type: the member's own value and writability (12.3)"
        new LogicalProperty.Plain[T](member, declared, isStable, reason)

  // ---- value checks (12.4) ------------------------------------------------------------------------------------------

  private val primitives: Map[String, ValueCheck] = Map(
    "scala/Int#"     -> new ValueCheck("Int", false, _.isInstanceOf[Int]),
    "scala/Long#"    -> new ValueCheck("Long", false, _.isInstanceOf[Long]),
    "scala/Short#"   -> new ValueCheck("Short", false, _.isInstanceOf[Short]),
    "scala/Byte#"    -> new ValueCheck("Byte", false, _.isInstanceOf[Byte]),
    "scala/Char#"    -> new ValueCheck("Char", false, _.isInstanceOf[Char]),
    "scala/Boolean#" -> new ValueCheck("Boolean", false, _.isInstanceOf[Boolean]),
    "scala/Double#"  -> new ValueCheck("Double", false, _.isInstanceOf[Double]),
    "scala/Float#"   -> new ValueCheck("Float", false, _.isInstanceOf[Float])
  )

  /** The Java boxes: the type of every numeric holder declared in Java (`Property<Integer>`); `null` passes. */
  private val boxes: Map[String, ValueCheck] = Map(
    "java/lang/Integer#"   -> new ValueCheck("Integer", true, _.isInstanceOf[Int]),
    "java/lang/Long#"      -> new ValueCheck("Long", true, _.isInstanceOf[Long]),
    "java/lang/Short#"     -> new ValueCheck("Short", true, _.isInstanceOf[Short]),
    "java/lang/Byte#"      -> new ValueCheck("Byte", true, _.isInstanceOf[Byte]),
    "java/lang/Character#" -> new ValueCheck("Character", true, _.isInstanceOf[Char]),
    "java/lang/Boolean#"   -> new ValueCheck("Boolean", true, _.isInstanceOf[Boolean]),
    "java/lang/Double#"    -> new ValueCheck("Double", true, _.isInstanceOf[Double]),
    "java/lang/Float#"     -> new ValueCheck("Float", true, _.isInstanceOf[Float])
  )

  /** A holder as a value (`Property[Property[Int]]`, 12.3): checked by the core's class, its argument unchecked. */
  private val holders: Map[String, ValueCheck] = Map(
    s"${Core}ReadOnlyProperty#"     -> new ValueCheck("ReadOnlyProperty", true, _.isInstanceOf[ReadOnlyProperty[?]]),
    s"${Core}Property#"             -> new ValueCheck("Property", true, _.isInstanceOf[Property[?]]),
    s"${Core}ReadOnlyListProperty#" -> new ValueCheck("ReadOnlyListProperty", true, _.isInstanceOf[ReadOnlyListProperty[?]]),
    s"${Core}ListProperty#"         -> new ValueCheck("ListProperty", true, _.isInstanceOf[ListProperty[?]]),
    s"${Core}ReadOnlySetProperty#"  -> new ValueCheck("ReadOnlySetProperty", true, _.isInstanceOf[ReadOnlySetProperty[?]]),
    s"${Core}SetProperty#"          -> new ValueCheck("SetProperty", true, _.isInstanceOf[SetProperty[?]]),
    s"${Core}ReadOnlyMapProperty#"  -> new ValueCheck("ReadOnlyMapProperty", true, _.isInstanceOf[ReadOnlyMapProperty[?, ?]]),
    s"${Core}MapProperty#"          -> new ValueCheck("MapProperty", true, _.isInstanceOf[MapProperty[?, ?]])
  )

  private val string = new ValueCheck("String", true, _.isInstanceOf[String])

  private val unchecked = new ValueCheck("unchecked", true, _ => true)

  /** The check for a value type: primitive types and their Java boxes, `String`, the core's holder types and described
    * classes (by their erasure); nothing else.
    */
  private def valueCheck(t: Type): ValueCheck = stripped(t) match
    case Type.Class(sym) => classCheck(sym)
    case Type.Applied(Type.Class(sym), _) => holders.getOrElse(sym.value, described(sym))
    case _ => unchecked

  private def classCheck(sym: SymbolId): ValueCheck =
    val s = sym.value
    if s == "java/lang/String#" || s == "scala/Predef.String#" then string
    else primitives.get(s).orElse(boxes.get(s)).orElse(holders.get(s)).getOrElse(described(sym))

  /** A described class, by the descriptor's `isInstance`; a value class admits no `null` (Refl. 10.3). */
  private def described(sym: SymbolId): ValueCheck =
    Reflection.registry.bySymbol(sym) match
      case Some(d) => new ValueCheck(d.name, !d.modifiers.isValueClass, v => d.isInstance(v))
      case None    => unchecked

  // ---- instance access ----------------------------------------------------------------------------------------------

  /** The target's holder; `IllegalStateException` if the member holds `null` (a holder read during construction). */
  def holder(p: LogicalProperty[?], target: Any): AnyRef =
    val h = read(p, target)
    if h == null then throw new IllegalStateException(s"${p.name} holds null instead of a property (12.4)")
    h.asInstanceOf[AnyRef]

  def read(p: LogicalProperty[?], target: Any): Any = p.member.asInstanceOf[MemberProperty[Any, Any]].get(target)

  def readOnly(p: LogicalProperty[?]): UnsupportedOperationException =
    new UnsupportedOperationException(s"${p.name} is read-only (12.4)")

  /** `set` reports an argument of the wrong class, the target or the value, as `IllegalArgumentException` (12.4). */
  def wrongArgument(p: LogicalProperty[?], cause: ArgumentTypeException): IllegalArgumentException =
    new IllegalArgumentException(s"${p.name}: ${cause.getMessage} (12.4)", cause)
