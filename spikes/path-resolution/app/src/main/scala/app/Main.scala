// Spike E-P52: a domain model described by Reflection's plugin, and its paths resolved through the engine.
package app

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.TypeToken
import pathspike.*

object Effects:
  var constructed = 0

final class Country:
  Effects.constructed += 1
  val code = Property("")

final class Address:
  Effects.constructed += 1
  val street  = Property("")
  val city    = Property("")
  val country = Property[Option[Country]](None)

final class Secret:
  val pin = Property("")

final class User:
  Effects.constructed += 1
  val id        = Property(0L)
  val name      = Property("")
  val home      = Property(Address())
  val billing   = Property[Option[Address]](None)
  val manager   = Property[User](null)                              // a cycle: User -> User
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[String]()
  val quotas    = MapProperty[String, Address]()
  var nick      = ""                                                 // a plain member
  var legacy: java.util.Set[Address] = new java.util.LinkedHashSet() // a plain Java collection, as JPA entities have
  val tags      = List.empty[String]                                 // a plain Scala collection
  val secret    = Property(Secret())                                 // Secret is outside Reflection's scope
  def label: ReadOnlyProperty[String] = computed { name() }          // a def holder: unstable, but a path like any other

final class Box[T](initial: T):
  Effects.constructed += 1
  val value = Property[T](initial)
  val items = ListProperty[T]()

object Main:
  /** A path in a generic method: the root's TypeToken composes from the one in scope. */
  def boxed[T: TypeToken]: PropertyPath[Box[T], T] = PropertyPath[Box[T]](_.value)

  def main(args: Array[String]): Unit =
    val paths: List[PropertyPath[?, ?]] = List(
      PropertyPath[User](_.name),
      PropertyPath[User](_.home.get.street),
      PropertyPath[User](_.home.get.country.get.get.code),
      PropertyPath[User](_.billing.get.get.city),
      PropertyPath[User](_.manager.get.manager.get.name),
      PropertyPath[User](_.addresses.each.city),
      PropertyPath[User](_.roles.each),
      PropertyPath[User](_.quotas.eachKey),
      PropertyPath[User](_.quotas.eachValue.street),
      PropertyPath[User](_.nick),
      PropertyPath[User](_.legacy.each.street),
      PropertyPath[User](_.tags.each),
      PropertyPath[User](_.label),
      PropertyPath[Box[Int]](_.value),
      PropertyPath[Box[Address]](_.items.each.street),
      boxed[String],
      boxed[Address] / PropertyPath[Address](_.city)
    )
    val resolver = PathResolver(PropertyResolver())
    paths.foreach(p => println(resolver.resolve(p).describe))

    // Canonical and cached: an equal path built elsewhere resolves to the same object.
    val a = resolver.resolve(PropertyPath[User](_.home.get.street))
    val b = resolver.resolve(PropertyPath[User](_.home.get.street))
    println(s"cache     equal paths resolve to the same ResolvedPath: ${a eq b}")
    val home = resolver.resolve(PropertyPath[User](_.home)).steps.head.property.get
    println(s"identity  the step's logical property is the engine's own: ${home eq PropertyResolver().resolve[User].property("home").get}" +
      s" (another resolver: a model of its own); with the same engine: ${home eq resolver.resolver.resolve[User].property("home").get}")

    // A path the compiler accepts but Reflection cannot resolve: the class is outside Reflection's scope.
    try resolver.resolve(PropertyPath[User](_.secret.get.pin))
    catch case e: PathResolutionException => println(s"error     ${e.getMessage}")

    println(s"effects   entities constructed: ${Effects.constructed}")

    // Cost (crude, no JMH): building a path of three steps, and resolving a cached one.
    val n    = 1000000
    var sink = 0
    var i    = 0
    var t0   = System.nanoTime()
    while i < n do
      sink += PropertyPath[User](_.addresses.each.city).steps.size
      i += 1
    val build = (System.nanoTime() - t0).toDouble / n
    val path  = PropertyPath[User](_.addresses.each.city)
    i = 0
    t0 = System.nanoTime()
    while i < n do
      sink += resolver.resolve(path).steps.size
      i += 1
    val cached = (System.nanoTime() - t0).toDouble / n
    println(f"cost      building a path of 3 steps: $build%.1f ns; resolving it, cached: $cached%.1f ns (crude, $n iterations, sink $sink)")
