package com.anjunar.scalaee.property.policy

import scala.annotation.targetName
import scala.compiletime.{codeOf, error}

import com.anjunar.scalaee.property.{Property, ReadOnlyProperty}
import com.anjunar.scalaee.property.path.PathCapture
import com.anjunar.scalaee.reflection.TypeToken

/** The application's vocabulary of rules (docs/policy/ARCHITECTURE.md 5.1): an object that fixes the caller type `C`
  * and the principal type `K` once, says what a caller's principal is, and holds the application's caller rules. Its
  * members are the rules and the operators of a section, so that `import Access.*` brings all of them:
  *
  * {{{
  * object Access extends PolicyDsl[Caller, UUID]:
  *   def principal(caller: Caller): Option[UUID] = caller.user
  *   val administrator = caller("administrator")(_.roles("Administrator"))
  *
  * import Access.*
  * val users = rules[User] { u =>
  *   ownedBy(u.id)
  *   readable(u.nickName); writable(u.nickName, whileNew || owner)
  *   readable(u.emails, owner || administrator)
  *   hidden(u.locked)
  * }
  * }}}
  *
  * The operators are inline and capture their paths with Property's capture protocol (Prop. 23.3): a path starts at the
  * section's parameter, a grant names one property of the section's type, `ownedBy` a path that ends at `K`.
  */
trait PolicyDsl[C, K]:
  /** The caller's principal; `None` for an anonymous caller. Principals are compared with `==` (5.1). */
  def principal(caller: C): Option[K]

  // ---------------------------------------------------------------------------------------------------------------
  // Rules (5.2)

  /** Allows always. */
  final val everyone: Rule[C] = Rule.Everyone

  /** Allows never. */
  final val nobody: Rule[C] = Rule.Nobody

  /** The caller's principal is the object's owner (5.5). No for an anonymous caller and for an object without owner. */
  final val owner: Rule[C] = Rule.Owner

  /** The object is created by this call (5.6). */
  final val whileNew: Rule[C] = Rule.WhileNew

  /** A rule of the caller alone, evaluated once per session: `caller("administrator")(_.roles("Administrator"))`. The
    * function must be pure, must not load and must not block (14.2).
    */
  final def caller(name: String)(test: C => Boolean): Rule[C] =
    require(name.nonEmpty, "[scala-ee-property-policy] a caller rule needs a name")
    new Rule.Caller[C](name, test)

  /** A rule that reads the object, typed by the class it reads: `test[MailTemplate]("stored")((_, t) => !t.builtIn.get)`.
    * It may be granted on a property of `E` or of a subtype; anything else fails when the policy is built. On an object
    * that does not exist yet it is no, without calling the function (5.2, F17).
    */
  final def test[E](name: String)(test: (C, E) => Boolean)(using entity: TypeToken[E]): Rule[C] =
    require(name.nonEmpty, "[scala-ee-property-policy] a test rule needs a name")
    new Rule.Test[C, E](name, test, entity.tpe)

  /** The owners' sharings (8.1): the data `managed` reads, one fact per vocabulary. Its loader is the store's (8.3):
    * `policy.session(caller).using(Access.sharing, store)`.
    */
  final val sharing: Fact[SharingKey[K], Sharing[K]] = Fact("sharing")

  /** The owner's sharing of `setting` admits the caller (8.2): no on an object that does not exist before the call (new,
    * or not yet constructed) and on one without an owner; yes for the owner, without reading the fact; no for an anonymous caller where the setting is not
    * public; otherwise the stored sharing decides, or the setting's default where the owner has not decided.
    */
  final def managed(setting: Managed): Rule[C] = new Rule.OnSetting(setting, sharing)

  /** A rule on a fact of the application's own (7.1): `question` says what it asks, from the caller, the owner, the
    * object and the property's name, and `decide` what the answer means; a question without data is `None`, and so is
    * the answer where `question` asks nothing. It is no on an object that does not exist before the call, new or not
    * yet constructed, without calling either function: its owner may come from the document (5.2, 7.2). Both functions must be pure and must not load (14.2).
    */
  final def asks[Q, A](fact: Fact[Q, A])(question: Asked[C, K] => Option[Q])(decide: (Asked[C, K], Option[A]) => Boolean): Rule[C] =
    new Rule.Asks[C](fact, question.asInstanceOf[Asked[C, ?] => Option[Any]],
      decide.asInstanceOf[(Asked[C, ?], Option[Any]) => Boolean])

  // ---------------------------------------------------------------------------------------------------------------
  // Sections and grants (5.3)

  /** The rules of the type `E`: `rules[User] { u => … }`. The lambda's parameter is no object; it is the root of the
    * paths the operators name, and any other use of it fails to compile (Prop. 23.3).
    */
  inline def rules[E](inline body: E => Grants ?=> Unit)(using root: TypeToken[E]): TypeRules[C, K] =
    val grants = Grants.start(this, root)
    PathCapture.rooted1[E, Grants ?=> Unit](body)(using grants)
    grants.section[C, K]

  /** May be read by everyone. */
  inline def readable[T](inline p: ReadOnlyProperty[T])(using g: Grants): Unit = g.read(PathCapture.path[T](p), everyone)

  /** May be read where `rule` allows. */
  inline def readable[T](inline p: ReadOnlyProperty[T], rule: Rule[C])(using g: Grants): Unit = g.read(PathCapture.path[T](p), rule)

  /** A plain member or a collection, read by everyone. */
  inline def readable[V](inline p: V)(using g: Grants): Unit = g.read(PathCapture.path[V](p), everyone)

  /** A plain member or a collection, read where `rule` allows. */
  inline def readable[V](inline p: V, rule: Rule[C])(using g: Grants): Unit = g.read(PathCapture.path[V](p), rule)

  /** May be written by everyone. */
  inline def writable[T](inline p: Property[T])(using g: Grants): Unit = g.write(PathCapture.path[T](p), everyone)

  /** May be written where `rule` allows. */
  inline def writable[T](inline p: Property[T], rule: Rule[C])(using g: Grants): Unit = g.write(PathCapture.path[T](p), rule)

  // Without these two, `writable(u.score)` on a holder declared read-only would pick the overload for plain members
  // and fail the exact type check with a message about types (the pilot's finding, Prop. 23.5).
  inline def writable[T](inline p: ReadOnlyProperty[T])(using g: Grants): Unit =
    error("[scala-ee-property-policy] writable needs a writable Property; this holder is declared read-only: " + codeOf(p))

  inline def writable[T](inline p: ReadOnlyProperty[T], rule: Rule[C])(using g: Grants): Unit =
    error("[scala-ee-property-policy] writable needs a writable Property; this holder is declared read-only: " + codeOf(p))

  /** A plain member or a collection, written by everyone; a plain member that cannot be written fails the build. */
  inline def writable[V](inline p: V)(using g: Grants): Unit = g.write(PathCapture.path[V](p), everyone)

  /** A plain member or a collection, written where `rule` allows. */
  inline def writable[V](inline p: V, rule: Rule[C])(using g: Grants): Unit = g.write(PathCapture.path[V](p), rule)

  /** Decided: nobody reads or writes it (5.3). */
  inline def hidden[T](inline p: ReadOnlyProperty[T])(using g: Grants): Unit = g.hide(PathCapture.path[T](p))

  /** A plain member or a collection, decided: nobody reads or writes it. */
  inline def hidden[V](inline p: V)(using g: Grants): Unit = g.hide(PathCapture.path[V](p))

  /** The rules of the properties this type declares itself that have no entry (5.3). Only a default that states both
    * accesses decides a property by itself; one that states one access completes properties decided otherwise (5.7).
    */
  final def default(read: Rule[C] | Null = null, write: Rule[C] | Null = null)(using g: Grants): Unit =
    g.default(read, write)

  // The path to the principal an object of this type belongs to (5.5): through scalar holders, plain members and
  // `Option`, ending at `K` or `Option[K]`. Anything else is a compile error with the policy's message (F21).

  /** `ownedBy(u.id)`, `ownedBy(c.buyer.get.id)`: a holder of the principal. */
  @targetName("ownedByHolder")
  inline def ownedBy(inline p: ReadOnlyProperty[K])(using g: Grants): Unit = g.ownedBy(PathCapture.path[K](p))

  /** A holder of an optional principal. */
  @targetName("ownedByOptionalHolder")
  inline def ownedBy(inline p: ReadOnlyProperty[Option[K]])(using g: Grants): Unit = g.ownedBy(PathCapture.path[Option[K]](p))

  /** A plain member that is the principal. */
  @targetName("ownedByMember")
  inline def ownedBy(inline p: K)(using g: Grants): Unit = g.ownedBy(PathCapture.path[K](p))

  /** A plain member that is an optional principal. */
  @targetName("ownedByOptionalMember")
  inline def ownedBy(inline p: Option[K])(using g: Grants): Unit = g.ownedBy(PathCapture.path[Option[K]](p))

  @targetName("ownedByOther")
  inline def ownedBy[T](inline p: T)(using g: Grants): Unit =
    error("[scala-ee-property-policy] ownedBy needs a path that ends at the vocabulary's principal type or an Option of it: " + codeOf(p))
