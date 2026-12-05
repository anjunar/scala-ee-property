<!-- Copied verbatim on 2026-12-05 from the reviewer's working directory, target/phase6-review/findings.md (a nested session,
Claude Fable, effort max; E-P65). A record of the review, not evidence of this project: its experiments ran in a copy
and under target/phase6-review/, and their outputs stayed there; the findings were reproduced here before they were
resolved (E-P66). The resolution of each finding is in docs/phase6/report.md, section 15. Line numbers refer to draft
0.14 of docs/ARCHITECTURE.md and to the tree of 2026-12-05, 05:02. -->

# Phase 6 review: findings

Independent, adversarial review of phase 6 of Scala EE Property: the implementation of section 23 of
`docs/ARCHITECTURE.md` (draft 0.14), the unified property metamodel. Reviewer: Claude Fable at effort max, a nested
session, 2026-12-05. Reviewed: the working tree of `C:\Users\Patrick\IdeaProjects\scala-ee-property` as it stood at
05:02 on 2026-12-05 (the repository has no commit). Everything ran in a copy, `target/phase6-review/copy`; nothing
outside `target/phase6-review/` was changed, nothing was committed, published or pushed, and the copy's reviewed
sources are identical to the tree again (checked with `diff -r` after the last experiment).

## Counts

| Severity | Count | Findings |
|---|---:|---|
| blocker | 0 | — |
| major | 4 | F1, F2, F3, F4 |
| minor | 9 | F5 to F13 |
| info | 7 | F14 to F20 |

The four major findings in one sentence each:

* **F1.** The capture protocol's "outer-first" expansion order cannot occur with the shipped API, is therefore not
  tested by anything that says it tests it (criterion 7, R-P12, `capture-orders`, E-P61), and the code that would
  handle it is broken.
* **F2.** The selector accepts paths the resolver cannot resolve, and gives `V` a type the resolver does not reach,
  for more than a dozen shapes outside the 36 that the test of criterion (2) compares; 23.3's "[V] the macro accepts
  exactly what the resolver resolves and `V` is the type the resolver reaches" does not hold.
* **F3.** A selector whose `V` depends on the entity instance (an abstract type member, a wildcard-applied bound or
  root, an inner class, a nested object) crashes the compiler with an `AssertionError` instead of an error message.
* **F4.** "Paths ship as 1.1 after 1.0" (Q-P53) has no executable form: the only tree there is contains the paths,
  the engine depends on the path artifact, and `publish` would release the path artifact with 1.0, unfrozen and
  unchecked.

For a path written with a selector or captured by a DSL, which compiles and resolves, wrong behaviour at run time
was found in two corners only: a typed path that names a property of another type (F5, a Java class with `isX` and
`getX`) and a captured path rooted at another class than the entry point's (F8). No way was found to make a selector
or the capture protocol call, construct, read or mutate an entity.

## How the experiments were run

The copy's `build.sbt` is the reviewed file plus one appended project, `probe` (`copy/probe/`), which is not part of
the reviewed tree:

* a model compiled with Reflection's plugin, as an application's is (`probe/src/main/scala/probe/model/Model.scala`,
  `probe/src/main/java/probe/jmodel/*.java`): one member per shape the brief asks about;
* a consumer DSL compiled apart from its uses and outside the framework's package (`probe/dsl/Dsl.scala`): plain and
  `transparent inline` entry points of one to four parameters, operators on holders and on plain types, a policy with
  a context function, fragments;
* a runner (`probe/Runner.scala`) that compiles each case of a snippet file (`probe/snippets/*.txt`) on its own with
  the compiler itself and prints the compiler's errors, or loads the case, runs it and prints its result. `check(p)`
  prints a path's steps, its static type, the resolver's result, and whether `TypeToken[V]` equals the resolved
  `valueType`.

Case names (C00, D21, R01, X04, Y02, O4, …) are the snippets' names; the output files quote each case's code. The
snippet file `resolution.txt` has cases named F1 to F4: those are case names, not findings. sbt ran as one-shot
`sbt --server -batch` calls from PowerShell with a private `SBT_LOCAL_CACHE` inside the copy
(`scripts/run-sbt.ps1`); no sbt server or JVM of the review is left running. JMH was not rerun.

## Experiments

All output is in `target/phase6-review/out/`.

| # | Experiment | Output | Result |
|---|---|---|---|
| 1 | The JVM tests of the path artifact, the engine and the pilots in the copy, Scala 3.9.0 | `01-baseline-jvm-3.9.0.log` | exit 0; 9 + 70 + 6 = 85 passed, as E-P64 says |
| 2 | The probe project's first compilation, with a helper `def keyPath[E <: Keyed[?]: TypeToken] = PropertyPath[E](_.key)` in the model | `02a-probe-compile-crash-keyPath.log`, `02-probe-compile.log` | the compiler crashes (F3); compiles without the helper |
| 3 | 91 selector cases against the resolver, 3.9.0 | `03-selector-3.9.0.txt` (`-sbt.log`) | F2, F3, F5, F6 |
| 4 | 47 capture cases, 3.9.0 | `04-capture-3.9.0.txt` | F7, F15, F18; the rest as intended |
| 5 | The same with `-Xcheck-macros -Ycheck:all` | `05-capture-3.9.0-ycheck.txt` | no difference to 4 |
| 6 | 31 further capture cases, 3.9.0 | `06-capture2-3.9.0.txt` | F7, F8, F15 |
| 7 | `-Xprint:typer,inlining` on three cases with a transparent entry point | `07-capture-trees.txt`, `07-capture-trees-C37-C41-sbt.log` | `PathCapture.rooted1[…]` is unexpanded at the end of typer (F1) |
| 8 | An order detector: a macro that reports what the root of `u.name` is when an operator inside the entry point's lambda expands | `08-order-3.9.0.txt` | "parameter u" for plain and transparent entry points, of the review DSL and of the reviewed test DSL (F1) |
| 9 | Experiments 3, 4, 6 and 8 on Scala 3.10.1 (175 cases) | `09-all-3.10.1.txt` (`-sbt.log`) | the same results, six compiler crashes included |
| 10 | `javap -p` of the path artifact's classes | `10-javap-path-3.9.0.txt` | F12, F16 |
| 11 | Copy patched: `rooted1` to `rooted4` declared `transparent inline`, the only way to make the entry point expand first; experiments 4, 6 and 8 again | `11-outer-first-patched-3.9.0.txt` | 45 of 78 capture cases fail (18 as built): 27 cases with a transparent entry point that pass as built, 23 of them with both `@compileTimeOnly` messages (F1) |
| 12 | The same plus `PathMacros.strip` on the two arguments matched at `CaptureMacros.scala:74` | `12-outer-first-args-stripped-3.9.0.txt` | only C15, C37, C41 and D14 still differ from the tree as built (F1) |
| 13 | Resolution, equality, the cache, composition, 3.9.0 (R01 to R14, and the cases named F1 to F4) | `13-resolution-3.9.0.txt` | F9, F10, F14, F20; equality and the cache correct |
| 14 | Odd roots and members; lint options; `-Yexplicit-nulls` | `14a-misc-3.9.0.txt`, `14b-misc-lint-3.9.0.txt`, `14c-misc-explicit-nulls-3.9.0.txt` | F2, F19; no lint warning from an expansion |
| 15 | The project's own checks in the copy, 3.9.0: the Node.js tests of the path artifact, the engine and the pilots; the three forbidden-API scans; `apiCheck`; `resolutionCheck` and `pilotsCheck` (HotSpot, Node.js fast and full, native image); `resolutionNativeCheck` and `pilotsNativeCheck` | `15-project-checks-3.9.0.log` | exit 0 after 293 s: 5 + 55 + 4 tests; 0 violations (the scanner's self-test 2); fixture 3/3 and 0/0 against itself; 27 scenarios, 431 lines and 31 scenarios, 416 lines identical to the golden files on all five targets |
| 16 | Selector leftovers, hand-built roots and steps, union and intersection roots, 3.9.0 (X01 to X13) | `16-extra-3.9.0.txt` | F14, F15; the rest correct |
| 17 | Type members, unusual names, and the compiler alone on an ascribed prefix, 3.9.0 (Y01 to Y08) | `17-extra2-3.9.0.txt` | F3 (an abstract type member); X11's error is the 3.9.0 compiler's, not the library's |
| 18 | Experiments 13, 14a, 16 and 17 on Scala 3.10.1 | `18-rest-3.10.1.txt` | the same, except that X11, Y05 and Y06 compile on 3.10.1, and 3.10.1 adds a note on transparent inline to four messages (F10); the misc file's N01 to N03 ran here without `-Yexplicit-nulls` and are not comparable with 14c |
| 19 | Copy patched with a purely internal refactoring of the macro objects (three renames inside `private[property]` objects, the marker macros behind a new object), then MiMa and TASTy-MiMa, old classes against new, with the project's exclusions | `19-api-internals-changed.txt`, `19-api-exp-compile-sbt.log` | MiMa 0, TASTy-MiMa 1 problem: the accessor `Markers$package.inline$PathMacros` is counted as API (F12) |

Not rerun: JMH (E-P63, as instructed), the scripts of E-P60, E-P61 and E-P62, the project's own checks on 3.10.1
(only the review's probes ran on 3.10.1), the CI runners. A-P13 (the IDE) cannot be checked by a session.

## Findings

### F1 (major): the outer-first expansion order does not exist with the shipped API, is not tested, and its code is broken

**Place.** `docs/ARCHITECTURE.md` 23.3 "Expansion order" (line 2158), R-P12 (line 1811), criterion (7) and "State
after phase 6" (lines 2393, 2396), section 21 (line 1987). `docs/phase6/report.md` lines 58, 139 to 142, 153, 159 to
160, 261, 324. `path/src/main/scala/com/anjunar/scalaee/property/path/CaptureMacros.scala` lines 7 to 10, 18, 23, 56
to 58, 73 to 77; `PathCapture.scala` lines 18 to 20, 42, 54 to 55.
`resolution-tests/src/main/scala/…/model/capture/Dsl.scala` lines 55 to 57 and the other `…First` entry points;
`resolution-tests/golden/capture-orders.log`; `CaptureCompileSuite` ("in both orders");
`docs/evidence/E-P61-scala-next-consumer.txt` lines 45, 71, 116.

**What is wrong.**

1. 23.3 says: "A consumer that declares its entry point `transparent inline` makes the outer macro run first". It
   does not. `PathCapture.rooted1` to `rooted4` are plain `inline` methods. A consumer's
   `transparent inline def queryFirst[E](inline body: E => Query): Query = PathCapture.rooted1[E, Query](body)` is
   expanded while its call is typed, but what it expands to is the call of `rooted1`, and a call of a plain inline
   method is not expanded during typing; in the inlining phase the compiler transforms a call's arguments before it
   expands the call. So with either kind of entry point the operators inside the lambda expand first and see the
   lambda's parameter.
2. Everything that says it tests "both orders" tests this one order twice: the rows "plain inline" and "transparent
   inline" and "mixed, inner first / outer first" of `capture-orders`, N1 and N8 "in both orders" in
   `CaptureCompileSuite`, "both expansion orders equal: true" in E-P61, and the report's table for criterion (7). The
   first two lines of `capture-orders.log` come from `OrderProbe.plain` and `OrderProbe.transparent`
   (`OrderProbe.scala` lines 10 to 11), which are macros of the probe's own. The second, "transparent inline: u: 0
   slot marker(s) of expanded paths, 1 other use(s) of the parameter", shows that a macro which is itself transparent
   sees the body first. An entry point is not shaped like that: it is a transparent method around the plain macro
   `rooted1`, and for that shape the order does not change.
3. The code for the other order is unreachable, and wrong. `rooted` replaces a parameter by
   `'{ CaptureMarker.root[a]($scope, ${ Expr(slot) }) }` (line 112); a spliced argument arrives wrapped in `Inlined`,
   and `path` matches the marker's arguments as `Apply(_, List(scope, Literal(IntConstant(slot))))` (line 74), a bare
   literal. The match fails, line 77 wraps the root marker in a slot marker, and both `@compileTimeOnly` messages
   are reported. The report says "6b strips the `Inlined` wrapper" (lines 58, 142): `rootOf` strips the wrapper around
   the root term (line 21), not around the marker's arguments, which is what review F15 of section 23 was about.

**Reproduction.**

* Experiment 7: at the end of typer, `queryFirst[Zoo] { z => select(z).where(z.cage === null) }` is
  `PathCapture.rooted1[probe.model.Zoo, probe.dsl.Query]((z: probe.model.Zoo) => …)`, unexpanded, with `z` intact.
* Experiment 8: an operator-like macro inside the lambda reports "parameter u" for `query`, `queryFirst` and
  `query2First` of the reviewed test DSL (O3 to O5) and for `query` and `queryFirst` of the review DSL (O1, O2); O6
  shows the reviewed `OrderProbe` for comparison. The same on 3.10.1 (experiment 9).
* Experiment 11: with `rooted1` to `rooted4` declared `transparent inline` in the copy, the detector reports "root
  marker" for a transparent entry point (and still "parameter u" for a plain one: both the consumer's entry point
  and `rooted` must be transparent for the outer macro to run first). 27 cases with a transparent entry point that
  pass as built then fail to compile; 23 of them with "the entity parameter of a query or policy may only be used as
  the root of a property path" and "a property path may only start at an entity parameter of the entry point (query,
  policy) being built", which is the unstripped argument. One transparent case still compiles, a policy whose body
  is a context function (C11); why was not examined.
* Experiment 12: with the two arguments stripped at line 74, the other four of the 27 still fail: an inline fragment
  with a plain parameter (C15, D14: "a path starts at an entity parameter …, not at `u$proxy1`"), a member whose type
  depends on the parameter (C37) and a generic entry point over `E <: Keyed[?]` (C41), both with type errors. So the
  two orders would not be equivalent even with the wrapper stripped.

**Consequence.** For users nothing is broken today: every DSL shape tried behaves the same with a plain and a
transparent entry point. But R-P12 is marked handled and verified on the strength of tests that cannot see the other
order, and the fallback it describes would fail for every query if a compiler ever expanded the outer call first.

**Suggested resolution.** Either (a) state the truth and shrink the code: on 3.9.0 and 3.10.1 the operators always
expand first, whatever the entry point is declared as; `CaptureMarker.root` is only the rejection marker for a
parameter used outside a path; remove the root-marker branch of `path` (lines 23, 57, 74 to 75); correct 23.3, R-P12,
criterion (7), sections 20 and 21, the report and the two source comments; rename the tests to "plain and
transparent entry points"; add a test that fails when the order changes (the detector of experiment 8), which is
what R-P12 needs. Or (b) keep the fallback and make it real: strip the arguments at line 74, test it through a
test-only transparent variant of `rooted`, and resolve or document the four differences of experiment 12. (a) is the
smaller and the honest one; (b) is only worth it if a compiler that expands outer-first is expected.

### F2 (major): the selector accepts what the resolver does not resolve, and `V` is not always the resolved type

**Place.** `docs/ARCHITECTURE.md` 23.3 (line 2091: "so that the macro accepts exactly what the resolver resolves and
`V` is the type the resolver reaches **[V]**"; line 2102: "A conformance test compares `V` with the resolved
`valueType` for every row of the table"), R-P17 (line 1816), criterion (2) (line 2392), 23.9. Report, section 8, row
(2). `path/…/PathMacros.scala` lines 51 to 55, 68 to 72, 89 to 95, 206 to 227, 254.
`resolution-tests/src/main/scala/…/model/PathScenarios.scala` lines 32 to 46. `resolution/…/ResolvedPath.scala`
line 190.

**What is wrong.** For the shapes below the selector compiles, with a precise `V`, and the resolver either fails or
reaches another type. All reproduce on 3.9.0 and 3.10.1 (experiments 3, 9, 14; the model is `probe/model/Model.scala`).

| Declared | Selector | Static type | Resolver |
|---|---|---|---|
| `val w: Property[? <: Animal]` | `_.w` | `PropertyPath[Zoo, Animal]` | `valueType` is `? <: Animal` |
| | `_.w.get.name` | `PropertyPath[Zoo, String]` | fails: "Zoo.w.name, step 2 (name): ? <: Animal has no logical properties (23.3)" |
| `val ws: ListProperty[? <: Animal]` | `_.ws.each`, `_.ws.each.name` | `…, Animal]`, `…, String]` | `? <: Animal`; fails |
| `val wm: MapProperty[String, ? <: Animal]`, `val jl: java.util.List[? <: Animal]`, `val sl: List[? <: Animal]` | `_.wm.eachValue.name`, `_.jl.each.name`, `_.sl.each.name` | `…, String]` | fail likewise |
| Java `List<? extends JBase> getItems()`, `Map<String, ? extends JBase> getByName()` | `_.getItems.each.getName`, `_.getByName.eachValue.getName` | `…, String]` | fail: "? <: JBase has no logical properties" |
| `val star: Property[?]`; a Java raw `List getRaw()` | `_.star`, `_.getRaw.each` | `…, Any]` | `valueType` is `?` |
| root `Crate[? <: Animal]` | `PropertyPath[Crate[? <: Animal]](_.value.get.name)` | `…, String]` | fails |
| `val same: keeper.type` (a holder), `val sameAnimal: plainAnimal.type` | `_.same`, `_.sameAnimal` | `…, Dog]`, `…, Animal]` | `keeper.type`, `plainAnimal.type` |
| | `_.same.get.name`, `_.sameAnimal.name` | `…, String]` | fail: "keeper.type has no logical properties" |
| `object Config { val limit = Property(3) }` in the class | `_.Config.limit` | `…, Int]` | fails: "Zoo has no logical property Config" |
| `protected val prot`, `private val priv` (selector written in the class), `@unreflected val hiddenMember` | `_.prot`, `_.priv`, `_.hiddenMember` | compile | fail: "Zoo has no logical property …" |
| `class Cage` in the class, `val cage: Cage` | `_.cage.bars` | `…, Int]` | fails: "Cage is not described by Reflection (…)": inner classes never are |
| `opaque type Pet <: Animal = Dog`, `val pet: Types.Pet` | `_.pet.name`; root `Types.Pet` | `…, String]` | fail: "Pet has no logical properties" |
| `Base.title: Any`, overridden in `Sub` by `Property[String]`; `def titlePath[E <: Base: TypeToken] = PropertyPath[E](_.title)` | `titlePath[Sub]` | `PropertyPath[Sub, Any]` | `String` |
| the same classes | `PropertyPath[Sub](s => (s: Base).title)` | `PropertyPath[Sub, Any]` | `String` |

Two more of the same kind:

* `val orNull: Animal | Null`: `V` is `Animal`, `valueType` is `Animal | Null`. The compiler treats the two as one
  type without explicit nulls, but `TypeToken[V].tpe == valueType` is false. The project's test knows:
  `PathScenarios.sameType` accepts `v.tpe == reached || v.tpe == withoutNull(reached)` for every case, and the golden
  log says "ok union: … (equal: Scala without explicit nulls treats T | Null as T)". So "equals" in criterion (2) is
  checked with an exemption that the criterion and the report's table do not mention.
* The Java accessor cases of F5, one of which gives a `V` unrelated to the property's type.

In the other direction the resolver resolves what the selector rejects (`Option[User]` and `List[User]` as roots,
F14), so "exactly" fails both ways.

**Causes.** `PathMacros.argument` (lines 51 to 55) replaces a wildcard argument by its upper bound; its comment says
"the engine reports the upper bound (Q-P42)", but the engine reports the wildcard, and Q-P42 is about writability.
`shape` (lines 68 to 72) classifies every type that is not a class by its first base class, which is right for a
type parameter (23.3) and also swallows singleton types and bounded opaque types, which Reflection reports as
`Singleton` and `Opaque` and the resolver refuses. `member` (lines 206 to 227) checks neither the member's
visibility, nor `@unreflected`, nor that it is not an object. `strip` (line 93) drops an ascription, and line 254
types a member as seen from the qualifier's static type, so an upcast changes `V`.

**Why the tests did not see it.** `paths-value-types` compares 36 shapes built from 23.3's rows; all agree, none has
a wildcard, a singleton or opaque type, a nested object or a member Reflection does not describe.
`HolderNamesSuite` compares name tables, not classifications.

**Consequence.** Paths that compile and fail when they are resolved (softened by R-P14: consumers resolve at
startup), a `V` that is a supertype of what the property holds (wildcards, the bounded helper: sound for reading, but
not "the type the resolver reaches"), and failure messages that do not say why ("? <: Animal has no logical
properties", `ResolvedPath.scala` line 190). R-P18 freezes what compiles with 1.1, so each row has to be decided
before the freeze.

**Suggested resolution.** Decide each row, and write the decision into 23.3's table or 23.9: reject in the macro
what the resolver cannot resolve (a step after a wildcard argument, a singleton or opaque type before a step, a
nested object, a non-public or `@unreflected` member, an inner class, an upcast by ascription), or resolve it in the
engine (a wildcard by its upper bound, which Reflection's `Wildcard(lower, upper)` carries); say what `V` is for a
wildcard holder and for a bounded helper over a covariantly overridden member. Add the shapes of experiment 3 to
`paths-value-types` and to the rejection suites; make the `| Null` exemption explicit per case or remove it; give
`Wildcard`, `Singleton` and `Opaque` their own reasons in `PathResolution.modelOf`. Until then the **[V]** of 23.3's
sentence and of R-P17, and "met" for criterion (2), claim more than the evidence shows.

### F3 (major): a selector whose `V` depends on the entity instance crashes the compiler

**Place.** `path/…/PathMacros.scala` lines 131 to 133 (`selector` uses the computed `v` as a type argument of the
expansion) and line 254 (`sel.tpe.widenTermRefByName`).

**What is wrong.** When the reached type mentions the selector lambda's parameter, the expansion's type refers to a
parameter that no longer exists, and the compiler dies while pickling:
`java.lang.AssertionError: assertion failed: unresolved symbols: parameter _$1 (line …) when pickling …`, on 3.9.0
and 3.10.1. In sbt the user sees the compiler's stack trace, not a positioned error (`02a-probe-compile-crash-keyPath.log`).

**Reproduction** (experiments 2, 3, 9, 17, 18):

* an abstract type member: `trait Identified { type Id; val id: Property[Id] }`, then
  `PropertyPath[Identified](_.id)` and `def identPath[E <: Identified: TypeToken] = PropertyPath[E](_.id)`;
* a wildcard-applied bound or root: `abstract class Keyed[K] { val key: Property[K] }`, then
  `def keyPath[E <: Keyed[?]: TypeToken] = PropertyPath[E](_.key)`, `PropertyPath[Keyed[?]](_.key)`,
  `PropertyPath[Crate[?]](_.value)`, `PropertyPath[Crate[?]](_.items.each)`;
* an inner class or a nested object as the member reached: `PropertyPath[Zoo](_.cage)`, `PropertyPath[Zoo](_.Config)`.

The capture protocol compiles for an inner-class member and for `E <: Keyed[?]` (C36, C37, C40, C41); an abstract
type member was not tried there.

**Why it matters.** The bounded helper is the form 23.3 recommends for generic code, and the policy pilot uses it
(`entityRules[E <: AbstractEntity: TypeToken]`). A base class with a type parameter or a type member for its id is
the usual shape of the JPA-style applications the section is written for, and `E <: AbstractEntity[?]` is how a
generic repository bounds them.

**Suggested resolution.** After the walk, test whether `v` refers to the lambda's parameter. Then either compute `V`
as seen from the root type (the abstract member or the wildcard widened to its bound, which makes `V` an upper bound
and should be said in 23.3), or reject with a message that names the member and the cause. The same check belongs
in `CaptureMacros.path`. Add the shapes as tests that run the compiler, as `MarkerOutsidePathSuite` does.

### F4 (major): "paths ship as 1.1 after 1.0" (Q-P53) cannot be carried out from this tree

**Place.** `docs/ARCHITECTURE.md` Q-P53 (line 1912), 23.10 (line 2388), R-P18; `docs/phase6/report.md` section 12
(lines 336 to 337) and section 14; `CLAUDE.md`, "Next step"; `build.sbt` lines 30, 46 to 56, 112 to 141, 285 to 287;
`project/ApiCheck.scala` lines 20 to 22, 36 to 41; `docs/evidence/E-P60-api-additions.txt`.

**What is wrong.** The plan is: publish 1.0, set `SCALA_EE_API_BASELINE`, ship paths as 1.1 with
`SCALA_EE_PATH_API_BASELINE` set after it, "the path artifact's first release is 1.1". But:

* the repository has no commit, so the only tree that exists already contains phase 6;
* the engine depends on the path artifact (`resolutionMatrix.dependsOn(coreMatrix, pathMatrix)`) and contains
  `resolve(path)`, `ResolvedPath` and the path cache;
* the path artifact is published like the others: only the Scala Native rows have `publish / skip`, the version is
  `ThisBuild / version`, and the root project aggregates `path` and `pathJS`.

So "publish 1.0" from this tree releases `scala-ee-property-path` 1.0 and an engine 1.0 with the path API in it.
Paths are then released without their freeze check (`SCALA_EE_PATH_API_BASELINE` stays unset "until 1.1"), and under
early semantic versioning (Q-P48) and R-P18 they are frozen from that moment, before F1 to F3 and F5 to F10 are
decided. The alternative, a 1.0 without paths, exists nowhere: E-P60 had to reconstruct it ("The repository has no
history, so the baseline engine is this working tree's engine without phase 6's additions"), and such a
reconstruction is not the tree that E-P49 or E-P64 verified. Skipping only the path artifact's publication would
leave the engine's POM pointing at an artifact that does not exist. Nothing in the report, the architecture document
or `CLAUDE.md` says which of these is meant.

**Derivation.** From the texts and the build, as cited; `git log` reports "your current branch 'master' does not
have any commits yet".

**Suggested resolution.** The owner decides one of: (a) paths ship in 1.0: revise Q-P53, set both baselines to the
1.0 release, and decide the findings that change what compiles first; (b) 1.0 without paths: commit the pre-phase-6
state as its own commit (the core is unchanged; the engine without `ResolvedPath.scala`, `resolve(path)`, the cache
and the dependency, as E-P60's script builds it), verify that tree, release it, then add phase 6 as the next commit;
(c) release the engine and the path artifact together as 1.1 and only the core as 1.0. Either way, correct the
"Next step" of `CLAUDE.md` and section 12 of the report. Related, and the owner's too: a release cannot depend on
`scala-ee-reflection-api` `0.1.0-SNAPSHOT` (`build.sbt` line 106; see the follow-ups).

### F5 (minor): Java accessors are named differently by the selector and by the resolver

**Place.** `path/…/PathMacros.scala` lines 195 to 200, 255 to 257; `docs/ARCHITECTURE.md` 23.3 "Java members".

**What is wrong** (experiment 3; `probe/jmodel/JBase.java`, `JRec.java`):

* `record JRec(String value, String getLabel)`: `_.getLabel` gives the step `label`, because the `get` rule (line
  197) is tried before the record rule (line 199). 23.3 says "a record accessor and a field are named as written".
  The resolver: "JRec has no logical property label".
* On a record every parameterless method passes as an accessor: `_.shout()` gives `Member("shout")`, which does not
  resolve, although the message for other Java methods says "not a bean getter … or a record accessor".
* A class with `boolean isFlag()` and `String getFlag()`: `_.getFlag` is a `PropertyPath[JBase, String]` with the
  step `flag`, and the resolver's `flag` is `Boolean`. This is the one case found where a path compiles, resolves,
  and its `V` is not the type of the property it names.

**Suggested resolution.** For a record accept its components only, as written, before the bean rules; for an
`isX`/`getX` pair follow the accessor Reflection chooses and state the rule in 12.3, or reject the pair as ambiguous;
add the three cases to `JavaGetterSuite` and `JavaMembersSuite`.

### F6 (minor): a refined holder type throws inside the macro

**Place.** `path/…/PathMacros.scala` lines 64 to 66, 73.

**What is wrong.** `val refined: Property[String] { def extra: Int }`: `PropertyPath[Zoo](_.refined)` and
`_.refined.get` fail with "Exception occurred while executing macro expansion. java.util.NoSuchElementException:
head of empty list … at …PathMacros$.shape(PathMacros.scala:73)" (experiment 3). A refinement is not an
`AppliedType`, its type symbol is `Property`, the argument list is empty, and `args.head` throws.

**Suggested resolution.** Classify through the refinement's parent, or reject the type with a message; a rejection
test.

### F7 (minor): the exact type check rejects numeric literals of another width on plain members

**Place.** `path/…/CaptureMacros.scala` lines 62 to 67; `docs/ARCHITECTURE.md` 23.3 (the capture protocol, item 1),
23.9; `docs/phase6/report.md` section 6.

**What is wrong.** With operators on plain types, the form 23.3 recommends for JPA-style entities,
`a.price gt 1000` for `var price: Long` is rejected: "the operator takes a path of type scala.Long | scala.Int, this
path has type scala.Long: an operator's type must be exactly the path's type …" (C32, D01; D10 for an `Int` member
and a `Long` value). `1000L` compiles (D02), and an operator on a holder accepts `o.total === 1` (D11). In plain
Scala `price > 1000` is ordinary code, and a DSL author cannot make it compile without one overload per numeric
type. Neither 23.3, 23.9 nor the report says so; the JPQL pilot writes `1000L`.

**Suggested resolution.** Document the limit and the message in 23.9 and in the pilots' section, or accept a numeric
literal that widens to the path's type in the exact check. To be decided before 1.1, since it changes what compiles.

### F8 (minor): a captured path is rooted at the lambda parameter's declared type, not at the entry point's

**Place.** `path/…/CaptureMacros.scala` lines 56 to 59, 110 to 112; `PathCapture.scala` lines 31 to 40.

**What is wrong.** `query[User] { (e: Entity) => select(e).where(e.id === 1L) }` compiles, because a function of a
supertype is a `User => Query`, and captures `Entity` and `Entity.id`: the result reports "equal to the selector form
on User: false; on Entity: true" (D21, D22). A consumer that takes slot 0 for the entity of `query[User]` gets paths
rooted at another class, silently.

**Suggested resolution.** `rooted` knows its type arguments: require each parameter's declared type to be exactly
the entry point's (a compile error otherwise), or root the paths at the entry point's type.

### F9 (minor): `PropertyPath.fromSteps` keeps the caller's array

**Place.** `path/…/PropertyPath.scala` line 76 (`steps.toIndexedSeq`), lines 29 to 30, 46 to 48.

**What is wrong.** `fromSteps(token, arr*)` wraps the caller's array without copying. After `arr(0) = Member("active")`
the path renders `User.active`, keeps the hash of `User.name`, equals neither path, and `resolve` returns the cached
resolution of `name` (`String`) for it, through the identity shortcut of `equals` (R01). `fromSteps` is the
consumers' builder and an expansion target (23.4); the macros pass fresh arrays, so only hand-built paths are
affected.

**Suggested resolution.** Copy the steps (B-P15 has room: 15 ns of 200), or state in the API documentation that the
argument must not be changed afterwards.

### F10 (minor): the markers do not work inside an inline method, which is the prescribed form of a fragment

**Place.** `docs/ARCHITECTURE.md` 23.3 "Fragments" (line 2160), 23.9 (line 2377); `path/…/Markers.scala` lines 9 to 17.

**What is wrong.** 23.9 prescribes `inline def isActive(inline u: User) = u.active === true` for a fragment. A
fragment that walks into a collection does not compile:
`inline def inCity(inline u: User, c: String): Predicate = u.addresses.each.city === c` fails with "value city is
not a member of Any", and so does a selector with a marker inside an inline method,
`inline def cityPath: PropertyPath[User, ?] = PropertyPath[User](_.addresses.each.city)` (the cases named F1 and F2
of experiment 13). The markers are transparent inline extensions declared as `Any`, and the compiler does not expand
a transparent call inside the body of an inline method; 3.10.1 says so in a note, 3.9.0 gives only the bare message.
A fragment or selector without a marker works there (the cases named F3, F4).

**Suggested resolution.** State the limit in 23.9 with the message; a fragment that needs a marker takes a
`PropertyPath` value or is written at the call. No code change is known that lifts it.

### F11 (minor): B-P14 is met, but not "with a wide margin", and its worst case sits on the edge of its own scope

**Place.** `docs/ARCHITECTURE.md` 17.3 (line 1659), 23.8 (lines 2358 to 2361), Q-P58 (line 1917);
`docs/evidence/E-P63-jmh-paths.txt`; `docs/phase6/report.md` 7.1;
`benchmarks-paths/src/main/scala/…/PathBenchmarks.scala`.

**What is wrong.** 17.3 says both budgets were "met with a wide margin (E-P63)". Q-P58 itself puts the slowest
budgeted case, `Box[Int]` with 1,000 paths cached, at 71 % of B-P14 (35.31 of 50 ns). That case is exactly the bound
of the budget's scope ("with up to 1,000 paths cached"), the time doubles between 3 and 1,000 cached paths (17.53 to
35.31 ns) for a reason the evidence calls "not examined", and the 997 filler paths are synthetic: chains
`Node.next…name` of up to 997 steps from one class, where an application caches short paths from many roots. The
numbers are taken with the forks pinned to the performance cores at high priority, which is the project's
convention since phase 1; the unpinned first run "gave about twice the times" and was discarded without its numbers,
and by that factor `Box[Int]` would not have met 50 ns. B-P15's "O(steps) allocation" rests on one length (three
steps, 160 B and 144 B). The method is otherwise sound: equal but not identical paths are looked up, so the equality
check is measured, with a `HashMap.get` as the floor and `-prof gc` for allocation.

**Judgement of Q-P58.** Deciding the budgets as proposed is defensible on the evidence. What is not is the wording
in 17.3, and leaving the growth unexplained while the budget ends where the measurement ends.

**Suggested resolution.** Replace "with a wide margin" by the numbers. Explain the growth before 1.1 (profile one
fork; a parameter of 100 and 10,000; filler paths shaped like an application's), or say in 23.8 that the bound of
1,000 is the measured range, not a property of the design. Keep the discarded run's numbers in the evidence.
Measure B-P15 at a second length if "O(steps)" is to stay a budget.

### F12 (minor): after the freeze, an internal refactoring of the macro objects fails `apiCheck`

**Place.** `api-check/exclusions.txt` lines 10 to 14; `path/…/PropertyPath.scala` lines 60 to 67, `PathCapture.scala`
lines 28 to 40, `Markers.scala` lines 11 to 17.

**What is wrong.** The exclusions file says the path artifact needs no rule of its own because its macro objects
are `private[property]`. Each public inline method that splices one of them makes the compiler generate a public
accessor: `PropertyPath$.inline$PathMacros()`, `PathCapture$.inline$CaptureMacros()`,
`Markers$package$.inline$PathMacros()` (experiment 10). TASTy-MiMa counts them as API. Experiment 19: a refactoring
that changes nothing a consumer can see (three renames inside the private objects, the marker macros moved behind a
new private object) gives MiMa 0 problems and TASTy-MiMa 1: "MissingTermMember: …Markers$package.inlinePathMacros …
does not have a correspondant in current version". Once `SCALA_EE_PATH_API_BASELINE` is set, the names of the macro
objects are frozen by accident, or the check is red for a change that breaks nobody: a consumer's class files and
TASTy never refer to these accessors, which are used only while a call is expanded, against the same version of the
artifact.

**Suggested resolution.** Add an `exclude` rule for the inline accessors of the path package to
`api-check/exclusions.txt` before the baseline is set, with experiment 19 as its test, and correct the file's
comment. Separately: `private[property]` reaches across the three artifacts; the engine's shipped code uses none of
the path artifact's private members today (only the tests `HolderNamesSuite` and `OrderProbe` do), and
`private[path]` would keep it so.

### F13 (minor): the status texts disagree with each other

**Place and what is wrong.**

* `docs/ARCHITECTURE.md` line 56 (contents): "23. Unified property metamodel (proposal, draft 0.11)"; line 21: "Draft
  0.11 adds section 23, a proposal as a whole". Section 23 is decided and implemented.
* Line 28: "The artifacts are `scala-ee-property` and `scala-ee-property-resolution`": the path artifact is missing.
* Section 1 (line 104) and Appendix C, row 0.14 (line 2499): "all four targets"; 23.10, section 21 and the report's
  section 9 count five (HotSpot, native image, Node.js after `fastLinkJS` and after `fullLinkJS`, Scala Native).
* 17.3: "met with a wide margin" against Q-P58's 71 % (F11).
* `README.md` lines 25 to 28: the engine "runs on the JVM, as a native image and on Scala.js", without the Scala
  Native row phase 6 gave it (Q-P57); "Four consumer pilots", where the layout table below names seven; "Scala
  Native as a link check", also in `CLAUDE.md` (line 136) and `build.sbt` (lines 4, 46: "linked only"), although
  the Native rows are now run and compared with the golden files (`resolutionNativeCheck`, `pilotsNativeCheck`).
* `docs/guide.md` does not mention paths (no occurrence of `PropertyPath` or `PathCapture`). The README presents
  them as a feature (lines 33 to 36), and its "Using it" paragraph (line 39) names the guide for the core and the
  engine only: a user finds paths documented nowhere but in the architecture document.
* All of them repeat "both expansion orders" (F1) and "`V` equals the resolved `valueType`" (F2) as verified, and
  "paths ship as 1.1 after 1.0" (F4).

**Suggested resolution.** One pass over the status line, sections 1, 20, 21 and 23, Appendix C, `README.md` and
`CLAUDE.md` after the major findings are decided; a section on paths in the guide before 1.1.

### F14 (info): `resolve` does not validate hand-built paths and roots

**Place.** `resolution/…/ResolvedPath.scala` lines 58 to 190 (`PathResolution`; `modelOf` at lines 175 to 190),
`PropertyResolver.scala` lines 25 to 31.

**What was seen** (X04): roots built by hand resolve silently when they make no sense: `Crate` applied to no
argument (`Crate[].value: Crate#0`), to two (`Crate[Int, Int].value: Int`), `User[Int].name`, the unapplied `Crate`
(a type parameter as `valueType`); `String`, `Int` and an `Unsupported` type resolve as empty paths; `Option[User]`
and `List[User]` are accepted as roots, which the selector rejects. A `null` step gives `scala.MatchError: null`, a
`null` path a `NullPointerException` from the map. The arity is not this phase's code (Q-P43), but `fromSteps` makes
it reachable for every consumer.

**Suggestion.** Check the arity where an applied type's model is built; let `resolve` reject a root that is not a
class or an applied class with the selector's message; fail a `null` step with a `PathResolutionException`.

### F15 (info): messages that mislead

* `query[User] { case u => select(u) }`: "a path starts at an entity parameter of the entry point … being built, not
  at `u`" (D18, C44); the cause is the pattern-matching lambda.
* `query[User](body)` with a method reference: "the entity parameter of a query or policy may only be used as the
  root of a property path" (D17); the cause is that the argument is no lambda written at the call. A lambda held in
  a value gets the right message (D19).
* A wildcard, a singleton type and an opaque type all fail with "… has no logical properties" (F2).
* `ResolvedPath.child` with the property object of the base class's model or of another resolver: "id is not a
  logical property of User in this resolver's model" (R03), although `User` has a property `id`. 23.9 names the
  other-resolver case, not the base-class one, which every consumer that works with `baseTypes` meets.
* `_.optList.get.each.name` for `Option[List[Animal]]`: "each cannot be applied to …List[…] here". An `Option` of a
  collection cannot be walked at all, by the table of 23.3; the message does not say that.
* `PathResolutionException` embeds the text of Reflection's exception and chains no cause.

### F16 (info): what the 1.1 freeze covers, beyond the list of 23.4

* `Captured` is a case class: `copy`, `unapply`, `productElement`, `_1` to `_3` and `fromProduct` are frozen with
  it, and a fourth field later is binary incompatible. If only `apply` and the three accessors are meant, a final
  class with a companion `apply` freezes less. As a case class it is also `Serializable`, which `PathScope` and
  `PropertyPath` are not.
* `PropertyPath`'s private constructor is public in the class file; `PathScope` has a public constructor by design
  (the JPQL pilot calls it); `ResolvedStep` is a case class; `ResolvedPath` compares by identity and `child`,
  `elements`, `keys` and `values` return new objects each time (R04), so identity holds only for `resolve`.
* The macros recognise the markers by name strings (`endsWith("PathMarker$")`, the owner's full name), so a rename
  of the marker objects breaks expansion without a compile error in the path artifact itself.
* Every expanded call site embeds Reflection's `new TypeToken(Type.Class(SymbolId(…)))`: a consumer's class files
  depend on the binary API of `scala-ee-reflection-api`, which is `0.1.0-SNAPSHOT` here.
* One canonical path can have two static `V` (R13: `PropertyPath[Sub, Any]` from a bounded helper equals
  `PropertyPath[Sub, String]` and resolves to the same object).
* By R-P18 "changing what compiles" after 1.1 is a major version. F1, F2, F3, F5, F7 and F8 each change what
  compiles when they are fixed, so they are decisions for before the freeze.

### F17 (info): tests whose names promise more than they assert

* `CaptureRejectionSuite`, "N3 … on invariant holder operators" and the `isEqualTo` case assert only that some error
  exists; criterion (6) says "with its message".
* `ConcurrentResolutionSuite` exercises `resolve[T]` only. The review's stress of `resolve(path)` (R11: 8 threads,
  3,000 fresh resolvers, six paths) found one object per path and no failure, so the code is right; the suite just
  does not cover the new cache.
* `HolderNamesSuite` checks names against classes, not that the two classifiers agree on a type (F2).
* Criterion (4), "different modules": `SeparateCompilationSuite` uses main and test sources of one module, as the
  report says. The review compared paths from the probe's model module with paths compiled at run time in another
  compilation (R02, R05, R13, X05, X06): equal, hash equal, one cached object.
* `capture-orders` and "in both orders" (F1); `paths-value-types` (F2).

### F18 (info): the implementation is more lenient than 23.9 in two places

* A fragment that is an `inline` method with a *plain* parameter is accepted (C14, C15, D13, D14), because the
  compiler passes a parameter reference through without a binding. 23.9 says the parameter must be `inline`. A
  fragment that is a plain method is rejected, as 23.9 says (D15, D16).
* A use of the entity parameter in code the compiler removes is accepted:
  `query[User] { u => if false then println(u.name.get); select(u) }` compiles (C42). Nothing is read, since the
  code is gone; but "any other use … fails to compile" has this exception.

### F19 (info): `-Yexplicit-nulls`

With explicit nulls, `V` of a Java member is a flexible type that Reflection's macro cannot convert:
`PropertyPath[JBase](_.getName)` has the static type `PropertyPath[JBase, (String)?]`, and a `TypeToken` for it is
`Unsupported(type form not handled: (java.lang.String)?)` (N01). The capture protocol works there (N02, N03). The
project does not claim support for the option; worth a line in 23.9.

### F20 (info): A-P11 holds under a precondition the report does not state

`Ref[T].get` resolves as an ordinary step because the pilots' `Ref` is declared in a module that Reflection's plugin
describes (`pilots/…/model/refs/Refs.scala`). An ORM that ships `Ref` in a library must have that library described
by Reflection, or every path through a reference fails with "Ref is not described by Reflection". True to the
design (23.9, "a class outside Reflection's scope"), but it is the ORM's requirement and belongs in the request of
Q-P54.

## Checked and found correct

* **The baseline.** The 85 JVM tests and the project's whole check set pass in the copy on 3.9.0, the native image
  and Scala Native included, with the counts and line numbers E-P64 reports (experiments 1, 15).
* **No entity at run time.** A selector's lambda is never part of the expansion; `rooted` splices the body without
  the lambda and replaces every use of a parameter by a `@compileTimeOnly` call or a `Captured`. No probe found a
  use that survives to run time (C27 to C30, C42 to C44, D15 to D17, D28); `capture-effects` counts constructors in
  the model, and its zeros are real.
* **The selector on the shapes of 23.3.** Scalar, list, set and map holders, read-only holders, `Option` declared
  and in a holder, `Option[Option]`, nested collections, holders held as values, tuples, `Either`, `Array`,
  `java.util.Optional`, functions, type aliases and alias type members, opaque aliases at the end of a path,
  intersections, `lazy val`, `given` members, inherited members, members named `each`, `get`, `type` or with a space,
  subclasses of applied generics, abstract roots, Java getters, fields and record components, a Scala class extending
  a Java bean: accepted or rejected as the table says, with `V` equal to the resolved `valueType` wherever the path
  resolves (experiments 3, 14, 17; the project's `paths-value-types`, which also covers set and read-only holders,
  in experiment 15). Local values, operators, conditionals, extension methods, implicit conversions,
  downcasts and other objects are rejected (X01, X07 to X09, `PropertyPathSuite`). `all` works with no selector and
  reports a wrong one (X02, X03). Every rejection of E-P58 has a test.
* **The capture protocol as built.** A DSL compiled apart and outside the package works with plain and transparent
  entry points, nested two and three levels in every mix, `rooted1` to `rooted4`, a context-function policy,
  combinators, local values, closures, local defs, by-name arguments, lazy vals, `match` and `try`, generic entry
  points, fields, default arguments, givens, constructor arguments, anonymous classes, class methods and forwarding
  inline methods (C00 to C25, D23 to D29); scopes differ per evaluation and shadowing is handled (C45, C46); a path
  at another lambda's parameter, a method parameter or an outer value is rejected (C27 to C30); the exact check
  rejects what it should (C31, C33, the suites); `-Xcheck-macros -Ycheck:all` finds nothing (experiment 5); no lint
  warning comes from an expansion (14b).
* **Equality, hash and the cache.** Paths built by a selector, by composition, by `fromSteps` from a `Vector` or a
  `List`, and by `child` are equal, hash equal and resolve to one object (R02); alias and helper roots are equal
  (R05); union and intersection arguments in either order give equal roots (X05, X06); hash codes are the same in
  separate runs and compilations (R12, M09); concurrent `resolve(path)` gives one object (R11); a failed resolution
  is not cached; `/` composes at entity-typed ends and after `each` (R09), and refuses other ends at compile time
  (R07, R08).
* **Dependencies.** The path artifact depends on Reflection's api only; its forbidden-API scan forbids the core's 45
  classes by name, also nested and companion classes, and finds none; the engine's shipped code uses no
  `private[property]` member of the path artifact; the newest file of the core is older than the delegation of phase
  6 (E-P56), of the path artifact and the engine older than the first pilot of phase 6.
* **The pilots.** All three use public API only (`PropertyPath`, `PathStep`, `PathCapture`, `PathScope`, `Captured`,
  `resolve`, `ResolvedPath`, the models), so "needed no change to Property" is consistent with the code and the file
  times; section 6's remarks on `gt`'s precedence, the `writable` overload and the scope per `where` lambda are
  accurate.
* **Scala versions.** All probes give the same results on 3.10.1 as on 3.9.0, except three cases that only 3.9.0's
  compiler rejects, with an error of its own that has nothing to do with the library (X11, Y05, Y06).
* **Evidence and bookkeeping.** Appendix A has rows for E-P51 to E-P64 and `docs/evidence/README.md` their commands;
  the report's test counts match the suites; the difference of two core tests between the Scala versions is
  explained; CI runs the groups of E-P64 (unverified on runners, as the report says); `E-P62` is a fair order of
  magnitude, measured without Reflection's plugin and with other processes running, as it states.

## Not reproduced or not checked

* JMH (E-P63): judged from the evidence and the benchmark code only, as instructed.
* The scripts of E-P60, E-P61 and E-P62 were read, not rerun.
* The project's own checks on Scala 3.10.1 (E-P64's first half): only the review's probes ran on 3.10.1.
* The CI workflow on its runners; A-P13 in the IDE.
* What the resolver does with a refined holder type: the macro dies first (F6).

## Follow-ups outside the brief

* Reflection's repository is 51 commits past the verified snapshot `0edbb13` (its head is "the release of 1.0.0"),
  and `~/.ivy2/local` holds a `1.0.0-SNAPSHOT` of its api (JVM only) beside `0.1.0-SNAPSHOT`, not written by this
  session; this build still names `0.1.0-SNAPSHOT`. Which Reflection a release depends on is the owner's and
  Reflection's question.
* The untracked top-level file `Scala-EE-ORM-Architecture.md` belongs to no section of this project.
* The `@main` finding of E-P61 is Reflection's.
* `build.sbt` line 46 says "The JVM rows are the published ones", but only the Native rows set `publish / skip`: the
  Scala.js rows would be published too. Probably intended; the comment or the setting should say so.

## Files of this review

`target/phase6-review/findings.md` (this file); `out/` (the outputs above); `scripts/run-sbt.ps1`; `copy/` (the
copy, with `copy/probe/` and the 19 lines appended to `copy/build.sbt`); `api-exp/` (experiment 19: the old classes,
the originals of the three patched files, the tool's arguments).
