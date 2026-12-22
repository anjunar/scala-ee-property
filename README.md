# Scala EE Property

Observable state for Scala 3: a value, a list, a set or a map that tells its listeners what changed, derived values
that follow their sources, bindings and batches. A model keeps its fields in properties, so that a form, the JSON
mapper, Validation and the ORM all see the same changes of the same object. The core depends on the Scala standard
library only and runs unchanged on the JVM, in a GraalVM native image and on Scala.js.

Property is a member of the [Scala EE family](https://docs.anjunar.com/en/start/family), Jakarta EE's concepts in
Scala 3.

**Documentation: [docs.anjunar.com/en/guides/property](https://docs.anjunar.com/en/guides/property)**

The family's entry on GitHub, with a link to every library: [anjunar/scala-ee](https://github.com/anjunar/scala-ee)

## Adding it to a build

```scala
// build.sbt
libraryDependencies += "com.anjunar" %% "scala-ee-property" % "1.1.0"
```

The core needs no plug-in. The resolution engine, the paths and the policy read the model through
[Scala EE Reflection](https://docs.anjunar.com/en/guides/reflection), so a module that uses them enables its plug-in.
It needs Scala 3.9.0 or later; the family is built and checked with sbt 2.1.2 on JDK 25.

1.1.0 is the current release, on Maven Central under `com.anjunar`. The branch `master` builds the next version's
snapshot, which is not published: `sbt publishAllLocal` puts it into the local Ivy repository.

## A first example

```scala
import com.anjunar.scalaee.property.*

class Person:
  val name  = Property("")
  val age   = Property(0)
  val tags  = ListProperty[String]()
  val label = computed { s"${name()} (${age()})" }   // follows name and age

val person       = Person()
val subscription = person.label.onChange((before, after) => println(s"$before -> $after"))
Property.batch {
  person.name.set("John")
  person.age.set(42)
}                        // prints " (0) -> John (42)": the listener runs once, after the batch
subscription.close()
```

## Modules

| Artifact | Contents |
|---|---|
| `scala-ee-property` | the core: properties, list, set and map properties, derived values, bindings, batches |
| `scala-ee-property-resolution` | the resolution engine: the logical properties of a class that Reflection describes |
| `scala-ee-property-path` | typed paths through a model, `PropertyPath[User](_.addresses.each.city)`, and the capture protocol for DSLs |
| `scala-ee-property-policy`, `-policy-testkit` | the Property Policy, who may read and write which property, and its conformance kit |
| `scala-ee-property-policy-cdi` | since 1.1: the policy's caller and session as CDI beans |
| `scala-ee-property-javafx` | properties presented to JavaFX's controls; JVM only |

All but the JavaFX bridge are published for the JVM and Scala.js.

## Documentation

The family's documentation is one site, [docs.anjunar.com](https://docs.anjunar.com/en). It describes the 1.1 line.

* [Property guide](https://docs.anjunar.com/en/guides/property): listeners, derived values, batches, bindings,
  collections, the model seen by frameworks, recipes.
* [The Property Policy](https://docs.anjunar.com/en/guides/property/policy): who may read and write which property.
* [Quickstart](https://docs.anjunar.com/en/start/quickstart) and [tutorial](https://docs.anjunar.com/en/tutorial): the
  members at work together, from an empty directory to a complete application.
* Reference: [modules](https://docs.anjunar.com/en/reference/modules).

In this repository:

| Document | For |
|---|---|
| [User guide](docs/guide.md) | the core, the resolution engine, paths and the JavaFX bridge, with examples that are tests |
| [Architecture](docs/ARCHITECTURE.md) | the design, its decisions and the evidence behind them ([`docs/evidence/`](docs/evidence/README.md)) |
| [The policy's architecture](docs/policy/ARCHITECTURE.md), [its CDI module](docs/policy/cdi-module.md) | the design of the Property Policy |
| [Changelog](CHANGELOG.md), [release](docs/release.md) | what each release changed; the owner's steps to publish |

## Building from source

Scala 3.9.0 (3.10.1 with `SCALA_EE_SCALA_VERSION=3.10.1`), sbt 2.1, JDK 25, GraalVM for the native image checks,
Node.js for Scala.js. Scala EE Reflection and CDI come from Maven Central.

```text
sbt --server -batch "scalaEePropertyTests/testFull; scalaEePropertyTestsJS/testFull"   # the core's suites, JVM and Node.js
sbt --server -batch "conformanceCheck; resolutionCheck; pilotsCheck; javafxCheck; policyCheck"   # the conformance programs against their golden logs
sbt --server -batch "forbiddenApiCheck; apiCheck"   # no forbidden API in the core; MiMa and TASTy-MiMa
```

`.github/workflows/ci.yml` lists every check. `SCALA_EE_API_BASELINE=<release>` makes `apiCheck` compare with a
published release. Both variables are read when sbt starts.

## Licence

MIT ([LICENSE](LICENSE)).
