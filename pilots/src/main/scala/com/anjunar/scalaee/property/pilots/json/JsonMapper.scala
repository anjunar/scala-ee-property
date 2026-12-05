package com.anjunar.scalaee.property.pilots.json

import scala.collection.mutable.ArrayBuffer

import com.anjunar.scalaee.property.Property
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassDescriptor, EnumDescriptor, Reflection, SymbolId, Type, TypeToken, Visibility}

/** The mapper's policy (13.4): every case is the mapper's decision. `strict` turns the ignored cases (a read-only or a
  * bound property, an unknown key, `null` for a collection) into errors.
  */
final case class Policy(strict: Boolean = false)

/** What a merge did: the errors of phase 1 (then nothing was written), the notes about ignored input, and the number of
  * write actions phase 2 ran (each one a `set`, `setAll` or `clear`; equal values among them changed nothing).
  */
final case class MergeResult(errors: Vector[String], notes: Vector[String], actions: Int):
  def ok: Boolean = errors.isEmpty

/** The JSON pilot (phase 4 (a); sections 13.2 to 13.6): a mapper on the resolution engine. It serialises the logical
  * values of described objects, and merges JSON into existing objects in two phases: phase 1 walks the JSON against the
  * logical properties, decodes every value by its logical type, matches nested objects and list elements to existing
  * ones by their `id`, checks writability and binding, and records write actions; phase 2 runs them in one
  * `Property.batch`, only if phase 1 found no error. It never replaces a holder, never unbinds, and depends on nothing
  * but the core's public API, the engine and Reflection.
  */
final class JsonMapper(resolver: PropertyResolver, policy: Policy = Policy()):

  // ---- logical value types --------------------------------------------------------------------------------------

  private enum Kind:
    case Str, IntK, LongK, Bool
    case Opt(inner: Kind)
    case EnumK(d: EnumDescriptor[Any])
    case Obj(d: ClassDescriptor[Any])
    case Unsupported(shown: String)

  private def kindOf(t: Type): Kind = t match
    case Type.Annotated(u, _) => kindOf(u)
    case Type.Class(sym)      =>
      sym.value match
        case "java/lang/String#" | "scala/Predef.String#" => Kind.Str
        case "scala/Int#"                                  => Kind.IntK
        case "scala/Long#"                                 => Kind.LongK
        case "scala/Boolean#"                              => Kind.Bool
        case _                                             => described(sym, t)
    case Type.Applied(Type.Class(sym), Seq(arg)) if sym.value == "scala/Option#" => Kind.Opt(kindOf(arg))
    case _                                                                     => Kind.Unsupported(t.show)

  private def described(sym: SymbolId, t: Type): Kind = Reflection.registry.bySymbol(sym) match
    case Some(e: EnumDescriptor[?]) => Kind.EnumK(e.asInstanceOf[EnumDescriptor[Any]])
    case Some(d)                    => Kind.Obj(d.asInstanceOf[ClassDescriptor[Any]])
    case None                       => Kind.Unsupported(t.show)

  private def model(d: ClassDescriptor[Any]): PropertyModel[Any] = resolver.resolve(d)

  /** Non-public members (only a class that derives `PrivateAccess` has them) are not part of the document (13.4, Q-P45). */
  private def mapped(p: LogicalProperty[Any]): Boolean = p.visibility == Visibility.Public

  // ---- serialisation (13.2) -------------------------------------------------------------------------------------

  /** The logical values of `value`'s properties, in Reflection's order; plain members are not mapped (the pilot's
    * policy). A read-only property, such as a computed one, is written like any other.
    */
  def write[T](value: T)(using token: TypeToken[T]): Json = writeObject(value, Reflection.of[T].asInstanceOf[ClassDescriptor[Any]])

  private def writeObject(value: Any, d: ClassDescriptor[Any]): Json =
    val fields = Vector.newBuilder[(String, Json)]
    for p <- model(d).properties if mapped(p) do
      p match
        case s: LogicalProperty.Scalar[Any] => fields += s.name -> encode(s.get(value), kindOf(s.valueType))
        case l: LogicalProperty.ListOf[Any] =>
          val k = kindOf(l.elementType)
          fields += l.name -> Json.Arr(l.instance(value).iterator.map(encode(_, k)).toVector)
        case s: LogicalProperty.SetOf[Any] =>
          val k = kindOf(s.elementType)
          fields += s.name -> Json.Arr(s.instance(value).iterator.map(encode(_, k)).toVector)
        case m: LogicalProperty.MapOf[Any] =>
          val k = kindOf(m.valueType)
          fields += m.name -> Json.Obj(m.instance(value).iterator.map((key, v) => String.valueOf(key) -> encode(v, k)).toVector)
        case _: LogicalProperty.Plain[Any] => ()
    Json.Obj(fields.result())

  private def encode(v: Any, k: Kind): Json =
    if v == null then Json.Null
    else
      k match
        case Kind.Str | Kind.Unsupported(_) => Json.Str(String.valueOf(v))
        case Kind.IntK | Kind.LongK         => Json.Num(String.valueOf(v))
        case Kind.Bool                      => Json.Bool(v.asInstanceOf[Boolean])
        case Kind.Opt(inner)                => v.asInstanceOf[Option[Any]].fold(Json.Null)(encode(_, inner))
        case Kind.EnumK(_)                  => Json.Str(String.valueOf(v))
        case Kind.Obj(d)                    => writeObject(v, d)

  // ---- deserialisation into existing objects (13.3 to 13.6) -----------------------------------------------------

  /** What phase 1 collects. */
  private final class Plan:
    val errors  = ArrayBuffer.empty[String]
    val notes   = ArrayBuffer.empty[String]
    val actions = ArrayBuffer.empty[() => Unit]
    def error(path: String, message: String): Unit = errors += s"$path: $message"
    /** A case the policy ignores, or an error in strict mode (13.4). */
    def ignore(path: String, message: String): Unit =
      if policy.strict then error(path, message) else notes += s"$path: ignored, $message"

  /** Merges `json` into `target` (13.3). Phase 2 runs only without errors; a listener's exception surfaces when its
    * batch ends, after every write was made and delivered (11.5): the merge needs no rollback.
    */
  def merge[T](target: T, json: Json)(using token: TypeToken[T]): MergeResult =
    val plan = new Plan
    json match
      case o: Json.Obj => mergeObject(target, Reflection.of[T].asInstanceOf[ClassDescriptor[Any]], o, "$", plan)
      case other       => plan.error("$", s"expected an object, found ${other.kind}")
    if plan.errors.isEmpty then
      Property.batch {
        for a <- plan.actions do a()
      }
    MergeResult(plan.errors.toVector, plan.notes.toVector, if plan.errors.isEmpty then plan.actions.size else 0)

  private def mergeObject(target: Any, d: ClassDescriptor[Any], json: Json.Obj, path: String, plan: Plan): Unit =
    val m = model(d)
    for (key, value) <- json.fields do
      val at = s"$path.$key"
      m.property(key).filter(mapped) match
        case None                                  => plan.ignore(at, "no such property")
        case Some(p: LogicalProperty.Scalar[Any])  => scalar(target, p, value, at, plan)
        case Some(p: LogicalProperty.ListOf[Any])  => list(target, p, value, at, plan)
        case Some(p: LogicalProperty.SetOf[Any])   => set(target, p, value, at, plan)
        case Some(p: LogicalProperty.MapOf[Any])   => map(target, p, value, at, plan)
        case Some(_: LogicalProperty.Plain[Any])   => plan.ignore(at, "a plain member, not a property")

  private def scalar(target: Any, p: LogicalProperty.Scalar[Any], value: Json, at: String, plan: Plan): Unit =
    if !p.isWritable then plan.ignore(at, "read-only")
    else if p.isBound(target) then plan.ignore(at, "bound to another property; never unbound")
    else
      kindOf(p.valueType) match
        case Kind.Obj(d) =>
          value match
            case o: Json.Obj =>
              val current = p.get(target)
              if current != null && sameObject(current, d, o) then
                mergeObject(current, d, o, at, plan) // 13.6 merge: the holder keeps its object and reports nothing
              else
                val fresh = create(d, o, at, plan)  // 13.6 replace: the holder reports (old, new)
                if fresh != null then plan.actions += (() => p.set(target, fresh))
            case Json.Null => plan.error(at, s"null for ${d.name}, which is not optional")
            case other     => plan.error(at, s"expected an object, found ${other.kind}")
        case k =>
          decode(k, value, at, plan).foreach(v => plan.actions += (() => p.set(target, v)))

  private def list(target: Any, p: LogicalProperty.ListOf[Any], value: Json, at: String, plan: Plan): Unit =
    if !p.isWritable then plan.ignore(at, "read-only")
    else
      value match
        case Json.Null      => clear(at, plan)(p.writable(target).get.clear())
        case Json.Arr(es)   =>
          kindOf(p.elementType) match
            case Kind.Obj(d) =>
              // 13.5: match each element by its id, merge matched ones in place, create the others, then setAll once.
              val existing = p.instance(target).snapshot
              val used     = new Array[Boolean](existing.length)
              val sequence = Vector.newBuilder[Any]
              for (e, i) <- es.zipWithIndex do
                val ep = s"$at[$i]"
                e match
                  case o: Json.Obj =>
                    val j = existing.indices.find(j => !used(j) && sameObject(existing(j), d, o))
                    j match
                      case Some(j) =>
                        used(j) = true
                        mergeObject(existing(j), d, o, ep, plan)
                        sequence += existing(j)
                      case None =>
                        val fresh = create(d, o, ep, plan)
                        if fresh != null then sequence += fresh
                  case other => plan.error(ep, s"expected an object, found ${other.kind}")
              val result = sequence.result()
              plan.actions += (() => p.writable(target).get.setAll(result))
            case k =>
              val decoded = elements(k, es, at, plan)
              plan.actions += (() => p.writable(target).get.setAll(decoded))
        case other => plan.error(at, s"expected an array, found ${other.kind}")

  private def set(target: Any, p: LogicalProperty.SetOf[Any], value: Json, at: String, plan: Plan): Unit =
    if !p.isWritable then plan.ignore(at, "read-only")
    else
      value match
        case Json.Null    => clear(at, plan)(p.writable(target).get.clear())
        case Json.Arr(es) =>
          val decoded = elements(kindOf(p.elementType), es, at, plan)
          plan.actions += (() => p.writable(target).get.setAll(decoded))
        case other => plan.error(at, s"expected an array, found ${other.kind}")

  private def map(target: Any, p: LogicalProperty.MapOf[Any], value: Json, at: String, plan: Plan): Unit =
    if !p.isWritable then plan.ignore(at, "read-only")
    else if kindOf(p.keyType) != Kind.Str then plan.error(at, s"keys of ${p.keyType.show} cannot be JSON keys")
    else
      value match
        case Json.Null      => clear(at, plan)(p.writable(target).get.clear())
        case Json.Obj(fs)   =>
          val k       = kindOf(p.valueType)
          val entries = fs.flatMap((key, v) => decode(k, v, s"$at.$key", plan).map(key -> _))
          plan.actions += (() => p.writable(target).get.setAll(entries))
        case other => plan.error(at, s"expected an object, found ${other.kind}")

  /** `null` for a collection clears it (the recommended default of 13.4), or is an error in strict mode. */
  private def clear(at: String, plan: Plan)(action: => Unit): Unit =
    if policy.strict then plan.error(at, "null for a collection")
    else
      plan.notes += s"$at: null clears the collection"
      plan.actions += (() => action)

  private def elements(k: Kind, es: Vector[Json], at: String, plan: Plan): Vector[Any] =
    es.zipWithIndex.flatMap((e, i) => decode(k, e, s"$at[$i]", plan))

  /** Decodes a scalar value by its logical type; `None` after recording an error. */
  private def decode(k: Kind, value: Json, at: String, plan: Plan): Option[Any] =
    def wrong = { plan.error(at, s"expected ${expected(k)}, found ${value.kind}"); None }
    (k, value) match
      case (Kind.Opt(_), Json.Null)          => Some(None)
      case (Kind.Opt(inner), v)              => decode(inner, v, at, plan).map(Some(_))
      case (_, Json.Null)                    => plan.error(at, s"null for ${expected(k)}, which is not optional"); None
      case (Kind.Str, Json.Str(s))           => Some(s)
      case (Kind.Bool, Json.Bool(b))         => Some(b)
      case (Kind.IntK, Json.Num(t))          => t.toIntOption.orElse { plan.error(at, s"$t is not an Int"); None }
      case (Kind.LongK, Json.Num(t))         => t.toLongOption.orElse { plan.error(at, s"$t is not a Long"); None }
      case (Kind.EnumK(e), Json.Str(s))      => e.valueOf(s).orElse { plan.error(at, s"$s is not a ${e.name}"); None }
      case (Kind.Obj(d), o: Json.Obj)        => Option(create(d, o, at, plan))
      case (Kind.Unsupported(shown), _)      => plan.error(at, s"the pilot cannot decode $shown"); None
      case _                                 => wrong

  private def expected(k: Kind): String = k match
    case Kind.Str            => "a string"
    case Kind.IntK           => "an Int"
    case Kind.LongK          => "a Long"
    case Kind.Bool           => "a boolean"
    case Kind.Opt(inner)     => s"${expected(inner)} or null"
    case Kind.EnumK(e)       => s"a ${e.name}"
    case Kind.Obj(d)         => s"a ${d.name}"
    case Kind.Unsupported(s) => s

  /** The pilot's matching policy (13.5, 13.6): objects are the same if the class has an `id` property and the
    * incoming object carries the same id; a class without `id` is always merged in place.
    */
  private def sameObject(current: Any, d: ClassDescriptor[Any], o: Json.Obj): Boolean =
    model(d).property("id") match
      case Some(id: LogicalProperty.Scalar[Any]) =>
        o.get("id") match
          case Some(Json.Num(t)) => t.toLongOption.contains(id.get(current))
          case _                 => false
      case _ => true

  /** A new object for unmatched input: constructed now (it has no listeners yet, 14.2) and filled by the plan's
    * actions in phase 2. `null` after recording an error.
    */
  private def create(d: ClassDescriptor[Any], o: Json.Obj, at: String, plan: Plan): Any =
    d.primaryConstructor.filter(_.parameters.isEmpty) match
      case Some(c) =>
        val fresh = c.newInstance()
        mergeObject(fresh, d, o, at, plan)
        fresh
      case None =>
        plan.error(at, s"cannot create a ${d.name}: no constructor without parameters")
        null
