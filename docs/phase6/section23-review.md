<!-- Copied verbatim on 2026-12-05 from the reviewer's working directory, target/section23-review/findings.md (a nested
session, Claude Fable, effort max; E-P56). A record of the review, not evidence of this project: its experiments ran in
a copy and under target/section23-review/, and their outputs stayed there. The resolution of each finding is in
docs/phase6/report.md, section 2. Line numbers refer to draft 0.12 of docs/ARCHITECTURE.md. -->

# Review of section 23 (unified property metamodel), draft 0.12

Independent, adversarial review of section 23 of `docs/ARCHITECTURE.md` (draft 0.12; lines 2012 to 2337, with its
entries in sections 1, 3.1, 19, 20 and the appendices) against the owner's request (`brief.md`), 2026-12-04. Final
version; it replaces the interim version of the same day.

Nothing was changed outside `target/section23-review/`, except the hand-over note in the sessions' shared notes folder.
Nothing was committed, published or fixed.

**Counts: 0 blocker, 8 major, 10 minor, 4 info** (22 findings, F1 to F23; F14 of the interim list is withdrawn).

| Severity | Findings |
|---|---|
| major | F1 validation's core cannot use the placement; F2 Scala Native; F6 the selector accepts members of holders, `Option` and collections; F7 slots collide in nested entry points; F11 policy keys, composition and inheritance; F13 expansion targets and the API freeze; F17 the inventory; F21 the requested query form on the existing entities |
| minor | F3, F4, F5, F8, F12, F15, F16, F20, F22, F23 |
| info | F9, F10, F18, F19 |

**The mechanism holds.** The recommended option D (a macro over lambdas typed by the entity) worked in every run: on
Scala 3.9.0 and 3.10.1, across three separately compiled modules, on the JVM, on Node.js and in a native image. No
entity is constructed, read or loaded. No finding asks for another mechanism.

**What the findings change before the decisions:**

| Decision | Settle first |
|---|---|
| Q-P50 (descriptor, path type, placement) | F1, F2: the placement shuts out validation's core and Scala Native. The logical property as the descriptor and the path as the one new type are not in question |
| Q-P51 (how paths are written) | F6 and F5 (what a selector accepts, what `V` means), F7 (`Captured` needs a scope), F21 (operators on plain members), F15, F20, F8 |
| Q-P52 (where the policy lives) | F11 says what the policy still lacks; where it lives is unaffected |
| Q-P53 (ships as 1.1) | F13 (what the freeze must cover); F5, F6 and F7 change what compiles or a public type, which is incompatible once shipped |
| Q-P54 (requests to the siblings) | F1, F9 |

**Beyond the delegation.** E-P56 delegates Q-P50 to Q-P53 "wie empfohlen" and phase 6 "nur im Resolution-Modul".
Three findings touch what the owner himself asked for or chose: F1 if the placement changes, F2 (his request names
Scala Native), F21 (whether the existing entities get the lambda form now).

How to read the labels: *reproduced* means an experiment of this review shows it, with its output in `out/`; *read*
means read from a source file or a sibling's document, cited; *derived* means concluded from the text and not run.
Two neighbours moved while the review ran: validation's document went from draft 0.6 to 0.7, and Reflection's `master`
advanced. Line numbers of the siblings' documents are those of 2026-12-04, 23:50.

## Experiments

All run on this machine on 2026-12-04, in the copy `copy/` (made with the brief's `robocopy` command) or under `exp/`,
with a private `SBT_LOCAL_CACHE`. Scala 3.9.0 where no version is named.

| # | What | Output in `out/` | Result |
|---|---|---|---|
| 1 | `sh spikes/metamodel-inventory/count.sh` on `anjunar-stack` at `38b80ce8` | `01-count-rerun.txt` | E-P53's nine counts reproduce exactly |
| 2 | `spikes/property-paths/run.ps1` in the copy | `02-e-p51-rerun.txt` | identical to E-P51 line for line except the cost lines |
| 3 | `spikes/path-resolution`, `sbt --server -batch "app/run"` | `03-e-p52-rerun.txt` | identical to E-P52 except the cost line (111,6 ns to build, 22,5 ns for a cached resolve) |
| 4 | Probe 1, `copy/spikes/path-resolution/probe` (`Main.scala`): what the E-P52 selector accepts, what `V` is, inheritance, the cache, cost, threads | `04-probe-resolution.txt` | F5, F6, F11, F12, F22 |
| 5 | Capture probes `exp/capture` (`consumer/Orm.scala`, `cases/C1` to `C9`): library and consumer DSL as two jars, the cases against them | `05-probe-capture-3.9.0.txt` | F7, F8, F15; the ORM's forms work |
| 6 | The same cases compiled with 3.10.1 against the jars built with 3.9.0 | `06-probe-capture-3.10.1-app-on-3.9.0-jars.txt` | the same results as 5 |
| 7 | The outer-first order with a patched copy of the library (`exp/capture/libfix`), 3.9.0 and 3.10.1 | `07-probe-outer-first-patched.txt` | F15: the cause and a one-line fix |
| 8 | More counts on the application, each with its pattern | `08-extra-counts.txt` | F17, F7 |
| 9 | Probe 2, `probe2` and `consumer`: misresolution, selectors in a consumer's API, a cached resolve by the root's shape | `09-probe-consumer-and-budget.txt` | F6, F20; B-P14 |
| 10 | The requested query form on an entity with plain members (`exp/capture/plain`, `P1` to `P4`), 3.9.0 and 3.10.1 | `10-probe-plain-members.txt` | F21 |
| 11 | The E-P52 path layer inside the copy's resolution module: `resolutionForbiddenApiCheck`, `scalaEePropertyResolutionJS/compile` | `11-engine-scan-and-js-compile.txt` | scan PASS, 0 violations; compiles for Scala.js |
| 12 | `javap -c -p` of a probe's compiled call sites | `12-callsite-binary-surface.txt` | F13 |
| 13 | E-P51's application as a native image (`--exact-reachability-metadata`) | `13-e-p51-native-image.txt` | builds (45 s, 13,28 MiB); its 19 result lines are identical to the JVM run's |
| 14 | E-P52's 17 paths, cache, identity, error and effects through the engine in the copy's `resolution-tests`, on the JVM and on Node.js (`fastLinkJS`) | `14-a-p10-jvm-and-node.txt` | 56 lines, identical on both |
| 15 | Probe 3 (`Main3.scala`): a `Ref`-like wrapper, wildcard, intersection and union roots, a bounded generic holder | `15-probe-ref-and-roots.txt` | A-P11 holds in this form |
| 16 | A cold compile of one file with 100 queries against a hand-written baseline, two runs per version | `16-compile-time-100-queries.txt` | 3.9.0: 6,3 and 6,4 s against 3,0 s; 3.10.1: 4,8 and 6,9 s against 3,3 and 2,9 s |
| 17 | The program of 14 as a native image (`--exact-reachability-metadata`, no metadata file), built from the JVM run's own jars | `17-path-resolution-native-image.txt` | builds (59 s, 15,05 MiB); its 56 lines are identical to the JVM run's |
| 18 | The program of 14 with the whole build on Scala 3.10.1, on the JVM | `18-path-resolution-scala-3.10.1.txt` | its 56 lines are identical to the 3.9.0 run's |

## Findings

### F1 (major, read) Validation's core cannot use a path type placed in the resolution engine

**Where.** 23.2, diagram (2042 to 2053) and rule 6 (2070); 23.7 (2287); Q-P50 and Q-P54 (1900, 1904); 23.1 row 6
(2029); Appendix A, E-P54 (2400).

**What.** E-P54 read validation's draft 0.4, sections 5.4 and 7.2 only (2400). The document is at draft 0.7 today, and
every decision of it but its new Q-V19 is accepted. Its section 9.1 and its ADR-V08 (section 14; "*Accepted* on
2026-12-04 (Q-V12)", with its draft 0.3, so already in force in the draft that E-P54 cites) say, in
`scala-ee-validation/docs/ARCHITECTURE.md`:

* "The core depends on `scala-ee-reflection-api` only" (1283, 1887).
* "The core never depends on an integration, nor on the Property Framework, CDI, the JSON mapper or the ORM." (1285)
* "The core's sources are also scanned for the packages `com.anjunar.scalaee.property`, `com.anjunar.scalaee.cdi` and
  `java.lang.reflect` (17.2)." (1291)
* "**Rejected:** a core that depends on `scala-ee-property-resolution`. Every user of plain classes would pay for it,
  and the core's schedule would hang on the Property Framework's phases." (1890)

`dependency(_.start)` (its 5.4, line 768: an inline macro of its own, E-V16), `validateProperty`, `Path` and `PathNode`
are in that core. A type in `com.anjunar.scalaee.property.resolution` is therefore forbidden there by validation's own
scan; only `scala-ee-validation-property` may use it. Section 23 draws validation among the consumers (2050), and
Q-P54 proposes that validation "name dependencies by `PropertyPath`" and build its violation `Path` as a canonical
path (1904), without a word on the record that rules it out. Rule 6 rejects a third artifact "without a reason"; this
is a reason. Validation's document mentions neither `PropertyPath` nor section 23 (searched).

**Resolution.** Settle the placement apart from Q-P50's other two parts. Either (a) the path type and the selector go
into a module that needs Reflection's API only, so that validation's core and the users of plain classes can use them
(the selector needs the core's holder types solely for the `.get` notation); or (b) section 23 says that validation's
core keeps its own selector and paths, draws `scala-ee-validation-property` in the diagram instead, and narrows Q-P54
to what that module can adopt. Under the delegation (E-P56, "nur im Resolution-Modul") only (b) is open without the
owner. The package is frozen API once 1.1 ships, so this is cheaper to settle now.

### F2 (major, read) The request asks for Scala Native; the proposal as placed does not exist there

**Where.** `brief.md` line 69; section 1 (104); 3.1 (205); 15.1 (1546); 23.2 rule 6 (2070); 23.3 (2118, 2122); 23.9
(2313 to 2327); 23.10 (2335, 2336); 20 (1975); Q-P51 (1901); `build.sbt:103–112`.

**What.** The request: "Mit identischer Semantik auf JVM, Scala Native und Scala.js."

* Rule 6 places everything in `scala-ee-property-resolution`. That module has rows for the JVM and Scala.js only
  (`build.sbt:103–112`); 3.1 gives it "JVM, native image and Scala.js" (205); 15.1 says of Scala Native: the core
  "linked in a check", the engine "not planned", **[D]** (Q-P14) (1546).
* E-P51's Scala Native run used a stand-in library with a `String` root, compiled together with the core. It shows
  that the macro's output runs there. It shows nothing of a path whose root is Reflection's `TypeToken`, nor of its
  resolution.
* Section 23 names Scala Native three times (2014, 2024, 2299) and never as a limit; 23.9 has no row for it. Section 1
  says "identically on all four platforms **[V]**" (104), 23.3 "all four, identical output **[V]**" (2118), Q-P51 "on
  all platforms" (1901).
* The acceptance criteria do not include it. Criterion (1) names HotSpot, a native image and Node.js. Criterion (5)
  says "on all four targets" (2336, also 1975), which in this document are the conformance check's targets: HotSpot,
  Node.js after `fastLinkJS` and after `fullLinkJS`, and a native image (E-P33, E-P36, E-P39). So "four" means two
  different sets inside the proposal: E-P51's four runs (the JVM on two Scala versions, Scala.js, Scala Native) in 104
  and 2118, and the four conformance targets, without Scala Native and with a native image, in 2336.

The request and the decided Q-P14 conflict. Section 23 neither says so nor decides.

**Resolution.** Put it to the owner: his request names the platform, and he chose the delegation on a text that claims
all four platforms. Either (a) paths exist where the engine exists (JVM, native image, Scala.js), as Q-P14 has it;
then 23.9 says so, and 104, 2118 and 1901 are corrected. Or (b) the engine gets a Scala Native row, which presupposes
Reflection's API and runtime for Scala Native, with evidence. It is worth asking whether "Scala Native" in the request
meant the GraalVM native image: the request does not name that one, and it is the project's first platform. Name the
targets in criterion (5).

### F3 (minor, read and reproduced) Several [V] markers are ahead of their evidence

**Where.** Section 1 (104); 23 opening (2014); 23.3 (2101, 2118); 23.4 (2135).

**What.**

* (a) E-P51's "all four" are four runs on three platforms: the JVM with Scala 3.9.0, the JVM with 3.10.1, Scala.js
  with 3.9.0, Scala Native with 3.9.0 (`E-P51-property-paths.txt` lines 14, 92, 170, 191; Appendix A, 2397). There is
  no native image run. The twelve negative cases ran on the JVM only. On Scala.js and Scala Native the core, the
  library and the application were compiled together, on 3.9.0 only. E-P52 is JVM and 3.9.0 only. So "identically on
  all four platforms **[V]** (E-P51, E-P52)" (104) is ahead of both files, and it contradicts A-P10 (1840), which
  holds resolution outside the JVM to be an assumption.
* (b) 2101 marks four kinds of resolution failure **[V]** (E-P52). E-P52 records one: `User.secret.pin`, a class
  outside Reflection's scope.
* (c) 2135: "the spikes' versions compile and run". `PropertyPath.root`, `child`, `elements`, `rooted3`, `rooted4`,
  the check against the closed table and `eachKey` and `eachValue` on standard maps exist in no spike.

**What this review adds.** The E-P51 application as a native image prints the same 19 lines (experiment 13). The 17
paths of E-P52, with the path layer inside the engine module, resolve identically on the JVM, on Node.js after
`fastLinkJS` (experiment 14), in a native image built with `--exact-reachability-metadata` and no metadata file
(experiment 17), and with the whole build on Scala 3.10.1 (experiment 18). A missing property and a collection outside
the table fail with the messages claimed (experiment 4, part D). The failure "a type parameter of an unapplied root"
could not be reached through a selector: `PropertyPath[Box[?]](_.value)` resolves, to `Box[?].value: ?`
(experiment 15).

**Resolution.** Mark what was not run as **[A]**, or repeat these runs as evidence of the project's own (a review's run
is not evidence under its rules). The substance held wherever this review ran it.

### F4 (minor, read) The two spikes are two different macros

**Where.** 23.3, 23.4; `spikes/property-paths/lib/Paths.scala:172`;
`spikes/path-resolution/engine/src/main/scala/pathspike/Paths.scala:102`.

**What.** E-P51 has the capture protocol with a `String` root, no look-through for `Option` and no
`java.util.Collection`. E-P52 has `TypeToken`, `Option` and Java collections, and no capture protocol. In E-P51's
macro `Option.get` is a step named `get`; in E-P52's it is notation. The API of 23.4 was never compiled as one.

**Resolution.** Phases 6a and 6b close this by construction. Criterion (1) should name the programmatic door (`root`,
`child`, `elements`) explicitly, since the JSON mapper's use in 23.7 rests on it and no spike has it.

### F5 (minor, reproduced) `V` is not always the type the path resolves to

**Where.** 23.2 rule 2 (2066): "`V` the Scala type the path reaches"; 23.3 (2085); 23.4 (2174): `valueType` is
"Reflection's type of V".

**Reproduction** (experiment 4, parts B and C):

| Selector (declared type of the member) | `V` | Path | Resolved `valueType` |
|---|---|---|---|
| `_.billing.get.get` (`Property[Option[Address]]`) | `Address` | `User.billing` | `Option[Address]` |
| `_.billing` | `Option[Address]` | `User.billing`: equal to the one above, the same `ResolvedPath` | `Option[Address]` |
| `_.pp.get` (`Property[Property[Int]]`) | `Int` | `User.pp` | `Property[Int]` |
| `_.maybe` (`Property[String] \| Null`) | `String` | `User.maybe` | `Property[String] \| Null`, kind plain |
| `_.some.get.get.street` (`Property[Some[Address]]`) | `String` | `User.some.street` | fails: `Some[Address]` is not looked through |

`val w: PropertyPath[User, Any] = PropertyPath[User](_.name)` compiles too. The natural consumer shape is safe:
`eqv(PropertyPath[User](_.name), 5)` with `def eqv[E, V](p: PropertyPath[E, V], v: V)` is rejected.

**Cause.** Two classifiers decide what a holder or an `Option` is: the macro by Scala subtyping at the call site
(`Paths.scala:102`), the engine by the declared type's constructor (12.5). They disagree on `Some`, on unions with
`Null` and on holders of holders. A trailing `.get` on an `Option` is notation, so two equal paths carry two `V`s.

**Consequence** (derived). A consumer that types values by `V` is misled in these shapes: a projection of
`_.billing.get.get` is typed `Address` over a property that holds `Option[Address]`.

**Resolution.** Specify the macro's notation by the engine's table. Either reject a trailing `Option.get` or say that
`V` then names the element and not the property. Add a criterion that `V` and `valueType` agree for every shape of
12.5. This changes what compiles, so it belongs before the freeze of 1.1 (F13).

### F6 (major, reproduced) The selector accepts members of holders, of `Option` and of collections

**Where.** 23.3, table, first and last row (2078, 2083); 23.4 "What the compiler rejects" (2249); 23.9, first and
fourth limit (2319, 2322). `engine/…/pathspike/Paths.scala:103`, `lib/Paths.scala:173`: any `val` or parameterless
`def` is a step.

**Reproduction** (experiment 4, parts A and D; experiment 9, part I). Accepted by the compiler:
`_.addresses.size`, `_.name.isBound`, `_.addresses.snapshot.each.city`, `_.roles.toSet.each`,
`_.byName.each._2.street`, `_.buffer.each.street`, `_.billing.get.isEmpty`, `_.billing.get.toList.each.city`, `_.##`.
The six of them that the probe went on to resolve fail only then. Two more resolve, silently, to another property:

```text
_.optional.get.isEmpty, typed PropertyPath[Drive, Boolean] -> Drive.optional.isEmpty: valueType String   (Folder.isEmpty)
_.root.isBound,         typed PropertyPath[Drive, Boolean] -> Drive.root.isBound:     valueType Int      (Folder.isBound)
```

The selector names `Option.isEmpty` and `Property.isBound`; the resolver looks the name up in the value type, where
`Folder` happens to declare members of those names.

**Why it matters.** "The type reached so far" (2078) is the Scala type to the macro and the logical value type to the
resolver. `where(u.addresses.isEmpty)` is a natural thing to write in a query. The fourth limit of 23.9 covers a path
that fails to resolve; it does not cover one that resolves to something else.

**Resolution.** On a holder, an `Option` or a collection of the table the macro accepts the notation and the markers
only and rejects every other member, with a message. Add these cases as negative tests to criterion (2).

### F7 (major, reproduced) Slots collide when one entry point is nested in another

**Where.** 23.2 rule 5 (2069); 23.3, capture protocol (2124 to 2129); 23.4, `Captured(slot, path)` (2185).
`lib/Paths.scala:231–246`: a slot is `params.indexOf(…)`.

**Reproduction** (experiment 5, case C1; the same with 3.10.1 in experiment 6):

```scala
val outer = query[User] { u =>
  inner = query[Address] { a => select(a).where(a.city.sameAs(u.name)) }
  select(u).where(u.active === true)
}
// inner: select t0 from user.Address t0 where t0.city = t0.name
// inner uses: slot 0 of user.Address.city; slot 0 of user.User.name
```

A slot is the parameter's position in its own lambda, so the outer `u` and the inner `a` are both slot 0, and
`Captured` carries nothing that tells them apart. The statement is wrong and nothing reports it.

**Why it matters.** The application's criteria code has nine subqueries (experiment 8), correlated ones among them:
`BlogPostSearch.scala:125–133` selects from `BlogPost` inside a query over `BlogPost` and compares the two roots
(`context.builder.equal(post, context.root)`). There the two parameters have the same type, so paths and slots are
equal. The ORM draft lists "`exists` over an owned collection" (its line 647). `Captured` is frozen API with 1.1.

**Resolution.** Give `Captured` a scope identity before 6b, for example a constant that the entry-point macro emits
per call site. Or declare nested entry points unsupported in 23.9 and make them a compile error.

### F8 (minor, reproduced) A fragment that takes the entity parameter must be an inline method

**Where.** 23.9 (no row); N11.

**Reproduction** (experiment 5). `def isActive(u: User): Predicate = u.active === true` is rejected: "not a property
path: u" (C3). `inline def isActive(inline u: User)` works, and so does composing criteria at run time inside the
body, also inside a closure (C2).

**Resolution.** Add the limit and the inline form to 23.9. Criteria chosen by name at run time, as the application's
sort parameters are (F17), go through `PropertyModel.property(name)` and `child`; say so in 23.6.

### F9 (info, read) The ORM draft proposes the opposite mechanism

**Where.** 23.7 (2285), Q-P54 (1904). `scala-ee-orm/docs/ARCHITECTURE.md`, draft 0.2.

**What.** Its decision 6 (line 65, marked **[P]**) is "Typed queries through alias instances", in the column "Instead
of": "A generated metamodel, or macros", for "Plain Scala 3; user code references no generated code". Its evidence
E-O7 is marked **[V]**: "Typed queries need neither macros nor generated code" (114). Its table of rejected
alternatives repeats it (798). Adopting paths reverses that proposal; 23.7 presents the adoption as a simplification
and does not say so. Technically the ORM's forms work on the capture protocol (see "Checked and found correct").

### F10 (info, reproduced) A `Ref`-like wrapper works as A-P11 assumes

Experiment 15: `_.customer.get.get.name` gives the steps `customer`, `get`, `name` and resolves through the applied
model of `Ref[Customer]`; `_.customer.get.id` gives `Order.customer.id`. The cost stays as 23.3 states it: `.get` has
three meanings by static type (a holder's notation, an `Option`'s notation, a step of `Ref`), and every other consumer
of such a path meets the step `get`.

### F11 (major, partly reproduced) Canonical paths as policy keys do not cover what the existing policy does

**Where.** 23.5 (2253 to 2263), "keyed by canonical paths: equal wherever they are written" (2261); pilot 6c (2337).

**Reproduced** (experiment 4, part E). `PropertyPath[Base](_.id)`, `PropertyPath[User](_.id)` and
`PropertyPath[Admin](_.id)` are three unequal paths, and the logical property of the inherited `id` is a different
object for `User` and for `Admin`.

**Read.** The application declares the inherited members once, in `AbstractEntitySchema[E]` (`id`, `version`, `links`,
`modified`, `created`), for 134 schema classes. Its rules are per class and member, and they apply wherever an object
of that class appears in a graph.

**Derived.** A policy keyed by paths anchored at a root must restate a nested type's rules under every root, cannot
enumerate a recursive graph (`User.manager.manager…`), and needs a rule for how a supertype's entries apply to a
subtype's paths. The request's policy example uses one-step paths, for which the logical property is already the key.

**Resolution.** State in 23.5 how per-type rules compose along a graph and how inheritance is handled. A generic
helper works: with `def idPath[E <: Base: TypeToken]`, `idPath[User] == PropertyPath[User](_.id)` is true. Put an
inherited member, a nested entity with rules of its own and a recursive reference into the policy pilot.

### F12 (minor, reproduced) The path cache is unbounded, and failures are not cached

**Where.** 23.8, rows "Resolution of a path" and "Threads" (2297, 2301); 12.4 (1381) bounds the model cache "by the
number of described classes and the applied types a program resolves".

**Reproduction** (experiment 4, part F). 2000 paths `User.manager^n` leave 2000 `ResolvedPath` objects in the cache.
A failing resolution is recomputed each time, 5,5 µs per call.

**Why it matters.** A consumer that builds paths with `child` while it walks data grows the cache with the depth of
its input.

**Resolution.** State the bound honestly (the number of distinct paths resolved), and tell consumers to walk data
beside a compiled tree (the row "Walking a graph" of 23.8) and never to build a path per node.

### F13 (major, read and reproduced) What the macros expand into is binary API, outside `apiCheck`

**Where.** 23.4, "There is no public constructor from strings" (2188); 23.3 (2107); 23.10 criterion (4) (2335); Q-P53.

**Reproduced** (experiment 12). A compiled selector call site references the factory `PropertyPath$.unsafe`, the step
constructors `PathStep$Property$.apply` and `PathStep$.Element`, and Reflection's `TypeToken.<init>`,
`Type$Class$.apply`, `Type$Applied$.apply` and `SymbolId$.apply`. The macro emits them
(`engine/…/pathspike/Paths.scala:113`).

**Read.** `api-check/exclusions.txt` has `private-package com.anjunar.scalaee.property.resolution` (line 15) and says
(lines 12 and 13): "Whatever a public inline member's body references is API; a new reference from inline code needs
a rule here."

**What.** If the factory stays public, 2188 is false. If it becomes `private[resolution]`, MiMa and TASTy-MiMa stop
counting it while every compiled caller links against it: the defect that the phase 5 review found for
`Property.batch`. "`apiCheck` shows only additions" does not catch it. `PathStep` is an `enum` (2140): the "narrowing
step [that] could be added later" (2107) breaks every consumer that matches on steps.

**Resolution.** List the expansion targets in 23.4, require `api` rules for them in criterion (4), and decide whether
`PathStep` is closed for good.

### F15 (minor, reproduced) The outer-first order does not work in the spike, and a consumer can force it

**Where.** 23.3 (2129): "the spike's macros handle the second too, but no compiler took that branch"; R-P12 (1807);
A-P13 (1843); criterion (6) (2336). `lib/Paths.scala:167`.

**Reproduction.** A consumer's `transparent inline` entry point runs the outer macro first (experiment 5, C8: "u: 0
slot marker(s) of expanded paths, 4 other use(s)"). The body is then rejected: "not a property path:
paths.PathRoot.root[user.User](0)". The marker's argument arrives as `Inlined(None, Nil, Literal(IntConstant(0)))`,
and the pattern at line 167 expects a bare literal. With the argument stripped the order works on 3.9.0 and 3.10.1,
and reading a value is rejected with the intended message (experiment 7).

**Resolution.** Correct 2129 and R-P12: the branch is reachable today and was broken. Let criterion (6) test both
orders, with a plain entry point and a `transparent inline` one.

### F16 (minor, derived) "The macro can hoist constant paths … that changes no API"

**Where.** 23.8 (2311), R-P15 (1810).

**What.** An expression macro cannot add a member to the enclosing class. A cache per call site needs a global table
keyed by a call-site constant, which 23.9 excludes ("no global registry", 2324). No spike tried it.

**Resolution.** Drop the sentence, or mark it **[A]** and name the mechanism.

### F17 (major, reproduced and read) The inventory is wrong in one number and misses the existing DSL

**Where.** 23.1, "What is duplicated" (2036); 23.5, table (2257); 23.6 (2267, 2279).

**Reproduced** (experiment 8). E-P53 counts `= property(_.` only. The schemas declare members with four methods:
`property` 424, `reference` 253, `list` 36, `set` 2. That is **715** declarations, **614** of them naming a rule class,
not 424 and 357.

**Read.** The request's first item asks for "die bisherige Hibernate SQL DSL und deren Metamodel". 23.6 describes it as
"the JPA Criteria API, fed by the schemas' JPA attributes, plus JPQL strings". The application has a search framework
of its own in `platform/jvm/…/platform/hibernate/search/`: search beans whose fields carry `@RestPredicate` (52) and
`@RestSort` (41), 49 `PredicateProvider` and 40 `SortProvider` declarations, and sorting by property names that arrive
with the request and are checked against the schemas (`DefaultSortProvider.scala:28–29`, `QuerySurface`). Beside it
there are 16 `query("name" -> …)` selections by string. None of this is in 23.1 or 23.6.

**Resolution.** Correct the numbers and analyse the search framework. It is where selection by name at run time (F8)
and correlated subqueries (F7) come from.

### F18 (info, read) The application and Reflection's plugin

`anjunar-stack` builds with Scala 3.9.0 and sbt 2.0.12. Its entities are Scala classes with Java annotations and
`uninitialized` vars. Whether it builds with Reflection's plugin was not examined; pilot 6c works on copies in
`pilots/`, so it will not show it either.

### F19 (info) Smaller points

* 23.5's example `readable(u.home.street)` (2258) does not compile under the proposal. It needs `.get`: "value street
  is not a member of …Property[probe.Address]" (experiment 4, part A).
* `PathStep.Property` (2140) is a fourth `Property` in the family; CLAUDE.md lists three as a trap.
* B-P14. A cached resolve allocated nothing in every measurement. It took 3 ns for the key object and 13 ns for an
  equal path with root `Drive`, 29 ns for `Box[Int]`, 47 ns for `Box[Map[String, List[Folder]]]` (experiment 9), and
  90 ns for such a root in a cache of 2000 entries (experiment 4). The budget of 50 ns should name the root's shape.
* B-P15. 26 ns and 128 B for three steps after warm-up, 76 ns and 336 B with a deeply applied root (experiment 4).
  E-P52's loop has no warm-up.
* `rooted1` to `rooted4` could be one macro over any arity; not tested.
* Reflection's `master` was at `0081626` during the review and is at `a4eb2f5` at its end, 33 commits past the
  verified `0edbb13`. The jars in the local Ivy repository still carry the times that E-P45 records (17:21 to 17:24),
  and every experiment ran against them.

### F20 (minor, reproduced) The API of 23.4 cannot express 23.7's own examples

**Where.** 23.7: `Projection[User](_.name, _.home.get.street)` (2283), `Fetch[Order](_.customer, …)` (2285); 23.4,
`Selector` (2158, 2159).

**Reproduction** (experiment 9, part J). With the inline API alone two selectors work; a variable number is rejected
("expected a selector lambda such as _.name"). A consumer's own macro works, but only by calling the engine's macro
implementation (`PathMacros.selector`), which 23.4 does not offer.

**Resolution.** Offer an entry at macro level for DSL authors and count it as API (F13), or show the forms with fixed
arities.

### F21 (major, reproduced) The requested query form works on the existing entities; 23.6 says it does not

**Where.** 23.6 (2279): "A lambda DSL with operators (`u.name.like(…)`) needs holders to put the operators on; for
plain-member entities it would wrap the path explicitly (`col(u.buyer.id) === id`) … The lambda form arrives with
property-based entities, that is with the ORM". The request names "die bisherige Hibernate SQL DSL" as a consumer and
gives the form as the syntax it aims at.

**Reproduction** (experiment 10; the same on 3.9.0 and 3.10.1), on an entity with `var name: String`,
`var active: Boolean`, `var status: Status`:

| Case | Result |
|---|---|
| P1: operators as extensions on plain types, through E-P51's unchanged `Capture.value` | `select t0 from probe.PUser t0 where (t0.name like ? and t0.active = ?) order by t0.name asc` |
| P2: `u.status === 5` with the same operators | compiles: the type is inferred as `Status \| Int` |
| P3: the capture macro checks the operator's type against the path's own type (a few lines, `exp/capture/libfix`) | the same statement as P1 |
| P4: `u.status === 5` with that check | rejected: "the path has the type user.Status, but the operator was typed for user.Status \| scala.Int" |

**What.** The hazard that made the ORM put its operators on the invariant `Property[T]` is real for plain members
(P2), and a check inside the capture macro removes it (P4). The form the owner asked for is then available for the
application's JPA entities, without holders and without `col(…)`.

**Limits of the experiment.** Operators defined on every type are visible wherever they are imported. Their
coexistence with the holder operators in one scope, and the same check for holders, were not tested.

**Resolution.** Decide in Q-P51 whether `PathCapture.value` and `holder` guarantee that `V` is exactly the path's
type. If they do, rewrite 23.6 and add the form to the JPQL pilot.

### F22 (minor, reproduced) Failure messages name the wrong cause for holders and standard types

**Where.** 23.3 (2101); R-P14 (1809): "The message names path, step and cause".

**Reproduction** (experiment 4, part D). `_.name.isBound`: "String is not described by Reflection (… The module that
declares it must be built with the sbt plugin …)". `_.addresses.size`: the same for `ListProperty[Address]`.
`_.billing.get.isEmpty`: "Address has no logical property isEmpty", although the member was selected on an `Option`.

**Resolution.** Distinguish the case "the type reached is a holder or a standard type and has no logical properties".
F6 removes most of these at compile time.

### F23 (minor, read) Gaps in the risks, the questions and the acceptance criteria

* **R-P12** (1807). Its mitigation fails when exercised, and the branch is reachable today (F15).
* **R-P14** (1809). "a test helper resolves every path of a module": paths are expressions; nothing enumerates them.
* **R-P16** (1811) understates the siblings: an accepted record forbids the dependency in one (F1), the other's draft
  proposes the opposite mechanism (F9).
* **Missing risks:** nested scopes (F7); the two classifiers (F5, F6); cache growth with input (F12); the frozen
  expansion targets (F13); Scala Native (F2); policy composition and inheritance (F11). Also: `each` is an extension
  on every `Iterable` and `java.util.Collection` wherever the engine's package is imported.
* **Q-P50** (1900) bundles three decisions: the logical property as the descriptor (well argued in rule 1), the path
  type, and the placement. The placement should be a question of its own (F1, F2).
* **Q-P51** (1901). "(a) … on all platforms" is not true as placed (F2). Taking (b) first is the safer order: the
  capture protocol is additive, and F7 changes its public type.
* **Q-P53** (1903). Shipping as 1.1 freezes `Captured`, `PathStep` and the expansion targets (F7, F13).
* **Criteria** (2335, 2336). (5) "all four targets" excludes the platform the request names (F2). Missing: `V` against
  `valueType` (F5); members of holders and `Option` rejected (F6); nested entry points (F7); both expansion orders
  (F15); `api` rules for the expansion targets (F13); the 3.9.0 artifact under a 3.10.1 application (it works,
  experiment 6); the negative cases on Scala.js with the library as a separate artifact.

## Checked and found correct

* **The mechanism (option D).** No entity is constructed, read or loaded in any run. Every use of an entity parameter
  that is not a path is a compile error, in both expansion orders once F15 is fixed (N1, N7, N8, C9). User code cannot
  observe or mutate an entity through a selector or the capture protocol, because none exists.
* **E-P51, E-P52 and E-P53 reproduce** (experiments 1 to 3). The twelve mistakes are rejected on 3.9.0 and 3.10.1.
* **Three modules.** Library, consumer DSL and application as separately compiled jars work (experiment 5). This
  withdraws F14 of the interim list.
* **Across Scala versions.** Jars built with 3.9.0 behave the same under an application compiled with 3.10.1
  (experiment 6). The engine with the path layer gives the same 56 lines when everything is compiled with 3.10.1
  (experiment 18).
* **The ORM's forms** work on the inline protocol: `join(o => o.customer)`, `groupBy((o, c) => c.name)`, a tuple
  `select((o, c) => (c.name, o.id))`, and `from[User].where(o => …)` as a method of a builder (C4 to C7).
* **Resolution.** Generic roots (applied, through a `TypeToken` in scope, bounded, through an alias), cycles, the three
  collection kinds, plain members, inherited and overridden members, a trait as root and an `Option` nested twice all
  resolve as specified (experiments 3, 4, 15). A missing `TypeToken` is a compile error ("no TypeToken for E").
* **Caching and threads.** Equal paths resolve to the same object and hash equal; eight threads resolving 64 equal
  paths get one object (experiment 4, part H); a cached resolve allocates nothing.
* **Platforms beyond the evidence.** The E-P51 application in a native image, and resolution on Node.js and in a
  native image without a metadata file, match the JVM (experiments 13, 14, 17). A-P10 held for the 17 paths of E-P52.
* **The dependency direction of section 3 is kept.** The path layer needs the core's holder types and Reflection's
  API only; the core is untouched. With the layer and its macros inside the module, the engine's forbidden-API scan
  passes and the module compiles for Scala.js (experiment 11): the first half of criterion (4).
* **A-P11** holds for a sealed `Ref[T]` with `def get: T` (experiment 15). **A-P12:** 100 queries add between 1,5 and
  4 s to a cold compile (experiment 16).
* **1.1 is additive in shape.** A third overload `PropertyResolver.resolve(path)` does not disturb the two existing
  ones (derived from their signatures; not run through `apiCheck`).
* 23.1 rows 3 and 4 match `json-mapper` 1.2.0's sources. `TypeToken` equality is structural, so equal roots written
  in different places are equal.

## Not run

* Anything of the engine on Scala Native: the module does not exist there (F2).
* This review's accept and reject probes of the E-P52 selector (experiments 4, 9 and 15) on Scala 3.10.1; the 17 paths
  ran on it (experiment 18), and the capture protocol ran on both versions.
* Node.js after `fullLinkJS`; the negative cases and separate compilation on Scala.js.
* `apiCheck` against a published baseline (there is none before 1.0); an IDE (A-P13); JMH (B-P14 and B-P15 rest on
  crude loops here as in the spikes); Java bean getters (23.9, last row); the pilots of 6c.

## Where the probes are

| Path | Content |
|---|---|
| `copy/spikes/path-resolution/probe/`, `probe2/`, `consumer/` | probes 1 to 3: sbt projects added to the copy's spike build |
| `exp/capture/` | the consumer DSL, the cases C1 to C9 and P1 to P4, the patched library `libfix/`, three runners |
| `exp/engine-with-paths/` | the files and commands of experiments 11, 14, 17 and 18 (`README.txt`) |
| `exp/native/`, `exp/compiletime/` | experiments 13, 17, 18 and 16 |

The application is `C:\Users\Patrick\IdeaProjects\anjunar\anjunar-stack`; it and the siblings were only read.
