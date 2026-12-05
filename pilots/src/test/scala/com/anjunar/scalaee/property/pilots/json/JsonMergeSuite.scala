package com.anjunar.scalaee.property.pilots.json

import scala.util.Random

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.pilots.model.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection, Type}

/** The JSON pilot's criterion (21, phase 4) on random graphs, on the JVM and Node.js: a merge makes the target's JSON
  * equal to the input, keeps every matched object, and a second merge of the same input changes nothing.
  */
class JsonMergeSuite extends munit.FunSuite:
  private val resolver = PropertyResolver()
  private val mapper   = JsonMapper(resolver)

  private def pick[T](r: Random, xs: Seq[T]): T = xs(r.nextInt(xs.length))

  private def address(r: Random, id: Long): Address =
    val a = Address()
    a.id.set(id); a.street.set(pick(r, Seq("Elm", "Oak", "Main"))); a.city.set(pick(r, Seq("A", "B")))
    a

  private def customer(r: Random): Customer =
    val c = Customer()
    c.id.set(1L)
    c.name.set(pick(r, Seq("Ann", "Bob", "Eve")))
    c.email.set(pick(r, Seq("a@x", "b@x")))
    c.age.set(r.nextInt(3))
    c.vip.set(r.nextBoolean())
    c.phone.set(if r.nextBoolean() then None else Some(pick(r, Seq("1", "2"))))
    c.home.set(address(r, pick(r, Seq(1L, 2L))))
    c.addresses.setAll(r.shuffle((1L to 8L).toVector).take(r.nextInt(6)).map(address(r, _)))
    c.roles.setAll(Role.values.toSeq.filter(_ => r.nextBoolean()))
    c.tags.setAll(Vector.fill(r.nextInt(4))(pick(r, Seq("a", "b", "c"))))
    c.scores.setAll(Seq("x", "y", "z").filter(_ => r.nextBoolean()).map(_ -> r.nextInt(3)))
    c.orders.setAll(r.shuffle((10L to 13L).toVector).take(r.nextInt(3)).map { id =>
      val o = Order()
      o.id.set(id)
      o.status.set(pick(r, Seq("new", "paid")))
      o.lines.setAll(r.shuffle((100L to 105L).toVector).take(r.nextInt(4)).map { lid =>
        val l = OrderLine()
        l.id.set(lid); l.product.set(pick(r, Seq("Pen", "Ink"))); l.quantity.set(1 + r.nextInt(3)); l.cents.set(100L * (1 + r.nextInt(3)))
        l
      })
      o.tags.setAll(Seq("gift", "rush").filter(_ => r.nextBoolean()))
      o.attributes.setAll(Seq("color" -> pick(r, Seq("red", "blue"))).filter(_ => r.nextBoolean()))
      o
    })
    c

  /** Every object of the graph by class and id, for identity checks. */
  private def objects(c: Customer): Map[(String, Long), AnyRef] =
    val addresses = c.addresses.snapshot.map(a => ("Address", a.id.get) -> a)
    val orders    = c.orders.snapshot.map(o => ("Order", o.id.get) -> o)
    val lines     = c.orders.snapshot.flatMap(o => o.lines.snapshot.map(l => (s"Line of ${o.id.get}", l.id.get) -> l))
    (addresses ++ orders ++ lines).toMap

  private def described(t: Type): Option[ClassDescriptor[Any]] = t match
    case Type.Class(sym) => Reflection.registry.bySymbol(sym).collect { case d: ClassDescriptor[?] => d.asInstanceOf[ClassDescriptor[Any]] }
    case _               => None

  /** An invalidation listener on every stable logical property of the graph, found through the engine, so that a
    * property added to the model is covered too (phase 4 review F6); returns the number of observables.
    */
  private def observeAll(target: Any, d: ClassDescriptor[Any], subs: Subscriptions, hit: String => Unit, path: String): Int =
    var n = 0
    for p <- resolver.resolve(d).properties if p.isStable do
      val at = s"$path.${p.name}"
      p match
        case s: LogicalProperty.Scalar[Any] =>
          subs += s.instance(target).onInvalidate(() => hit(at)); n += 1
          described(s.valueType).foreach(e => n += observeAll(s.get(target), e, subs, hit, at))
        case l: LogicalProperty.ListOf[Any] =>
          subs += l.instance(target).onInvalidate(() => hit(at)); n += 1
          described(l.elementType).foreach(e =>
            l.instance(target).snapshot.zipWithIndex.foreach((x, i) => n += observeAll(x, e, subs, hit, s"$at[$i]")))
        case s: LogicalProperty.SetOf[Any] => subs += s.instance(target).onInvalidate(() => hit(at)); n += 1
        case m: LogicalProperty.MapOf[Any] => subs += m.instance(target).onInvalidate(() => hit(at)); n += 1
        case _: LogicalProperty.Plain[Any] => ()
    n

  /** The JSON with the elements of sets and the entries of maps sorted: their order after a merge is the order of
    * insertion, with kept elements first (7.2, 7.5), not the order of the input.
    */
  private def normalised(j: Json, key: String = ""): Json = j match
    case Json.Arr(es) if key == "roles" =>
      Json.Arr(es.sortBy(_.render))
    case Json.Arr(es) => Json.Arr(es.map(normalised(_)))
    case Json.Obj(fs) if key == "scores" || key == "attributes" => Json.Obj(fs.sortBy(_._1))
    case Json.Obj(fs) =>
      val inOrder = fs.exists(_._1 == "lines")
      Json.Obj(fs.map((k, v) => k -> (if k == "tags" && inOrder then Json.Arr(v.asInstanceOf[Json.Arr].elements.sortBy(_.render)) else normalised(v, k))))
    case other => other

  test("a merge makes the JSON equal, keeps matched objects, and a second merge changes nothing (13.3 to 13.6)") {
    var replacedHomes = 0
    var observed      = 0
    val customerClass = Reflection.of[Customer].asInstanceOf[ClassDescriptor[Any]]
    for seed <- 1 to 300 do
      val r      = new Random(seed)
      val target = customer(r)
      val input  = mapper.write(customer(r))
      val before = objects(target)
      val home   = target.home.get
      val result = mapper.merge(target, input)
      assert(result.ok, s"seed $seed: ${result.errors}")
      assertEquals(normalised(mapper.write(target)).render, normalised(input).render, s"seed $seed")
      // Every object whose class and id are still in the graph is the same instance (matched and merged in place).
      for (key, obj) <- objects(target) do before.get(key).foreach(b => assert(b eq obj, s"seed $seed: $key replaced"))
      if !(target.home.get eq home) then replacedHomes += 1
      var hits = Vector.empty[String]
      val subs = Subscriptions()
      observed += observeAll(target, customerClass, subs, at => hits :+= at, "$")
      assert(mapper.merge(target, input).ok)
      assertEquals(hits, Vector.empty, s"seed $seed: a second merge notified")
      subs.close()
    assert(replacedHomes > 0 && replacedHomes < 300, s"both home policies were exercised: $replacedHomes replaced")
    // Every graph has at least the customer's own properties and its home address's.
    assert(observed > 300 * 15, s"listeners on $observed observables")
  }
