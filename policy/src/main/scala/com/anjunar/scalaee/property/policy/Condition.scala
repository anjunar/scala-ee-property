package com.anjunar.scalaee.property.policy

import com.anjunar.scalaee.property.path.PropertyPath

/** The rows of the root type `E` on which a caller may read or write a property (docs/policy/ARCHITECTURE.md 9): a rule's
  * second evaluation, in a form a database can evaluate. `session.condition(path)` builds it from the types along the
  * path, with no object and no query (9.1). Immutable.
  *
  * Every node is two-valued: true or false on every row, also where a column it reads is `NULL` (9.2). An adapter
  * writes each node so that its database's unknown is false before it negates. `Opaque` is a rule without a form for a
  * database; it is never a yes: a consumer uses a condition that `isExact`, or its `strict` form, and never drops an
  * opaque part.
  */
enum Condition[E]:
  /** Every row. */
  case Always()

  /** No row. */
  case Never()

  /** The row's owner, read along `owner` from the root, is `principal`, a value of the policy's principal type. A row
    * whose owner path yields no value has no owner (F16).
    */
  case OwnerIs(owner: PropertyPath[E, ?], principal: Any)

  /** Rows 1, 4 and 5 of 8.2: the row has an owner (read along `owner`); and a sharing of `setting` is stored for that
    * owner and is for everyone or names `viewer`, or none is stored and the setting is public. Without a viewer, "names
    * the viewer" is false. The owner's own case is the separate `OwnerIs`.
    */
  case Shared(owner: PropertyPath[E, ?], setting: Managed, viewer: Option[Any])

  /** Every part holds; the empty conjunction is `Always`. */
  case And(parts: Seq[Condition[E]])

  /** Some part holds; the empty disjunction is `Never`. */
  case Or(parts: Seq[Condition[E]])

  /** The part does not hold. */
  case Not(part: Condition[E])

  /** A rule a database cannot evaluate: a `test`, an `asks`, or a limit of 9.1; `rule` says which. */
  case Opaque(rule: String)

  import Condition.{And, Not, Opaque, Or}

  /** Both hold, simplified as `session.condition` simplifies (9.2). */
  def &&(other: Condition[E]): Condition[E] = Condition.and(Seq(this, other))

  /** Either holds, simplified. */
  def ||(other: Condition[E]): Condition[E] = Condition.or(Seq(this, other))

  /** The condition does not hold, simplified. */
  def unary_! : Condition[E] = Condition.not(this)

  /** Whether the condition contains nothing opaque: it then selects exactly the rows the decisions admit (9.5). */
  def isExact: Boolean = this match
    case Opaque(_)  => false
    case And(parts) => parts.forall(_.isExact)
    case Or(parts)  => parts.forall(_.isExact)
    case Not(part)  => part.isExact
    case _          => true

  /** The condition with every opaque part replaced by the answer that admits fewer rows of the whole, by polarity:
    * `Never` below an even number of `Not`s (none included), `Always` below an odd number (9.2, F15). It admits only rows
    * the rule certainly admits, and it is exact.
    */
  def strict: Condition[E] = Condition.strictOf(this, negated = false)

  /** The condition as text, for logs and tests: `owner(User.id) = ann || shared(User.id, lastName, ann)`. `show`
    * renders a principal.
    */
  def render(show: Any => String): String = Condition.render(this, show, 0)

  /** `render` with each principal's `toString`. */
  def render: String = render((p: Any) => String.valueOf(p))

object Condition:
  /** The conjunction of `parts`, simplified (9.2): nested conjunctions are flattened, `Always` and repeated parts are
    * dropped, a `Never` ends it; no part left is `Always`, one part is itself.
    */
  def and[E](parts: Seq[Condition[E]]): Condition[E] = combine(parts, conjunction = true)

  /** The disjunction of `parts`, simplified: nested disjunctions are flattened, `Never` and repeated parts are dropped,
    * an `Always` ends it; no part left is `Never`, one part is itself.
    */
  def or[E](parts: Seq[Condition[E]]): Condition[E] = combine(parts, conjunction = false)

  /** The negation of `c`, simplified: `Always` and `Never` swap, a double negation is its part. */
  def not[E](c: Condition[E]): Condition[E] = c match
    case Always()  => Never()
    case Never()   => Always()
    case Not(part) => part
    case other     => Not(other)

  private def combine[E](parts: Seq[Condition[E]], conjunction: Boolean): Condition[E] =
    val out  = Vector.newBuilder[Condition[E]]
    var seen = Vector.empty[Condition[E]]
    var ends = false
    def add(c: Condition[E]): Unit =
      if !ends then
        c match
          case Always() => if !conjunction then ends = true
          case Never()  => if conjunction then ends = true
          case And(ps) if conjunction  => ps.foreach(add)
          case Or(ps) if !conjunction  => ps.foreach(add)
          case other =>
            if !seen.contains(other) then
              seen :+= other
              out += other
    parts.foreach(add)
    if ends then (if conjunction then Never() else Always())
    else
      val kept = out.result()
      kept.size match
        case 0 => if conjunction then Always() else Never()
        case 1 => kept.head
        case _ => if conjunction then And(kept) else Or(kept)

  private[policy] def strictOf[E](c: Condition[E], negated: Boolean): Condition[E] = c match
    case Opaque(_)  => if negated then Always() else Never()
    case Not(part)  => not(strictOf(part, !negated))
    case And(parts) => and(parts.map(strictOf(_, negated)))
    case Or(parts)  => or(parts.map(strictOf(_, negated)))
    case other      => other

  /** `||` binds weakest, then `&&`, then `!`; parentheses only where the precedence needs them, as `Rule.name` does, and
    * around a comparison below a `!`: `!(owner(Note.authorId) = ann)`.
    */
  private def render[E](c: Condition[E], show: Any => String, context: Int): String = c match
    case Always()           => "always"
    case Never()            => "never"
    case OwnerIs(owner, p) =>
      val s = s"owner(${owner.render}) = ${show(p)}"
      if context > 2 then s"($s)" else s
    case Shared(owner, s, v) =>
      s"shared(${owner.render}, ${s.name}${if s.public then ", public" else ""}, ${v.fold("anonymous")(show)})"
    case Opaque(rule) => s"opaque($rule)"
    case Or(parts) =>
      val s = parts.map(render(_, show, 1)).mkString(" || ")
      if context > 1 then s"($s)" else s
    case And(parts) =>
      val s = parts.map(render(_, show, 2)).mkString(" && ")
      if context > 2 then s"($s)" else s
    case Not(part) => "!" + render(part, show, 3)
