package com.anjunar.scalaee.property.policy.internal

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.property.policy.{ObjectDecisions, PolicySession, State}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel}
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection}

/** One caller's session (6.1): his principal, the answers of the caller rules (one slot each, evaluated on first use),
  * and the decisions shared per class and state for the classes marked shareable (F14). Confined to its request.
  */
private[policy] final class SessionImpl(val compiled: Compiled, val caller: Any, val principal: Any) extends PolicySession:
  // 0: not asked yet, 1: yes, 2: no
  private val answers = new Array[Byte](compiled.callerSlots)
  private val shared  = new Array[DecisionsImpl](compiled.tables.length * 2)

  def callerAnswer(slot: Int, test: Any => Boolean): Int =
    val known = answers(slot)
    if known == 1 then Answer.Yes
    else if known == 2 then Answer.No
    else
      val yes = test(caller)
      answers(slot) = if yes then 1 else 2
      if yes then Answer.Yes else Answer.No

  /** The decisions every object of `table`'s class in this state shares; made on first use (B-PP2). */
  def sharedFor(table: ClassTable, isNew: Boolean): DecisionsImpl =
    val i = table.index * 2 + (if isNew then 1 else 0)
    val d = shared(i)
    if d != null then d
    else
      val made = new DecisionsImpl(this, table, table.descriptor, null, null, isNew)
      shared(i) = made
      made

  def root(target: AnyRef | Null, model: PropertyModel[?], state: State, owner: Option[Any]): ObjectDecisions =
    enter(target, model.descriptor, state == State.New, owner.getOrElse(null))

  def on(target: AnyRef, state: State, owner: Option[Any]): ObjectDecisions =
    Reflection.ofInstance(target) match
      case Some(d) => enter(target, d, state == State.New, owner.getOrElse(null))
      case None    => new DecisionsImpl(this, null, null, target, null, state == State.New)

  /** Enters an object (6.2): its table, and its owner from its own `ownedBy` or the one given (5.5). */
  def enter(target: AnyRef | Null, descriptor: ClassDescriptor[?], isNew: Boolean, passed: Any): DecisionsImpl =
    val table = compiled.tableOf(descriptor)
    if table == null then new DecisionsImpl(this, null, descriptor, target, passed, isNew)
    else if table.shareable then sharedFor(table, isNew)
    else
      val path  = table.ownerPath
      val owner = if path != null && target != null then path.read(target, compiled.references) else passed
      new DecisionsImpl(this, table, table.descriptor, target, owner, isNew)

  def explain(decisions: ObjectDecisions, property: LogicalProperty[?]): String = decisions match
    case d: DecisionsImpl => d.explain(property)
    case other            => s"[scala-ee-property-policy] not decisions of this policy: $other"

/** The decisions for one object (6.2): its table (`null` for a class without rules), the object (`null` before it is
  * constructed, and in shared decisions), its owner (`null` for none) and its state.
  */
private[policy] final class DecisionsImpl(
    val session: SessionImpl,
    val table: ClassTable | Null,
    val descriptor: ClassDescriptor[?] | Null,
    val target: AnyRef | Null,
    val owner: Any,
    val isNew: Boolean
) extends ObjectDecisions:
  // computed when a text needs it: a descriptor's name is built on each call, and entering allocates one object (B-PP2)
  def typeName: String =
    val t = table
    val d = descriptor
    if t != null then t.name else if d != null then d.name else if target != null then target.nn.getClass.getName else "?"

  // The last collection property whose elements were collected for the containment check, and its identity set (F10).
  private var collected: LogicalProperty[?] | Null = null
  private var elements: IdentitySet | Null          = null

  def mayRead(property: LogicalProperty[?]): Boolean =
    val t = table
    if t == null then false
    else
      val e = t.entry(property)
      e != null && e.read.rule.eval(session, this) == Answer.Yes

  def mayWrite(property: LogicalProperty[?]): Boolean =
    val t = table
    if t == null then false
    else
      val e = t.entry(property)
      e != null && e.write.rule.eval(session, this) == Answer.Yes

  def mayRead[E, V](path: PropertyPath[E, V]): Boolean =
    val e = byPath(path)
    e != null && e.read.rule.eval(session, this) == Answer.Yes

  def mayWrite[E, V](path: PropertyPath[E, V]): Boolean =
    val e = byPath(path)
    e != null && e.write.rule.eval(session, this) == Answer.Yes

  /** The entry a one-step path names; the path must start at this object's class or a base type of it. */
  private def byPath(path: PropertyPath[?, ?]): Entry | Null =
    val name = path.steps match
      case IndexedSeq(PathStep.Member(n)) => n
      case _ => throw IllegalArgumentException(s"[scala-ee-property-policy] ${path.render}: a decision by path takes a path of one step")
    val t = table
    if t == null then null
    else
      val root = path.root.tpe.classSymbol
      if !root.exists(s => t.descriptor.baseTypes.exists(_.classSymbol.contains(s))) then
        throw IllegalArgumentException(s"[scala-ee-property-policy] ${path.render} does not start at ${t.name} or a base type of it")
      t.byName.get(name)

  def nested(property: LogicalProperty[?], value: AnyRef | Null, model: PropertyModel[?], state: State): ObjectDecisions =
    val isNew = state == State.New
    val child = session.compiled.tableOf(model.descriptor)
    if child != null && child.shareable then session.sharedFor(child, isNew)
    else
      val path = if child == null then null else child.ownerPath
      val childOwner: Any =
        if path != null then
          // its own owner; an object not yet constructed belongs to the owner of what will hold it (5.5)
          if value == null then owner else path.read(value, session.compiled.references)
        else if isNew || value == null then owner
        else if holds(property, value) then owner
        else null // an existing object placed here by the call: no owner here (F10)
      new DecisionsImpl(session, child, model.descriptor, value, childOwner, isNew)

  /** Whether this object holds `value` at `property` before the call (5.5, F10): by identity, through `Option` and a
    * declared reference wrapper; for a collection, one identity set per collection and call.
    */
  private def holds(property: LogicalProperty[?], value: AnyRef): Boolean =
    val t = target
    if t == null || isNew then false
    else
      property match
        case s: LogicalProperty.Scalar[?] => same(s.asInstanceOf[LogicalProperty.Scalar[Any]].get(t), value)
        case p: LogicalProperty.Plain[?]  => same(p.asInstanceOf[LogicalProperty.Plain[Any]].get(t), value)
        case l: LogicalProperty.ListOf[?] =>
          val list = l.asInstanceOf[LogicalProperty.ListOf[Any]].instance(t)
          if list.size <= IdentitySet.Linear then
            var i = 0
            var found = false
            while !found && i < list.size do
              found = same(list(i), value)
              i += 1
            found
          else collectedElements(property, list.iterator).contains(value)
        case s: LogicalProperty.SetOf[?] =>
          collectedElements(property, s.asInstanceOf[LogicalProperty.SetOf[Any]].instance(t).iterator).contains(value)
        case m: LogicalProperty.MapOf[?] =>
          collectedElements(property, m.asInstanceOf[LogicalProperty.MapOf[Any]].instance(t).iterator.map(_._2)).contains(value)

  private def same(current: Any, value: AnyRef): Boolean =
    val c = Compiled.unwrap(current)
    if c.asInstanceOf[AnyRef] eq value then true
    else
      c match
        case r: AnyRef if session.compiled.isReference(r) => session.compiled.references.target(r) eq value
        case _                                            => false

  private def collectedElements(property: LogicalProperty[?], values: Iterator[Any]): IdentitySet =
    if (collected eq property) && elements != null then elements.nn
    else
      val set = IdentitySet()
      values.foreach { v =>
        Compiled.unwrap(v) match
          case r: AnyRef =>
            set.add(r)
            if session.compiled.isReference(r) then
              val target = session.compiled.references.target(r)
              if target != null then set.add(target.nn)
          case _ =>
      }
      collected = property
      elements = set
      set

  def explain(property: LogicalProperty[?]): String =
    val state = if isNew then "a new object" else "an existing object"
    val t     = table
    if t == null then s"$typeName.${property.name}, $state: refused; $typeName has no rules (5.7)"
    else
      val e = t.entry(property)
      if e == null then s"$typeName.${property.name}, $state: refused; it is no property of ${t.name}"
      else
        def access(label: String, d: Decided): String =
          if d eq Decided.refused then s"  $label: no, no grant and no default (5.4, step 3)"
          else
            val out    = new StringBuilder
            val answer = d.rule.explain(session, this, out)
            // a constant rule (everyone, nobody, hidden) explains itself
            val leaves = if out.isEmpty || d.rule.isInstanceOf[CompiledRule.Const] then "" else s"; $out"
            s"  $label: ${Answer.show(answer)}, rule ${d.shown}$leaves"
        Seq(s"$typeName.${property.name}, $state:", access("read", e.read), access("write", e.write)).mkString("\n")

  override def toString: String = s"ObjectDecisions($typeName${if isNew then ", new" else ""})"

/** A set of objects by identity, for the containment check (F10); the same on every platform. */
private[policy] final class IdentitySet:
  private var slots = new Array[AnyRef](16)
  private var count = 0

  def add(value: AnyRef): Unit =
    if (count + 1) * 2 > slots.length then grow()
    if insert(slots, value) then count += 1

  def contains(value: AnyRef): Boolean =
    val mask = slots.length - 1
    var i    = IdentitySet.hash(value) & mask
    var found = false
    var done  = false
    while !done do
      val s = slots(i)
      if s == null then done = true
      else if s eq value then { found = true; done = true }
      else i = (i + 1) & mask
    found

  private def insert(into: Array[AnyRef], value: AnyRef): Boolean =
    val mask = into.length - 1
    var i    = IdentitySet.hash(value) & mask
    while into(i) != null && !(into(i) eq value) do i = (i + 1) & mask
    if into(i) == null then { into(i) = value; true } else false

  private def grow(): Unit =
    val old = slots
    slots = new Array[AnyRef](old.length * 2)
    old.foreach(v => if v != null then insert(slots, v))

private[policy] object IdentitySet:
  /** Up to this many elements a list is searched without a set. */
  inline val Linear = 16
  def hash(value: AnyRef): Int =
    val h = System.identityHashCode(value)
    h ^ (h >>> 16)
