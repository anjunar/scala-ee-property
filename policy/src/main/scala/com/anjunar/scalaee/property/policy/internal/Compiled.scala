package com.anjunar.scalaee.property.policy.internal

import com.anjunar.scalaee.property.path.PropertyPath
import com.anjunar.scalaee.property.policy.{Fact, Managed, ReferenceSupport, Uncovered}
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.ClassDescriptor

/** One access of one property in one class, decided (5.4): the compiled rule, its text, and where it comes from (6.3). */
private[policy] final class Decided(val rule: CompiledRule, val text: String, val source: String, val setting: Managed | Null = null):
  /** For `describe`: the rule, then its source in parentheses where there is one. */
  def shown: String = if source.isEmpty then text else s"$text ($source)"

private[policy] object Decided:
  /** No grant, no default: refused (5.4, step 3). */
  val refused: Decided = Decided(CompiledRule.Const(Answer.No, "no rule"), "-", "")

/** A property's two decisions in one class (15.1). */
private[policy] final class Entry(val property: LogicalProperty[?], val read: Decided, val write: Decided)

/** A resolved `ownedBy` path (5.5): the canonical path as written, which a condition appends to the path that leads to the
  * object (9.1), and the scalar and plain properties to read, `null` for a dereferencing step (5.8).
  */
private[policy] final class OwnerPath(val path: PropertyPath[?, ?], steps: Array[LogicalProperty[?] | Null]):
  val text: String = path.render

  /** The owner of `target`, or `null` where the path yields no value (F16). One read per step; `Option` looked through. */
  def read(target: AnyRef, references: ReferenceSupport): Any =
    var v: Any = target
    var i      = 0
    while i < steps.length && v != null do
      v = steps(i) match
        case null                          => references.target(v.asInstanceOf[AnyRef])
        case s: LogicalProperty.Scalar[?]  => s.asInstanceOf[LogicalProperty.Scalar[Any]].get(v)
        case p: LogicalProperty.Plain[?]   => p.asInstanceOf[LogicalProperty.Plain[Any]].get(v)
        case _                             => null
      v = Compiled.unwrap(v)
      i += 1
    v

/** The table of one class (15.1): every logical property of its own model with its two decisions, found by Reflection's
  * member, which the class's own model and every applied model of it share; its owner path; whether its decisions can
  * be shared by all its objects of one state (F14).
  */
private[policy] final class ClassTable(
    val descriptor: ClassDescriptor[?],
    val model: PropertyModel[?],
    val index: Int,
    val entries: java.util.HashMap[AnyRef, Entry],
    val byName: java.util.HashMap[String, Entry],
    val ownerPath: OwnerPath | Null,
    val ownerSource: String,
    val shareable: Boolean
):
  // a descriptor builds its name on each call
  val name: String = descriptor.name

  // the model's properties in its order with their entries, for the walk of `prepare` (7.2)
  val properties: Array[LogicalProperty[?]] = model.properties.toArray
  val ordered: Array[Entry]                 = properties.map(p => entries.get(p.member).asInstanceOf[Entry]) // null for none

  /** The entry of `property`, or `null` where it is no property of this class. */
  def entry(property: LogicalProperty[?]): Entry | Null = entries.get(property.member)

  // What a condition cannot tell apart on rows of this type (9.1, the first limit), set once by the build: the
  // properties whose read or write rule differs in a described subtype, and whether a described subtype finds its owner
  // otherwise. Written before the policy is published, never after.
  private[internal] var readVaries: Set[String]  = Set.empty
  private[internal] var writeVaries: Set[String] = Set.empty
  private[internal] var ownerVaries: Boolean     = false

/** A built policy: the tables by class, the number of caller slots, and what sessions need to enter objects. */
private[policy] final class Compiled(
    val resolver: PropertyResolver,
    val references: ReferenceSupport,
    val tables: Array[ClassTable],
    byClass: java.util.HashMap[String, ClassTable],
    val callerSlots: Int,
    referenceClasses: java.util.HashSet[Class[?]],
    /** The facts the rules read, one slot each (7.1). */
    val facts: Array[Fact[?, ?]],
    /** Per fact slot, whether `managed` reads it, so that its answers are indexed by owner and setting (8.1, A-PP4). */
    val sharingSlots: Array[Boolean]
):
  /** The slot of `fact`, or -1 where no rule of the policy reads it. */
  def factSlot(fact: Fact[?, ?]): Int =
    var i     = 0
    var found = -1
    while found < 0 && i < facts.length do
      if facts(i) eq fact then found = i
      i += 1
    found

  def tableOf(descriptor: ClassDescriptor[?]): ClassTable | Null = byClass.get(descriptor.id.value)

  // by the class of an instance, for the walk of `prepare`: one table per class, since two sections for one class fail
  // the build (5.7)
  private val byRuntimeClass = new java.util.HashMap[Class[?], ClassTable]()
  tables.foreach(t => byRuntimeClass.put(t.descriptor.runtimeClass, t))

  /** The table of `value`'s own class, `null` for a class without rules or not described. */
  def tableOfInstance(value: AnyRef): ClassTable | Null = byRuntimeClass.get(value.getClass)

  /** Whether `value` is a declared reference wrapper (5.8). */
  def isReference(value: AnyRef): Boolean = !referenceClasses.isEmpty && referenceClasses.contains(value.getClass)

  def describe: String =
    val sorted = tables.toSeq.sortBy(t => (t.name, t.descriptor.fullName))
    val lines  = Vector.newBuilder[(String, String)]
    sorted.foreach { t =>
      lines += (s"${t.name}:" -> (if t.ownerPath == null then "owner of its holder"
                                  else s"ownedBy ${t.ownerPath.nn.text}${if t.ownerSource == t.name then "" else s" (${t.ownerSource})"}"))
      t.model.properties.foreach { p =>
        val e = t.entries.get(p.member)
        val shown =
          if e.read.text == "hidden" && e.write.text == "hidden" && e.read.source == e.write.source then e.read.shown
          else s"read ${e.read.shown}, write ${e.write.shown}"
        lines += (s"${t.name}.${p.name}:" -> shown)
      }
    }
    val all   = lines.result()
    val width = all.iterator.map(_._1.length).maxOption.getOrElse(0) + 1
    all.map((k, v) => k + " " * (width - k.length) + v).mkString("\n")

  def coverage(classes: Iterable[ClassDescriptor[?]]): Seq[Uncovered] =
    classes.iterator.filter(c => tableOf(c) == null)
      .map(c => Uncovered(c, s"${c.name} has no rules: neither it nor a base type has a section (5.7)"))
      .toSeq

private[policy] object Compiled:
  /** `Some(x)` is `x`, `None` is `null`: resolution looks through `Option` once (Prop. 23.3). */
  def unwrap(v: Any): Any = v match
    case s: Some[?] => s.value
    case None       => null
    case other      => other
