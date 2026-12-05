package probe.app

// Both packages define `Property`: Reflection's member descriptor and the property framework's value holder.
// A wildcard import of both makes every use of `Property` ambiguous, so the descriptor is imported under another name.
import com.anjunar.scalaee.reflection.{Property as MemberProperty, *}
import com.anjunar.scalaee.property.{Property, ReadOnlyProperty}

/** Probes what a property resolution engine gets from Scala EE Reflection for members that hold properties (evidence
  * E-P4). Public API of scala-ee-reflection only.
  */
object Probe:
  private val P = "com/anjunar/scalaee/property/"

  enum Logical:
    case Plain(tpe: Type)
    case Scalar(value: Type, writable: Boolean)
    case Coll(kind: String, args: Seq[Type], writable: Boolean)
    case Unresolved(reason: String)

  /** The classification a resolution engine would make, from the declared member type alone. */
  def classify(t: Type): Logical = t match
    case Type.Applied(Type.Class(sym), args) if sym.value.startsWith(P) => byName(sym.value.stripPrefix(P), args)
    case Type.Class(sym) if !sym.value.startsWith("scala/") && !sym.value.startsWith("java/") =>
      Reflection.registry.bySymbol(sym) match
        case None    => Logical.Plain(t)
        case Some(d) =>
          d.baseTypes.collectFirst {
            case Type.Applied(Type.Class(b), args) if b.value.startsWith(P) => byName(b.value.stripPrefix(P), args)
          }.getOrElse(Logical.Plain(t))
    case _ => Logical.Plain(t)

  private def byName(name: String, args: Seq[Type]): Logical = name match
    case "ReadOnlyProperty#"     => Logical.Scalar(args.head, writable = false)
    case "Property#"             => Logical.Scalar(args.head, writable = true)
    case "ReadOnlyListProperty#" => Logical.Coll("list", args, writable = false)
    case "ListProperty#"         => Logical.Coll("list", args, writable = true)
    case "ReadOnlySetProperty#"  => Logical.Coll("set", args, writable = false)
    case "SetProperty#"          => Logical.Coll("set", args, writable = true)
    case "ReadOnlyMapProperty#"  => Logical.Coll("map", args, writable = false)
    case "MapProperty#"          => Logical.Coll("map", args, writable = true)
    case other                   => Logical.Unresolved(other)

  private def show(l: Logical): String = l match
    case Logical.Plain(t)            => s"plain ${t.show}"
    case Logical.Scalar(v, w)        => s"scalar value=${v.show} logicalWritable=$w"
    case Logical.Coll(k, args, w)    => s"$k ${args.map(_.show).mkString("[", ",", "]")} logicalWritable=$w"
    case Logical.Unresolved(r)       => s"unresolved $r"

  def main(args: Array[String]): Unit =
    val reg = Reflection.registry
    println("P1 described: " + reg.classes.map(_.name).sorted.mkString(" "))
    val d      = Reflection.of[Person]
    val person = Person()
    println("P2 properties of Person (declared type, kind, isWritable, annotations, classification):")
    for p <- d.properties do
      val anns = p.annotations.map(a => a.annotationType.simpleName + "@" + a.site).mkString("[", ",", "]")
      println(f"  ${p.name}%-10s ${p.tpe.show}%-62s ${p.kind}%-4s writable=${p.isWritable}%-5s $anns%-14s -> ${show(classify(p.tpe))}")
    val nameMember = d.property("name").get
    val instance   = nameMember.get(person)
    println(s"P3 instance access: get returns the person's own Property: ${instance.asInstanceOf[AnyRef] eq person.name}")
    instance.asInstanceOf[Property[Any]].set("Alice")
    println(s"P3 write through the instance, identity kept: person.name.get = ${person.name.get}")
    println(s"P4 runtime class of the member: ${nameMember.runtimeClass.getName}; of the value type: not offered by Reflection")
    val label = nameMember.annotation[Label].map(_.text)
    println(s"P5 typed annotation on a property-holding val: $label")
    println(s"P6 typed[...] on the member: typed[Property[String]] = ${nameMember.typed[Property[String]].isDefined}, typed[String] = ${nameMember.typed[String].isDefined}")
