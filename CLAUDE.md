# Scala EE Property — instructions for agents

## What this project is

Scala EE Property is the observable-state foundation of the Scala EE family: `ReadOnlyProperty[T]`, `Property[T]` and
the read-only and writable list, set and map properties, with change and invalidation listeners, computed values,
bindings and batches. Its consumers are the future JSON mapper, the ORM, validation, UI binding (`scalajs-ui`), domain
models, application state and the Anjunar Saga Engine. It runs on the JVM, in a GraalVM native image and on Scala.js.

State (2026-12-13): 1.1.0 is released; master is 1.2.0-SNAPSHOT, `1.1.x` and `1.0.x` are the release lines (`apiCheck` against `SCALA_EE_API_BASELINE=1.1.0`, additions only). Architecture draft 0.26: XR-O2's cost measured (E-P82, the Anjunar stack plan's A-P2): B-P6, B-P7, B-P8 and B-P11 in an A/B before XR-O2 and in v1.0.0, B/A 0.999, allocation identical (17.3). Policy draft 0.10 (2026-12-09): `prepare` walks the elements of a Scala collection, an array of objects and a map's values in a plain member as a holder's (7.2, the Anjunar stack's F-C4-15, E-PP13; the test model's `Shelf`, `ManagedSuite`). Policy draft 0.9: A-P3, the policy's CDI module `policy-cdi/` (`scala-ee-property-policy-cdi`, JVM and Scala.js, on Scala EE CDI 1.0.0 from Maven Central; suites in `policy-cdi-tests/`, in the CI's policy step and in `policyForbiddenApiCheck`; `docs/policy/cdi-module.md`, E-PP12). Draft 0.25: XR-O5 built for 1.1, the containment hook of 7.10 (`containment(hook)` on list, set and scalar holders, `Containment[-A]`; Q-P71 [D] as recommended under the owner's delegation of 2026-12-08, agreed by the ORM; E-P80 the model, E-P81 the verification and an A/B against v1.0.0: B-P2 3.77 to 4.42 ns, still within 5 ns, the rest unchanged; conformance scenarios `containment-*`, `ContainmentSuite`, the hooked property of `CollectionPropertySuite`). Draft 0.23: XR-O5, a synchronous hook on collection mutations for the ORM's `@Owner` fields, decided for 1.1 (E-P79, 19.5, phase 8); 1.0 unchanged. Draft 0.22: Q-P54 decided (E-P78). Draft 0.21: collections that load on access (7.9, `unload`, `fill`, `isLoaded`, `load()`, `Property.inPropagation`), the ORM's XR-O2, decided by the owner (Q-P70, E-P77) and published locally as 1.0.0-SNAPSHOT for the ORM; draft 0.20 recorded the requests of the family's other members (19.5). Draft 0.19: the JavaFX bridge ships with 1.0; prepared for the release of 1.0 (`docs/release.md`): Reflection 1.0.0,
version `1.0.0-SNAPSHOT` in `version.sbt`, POM metadata, the MIT licence (the owner's choice for the whole family),
signing and staging; the family is published to Maven Central together once every member is at 1.0. Phase 7a, the JavaFX bridge (`javafx/`, `javafx-tests/`), is implemented,
verified on Scala 3.9.0 and 3.10.1, on HotSpot and in a native image, and documented (E-P73 to E-P76;
`docs/phase7/report.md`; the guide's section 11). The owner decided against an independent review of 7a (2026-12-05). The owner decided Q-P67
(package name kept), Q-P68 (the bridge computes list changes itself, JavaFX's builder is buggy, A-P14 failed) and
Q-P69 (rules 2 and 9: a correction does not reach a control bound with `bindBidirectional`). 7b, JCommander's spike,
is the consumer's. Draft 0.16: section 24, the JavaFX bridge `scala-ee-property-javafx` (JVM, the core and
`javafx-base` only, no UI library), was decided at the request of the JCommander architecture: ADR-P14 *Accepted*; the
owner decided its placement in this repository (Q-P63, E-P69) and Q-P64 to Q-P66 as recommended (E-P72).
Draft 0.15: Phase 6, section 23 (the unified property metamodel), is done under the
owner's delegation of 2026-12-04 (E-P56; `docs/phase6/report.md`, E-P60 to E-P64) and independently reviewed (Claude
Fable, effort max, at the owner's request, E-P65; report section 15): every finding resolved or documented (E-P66 to
E-P68); Q-P61 (what a selector accepts) and Q-P62 (one expansion order) decided under the delegation; the owner decided
Q-P59 (Scala EE Reflection 1.0, one local snapshot of Property for validation) and Q-P60 (the paths ship with 1.0, which
revises Q-P53). Phase 6 delivered:
canonical paths `PropertyPath[E, V]` in the artifact `scala-ee-property-path` (`path/`, Reflection's api only, no
core; Q-P56), resolved by the engine (`resolve(path)`, `ResolvedPath`), the selector macro over lambdas typed by the
entity and the capture protocol for consumer DSLs (`PathCapture`, `PathScope`, `Captured`), all with Scala Native rows
(Q-P57); pilots in `pilots/` (a policy, a JPQL adapter, an ORM over `Ref` wrappers) that needed no change to Property;
B-P14 and B-P15 decided (Q-P58). Section 23 was reviewed independently before it was implemented (E-P56,
`docs/phase6/section23-review.md`); Q-P50 to Q-P53 and Q-P58 were decided as recommended under the delegation, Q-P56
and Q-P57 by the owner (E-P57). Q-P54, the requests to the siblings, was decided on 2026-12-08 (E-P78): the ORM adopts
paths now, validation in 1.1. The core is unchanged by phase 6.
The owner accepted Q-P1 to Q-P35 and ADR-P01 to ADR-P12 (E-P13),
then Q-P36 to Q-P38 (E-P21, E-P22), and delegated the decisions of phases 2 to 5 (E-P25). Phases 1 to 4 are
implemented, independently reviewed and verified (`docs/phaseN/report.md`; the findings of the reviews of phases 3
and 4 are resolved, E-P44, E-P46). Phase 5 is done up to the owner's part and independently reviewed (`docs/phase5/report.md`,
E-P42 to E-P50, E-P55): the budgets decided (Q-P49, Q-P55), the API check `apiCheck` with MiMa and TASTy-MiMa (Q-P48),
the CI workflow, the user guide `docs/guide.md`. Q-P39 to Q-P49 and Q-P55 were decided as recommended under the
delegation.
Everything starts from `docs/ARCHITECTURE.md`. Read at least sections 1,
4, 5, 8, 12, 18.1, 19.4 and 20 before you change anything; cite its sections, decision records (ADR-Pnn), open
questions (Q-Pn), assumptions (A-Pn), risks (R-Pn), budgets (B-Pn), requirements on Reflection (RR-Pn) and evidence
(E-Pn) by id. Appendix C lists what each draft changed and why.

## The Property Policy (phases PP1 to PP3 built, committed locally, not pushed)

`docs/policy/ARCHITECTURE.md`, draft 0.7 of 2026-12-06, is the architecture of the Property Policy (23.5, Q-P52), written
at the owner's order (step (b) of his answer to the JSON mapper's Q-J3), with his requirement of managed visibility
(`ManagedProperty` of the application). His second requirement of that day, a mode in which everything is allowed so
that the client uses the mapper without a policy, is met by the mapper's own `permitAll`; the policy gets no such mode
(its RQ12, 2.6, 11.2). Its ids carry the letters PP (ADR-PP, Q-PP, A-PP, R-PP, B-PP, XR-PP, E-PP); its evidence is
`docs/policy/evidence/`. The owner decided on 2026-12-06, each as recommended (E-PP2): Q-PP1, the policy is a module
`scala-ee-property-policy` of this repository (`policy/`), not published with Property's 1.0; Q-PP2, closed, an
undecided property fails the start, a type may state a default for its own members; Q-PP3, managed visibility as in the
application, stored behind a store SPI; Q-PP4, a search filters with the property's condition and sorts by a request's
key only where the caller's condition is "always"; Q-PP11, an independent review before anything is built (requested
on Fable with effort `xhigh`). The review is `docs/policy/review.md` (E-PP3): 21 findings, all worked into draft 0.4,
none reopening a decision (F5 and F6 settled in the sense of Q-PP2). What the mapper has to do for them is XR-PP1 at
the end of the document's 11.2; above all a property that may be written and not read (F1) and a turn for the bridge
between the resolver's rounds (F2). The owner approved draft 0.4 on 2026-12-06 ("Ist okay so...") and phase PP1 was
built the same day (`docs/policy/pp1/report.md`, E-PP4, E-PP5): the module `policy/` (artifact
`scala-ee-property-policy`, JVM and Scala.js rows), the conformance program and suites in `policy-tests/` (golden files
in `policy-tests/golden/`), and `policy-bench/` for B-PP6 (generated by `project/PolicyBenchModel.scala`, not
aggregated). Checks: `policyCheck` (the conformance program on HotSpot, in a native image and on Node.js, against the
golden files), `policyForbiddenApiCheck` (no Reflection internals, no Jakarta, no sibling of the family), the suites
with `scalaEePropertyPolicyTests/testFull`, the benchmark with `scalaEePropertyPolicyBench/run`. One finding of the
build changed draft 0.4: an owner path reads stored values only, because a reference wrapper that no `ReferenceSupport`
declares cannot be recognised (5.5, 5.7, 5.8). Q-PP5 to Q-PP10 and Q-PP12 stay open. On 2026-12-06 the owner said to go on and to commit
everything ("ja mach das mal weiter und committe mal alles"): PP1 and the policy's documents are the local commit
`5f267de`, and phase PP2 was built the same day and committed locally after it (`docs/policy/pp2/report.md`, E-PP6,
E-PP7, draft 0.6). Nothing is pushed. PP2 added facts and loaders (`Fact`, `FactLoader`, `AsyncFactLoader`, `asks`),
`prepare`/`prepareAsync` with `Mode.Read`, `Write` and `Input` and `Bounds`, `OnMissing` (`Fail` the default, `Deny`,
`Load`), `load`/`loadAsync`/`forget`, `managed(setting)` on the vocabulary's fact `sharing` (the table of 8.2, verified
case by case against `ManagedRule.isVisible` written down in `policy-tests/…/Profiles.scala`), and
`session.describe(target, state, owner)`. Its one design finding (report 4.1): `managed` and `asks` are no on every
object with `State.New`, without reading the fact (8.2 row 0), because a new object's owner can come from the document;
a `test` keeps F17. Phase PP3 followed on the owner's "dann mal los" (`docs/policy/pp3/report.md`, E-PP8, E-PP9, draft
0.7): conditions for queries (`Condition`, `session.condition(path, mode)`, `strict`), the reference interpreter
`Policy.holds`, and the conformance kit, the module `policy-testkit/` (artifact `scala-ee-property-policy-testkit`, JVM
and Scala.js, a Reflection-described model of its own). Its code is the local commit `6307966` (the owner's "oh ja
mache das mal", so that the mapper's thread could `publishLocal` the policy for J5b); `Policy.resolver`, which the
mapper's bridge asked for (XR-PP1 point 7), is `3df3bb1`, published locally the same way; its documents a commit after
them.
The next phase, PP4, is the consumers', each in its own repository: the mapper's bridge (J5b) and one store and
condition adapter that passes the kit against PostgreSQL. The pilot in `pilots/…/policy/` stays as it is.

## The owner's binding rules

* Adopt Jakarta EE **concepts and ergonomics**, not its API. JavaFX properties are a conceptual reference only; the
  framework is not a wrapper of JavaFX or any other library.
* "Use what the Java platform already provides. Build only what is missing."
* The **core depends on the Scala standard library only**: no dependency on Reflection, CDI, the JSON mapper or the
  ORM. The resolution engine (`scala-ee-property-resolution`) is the only module that knows both the core and Scala EE
  Reflection; consumers sit above both; nothing points back down (section 3).
* No run-time Java reflection, no bytecode generation, no JVM-only API in shared code. Application members are invoked
  only through Reflection's generated dispatchers. Proxies, where a consumer needs them, are JDK interface proxies only.
* **Only Scala annotations** are modelled (Reflection's ADR-022); the core defines **no** annotation (ADR-P11).
* **Native image first**, closed world, no hand-written reachability metadata.
* **Memory consumption is not a criterion** (owner, 2026-12-03): no bytes-per-property budgets; budget time and
  allocation per operation (section 17).
* **The effort of moving `scalajs-ui` onto the new properties is not a constraint** (owner, 2026-12-03). Design for
  the right semantics; section 2.2 maps the old API to the new one for a later migration.
* The goal is the smallest coherent and robust foundation, not the largest framework. Every abstraction must justify
  its existence.

## The design in short (details: `docs/ARCHITECTURE.md`)

1. A closed hierarchy: read-only traits that only the core can implement, final writable classes (ADR-P02).
2. Mutations take effect at once; listeners run afterwards, synchronously, when the outermost write, batch or drain
   ends; sources before derived values; writes made by listeners are **queued, not nested** (ADR-P03, section 8).
3. Every listener record carries its **own baseline**; guarantees G1 to G3 of 8.2 follow from that.
4. Default equality is `==` with `NaN` equal to `NaN` (`Equality.natural`, ADR-P04).
5. Derived values: tracked reads `p()` through a context function `computed { … }`; lazy, version stamps with
   cut-off, hot (subscribed) while observed, cold (no subscriptions) otherwise (ADR-P05, ADR-P06, 5.3).
6. Collections have a dedicated API and report structural steps, never Scala's mutable collection traits (ADR-P07).
7. `Property.batch` batches notifications; it is not a transaction (ADR-P08).
8. Thread confinement, no locks; one propagation context per thread, empty between operations (ADR-P09).
9. Bidirectional bindings propagate **within the write**, not through delivery (5.7, 9.2).
10. The resolution engine classifies Reflection's members by declared type (`Property[String]` → logical `String`,
    writable); Reflection needs no change (ADR-P10, section 12).

## Things that are easy to get wrong

* **Queued delivery breaks the "flag around my own write" idiom.** A listener runs after the flag is cleared when the
  write happens inside a batch or a listener. Use `Property.batch { write; subscription.skipPending() }` (10.4).
* `p.get` inside `computed` is an **untracked** read, and so is every other read method (`list.size`, `map(k)`): it
  compiles and yields stale values. The tracked forms are `p()`, `list().size` (5.4, R-P5).
* `==` on boxed values of a generic type is **not** platform-identical: `NaN == NaN` is false on HotSpot and Scala.js,
  true in a native image and on Scala Native (E-P2). `NaN` inside containers and as set elements or map keys stays
  platform-dependent and is unsupported (6.2).
* `java.lang.ref.WeakReference` is not part of Scala.js's own library; no weak listeners anyway, because behaviour
  must not depend on the garbage collector (10.6).
* Hash order of identity-hashed objects differs between platforms and with unrelated program details; sets and maps
  iterate in insertion order (7.2, E-P2).
* Inherited bulk methods of Scala's mutable collection traits produce meaningless event streams (E-P1): never let a
  collection property extend them.
* The simple name `Property` exists in Reflection (its member descriptor), in the old JSON mapper and here. Framework
  code that uses Reflection imports it renamed: `import com.anjunar.scalaee.reflection.{Property as MemberProperty, *}`
  (12.6, Q-P2).
* Draft 0.1 and 0.2 had real semantic errors that only an executable model exposed. Before you change a rule of
  sections 5 to 11, model it (a scala-cli program) and check G1 to G3 and the list invariant of 7.3 against it.
* `import com.anjunar.scalaee.property.*` shadows JavaFX's root package `javafx` (Q-P67, E-P73): import JavaFX first, the
  core's types one by one, or write `_root_.javafx`.
* JavaFX's `ListChangeBuilder` (`beginChange` … `endChange`) builds wrong changes for some step sequences on OpenJFX 25
  to 27 (E-P74); the bridge's `ListMirror` computes its `MirrorChange` itself (Q-P68). Do not go back to the builder.
* A value the bridge sets on its JavaFX property while JavaFX's `bindBidirectional` writes into it (a model listener's
  correction, rule 2; the reset after a refused write, rule 9) does not reach the control on the other side of that
  binding: JavaFX ignores changes while it writes (E-P75, E-P76 section 5; Q-P69). Test the bridge's property, not
  the control, when you expect a correction.
* **Zinc does not recompile a macro's callers when only the macro's implementation changes.** After changing
  `path/`'s macros, clean the projects that expand them (`scalaEePropertyResolutionTests`, `scalaEePropertyPilots`,
  JS rows too) before trusting a test result; CI builds clean.
* `@compileTimeOnly` is checked after the type checker, so `typeCheckErrors` does not see the capture protocol's
  rejections of a parameter used outside a path; they are tested by running the compiler (`CaptureCompileSuite`).
* In a selector or DSL, `.get` is notation, never a read (23.3); an alphanumeric operator such as `gt` binds more
  weakly than `||` in Scala, so mixed predicates need parentheses (phase 6 report, section 6).
* A top-level `@main def` in a module that Reflection's plugin describes breaks the plugin's generated code (E-P61;
  fixed in Reflection 1.0.2, its F-AS21, not yet consumed here):
  use `object Main { def main(args: Array[String]) }`.
* A public `inline` method that splices a macro object makes the compiler add a public accessor (`inline$PathMacros`).
  `api-check/exclusions.txt` excludes them by the objects' names (F12, E-P66): a new macro object needs its name there.
  A splice of the internal `CaptureMacros` from another module's inline method adds such an accessor in that module;
  call it from a plain method instead (the test DSL's `OrderProbe.outerFirst`).
* sbt's server keeps the environment it was started with: `SCALA_EE_SCALA_VERSION`, `SCALA_EE_UPDATE_GOLDEN` and the
  like take effect only after `sbt --batch shutdown`. Several commands go in one argument: `sbt --batch "a; b"`.
* Reflection's `ClassDescriptor.name` builds the name on each call (it allocates); code on a hot path keeps it, as the
  policy's `ClassTable.name` does (policy PP1 report, 4.2).
* In the policy, an allocation probe must keep the objects it measures alive (an array), or escape analysis removes
  them and the probe measures nothing; the `-Xint` run in a second JVM is the reference (`PolicyAllocationSuite`).
* In the policy, `managed` and `asks` are no on an object with `State.New` without reading their fact (8.2 row 0), so a
  `prepare` with `State.New` loads nothing, and a grant that admits somebody to an object being created needs
  `whileNew`. A test that expects a loader call must use `State.Existing`.
* A collection that is not loaded (7.9): `fill` is an ordinary write (`filling` around `mutation`), silent only while
  nobody observes the collection; inside a derived value's body an observed collection cannot be filled (5.4). The
  tracked read loads before it records the dependency, and records it after a failed load too. A registration of a
  change listener on a derived value whose body fails throws; the scenarios use `onInvalidate` there. Every new read or
  write method of a collection must call `node.ensureLoaded()` first.
* On Scala.js the unit value prints as `undefined`: the conformance program's `Fmt` prints it as `()`.
* `SCALA_EE_UPDATE_GOLDEN=1` writes only golden files that are missing. After changing a scenario, delete its file in
  `policy-tests/golden/` (and read the new one line by line) or edit it by hand.
* The policy's conformance scenario `async` must stay the last: on Node.js its future completes after `main` returns;
  on the JVM `Platform.finish` waits for it. On Node.js MUnit's suite lines interleave in sbt's output.
* B-PP4 is measured against `BoundedViewer`, the suite's stand-in for the mapper's write (the bridge, J5b, does not
  exist); the ratio moves between runs (0.6 to 0.9 on this machine), so read it as a direction.
* In a selector, `V` is the type the engine reaches (Q-P61); every new shape the selector accepts needs a row in the
  `paths-value-types` scenario that resolves it, and every shape it rejects a test with its message.
* In a selector through a holder, write the holder's `.get` before the next step (`_.info.get.firstName`); a `Ref`'s
  own `get` is a real step, so the owner of `p.author.get.get.id` renders as `Post.author.get.id` (policy PP3 report,
  4.4).
* The policy is closed (Q-PP2): a new entity class in the policy's test model needs a section in PP1's `Sections` and
  the class in `Main`'s explicit section lists, and it changes four PP1 golden files (`assumptions`, `coverage`,
  `describe`, `failures`). Edit exactly those lines.
* `policyCheck` counts every line that contains `FAIL` as an unmet expectation. A scenario that prints a failure on
  purpose (the kit's wrong adapters) must word it otherwise: `KitReport` says "not passed".
* The policy's later scenarios run before PP2's asynchronous one: `ManagedScenarios.run(resolver, before)` calls
  `before` first, and `Main` passes the condition scenarios there. Add a later phase's scenarios to that function.
* A-PP8 is checked by faults: each fault is one substitution in `Condition.scala` or `internal/Conditions.scala`
  (listed in E-PP9), applied alone, then `testOnly …ConditionSuite …KitSuite`, then the file restored. Every one must
  fail a test; a fault no test finds means the generated worlds miss a case (the `UserInfo` rows under `AbstractEntity`
  came from such a fault).

## Decisions that are the owner's

The owner decided Q-P1 to Q-P35 (section 19.4) as recommended and accepted ADR-P01 to ADR-P12 (section 18.1) on
2026-12-03 (E-P13). The owner also confirmed Q-P36 to Q-P38 (E-P21, E-P22). The design is marked **[D]**.
If implementation shows that a [D] statement or an accepted record is wrong or incomplete, ask the owner briefly,
with the evidence, options and your recommendation. Enter a new decision in 19.4 as a Q-Pn (from Q-P67)
with a recommendation and stays [Q-Pn] until decided; a decision the owner takes moves its marker from [P] to [D] and
is recorded with its date. Still [P]: the recommended defaults of the JSON mapper's policy (13.4), which are the
mapper's. The budgets of 17.3 were decided after the phase 5 measurement under the delegation (Q-P49, E-P47, E-P48), B-P12
corrected after the phase 5 review (Q-P55, E-P55); the native image's measurement (E-P50) is information, not budget
evidence. B-P14 and B-P15 (23.8) were decided after the phase 6 measurement under the delegation (Q-P58, E-P63).

## Neighbouring repositories (read-only for this project)

All in `C:\Users\Patrick\IdeaProjects`:

* **`scala-ee-reflection`** (GitHub `anjunar/scala-ee-reflection`, branch `master`): build-time reflection, the
  dependency of the resolution engine. Its `docs/ARCHITECTURE.md` is cited as "Refl.". Consume its published artifacts
  (`com.anjunar:sbt-scala-ee-reflection`, `scala-ee-reflection-api_3`, `-runtime_3`, version `1.0.0`, its tag v1.0.0, from
  `~/.ivy2/local` until the owner publishes the family to Maven Central; Q-P59) with one line in `project/plugins.sbt` and
  `reflectionV` in `build.sbt`. What Reflection lacks is a requirement (RR-Pn
  in 12.7), not something to build or work around here.
* **`scala-ee-cdi`**: the CDI architecture draft (cited as "CDI"); it takes the words event, observer and binding
  (interceptor binding), so this project speaks of listeners, changes and subscriptions.
* **`scalajs-ui`**: the existing properties in `scala/scalajs-ui-core/src/main/scala-3/ui/core/state/` and their users
  (forms, json, bridge, controls).
* **`json-mapper`** (1.2.0, Scala 3.3) with `scala-reflect` and `scala-universe`: the mapper whose successor will use
  this framework (section 13).
* **`saga-engine`**: the game engine; read its `CLAUDE.md` first. Properties fit its declaration state, not per-frame
  data (2.5).

Never change files, branches or worktrees of these repositories, and never publish or overwrite artifacts in the local
Ivy repository (`~/.ivy2/local`). The one exception was the owner's (Q-P59, E-P65): one `publishLocal` of this
project's own snapshot (core, path artifact, engine; JVM and Scala.js) for validation, built against Reflection 1.0
after a green verification (E-P67). On 2026-12-05 the owner allowed a second one: 1.0.0-SNAPSHOT (`publishAllLocal`,
the bridge included), built on Reflection 1.0.0, for validation's V4. Another publish, and anything of Reflection's,
needs the owner.

## Conventions

* Organisation `com.anjunar`, root package `com.anjunar.scalaee.property`, internal package `…property.internal`,
  resolution engine `…property.resolution`, paths `…property.path`; artifacts `scala-ee-property`,
  `scala-ee-property-resolution` (section 3, decided in Q-P1) and `scala-ee-property-path`, which depends on
  Reflection's api only and never on the core (Q-P56). The JavaFX bridge: package `…property.javafx`, artifact
  `scala-ee-property-javafx`, a JVM row only, `javafx-base` as `Provided`, part of 1.0 (24.2; Q-P66 as revised by the owner on
  2026-12-05).
* Build: sbt 2.1, Scala 3.9.0 LTS with 3.10.1 as Next, JDK 25, `projectMatrix` rows for the JVM
  and Scala.js; the Scala Native rows link, run and compare the conformance programs and are not published (3.4,
  Q-P14, Q-P57). No `lazy val` in the core; no forbidden API of 22.4.
* Documents and code are in **English**. The owner writes German; answer him in German.
* Markers in documents: **[V]** verified with evidence, **[R]** confirmed requirement, **[P]** proposal (becomes **[D]**
  when the owner decides), **[A]** assumption, **[Q-Pn]** open question, **[E]** experimental, **[U]** unsupported.
  Plain, precise prose; tables where they help.
* Experiments live in `spikes/<name>/`; their output goes to `docs/evidence/E-Pn-*.txt`, with the command in
  `docs/evidence/README.md` and a row in Appendix A of the architecture document. A claim marked [V] must point to such
  a file; a finding from a review that was not reproduced here is not evidence.

## Toolchain on this machine (Windows 11)

* Oracle GraalVM 25.3.4.1 (JDK 25.0.4.1), Scala 3.9.0, sbt launcher 2.1.2, scala-cli 1.16.0, Node.js 26.4.0,
  LLVM 23.1.6 (`C:\Program Files\LLVM`).
* **scala-cli and `native-image` are on the PowerShell path only**, not on Git Bash's.
  * Scala.js: `scala-cli run <file> --js` (Scala.js 1.22.0 by default; `--js-version 1.23.0` for 1.23).
  * Scala Native: `scala-cli run <file> --native`, with `$env:LLVM_BIN='C:/Program Files/LLVM/bin'`.
  * Native image: scala-cli's `--graalvm-home` is not recognised here. Build an assembly
    (`scala-cli --power package <file> --assembly -o target/x.jar -f`), then
    `native-image --exact-reachability-metadata -jar target/x.jar -o target/x`.
  * `WeakReference` on Scala.js needs `//> using dep org.scala-js:scalajs-weakreferences_sjs1_2.13:1.0.0` and
    `//> using jsEsVersionStr es2021`.
* sbt's thin client works only from PowerShell; from Git Bash use `sbt --server -batch "<commands>"`. sbt 2 traps:
  bare settings in `build.sbt` apply to every subproject; side-effecting tasks need `Def.uncached`; `export` prints
  nothing under `--server -batch` (write the class path from a task, as `spikes/reflection-probe` does). Use a private
  `SBT_LOCAL_CACHE` for experiments, since sbt 2 replays cached results, failures included.
* JOL 0.17 works on JDK 25 with warnings about `sun.misc.Unsafe`; the sizes are unaffected.
* There is no Python on this machine.

## Repository and commits

The owner creates the repository, its remote and its commits himself (2026-12-03). **Do not create repositories, add
remotes, commit or push** unless the owner asks for it in so many words. Leave your changes in the working tree and say
which files you changed.

## Agents and models

* **Every further agent is started as a nested session** of the session that needs it, never as a hidden subagent, so
  that the owner can open, follow and steer it.
* **Claude Fable** is used for independent, adversarial reviews of a design or document and for hard design questions,
  at **effort `max`**, as the owner allowed for this project. Give the reviewer the brief and the document, not your
  conclusions; tell the owner that it was started and why. Both reviews of this architecture found real errors.

## Next step

Phase 7b, JCommander's spike on the bridge (24.7, criterion 6), is the consumer's, in its own repository; what it
reports may call for the Q-P69 alternative (a direct connection to a control's property). A bug report to OpenJFX
is the owner's choice for the change builder's
`NullPointerException` (E-P74, fault A, still in 27). The bridge ships with 1.0 (Q-P66, revised 2026-12-05). Q-P54
is decided (2026-12-08, E-P78, draft 0.22): the ORM adopts canonical paths now, in its own repository; validation 1.0
stays as it is and adopts `PropertyPath` in 1.1, as an addition without a break. A-P13 by hand in IntelliJ IDEA. The
`@main` finding of E-P61 belongs to Reflection's owner session. `Scala-EE-ORM-Architecture.md` in the root is the
owner's (phase 6 report, section 12).
Independently: the owner's part of phase 5 is done up to the release: the repository `anjunar/scala-ee-property`
exists and its first CI run was green (2026-12-05); the build depends on Reflection `1.0.0` (Q-P59) and carries the
release metadata (draft 0.18, `docs/release.md`). 1.0.0 is released and on Maven Central
(2026-12-08, with the family's first wave); the workflow takes Reflection 1.0.1 from there, compares the API with
1.0.0 (`SCALA_EE_API_BASELINE`, the API freeze in force) and, on `master`, runs the policy's suites and checks (A-P4).
Nothing is published and nothing is pushed without the owner. The owner may revisit any delegated decision (Q-P39 to Q-P53, Q-P55, Q-P58, Q-P61 and Q-P62,
section 19.4).
The request of Q-P2 / RR-P4 to rename Reflection's member descriptor `Property` remains with Reflection's owner
session. Reflection 1.0.0-SNAPSHOT, the code of its tag v1.0.0 (commit 67db965 with the snapshot version), was verified in
E-P67; since draft 0.18 the build consumed the release 1.0.0 and CI built Reflection from its release commit `12364f9`.
Since 2026-12-08 (the owner's decision: the family moves to Reflection 1.0.1 at once) the build consumes
1.0.1-SNAPSHOT and CI built Reflection from `510ca35`; since the release of 1.0.0 it consumes Reflection 1.0.1 from
Maven Central.
