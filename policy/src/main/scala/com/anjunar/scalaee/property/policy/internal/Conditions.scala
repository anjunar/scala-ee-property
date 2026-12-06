package com.anjunar.scalaee.property.policy.internal

import scala.collection.mutable

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.resolution.LogicalProperty
import com.anjunar.scalaee.reflection.{Reflection, Type, TypeToken}

/** `session.condition(path)` (docs/policy/ARCHITECTURE.md 9.1, 9.2): the conjunction of the rules of every property along
  * the path, each translated with the owner the decisions would find, on types instead of objects; and the reference
  * interpreter (9.5), which evaluates a condition on an object in memory.
  */
private[policy] object Conditions:

  /** The owner of the object a step is taken in, as a condition sees it. */
  private sealed trait OwnerOn
  /** No type on the way has an owner: the decisions find none either (5.5). */
  private case object NoOwner extends OwnerOn
  /** The owner read along `path` from the root. */
  private final case class OwnerAlong(path: PropertyPath[?, ?]) extends OwnerOn
  /** The rows have owners a condition cannot name: beyond a collection, or another one in a subtype (9.1). */
  private final case class OwnerUnknown(why: String) extends OwnerOn

  def of[E](s: SessionImpl, path: PropertyPath[E, ?], mode: Mode): Condition[E] =
    if mode == Mode.Input then
      throw IllegalArgumentException(s"[scala-ee-property-policy] ${path.render}: a condition is for reading (Mode.Read) or " +
        "for writing (Mode.Write); Mode.Input is a walk's (9.1)")
    val compiled = s.compiled
    val resolved = compiled.resolver.resolve(path)
    val registry = Reflection.registry
    val root     = path.root
    val parts    = mutable.ArrayBuffer.empty[Condition[E]]
    var owner: OwnerOn     = NoOwner
    var collection: String | Null = null // the path up to the first step into a collection or a map
    var prefix   = Vector.empty[PathStep]
    var i        = 0
    val steps    = resolved.steps
    while i < steps.size do
      val rs = steps(i)
      rs.step match
        case PathStep.Member(name) =>
          rs.property match
            case Some(p) if !isDereference(compiled, rs.owner, name) =>
              val symbol = classSymbolOf(rs.owner)
              val table  = symbol.flatMap(registry.bySymbol).map(compiled.tableOf).orNull
              if table == null then
                // every access to a class without rules is refused; where a subtype has rules, the rows differ (9.1)
                val ruled = symbol.exists(sym =>
                  registry.subtypesOf(using new TypeToken[Any](Type.Class(sym))).exists(d => compiled.tableOf(d) != null))
                parts += (if ruled then Condition.Opaque[E](s"${rs.owner.show}.$name: ${rs.owner.show} has no rules, a described " +
                                                              "subtype has (9.1)")
                          else Condition.Never[E]())
                owner = OwnerUnknown(s"${rs.owner.show} has no rules")
              else
                val t = table.nn
                owner =
                  if t.ownerVaries then OwnerUnknown(s"a described subtype of ${t.name} finds its owner otherwise")
                  else if t.ownerPath != null then
                    if collection != null then OwnerUnknown(s"${t.name} has an owner of its own beyond ${collection}")
                    else OwnerAlong(PropertyPath.fromSteps(root, (prefix ++ t.ownerPath.nn.path.steps)*))
                  else owner
                val e = t.byName.get(p.name)
                val varies = if mode == Mode.Read then t.readVaries(p.name) else t.writeVaries(p.name)
                if e == null then parts += Condition.Never[E]()
                else if varies then parts += Condition.Opaque[E](s"${t.name}.${p.name}: a described subtype has another rule (9.1)")
                else parts += translate[E](s, if mode == Mode.Read then e.read.rule else e.write.rule, owner)
            case _ => // the dereferencing step of a declared reference wrapper: no rule, the same owner (5.8, F12)
        case _ =>
          if collection == null then collection = PropertyPath.fromSteps(root, prefix*).render
      prefix :+= rs.step
      i += 1
    Condition.and(parts.toSeq)

  private def classSymbolOf(t: Type) = t.classSymbol

  private def isDereference(compiled: Compiled, owner: Type, name: String): Boolean =
    (compiled.references ne ReferenceSupport.none) && name == compiled.references.dereference &&
      owner.classSymbol.flatMap(Reflection.registry.bySymbol).exists(compiled.references.isReference)

  /** One rule as a condition (the table of 9.2): the caller's part is answered by the session, `whileNew` is never on a
    * stored row, `test` and `asks` are opaque.
    */
  private def translate[E](s: SessionImpl, rule: CompiledRule, owner: OwnerOn): Condition[E] =
    val principal = s.principal
    rule match
      case c: CompiledRule.Const      => if c.answer == Answer.Yes then Condition.Always() else Condition.Never()
      case c: CompiledRule.CallerLeaf => if s.callerAnswer(c.slot, c.test) == Answer.Yes then Condition.Always() else Condition.Never()
      case CompiledRule.OwnerLeaf =>
        owner match
          case _ if principal == null => Condition.Never()
          case NoOwner                => Condition.Never()
          case OwnerAlong(path)       => Condition.OwnerIs(path.asInstanceOf[PropertyPath[E, ?]], principal)
          case OwnerUnknown(why)      => Condition.Opaque(s"owner: $why")
      case CompiledRule.NewLeaf    => Condition.Never()
      case t: CompiledRule.TestLeaf => Condition.Opaque(t.text)
      case a: CompiledRule.AsksLeaf => Condition.Opaque(a.text)
      case m: CompiledRule.SettingLeaf =>
        val setting = m.setting
        owner match
          case NoOwner => Condition.Never()
          case _ if principal == null && !setting.public => Condition.Never()
          case OwnerAlong(path) =>
            val p = path.asInstanceOf[PropertyPath[E, ?]]
            if principal == null then Condition.Shared(p, setting, None)
            else Condition.or(Seq(Condition.OwnerIs(p, principal), Condition.Shared(p, setting, Some(principal))))
          case OwnerUnknown(why) => Condition.Opaque(s"${m.text}: $why")
      case a: CompiledRule.And => Condition.and(Seq(translate[E](s, a.left, owner), translate[E](s, a.right, owner)))
      case o: CompiledRule.Or  => Condition.or(Seq(translate[E](s, o.left, owner), translate[E](s, o.right, owner)))
      case n: CompiledRule.Not => Condition.not(translate[E](s, n.rule, owner))

  // -----------------------------------------------------------------------------------------------------------------
  // The reference interpreter (9.5)

  def holds[E](compiled: Compiled, c: Condition[E], root: E, sharings: SharingKey[Any] => Option[Sharing[Any]]): Boolean =
    c match
      case Condition.Always()          => true
      case Condition.Never()           => false
      case Condition.OwnerIs(path, p)  => val o = read(compiled, path, root); o != null && o == p
      case Condition.Shared(path, setting, viewer) =>
        val o = read(compiled, path, root)
        o != null && (sharings(SharingKey(o, setting.name)) match
          case Some(shared) => shared.everyone || viewer.exists(v => shared.principals.contains(v))
          case None         => setting.public)
      case Condition.And(parts) => parts.forall(holds(compiled, _, root, sharings))
      case Condition.Or(parts)  => parts.exists(holds(compiled, _, root, sharings))
      case Condition.Not(part)  => !holds(compiled, part, root, sharings)
      case Condition.Opaque(rule) =>
        throw IllegalArgumentException(s"[scala-ee-property-policy] the condition is opaque ($rule): it has no answer on a " +
          "row; evaluate its strict form (9.2)")

  /** The value at the end of an owner path on `root`, `null` where the path yields none (F16): scalar holders and plain
    * members, `Option` looked through, a declared reference's loaded target; a step into a collection has no single value.
    */
  def read(compiled: Compiled, path: PropertyPath[?, ?], root: Any): Any =
    val steps = compiled.resolver.resolve(path).steps
    var v: Any = root
    var i      = 0
    while i < steps.size && v != null do
      val rs = steps(i)
      v = rs.step match
        case PathStep.Member(name) =>
          v match
            case r: AnyRef if name == compiled.references.dereference && compiled.isReference(r) => compiled.references.target(r)
            case _ =>
              rs.property match
                case Some(s: LogicalProperty.Scalar[?]) => s.asInstanceOf[LogicalProperty.Scalar[Any]].get(v)
                case Some(x: LogicalProperty.Plain[?])  => x.asInstanceOf[LogicalProperty.Plain[Any]].get(v)
                case _ =>
                  throw IllegalArgumentException(s"[scala-ee-property-policy] ${path.render}: an owner path reads scalar " +
                    "holders and plain members only (5.5)")
        case _ =>
          throw IllegalArgumentException(s"[scala-ee-property-policy] ${path.render}: an owner path through a collection has " +
            "no single value on a row (9.1)")
      v = Compiled.unwrap(v)
      i += 1
    v
