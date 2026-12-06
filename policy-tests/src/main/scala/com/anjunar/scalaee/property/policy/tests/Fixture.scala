package com.anjunar.scalaee.property.policy.tests

import java.util.UUID

import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.policy.tests.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.Reflection

/** The conformance program's helpers, as in Property's programs: `=== name` starts a scenario, `ok`/`FAIL` lines check. */
object Out:
  def section(name: String)(body: => Unit): Unit =
    println(s"=== $name")
    body

  def expect(label: String, ok: Boolean): Unit = println(s"${if ok then "ok  " else "FAIL"} $label")

  def attempt(label: String)(body: => Any): Unit =
    try println(s"$label -> ${body}")
    catch
      case e: PolicyException => println(s"$label threw PolicyException:\n${e.getMessage}")
      case e: Exception       => println(s"$label threw ${e.getClass.getSimpleName}: ${e.getMessage}")

/** The objects and callers of the scenarios. Principals are fixed UUIDs, shown by their names. */
object Fixture:
  def uuid(n: Long): UUID = new UUID(0L, n)

  val annId  = uuid(1)
  val bobId  = uuid(2)
  val carlId = uuid(3)
  val daveId = uuid(4)
  private val names = Map(annId -> "ann", bobId -> "bob", carlId -> "carl", daveId -> "dave", uuid(99) -> "admin", uuid(98) -> "operator")

  def nameOf(owner: Any): String = owner match
    case null    => "none"
    case u: UUID => names.getOrElse(u, "another")
    case other   => other.toString

  val anonymous = Caller("anonymous", None)
  val asAnn     = Caller("ann", Some(annId))
  val asBob     = Caller("bob", Some(bobId))
  val asAdmin   = Caller("admin", Some(uuid(99)), Set("Administrator"))
  val asOperator = Caller("operator", Some(uuid(98)), Set("Administrator"), operator = true)
  val callers   = Seq(anonymous, asAnn, asBob, asAdmin, asOperator)

  def user(id: UUID, nick: String, first: String, last: String, birth: String): User =
    val u = User()
    u.id.set(id); u.version.set(1L); u.created.set("2026-01-01")
    u.nickName.set(nick); u.password.set("secret"); u.stamp.set("stamp-" + nick)
    val info = UserInfo()
    info.firstName.set(first); info.lastName.set(last); info.birthDate.set(birth)
    u.info.set(info)
    val address = Address()
    address.street.set(s"$first Street 1"); address.zipCode.set("12345"); address.country.set("DE")
    u.address.set(address)
    val mail = EMail()
    mail.value.set(s"$nick@example.org")
    u.emails.add(mail)
    u

  /** ann, managed by bob, managed by carl; ann has a tag. */
  def graph(): (User, User, User) =
    val ann  = user(annId, "ann", "Ann", "Lee", "1980-02-03")
    val bob  = user(bobId, "bob", "Bob", "Kay", "1975-06-07")
    val carl = user(carlId, "carl", "Carl", "Ng", "1960-10-11")
    ann.manager.set(bob)
    bob.manager.set(carl)
    val tag = Tag()
    tag.label.set("editor")
    ann.tags.add(tag)
    ann.roles.add("Member")
    (ann, bob, carl)

/** What a caller may read of a graph, walked beside the objects with the engine's models and the session's decisions:
  * the pilot's `view` (Prop. 23.5) on the module. A declared reference is entered at its position with its target, as
  * XR-PP1 point 6 asks of the mapper.
  */
final class Viewer(resolver: PropertyResolver):
  def modelOf(value: AnyRef): Option[PropertyModel[Any]] =
    Reflection.ofInstance(value).map(d => resolver.resolve(d).asInstanceOf[PropertyModel[Any]])

  def view(session: PolicySession, root: AnyRef): String =
    val model = modelOf(root).get
    obj(session.root(root, model), model, root, 0)

  private def obj(d: ObjectDecisions, model: PropertyModel[Any], target: AnyRef, depth: Int): String =
    model.properties.filter(p => d.mayRead(p)).map { p =>
      val shown = p match
        case s: LogicalProperty.Scalar[Any] => value(d, p, s.get(target), depth)
        case l: LogicalProperty.ListOf[Any] => l.instance(target).iterator.map(value(d, p, _, depth)).mkString("[", ",", "]")
        case s: LogicalProperty.SetOf[Any]  => s.instance(target).iterator.map(value(d, p, _, depth)).toSeq.sorted.mkString("[", ",", "]")
        case m: LogicalProperty.MapOf[Any]  => m.instance(target).iterator.map((k, v) => s"$k:${value(d, p, v, depth)}").mkString("{", ",", "}")
        case x: LogicalProperty.Plain[Any]  => value(d, p, x.get(target), depth)
      s"${p.name}:$shown"
    }.mkString("{", ",", "}")

  private def value(holder: ObjectDecisions, p: LogicalProperty[?], v: Any, depth: Int): String = v match
    case null       => "null"
    case s: String  => "\"" + s + "\""
    case u: UUID    => Fixture.nameOf(u)
    case Some(x)    => value(holder, p, x, depth)
    case None       => "none"
    case r: Ref[?]  =>
      Ref.target(r) match
        case null   => "ref(not loaded)"
        case target => "ref" + value(holder, p, target, depth)
    case r: AnyRef =>
      modelOf(r) match
        case Some(m) if depth < 4 => obj(holder.nested(p, r, m, State.Existing), m, r, depth + 1)
        case Some(_)              => "..."
        case None                 => r.toString
    case other => other.toString
