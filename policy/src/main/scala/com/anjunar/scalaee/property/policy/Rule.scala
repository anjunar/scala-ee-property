package com.anjunar.scalaee.property.policy

import com.anjunar.scalaee.reflection.Type

/** A rule (docs/policy/ARCHITECTURE.md 5.2): an immutable value of one of the known kinds, or a combination of rules
  * by `&&`, `||` and `!`. `C` is the caller type of the vocabulary object that made it (5.1); the policy's constants,
  * `everyone`, `nobody`, `owner` and `whileNew`, are rules of every caller type.
  *
  * Inside, a session evaluates a rule to yes, no, or open (a fact that is not loaded, 7.3); `&&` and `||`
  * short-circuit, left to right. A leaf has its name; a combination is rendered from its parts (`whileNew || owner`).
  * The name is for the policy's description and for explanations, never for a document (5.2).
  */
sealed abstract class Rule[-C] private[policy] ():
  /** Both rules allow. The right one is not evaluated when the left one refuses. */
  final def &&[D <: C](other: Rule[D]): Rule[D] = new Rule.And[D](this, other)

  /** Either rule allows. The right one is not evaluated when the left one allows. */
  final def ||[D <: C](other: Rule[D]): Rule[D] = new Rule.Or[D](this, other)

  /** The rule refuses. */
  final def unary_! : Rule[C] = new Rule.Not[C](this)

  /** The rule as text: `everyone`, `administrator`, `whileNew || owner`, `!(stored && administrator)`. */
  final def name: String = Rule.render(this, 0)

  override def toString: String = name

object Rule:
  /** Allows always. */
  private[policy] object Everyone extends Rule[Any]

  /** Allows never. */
  private[policy] object Nobody extends Rule[Any]

  /** The caller's principal is the object's owner (5.5); no for an anonymous caller and for an object without owner. */
  private[policy] object Owner extends Rule[Any]

  /** The object is created by this call (5.6). */
  private[policy] object WhileNew extends Rule[Any]

  /** A rule of the caller alone (5.2), evaluated once per session. */
  private[policy] final class Caller[C](val label: String, val test: C => Boolean) extends Rule[C]

  /** A rule that reads the object (5.2): `entity` is the type the function reads, `E` of `test[E]`. */
  private[policy] final class Test[C, E](val label: String, val test: (C, E) => Boolean, val entity: Type) extends Rule[C]

  /** `managed(setting)` (8.2): the owner's sharing of the setting, a fact of the vocabulary (`sharing`). */
  private[policy] final class OnSetting(val setting: Managed, val fact: Fact[?, ?]) extends Rule[Any]

  /** `asks(fact)(question)(decide)` (7.1): a question computed from what the decisions know, the answer from the fact. */
  private[policy] final class Asks[C](val fact: Fact[?, ?], val question: Asked[C, ?] => Option[Any],
                                      val decide: (Asked[C, ?], Option[Any]) => Boolean) extends Rule[C]

  private[policy] final class And[C](val left: Rule[C], val right: Rule[C]) extends Rule[C]
  private[policy] final class Or[C](val left: Rule[C], val right: Rule[C])  extends Rule[C]
  private[policy] final class Not[C](val rule: Rule[C])                     extends Rule[C]

  /** `||` binds weakest, then `&&`, then `!`; parentheses only where the precedence needs them. */
  private def render(rule: Rule[?], context: Int): String = rule match
    case o: Or[?] =>
      val s = render(o.left, 1) + " || " + render(o.right, 1)
      if context > 1 then s"($s)" else s
    case a: And[?] =>
      val s = render(a.left, 2) + " && " + render(a.right, 2)
      if context > 2 then s"($s)" else s
    case n: Not[?]       => "!" + render(n.rule, 3)
    case c: Caller[?]    => c.label
    case t: Test[?, ?]   => t.label
    case m: OnSetting    => if m.setting.public then s"managed(${m.setting.name}, public)" else s"managed(${m.setting.name})"
    case a: Asks[?]      => s"asks(${a.fact.name})"
    case r if r eq Everyone => "everyone"
    case r if r eq Nobody   => "nobody"
    case r if r eq Owner    => "owner"
    case _                  => "whileNew"

  /** Every leaf of `rule`, left to right. */
  private[policy] def leaves(rule: Rule[?]): List[Rule[?]] = rule match
    case a: And[?] => leaves(a.left) ++ leaves(a.right)
    case o: Or[?]  => leaves(o.left) ++ leaves(o.right)
    case n: Not[?] => leaves(n.rule)
    case leaf      => List(leaf)
