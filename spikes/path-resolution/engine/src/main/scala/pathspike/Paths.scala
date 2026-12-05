// Spike E-P52: the path type and the selector macro, with Reflection's TypeToken as the root, as section 23
// proposes. Only the selector form (`PropertyPath[User](_.home.get.street)`); the capture protocol of the DSLs is E-P51's.
package pathspike

import com.anjunar.scalaee.property.{ReadOnlyListProperty, ReadOnlyMapProperty, ReadOnlyProperty, ReadOnlySetProperty}
import com.anjunar.scalaee.reflection.TypeToken

import scala.annotation.{compileTimeOnly, targetName}
import scala.quoted.*

enum PathStep:
  case Property(name: String) // a logical property of the current type
  case Element                // the elements of a list or set (holder, Scala or Java collection)
  case Key                    // the keys of a map
  case Value                  // the values of a map

/** A canonical path: the root type, as Reflection's canonical Type, and the steps. Instance-free, immutable, equal by
  * root and steps; the hash is computed once.
  */
final class PropertyPath[E, V] private (val root: TypeToken[E], val steps: Vector[PathStep]):
  private val hash = root.hashCode * 31 + steps.hashCode

  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W] = new PropertyPath(root, steps ++ next.steps)

  def render: String =
    root.tpe.show + steps.map {
      case PathStep.Property(n) => "." + n
      case PathStep.Element     => "[*]"
      case PathStep.Key         => "{key}"
      case PathStep.Value       => "{value}"
    }.mkString

  override def equals(other: Any): Boolean = other match
    case p: PropertyPath[?, ?] => (p eq this) || (p.hash == hash && p.root == root && p.steps == steps)
    case _                     => false

  override def hashCode: Int    = hash
  override def toString: String = render

object PropertyPath:
  def unsafe[E, V](root: TypeToken[E], steps: Vector[PathStep]): PropertyPath[E, V] = new PropertyPath[E, V](root, steps)

  def apply[E]: Selector[E] = new Selector[E]

final class Selector[E]:
  @targetName("holder")
  inline def apply[T](inline select: E => ReadOnlyProperty[T]): PropertyPath[E, T] = ${ PathMacros.selector[E, T]('select) }

  inline def apply[V](inline select: E => V): PropertyPath[E, V] = ${ PathMacros.selector[E, V]('select) }

// Path-only steps; a use outside a property path is a compile error (E-P51).
private val pathOnly = "may only be used inside a property path"

extension [A](list: ReadOnlyListProperty[A])
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [A](set: ReadOnlySetProperty[A])
  @targetName("eachOfSet")
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [A](items: Iterable[A])
  @targetName("eachOfIterable")
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [A](items: java.util.Collection[A])
  @targetName("eachOfJava")
  @compileTimeOnly("each may only be used inside a property path") def each: A = throw UnsupportedOperationException(pathOnly)
extension [K, V](map: ReadOnlyMapProperty[K, V])
  @compileTimeOnly("eachKey may only be used inside a property path") def eachKey: K   = throw UnsupportedOperationException(pathOnly)
  @compileTimeOnly("eachValue may only be used inside a property path") def eachValue: V = throw UnsupportedOperationException(pathOnly)

object PathMacros:

  private def strip(using Quotes)(t: quotes.reflect.Term): quotes.reflect.Term =
    import quotes.reflect.*
    t match
      case Inlined(_, _, inner) => strip(inner)
      case Typed(inner, _)      => strip(inner)
      case Block(Nil, inner)    => strip(inner)
      case other                => other

  def selector[E: Type, V: Type](select: Expr[E => Any])(using Quotes): Expr[PropertyPath[E, V]] =
    import quotes.reflect.*
    def fail(message: String, t: Term): Nothing = report.errorAndAbort(message, t.pos)
    val (param, body) = strip(select.asTerm) match
      case Block(List(d: DefDef), Closure(_, _)) if d.termParamss.flatMap(_.params).size == 1 && d.rhs.isDefined =>
        (d.termParamss.head.params.head.symbol, d.rhs.get)
      case other => fail("expected a selector lambda such as _.name", other)
    val readOnly = TypeRepr.of[ReadOnlyProperty[Any]]
    val option   = TypeRepr.of[Option[Any]]
    def marker(sym: Symbol): Option[Expr[PathStep]] =
      if !sym.owner.fullName.startsWith("pathspike.Paths$package") then None
      else
        sym.name match
          case "each" | "eachOfSet" | "eachOfIterable" | "eachOfJava" => Some('{ PathStep.Element })
          case "eachKey"                                             => Some('{ PathStep.Key })
          case "eachValue"                                           => Some('{ PathStep.Value })
          case _                                                     => None
    def go(term: Term): List[Expr[PathStep]] =
      strip(term) match
        case id: Ident if id.symbol == param => Nil
        case sel @ Select(qualifier, name) =>
          val q = qualifier.tpe.widen
          // A holder's value and an Option's value are notation: they take no step (23.3).
          if name == "get" && (q <:< readOnly || q <:< option) then go(qualifier)
          else if sel.symbol.isValDef || (sel.symbol.isDefDef && sel.symbol.paramSymss.isEmpty) then
            go(qualifier) :+ '{ PathStep.Property(${ Expr(name) }) }
          else fail(s"`$name` is not a parameterless member", sel)
        case Apply(fn, List(receiver)) if marker(fn.symbol).isDefined          => go(receiver) :+ marker(fn.symbol).get
        case Apply(TypeApply(fn, _), List(receiver)) if marker(fn.symbol).isDefined => go(receiver) :+ marker(fn.symbol).get
        case other => fail(s"expected a property path such as _.name or _.home.get.street, not ${other.show}", other)
    val steps = go(body)
    // The root's TypeToken is derived at the call site by Reflection's macro; for a type parameter it needs a TypeToken
    // in scope, and fails to compile without one (never erased silently).
    val token = Expr.summon[TypeToken[E]].getOrElse(report.errorAndAbort(s"no TypeToken for ${Type.show[E]}"))
    '{ PropertyPath.unsafe[E, V]($token, Vector(${ Varargs(steps) }*)) }
