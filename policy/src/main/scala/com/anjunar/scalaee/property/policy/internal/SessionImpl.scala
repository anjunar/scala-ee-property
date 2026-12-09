package com.anjunar.scalaee.property.policy.internal

import scala.collection.mutable
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel}
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection}

/** One caller's session (6.1): his principal, the answers of the caller rules (one slot each, evaluated on first use),
  * the decisions shared per class and state for the classes marked shareable (F14), the facts loaded so far and their
  * loaders (7). Confined to its request.
  */
private[policy] final class SessionImpl(val compiled: Compiled, val caller: Any, val principal: Any) extends PolicySession:
  // 0: not asked yet, 1: yes, 2: no
  private val answers = new Array[Byte](compiled.callerSlots)
  private val shared  = new Array[DecisionsImpl](compiled.tables.length * 2)
  private val loaders = new Array[AnyRef](compiled.facts.length)
  private val facts   = new Array[FactTable](compiled.facts.length)

  private var missingMode   = OnMissing.Fail
  private var missCount     = 0
  // while `prepare` collects: the open questions per fact, each a question found not loaded; null otherwise (7.2)
  private var pending: Array[mutable.Builder[Any, Set[Any]]] | Null = null
  // the last question a decision found not loaded (7.3), kept without making a key
  private var missingSlot               = -1
  private var missingOwner: Any         = null
  private var missingSetting: String | Null = null
  private var missingQuestion: Any      = null
  /** The property being decided: an `asks` receives its name. */
  private[internal] var current: LogicalProperty[?] | Null = null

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

  def on(target: AnyRef, state: State, owner: Option[Any]): ObjectDecisions = onImpl(target, state == State.New, owner.getOrElse(null))

  private def onImpl(target: AnyRef, isNew: Boolean, owner: Any): DecisionsImpl =
    Reflection.ofInstance(target) match
      case Some(d) => enter(target, d, isNew, owner)
      case None    => new DecisionsImpl(this, null, null, target, null, isNew)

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

  def describe(target: AnyRef, state: State, owner: Option[Any]): Seq[PropertyAccess] =
    onImpl(target, state == State.New, owner.getOrElse(null)).describe

  def condition[E, V](path: PropertyPath[E, V], mode: Mode): Condition[E] = Conditions.of(this, path, mode)

  // ---------------------------------------------------------------------------------------------------------------
  // Decisions on facts (7.3)

  /** A decision: the rule's answer, where it is open what the session's `OnMissing` says. */
  def decide(rule: CompiledRule, d: DecisionsImpl, property: LogicalProperty[?], write: Boolean): Boolean =
    current = property
    val a = rule.eval(this, d)
    if a == Answer.Yes then true
    else if a == Answer.No then false
    else unresolved(rule, d, property, write)

  private def unresolved(rule: CompiledRule, d: DecisionsImpl, property: LogicalProperty[?], write: Boolean): Boolean =
    missingMode match
      case OnMissing.Fail => throw notLoaded(d, property, write, "")
      case OnMissing.Deny =>
        missCount += 1
        false
      case OnMissing.Load =>
        var a = Answer.Open
        while a == Answer.Open do
          val slot     = missingSlot
          val question = lastMissing
          loaders(slot) match
            case l: FactLoader[?, ?] => store(slot, Set(question), l.asInstanceOf[FactLoader[Any, Any]].load(Set(question)))
            case _ => throw notLoaded(d, property, write, "; OnMissing.Load loads through a FactLoader, and the session has none for it")
          current = property
          a = rule.eval(this, d)
        a == Answer.Yes

  private def notLoaded(d: DecisionsImpl, property: LogicalProperty[?], write: Boolean, more: String): FactNotLoaded =
    val fact     = compiled.facts(missingSlot).name
    val question = lastMissing
    val where    = s"${d.typeName}.${property.name}"
    FactNotLoaded(fact, question, where,
      s"[scala-ee-property-policy] $where (${if write then "writing" else "reading"}) needs the fact $fact for $question, " +
        s"which is not loaded; prepare or load it before deciding (7.3)$more")

  /** The question a decision found not loaded last. */
  def lastMissing: Any = if missingSetting != null then SharingKey(missingOwner, missingSetting) else missingQuestion

  def sharingAnswer(slot: Int, owner: Any, setting: String): AnyRef | Null =
    val t = facts(slot)
    if t == null then null else t.asInstanceOf[SharingTable].sharing(owner, setting)

  def factAnswer(slot: Int, question: Any): AnyRef | Null =
    val t = facts(slot)
    if t == null then null else t.get(question)

  /** A sharing that is not loaded: collected while `prepare` walks, kept for the decision's message otherwise. */
  def missingSharing(slot: Int, owner: Any, setting: String): Int =
    val p = pending
    if p != null then collect(p, slot, SharingKey(owner, setting))
    else
      missingSlot = slot
      missingOwner = owner
      missingSetting = setting
      missingQuestion = null
    Answer.Open

  def missingFact(slot: Int, question: Any): Int =
    val p = pending
    if p != null then collect(p, slot, question)
    else
      missingSlot = slot
      missingSetting = null
      missingQuestion = question
    Answer.Open

  private def collect(p: Array[mutable.Builder[Any, Set[Any]]], slot: Int, question: Any): Unit =
    var set = p(slot)
    if set == null then
      set = Set.newBuilder[Any]
      p(slot) = set
    set += question

  def asked(d: DecisionsImpl, target: AnyRef): Asked[Any, Any] =
    val c = current
    new Asked[Any, Any](caller, principal, d.owner, target, if c == null then "" else c.name)

  // ---------------------------------------------------------------------------------------------------------------
  // Loaders (7.1, 7.2)

  def using[Q, A](fact: Fact[Q, A], loader: FactLoader[Q, A]): PolicySession      = register(fact, loader)
  def using[Q, A](fact: Fact[Q, A], loader: AsyncFactLoader[Q, A]): PolicySession = register(fact, loader)

  private def register(fact: Fact[?, ?], loader: AnyRef): PolicySession =
    require(loader != null, s"[scala-ee-property-policy] the loader of the fact ${fact.name} is null")
    val slot = compiled.factSlot(fact)
    if slot >= 0 then loaders(slot) = loader
    this

  def onMissing(mode: OnMissing): PolicySession =
    missingMode = mode
    this

  def misses: Int = missCount

  def forget(fact: Fact[?, ?]): Unit =
    val slot = compiled.factSlot(fact)
    if slot >= 0 then facts(slot) = null

  def load[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Unit =
    val slot = compiled.factSlot(fact)
    if slot >= 0 then
      val open = openOf(slot, questions)
      if open.nonEmpty then loadNow(slot, open)

  def loadAsync[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Future[Unit] =
    val slot = compiled.factSlot(fact)
    if slot < 0 then Future.unit
    else
      val open = openOf(slot, questions)
      if open.isEmpty then Future.unit else loadLater(slot, open)

  private def table(slot: Int): FactTable =
    val t = facts(slot)
    if t != null then t
    else
      val made = if compiled.sharingSlots(slot) then SharingTable() else FactTable()
      facts(slot) = made
      made

  private def openOf(slot: Int, questions: IterableOnce[Any]): Set[Any] =
    val t = facts(slot)
    questions.iterator.filter(q => t == null || !t.isLoaded(q)).toSet

  /** Keeps a loader's answer: every entry, and `NoData` for each question asked without one (7.1). */
  private def store(slot: Int, asked: Set[Any], answer: Map[?, ?]): Unit =
    val t = table(slot)
    if answer != null then answer.foreach((q, a) => if a != null then t.put(q, a.asInstanceOf[AnyRef]))
    asked.foreach(q => if !t.isLoaded(q) then t.put(q, FactTable.NoData))

  private def factName(slot: Int): String = compiled.facts(slot).name

  private def noLoader(slot: Int, open: Int): String =
    s"[scala-ee-property-policy] the session has no loader for the fact ${factName(slot)}, which $open open " +
      s"${if open == 1 then "question asks" else "questions ask"}; give it one with using (7.1)"

  private def loadNow(slot: Int, open: Set[Any]): Unit = loaders(slot) match
    case l: FactLoader[?, ?] => store(slot, open, l.asInstanceOf[FactLoader[Any, Any]].load(open))
    case _: AsyncFactLoader[?, ?] =>
      throw IllegalStateException(s"[scala-ee-property-policy] the loader of the fact ${factName(slot)} answers through a " +
        "Future; use prepareAsync or loadAsync (7.4)")
    case _ => throw IllegalStateException(noLoader(slot, open.size))

  private def loadLater(slot: Int, open: Set[Any]): Future[Unit] = loaders(slot) match
    case l: FactLoader[?, ?] =>
      try
        store(slot, open, l.asInstanceOf[FactLoader[Any, Any]].load(open))
        Future.unit
      catch case NonFatal(e) => Future.failed(e)
    case l: AsyncFactLoader[?, ?] =>
      // the answers are kept on whatever completes the loader's future; the caller continues after the returned one
      l.asInstanceOf[AsyncFactLoader[Any, Any]].load(open).map(answer => store(slot, open, answer))(using ExecutionContext.parasitic)
    case _ => Future.failed(IllegalStateException(noLoader(slot, open.size)))

  // ---------------------------------------------------------------------------------------------------------------
  // prepare (7.2)

  def prepare(root: Any, within: Bounds, mode: Mode, state: State, owner: Option[Any]): Unit =
    val open = collectAll(root, within, mode, state, owner)
    var slot = 0
    while slot < open.length do
      val questions = open(slot)
      if questions != null then loadNow(slot, questions)
      slot += 1

  def prepareAsync(root: Any, within: Bounds, mode: Mode, state: State, owner: Option[Any]): Future[Unit] =
    try
      val open  = collectAll(root, within, mode, state, owner)
      val loads = open.indices.filter(open(_) != null).map(slot => loadLater(slot, open(slot).nn))
      loads.foldLeft(Future.unit)((all, next) => all.flatMap(_ => next)(using ExecutionContext.parasitic))
    catch case NonFatal(e) => Future.failed(e)

  /** The walk of 7.2: per fact the questions that are open after it, `null` for a fact without any. */
  private def collectAll(root: Any, within: Bounds, mode: Mode, state: State, owner: Option[Any]): Array[Set[Any] | Null] =
    val collected = new Array[mutable.Builder[Any, Set[Any]]](compiled.facts.length)
    pending = collected
    try
      val walk   = Walk(mode)
      val isNew  = state == State.New
      val passed = owner.getOrElse(null)
      roots(root).foreach { r =>
        Reflection.ofInstance(r) match
          case Some(d) => walk.obj(enter(r, d, isNew, passed), r, within.tree)
          case None    => // no described object: nothing to decide on
      }
    finally pending = null
    // nothing is loaded while the walk collects, so every question collected is open
    collected.map(questions => if questions == null then null else questions.result())

  private def roots(root: Any): Iterator[AnyRef] = Compiled.unwrap(root) match
    case null                          => Iterator.empty
    case m: scala.collection.Map[?, ?] => m.valuesIterator.flatMap(roots) // a map's values, as in a member (F-C4-15)
    case i: Iterable[?]                => i.iterator.flatMap(roots)
    case a: Array[?]                   => a.iterator.flatMap(roots)
    case r: AnyRef                     => Iterator.single(r)
    case _                             => Iterator.empty

  /** One walk: the visits by object, owner, state and node of the bounds (F3). */
  private final class Walk(mode: Mode):
    private val visits = mutable.HashSet.empty[Visit]

    def obj(d: DecisionsImpl, target: AnyRef, node: Bounds.Node): Unit =
      val t = d.table
      if t != null && visits.add(Visit(target, d.owner, d.isNew, node)) then
        val properties = t.properties
        var i          = 0
        while i < properties.length do
          val p     = properties(i)
          val e     = t.ordered(i)
          val child = node.select(p.name)
          if child != null && e != null then
            current = p
            val read  = if mode == Mode.Write then Answer.No else e.read.rule.eval(SessionImpl.this, d)
            val write = if mode == Mode.Read then Answer.No else e.write.rule.eval(SessionImpl.this, d)
            // where the rule is yes or open, the walk descends as the decisions might (conservative, 7.2)
            if read != Answer.No || write != Answer.No then values(d, p, target, child.nn)
          i += 1

    private def values(d: DecisionsImpl, p: LogicalProperty[?], target: AnyRef, node: Bounds.Node): Unit = p match
      case s: LogicalProperty.Scalar[?] => value(d, p, s.asInstanceOf[LogicalProperty.Scalar[Any]].get(target), node)
      case x: LogicalProperty.Plain[?]  => value(d, p, x.asInstanceOf[LogicalProperty.Plain[Any]].get(target), node)
      case l: LogicalProperty.ListOf[?] => l.asInstanceOf[LogicalProperty.ListOf[Any]].instance(target).iterator.foreach(value(d, p, _, node))
      case s: LogicalProperty.SetOf[?]  => s.asInstanceOf[LogicalProperty.SetOf[Any]].instance(target).iterator.foreach(value(d, p, _, node))
      case m: LogicalProperty.MapOf[?]  => m.asInstanceOf[LogicalProperty.MapOf[Any]].instance(target).iterator.foreach(e => value(d, p, e._2, node))

    private def value(d: DecisionsImpl, p: LogicalProperty[?], v: Any, node: Bounds.Node): Unit =
      Compiled.unwrap(v) match
        case _: String | _: java.lang.Number | _: java.lang.Boolean | _: java.lang.Character => // values, not objects
        case r: AnyRef if compiled.isReference(r) =>
          // a declared reference: its loaded target, at the reference's position (5.8); an unloaded one is not walked
          val target = compiled.references.target(r)
          val below  = node.select(compiled.references.dereference)
          if target != null && below != null then enterAt(d, p, target.nn, below.nn)
        case r: AnyRef =>
          val table = compiled.tableOfInstance(r)
          if table != null then obj(d.nestedIn(p, r, table.nn, false), r, node)
          else
            // a Scala collection, an array of objects or a map in a plain member (`var modules: Vector[Module]`): its
            // elements at the same node, as a holder's and as the roots of `prepare` (the stack's F-C4-15); a map's
            // values; an array of a primitive type holds no object and is not walked
            r match
              case m: scala.collection.Map[?, ?] => m.valuesIterator.foreach(value(d, p, _, node))
              case i: Iterable[?]                => i.iterator.foreach(value(d, p, _, node))
              case a: Array[AnyRef]              => a.iterator.foreach(value(d, p, _, node))
              case _                             => // a class without rules is not walked (5.7)
        case _ =>

    // a class without rules is not walked: every access to it is refused, so the decisions never descend into it (5.7)
    private def enterAt(d: DecisionsImpl, p: LogicalProperty[?], value: AnyRef, node: Bounds.Node): Unit =
      val table = compiled.tableOfInstance(value)
      if table != null then obj(d.nestedIn(p, value, table.nn, false), value, node)

/** A visit of `prepare` (7.2): the object by identity, its owner, its state and the node of the bounds it was reached at. */
private final class Visit(val target: AnyRef, val owner: Any, val isNew: Boolean, val node: Bounds.Node):
  override def hashCode: Int =
    (System.identityHashCode(target) * 31 + (if owner == null then 0 else owner.##)) * 31 +
      System.identityHashCode(node) + (if isNew then 1 else 0)

  override def equals(other: Any): Boolean = other match
    case v: Visit => (v.target eq target) && v.owner == owner && v.isNew == isNew && (v.node eq node)
    case _        => false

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
      e != null && session.decide(e.read.rule, this, property, false)

  def mayWrite(property: LogicalProperty[?]): Boolean =
    val t = table
    if t == null then false
    else
      val e = t.entry(property)
      e != null && session.decide(e.write.rule, this, property, true)

  def mayRead[E, V](path: PropertyPath[E, V]): Boolean =
    val e = byPath(path)
    e != null && session.decide(e.read.rule, this, e.property, false)

  def mayWrite[E, V](path: PropertyPath[E, V]): Boolean =
    val e = byPath(path)
    e != null && session.decide(e.write.rule, this, e.property, true)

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
    val child = session.compiled.tableOf(model.descriptor)
    if child == null then nestedOutside(property, value, model.descriptor, state == State.New)
    else nestedIn(property, value, child.nn, state == State.New)

  /** `nested` for a class whose table is known. */
  def nestedIn(property: LogicalProperty[?], value: AnyRef | Null, child: ClassTable, isNew: Boolean): DecisionsImpl =
    if child.shareable then session.sharedFor(child, isNew)
    else
      val path = child.ownerPath
      val childOwner: Any =
        if path != null then
          // its own owner; an object not yet constructed belongs to the owner of what will hold it (5.5)
          if value == null then owner else path.read(value, session.compiled.references)
        else heldOwner(property, value, isNew)
      new DecisionsImpl(session, child, child.descriptor, value, childOwner, isNew)

  // a class without rules: no table, so no owner path; its decisions refuse everything (5.7)
  private def nestedOutside(property: LogicalProperty[?], value: AnyRef | Null, descriptor: ClassDescriptor[?], isNew: Boolean): DecisionsImpl =
    new DecisionsImpl(session, null, descriptor, value, heldOwner(property, value, isNew), isNew)

  // the owner of an object without an owner path of its own: this object's, where it holds it or it is new (5.5, F10)
  private def heldOwner(property: LogicalProperty[?], value: AnyRef | Null, isNew: Boolean): Any =
    if isNew || value == null then owner
    else if holds(property, value) then owner
    else null // an existing object placed here by the call: no owner here (F10)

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

  /** The description of 10: per property of the model, the decisions, and the setting where the caller is the owner. */
  def describe: Seq[PropertyAccess] =
    val t = table
    val d = descriptor
    val model: PropertyModel[?] | Null =
      if t != null then t.model else if d != null then session.compiled.resolver.resolve(d.nn) else null
    if model == null then Seq.empty
    else
      val p       = session.principal
      val isOwner = owner != null && p != null && p == owner
      model.nn.properties.map { property =>
        val setting = if t != null && isOwner then t.entry(property).nn.read.setting else null
        PropertyAccess(property, mayRead(property), mayWrite(property),
          if setting == null then None else Some(SettingRef(owner, setting.nn)))
      }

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
            val out = new StringBuilder
            session.current = property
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
