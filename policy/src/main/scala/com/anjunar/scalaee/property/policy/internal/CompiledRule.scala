package com.anjunar.scalaee.property.policy.internal

// A rule in the form a session evaluates (docs/policy/ARCHITECTURE.md 5.2, 15.1): a caller rule is a slot of the
// session, the other leaves read the decisions' object, owner and state. Evaluation is three-valued (5.2) and
// allocates nothing (B-PP1): the answers are Ints, the tree is walked by virtual calls.

import com.anjunar.scalaee.property.policy.{Managed, Sharing, SharingKey}

private[policy] object Answer:
  inline val No   = 0
  inline val Yes  = 1
  /** Depends on a fact that is not loaded; never returned as a decision (7.3). */
  inline val Open = 2

  def show(a: Int): String = a match
    case Yes => "yes"
    case No  => "no"
    case _   => "open"

private[policy] sealed abstract class CompiledRule:
  def eval(s: SessionImpl, d: DecisionsImpl): Int

  /** The same evaluation, writing each evaluated leaf with its answer into `out` (6.3). */
  def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int

  /** The rule as text, as `Rule.name` renders it. */
  def text: String

  /** Whether the rule reads the object's owner, the object itself, or a fact (F14). */
  def readsOwner: Boolean
  def readsObject: Boolean
  def readsFact: Boolean = false

private[policy] object CompiledRule:
  import Answer.*

  private def note(out: StringBuilder, s: String): Unit =
    if out.nonEmpty then out.append("; ")
    out.append(s)

  final class Const(val answer: Int, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int = answer
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      note(out, s"$text: ${show(answer)}"); answer
    def readsOwner  = false
    def readsObject = false

  final class CallerLeaf(val slot: Int, val test: Any => Boolean, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int = s.callerAnswer(slot, test)
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = eval(s, d); note(out, s"$text: ${show(a)}"); a
    def readsOwner  = false
    def readsObject = false

  object OwnerLeaf extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val p = s.principal
      val o = d.owner
      if p == null || o == null then No else if p == o then Yes else No
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = eval(s, d)
      val why =
        if s.principal == null then " (an anonymous caller)"
        else if d.owner == null then " (the object has no owner)"
        else if a == No then " (the caller is not the object's owner)"
        else ""
      note(out, s"owner: ${show(a)}$why"); a
    def text        = "owner"
    def readsOwner  = true
    def readsObject = false

  object NewLeaf extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int = if d.isNew then Yes else No
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = eval(s, d); note(out, s"whileNew: ${show(a)} (${if d.isNew then "a new object" else "an existing object"})"); a
    def text        = "whileNew"
    def readsOwner  = false
    def readsObject = false

  /** A `test`: no on an object that does not exist yet, without calling the function (F17). */
  final class TestLeaf(test: (Any, Any) => Boolean, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val t = d.target
      if t == null then No else if test(s.caller, t) then Yes else No
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = eval(s, d)
      note(out, s"$text: ${show(a)}${if d.target == null then " (the object does not exist yet; the function is not called)" else ""}")
      a
    def readsOwner  = false
    def readsObject = true

  /** `managed(setting)`, the table of 8.2 row by row: rows 0 to 3 read no fact; a sharing is found by owner and setting
    * name without allocating (A-PP4).
    */
  final class SettingLeaf(slot: Int, val setting: Managed, val text: String) extends CompiledRule:
    private val name   = setting.name
    private val public = setting.public

    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      if d.isNew || d.target == null then No // 0: the object does not exist before the call (`instance == null` today)
      else
        val o = d.owner
        if o == null then No // 1: no owner
        else
          val p = s.principal
          if p != null && p == o then Yes // 2: the owner
          else if p == null && !public then No // 3: an anonymous caller, a setting that is not public
          else
            val answer = s.sharingAnswer(slot, o, name)
            if answer == null then s.missingSharing(slot, o, name)
            else if answer eq FactTable.NoData then (if public then Yes else No) // 4: not decided, the default
            else
              val sharing = answer.asInstanceOf[Sharing[Any]]
              if sharing.everyone || (p != null && sharing.principals.contains(p)) then Yes else No // 5

    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = eval(s, d)
      val why =
        if d.isNew || d.target == null then "the object does not exist before the call; the fact is not read"
        else if d.owner == null then "the object has no owner"
        else if s.principal != null && s.principal == d.owner then "the caller is the owner"
        else if s.principal == null && !public then "an anonymous caller, and the setting is not public"
        else
          val answer = s.sharingAnswer(slot, d.owner, name)
          if answer == null then s"the fact ${s.compiled.facts(slot).name} is not loaded for ${SharingKey(d.owner, name)}"
          else if answer eq FactTable.NoData then s"the owner has not decided; the default is ${if public then "public" else "private"}"
          else if answer.asInstanceOf[Sharing[Any]].everyone then "shared with everyone"
          else if a == Yes then "shared with this caller"
          else "not shared with this caller"
      note(out, s"$text: ${show(a)} ($why)")
      a
    def readsOwner          = true
    def readsObject         = false
    override def readsFact  = true

  /** `asks(fact)(question)(decide)` (7.1): no on an object that does not exist before the call, new or not yet
    * constructed, without calling either function: its owner may come from the document, so no `prepare` can know the
    * question (5.2, 7.2).
    */
  final class AsksLeaf(slot: Int, question: Any => Option[Any], decide: (Any, Option[Any]) => Boolean, val text: String)
      extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val t = d.target
      if d.isNew || t == null then No
      else
        val asked = s.asked(d, t.nn)
        question(asked) match
          case None => if decide(asked, None) then Yes else No
          case Some(q) =>
            val answer = s.factAnswer(slot, q)
            if answer == null then s.missingFact(slot, q)
            else if answer eq FactTable.NoData then (if decide(asked, None) then Yes else No)
            else if decide(asked, Some(answer)) then Yes
            else No

    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = eval(s, d)
      val why =
        if d.isNew || d.target == null then " (the object does not exist before the call; the functions are not called)"
        else if a == Open then s" (the fact ${s.compiled.facts(slot).name} is not loaded for ${s.lastMissing})"
        else ""
      note(out, s"$text: ${show(a)}$why")
      a
    def readsOwner         = true
    def readsObject        = true
    override def readsFact = true

  final class And(val left: CompiledRule, val right: CompiledRule, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val l = left.eval(s, d)
      if l == No then No
      else
        val r = right.eval(s, d)
        if r == No then No else if l == Yes && r == Yes then Yes else Open
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val l = left.explain(s, d, out)
      if l == No then { note(out, s"${right.text}: not evaluated"); No }
      else
        val r = right.explain(s, d, out)
        if r == No then No else if l == Yes && r == Yes then Yes else Open
    def readsOwner  = left.readsOwner || right.readsOwner
    def readsObject = left.readsObject || right.readsObject
    override def readsFact = left.readsFact || right.readsFact

  final class Or(val left: CompiledRule, val right: CompiledRule, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val l = left.eval(s, d)
      if l == Yes then Yes
      else
        val r = right.eval(s, d)
        if r == Yes then Yes else if l == No && r == No then No else Open
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val l = left.explain(s, d, out)
      if l == Yes then { note(out, s"${right.text}: not evaluated"); Yes }
      else
        val r = right.explain(s, d, out)
        if r == Yes then Yes else if l == No && r == No then No else Open
    def readsOwner  = left.readsOwner || right.readsOwner
    def readsObject = left.readsObject || right.readsObject
    override def readsFact = left.readsFact || right.readsFact

  final class Not(val rule: CompiledRule, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val a = rule.eval(s, d)
      if a == Open then Open else if a == Yes then No else Yes
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = rule.explain(s, d, out)
      if a == Open then Open else if a == Yes then No else Yes
    def readsOwner  = rule.readsOwner
    def readsObject = rule.readsObject
    override def readsFact = rule.readsFact
