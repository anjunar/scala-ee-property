package com.anjunar.scalaee.property.path

import com.anjunar.scalaee.property.path.PathStep.{Element, Key, Member, Value}
import com.anjunar.scalaee.property.path.model.*
import com.anjunar.scalaee.reflection.TypeToken

import scala.compiletime.testing.typeCheckErrors

/** The selector over plain classes, without the core (docs/ARCHITECTURE.md 23.3, 23.4; criteria (1), (3), (4) of 23.10).
  * The holders' rows of 23.3's table need the core and are tested in the engine's tests.
  */
class PropertyPathSuite extends munit.FunSuite:
  private def steps(p: PropertyPath[?, ?]): List[PathStep] = p.steps.toList

  // A path over a type parameter with an upper bound, through a TypeToken in scope (23.5).
  private def namePath[T <: Named](using TypeToken[T]): PropertyPath[T, String] = PropertyPath[T](_.name)
  private def idPath[T <: Base: TypeToken]: PropertyPath[T, Long]               = PropertyPath[T](_.id)

  // A consumer's API with a variable number of selectors, forwarded to the path artifact (23.4).
  private inline def projection[E](inline selectors: (E => Any)*)(using TypeToken[E]): Seq[PropertyPath[E, ?]] =
    PropertyPath.all[E](selectors*)

  test("members, Option and the closed table give the expected steps and V (23.3)") {
    // Each ascription states the V the transparent macro must compute; a wrong V does not compile.
    val cases: List[(PropertyPath[Customer, ?], List[PathStep])] = List(
      (PropertyPath[Customer](_.name): PropertyPath[Customer, String])                  -> List(Member("name")),
      (PropertyPath[Customer](_.nick): PropertyPath[Customer, String])                  -> List(Member("nick")),
      (PropertyPath[Customer](_.id): PropertyPath[Customer, Long])                      -> List(Member("id")),
      (PropertyPath[Customer](_.label): PropertyPath[Customer, String])                 -> List(Member("label")),
      (PropertyPath[Customer](_.home): PropertyPath[Customer, Address])                 -> List(Member("home")),
      (PropertyPath[Customer](_.home.city): PropertyPath[Customer, String])             -> List(Member("home"), Member("city")),
      (PropertyPath[Customer](_.billing): PropertyPath[Customer, Option[Address]])      -> List(Member("billing")),
      (PropertyPath[Customer](_.billing.get.street): PropertyPath[Customer, String])    -> List(Member("billing"), Member("street")),
      (PropertyPath[Customer](_.manager.get.manager.get.name): PropertyPath[Customer, String]) ->
        List(Member("manager"), Member("manager"), Member("name")),
      (PropertyPath[Customer](_.addresses): PropertyPath[Customer, List[Address]])      -> List(Member("addresses")),
      (PropertyPath[Customer](_.addresses.each): PropertyPath[Customer, Address])       -> List(Member("addresses"), Element),
      (PropertyPath[Customer](_.addresses.each.city): PropertyPath[Customer, String])   -> List(Member("addresses"), Element, Member("city")),
      (PropertyPath[Customer](_.stops.each.get.city): PropertyPath[Customer, String])   -> List(Member("stops"), Element, Member("city")),
      (PropertyPath[Customer](_.vector.each.city): PropertyPath[Customer, String])      -> List(Member("vector"), Element, Member("city")),
      (PropertyPath[Customer](_.seq.each.city): PropertyPath[Customer, String])         -> List(Member("seq"), Element, Member("city")),
      (PropertyPath[Customer](_.indexed.each.city): PropertyPath[Customer, String])     -> List(Member("indexed"), Element, Member("city")),
      (PropertyPath[Customer](_.iterable.each.city): PropertyPath[Customer, String])    -> List(Member("iterable"), Element, Member("city")),
      (PropertyPath[Customer](_.general.each.city): PropertyPath[Customer, String])     -> List(Member("general"), Element, Member("city")),
      (PropertyPath[Customer](_.roles.each): PropertyPath[Customer, String])            -> List(Member("roles"), Element),
      (PropertyPath[Customer](_.generalSet.each): PropertyPath[Customer, String])       -> List(Member("generalSet"), Element),
      (PropertyPath[Customer](_.byCode.eachKey): PropertyPath[Customer, Int])           -> List(Member("byCode"), Key),
      (PropertyPath[Customer](_.byCode.eachValue.city): PropertyPath[Customer, String]) -> List(Member("byCode"), Value, Member("city")),
      (PropertyPath[Customer](_.generalMap.eachValue): PropertyPath[Customer, Address]) -> List(Member("generalMap"), Value),
      (PropertyPath[Customer](_.legacy.each.city): PropertyPath[Customer, String])      -> List(Member("legacy"), Element, Member("city")),
      (PropertyPath[Customer](_.collection.each): PropertyPath[Customer, Address])      -> List(Member("collection"), Element),
      (PropertyPath[Customer](_.javaSet.each): PropertyPath[Customer, String])          -> List(Member("javaSet"), Element),
      (PropertyPath[Customer](_.sorted.each): PropertyPath[Customer, String])           -> List(Member("sorted"), Element),
      (PropertyPath[Customer](_.javaMap.eachKey): PropertyPath[Customer, String])       -> List(Member("javaMap"), Key),
      (PropertyPath[Customer](_.javaMap.eachValue.street): PropertyPath[Customer, String]) ->
        List(Member("javaMap"), Value, Member("street")),
      // A type a path cannot step into still ends one: its declared type is V (23.3).
      (PropertyPath[Customer](_.buffer): PropertyPath[Customer, scala.collection.mutable.ArrayBuffer[Address]]) -> List(Member("buffer")),
      (PropertyPath[Customer](_.some): PropertyPath[Customer, Some[Address]])           -> List(Member("some")),
      (PropertyPath[Customer](_.maybe): PropertyPath[Customer, Address | Null])         -> List(Member("maybe")),
      (PropertyPath[Customer](c => c): PropertyPath[Customer, Customer])                -> Nil
    )
    cases.foreach((path, expected) => assertEquals(steps(path), expected, path.render))
  }

  test("generic roots: applied, a TypeToken in scope, a bounded type parameter (23.3, 23.5)") {
    val content = PropertyPath[Box[Address]](_.content.city): PropertyPath[Box[Address], String]
    assertEquals(steps(content), List(Member("content"), Member("city")))
    val nested = PropertyPath[Shelf](_.boxes.each.content.home.city): PropertyPath[Shelf, String]
    assertEquals(steps(nested), List(Member("boxes"), Element, Member("content"), Member("home"), Member("city")))
    assertEquals(steps(PropertyPath[Shelf](_.box.content.street)), List(Member("box"), Member("content"), Member("street")))
    // The helper's path is the path written at the call site: same root type, same steps (criterion 4).
    assertEquals(namePath[Customer], PropertyPath[Customer](_.name))
    assertEquals(namePath[Customer].hashCode, PropertyPath[Customer](_.name).hashCode)
    assertEquals(idPath[Customer], PropertyPath[Customer](_.id))
    assertNotEquals(PropertyPath[Box[Address]](_.content), PropertyPath[Box[Customer]](_.content): PropertyPath[?, ?])
  }

  test("all, root, fromSteps and composition (23.4)") {
    val several = projection[Customer](_.name, _.home.city, _.addresses.each.street)
    assertEquals(several.map(steps), List(List(Member("name")), List(Member("home"), Member("city")),
      List(Member("addresses"), Element, Member("street"))))
    val root = PropertyPath.root[Customer]
    assertEquals(steps(root), Nil)
    assertEquals(root, PropertyPath[Customer](c => c))
    val street = PropertyPath[Customer](_.home.street)
    assertEquals(PropertyPath[Customer](_.home) / PropertyPath[Address](_.street), street)
    assertEquals(root / street, street)
    assertEquals(PropertyPath.fromSteps(summon[TypeToken[Customer]], Member("home"), Member("street")), street: PropertyPath[?, ?])
    assertEquals(PropertyPath.fromSteps(summon[TypeToken[Customer]], Member("home"), Member("street")).hashCode, street.hashCode)
    assertNotEquals(PropertyPath[Customer](_.home.city), street: PropertyPath[?, ?])
    assertNotEquals(PropertyPath[Address](_.street), PropertyPath[Customer](_.name): PropertyPath[?, ?])
  }

  test("render names the root as Reflection shows its type, then the steps (23.4)") {
    val root = summon[TypeToken[Customer]].tpe.show
    assertEquals(PropertyPath[Customer](_.addresses.each.city).render, s"$root.addresses[*].city")
    assertEquals(PropertyPath[Customer](_.byCode.eachKey).render, s"$root.byCode{key}")
    assertEquals(PropertyPath[Customer](_.javaMap.eachValue.street).render, s"$root.javaMap{value}.street")
    assertEquals(PropertyPath.root[Customer].render, root)
    assertEquals(PropertyPath[Customer](_.name).toString, s"$root.name")
  }

  /** The messages of the type checker for `code`, distinct, first lines only. */
  private inline def rejected(inline code: String): List[String] =
    typeCheckErrors(code).map(_.message.linesIterator.next()).distinct

  private def assertRejected(errors: List[String], expected: String)(using munit.Location): Unit =
    assert(errors.exists(_.contains(expected)), s"expected an error containing \"$expected\", got: ${errors.mkString(" | ")}")

  test("rejections on plain types, each with its message (criterion 3)") {
    assertRejected(rejected("PropertyPath[Customer](_.name): PropertyPath[Customer, Int]"), "Found:")
    assertRejected(rejected("PropertyPath[Customer](_.billing.isEmpty)"), "`isEmpty` is a member of scala.Option[")
    assertRejected(rejected("PropertyPath[Customer](_.billing.get)"), "a path cannot end with .get on an Option")
    assertRejected(rejected("PropertyPath[Customer](_.stops.each.get)"), "a path cannot end with .get on an Option")
    assertRejected(rejected("PropertyPath[Customer](_.addresses.size)"), "a path walks into its elements with .each")
    assertRejected(rejected("PropertyPath[Customer](_.roles.size)"), "a path walks into its elements with .each")
    assertRejected(rejected("PropertyPath[Customer](_.legacy.isEmpty)"), "a path walks into its elements with .each")
    assertRejected(rejected("PropertyPath[Customer](_.byCode.size)"), "a path walks into its entries with .eachKey or .eachValue")
    assertRejected(rejected("PropertyPath[Customer](_.name.length)"), "a standard library type, which Reflection does not describe")
    assertRejected(rejected("PropertyPath[Customer](_.some.get.street)"), "`get`: a path cannot step into scala.Some[")
    assertRejected(rejected("PropertyPath[Customer](_.buffer.head)"), "a standard library type, which Reflection does not describe")
    assertRejected(rejected("PropertyPath[Customer](_.maybe.city)"), "a union, which the engine reports as plain")
    assertRejected(rejected("PropertyPath[Customer](_.both.city)"), "an intersection, which the engine reports as plain")
    assertRejected(rejected("PropertyPath[Customer](_.##)"), "is a member of the standard library's scala.Any")
    assertRejected(rejected("PropertyPath[Customer](_.hashCode)"), "is a member of the standard library's")
    assertRejected(rejected("PropertyPath[Customer](_.home.productArity)"), "`productArity` is generated by the compiler")
    assertRejected(rejected("PropertyPath[Customer](_.home.productPrefix)"), "`productPrefix` is generated by the compiler")
    assertRejected(rejected("PropertyPath[Overriding](_.toString)"), "`toString` overrides a member of scala.Any")
    assertRejected(rejected("PropertyPath[Customer](_.buffer.each)"), "each needs a list or set property or a collection of the closed table")
    assertRejected(rejected("PropertyPath[Customer](_.byCode.each)"), "each needs a list or set property or a collection of the closed table")
    assertRejected(rejected("PropertyPath[Customer](_.home.street.each)"), "each needs a list or set property or a collection of the closed table")
    assertRejected(rejected("PropertyPath[Customer](_.addresses.eachKey)"), "eachKey and eachValue need a map property or a map of the closed table")
    assertRejected(rejected("PropertyPath[Customer](_.home.eachValue)"), "eachKey and eachValue need a map property or a map of the closed table")
    assertRejected(rejected("PropertyPath[Customer](_.greet(\"x\"))"), "`greet` takes arguments")
    assertRejected(rejected("PropertyPath[Customer](_.count())"), "`count` has a parameter list")
    assertRejected(rejected("PropertyPath[Customer](c => c.name + \"x\")"), "`+`: a path cannot step into")
    assertRejected(rejected("PropertyPath[Customer](c => Customer().name)"), "expected a property path such as _.name")
    assertRejected(rejected("PropertyPath[Customer](c => if c.id > 0 then c.name else c.nick)"), "expected a property path such as _.name")
    assertRejected(rejected("{ val other = Customer(); PropertyPath[Customer](c => other.name) }"), "a path starts at the selector's parameter")
    assertRejected(rejected("{ val f: Customer => Any = _.name; PropertyPath[Customer](f) }"), "expected a selector lambda such as _.name")
    assertRejected(rejected("PropertyPath[String](_.length)"), "the root of a path must be a class the resolver looks properties up in")
    assertRejected(rejected("PropertyPath[Customer](_.home.street.city)"), "value city is not a member of")
  }
