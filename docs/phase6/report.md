# Phase 6 — Unified property metamodel: report

Status: done under the owner's delegation (2026-12-05) and independently reviewed; every finding of the review is
resolved or, where the limit stays, documented (section 15). Paths ship with 1.0 (Q-P60), on Reflection 1.0 (Q-P59). Q-P54, the requests to the siblings,
waits for the owner's own yes. Nothing is committed or pushed; one snapshot was published to `~/.ivy2/local` for
validation, by the owner's decision (Q-P59, E-P67).

## 1. Summary

Phase 6 implements section 23 of `docs/ARCHITECTURE.md` (draft 0.13; draft 0.14 records the results): canonical
property paths in a new artifact, `scala-ee-property-path`, that needs Reflection's api only; their resolution in the
engine; the capture protocol for consumer DSLs; pilots. It follows the owner's delegation of 2026-12-04 (E-P56):
section 23 first reviewed independently, then Q-P50 to Q-P53 decided as recommended and phase 6 implemented; Q-P54,
the requests to the ORM's and validation's owner sessions, waits for the owner's own yes. Two findings of the review
were the owner's to decide; he chose an artifact of its own for paths (Q-P56) and a Scala Native row for paths and
their resolution (Q-P57) (E-P57).

The outcome, in short:

* **All eleven acceptance criteria of 23.10 are met** (section 8), on Scala 3.9.0 and 3.10.1, on HotSpot, in a native
  image, on Node.js (`fastLinkJS`, `fullLinkJS`) and on Scala Native (E-P60 to E-P64).
* **The core is unchanged.** Not one line of `core/` changed in this phase; the path artifact compiles without it, and
  the engine gained `resolve(path)` and `ResolvedPath` as additions only (E-P60).
* **The pilots needed nothing from Property** that section 23 does not offer: a policy with inherited rules, a nested
  entity and a recursive reference; a JPQL adapter with the lambda form on plain JPA-style entities, a correlated
  subquery and sort keys by name; an ORM query and a fetch plan over `Ref` wrappers, which A-P11 predicted (section 6).
* **Budgets.** B-P14 met (9 to 35 ns against 50 ns, 0 B; the slowest budgeted case at 71 % of the budget), B-P15 too
  (15 ns against 200 ns); both decided as proposed under the delegation (Q-P58, E-P63). Re-measured after the review on
  Reflection 1.0 (E-P68, 7.1): still met, the slowest budgeted resolve at 60 %, a selector of three steps 27 ns and 208 B,
  48 B and about 11 ns more per path for the copy of F9. A hundred queries in the lambda form add 1.1 to 1.5 s to a
  warm and 4.1 to 5.0 s to a cold compilation, 517 bytes of class file each (E-P62, A-P12).
* **The independent review** found 4 major, 9 minor and 7 informational findings and no blocker. The two that
  mattered most: the selector accepted paths the resolver could not resolve, and crashed the compiler on some
  (F2, F3); and one of the protocol's two expansion orders could not occur, so its test tested the other twice (F1).
  All are resolved, or documented where the limit stays (F7, F10, F18, F19); the owner moved paths into 1.0
  (section 15).
* **Two findings for others.** Reflection's plugin generates code that does not compile for the wrapper class of a
  `@main` method (E-P61), for Reflection's owner session; and Scala 3.10 flags a Java record's accessors as synthetic,
  which the selector now allows for (section 4.3).

## 2. Review of section 23

The review (Claude Fable, effort max, a nested session; the brief was the owner's request and section 23 of draft
0.12, without this session's conclusions) reported 0 blockers, 8 major, 10 minor and 4 informational findings, F1 to
F23 (F14 of its interim list withdrawn), and found the mechanism sound: no entity constructed, read or loaded in any of
its runs, on both Scala versions, across separately compiled modules, on the JVM, on Node.js and in a native image. Its
report is kept as a record in `section23-review.md`. Its runs are not evidence of this project; where draft 0.13 relies
on one, it was repeated here (E-P58, E-P59) or the claim is marked **[A]** until phase 6 tests it.

Every finding was checked against the sources before it was resolved. All 22 hold; none was rejected.

| Finding | Severity | Checked here | Resolution in draft 0.13 |
|---|---|---|---|
| F1 Validation's core cannot use a path type in the engine | major | validation's ADR-V08 and its section 9.1 read in its draft 0.8 (E-P57) | The owner's decision Q-P56: paths in `scala-ee-property-path`, which needs Reflection's api only (23.2 rule 6, 3.1 to 3.3); shown without the core in E-P58; Q-P54 and 23.7 say what validation would have to admit (its scan covers the package prefix) |
| F2 Scala Native named by the request, absent from the proposal | major | the request's wording; Reflection's api and runtime for Scala Native in the local Ivy repository (E-P57) | The owner's decision Q-P57: Scala Native rows for the path artifact and the engine, linked, run and compared, no support promise (23.2 rule 7, 15.1, 22.5, 23.10); Q-P14 extended |
| F3 [V] markers ahead of their evidence | minor | E-P51's file: four runs on three platforms, no native image, negative cases on the JVM only; E-P52: JVM, 3.9.0 | Section 1, 23 and Appendix A (E-P51 row) say what ran where; the review's own runs (native image, Node.js, 3.10.1) are named as not evidence (A-P10 to A-P12); the failure kinds not shown by E-P52 are marked as specified and tested in 6a (23.3); 23.4 lists what no experiment compiled |
| F4 The two spikes are two different macros | minor | both spikes read | 6a builds one artifact; criterion (1) names `root`, `child`, `elements`, `keys`, `values` (23.10) |
| F5 `V` is not always the type the path resolves to | minor | the spikes' classification by subtyping read; the cases reproduced in E-P58 | The selector classifies by type constructor with the engine's table (23.3); `V` is the type the resolver reaches; a trailing `.get` on an `Option` is rejected; criterion (2) compares `V` with `valueType` for every shape; R-P17 |
| F6 The selector accepts members of holders, `Option` and collections | major | reproduced in the first run of E-P58 (`_.addresses.size` accepted) | Rejected at compile time with a message naming the cause (E-P58, both Scala versions); criterion (3) makes each a negative compile test |
| F7 Slots collide in nested entry points | major | E-P51's protocol read: a slot is the parameter's position only | `Captured(scope, slot, path)` with a `PathScope` per evaluation of an entry point (23.3, 23.4); a correlated subquery in the examples and in criterion (6); R-P18 |
| F8 A fragment that takes the entity parameter must be inline | minor | follows from the protocol (no entity exists) | A limit in 23.9 with the inline form; names at run time through `PropertyModel.property` and `child` (23.3, 23.4) |
| F9 The ORM draft proposes the opposite mechanism | info | the ORM draft's decision 6 and E-O7 read | Said in 23.1, 23.3, 23.7, 14.5, R-P16 and Q-P54: adopting paths reverses the ORM's decision 6, which is the ORM's to take |
| F10 A `Ref`-like wrapper works as A-P11 assumes | info | — (a review run) | A-P11 stays an assumption until pilot 6c; the three meanings of `.get` in 23.3, 23.9 and R-P13 |
| F11 Canonical paths as policy keys do not cover the existing policy | major | the application's `AbstractEntitySchema` read; Reflection's `Member.declaringClass` and `ClassDescriptor.baseTypes` at 0edbb13 read | 23.5: rules per type keyed by one-step paths, applied wherever the type appears; inherited members through the declaring class and the base types; recursion needs no enumeration; a bounded generic helper (typed in E-P58); pilot 6c with an inherited member, a nested entity and a recursive reference |
| F12 The path cache is unbounded, failures uncached | minor | follows from the design | 23.3 states the bound (distinct paths resolved); `child`, `elements`, `keys`, `values` uncached; failures uncached and resolved at startup; R-P19 |
| F13 What the macros expand to is binary API outside `apiCheck` | major | `api-check/exclusions.txt` read (the engine's package is `private-package`) | 23.4 lists the expansion targets; all are public members of the path artifact, which needs no exclusion (3.4); "no public constructor from strings" replaced by `fromSteps` and the doors into paths; `PathStep` closed until 2.0; R-P18; criterion (5) |
| F15 The outer-first order is broken in the spike | minor | E-P51's root-marker pattern read (a bare literal expected) | 23.3 and R-P12 corrected; 6b strips the `Inlined` wrapper and tests both orders with a plain and a transparent entry point (criterion 7) |
| F16 Hoisting constant paths "changes no API" | minor | an expression macro cannot add a member; a per-call-site cache needs a global table | The sentence dropped (23.8, R-P15) |
| F17 The inventory is wrong in one number and misses the search framework | major | reproduced: E-P53's script extended and run (E-P59); the search framework read | 23.1, 23.5 and 23.6 corrected: 715 declarations, 614 with a rule class; the search framework, string selections and subqueries analysed in 23.6 |
| F18 The application and Reflection's plugin | info | — | Whether the application builds with Reflection's plugin is not examined; the pilots work on models in `pilots/` (23.10) |
| F19 Smaller points | info | each read | `readable(u.home.get.street)` in 23.5; `PathStep.Property` renamed `Member`; B-P14 names the root's shape and the cache size; B-P15's crude number marked without warm-up; `rooted1` to `rooted4` kept (typed, simple) |
| F20 The API cannot express 23.7's own examples | minor | reproduced in E-P58: a consumer's inline varargs forwarded to `PropertyPath.all` | `PropertyPath.all` in 23.4; no macro-level API offered |
| F21 The requested query form works on the existing entities | major | the protocol read; the exact check is a few lines in the macro | `PathCapture.path[T]` checks that `T` is exactly the path's type (23.3, 23.4); 23.6 rewritten: the lambda form on plain JPA entities; tested in 6b and the JPQL pilot |
| F22 Failure messages name the wrong cause | minor | reproduced in E-P58's first run ("value each is not a member of …") | Compile-time messages name the cause (E-P58); markers on wrong receivers expand to a marker of their own; the resolver distinguishes a holder or standard type reached (23.3) |
| F23 Gaps in risks, questions and criteria | minor | each read | R-P12, R-P14, R-P16 corrected; R-P17 to R-P19 added; the markers on every type a limit (23.9); the placement split from Q-P50 into Q-P56; criteria (1) to (11) name the targets and add `V` against `valueType`, the rejections, nested entry points, both orders, the expansion targets, the 3.9.0 artifacts under 3.10.1 |

## 3. Decisions

| Decision | By | Date | Record |
|---|---|---|---|
| Q-P56: paths in `scala-ee-property-path`, package `com.anjunar.scalaee.property.path`, depending on `scala-ee-reflection-api` only; the engine adds `resolve(path)` | the owner | 2026-12-05 | E-P57 |
| Q-P57: Scala Native rows for the path artifact and the engine, linked, run and compared with the golden files, no support promise; Q-P14 extended | the owner | 2026-12-05 | E-P57 |
| Q-P50: the logical property as the canonical descriptor, `PropertyPath[E, V]` the one new type, resolved by the engine | delegation | 2026-12-05 | E-P56 |
| Q-P51: macros over lambdas typed by the entity, with the capture protocol, as revised (classification by the engine's table, scopes, exact type check, both orders; one order since the review, Q-P62) | delegation | 2026-12-05 | E-P56 |
| Q-P52: the Property Policy in a consumer module of its own | delegation | 2026-12-05 | E-P56 |
| Q-P53: paths ship as 1.1 after 1.0; 1.1 freezes `PathStep`, `PathScope`, `Captured` and the expansion targets; **revised by Q-P60** | delegation | 2026-12-05 | E-P56 |
| ADR-P13 accepted | delegation, placement by the owner | 2026-12-05 | E-P56, E-P57 |
| Q-P54: the requests to the siblings | open: the owner's own yes | — | E-P56 |
| Q-P59: Scala EE Reflection 1.0 (its snapshot of the tag v1.0.0 until Maven Central) after the review, then one `publishLocal` of Property's snapshot for validation | the owner | 2026-12-05 | E-P65 |
| Q-P60: paths ship with 1.0, together with the core and the engine, under one API baseline (revises Q-P53) | the owner | 2026-12-05 | E-P65 |
| Q-P61: what the selector accepts and the value type it computes (review F2, F3, F5 to F7) | delegation | 2026-12-05 | E-P66 |
| Q-P62: one expansion order for the capture protocol (review F1, F8) | delegation | 2026-12-05 | E-P66 |

## 4. Step 6a: paths

### 4.1 What was built

* **The path artifact** `scala-ee-property-path` (`path/`), package `com.anjunar.scalaee.property.path`, rows for the
  JVM, Scala.js and Scala Native, depending on `scala-ee-reflection-api` only (Q-P56, Q-P57):
  * `PathStep` (`Member(name)`, `Element`, `Key`, `Value`) and `PropertyPath[E, V]`: a `TypeToken[E]` root and a step
    vector, equal by root and steps, its hash computed when it is built; `/` composes, `render` gives
    `User.addresses[*].city`;
  * the selector macro (`PropertyPath.apply`, transparent, `V` computed) and `PropertyPath.all`, with the
    classification of 23.3 by type constructor and the closed table of collections; the core's holder types are known
    by name only (`HolderNames`);
  * the markers `each`, `eachKey`, `eachValue`, which expand to `@compileTimeOnly` methods of `PathMarker`, or, on a
    receiver without elements or entries, to a marker of their own that names the cause;
  * `PropertyPath.root` and `fromSteps`.
* **The engine** (`resolution/`): `PropertyResolver.resolve(path)`, cached per canonical path in a concurrent map,
  failures not cached; `ResolvedPath` with `path`, `steps`, `valueType`, `child`, `elements`, `keys`, `values` (not
  cached) and `describe`; `ResolvedStep(step, owner, property, reached)`; `PathResolutionException`, its message
  prefixed `[scala-ee-property]` and naming path, step and cause. The engine has a Scala Native row (Q-P57) and its
  conformance check runs there too (`resolutionNativeCheck`).
* **Tests.** In the path artifact: the selector's steps and `V` for every row of 23.3's table, generic roots, `all`,
  `root`, `fromSteps`, composition and `render`, its rejections on plain types (`PropertyPathSuite`, JVM and Node.js);
  Java members (`JavaGetterSuite`, JVM only); a marker outside a path as a compilation that must fail
  (`MarkerOutsidePathSuite`, the compiler itself, JVM only). In the engine's tests: the rejections that need the
  core's holders (`PathRejectionSuite`), the holder names against the core's classes and the two closed tables against
  each other (`HolderNamesSuite`, R-P17), Java members resolved (`JavaMembersSuite`), equality across separately
  compiled sources (`SeparateCompilationSuite`), a cached resolution allocating nothing, with the JIT and with `-Xint`
  (`PathAllocationSuite`, JVM only). The engine's conformance program gained five sections, `paths-resolve`,
  `paths-value-types`, `paths-doors`, `paths-equality` and `paths-failures`, with golden files.

### 4.2 Where the API differs from draft 0.13's 23.4

| Draft 0.13 | As built | Why |
|---|---|---|
| `PropertyPath.apply[E](inline select: E => Any)` and `all` | both take `(using TypeToken[E])` | the root's token is derived where the selector is written (23.3); the draft left the parameter out of the signature |
| `fromSteps[E](root: TypeToken[E], steps: Seq[PathStep])` | `fromSteps[E](root: TypeToken[E], steps: PathStep*)` | the macros expand to a call with the steps as arguments; one varargs method is one expansion target |
| the macro implementations and markers "internal" | `PathMacros`, `HolderNames`, `PathMarker`, `CaptureMacros` and `CaptureMarker` are `private[property]` | the API check's existing `private-package com.anjunar.scalaee.property` line covers them; the path artifact needs no rule of its own (`api-check/exclusions.txt`) |

Nothing else changed; 23.4 is updated in draft 0.14.

### 4.3 Decided while implementing

* **Java bean getters (23.3, the open point of 6a).** A selector names a Java bean getter by the property Reflection
  gives the member of kind `JavaBean`: `getName` and `getName()` give `Member("name")`, `isActive` (a `boolean`) gives
  `active`, `getURL` gives `URL`, decapitalised as `java.beans.Introspector` does; record accessors and fields are named
  as written. A Java method that is no getter (`size`, a `getNothing` returning `void`, an `isBoxed` returning
  `Boolean`) is rejected with "is a Java method, not a bean getter". The selector's naming rule and Reflection's are the same, so the
  limit of 23.9 is lifted **[V]** (E-P64: `JavaGetterSuite`, `JavaMembersSuite`).
* **Scala 3.10 flags a Java record's accessors as synthetic.** The selector rejected `JRecord.value` on 3.10.1 as a
  generated member; 3.9.0 accepts it. The member check now rejects a synthetic member only if it is not defined in
  Java; artifacts and names with `$` are rejected as before. Found by the 3.10.1 run, fixed, both versions pass.
* **A path through a call with arguments names its cause.** `u.name.get.substring(1)` inside a DSL reported "expected
  a property path" without saying why; the macro now finds the call's receiver and reports the walk's own message
  (`substring`: a path cannot step into java.lang.String).

## 5. Step 6b: the capture protocol

* **Built** (`path/`): `PathCapture.path[V]` with the exact type check, `rooted1` to `rooted4`, `PathScope` (one per
  evaluation of an entry point, compared by identity) and `Captured(scope, slot, path)`. Both expansion orders: with a
  plain `inline` entry point the operators expand first and leave slot markers, which the entry point resolves; with a
  `transparent inline` entry point the entry point expands first and replaces each parameter by a root marker
  (stripped of its `Inlined` wrapper, review F15), which the operators' macro recognises. Any other use of a
  parameter stays a `@compileTimeOnly` call and fails with "the entity parameter of a query or policy may only be used
  as the root of a property path"; a path that starts elsewhere fails with "a property path may only start at an
  entity parameter of the entry point". *After the review:* a `transparent inline` entry point that calls `rooted1`
  expands its operators first too, so the second order cannot occur with the shipped API, and its code did not work
  (F1); the protocol now has one order and refuses the other with a message (Q-P62, section 15).
* **The test DSL** (`resolution-tests/.../model/capture/`, not shipped): a policy (`readable`, `writable` on holders
  and plain members) and a query side (`select`, `===`, `like`, `sameAs`, `asc`, `desc`, `exists`) with operators on
  holders, on `ReadOnlyProperty` and on plain types, entry points of one to four parameters, plain and transparent,
  and a renderer that names scopes and aliases.
* **Scenarios** in the engine's conformance program, with golden files: `capture-policy`, `capture-query`,
  `capture-self-join`, `capture-subquery`, `capture-orders`, `capture-plain`, `capture-arity`, `capture-scopes`,
  `capture-effects`. The correlated subquery renders `… where exists (select t1 from Order t1 where t1.customer.id =
  t0.id)`, the defect of E-P51 (`t0.city = t0.name`) gone; both orders give equal captures; entities constructed and
  loads triggered while all of it runs: 0 and 0.
* **Rejections.** N2, N3, N4, N5, N9, N10 and "an entry point's argument must be a lambda" are type errors, checked
  with `typeCheckErrors` on the JVM and Node.js (`CaptureRejectionSuite`), N3 in all three forms: invariant holder
  operators (the type checker), operators on every type and on the covariant `ReadOnlyProperty` (the exact check).
  N1, N6, N7, N8, N11 and N12 are reported by `@compileTimeOnly`, after the type checker, so the compiler itself
  compiles each mistake on the test class path (`CaptureCompileSuite`, JVM only), N1 and N8 in both orders, N7 with a
  plain and a transparent entry point.

## 6. Step 6c: pilots

All three are in `pilots/`, on models of their own, and run in the pilots' conformance program beside phase 4's
(31 scenarios in all, 416 lines of golden output).

* **Policy** (`pilots/.../policy/`): `rules[E] { e => readable(e.x); writable(e.y, Rule.owner); ownedBy(e.id) }` on
  the capture protocol, for `AbstractEntity`, `User`, `UserInfo` and `Address`, modelled on the application's schemas;
  rules keyed by one-step paths per type and applied wherever the type appears; inherited members through Reflection's
  `baseTypes`, so the rules written once for `AbstractEntity` apply to every subclass; a generic helper
  `entityRules[E <: AbstractEntity: TypeToken]`; a nested entity (`User.info`) with rules of its own; a recursive
  reference (`User.manager`) that needs nothing more; an owner rule whose owner is passed down the walk. The view
  walks beside the graph with the engine's models, no path per node (23.8). Every path resolves when the policy is
  built; `writable` on a read-only plain member and a rule two steps deep fail there, with messages.
* **JPQL** (`pilots/.../jpql/`): the adapter `at(alias, path)` (navigation, joins for collections, `key()` and
  `value()` for maps); the lambda form on plain JPA-style entities (`var` members, `java.util` collections):
  `query[Commission] { c => select(c).where(c.status === CommissionStatus.Open).where(…) }`, with joins per query
  level and aliases per scope and slot; a correlated subquery over `Bid`; sort keys that arrive as names, looked up in
  the model and checked against the policy, as `QuerySurface.isSortable` did.
* **ORM over `Ref`** (`pilots/.../orm/`): `query[Order].where(o => o.status === OrderStatus.Open)` with one entry
  point per `where` and `orderBy` lambda, rendered to SQL with a join per `Ref` dereference (foreign key) and per list
  (back reference); a fetch plan `PropertyPath.all[Order](_.customer, _.lines.each.product.get.get.manufacturer)` that
  loads unloaded references from a store: 7 loads, 0 on a second run, 1 for a plan without the lines.

**What the pilots needed** (criterion 9):

* **From Property: nothing.** No change to the core, the path artifact or the engine was needed by any pilot.
* **A-P11 holds.** `Ref[T].get` resolves as an ordinary plain step in `Ref[Customer]`'s applied model (`plain get in
  Ref[Customer] -> Customer`); the ORM recognises its own step by the owner type, Property knows nothing of `Ref`.
* **The consumer's own design**, which section 23 leaves to it and which the pilots had to decide:
  * a policy keys inherited rules through the base types and passes the owner down the walk; writing a nested
    object's property therefore needs the outer owner (`write(…, outer)`);
  * an ORM `where` and `orderBy` lambda is an entry point of its own with a scope of its own; the ORM maps slot 0 of
    each to its root;
  * a policy that wants a clear message for `writable` on a `ReadOnlyProperty` declares an overload for it that calls
    `compiletime.error`; without it, overload resolution picks the plain-member overload and the exact type check
    reports a type mismatch, which is correct but says less;
  * in Scala, an alphanumeric operator such as `gt` binds more weakly than `||`, so
    `(c.tags.each.label === "urgent") || (c.price gt 1000L)` needs its parentheses; a DSL that wants symbolic
    precedence uses symbolic operators.
* **Rejections** (`PathPilotRejectionSuite`): `writable(u.score)` on a `ReadOnlyProperty` fails with the policy's own
  message, `writable(u.email)` and `writable(u.handle)` compile (the latter fails when the policy is built);
  `c.status === 5` fails the exact check; `c.price gt "a"` does not compile.

## 7. Measurements

### 7.1 B-P14 and B-P15 (criterion 10, Q-P58)

JMH on HotSpot C2, with the conventions of 17.4 and phase 1: two forks of five 1-second iterations after five
warm-up iterations, the forks pinned with high priority to the performance cores (E-P63; an unpinned first run gave
about twice the times and is discarded). Medians:

| Budget (23.8) | Benchmark | 3 paths cached | 1,000 paths cached | Allocated | Status |
|---|---|---:|---:|---:|---|
| B-P14: ≤ 50 ns, 0 B | `bp14ResolveUser`, root `User` | 9.24 ns | 13.18 ns | 0 B | **met** |
| B-P14 | `bp14ResolveBoxInt`, root `Box[Int]` | 17.53 ns | 35.31 ns | 0 B | **met** |
| reported, not budgeted | `resolveDeepRoot`, root `Box[Map[String, List[Folder]]]` | 48.73 ns | 88.46 ns | 0 B | — |
| baseline | `HashMap.get`, an equal `String` key | 3.56 ns | 3.50 ns | 0 B | — |
| B-P15: ≤ 200 ns, O(steps) | `bp15BuildThreeSteps`, `_.manager.get.home.get.city` | 15.23 ns | | 160 B | **met** |
| information | `buildThreeStepsWithElement`, `_.addresses.each.city` | 14.42 ns | | 144 B | — |
| information | `captureThreePaths`: one scope, three captured paths and their list | 55.00 ns | | 560 B | — |

A cached resolve costs a hash lookup and an equality check of root and steps; the applied root's `TypeToken`
equality, which compares type arguments, presumably makes `Box[Int]` slower than `User` and the deep root slower still. With 1,000 paths cached the
resolves are slower, the baseline is not; the setup's paths are long (`Node.next…name`, up to 997 steps) and the
table larger, so type-profile pollution at the equality check or memory effects are candidates. Not examined; the
budget is met either way. Building and capturing are an order of magnitude cheaper than E-P51's crude loops
suggested (98 ns and 730 ns there, without warm-up). Both budgets are decided as proposed (Q-P58).

**After the review (E-P68).** The same benchmarks on Reflection 1.0, with B-P15 also at six steps. The machine was
shared: other sessions' builds overlapped 16 of the 24 forks (a sampler logged them), so those times are upper bounds.
Means:

| Budget (23.8) | Benchmark | 3 paths cached | 1,000 paths cached | Allocated | Status |
|---|---|---:|---:|---:|---|
| B-P14: ≤ 50 ns, 0 B | `bp14ResolveUser`, root `User` | 11.62 ns | 13.95 ns (disturbed) | 0 B | **met** |
| B-P14 | `bp14ResolveBoxInt`, root `Box[Int]` | 18.97 ns | 30.23 ns | 0 B | **met** |
| reported, not budgeted | `resolveDeepRoot` | 52.00 ns (disturbed) | 116.26 ns (disturbed) | 0 B | — |
| baseline | `HashMap.get` | 3.57 ns (disturbed) | 3.55 ns (disturbed) | 0 B | — |
| B-P15: ≤ 200 ns, O(steps) | `bp15BuildThreeSteps` | 26.85 ns (disturbed) | | 208 B | **met** |
| B-P15 | `bp15BuildSixSteps`, `_.manager.get` four times, then `home.get.city` | 38.49 ns (disturbed) | | 272 B | **met** |
| information | `buildThreeStepsWithElement` | 29.01 ns | | 192 B | — |
| information | `captureThreePaths` | 90.39 ns (disturbed) | | 688 B | — |

Building a path now costs 48 B and about 11 ns more: `fromSteps` copies its varargs into an array of its own (F9,
E-P66). The difference is the same in a first run that was disturbed throughout and in the quiet fork pair of
`buildThreeStepsWithElement`, so it is the copy, not the load. Six steps cost 64 B more than three, which is O(steps).
A factory without the copy, reserved for the selector's expansion, would recover the 48 B at the price of a second
public expansion target; not done, since B-P15 is met with 87 % to spare.

### 7.2 Compile time (criterion 11, A-P12)

`spikes/compile-time/`: a generated file of 100 queries in the JPQL pilot's lambda form, five shapes of four or five
captured paths each, the selected root included (navigation, a chain of two references, `each` on a `java.util.Set`,
`eachKey` and `eachValue` on a `java.util.Map`, `sameAs`), compiled with the model and the DSL (without its renderer)
against the path artifact built with 3.9.0 (E-P62). Cold: a new JVM per compilation, five alternating rounds. Warm: one JVM, three warm-up
rounds, then ten. Two runs; other processes on the machine were not stopped, so single values vary, the medians
do not. Medians:

| Scala | Model and DSL, cold | With 100 queries, cold | 100 queries add, cold | Warm: without, with, added | Class files of the queries |
|---|---:|---:|---:|---|---:|
| 3.10.1, run 1 | 2295 ms | 6819 ms | +4524 ms | 262, 1476, +1214 ms | 51,797 B |
| 3.10.1, run 2 | 2279 ms | 6378 ms | +4099 ms | 232, 1313, +1081 ms | 51,797 B |
| 3.9.0, run 1 | 2303 ms | 7275 ms | +4972 ms | 276, 1435, +1159 ms | 51,797 B |
| 3.9.0, run 2 | 2276 ms | 7213 ms | +4937 ms | 313, 1805, +1492 ms | 51,797 B |

So 100 queries add 1.1 to 1.5 s to a warm compilation (11 to 15 ms per query) and 4.1 to 5.0 s to a cold one, and
517 bytes of class file per query, on both versions. The independent review's estimate of 1.5 to 4 s cold (not
evidence) is of the same order. A-P12 is verified as a measurement: acceptable for a module of a hundred queries; a module of thousands
would split them, as it would any inline-heavy code (R-P15 is about run time, not this).

## 8. Acceptance criteria (23.10)

| # | Criterion | Result | Evidence |
|---|---|---|---|
| (1) | every path of E-P52 and E-P58 and the listed shapes resolve with the expected steps; the log is identical on all targets (A-P10) | **met**: `paths-resolve`, `paths-doors` and the rest identical on HotSpot, the native image, Node.js (fast and full) and Scala Native, on both Scala versions | E-P64 |
| (2) | `V` equals the resolved `valueType` for every row of 23.3; the holder names checked against the core (R-P17) | **met** for the rows of 23.3: `paths-value-types`; `HolderNamesSuite`. *After the review* (F2, F3): other shapes compiled with another `V`; now 48 rows, `V` the resolved type or, in a bounded helper, an upper bound of it (Q-P61, section 15) | E-P64, E-P67 |
| (3) | each rejection of E-P58 and each selector mistake of E-P51 a negative compile test on both versions, with its message; a marker outside a path a failing compilation | **met**: `PropertyPathSuite`, `PathRejectionSuite`, `JavaGetterSuite`, `MarkerOutsidePathSuite` | E-P64 |
| (4) | equal paths from different modules and generic helpers equal and hash equal; a cached resolution allocates nothing; each failure names path, step and cause | **met**: `paths-equality` and `SeparateCompilationSuite` (main and test sources, two separate compilations; not across sbt modules, where the expansion is the same call of `fromSteps`), `PathAllocationSuite` (JIT and `-Xint`) and 0 B in JMH, `paths-failures` (13 kinds) | E-P63, E-P64 |
| (5) | the path artifact's scan; the engine's scan unchanged; `apiCheck` covers the new artifact and the expansion targets and shows only additions; the 3.9.0 artifacts under 3.10.1 | **met**: `pathForbiddenApiCheck`, `resolutionForbiddenApiCheck`; `apiCheck` path-itself 0/0, the additions test A to D; the consumer's output identical under 3.10.1 and 3.9.0 | E-P60, E-P61, E-P64 |
| (6) | N1 to N12 rejected on both versions with their messages, `u.status === 5` by the exact check; the requested forms, a self-join and a correlated subquery give the expected paths, scopes and slots on all targets | **met**: `CaptureRejectionSuite`, `CaptureCompileSuite`; `capture-*` golden files | E-P64 |
| (7) | both expansion orders, plain and transparent, on both versions; nested entry points give distinct scopes | **met in its letter only**: `capture-orders`, `capture-scopes`; the "transparent" entry point produced the first order too (F1). *After the review:* one order, the other refused with its message (Q-P62); `capture-orders` shows a consumer's transparent entry point and a macro entry point apart, `CaptureCompileSuite` the refusal (section 15) | E-P64, E-P67 |
| (8) | entities constructed and values read during DSL evaluation: zero | **met**: `capture-effects`: 0 constructed, 0 loads | E-P64 |
| (9) | each pilot runs identically on the JVM, Node.js and Scala Native and reports what it needed | **met**: `pilotsCheck` (also the native image) and `pilotsNativeCheck`; section 6 | E-P64 |
| (10) | B-P14 and B-P15 measured with JMH | **met** | E-P63 |
| (11) | compile time of 100 queries on both versions (A-P12) | **measured** | E-P62 |

## 9. Verification

The final run (E-P64, 2026-12-05) ran every test and check of the CI workflow on the final tree, first on Scala
3.10.1, then on 3.9.0, each with a fresh, empty sbt disk cache and every project of the core, its tests, the path
artifact, the engine, its tests and the pilots cleaned first, one `sbt --server -batch` call per group as CI runs them.
All 26 groups ended with exit code 0, in 9.6 minutes on 3.10.1 and 11.4 on 3.9.0.

| Group | Scala 3.10.1 | Scala 3.9.0 |
|---|---|---|
| The core's tests, JVM / Node.js | 67 / 56 | 69 / 58 |
| The path artifact's tests, JVM / Node.js | 9 / 5 | 9 / 5 |
| The engine's tests, JVM / Node.js | 70 / 55 | 70 / 55 |
| The pilots' tests, JVM / Node.js | 6 / 4 | 6 / 4 |
| Failed tests | 0 | 0 |

The counts are munit's passed tests. The core's two extra tests on 3.9.0 are the LTS-only `ClosedHierarchyCompileSuite`
(E-P20), as in phases 1 to 5. The JVM rows run more because some suites live in the JVM-only test directory: in the path
artifact `JavaGetterSuite` (Java sources) and `MarkerOutsidePathSuite` (it runs the compiler); in the engine
`JavaMembersSuite`, `CaptureCompileSuite`, `ConcurrentResolutionSuite` and `PathAllocationSuite`; in the pilots
`SagaAllocationSuite`.

| Check | Result on both versions |
|---|---|
| Forbidden-API scans (22.4) of the core, the engine and the path artifact | 0 violations each; the scanner's self-test finds its 2 expected violations; the path artifact's scan forbids the core's 45 classes by name and finds none |
| The core's conformance program | 90 scenarios, identical to the golden files on HotSpot, Node.js (`fastLinkJS`, `fullLinkJS`), in a native image and on Scala Native |
| The engine's conformance program, with the paths and capture sections | 27 scenarios, 431 lines, identical to the golden files on the same five targets |
| The pilots' program | 31 scenarios, 416 lines, identical on the same five targets, with no per-platform golden file |
| `apiCheck` without a baseline | the fixture's 3 problems found by MiMa and by TASTy-MiMa; the core, the engine and the path artifact against themselves 0 |

The per-platform golden files belong to the core's `equality-nan-in-containers` (6.2, E-P2) and the engine's
`resolution-set-checks-numbers` (on Scala.js a number's runtime class does not tell `Int` from `Double`), both from
earlier phases; phase 6 added the latter's Scala Native file, whose content equals the JVM's. Before and after the run, the file list of
`~/.ivy2/local/com.anjunar` (2478 files, with times and sizes) is identical, and nothing of this project is in it.

Warnings. 3.10.1 warns E235 ("Catching Throwable can lead to unexpected behavior") 130 times: 90 in the core's own
deliberate catches (8.7), which phases 1 to 5 left visible (phase 5 report, section 9), the core being compiled for
three platforms; 40 in the conformance programs, the pilots' program and two test suites. Neither the path artifact nor
the engine warns, and no caller of a path macro or of the capture protocol does. 3.9.0 gives no E235. Both versions
give Reflection's R112 for the engine's test model member `Person.deferred`, unreadable on purpose (phase 3 report,
R2).

**After the review (E-P67).** The same run on the final tree, built against Scala EE Reflection 1.0.0-SNAPSHOT, which
is the code of Reflection's tag v1.0.0: a build of that commit from a clone has the same entries as the local snapshot
and, apart from line endings, the same sources. All 26 groups ended with exit code 0, in 9.1 minutes on 3.10.1 and 8.3
on 3.9.0; `~/.ivy2/local/com.anjunar` (then 2883 files) was identical before and after.

| Group | Scala 3.10.1 | Scala 3.9.0 |
|---|---|---|
| The core's tests, JVM / Node.js | 67 / 56 | 69 / 58 |
| The path artifact's tests, JVM / Node.js | 10 / 5 | 10 / 5 |
| The engine's tests, JVM / Node.js | 78 / 61 | 78 / 61 |
| The pilots' tests, JVM / Node.js | 7 / 5 | 7 / 5 |
| Failed tests | 0 | 0 |

The engine's conformance program has 27 scenarios and 448 lines, the review's shapes among them, identical to the
golden files on all five targets; the core's and the pilots' programs are unchanged. No golden file changed for the
switch to Reflection 1.0. E235 occurs 131 times on 3.10.1, once more than before, in the new concurrency test of
`ConcurrentResolutionSuite`; R112 as before.

## 10. Decisions under the delegation

| Decision | Date | Record |
|---|---|---|
| Q-P58: B-P14 and B-P15 as proposed in 23.8, now [D]; the deep root stays reported, not budgeted | 2026-12-05 | E-P63, 19.4 |
| Java bean getters in selectors named as Reflection names them (23.3); the limit of 23.9 lifted | 2026-12-05 | E-P64 |
| `apply` and `all` take `(using TypeToken[E])`; `fromSteps` takes varargs (section 4.2) | 2026-12-05 | 23.4 |
| Q-P61: the selector accepts exactly what the resolver resolves; `V` by the rules of 23.3 (after the review, F2, F3, F5 to F8) | 2026-12-05 | E-P66, E-P67, 19.4 |
| Q-P62: the capture protocol supports one expansion order and refuses the other (after the review, F1) | 2026-12-05 | E-P66, E-P67, 19.4 |

## 11. Assumptions and risks

| Id | State after phase 6 |
|---|---|
| A-P10 | **Verified**: the resolution of paths gives identical logs on HotSpot, in a native image, on Node.js and on Scala Native; the engine's forbidden-API scan passes unchanged (E-P64) |
| A-P11 | **Verified** by the ORM pilot: `Ref[T].get` is an ordinary plain step (E-P64), provided Reflection describes `Ref` (review F20; part of Q-P54's request) |
| A-P12 | **Verified** as a measurement: 100 queries add 1.1 to 1.5 s warm, 4.1 to 5.0 s cold, 517 B each (E-P62) |
| A-P13 | **Not checked.** An IDE's view of selectors and DSL lambdas needs a person at IntelliJ IDEA; it stays an assumption for the owner |
| R-P12 | One order supported, the reverse refused with its message (Q-P62, section 15); draft 0.14's "both orders handled and tested" was wrong (F1) |
| R-P15 | Measured: a three-path capture costs 55 ns and 560 B (E-P63), far below E-P51's crude figures |
| R-P17 | The holder names and the two closed tables are checked by a test (`HolderNamesSuite`); the shapes outside the table that the review found are decided and compared (Q-P61, 48 rows of `paths-value-types`) |

## 12. What remains for the owner

* **Q-P54.** The requests to the ORM's and validation's owner sessions wait for the owner's own yes; their texts are
  not written yet. They would carry section 23, its evidence and this report.
* **Reflection.** The `@main` finding (E-P61) belongs to Reflection's owner session: the wrapper class of a top-level
  `@main def run()` is described, and the generated `run$$Reflection.scala` references `consumer.run`, which does not
  compile, on 3.9.0 and 3.10.1. It does not affect this project (no `@main` is described here).
* **A-P13**, by hand in IntelliJ IDEA (section 11).
* **Release 1.0** (Q-P60, which revised Q-P53): the core, the path artifact and the engine together, on Reflection
  1.0.0 once it is released (Q-P59); then `SCALA_EE_API_BASELINE` set to the release covers all three. The CI
  workflow builds Reflection from source at `67db965` (the tag v1.0.0 with its snapshot version); for the release it
  must name the published 1.0.0 instead.
* **The delegated decisions** of this phase (section 10, Q-P50 to Q-P52, Q-P58, Q-P61, Q-P62), for the owner to revisit.
* **`Scala-EE-ORM-Architecture.md`** at the repository's top level belongs to no section of this project (a follow-up
  of the review); where it belongs is the owner's call.

## 13. How to reproduce

Commands as in `docs/evidence/README.md` (E-P60 to E-P64). In short, from PowerShell at the repository root, with
`$env:LLVM_BIN = 'C:/Program Files/LLVM/bin'`:

* tests and checks (E-P64), once as is and once with `$env:SCALA_EE_SCALA_VERSION = '3.10.1'`, each from a fresh
  `SBT_LOCAL_CACHE`: `sbt --server -batch <command>` with each of `scalaEePropertyTests/testFull
  scalaEePropertyTestsJS/testFull`, the same for `scalaEePropertyPath`, `scalaEePropertyResolutionTests` and
  `scalaEePropertyPilots`, `forbiddenApiCheck resolutionForbiddenApiCheck pathForbiddenApiCheck`, `conformanceCheck`,
  `nativeLinkCheck`, `resolutionCheck`, `resolutionNativeCheck`, `pilotsNativeCheck`, `pilotsCheck`, `apiCheck`;
* the API additions (E-P60) and the Scala Next consumer (E-P61): `spikes/api-additions/additions-test.ps1` and
  `spikes/scala-next-consumer/run.ps1`, each with `-Repo . -Copy <a copy made with robocopy>`; both write only into the
  copy and `target/phase6/`;
* the compile time (E-P62): `spikes/compile-time/run.ps1 -Repo . -ScratchRepo <copy>/consumer-repo -Work <dir>`;
* JMH (E-P63), from Git Bash: `MSYS_NO_PATHCONV=1 sbt --server -batch "benchmarksPaths/Jmh/run -prof gc -rf json -rff
  <abs>/target/phase6/jmh-paths.json -jvmArgsAppend -XX:-UseJVMCICompiler"`, with the forks pinned (E-P63 gives the
  watcher), then `node benchmarks/summarize-jmh.mjs`.

After the review (section 15):

* the review's probe (E-P66): `spikes/phase6-review-probe/run.ps1 -Copy <empty dir> -Out <dir>`; the varargs spike:
  `scala-cli run spikes/varargs-copy/VarargsCopy.scala`, also with `--js` and `--native`;
* the final verification on Reflection 1.0 (E-P67): the commands of E-P64 again, every project cleaned, a fresh
  `SBT_LOCAL_CACHE` per Scala version, with the file list of `~/.ivy2/local/com.anjunar` recorded before and after;
* JMH again (E-P68): as E-P63, with B-P15 at three and six steps.

After changing a macro in `path/`, clean the projects that expand it before testing: Zinc does not recompile callers
when only a macro's implementation changes.

## 14. Files

Changed or added in this phase (the repository has no commits; nothing is committed, pushed or published). The core
(`core/`) and its tests (`tests/`) are unchanged.

| Area | Files |
|---|---|
| Path artifact (new) | `path/src/main/scala/com/anjunar/scalaee/property/path/`: `PropertyPath.scala`, `PathMacros.scala`, `Markers.scala`, `PathCapture.scala`, `CaptureMacros.scala`; tests `path/src/test/scala/…/path/PropertyPathSuite.scala`, `…/path/model/Model.scala`, `path/src/test/scalajvm/…/path/JavaGetterSuite.scala`, `MarkerOutsidePathSuite.scala`, `jmodel/JAddress.java`, `JBean.java`, `JRecord.java` |
| Engine | `resolution/src/main/scala/…/resolution/PropertyResolver.scala` (`resolve(path)`, the path cache), `ResolvedPath.scala` (new) |
| Engine's tests | `resolution-tests/src/main/scala/…/resolution/model/`: `Main.scala`, `PathScenarios.scala`, `CaptureScenarios.scala` (new), `paths/PathModel.scala`, `capture/Dsl.scala` and `capture/OrderProbe.scala` (new); tests `CaptureRejectionSuite.scala`, `HolderNamesSuite.scala`, `PathRejectionSuite.scala`, `SeparateCompilationSuite.scala` (`src/test/scala`), `CaptureCompileSuite.scala`, `JavaMembersSuite.scala`, `PathAllocationSuite.scala` (`src/test/scalajvm`); golden files `paths-*.log` (5), `capture-*.log` (9), `resolution-set-checks-numbers.scala-native.log` (the Scala Native row; its content equals the JVM's and the native image's) |
| Pilots | `pilots/src/main/scala/…/pilots/`: `Main.scala`, `PathPilots.scala`, `Sections.scala`, `policy/Policy.scala`, `policy/PolicyPilot.scala`, `jpql/Jpql.scala`, `jpql/JpqlPilot.scala`, `orm/RefQueries.scala`, `orm/RefPilot.scala`, `model/accounts/Accounts.scala`, `model/jpa/Jpa.scala`, `model/refs/Refs.scala`; test `PathPilotRejectionSuite.scala`; golden files `policy-*.log` (4), `jpql-*.log` (4), `orm-ref-*.log` (3) |
| Benchmarks (new) | `benchmarks-paths/src/main/scala/…/bench/paths/PathBenchmarks.scala`, `model/Model.scala` |
| Build and checks | `build.sbt` (the path matrix, the engine's and pilots' Native rows, `benchmarksPaths`, the compiler on the engine's test class path), `project/Checks.scala`, `project/Conformance.scala`, `project/ApiCheck.scala` (the path artifact; one baseline for all three since the review, Q-P60), `api-check/exclusions.txt` (comment), `.github/workflows/ci.yml` |
| Spikes (new) | `spikes/path-artifact/` (E-P58), `spikes/api-additions/additions-test.ps1` (E-P60), `spikes/scala-next-consumer/` (E-P61), `spikes/compile-time/` (E-P62); `spikes/metamodel-inventory/count.sh` extended (E-P59) |
| Documents | `docs/ARCHITECTURE.md` (drafts 0.13 and 0.14), `docs/phase6/report.md`, `docs/phase6/section23-review.md`, `docs/evidence/README.md`, `docs/evidence/E-P56` to `E-P64` files, `README.md`, `CLAUDE.md` |

Changed or added after the independent review (section 15):

| Area | Files |
|---|---|
| Path artifact | `path/src/main/scala/…/path/`: `PathMacros.scala`, `CaptureMacros.scala`, `PathCapture.scala` (comments), `PropertyPath.scala` (`fromSteps`); tests `path/src/test/scalajvm/…/path/JavaGetterSuite.scala`, `jmodel/JBean.java`, `jmodel/JRecord.java` |
| Engine | `resolution/src/main/scala/…/resolution/ResolvedPath.scala` (wildcards, root checks, messages, the chained cause) |
| Engine's tests | `resolution-tests/src/main/scala/…/resolution/model/`: `paths/EdgeModel.scala` (new), `Model.scala`, `PathScenarios.scala`, `CaptureScenarios.scala`, `capture/Dsl.scala`, `capture/OrderProbe.scala`; tests `CaptureEdgeSuite.scala` (new), `CaptureRejectionSuite.scala`, `PathRejectionSuite.scala`, `scalajvm/…/CaptureCompileSuite.scala`, `scalajvm/…/ConcurrentResolutionSuite.scala`; golden files `paths-value-types`, `paths-doors`, `paths-equality`, `paths-failures`, `capture-orders` |
| Pilots | `pilots/src/test/scala/…/pilots/GuideResolutionSuite.scala` (the guide's section 10) |
| Benchmarks | `benchmarks-paths/src/main/scala/…/bench/paths/PathBenchmarks.scala` (six steps) |
| Build and checks | `build.sbt` (Reflection 1.0, the path artifact under the common baseline, comments), `project/plugins.sbt` (Reflection's plugin 1.0), `project/ApiCheck.scala` (one baseline), `api-check/exclusions.txt` (the inline accessors), `.github/workflows/ci.yml` (`REFLECTION_REF`, comments) |
| Spikes (new) | `spikes/phase6-review-probe/` (the review's probe and its run script), `spikes/varargs-copy/` (E-P66) |
| Documents | `docs/ARCHITECTURE.md` (draft 0.15), this report (sections 1, 3, 7.1, 9 to 15), `docs/phase6/review-findings.md` (new, a record), `docs/guide.md` (section 10, paths), `docs/evidence/README.md`, `docs/evidence/E-P65` to `E-P68` files, `README.md`, `CLAUDE.md` |

## 15. Independent review of phase 6

The review ran at the owner's request (E-P65): Claude Fable at effort max, a nested session, given the brief, the
documents and the code, not this session's conclusions. It reviewed the tree of 2026-12-05, 05:02, in a copy, with a
probe project of 226 cases (selectors, capture, expansion order, resolution, Java members) on Scala 3.9.0 and 3.10.1.
Its findings are copied as a record to `docs/phase6/review-findings.md`: no blocker, 4 major, 9 minor, 7 informational.

**Reproduced before it was fixed.** The review's probe (kept in `spikes/phase6-review-probe/`) ran here on the
unchanged tree, in a copy (`target/phase6-fix/`), on Scala 3.9.0: 226 cases with the review's outcomes, 8 of them
compiler crashes, 21 selectors that compiled and did not resolve, 12 whose `V` differed from the resolved type (E-P66).
On the final tree, with Reflection 1.0, on 3.9.0 and 3.10.1: no crash; one selector that does not resolve, a root that
Reflection does not describe, with its message; six whose `V` differs, each a documented rule (`T | Null`, a bounded
helper's upper bound); 59 cases changed, each by one of the findings below. 3.10.1 differs from 3.9.0 in the compiler's
notes and warnings, in the owner it names for `hashCode`, and in one shape: an ascription to a supertype in an inline
method's argument (`(u: Entity).id`), which 3.9.0's compiler rejects by itself, without any macro of this project
("cannot establish a reference"), and 3.10.1 compiles and captures as `User.id` (E-P66).

| Finding | What was wrong | Resolution | Tested by |
|---|---|---|---|
| F1 (major) | The capture protocol's outer-first order cannot occur with the shipped API (`rooted1` to `rooted4` are plain inline), so the test of "both orders" tested the first twice; the code for the second did not work | One order (Q-P62): a consumer's entry point, plain or transparent, gets the operators expanded first; an operator that meets an already replaced parameter fails with "the entry point was expanded before this operator …"; the test DSL's `queryFirst` and `query2First` are now `queryTransparent` and `query2Transparent`; the order probe shows a consumer's transparent entry point and a macro entry point apart | `capture-orders` (a transparent entry point: 1 slot marker, 0 other uses); `CaptureCompileSuite`, R-P12, with the test-only macro entry point `queryOuterFirst` |
| F2 (major) | The selector accepted shapes the resolver does not resolve (wildcards, singleton types, nested objects, non-public and `@unreflected` members, inner classes, opaque types) and gave `V` types the resolver does not reach (covariant overrides, `T \| Null`) | Q-P61: the selector rejects what Reflection does not describe or convert, each with a message; member types as seen from the type reached; a wildcard by its upper bound in the macro and the resolver; a type the root binds through the root; non-public members only with `PrivateAccess` | `PathRejectionSuite` (three new tests); `paths-value-types` (twelve new rows, 48 in all, and a private holder of a class with `PrivateAccess`) |
| F3 (major) | The compiler crashed where `V` depends on the instance | `V` is approximated: an abstract type member or a projection is widened to its upper bound or to the class argument; inner classes are rejected; in a helper over a bounded type parameter `V` is the bound's view, an upper bound of the resolved type (23.3, 23.9) | the probe: 8 crashes before, none after (E-P66); `paths-value-types`, three upper-bound rows |
| F4 (major) | "Paths ship as 1.1 after 1.0" could not be carried out from this tree | The owner's decision: paths in 1.0 (Q-P60, E-P65). One baseline for the three artifacts; `SCALA_EE_PATH_API_BASELINE` is gone (`project/ApiCheck.scala`, `build.sbt`, the CI workflow, `README.md`) | `apiCheck` (E-P67) |
| F5 (minor) | Java accessors named otherwise than by Reflection | A record component named like a getter is named as written; a record's method that is no component is rejected; a `getX` beside a `boolean` `isX` is rejected with a message that names `isX` | `JavaGetterSuite` (two tests) |
| F6 (minor) | A refined holder type threw inside the macro | Rejected with a message | `PathRejectionSuite` |
| F7 (minor) | The exact check rejects numeric literals of another width | Kept, since accepting them weakens the check that rejects `u.status === 5`; documented with the message and the remedies in 23.9 (Q-P61) | — |
| F8 (minor) | A captured path was rooted at the lambda parameter's declared type | The parameter must have the entry point's entity type, or no declared type | `CaptureRejectionSuite` |
| F9 (minor) | `fromSteps` kept the caller's array | The steps are copied into an array of their own. The new test found the same fault in the first fix on Scala Native, where `Vector.from` keeps an `ArraySeq`'s array (reproduced in `spikes/varargs-copy`, E-P66); the copy is now explicit | `paths-equality`, on all five targets |
| F10 (minor) | The markers do not compile inside an inline method | Documented in 23.9 with the message and the remedy; no code change is known that lifts it | — |
| F11 (minor) | "Met with a wide margin" against 71 % of B-P14; the growth with 1,000 cached paths unexplained; B-P15's "O(steps)" on one length | 17.3, 23.8 and section 1 of this report give the numbers instead; 23.8 says that 1,000 cached paths is the measured range, not a property of the design, and leaves the growth unexplained; the discarded unpinned run's numbers were not kept and cannot be added; B-P15 measured at three and six steps (E-P68) | E-P68 |
| F12 (minor) | An internal refactoring of the macro objects failed TASTy-MiMa: the compiler's inline accessors counted as API | An `exclude` rule in `api-check/exclusions.txt`; the review's experiment repeated (the marker macros moved behind a new object, a private method renamed): it passes with the rule and fails without it | E-P66 |
| F13 (minor) | The status texts disagreed | One pass over the architecture document's status, contents, sections 1, 19 to 21 and 23 and Appendix C, `README.md`, `CLAUDE.md` and the build's comments; a section on paths in `docs/guide.md` | — |
| F14 (info) | `resolve` did not check roots built by hand | The root must be a class with properties that Reflection describes, with its class's number of type arguments; a `null` step fails with `PathResolutionException` | `paths-failures` (three rows) |
| F15 (info) | Misleading messages | A pattern-matching lambda, a collection inside an `Option`, `child` with a property of another class or another model, the type forms the engine reports, and Reflection's exception chained as the cause. Unchanged: a method passed as the entry point's argument is reported as a use of the parameter, which it is after eta-expansion | `CaptureRejectionSuite`, `PathRejectionSuite`, `paths-doors` |
| F16 (info) | What the freeze covers beyond 23.4's list | 23.4, "What 1.0 freezes" | — |
| F17 (info) | Tests whose names promise more than they assert | Messages asserted (N3, `isEqualTo`); `resolve(path)` from eight threads at once, 200 rounds of six paths; the value-type rows cover the shapes of F2; the order scenario relabelled. Criterion (4)'s "different modules" stays main and test sources of one module, as section 8 says | `CaptureRejectionSuite`, `ConcurrentResolutionSuite` |
| F18 (info) | Two places more lenient than 23.9 | Documented in 23.9 | — |
| F19 (info) | `-Yexplicit-nulls` | Documented in 23.9 | — |
| F20 (info) | A-P11's precondition | Stated in A-P11 and in Q-P54's request | — |

The review's follow-ups: the comment in `build.sbt` that called the JVM rows the published ones is corrected (the
Scala.js rows are published too, the Scala Native rows are run and compared, not published); the Reflection version is
Q-P59; `Scala-EE-ORM-Architecture.md` is the owner's (section 12); the `@main` finding stays Reflection's.

**The changed rules are decided under the delegation** where they change what compiles (Q-P61, Q-P62), before 1.0
freezes them (R-P18); F4 and the Reflection version were the owner's (Q-P59, Q-P60, E-P65).

**Verification after the review.** See E-P67 (the tree on Reflection 1.0, both Scala versions, every test and check of
the CI workflow) and E-P68 (JMH).
