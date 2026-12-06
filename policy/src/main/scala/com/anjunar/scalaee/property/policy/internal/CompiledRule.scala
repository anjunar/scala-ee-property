package com.anjunar.scalaee.property.policy.internal

// A rule in the form a session evaluates (docs/policy/ARCHITECTURE.md 5.2, 15.1): a caller rule is a slot of the
// session, the other leaves read the decisions' object, owner and state. Evaluation is three-valued (5.2) and
// allocates nothing (B-PP1): the answers are Ints, the tree is walked by virtual calls.

private[policy] object Answer:
  inline val No   = 0
  inline val Yes  = 1
  /** Depends on a fact that is not loaded (PP2); never returned as a decision (7.3). */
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

  /** Whether the rule reads the object's owner, or the object itself (F14). */
  def readsOwner: Boolean
  def readsObject: Boolean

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

  final class CallerLeaf(val slot: Int, test: Any => Boolean, val text: String) extends CompiledRule:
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

  final class And(left: CompiledRule, right: CompiledRule, val text: String) extends CompiledRule:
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

  final class Or(left: CompiledRule, right: CompiledRule, val text: String) extends CompiledRule:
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

  final class Not(rule: CompiledRule, val text: String) extends CompiledRule:
    def eval(s: SessionImpl, d: DecisionsImpl): Int =
      val a = rule.eval(s, d)
      if a == Open then Open else if a == Yes then No else Yes
    def explain(s: SessionImpl, d: DecisionsImpl, out: StringBuilder): Int =
      val a = rule.explain(s, d, out)
      if a == Open then Open else if a == Yes then No else Yes
    def readsOwner  = rule.readsOwner
    def readsObject = rule.readsObject
