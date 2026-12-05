# Scala EE Property

Observable, mutable and bindable state for Scala 3, the foundation of the Scala EE family's JSON mapper, ORM,
validation, UI binding and the Anjunar Saga Engine. It runs unchanged on the JVM, in a GraalVM native image and on
Scala.js, and depends on the Scala standard library only.

```scala
import com.anjunar.scalaee.property.*

class Person:
  val name      = Property("")
  val age       = Property(0)
  val addresses = ListProperty[Address]()
  val label     = computed { s"${name()} (${age()})" }

val p = Person()
val s = p.label.onChange((before, after) => println(s"$before -> $after"))
Property.batch {
  p.name.set("John")
  p.age.set(42)
}                       // listeners run once, after the batch
s.close()
```

**Status.** The core, scalars and the list, set and map properties, and the resolution engine, which turns the members
Scala EE Reflection describes into logical properties, run on the JVM, as a native image, on Scala.js (fastLinkJS and
fullLinkJS) and on Scala Native; on every target the conformance programs' logs are compared with the same golden
files. Seven consumer pilots run on every target: a JSON mapper, the guards of `scalajs-ui`'s forms, an ORM
persistence context and a Saga Engine HUD (phase 4), a policy, a JPQL adapter and an ORM over `Ref` wrappers (phase 6).
The reports of [phase 1](docs/phase1/report.md), [phase 2](docs/phase2/report.md), [phase 3](docs/phase3/report.md),
[phase 4](docs/phase4/report.md), [phase 5](docs/phase5/report.md), [phase 6](docs/phase6/report.md) and
[phase 7](docs/phase7/report.md) record the Windows verification and, for phases 1 to 6, the independent reviews;
architecture draft 0.17 records the state. Phase 5 prepared 1.0: the budgets are measured and decided, the API check (MiMa and TASTy-MiMa) guards compatibility, and a CI workflow is
ready. Phase 6 adds canonical property paths (section 23), which ship with 1.0 (Q-P60): a small artifact,
`scala-ee-property-path`, that names paths with typed lambdas, `PropertyPath[User](_.addresses.each.city)`, without
ever calling them, and a capture protocol for consumer DSLs, `query[User] { u => select(u).where(u.name === "x") }`;
the engine resolves paths on Reflection's metadata. The build uses Scala EE Reflection 1.0 (Q-P59; its snapshot of the
tag v1.0.0 until it is on Maven Central). A snapshot, 0.1.0-SNAPSHOT, is in the local Ivy repository for Scala EE
Validation, by the owner's decision (Q-P59); nothing is published elsewhere. Publishing 1.0 and the first CI run are the
owner's. Phase 7a adds the JavaFX bridge (section 24), `scala-ee-property-javafx`, for the JVM and native images: it
presents properties to JavaFX's controls as `ObservableValue`s, JavaFX properties and unmodifiable `ObservableList`s,
and computes each list change itself, because JavaFX's own change builder is wrong for some deliveries (Q-P68). It is
not part of 1.0; it gets its own first release (Q-P66).

**Using it.** The [user guide](docs/guide.md) shows the core, the resolution engine, paths and the JavaFX bridge with
examples that are tests.

| Layout | |
|---|---|
| `core/` | `scala-ee-property`: the core |
| `tests/` | the conformance program (`src/main`), unit, property-based and leak tests (`src/test`), golden logs (`golden/`) |
| `path/` | `scala-ee-property-path`: canonical property paths, the selector macro and the capture protocol (section 23); needs Reflection's api only |
| `resolution/` | `scala-ee-property-resolution`: the resolution engine (section 12), and the resolution of paths (23.3) |
| `resolution-tests/` | a domain model compiled with Reflection's plugin, the engine's conformance program, tests and golden logs |
| `pilots/` | the consumer pilots of phases 4 (JSON, forms, ORM, Saga) and 6 (a policy, a JPQL adapter, an ORM over `Ref` wrappers) on the core, the paths and the engine, their program, tests and golden logs |
| `javafx/` | `scala-ee-property-javafx`: the JavaFX bridge (section 24); JVM only, needs the core and `javafx-base` (`Provided`) |
| `javafx-tests/` | the bridge's conformance program (`src/main`), its mirror, property-based, leak and guide tests (`src/test`), golden logs (`golden/`) |
| `benchmarks/` | JMH for the budgets of 17.3, and a plain harness for the native image and Node.js |
| `benchmarks-paths/` | JMH for the budgets of paths, B-P14 and B-P15 (23.8); not aggregated |
| `api-check/` | the API check's program (MiMa and TASTy-MiMa), its self-test fixtures and what is not API (`exclusions.txt`) |
| `project/` | the forbidden-API scan, the conformance and native link checks, the API check task |
| `.github/workflows/` | CI: Linux and Windows, Scala 3.9.0 and 3.10.1, every check below |

Build and checks (see the reports for all commands): `sbt --server -batch "scalaEePropertyTests/testFull;
scalaEePropertyTestsJS/testFull; scalaEePropertyPath/testFull; scalaEePropertyPathJS/testFull;
scalaEePropertyResolutionTests/testFull; scalaEePropertyResolutionTestsJS/testFull; scalaEePropertyPilots/testFull;
scalaEePropertyPilotsJS/testFull; scalaEePropertyJavaFxTests/testFull; forbiddenApiCheck; resolutionForbiddenApiCheck;
pathForbiddenApiCheck; javafxForbiddenApiCheck; conformanceCheck; resolutionCheck; pilotsCheck; javafxCheck;
nativeLinkCheck; resolutionNativeCheck; pilotsNativeCheck; apiCheck"`. `SCALA_EE_SCALA_VERSION=3.10.1` selects the Next axis; `SCALA_EE_API_BASELINE=<release>` makes `apiCheck` compare the core, the path artifact and the engine with a
published release, on Scala 3.9.0, the version releases are built with. Both variables are read when sbt starts: with
the thin client, run `sbt --client shutdown` before changing them.

| | |
|---|---|
| User guide | [`docs/guide.md`](docs/guide.md) |
| Architecture | [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) |
| Evidence | [`docs/evidence/`](docs/evidence/README.md): output of the experiments in [`spikes/`](spikes/) |
| Organisation, package | `com.anjunar`, `com.anjunar.scalaee.property` |
| Artifacts | `scala-ee-property` (core), `scala-ee-property-resolution` (the resolution engine, on Scala EE Reflection), `scala-ee-property-path` (paths): all three from 1.0, on Scala EE Reflection 1.0. `scala-ee-property-javafx` (the JavaFX bridge, JVM): from its own first release (Q-P66) |
| Toolchain | Scala 3.9.0 LTS, JDK 25, GraalVM 25.3, Scala.js 1.23, sbt 2.1 |
| Licence | MIT ([LICENSE](LICENSE)), as every member of the Scala EE family |
| Releasing | [`docs/release.md`](docs/release.md) |

Sibling projects: [Scala EE Reflection](../scala-ee-reflection), [Scala EE CDI](../scala-ee-cdi).
