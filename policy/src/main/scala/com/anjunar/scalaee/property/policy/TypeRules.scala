package com.anjunar.scalaee.property.policy

import scala.collection.mutable.ListBuffer

import com.anjunar.scalaee.property.path.{Captured, PropertyPath}
import com.anjunar.scalaee.reflection.TypeToken

/** The rules written for one type (docs/policy/ARCHITECTURE.md 5.3): its grants as paths from it, its `default` and its
  * `ownedBy`, unchecked until `Policy.build` resolves them. A section is tied to the vocabulary object it was written
  * with, by its type arguments and, when the policy is built, by identity (F21).
  */
final class TypeRules[C, K] private[policy] (
    private[policy] val vocabulary: AnyRef,
    /** The type the section is written for: `rules[User]` has `User`. */
    val root: TypeToken[?],
    private[policy] val grants: List[Grant],
    private[policy] val owners: List[PropertyPath[?, ?]],
    private[policy] val defaults: List[DefaultGrant]
):
  override def toString: String = s"rules[${root.tpe.show}]"

/** What a grant says about one access, or about both (`hidden`). */
private[policy] enum GrantKind:
  case Read, Write, Hidden

/** One operator of a section: the property's path from the section's type, and the rule (`nobody` for `hidden`). */
private[policy] final class Grant(val kind: GrantKind, val path: PropertyPath[?, ?], val rule: Rule[?])

/** One `default(read = …, write = …)`; an access it does not state is `None`. */
private[policy] final class DefaultGrant(val read: Option[Rule[?]], val write: Option[Rule[?]])

/** What one `rules[E] { … }` collects (5.3). `rules` makes it and passes it to the operators as a context parameter;
  * application code names it only in the signature of a generic helper. Its methods are called by the vocabulary's
  * inline operators. One per evaluation of a section; not shared.
  */
final class Grants private (vocabulary: AnyRef, root: TypeToken[?]):
  private val grants   = ListBuffer.empty[Grant]
  private val owners   = ListBuffer.empty[PropertyPath[?, ?]]
  private val defaults = ListBuffer.empty[DefaultGrant]

  /** `readable(p, rule)`. */
  def read(property: Captured[?], rule: Rule[?]): Unit = grants += Grant(GrantKind.Read, property.path, rule)

  /** `writable(p, rule)`. */
  def write(property: Captured[?], rule: Rule[?]): Unit = grants += Grant(GrantKind.Write, property.path, rule)

  /** `hidden(p)`. */
  def hide(property: Captured[?]): Unit = grants += Grant(GrantKind.Hidden, property.path, Rule.Nobody)

  /** `ownedBy(p)`. */
  def ownedBy(path: Captured[?]): Unit = owners += path.path

  /** `default(read = r, write = w)`; `null` for an access the default does not state. */
  def default(read: Rule[?] | Null, write: Rule[?] | Null): Unit =
    defaults += DefaultGrant(Option(read).map(_.asInstanceOf[Rule[?]]), Option(write).map(_.asInstanceOf[Rule[?]]))

  /** The section, once the body has run. */
  def section[C, K]: TypeRules[C, K] = new TypeRules[C, K](vocabulary, root, grants.toList, owners.toList, defaults.toList)

object Grants:
  /** The collector of one evaluation of `rules[E]`; called by `PolicyDsl.rules`. */
  def start(vocabulary: PolicyDsl[?, ?], root: TypeToken[?]): Grants = new Grants(vocabulary, root)
