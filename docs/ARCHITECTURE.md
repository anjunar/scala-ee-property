# Scala EE Property — Architecture Document

| | |
|---|---|
| Status | Draft 0.26: the cost of XR-O2 measured (2026-12-08, E-P82; the Anjunar stack plan's A-P2): B-P6, B-P7, B-P8 and B-P11 before XR-O2 and in v1.0.0, in an A/B on the performance cores, give a geometric mean of 0.999 for B/A and identical allocation; `ensureLoaded()` costs nothing measurable (17.3). Draft 0.25: **XR-O5 built for 1.1** (2026-12-08, E-P81): the containment hook of 7.10 in the core, with the conformance scenarios `containment-*` and `ContainmentSuite`, verified on HotSpot, on Node.js, in a native image and on Scala Native; `apiCheck` against 1.0.0 finds additions only; JMH against 1.0.0 on the same machine: an effective unobserved `set` (B-P2) went from 3.77 to 4.42 ns, still within its 5 ns, and the other budgets the hook touches did not move; Q-P71 decided as recommended under the owner's delegation. Draft 0.24: **XR-O5 designed for 1.1** (2026-12-08, E-P80): the containment hook of 7.10, `Containment[-A]` registered with `containment(hook)` on list, set and scalar holders and called inside each operation that changes their content, after the version moved and before any listener runs; modelled on a copy of the core in 17 scenarios, identical on HotSpot and Node.js; the shape and rules are Q-P71 **[P]**, agreed by the ORM's thread. 1.0 is unchanged. Draft 0.23: **XR-O5 for 1.1** (2026-12-08, E-P79): the owner decided that the ORM's bidirectional associations come in its 1.1, as an `@Owner` field in the child; Property 1.1 adds a synchronous hook on collection mutations for it (19.5, 20); 1.0 is unchanged. Draft 0.22: **Q-P54 decided** (2026-12-08, E-P78): the ORM adopts canonical paths now, validation 1.0 stays as it is and adopts `PropertyPath` in 1.1. Draft 0.21: **collections that load on access** (7.9, 2026-12-08): the ORM's XR-O2, decided by the owner as recommended (Q-P70): `unload(loader)`, `fill`, `isLoaded` and `load()` on the list, set and map properties, and `Property.inPropagation`, where a loader can refuse to load; an addition to the core's API without a break, verified on HotSpot, Node.js, in a native image and on Scala Native (E-P77). The rules of sections 5 to 11 are unchanged for a collection that is loaded. Draft 0.20: **the requests of the family's other members recorded** (2026-12-08, 19.5): Scala EE Servlet's XR-S3 met by documentation (16.3, the guide's section 8), the Property Policy's XR-PP4 by two notes in 23.4 and 23.5 and the policy's place in this repository (23.5); the ORM's XR-O2 and Scala EE UI's XR-UI1 and XR-UI5 recorded with their state; no rule of sections 4 to 17 changed, the core is unchanged. Draft 0.19: the JavaFX bridge ships with 1.0 (Q-P66, revised by the owner on 2026-12-05): published with the core, the path artifact and the engine, its POM names `javafx-base` as provided without a platform classifier, and `apiCheck` compares it with the release like the others. Draft 0.18: draft 0.17 prepared for the release of 1.0 (`docs/release.md`): Reflection's release 1.0.0 consumed (Q-P59), version `1.0.0-SNAPSHOT`, the POM metadata with the MIT licence (the owner's choice for the whole family, 2026-12-05), signing and staging for Maven Central. Draft 0.17: draft 0.16 with phase 7a, the JavaFX bridge, implemented and verified on Scala 3.9.0 and 3.10.1, on HotSpot and in a native image (E-P73 to E-P76, `docs/phase7/report.md`). Implementation raised three questions, which the owner decided: the package keeps its name, and that it shadows JavaFX's root package after a wildcard import of the core's package is documented (Q-P67, E-P73); JavaFX's own list change builder builds wrong changes for some sequences of steps in one change, so A-P14 fails and the bridge computes the JavaFX change of each delivery itself (Q-P68, E-P74); a correction a model listener makes while JavaFX's `bindBidirectional` writes reaches the bridge's property but not the control, as between two JavaFX properties, and rule 2 of 24.5 says so (Q-P69, E-P75). A-P15 holds. No rule of sections 4 to 17 changed; the core, the path artifact and the engine are unchanged. 7b, JCommander's spike, is the consumer's. Draft 0.16: draft 0.15 with section 24, the JavaFX bridge, proposed at the request of the JCommander architecture: the owner decided that the bridge lives in this repository, as a module of its own (Q-P63, E-P69), and accepted the recommendations of Q-P64 to Q-P66 and ADR-P14 the same day (E-P72); not implemented; no rule of sections 4 to 17 changed, the core is unchanged. Draft 0.15: draft 0.14 with phase 6 independently reviewed (Claude Fable, effort max, a nested session, at the owner's request, E-P65): no blocker, 4 major, 9 minor and 7 informational findings, each resolved or documented (`docs/phase6/report.md`, section 15; E-P66 to E-P68). The selector rejects what Reflection does not describe and computes the value type the engine reaches (Q-P61); the capture protocol has one expansion order (Q-P62); both decided under the delegation. The owner decided that the paths ship with 1.0 (Q-P60, which revises Q-P53) and that Property moves to Scala EE Reflection 1.0, with one local snapshot for validation (Q-P59). Verified again on Reflection 1.0, on Scala 3.9.0 and 3.10.1, on all five targets (E-P67); B-P14 and B-P15 measured again (E-P68). Q-P54 open. Draft 0.14: draft 0.13 with phase 6 done under the owner's delegation (E-P60 to E-P64, `docs/phase6/report.md`): the path artifact, the resolution of paths and the capture protocol implemented and verified on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image, on Node.js and on Scala Native; the pilots (a policy, a JPQL adapter, an ORM over `Ref` wrappers) needed no change to Property; B-P14 and B-P15 met and decided as proposed (Q-P58); A-P10 to A-P12 verified, A-P13 left to the owner; Java bean getters in selectors named as Reflection names them; the core unchanged. Not yet independently reviewed; Q-P54 open. Draft 0.13: draft 0.12 with section 23 independently reviewed (Claude Fable, effort max, E-P56) and revised: its 22 findings resolved, paths placed in an artifact of their own that needs Reflection's api only (Q-P56) and given a Scala Native row (Q-P57), both decided by the owner (E-P57); Q-P50 to Q-P53 and ADR-P13 decided as recommended under the owner's delegation (E-P56); Q-P54, the requests to the siblings, open. Phase 6 implements section 23 (`docs/phase6/report.md`). Draft 0.12: draft 0.11 with the findings of the independent review of phase 5 resolved (E-P55): B-P12 keeps the allowance that phase 1 proposed and the native image's measurement is information, not budget evidence (Q-P55, 17.3); the API check keeps the internal members that the inline `Property.batch` compiles into its callers checked and compares with a release on the Scala version it is built with (3.4); the CI workflow's checkout of Reflection and its Windows LLVM are fixed. Draft 0.11: draft 0.10 with section 23, the proposal of a unified property metamodel (canonical property paths over the engine's logical properties, typed selectors, a capture protocol for consumer DSLs), at the owner's request of 2026-12-04; not decided (Q-P50 to Q-P54, ADR-P13 *Proposed*) and not implemented (E-P51 to E-P54). Draft 0.10: the owner accepted Q-P1 to Q-P35 and ADR-P01 to ADR-P12 in draft 0.4 (E-P13) and resolved Q-P36 to Q-P38 on 2026-12-03 (E-P21, E-P22). Phase 1, the scalar core, is implemented, reviewed and verified on Windows (E-P24, `docs/phase1/report.md`). Phase 2, the collection properties, is implemented, independently reviewed and verified on Windows under the owner's delegation (E-P25; E-P26 to E-P32, `docs/phase2/report.md`). Phase 3, the resolution engine, is implemented and verified on the JVM, in a native image and on Node.js under the same delegation (E-P33 to E-P37, `docs/phase3/report.md`). Phase 4, the consumer pilots (JSON, forms, ORM, Saga), ran under the same delegation and changed one rule: `setAll` reports a minimal diff (Q-P41; E-P38 to E-P41, `docs/phase4/report.md`). Phases 3 and 4 were independently reviewed; every finding is resolved (E-P44, E-P46). Phase 5, 1.0, is done under the same delegation up to the owner's part (E-P42 to E-P50, `docs/phase5/report.md`): the budgets of 17.3 met and decided as written, B-P12 with phase 1's allowance (Q-P49, Q-P55), the API check with MiMa and TASTy-MiMa (Q-P48), the CI workflow and the user guide (`docs/guide.md`). Phase 5 was independently reviewed; its eleven findings are resolved (E-P55). The repository, the first CI run and publishing are the owner's. |
| Project | Scala EE Property: observable, mutable and bindable state for the Scala EE family; directory and build name `scala-ee-property`, root package `com.anjunar.scalaee.property` (decided, Q-P1) |
| Date | 2026-12-08 |
| Responds to | *Scala EE – Native Scala Property Framework* (the brief), sections 1 to 15 |
| Builds on | Scala EE Reflection, draft 0.9 revision 7, and revision 9 for its Scala.js support (E-P14) (cited as "Refl."); since draft 0.15 its version 1.0 (revision 15 of its document, Q-P59); Scala EE CDI, draft 0.3 (cited as "CDI") |
| Scope | Architecture and specification of the core, of the property resolution engine, of the JavaFX bridge (section 24), and of the contracts the JSON mapper, the ORM, validation, UI binding and the Saga Engine build on; the experiments that ground them |
| Not in scope | The JSON mapper, the ORM, validation, UI binding other than the JavaFX bridge, and the Property Policy themselves; their policies are named only where they meet the core or the engine (section 23 for paths) |

## How to read this document

Every non-trivial statement carries one of these markers, as in the Reflection and CDI documents. Section 19 collects them in registers.

| Marker | Meaning |
|---|---|
| **[V]** | Verified. Evidence in Appendix A: `E-Pn (exp)` is an experiment run for this document on 2026-12-03 (spikes in `spikes/`, output in `docs/evidence/`), `(src)` a reading of source code, `(doc)` a reading of a document, `(rec)` a recorded decision of the owner. |
| **[R]** | Confirmed requirement: stated by the brief (cited by its section, "brief 5") or decided by the owner (E-P11). |
| **[P]** | Proposal of this document, not yet decided. It becomes **[D]** once the owner decides it; until then it is a working assumption on which later sections build. The larger proposals have a decision record (ADR-P*nn*, 18.1). Since draft 0.10 one kind remained: the recommended defaults of a consumer's policy, which that consumer decides (13.4). The budgets of 17.3, the other kind until then, were decided after the phase 5 measurement (Q-P49). Draft 0.11 added section 23 as a proposal, with its questions Q-P50 to Q-P54 and ADR-P13; it is decided (except Q-P54) and implemented since draft 0.14. |
| **[D]** | Decided by the owner. E-P13 records the acceptance of Q-P1 to Q-P35 and ADR-P01 to ADR-P12. E-P21 and E-P22 record the acceptance of Q-P36 to Q-P38. From Q-P39 on, questions are decided as recommended under the owner's delegation of 2026-12-03 (E-P25), and the phase reports name them so that the owner can revisit them. A change to a [D] statement needs the owner's decision. |
| **[A]** | Assumption: designed for, not yet verified; each one names the phase that verifies it (19.3). |
| **[Q-Pn]** | Question for the owner, with a recommendation, and once decided with the decision and its date (19.4). |
| **[E]** | Experimental: may ship behind an explicit opt-in, may be removed. |
| **[U]** | Explicitly unsupported; the API or the resolution engine reports it where it can, and the documentation says so where it cannot. |

Identifiers carry the letter P for this project: ADR-P*nn*, Q-P*n*, A-P*n*, R-P*n* (risks), E-P*n* (evidence), RR-P*n* (requirements on Reflection), B-P*n* (budgets), L-P*n* (leak rules). The artifacts are `scala-ee-property`, `scala-ee-property-path` and `scala-ee-property-resolution`, organisation `com.anjunar`; `scala-ee-property-javafx` is decided and not yet built (section 24).

**Names used throughout.** *Property* without qualification is this framework's value holder, `com.anjunar.scalaee.property.Property[T]`. Reflection's member descriptor of the same simple name, `com.anjunar.scalaee.reflection.Property[T, V]`, is called the *member* (written `MemberProperty` in code, as a renaming import; 12.6, Q-P2). An *observable* is anything a listener or a derived value can depend on: the eight property types and the derived values. A *source* is a property that holds its own state (a `Property` that is not bound, and the list, set and map properties); a *derived value* is a computed value, a `map`, or a bound `Property`. A *logical property* is the domain attribute a consumer sees, `name: String`, as opposed to the member that holds it, `val name: Property[String]`. A *drain* is one run of the delivery loop (5.6); a *delivery* calls the listeners of one observable once.

## Contents

1. [Executive summary](#1-executive-summary)
2. [Analysis of the existing codebase](#2-analysis-of-the-existing-codebase)
3. [Module structure and dependency graph](#3-module-structure-and-dependency-graph)
4. [Public API](#4-public-api)
5. [Internal architecture](#5-internal-architecture)
6. [Scalar property semantics](#6-scalar-property-semantics)
7. [Collection property semantics](#7-collection-property-semantics)
8. [Event model](#8-event-model)
9. [Binding model](#9-binding-model)
10. [Listener lifecycle](#10-listener-lifecycle)
11. [Batch update semantics](#11-batch-update-semantics)
12. [Reflection integration](#12-reflection-integration)
13. [JSON Mapper integration](#13-json-mapper-integration)
14. [ORM integration](#14-orm-integration)
15. [Platform compatibility](#15-platform-compatibility)
16. [Concurrency model](#16-concurrency-model)
17. [Performance and memory budgets](#17-performance-and-memory-budgets)
18. [Architectural alternatives and trade-offs](#18-architectural-alternatives-and-trade-offs)
19. [Risks and unresolved design decisions](#19-risks-and-unresolved-design-decisions)
20. [Incremental implementation roadmap](#20-incremental-implementation-roadmap)
21. [Acceptance criteria](#21-acceptance-criteria)
22. [Cross-platform test strategy](#22-cross-platform-test-strategy)
23. [Unified property metamodel](#23-unified-property-metamodel) (draft 0.11; decided and implemented, phase 6)
24. [JavaFX bridge](#24-javafx-bridge) (draft 0.16, decided; phase 7a implemented in draft 0.17)

Appendices: [A — Evidence](#appendix-a--evidence), [B — Sources](#appendix-b--sources), [C — Change log](#appendix-c--change-log)

---

## 1. Executive summary

Scala EE Property is the observable-state foundation of the family. It gives domain classes, application state and game state eight value holders, `ReadOnlyProperty[T]`, `Property[T]` and the read-only and writable list, set and map properties, whose every change can be observed, derived from and bound to. It depends on the Scala standard library only and runs unchanged on the JVM, in a GraalVM native image and on Scala.js **[R]** (brief 3). It knows nothing of Reflection, CDI, JSON or persistence; a separate, small *resolution engine* connects it to Reflection, and the consumers (JSON mapper, ORM, validation, UI binding) depend on the two, never the reverse **[D]** ADR-P01.

```scala
import com.anjunar.scalaee.property.*

class Person:
  val name      = Property("")
  val age       = Property(0)
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[Role]()
  val label     = computed { s"${name()} (${age()})" }   // tracked reads: name(), age()

val p = Person()
val s = p.label.onChange((before, after) => println(s"$before -> $after"))
Property.batch {
  p.name.set("John")
  p.age.set(42)
}                                                        // prints once: " (0) -> John (42)"
s.close()
```

**The design in ten points.**

1. **A closed set of types with explicit semantics.** Read-only traits that only the core can implement, final writable classes; every mutation path is the core's own and notifies **[D]** ADR-P02. The read-only scalar, list and map types are covariant in their value type.
2. **Mutations take effect at once; listeners run afterwards, synchronously, in a fixed order.** A write stores its value immediately. Listeners run when the outermost write, batch or delivery loop ends: sources before derived values, each in the order it first changed, listeners in registration order. Writes made by listeners are queued, not nested. Every listener receives every change made after its registration, in mutation order, and when the loop ends the last event each listener received carries the current state **[D]** ADR-P03.
3. **One default equality that behaves the same on every platform for plain values:** Scala's `==`, with `NaN` equal to `NaN`. The experiment E-P2 showed that `==` on boxed values of an unknown type answers differently for `NaN` on HotSpot and in a native image, and that `equals` and `eq` differ between the JVM and Scala.js **[V]** (E-P2); the rule closes these gaps for values that are not containers of `NaN` **[D]** ADR-P04.
4. **Collections report structure, not values.** List changes are ordered steps (inserted, removed, replaced, moved, permuted) that turn the list as a listener last saw it into the list as it is when the delivery begins; set and map changes are net additions, removals and replacements. Collection properties do not implement Scala's mutable collection traits: their inherited bulk methods produce streams such as three replacements and a removal for one filter, with duplicated elements in between **[V]** (E-P1), and their content equality would make two properties with equal contents equal **[D]** ADR-P07.
5. **Derived values track their dependencies through a context function, not a global.** `computed { a() + b() }` records the reads written as `p()`; a tracked read outside `computed` does not compile, with a message that says so **[V]** (E-P2); `p.get` stays an untracked field read **[D]** ADR-P05.
6. **Derived values are lazy, cut off unchanged intermediate results, and hold no subscriptions while nobody observes them.** Version stamps let a derived value skip its body when no dependency changed; an unobserved derived value is a function of its sources and can be collected. There are no weak references: they are not part of Scala.js's standard library (they link only with an extra library and an ECMAScript 2021 target, **[V]** E-P2), and behaviour that depends on the garbage collector would not be deterministic **[D]** ADR-P06.
7. **Batches group notifications; they are not transactions.** `Property.batch { … }` defers delivery to its end; intermediate states are visible to the code inside, nothing is rolled back, and an exception still delivers what changed before it propagates **[D]** ADR-P08.
8. **Properties are confined to one thread at a time.** No locks and no volatile fields on the read and write paths; the only per-thread state is the propagation context, empty between operations **[D]** ADR-P09.
9. **Reflection already tells a resolution engine everything it needs.** For `val name = Property[String]("")` Reflection reports the member `name`, kind `Val`, not writable, declared type `Property[String]` with its type argument, its annotations, and a getter that returns the very instance; from that the engine derives the logical property `name: String`, writable **[V]** (E-P4) **[D]** ADR-P10. Reflection needs no change; four requests to it are listed in 12.7.
10. **No switch that silences listeners.** The ORM hydrates before it registers its listeners, and filters its own writes with `skipPending()`; the JSON mapper merges inside a batch. Silencing listeners would leave a UI showing stale values **[D]** ADR-P12.

**What the brief's examples become.** `val name = Property[String]("")` works as written. `@reflect class Person` is Reflection's directive and is only needed when a module narrows Reflection's scope to annotated roots (Refl. 9.1; 12.2). `fullName = computed { s"${firstName.get} ${lastName.get}" }` is written with tracked reads, `firstName()` (5.4, ADR-P05). `target.bind(source)` and `a.bindBidirectional(b)` are as in the brief (section 9). `Property.batch { … }` is as in the brief (section 11).

**Owner decisions of 2026-12-03** (E-P11): memory consumption is not a design criterion; the effort of moving `scalajs-ui` onto the new properties is not a constraint; the owner creates the repository and its commits. Section 17 therefore budgets time and allocation per operation, not bytes per property. On the same day the owner accepted every recommendation of the open questions (19.4) and every decision record (18.1) (E-P13): the design of draft 0.3 is decided as proposed, and its proposals are marked **[D]** since draft 0.4.

**Largest risks:** queued delivery changes the meaning of the common "flag around my own write" idiom, which consumers must replace with `skipPending()` (R-P1); Scala.js support of the resolution engine depends on Reflection's Scala.js support, which Reflection, on the owner's decision on Q-P11, builds for its core before its 1.0 (R-P2, E-P14); boxing of primitive values costs an allocation per write that the Saga Engine's per-frame rule forbids (R-P3, Q-P9); the name `Property` is used by Reflection, by the existing JSON mapper and by this framework (R-P4, Q-P2).

**Unified property metamodel (section 23; draft 0.11, revised in 0.13).** The JSON mapper's schemas, the JPA metamodel behind the application's Hibernate DSL, the ORM draft's alias instances and validation's selector macro each describe "a member of a type" anew; the application alone restates its entities in 136 schema classes with 715 member declarations **[V]** (E-P53, E-P59). Section 23 gives them one metamodel: the engine's logical properties as the canonical descriptors and one new value type, the canonical path `PropertyPath[E, V]` (a root type and steps, instance-free), written as a lambda whose parameter has the entity's type, `PropertyPath[User](_.addresses.each.city)`, which a macro turns into a path without ever calling it, and resolved at run time on Reflection's metadata, cached per path. One capture protocol lets consumer DSLs take the requested forms, `policy[User] { u => readable(u.id) }` and `query[User] { u => select(u).where(u.name.like("%test")) }`, without constructing, reading or loading an entity **[V]** (E-P51: the JVM with two Scala versions, Scala.js, Scala Native). Paths live in an artifact of their own, `scala-ee-property-path`, which needs Reflection's api only and works without the core **[V]** (E-P58); the engine resolves them; the core is unchanged. An independent review found 22 findings and no blocker, each resolved (E-P56, `docs/phase6/report.md`). The owner decided the placement and a Scala Native row (Q-P56, Q-P57; E-P57); Q-P50 to Q-P53 are decided under his delegation (E-P56). Phase 6 implemented it, to ship with 1.0 (Q-P60, the owner's revision of Q-P53): every criterion of 23.10 is met on both Scala versions and all five targets; a cached `resolve` takes 9 to 35 ns and allocates nothing, a selector of three steps 15 ns (B-P14, B-P15, decided in Q-P58); 100 queries add 1.1 to 1.5 s to a warm compilation; three pilots, a policy, a JPQL adapter on plain JPA-style entities and an ORM over `Ref` wrappers, needed no change to Property **[V]** (E-P60 to E-P64, `docs/phase6/report.md`). An independent review of phase 6 found 4 major, 9 minor and 7 informational findings and no blocker: the selector accepted shapes the resolver could not resolve, some crashed the compiler, one of the two expansion orders of the capture protocol could not occur and its code did not work, and the 1.1 plan could not be carried out. All are resolved: the selector rejects what the resolver cannot resolve (Q-P61), the protocol supports the one order the API produces (Q-P62), paths ship with 1.0 (Q-P60), and the verification was repeated on Reflection 1.0 (Q-P59) **[V]** (E-P65 to E-P67).

**JavaFX bridge (section 24; draft 0.16, decided; implemented in draft 0.17).** JavaFX's controls accept only JavaFX's observable types. At the request of the JCommander architecture, a file manager on JavaFX whose view models are this framework's properties (E-P71), section 24 specifies `scala-ee-property-javafx`: a JVM module on the core and `javafx-base` only that presents a `ReadOnlyProperty` as an `ObservableValue`, a `Property` as a JavaFX property kept equal in both directions, and a `ReadOnlyListProperty` as an unmodifiable `ObservableList` that receives the core's steps, without echo and with one JavaFX change per delivery; every connection is owned by a context, `FxScope`, that ends it. The owner decided that it lives in this repository (Q-P63, E-P69) and accepted its design as recommended (Q-P64 to Q-P66, ADR-P14; E-P72). Phase 7a implemented it (`docs/phase7/report.md`): JavaFX's list change builder proved wrong for some deliveries, so the bridge computes each list change itself (Q-P68), and a correction made while JavaFX's `bindBidirectional` writes stays on the bridge's side, as in JavaFX alone (Q-P69). The core, the path artifact and the engine are unchanged.

**Next step.** Phase 7b, JCommander's spike on the bridge (24.7), in JCommander's repository; 7a, the bridge, is done (`docs/phase7/report.md`); the owner decided against an independent review of 7a (2026-12-05). Q-P54 is decided (2026-12-08, E-P78): the ORM adopts paths now, validation in 1.1; A-P13 by hand in IntelliJ IDEA. Independently, the owner's part of phase 5 (`docs/phase5/report.md`, section 11): the repository and its remote, the first run of the CI workflow, and publishing 1.0, after which `SCALA_EE_API_BASELINE` puts the API freeze in force. Phase 5 is otherwise done and independently reviewed (E-P55): the budgets decided after measurement (Q-P49, Q-P55; E-P47, E-P48), the API check with MiMa and TASTy-MiMa (Q-P48, E-P43), the CI workflow and the user guide `docs/guide.md`. Phase 4, the consumer pilots, is done: `docs/phase4/report.md` (E-P38 to E-P41). Phase 3, the resolution engine, is done: its verification is in `docs/phase3/report.md` (E-P33 to E-P37); phase 2's review and verification are in `docs/phase2/report.md` (E-P26 to E-P32), the scalar review in `docs/phase1/report.md`, section 11 (E-P24).

---

## 2. Analysis of the existing codebase

### 2.1 Scala EE Reflection

Read: its architecture document, sections 1 to 3, 5 to 9, 13, 15 and 18, and its public API **[V]** (E-P8). What matters here:

| Fact | Consequence for this framework |
|---|---|
| Build-time metadata, generated dispatchers, no `java.lang.reflect` invocation, no class-path scanning; JVM and native image; api and runtime cross-built for Scala.js and Scala Native and link-checked, with Scala.js and Scala Native goals after Reflection 1.0 (Refl. 1, 13.7). Since revision 9, on the owner's decision on Q-P11, the Scala.js core (registry, descriptors, members, annotations, plugin, module list) is supported before 1.0, and Scala Native is linked without a support promise (Refl. N6, 13.7; E-P14) | The core must not depend on Reflection: it must run on Scala.js now **[R]** (brief 3). The resolution engine depends on Reflection and inherits its platform status (15.1). |
| A property is "a named member read without arguments": `val`, `var`, `lazy val`, parameterless `def`, constructor `val`/`var`, Java bean accessors; writable for `var` and getter/setter pairs (Refl. 7.4) | `val name = Property("")` is a read-only *member*. Whether the *logical* property is writable is not Reflection's question (12.4). |
| `Property[T, V].tpe` is the full Scala type as seen from the descriptor, with type arguments; aliases are dealiased; opaque types stay nominal (Refl. 6.3, 6.6, 7.3) | The logical value type is the type argument of the member type; no extra metadata is needed **[V]** (E-P4). |
| Annotations on a `val` sit on its field or getter, with site and provenance; inherited across override chains (Refl. 8.4, 8.7) | `@NotBlank val name = Property("")` is visible to validation through the member **[V]** (E-P4). |
| `typed[W]` checks type equality only; no conformance before phase 4; `typeInfo` and skeletons not built (Refl. 6.5, 7.6, 9.4) | Recognition by the declared type's constructor is exact; base-type queries work only for described classes (12.3). |
| `@reflect` marks framework annotation classes; on any other class it makes the class a root of `reflectionScope := Annotated`, built in phase 3 and awaiting the owner's confirmation (Refl. 8.2, 9.1, Q-38) | The brief's `@reflect class Person` is meaningful only in that scope (12.2). The property core defines no annotation of its own **[D]** ADR-P11. |
| Domain neutrality G9; no generator plug-ins in 1.0 (Refl. 2.1, 5.5) | Property recognition cannot move into Reflection's generator; it belongs to a module above both (ADR-P10). |
| Family conventions: Scala 3.9.0 LTS and 3.10.1 Next, JDK 25, GraalVM 25.3, sbt 2.1 with `projectMatrix`; no `lazy val` in runtime code; identical output lines across platforms as the conformance criterion (Refl. 3.1, 13.1, 14) | Adopted (3.4, 22). |

### 2.2 The existing properties in `scalajs-ui`

`ui.core.state` (629 lines) holds `ReadOnlyProperty`, `WritableProperty`, `Property`, `ListProperty`, `ListDataSource`, `Disposable` and `CompositeDisposable` **[V]** (E-P5). It is used heavily: at least 500 `get`, 350 `set`, 180 `observe`, 116 `observeWithoutInitial`, 135 `map`, 25 `flatMap`, 24 `setAlways`, 24 `setAll` and 7 `subscribeBidirectional` call sites outside the package **[V]** (E-P6). Its semantics, as read:

* `set` compares with `!=` and does nothing for an equal value; `setAlways` notifies regardless. Notification is synchronous and in registration order, over a snapshot of the listener buffer copied per notification.
* `observe` registers the listener and then calls it with the current value; a listener whose first call throws is unregistered. A listener disposed during a notification is not called again in that notification (a guard flag), a fix after a real failure ("Parent is not mounted", commit `65e5fa3`).
* A cycle check, kept in a `DynamicVariable`, throws when a property is set again while its own observers run. Consumers carry hand-written flags around their own writes (`renderingErrors`, `syncingValueAndSelection`, `synchronizingControls`, `syncing`) **[V]** (E-P6). At least one of them, `renderingErrors` in `Control.scala` of the forms, filters the control's *own* writes out of its own listener rather than working around the cycle check **[V]** (independent review, E-P6); the others are to be classified in phase 4 (21).
* `map` and `flatMap` are uncached views: every observer subscribes the source again, `get` recomputes, and a mapped value that did not change is reported again. Derivation from several sources is written as nested `flatMap` or as a "revision counter" property set with `setAlways` (ten such properties) **[V]** (E-P6).
* `ListProperty` extends `ReadOnlyProperty[js.Array[V]]`, `mutable.Buffer[V]` and `ListDataSource[V]`; it is Scala.js-only, copies the array for every `get` and once per listener per change, and reports `Reset`, `Add`, `Insert`, `InsertAll`, `RemoveAt`, `RemoveRange`, `UpdateAt`, `Patch`, `Clear` with the removed elements. Moves and permutations have no change type.
* `isDirty`, `setDefault` and `reset` are form and JSON concerns living in the core primitive; `owned` and `registerDisposableOwner` are unused; `notified()` as a manual re-trigger caused a hydration fault **[V]** (E-P6).
* Its JSON module recognises `Property` by the string `"ui.core.state.Property"` and its type argument from the owner's `scala-reflect` macros, writes into the property instances the constructor created, replaces nested models, and refills lists with `setAll`; the forms module pairs control and model properties with `subscribeBidirectional` on `Property[Any]`, without conversion **[V]** (E-P6).

**What to keep, and why.**

| Keep | Why |
|---|---|
| Synchronous delivery on the writer's thread | Deterministic and debuggable; a UI writes into the DOM right away (6.4) |
| Suppression of equal writes | Avoids spurious events and echo loops; the JSON mapper writes unconditionally today (2.3) |
| `observe` with a first call, registered before it, and unregistering a listener whose first call fails | 180 call sites; the failure rule is a tested fix (10.2) |
| A disposed listener is never called again, also within the running delivery | A tested fix of a real failure (10.3) |
| Granular list changes that carry removed elements | UI and ORM need them (7.3) |
| A handle per registration, and a composite of handles | The lifecycle idiom of every module (10.1) |
| The split into read-only and writable types | Encapsulation and the resolution engine's notion of writability (12.4) |

**What changes, and why.** The cycle exception becomes queued delivery with propagation limits (8.5, 8.6); flags around a component's own writes become `skipPending()` (10.4); `map` becomes cached and equality-checked, `flatMap` and the revision-counter idiom become `computed` (9.3); list properties stop extending `mutable.Buffer` and `js.Array` disappears from the API (7.1, E-P1); moves and permutations get their own steps (7.3); `isDirty`, `setDefault`, `reset`, `setAlways`, `notified()` and the owner registration leave the core (6.7). `ListDataSource`, the contract for remote, sparsely loaded lists, is a UI contract and stays in the UI **[D]**. The owner decided that the migration effort in `scalajs-ui` is not a constraint (E-P11); the map below tells a later migration what it touches.

| `scalajs-ui` | This framework |
|---|---|
| `get`, `set` | `get`, `set` |
| `observe(l)` | `observe(l)` |
| `observeWithoutInitial(l)` | `onChange((_, n) => l(n))` |
| `setAlways(v)` | a property created with `Equality.never`, or `computed` for revision counters |
| `map`, `flatMap` | `map`, `computed { outer()() }` |
| `subscribeBidirectional(a, b)` | `b.bindBidirectional(a)` (the receiver adopts the argument's value, Q-P12) |
| `isDirty`, `setDefault`, `reset` | the consumer's own baseline (6.7) |
| `ListProperty.observeChanges` with `Reset`, `Add`, `Insert`, … | `onChange` with `ListStep`s; `setAll` reports steps instead of `Reset` (7.4) |
| `ListProperty.observe` (whole array) | `onChange` plus `snapshot`, or `computed { list().snapshot }` |
| `Disposable`, `Disposable.empty`, `Disposable { … }` | `Subscription`, `Subscription.empty`, `Subscription.onClose { … }` (Q-P22) |
| `CompositeDisposable.add`, `remove` | `Subscriptions.+=`, `-=` |
| flags around own writes | `Subscription.skipPending()` (10.4, Q-P27) |

### 2.3 The JSON mapper

`json-mapper` 1.2.0 (Scala 3.3) binds through the owner's older `scala-universe` (run-time reflection, `java.lang.reflect.Field.setAccessible`) and `scala-reflect` (macros) **[V]** (E-P7). Its properties are members annotated `@JsonbProperty`; a Scala `val` is read-only and a `var` writable; writes go through setters only. Per-property access rules (`VisibilityRule.isVisible`, `isWriteable`) and projections live in companion-object schemas. Deserialisation merges into existing objects in two phases: it validates and records write closures, then runs them only if nothing failed. A missing key leaves the value untouched; an explicit `null` sets `null` (and fails with a `NullPointerException` for collections). Collections and maps are `java.util` types, updated in place by `clear(); addAll(...)`, never matched against existing elements; to-one references with an `id` go through an `EntityLoader`. There is no change tracking, no event and no batch; setters fire also for unchanged values.

Consequences: the future mapper needs (a) a resolution step that treats `Property[T]` as a logical `T` (today a `Property` member would be treated as a bean), (b) writes that keep identity and listeners (the mapper already keeps container instances), (c) few steps for collections instead of clear-and-refill, and (d) one batch around the write phase. Its two-phase write matches the batch semantics of section 11. Its `schema.property.Property[T, V]`, `ListProperty` and `SetProperty` are a third use of these names (R-P4).

### 2.4 Scala EE CDI

The CDI draft (0.3) never mentions observable state, listeners or bindings; it takes the words *event*, *observer*, `@Observes`, `fire` and *binding* (interceptor binding) **[V]** (E-P9). This framework therefore speaks of *listeners*, *changes* and *subscriptions*, never of observers or events in CDI's sense, and calls `bind` only what binds property values. Facts that touch domain objects: beans are described classes; normal-scoped beans are reached through JDK interface proxies over traits, so a `val name: Property[String]` declared in a trait is read through the proxy, while the `Property` it returns is the target's own instance, and a listener registered on it stays with that instance (12.8); application-scoped instances are shared between threads, and CDI states no rule on their own state (16.3); `@PreDestroy` is the natural place to close a bean's subscriptions. CDI uses diagnostic codes `C1xx` to `C3xx` and Reflection `R1xx`; this framework raises no build diagnostics of its own, and the resolution engine's run-time messages use the prefix `[scala-ee-property]` **[D]**.

### 2.5 The Saga Engine

The engine (Scala 3.9, JVM and native image, about 115,000 lines) holds client state in three styles: immutable snapshots from the server (`Scene`, 23 fields), immutable simulation state (`WorldState`, a pure `advance`), and mutable owner classes with `var`s and float arrays (`Prop`, `Body`, `Occupancy`) **[V]** (E-P10). It has no ECS, no event bus and no property type; change detection is value equality plus revision counters and dirty flags; the HUD is pulled per frame and compared by equality. One fixed-step game thread (60 ticks per second) owns the game state, enforced by `Life`; worker threads hand over immutable values through atomics and queues. Its rules exclude reflection, macros, DI frameworks and central registries, and require that per frame "only values are set or looked up through fields: no search by name, no collection, no closure".

Consequences: the Saga Engine's place for properties is the *declaration* class of state (scene, HUD, inventory, quests, preferences), where they would replace revision counters; per-frame bodies and joints stay plain fields **[D]**. That needs thread confinement without locks (section 16), deterministic order without hash-order dependence (7.2, 8.3), subscriptions that are `AutoCloseable` so that `Life` can own them (10.1), no allocation on writes that change nothing (17; a primitive value is boxed by its caller, so a per-frame path compares first, 17.5), and a batch without a closure allocation (`inline`, 4.2). Properties inside the case classes that are compared or encoded by value (`Hud`, `Scene`) would break their equality; such values are held whole, as `Property[Scene]` **[D]**.

### 2.6 What the brief assumes, challenged

| Assumption | Assessment | Consequence |
|---|---|---|
| A `val` holding `Property[T]` "must not automatically be interpreted as a read-only logical property" (brief 9) | Agreed, and sharpened: writability has a static part, the declared type (`Property` versus `ReadOnlyProperty`), and a dynamic part, whether the instance is bound. The member's own writability (`val` or `var`) is about replacing the instance, which a consumer should not do. | 12.4 |
| Change listeners and invalidation listeners (brief 5) | Both are justified: invalidation for lazy derived values, frame-scheduled rendering and dependency tracking; change listeners for old and new values. | 8.1, Q-P23 |
| Collection properties may implement Scala's mutable collection interfaces (brief 6) | Rejected after E-P1: inherited bulk methods give meaningless event streams and transient invalid states, and `Seq`'s content equality conflicts with property identity. | 7.1, ADR-P07 |
| `computed { firstName.get … }` with automatic dependency tracking (brief 7) | Automatic tracking needs a hidden per-thread "current evaluation" and turns every `get` into a context lookup. A context function gives the same convenience with tracked reads made explicit and checked by the compiler. | 5.4, ADR-P05 |
| Notification suppression during ORM hydration (brief 11) | Not needed: a fresh entity has no listeners, and suppression on a live object would hide changes from the UI. A listener-local `skipPending()` covers the ORM's own writes. | 14.2, ADR-P12 |
| Memory budgets per property (brief 12) | The owner decided that memory consumption is not a criterion (E-P11). Allocation per operation still matters for latency and garbage collection, especially in the Saga Engine. | 17 |
| `@reflect` on domain classes (brief 4 example) | Reflection's directive, needed only for `reflectionScope := Annotated`. | 12.2, Q-P19 |

---

## 3. Module structure and dependency graph

### 3.1 Modules

| Module | Platforms | Depends on | Contains | Must not contain |
|---|---|---|---|---|
| `scala-ee-property` (the core) | JVM, native image, Scala.js; Scala Native linked as a check (Q-P14) | Scala library only | The eight property types, `Observable`, `Subscription`, `Subscriptions`, `Equality`, `Tracking`, `computed`, change types, bindings, batches, the propagation engine | Any I/O, `java.lang.reflect`, `java.lang.ref`, `synchronized`, volatile fields or atomics on the read and write paths, global registries, annotations, Reflection or any other Scala EE module |
| `scala-ee-property-path` | JVM, native image and Scala.js; Scala Native linked and run (Q-P57) | `scala-ee-reflection-api` | Canonical paths (`PropertyPath`, `PathStep`), the selector macro and the markers, the capture protocol for consumer DSLs (`PathCapture`, `PathScope`, `Captured`) (section 23, Q-P56) | The core's types (it names the holders by their class names only, 23.2), resolution, consumer policy |
| `scala-ee-property-resolution` | JVM, native image and Scala.js (Q-P11; on Scala.js against Reflection's published snapshot since phase 3, E-P33, E-P37); Scala Native linked and run (Q-P57) | the core; `scala-ee-reflection-api`; `scala-ee-property-path` | `PropertyResolver`, `PropertyModel`, the logical property kinds of 12.4, the recognition table of the core's types; the resolution of canonical paths, `resolve(path)`, `ResolvedPath`, `ResolvedStep` (section 23) | Consumer policy: names, inclusion, null handling, reconciliation keys, access rules, persistence, SQL or JSON concepts |
| `scala-ee-property-javafx` (section 24; phase 7a) | JVM and native image | the core; `javafx-base` as `Provided` | `FxScope`, adapters to JavaFX's `ObservableValue`, `Property` and `ObservableList` | Reflection, the path artifact, the engine, any UI library, JavaFX modules other than `javafx-base`, weak listeners, the core's internal package |
| `scala-ee-property-tests` | all of the above | core, path, resolution, fixtures | Conformance suite (22), property-based tests, golden event logs | n/a |
| `scala-ee-property-benchmarks` | JVM (JMH); native image and Node.js through a plain harness | core | The benchmarks of 17.4 | n/a |

**[D]** ADR-P01. The core is one artifact. Splitting the collection properties or the bindings into their own artifacts would save nothing the owner cares about (E-P11) and would make `computed` depend on modules it must track. A test kit for consumers (an event recorder, a confinement check, a lint, Q-P15) is left until a consumer asks for it **[D]**.

### 3.2 Dependency directions

```text
                         scala-library
                    ▲                     ▲
                    │                     │
   scala-ee-property (core) ◀──┐    scala-ee-reflection-api ◀── (runtime bound by Reflection's plugin)
        ▲      ▲      ▲        │       ▲           ▲
        │      │      │        │       │    scala-ee-property-path (paths, section 23)
        │      │      │        │       │           ▲
        │      │      │        └── scala-ee-property-resolution
        │      │      │                ▲         ▲        ▲        ▲
        │      │      │                │         │        │        │
   Saga Engine │   UI binding ─────────┘   JSON mapper  ORM   validation
               │   (scalajs-ui)
        application and domain code
```

Rules **[D]**:

* The core depends on nothing of the family. A domain class that only holds properties needs only the core; the Saga Engine, whose rules exclude reflection (2.5), uses the core alone.
* The resolution engine is the only module that knows both the core and Reflection. The path artifact knows Reflection's api and names the core's holder types by their class names only, never as types, so that a consumer of plain classes can use paths without the core (Q-P56, 23.2). Reflection never learns of properties: G9 (domain neutrality) and the absence of generator plug-ins (Refl. 5.5) make that a requirement, not a choice.
* Consumers depend on the core and, if they work on described classes, on the resolution engine. Nothing in the core or the resolution engine depends on a consumer; consumer policies are the consumers' (12.1).
* CDI and this framework do not depend on each other in either direction (2.4). A CDI bean may hold properties; CDI needs nothing from them.
* The JavaFX bridge (section 24) depends on the core and on `javafx-base`; only applications depend on it. It is not drawn above: it is JVM-only and outside 1.0 (Q-P66) **[D]** (Q-P64); phase 7a built it.

There is no cycle: the graph is a strict layering, checked by the build (each module's dependencies are declared, and the core's forbidden-API scan of 22.4 also forbids the packages `com.anjunar.scalaee.reflection` and `com.anjunar.scalaee.cdi`).

### 3.3 Packages

```text
com.anjunar.scalaee.property              Observable, ReadOnlyProperty, Property, the list, set and map properties,
                                          their change types, Subscription, Subscriptions, Equality, Tracking,
                                          computed, PropertyException and its subclasses
com.anjunar.scalaee.property.internal     propagation context, nodes, listener records, change logs, diff (not API)
com.anjunar.scalaee.property.path         PropertyPath, PathStep, the path markers each, eachKey, eachValue,
                                          PathCapture, PathScope, Captured (artifact scala-ee-property-path, section 23)
com.anjunar.scalaee.property.resolution   PropertyResolver, PropertyModel, LogicalProperty and its kinds,
                                          ResolvedPath, ResolvedStep, PathResolutionException
com.anjunar.scalaee.property.javafx       FxScope and the adapters to JavaFX's types (artifact scala-ee-property-javafx,
                                          section 24; phase 7a). Its name hides JavaFX's root package `javafx`
                                          after `import com.anjunar.scalaee.property.*` (24.2, Q-P67)
```

The package is that of the family scheme (Refl. 5.3, decision on Q-1 there). Everything public of the core sits in one package so that `import com.anjunar.scalaee.property.*` is the only import a domain class needs **[D]**; code that names paths also imports `com.anjunar.scalaee.property.path.*`.

### 3.4 Build

sbt 2.1, Scala 3.9.0 LTS for the published artifacts and 3.10.1 Next as a second CI axis, JDK 25, `projectMatrix` rows for the JVM and Scala.js (and Scala Native, Q-P14), as Reflection's api and runtime are built **[D]** (Refl. 3.1, 13.7). Artifacts built with 3.9 cannot be consumed by Scala 3.3 projects (Refl. 3.1); `json-mapper` 1.2.0 is on 3.3, so its successor moves to 3.9 like every family member (Q-P21). Like Reflection's runtime, the core uses no `lazy val`; unlike Reflection's generated code it may use lambdas and string interpolation (Refl. 13.1, rules 2 and 8) **[D]**. From 1.0 on the published modules follow early semantic versioning (`versionScheme := early-semver`): no binary or TASTy break of the public API within a major version. The root task `apiCheck` checks it with MiMa on the class files and TASTy-MiMa on the TASTy against the last release (`SCALA_EE_API_BASELINE`); TASTy-MiMa has no sbt 2 plug-in, so a small program runs both tools (`api-check/tool`). What is not API is three rules in `api-check/exclusions.txt`: the core's internal package, and `private[property]` and `private[resolution]` members **[D]** (Q-P48; E-P42, E-P43). A fourth rule (`api`) keeps checked what a public `inline` member compiles into its callers: `Property.batch` expands to calls of `internal.Context.current`, `enterBatch`, `exitBatch` and `failedInBatch`, so these are binary API of every compiled caller although their package is not; a changed signature fails the check (phase 5 review, F1; E-P55). The release is built with 3.9.0 and compared on that axis only: classes compiled by 3.10 carry different Java generic signatures, which MiMa reports without any change to the source, so the 3.10.1 axis runs the self-test and the comparison with itself (F4; E-P55). The path artifact needs no rule: what its macros expand to is public and checked (23.4) **[D]**. `SCALA_EE_API_BASELINE` and `SCALA_EE_SCALA_VERSION` are read when sbt starts; a running thin-client server keeps the values it started with (`sbt --client shutdown` first; F11).

---

## 4. Public API

The complete public surface of the core. The signatures are decided **[D]** (E-P13); their semantics are defined in sections 6 to 11, to which the comments point. Every signature of this section and the examples of 4.6 compile with Scala 3.9.0 on the JVM and on Scala.js, with `???` bodies **[V]** (E-P12).

### 4.1 Common types

```scala
package com.anjunar.scalaee.property

/** Anything a listener or a derived value can depend on (8.1). Instances are created by the core only (ADR-P02). */
trait Observable:
  /** Called at a delivery when this observable may have changed since the listener's last call (8.2). */
  def onInvalidate(listener: () => Unit): Subscription

/** A registration. Closing it twice is harmless; a closed listener is never called again (8.8). */
trait Subscription extends AutoCloseable:
  def close(): Unit
  def isClosed: Boolean
  /** Forget the changes pending for this listener: its next event starts from the current state (10.4). */
  def skipPending(): Unit

object Subscription:
  val empty: Subscription
  def onClose(action: => Unit): Subscription            // runs `action` on the first close

/** A group of subscriptions closed together, for example by a component or a bean's @PreDestroy (10.1). */
final class Subscriptions extends Subscription:
  def +=(subscription: Subscription): this.type   // closes it at once if the group is closed
  def -=(subscription: Subscription): this.type   // removes it without closing it
  def close(): Unit                              // closes all, in reverse order of addition; rethrows the first failure
  def isClosed: Boolean
  def skipPending(): Unit                        // on every member

/** How a property decides that a write is not a change (6.2). */
trait Equality[-T]:
  def equal(a: T, b: T): Boolean

object Equality:
  /** Scala's `==`, with NaN equal to NaN (Float and Double). The default everywhere. */
  val natural: Equality[Any]
  /** Reference identity: for mutable values, and for large immutable values compared by identity. */
  val reference: Equality[AnyRef]
  /** Every effective write is a change, also of an equal value; writes still coalesce within a delivery (6.3). */
  val never: Equality[Any]

/** Evidence of a tracked evaluation (5.4). Only `computed` creates one; it is closed when the evaluation ends. */
@implicitNotFound("A tracked read `p()` is only possible inside `computed { ... }`; use `p.get` for an untracked read.")
sealed trait Tracking

/** A derived, read-only value (9.3). Lazy; cached; cut off when its dependencies did not change. */
def computed[T](body: Tracking ?=> T): ReadOnlyProperty[T]
def computedWith[T](equality: Equality[T])(body: Tracking ?=> T): ReadOnlyProperty[T]  // a name of its own: an
                                                                                       // overload would compete for
                                                                                       // the block argument

class PropertyException(message: String) extends IllegalStateException(message)
final class BoundPropertyException(message: String) extends PropertyException(message)      // 9.1
final class CycleException(message: String) extends PropertyException(message)              // 9.5
final class PropagationLimitException(message: String) extends PropertyException(message)   // 8.6
```

### 4.2 Scalar properties

```scala
trait ReadOnlyProperty[+T] extends Observable:
  def get: T                                               // untracked; a field read for a source (6.1)
  def apply()(using Tracking): T                           // tracked read inside computed (5.4)
  def onChange(listener: (T, T) => Unit): Subscription     // (old, new) (8.2)
  def observe(listener: T => Unit): Subscription           // calls at once with get, then with every new value (10.2)
  def map[U](f: T => U): ReadOnlyProperty[U]               // computed { f(this()) } (9.3)

final class Property[T] private (/* internal */) extends ReadOnlyProperty[T]:
  def set(value: T): Unit                                  // 6.3; BoundPropertyException if bound
  def modify(f: T => T): Unit                              // set(f(get)); not `update`, which `p() = v` would invoke
  def bind(source: ReadOnlyProperty[T]): Subscription      // 9.1; closing the subscription unbinds
  def unbind(): Unit
  def isBound: Boolean
  def bindBidirectional(other: Property[T]): Subscription  // 9.2; this property adopts other's value first
  def bindBidirectional[U](other: Property[U], to: T => U, from: U => T): Subscription
  def containment(hook: Containment[T]): Unit              // 1.1: left(old), entered(new) on each effective write (7.10)

/** 1.1: called inside every operation of a holder that changes its content (7.10). */
trait Containment[-A]:
  def left(element: A): Unit
  def entered(element: A): Unit

object Property:
  def apply[T](initial: T): Property[T]
  def apply[T](initial: T, equality: Equality[T]): Property[T]
  /** Defers delivery to the end of the outermost batch (section 11). Not a transaction. Inline: no closure. */
  inline def batch[A](inline body: A): A
  def inPropagation: Boolean                               // inside a batch, a delivery or a derived value (7.9, 16.3)
```

### 4.3 Collection properties

```scala
trait ReadOnlyListProperty[+T] extends Observable:
  def size: Int
  def isEmpty: Boolean
  def apply(index: Int): T
  def apply()(using Tracking): ReadOnlyListProperty[T]     // tracked read: registers the dependency, returns this
  def iterator: Iterator[T]                                // fails fast if the list changes during iteration (7.2)
  def indexOf[B >: T](element: B): Int
  def contains[B >: T](element: B): Boolean
  def snapshot: Vector[T]                                  // immutable copy, O(n)
  def asSeq: collection.IndexedSeq[T]                      // live read-only adapter for Scala APIs (7.1)
  def onChange(listener: ListChange[T] => Unit): Subscription
  def isLoaded: Boolean                                    // false while not loaded; does not load (7.9)
  def load(): Unit                                         // loads now if not loaded (7.9)

final class ListProperty[T] private () extends ReadOnlyListProperty[T]:
  def add(element: T): Unit
  def addAll(elements: IterableOnce[T]): Unit              // arguments are copied first: addAll(list.asSeq) is defined
  def insert(index: Int, element: T): Unit
  def insertAll(index: Int, elements: IterableOnce[T]): Unit
  def update(index: Int, element: T): Unit                 // list(i) = x; an equal element is no change (7.3)
  def removeAt(index: Int): T
  def removeRange(from: Int, until: Int): Unit
  def remove(element: T): Boolean                          // first occurrence, by the list's equality
  def removeIf(p: T => Boolean): Int
  def move(from: Int, to: Int): Unit
  def sortInPlace()(using Ordering[T]): Unit               // stable; sortInPlace()(using Ordering.by(f)) for keys
  def setAll(elements: IterableOnce[T]): Unit              // few steps for the common cases (7.4)
  def clear(): Unit
  def unload(loader: () => Unit): Unit                     // an empty list becomes not loaded (7.9)
  def containment(hook: Containment[T]): Unit              // 1.1: one hook, called inside each operation (7.10)
  def fill(elements: IterableOnce[T]): Unit                // the loader's: an ordinary write into the empty list (7.9)

object ListProperty:
  def apply[T](elements: T*): ListProperty[T]
  def from[T](elements: IterableOnce[T], equality: Equality[T] = Equality.natural): ListProperty[T]

trait ReadOnlySetProperty[T] extends Observable:            // invariant, as Scala's Set (4.5)
  def size: Int
  def isEmpty: Boolean
  def contains(element: T): Boolean
  def apply()(using Tracking): ReadOnlySetProperty[T]
  def iterator: Iterator[T]                                // insertion order (7.2)
  def snapshot: Vector[T]                                  // immutable, insertion order
  def toSet: Set[T]                                        // immutable, unordered
  def asSet: collection.Set[T]                             // live read-only adapter
  def onChange(listener: SetChange[T] => Unit): Subscription
  def isLoaded: Boolean                                    // 7.9
  def load(): Unit

final class SetProperty[T] private () extends ReadOnlySetProperty[T]:
  def add(element: T): Boolean
  def addAll(elements: IterableOnce[T]): Unit
  def remove(element: T): Boolean
  def removeAll(elements: IterableOnce[T]): Unit
  def removeIf(p: T => Boolean): Int
  def setAll(elements: IterableOnce[T]): Unit
  def clear(): Unit
  def unload(loader: () => Unit): Unit                     // 7.9
  def fill(elements: IterableOnce[T]): Unit                // the first of equal elements
  def containment(hook: Containment[T]): Unit              // 1.1 (7.10)

object SetProperty:
  def apply[T](elements: T*): SetProperty[T]
  def from[T](elements: IterableOnce[T]): SetProperty[T]

trait ReadOnlyMapProperty[K, +V] extends Observable:
  def size: Int
  def isEmpty: Boolean
  def get(key: K): Option[V]
  def apply(key: K): V                                     // NoSuchElementException if absent
  def contains(key: K): Boolean
  def apply()(using Tracking): ReadOnlyMapProperty[K, V]
  def iterator: Iterator[(K, V)]                           // insertion order of keys (7.2)
  def snapshot: collection.immutable.VectorMap[K, V]       // keeps insertion order
  def asMap: collection.Map[K, V]                          // live read-only adapter
  def onChange(listener: MapChange[K, V] => Unit): Subscription
  def isLoaded: Boolean                                    // 7.9
  def load(): Unit

final class MapProperty[K, V] private () extends ReadOnlyMapProperty[K, V]:
  def put(key: K, value: V): Option[V]
  def update(key: K, value: V): Unit
  def putAll(entries: IterableOnce[(K, V)]): Unit
  def remove(key: K): Option[V]
  def removeIf(p: (K, V) => Boolean): Int
  def setAll(entries: IterableOnce[(K, V)]): Unit
  def clear(): Unit
  def unload(loader: () => Unit): Unit                     // 7.9
  def fill(entries: IterableOnce[(K, V)]): Unit            // the last value of a key given twice

object MapProperty:
  def apply[K, V](entries: (K, V)*): MapProperty[K, V]
  def from[K, V](entries: IterableOnce[(K, V)], valueEquality: Equality[V] = Equality.natural): MapProperty[K, V]
```

### 4.4 Change types

```scala
/** Ordered steps from the list as this listener last saw it to the list as it was when this delivery began (7.3). */
final case class ListChange[+T](steps: IndexedSeq[ListStep[T]])(equality: Equality[T]):   // the list's equality
  def netRemoved: IndexedSeq[T]    // elements removed and not re-inserted by this change, by the list's equality
  def netInserted: IndexedSeq[T]   // elements inserted and not removed by this change

enum ListStep[+T]:
  case Inserted(index: Int, elements: IndexedSeq[T])
  case Removed(index: Int, elements: IndexedSeq[T])
  case Replaced(index: Int, oldElements: IndexedSeq[T], newElements: IndexedSeq[T])  // equal lengths
  case Moved(from: Int, to: Int)                                                     // one element (7.3)
  case Permuted(from: Int, permutation: IndexedSeq[Int])                             // element from+i goes to from+permutation(i)

/** Net additions and removals since this listener's last event, each in the order of its first change (7.5). */
final case class SetChange[T](added: IndexedSeq[T], removed: IndexedSeq[T])

/** Net effect per key since this listener's last event, in the order the keys first changed (7.6). */
final case class MapChange[K, +V](steps: IndexedSeq[MapStep[K, V]])

enum MapStep[K, +V]:
  case Added(key: K, value: V)
  case Removed(key: K, oldValue: V)
  case Replaced(key: K, oldValue: V, newValue: V)
```

The change types are case classes: they compare by content and print readably, which the conformance logs need (22.2). A permutation is an `IndexedSeq[Int]`, not an `IArray`, whose equality and `toString` are those of a Java array **[D]**.

### 4.5 Variance, identity, extension methods and naming

* **Variance.** The read-only scalar and list types and the map's value are covariant, so a `ReadOnlyListProperty[Circle]` is a `ReadOnlyListProperty[Shape]` and a read-only exposure needs no copy; listeners take the value type in a covariant position (`(T, T) => Unit`, `ListChange[T] => Unit`), and element queries take a supertype (`indexOf[B >: T]`), as `Seq` does. The read-only set and the map's key are invariant, as in Scala's `Set` and `Map`. The writable types are invariant **[D]**.
* **Identity.** Every property has reference equality and identity hash code: a property is a stateful object, not a value. This is a further reason not to implement `Seq`, `Set` or `Map`, whose equality is by content (7.1) **[D]**.
* **Extension methods** (brief 4) were considered for the tracked read and for conveniences. The core uses members, because its types are closed (ADR-P02): members need no import and appear in completion. Extension methods are the consumers' tool for vocabulary of their own over the core (`input.value <-> person.name` in a UI DSL, `entity.isDirty` in an ORM), which keeps the core's API minimal **[D]**.
* **Symbols.** No symbolic aliases (`:=`, `+=`, `-=`) on properties: one name per operation (brief 14). `update` gives `list(i) = x` and `map(k) = v` through Scala's own desugaring; for that reason the scalar's `f`-based update is called `modify`, since `p() = v` would desugar into a call of `update` **[D]**.
* **Initial values.** A scalar property always has a value; there is no "unset" state. `Property[Option[T]]` expresses absence **[D]**.

### 4.6 Examples

```scala
import com.anjunar.scalaee.property.*

final class Order:
  val customer = Property[Option[Customer]](None)
  val lines    = ListProperty[OrderLine]()
  val tags     = SetProperty[String]()
  val notes    = MapProperty[Locale, String]()
  private val _total = Property(BigDecimal(0))
  val total: ReadOnlyProperty[BigDecimal] = _total          // read-only to the outside (12.4)
  val lineCount = computed { lines().size }

// Listening and closing
val subs = Subscriptions()
subs += order.lines.onChange { change =>
  change.steps.foreach {
    case ListStep.Inserted(i, es)     => view.insertRows(i, es)
    case ListStep.Removed(i, es)      => view.removeRows(i, es.size)
    case ListStep.Replaced(i, _, es)  => view.updateRows(i, es)
    case ListStep.Moved(from, to)     => view.moveRow(from, to)
    case ListStep.Permuted(from, p)   => view.reorder(from, p)
  }
}
subs += order.lineCount.observe(n => badge.text = n.toString)
subs.close()

// Deriving and binding
val first = Property("John"); val last = Property("Smith")
val full  = computed { s"${first()} ${last()}" }
val label = Property("")
label.bind(full.map(_.toUpperCase))                         // label follows; label.set now throws
val age     = Property(0)
val ageText = Property("")
ageText.bindBidirectional(age, to = _.toInt, from = _.toString)   // ageText adopts "0"
```

---

## 5. Internal architecture

### 5.1 Nodes

Every observable is backed by exactly one node for its whole life. A `Property` keeps its node when it is bound and unbound; the node switches between a source mode and a bound mode (9.1). `computed` and `map` return derived nodes **[D]**.

```text
Node                     listeners (copy-on-write array of records), dependents (in subscription order),
                         version (monotonic), invalidations (counter of valid→invalid transitions),
                         flags: inQueue, hasRecord
├── SourceNode
│   ├── ScalarSource     value, equality, mode (source or bound: then the bound source and the last good value),
│   │                    bidirectional bindings
│   ├── ListSource       elements (an ArrayBuffer), element equality, step log while it has change listeners
│   ├── SetSource        elements (a LinkedHashMap from each element to its stored instance, Q-P39),
│   │                    operation log while it has change listeners
│   └── MapSource        entries (a LinkedHashMap), value equality, operation log while it has change listeners
└── DerivedNode          body, result (a value or a failure), last good value, dependencies with the versions
                         seen, flags: valid, hot, inProgress
```

* **Listener records** are `(kind, function, closed flag, baseline)` in a copy-on-write array: registering or closing copies the array, a delivery iterates the array it started with, and nothing is copied per notification. The array is `null` while the node has none. **Every record carries its own baseline**, the position from which its next event starts: for a scalar or derived value the version and the value it last saw; for an invalidation listener the version or the invalidation count it last saw; for a collection the position in the log it last saw. Memory per record is not a criterion (E-P11), and per-record baselines make every rule of 8.2 and 8.8 local to the record.
* **Dependents** are the derived nodes that subscribed to this node because they are hot (5.3), kept in the order they subscribed. They are reached by marking (5.5), never by delivery.
* **Version** increases with every effective mutation of a source and with every evaluation of a derived node that produced a result unequal to the previous one. A bound `Property` keeps one version across `bind` and `unbind` (5.8). Derived nodes record the version of each dependency they read; equal versions mean the dependency did not change (5.3).
* **`inQueue`** says that the node is in one of the context's queues; **`hasRecord`** says that some listener has a change it has not received. They are separate so that a node whose delivery was cut off (8.6) keeps its record without being queued.

### 5.2 The propagation context

One per thread, created on first use, and empty whenever no write, batch or drain is running **[D]** ADR-P09:

```text
Context:  batchDepth: Int (explicit batches and the implicit batch of every write that reaches the context)
          delivering: Boolean       evaluationDepth: Int       drainId: Long       repeats in this drain: Int
          recoveryEpoch: Long (advances when a limit or a fatal error leaves pending deliveries)
          sourceQueue, derivedQueue: ArrayDeque[Node]
          failures: collected throwables, without duplicates by identity
```

It is reached through a `java.lang.ThreadLocal`, which links and works on the JVM, in a native image, on Scala.js and on Scala Native **[V]** (E-P2). Only writes to nodes with listeners, dependents or bidirectional bindings, batches, registrations and evaluations of derived bodies touch it; `get` on a source and writes to unobserved properties never do (6.1, 6.3). A node stamps its deliveries with the identity of the context and the drain's id, so that a graph handed from one thread to another never mistakes another thread's drain for its own (16.1) **[D]**. On Scala.js the thread-local is one field; a platform seam may replace it by a plain variable there if a benchmark shows a cost (17.4) **[D]**.

### 5.3 Derived nodes: validation, cut-off, hot and cold

A derived node is **hot** while a user listener observes it directly or through a chain of derived dependents. Otherwise it is **cold** **[D]** ADR-P06. If a cycle has no path to a user listener, the cycle cools when its last observer closes (10.7).

**Validation** brings a derived node up to date. It is what `get` does, what a hot dependent's evaluation does when it reads the node, what every registration on the node does, and what a delivery with change listeners does:

```text
validate(n):
  if n.inProgress → CycleException (9.5)
  if n is hot and n.valid → done
  n.inProgress := true                                     (spans the whole validation, also of dependencies)
  try
    for each recorded dependency d, in the order it was read:
        validate(d)                                        (sources are always valid)
        if d.version ≠ the version n recorded for d → evaluate(n); done
    if n has a result → done (no dependency changed: the body is not run; a hot node becomes valid)
    else evaluate(n)
  finally n.inProgress := false
evaluate(n):
  ctx.evaluationDepth += 1; run the body with a fresh tracker; close the tracker; ctx.evaluationDepth -= 1
  the result is a value or the throwable; record the dependencies read, with their versions
  if the result differs from the previous one (values by n's equality; a failure always differs) → version += 1
  if the result is a value → last good value := it
  hot nodes: subscribe to new dependencies at the read, unsubscribe from those no longer read; valid := true
```

Consequences **[D]**:

* **Cut-off.** A body runs only if a dependency's version changed, and a dependency's version changes only if its value changed: `view = computed { expensive(flag()) }` over `flag = computed { text().isEmpty }` does not re-run `expensive` for a keystroke that leaves `flag` unchanged.
* **Failures are results.** A body that throws stores the throwable as its result; `get` rethrows it until a dependency changes. The *last good value* stays: listeners' events start from values, never from failures (6.6).
* **Cycles.** `inProgress` covers the whole validation, so a cycle is detected on every attempt, not only on the first evaluation; a validation that meets a cycle fails with `CycleException`, which becomes the result.
* **Cold nodes** keep their result and their recorded dependencies, which reference the sources, but no source references them: a forgotten `computed` or `map` cannot leak. A cold `get` validates by walking the recorded dependencies; it runs bodies only where versions changed, but it walks a shared cold dependency once per path that leads to it, which is the cost of having no subscriptions (R-P10; B-P9). A value read often should be observed, which makes it hot.
* **Hot nodes** are subscribed to the dependencies their last evaluation read and are marked invalid by changes upstream (5.5); their `get` costs a flag test while valid.
* **Registration validates.** Every registration on a derived node, of any kind, validates it first, which also makes it hot. A change listener's baseline is the validated value; if the validation fails, the registration of a change listener or `observe` fails with that exception, while an invalidation listener is registered with the failure as the node's result. Because registration validates, an invalidation listener always starts on a valid node and is called at its next invalidation (8.1).
* **Becoming cold.** When the last observer goes, the node unsubscribes from its dependencies and clears `valid`, `inQueue` and `hasRecord`; it may still sit in a queue, and the drain skips it there (5.6).

Teardown removes the affected dependency edges before checking which nodes remain observed. Within one teardown it
reuses reachability results for shared branches. Only edges into already orphaned nodes disappear during this walk,
so paths to a surviving listener remain valid (E-P24).

### 5.4 Tracking

`computed { … }` receives a context function `Tracking ?=> T`. Inside it, `p()` resolves to `ReadOnlyProperty.apply()(using Tracking)`, which tells the tracker that `p` was read and returns `p.get` (after validating `p` if it is derived) **[D]** ADR-P05:

```scala
val fullName = computed { s"${firstName()} ${lastName()}" }      // depends on firstName and lastName
val shown    = computed { if detailed() then fullName() else firstName() }   // dependencies change with `detailed`
def initials(using Tracking): String = firstName().take(1) + lastName().take(1)
val badge    = computed { initials }                              // helpers take `using Tracking`
```

* A read written `p.get` inside `computed` is untracked: the deliberate escape hatch for values that must not trigger re-evaluation. The same holds for every other read method: `computed { lines.size }` compiles and never updates, `computed { lines().size }` is the tracked form (R-P5, Q-P15).
* `p()` outside `computed`, or in a helper without `using Tracking`, does not compile, and the compiler prints the `@implicitNotFound` text **[V]** (E-P2).
* Dependency tracking through a context function compiles and runs identically on the JVM, in a native image, on Scala.js and on Scala Native **[V]** (E-P2). Conditional dependencies (a read that the body skips) were not exercised by the experiment, whose conditional case read both cells; phase 1's conformance scenario `computed-conditional-dependencies` exercises them, hot and cold, with the same log on all five targets **[V]** (A-P9, E-P15).
* The tracker is closed when its evaluation ends. A tracked read through a closed tracker throws `PropertyException`; this catches a tracker that escaped through a lambda, a lazy collection or a stored `summon[Tracking]`. A `given Tracking` made up by user code (`null`) is **[U]**.
* No global or thread-local "current computation" exists for tracking. The tracker travels as a context parameter; the compiler passes it. The context's `evaluationDepth` serves only to reject writes (below).
* The tracker of a hot evaluation compares the reads in order with the previous dependency list and only touches subscriptions where they differ; an evaluation with the same dependencies in the same order allocates nothing for tracking **[V]** (A-P2, E-P18: 0 B for B-P5).
  The tracker indexes nodes when the read order first differs and uses the index to find duplicates and match retained dependencies (E-P24).
* **Writes inside a body are unsupported [U].** A body is a function of its dependencies. A write that reaches the context while `evaluationDepth > 0` (a write to a property with listeners, dependents or bidirectional bindings) throws `PropertyException` before anything is stored; a write to a property without any of these is not detected, and since nothing depends on that property, nothing becomes stale.

### 5.5 A write, step by step

```text
p.set(v)
 1. if p is bound → BoundPropertyException
 2. if p.equality.equal(current, v) → return             (no context access; a throwing Equality propagates, nothing stored)
 3. if p has listeners, dependents, bidirectional bindings or a containment hook (7.10, 1.1):
      ctx = Context.current
      if ctx.evaluationDepth > 0 → PropertyException (a write inside a computed body); nothing stored
      outermost := ctx.batchDepth == 0 and not ctx.delivering
      ctx.batchDepth += 1                                  (the write's implicit batch)
 4. store v; p.version += 1
 5. if p has listeners: hasRecord := true; if not inQueue: inQueue := true; append p to the source queue
 6. mark(p)
 7. for each bidirectional binding of p, in creation order: propagate to the partner (5.7)
 7a. if p has a containment hook: hook.left(old value); hook.entered(v)            (7.10, 1.1)
 8. ctx.batchDepth -= 1; if outermost → drain()

mark(n): for each dependent d of n, in subscription order (depth first):
      if d.valid:
          valid := false; d.invalidations += 1
          stamp d's marking with the current context and recovery epoch
          if d has listeners: hasRecord := true; if not inQueue: inQueue := true; append d to the derived queue
          mark(d)
      else:
          if d.hasRecord and not d.inQueue: inQueue := true; append d to the derived queue
          if d's marking stamp differs from (current context, recovery epoch):
              refresh the stamp; mark(d)     (find retained records beyond already-invalid nodes)
```

Collection operations follow the same path, with step 2 replaced by "the operation changes nothing" (adding an element already in a set, removing an absent key, replacing an element by an equal one) and step 4 also appending the operation's entries to the node's log if the node has change listeners; a containment hook (7.10) is called after step 6 with the elements that left and entered. An operation decides first: all user code it runs (the list's equality, the elements' `==` and `##`, the map's value equality, a predicate, an ordering) runs before anything is stored, and if that code changes the collection the operation throws `ConcurrentModificationException` and stores nothing (7.2). The log entries are built, and room for them is reserved in the log, before the store, so that nothing allocates between a store and its entry and an `OutOfMemoryError` cannot leave a stored change without its entry (8.7). The store, the log and steps 4 to 6 run inside the operation's `try`, as a scalar write's store and marking do, so that every throwable (also a `StackOverflowError` while marking a deep chain) reaches the failure handling of 8.7 and a fatal one resets the context. A node without change listeners keeps no log; one without listeners is never queued; one that only has dependents is marked through, not delivered.

In steady state marking stops at an already-invalid node. After an interrupted drain or a thread handoff, marking revisits an invalid branch once in the new context or recovery epoch. It queues retained records without creating new invalidation transitions.

The implicit batch of step 3 makes a write and everything it causes before the drain (marking, bidirectional propagation, the partners' own writes) one unit: only the outermost write drains, after its partners are written.

### 5.6 The drain

```text
drain():
  delivering := true; drainId += 1; repeats := 0
  loop:
    n := the first node of the source queue, else the first node of the derived queue, else stop
    if not n.inQueue → skip it, uncounted (it became cold, 5.3)
    if n's delivery stamp differs from (this context, this drain):
      stamp := (this context, this drain); n.deliveries := 1; deliver(n)
    else if n.deliveries >= 100 → set n aside: inQueue := false, hasRecord stays (8.6)
    else if repeats >= 100,000 → stop the loop; n and the rest of the queue keep their records (8.6)
    else: n.deliveries += 1; repeats += 1; deliver(n)
  finally (also after a limit or a fatal error):
    on a fatal error, retain the interrupted delivery (8.7)
    every node still in a queue: inQueue := false (hasRecord stays); queues cleared; delivering := false
  throw the collected failures and limits (8.6, 8.7)

deliver(n):
  inQueue := false; hasRecord := false
  if n is derived and has change listeners: validate(n)
      (a failure produced by this validation is collected; change listeners are then skipped and keep their baselines)
  the delivery's end position: n's version (and, for a collection, its current log position) after that validation
  for each listener record of the array as it is now, in registration order, skipping closed ones:
      compute the event from the record's baseline to the end position (8.2); call it if the event is not empty;
      collect a non-fatal failure; baseline := max(baseline, end position) for an empty event or an entered callback
      (an entered callback advances the baseline even when it throws, 8.7); a failure computing the event (a
      collection's fold, when an element's == or ## throws) is collected and moves nothing: the record keeps its
      baseline and n keeps hasRecord
  for a collection: drop the log entries below the smallest baseline of its open change listeners
```

The per-node counter includes the first delivery. The drain's counter increases only when a repeat delivery runs. An attempt to deliver a node already set aside leaves both counters unchanged **[D]** (Q-P36, E-P21).

Every node in a queue belongs to the drain's thread and is reachable from the program anyway; the queues are empty when the drain ends (L-P1). A node set aside or cut off keeps `hasRecord`, and the next write that reaches it, directly or through marking, queues it again (5.5), so its listeners receive the kept changes with that delivery. The same holds for a collection whose fold failed for a listener: that listener receives the whole change from its baseline with the next delivery (G1).

A baseline only moves forward (`max`): a listener that called `skipPending()` (10.4) while the delivery was running has a baseline beyond the delivery's end position and is not called with changes it chose to skip.

### 5.7 Bidirectional bindings

A bidirectional binding is not a listener: it is a hook in the write of each partner (5.5 step 7). When `a` is written, the binding writes the converted value into `b` within the same `set` call, inside the write's implicit batch, with the binding's `updating` flag set, so that `b`'s own hook does not write back into `a` **[D]**:

```text
binding(a, b, to, from).onWrite(of a, value v):
  if updating → return
  updating := true
  try b.set(to(v))        (b's equality suppresses an equal value; b's own bindings run in turn; a ring stops at the
                           binding whose updating flag is set; b's write does not drain, because a's write is outermost)
  catch non-fatal e → collect e; b keeps its value
  finally updating := false
```

Consequences: the two values are equal (up to the conversion) whenever a write returns, also inside a batch and inside a drain; the last write wins in every case; no value is remembered; listeners of `a` and `b` run only after both are written. 9.2 states the semantics.

### 5.8 Binding a `Property`: one node, one version

`target.bind(source)` validates `source`, switches the target's node to bound mode and keeps its identity, its listeners, its dependents and its version. If the bound value differs from the target's value, the version increases, listeners get a record and dependents are marked (5.5).

`unbind()` validates first and takes the current value as the property's own, preserving its version. If validation yields a failure, `unbind()` publishes the last good value at a new version, marks dependents and queues delivery like a source write (Q-P38, E-P22). The new version lets dependents discard a cached failure. An undelivered record keeps its queue position. Change listeners receive values from their own baselines, subject to the usual equality rule **[D]** (8.2).

### 5.9 Other internal components

* **Logs and nets.** The list log is the step sequence of 7.3. The set and map logs record effective operations (`add x`, `remove x`, `put k o→v`, `remove k o`) in order; a delivery folds the log from each listener's baseline into the net change of 7.5 and 7.6. Consecutive change listeners (in registration order) with the same baseline share one folded change; a listener with another baseline between them makes the next one fold again, which costs time, not correctness. Logs exist only while the node has change listeners; an invalidation listener needs none, and when the last change listener closes the log is dropped (its position is kept, so that baselines stay comparable). After every delivery the entries below the smallest baseline of the open change listeners are dropped.
* **Diff.** `setAll` on a list trims the common prefix and suffix and reports a minimal diff of the middle within 64 edits, hunk by hunk as `Replaced`, or `Removed` and `Inserted`; beyond the limit the middle is one hunk (7.4, Q-P41). Moves in `setAll` and the compaction of a batch's steps are not in 1.0 (Q-P10).
* **Arguments are copied first.** Every bulk operation (`addAll`, `insertAll`, `setAll`, `putAll`, `removeAll`) materialises its argument before it changes the collection, so passing the collection's own adapter is defined.
* **Messages.** Exceptions name the observable by its `toString`: the kind and the stored value of a source (`Property(John)`, `ListProperty(size 3)`), the last good value of a derived node, or `computed (not evaluated)`; `toString` never evaluates. Names for diagnostics are Q-P30.

---

## 6. Scalar property semantics

### 6.1 Reading

* `get` on a source returns the stored value: one field read, no allocation, no access to the propagation context **[D]**. On a derived value (a bound property, a computed value, a `map`) it validates the node (5.3) and returns its cache, or rethrows its cached failure.
* `p()` is the tracked read of 5.4: `get` plus one call to the tracker.
* No read triggers a notification, also not the first evaluation of a derived value.

### 6.2 Equality

A write is a change if and only if the property's `Equality` says the new value differs from the stored one **[D]** ADR-P04. The default for every property, derived value, list element and map value is `Equality.natural`:

```scala
val natural: Equality[Any] = (a, b) => a == b || (isNaN(a) && isNaN(b))   // isNaN: a Float or Double NaN
```

Why not plain `==`, `equals` or `eq`: the experiment compared values of a generic type on four platforms **[V]** (E-P2).

| Pair | `==` | `equals` | `eq` | `Equality.natural` |
|---|---|---|---|---|
| `NaN`, `NaN` | false on HotSpot and Scala.js, **true** in a native image and on Scala Native | true | varies | true |
| `0.0`, `-0.0` | true | false | false | true |
| `1` (`Int`), `1.0` (`Double`) as `Any` | true | false on the JVM, **true** on Scala.js | varies | true |
| `1000`, `1000` (boxed separately) | true | true | false on HotSpot, true elsewhere | true |
| `Array(1)`, `Array(1)` | false | false | false | false |
| `Vector(1)`, `List(1)` | true | true | false | true |
| `null`, `null` | true | true (null-safe) | true | true |

Scala's `==` on boxed values first tests identity: a native image and Scala Native share one box for the constant `NaN`, HotSpot allocates two, so `NaN == NaN` depends on boxing **[V]** (E-P2). `equals` differs between the JVM and Scala.js for mixed numeric types, and `eq` depends on boxing everywhere. For every row of the table `Equality.natural` gives the same answer on every platform, and it makes equality reflexive for top-level `NaN`, so writing `NaN` over `NaN` is not a change **[D]**.

**Where the rule does not reach [U].** `NaN` *inside* a container compares through the container's own `==`: `Some(NaN)`, `List(NaN)` or `Map("a" -> NaN)` compared with an equal-looking container is unequal on HotSpot and Scala.js and equal in a native image and on Scala Native **[V]** (E-P2, NaN containers). And sets and map keys use `==` and `##` (7.2): two `NaN` elements are one element in a native image and on Scala Native and two elsewhere **[V]** (E-P2, NaN containers). Values that hold `NaN` in a generic position, and `NaN` as a set element or map key, are therefore unsupported in the sense that their change behaviour is platform-dependent; the conformance suite pins this down (22.2) **[D]**. A property whose values may contain `NaN` in a generic position uses an `Equality` of its own.

Consequences, stated so nobody is surprised: writing `-0.0` over `0.0` is not a change; a new array with the same content is a change (arrays compare by identity); a `Property[Any]` holding `1` does not change when `1.0` is written. A property that must report such writes is created with `Equality.never` or its own `Equality` **[D]**.

`Equality.reference` is for mutable values held in a property and for large immutable values whose structural comparison would cost more than an occasional spurious event (a scene graph in the Saga Engine, an editor document). `Equality.never` makes every effective write a change, for a mutable value written again after it was mutated (`p.set(p.get)` as "this object changed"); writes still coalesce, so its listeners receive one event per delivery, not one per write. An equality is given per property at construction; there is no global default to configure. A custom `Equality` that throws makes the write throw before anything is stored **[D]**. A custom `Equality` is user code with a contract the core does not check: it must be a function of its arguments, the same answer for the same pair and no change of the property it serves (5.5); it need not be reflexive (`Equality.never` is not). If the contract is broken, a list's `setAll` still ends equal to the target, and what it reports as kept and changed is only as good as the answers (7.4) **[D]** (Q-P47).

### 6.3 Writing: when a change is emitted and when it is suppressed

**[D]**

| Situation | Effect |
|---|---|
| `set(v)` on a bound property (9.1) | `BoundPropertyException`; nothing changes |
| `set(v)` with `equal(current, v)` | Suppressed: no state change, no notification, no context access |
| `set(v)` otherwise | `v` is stored at once and the version increases. If the property is observed, it becomes queued (5.5) and its listeners are notified at its next delivery (6.4). A bidirectional partner is written within the same call (9.2). |
| Several effective writes before the delivery | Coalesced: a change listener receives `(value at its baseline, value when the delivery began)`; if they are equal, the change listener is not called (A→B→A); invalidation listeners are called, because effective writes happened (8.2) |
| `modify(f)` | `set(f(get))` |
| A write by one of the property's own listeners | Allowed: it is stored and queues the property again; delivered after the deliveries already queued (8.5) |

The written value is never transformed, validated or copied by the core.

### 6.4 When listeners run

Delivery is synchronous, on the writing thread **[D]** ADR-P03:

* a write outside any batch and outside any drain is delivered before `set` returns;
* a write inside `Property.batch` is delivered when the outermost batch ends (section 11);
* a write made by a listener is delivered later in the same drain, before the outermost call returns (8.5).

The calls that start a drain when they are outermost are: `set`, `modify`, every collection mutation, the end of the outermost `Property.batch`, `bind`, `unbind`, `bindBidirectional`, and `observe` (whose first call may write, 10.2). A call made inside a batch or a drain never starts one.

### 6.5 `null`

The core gives `null` no meaning: it is a value like any other where the type admits it, and `Equality.natural` compares it null-safely. Absence is expressed as `Property[Option[T]]`. How an explicit JSON `null` maps onto a property is the JSON mapper's policy (13.4) **[D]**.

### 6.6 Derived scalar values

A computed value, a `map` and a bound property follow the rules of 6.3 with these differences **[D]**:

* They cannot be written (a bound `Property` throws, the others have no `set`).
* A change listener is called when the node's version has moved beyond the listener's baseline and the validated value differs, by the node's `Equality`, from the baseline value: the value the listener received last, or saw at its registration. A `map` whose result does not change therefore notifies nobody, which the current `scalajs-ui` `map` does not ensure **[V]** (E-P6).
* If the validation at a delivery fails, the failure is collected (8.7), the change listeners are not called and keep their baselines, and the node keeps the failure as its result until a dependency changes (5.3). Events always carry values: a listener that last saw `10` receives `(10, 20)` once the node recovers, never a failure as old value.
* Their invalidation listeners are called once per transition from valid to invalid after their baseline (8.1).

### 6.7 What a scalar property does not do

* No default value, dirty flag or `reset`. "Dirty" means different things to a form (changed by the user since load), the ORM (changed since load or flush, 14.3) and the JSON layer of `scalajs-ui` (changed since deserialisation, 13.3); each records its own baseline from change events or a snapshot **[D]** (Q-P18).
* No `setAlways`. Of its 24 uses, ten implement revision counters for derivations from several sources, which `computed` replaces; a property that must report every write uses `Equality.never` **[D]**.
* No names, no metadata, no annotations: those are the member's (section 12).

---

## 7. Collection property semantics

### 7.1 A dedicated API, not Scala's mutable collection traits

**Decision [D] ADR-P07** (Q-P8). `ListProperty`, `SetProperty` and `MapProperty` implement none of `mutable.Buffer`, `mutable.IndexedBuffer`, `mutable.Set`, `mutable.Map`, `collection.Seq`, `collection.Set` or `collection.Map`. They offer the operations of 4.3 and, for passing their contents to Scala APIs, the read-only adapters `asSeq`, `asSet` and `asMap` and immutable snapshots.

The evidence: a subclass of `mutable.IndexedBuffer`, `mutable.Set` and `mutable.Map` that logs the primitive operations its inherited methods call **[V]** (E-P1), on Scala 3.9.0's library:

| Inherited operation | Primitive calls, which would be the events | Problem |
|---|---|---|
| `filterInPlace(_ % 2 == 0)` on `[1..6]` | `update(0,2) update(1,4) update(2,6) remove(3,3)` | Three "replacements" that are removals; the list is `[2,4,6,4,5,6]` in between, with duplicates |
| `sortInPlace()` on `[3,1,2]` | `update(0,1) update(1,2) update(2,3)` | A permutation reported as replacements: a UI re-creates every row, an ORM rewrites every position |
| `flatMapInPlace(x => Seq(x,x))` | `clear() addOne(1) addOne(1) addOne(2) addOne(2)` | Every element removed and re-added |
| `++= Seq(4,5,6)`, `padToInPlace` | one `addOne` per element | One event per element instead of one bulk insertion |
| `patchInPlace(1, Seq(7,8,9), 1)` | `update(1,7) insertAll(2,[8,9])` | Acceptable, but shaped by the library's implementation, not by the property's contract |
| `mutable.Map.put(a, 1)` with the same value | `addOne(a->1)` | No equality check: a change that is none |
| `mutable.Map.clear()` | one `subtractOne` per key | n events for one clear |

Every one of these is *correct* in the sense that applying the events reproduces the final state; none is what a UI, an ORM or a JSON reconciliation wants. A property that inherits the traits would have to override every bulk method of the current library and of every future one to keep its events meaningful, and a method added by a later Scala release would silently produce such streams. Content equality is the second reason: `Seq`, `Set` and `Map` define `equals` and `hashCode` by content, so two different list properties with equal contents would be equal, and a property's hash code would change with its contents, which breaks identity maps and hash sets of properties (4.5).

What the adapters give: `asSeq` is a `collection.IndexedSeq[T]` view of the live list, without mutation methods, so `order.lines.asSeq.map(_.amount).sum` works with Scala's whole read API; snapshots are immutable copies for values that must not change under the reader **[D]**.

### 7.2 Storage, order, equality and iteration

**[D]** unless marked.

* A list is backed by an `ArrayBuffer`, a set by a `LinkedHashMap` from each element to its stored instance, a map by a `LinkedHashMap`. A set keeps the stored instance so that a removal by an equal other instance reports the instance that was in the set, as a list does (7.5); a `LinkedHashSet` cannot return it (Q-P39).
* Sets and maps iterate in insertion order, a guarantee of the API (Q-P25); replacing a map value keeps the key's position; removing and adding a key again moves it to the end **[V]** for `LinkedHashMap` (E-P2, NaN containers). Hash order is not usable: ten objects with identity hash codes in a `HashSet` came out in one order on HotSpot, in another in a native image, and in insertion order on Scala.js and Scala Native **[V]** (E-P2); an earlier, unrecorded run of a previous version of the experiment gave yet another order on HotSpot. Insertion order is the same everywhere.
* Iterators throw `ConcurrentModificationException` when the collection changes while they iterate, and so do the adapters' traversals that use an iterator (`foreach`, `exists`, `filter`, `toList`, every traversal of `asSet` and `asMap`); the core keeps a modification count of effective element changes for that (an `update` counts). Scala's `IndexedSeq` implements some traversals of `asSeq` by index (`map`, `foldLeft`, `foldRight`, `reverse`, `zipWithIndex`, `view`); they read the live list at each index, and a structural change during such a traversal is **[U]**: its result is unspecified and it may throw `IndexOutOfBoundsException`, but the list itself is never affected (Q-P40). Overriding those members would tie the adapter to the internals of one Scala library version, the argument of 7.1.
* An operation's own user code (the list's equality, an element's `==` and `##`, the map's value equality, a predicate, an ordering) that changes the collection makes the operation throw `ConcurrentModificationException` before it stores anything (5.5).
* Element equality (Q-P26): a list compares elements with its `Equality` (default `natural`, `ListProperty.from(…, Equality.reference)` for identity) in `indexOf`, `contains`, `remove`, `update` and `setAll`; sets and map keys use `==` and `##`, as Scala's hash collections do, so a set cannot hold two equal elements and adding an equal element changes nothing; map values use the map's value `Equality`. With id-based `equals` (entities), `list(i) = e2` with `e2 == e1` is no change under `natural`; a consumer that must replace instances uses `Equality.reference` for that list.

### 7.3 List changes

A `ListChange` is a sequence of steps. **Invariant [D]:** applying the steps in order to the list as this listener last saw it (as of its previous event, or of its registration) yields the list as it was when this delivery began; each step's indices refer to the list as left by the step before it. Changes made during the delivery (by an earlier listener) are not in this change; they are the next one. When the drain ends, a listener's mirror equals the list.

| Operation | Steps (none if nothing changes) |
|---|---|
| `add(e)`, `addAll(es)` | `Inserted(size, es)`, one step for the whole batch of elements |
| `insert(i, e)`, `insertAll(i, es)` | `Inserted(i, es)` |
| `update(i, e)` | `Replaced(i, [old], [e])`, none if `e` equals the old element by the list's equality |
| `removeAt(i)`, `removeRange(from, until)` | `Removed(i, removed)` |
| `remove(e)` | `Removed(index, [e])` for the first occurrence, none if absent |
| `removeIf(p)` | one `Removed` per maximal run of removed elements, from the highest index down, so each index is also the index in the list before the operation |
| `move(from, to)` | `Moved(from, to)`: the element at `from` is taken out and inserted so that its index in the resulting list is `to`; none if `from == to` |
| `sortInPlace` | `Permuted(0, permutation)`, none if the order did not change; a stable sort |
| `setAll(es)` | the steps of 7.4 |
| `clear()` | `Removed(0, all)` |

Within a batch the steps of all operations are concatenated in order, and the listener gets them in one `ListChange`; the core does not merge them in 1.0 (Q-P10). Steps hold the removed and inserted elements themselves, so an ORM can delete orphans and a UI can release the views of removed rows. An element may appear among the removed and the inserted elements of one change (moved by `setAll`, removed and added again in a batch); `netRemoved` and `netInserted` give the multiset difference by the list's equality, which is what orphan deletion needs; each is computed when first called and kept, in time linear in the number of removed and inserted elements for `Equality.natural` (by `##`, every `NaN` alike) and `Equality.reference` (by identity hash), quadratic for another equality. A list property never reports a change *inside* an element: if an element is itself an object with properties, its changes are that object's events (14.4) **[D]**.

```scala
val lines = ListProperty("a", "b", "c")
lines.onChange(c => println(c.steps))
Property.batch {
  lines.add("d")          // Inserted(3, [d])
  lines.move(0, 3)        // Moved(0, 3)       list: b c d a
  lines.removeAt(1)       // Removed(1, [c])   list: b d a
}
// prints once: Vector(Inserted(3,Vector(d)), Moved(0,3), Removed(1,Vector(c)))
```

### 7.4 `setAll` and reconciliation

`setAll(target)` makes the list equal to `target` and reports few steps in the cases that occur when a JSON document or a server snapshot is merged into a list **[D]** (Q-P41):

* Elements that match at the start and at the end (by the list's equality) produce no step.
* Of the middle, the core computes a minimal edit script of deletions and insertions (Myers' O((N+M)D) algorithm), if one with at most `DiffLimit` = 64 edits exists. The search costs at most (2 · 64 + 1) comparisons per element of the shorter middle plus O(64²), and O(64²) integers for the way back, so `setAll` stays linear (B-P7). The O(64²) term is what a short list replaced wholesale pays: about 1,900 to 2,150 equality calls for 50 to 100 elements, where the prefix/suffix rule made 2, which matters with an expensive user equality; and the store shifts the tail once per one-sided hunk, at most 64 times **[V]** (phase 4 review, E-P46; B-P7 is measured with both shapes in phase 5). Consecutive edits form a hunk; the hunks are reported from left to right, each as one `Replaced` if both sides have the same length, else as a `Removed` followed by an `Inserted` at the same index (either is absent if its side is empty). The index of each step refers to the list after the steps before it (7.3).
* If more than 64 edits are needed, the whole middle is one hunk, as before phase 4. So is a middle whose two sides differ in length by more than 64, without a search: every script needs at least that many edits (phase 4 review F4).
* If the diff finds the middles equal although the prefix and suffix stopped at a pair the equality called different, the equality is not a function of its arguments (6.2); the middle is then one hunk, so that the list still ends equal to the target **[D]** (Q-P47).
* An element the diff keeps keeps its stored instance; only the hunks are written. The steps are built and the log room is reserved before the first store, and a change of the list by the equality's user code throws `ConcurrentModificationException` before anything is stored (5.5).

| Before | `setAll` | Steps |
|---|---|---|
| `[a b c d]` | `[a b c d]` | none |
| `[a b c d]` | `[a b x c d]` | `Inserted(2, [x])` |
| `[a b c d]` | `[a c d]` | `Removed(1, [b])` |
| `[a b c d]` | `[a x c d]` | `Replaced(1, [b], [x])` |
| `[a b c d]` | `[a c]` | `Removed(1, [b])`, `Removed(2, [d])` |
| `[a b c d]` | `[a x c y]` | `Replaced(1, [b], [x])`, `Replaced(3, [d], [y])` |
| `[a b c d]` | `[d c b a]` | `Removed(0, [a b c])`, `Inserted(1, [c b a])`; `netRemoved` and `netInserted` are empty |
| `[0 … 99]` | `[100 … 199]` | `Replaced(0, [0 … 99], [100 … 199])`: more than 64 edits, one hunk |

Why a minimal diff (phase 4, E-P38): a JSON merge that changes two elements of a list of 1000 made the prefix/suffix rule carry 818 elements and an index-based renderer re-create 650 rows on average; the minimal diff carries 3 and re-creates 2.5. It costs about 1 to 3 µs for a few edits in lists of 100 to 1000 elements, about 10 µs when it gives up at the limit, and 27 µs for four edits in 10,000 elements (in the spike; the core's budget B-P7 is re-measured in phase 5). Reordering stays the weak case: the diff reports no moves, so a moved element appears among the removed and the inserted elements and in neither `netRemoved` nor `netInserted`; `move` and sorting report `Moved` and `Permuted` (Q-P10). *Which* elements match (by id, by position, by value) is the consumer's decision: the JSON mapper matches incoming objects to existing ones by its policy, merges them in place, and calls `setAll` with the resulting sequence of mostly existing elements (13.5) **[D]**.

### 7.5 Set changes

**[D]**

| Operation | Effect |
|---|---|
| `add(e)` | `true` and a change if no equal element was present; `false` and nothing otherwise |
| `remove(e)` | `true` and a change if an equal element was present |
| `addAll`, `removeAll`, `removeIf`, `clear`, `setAll` | the same per element |

The change a listener receives is *net* relative to its baseline, computed from the operation log of 5.9: `added` holds the elements present now and absent at the baseline, `removed` those absent now and present at the baseline, each in the order of its first change, compared by `==` as the set compares its elements. An add and a remove of equal elements cancel. Equal elements are interchangeable in a set: removing an element and adding an equal other instance is no change, also when the instances differ, because an identity rule would depend on boxing, and identity of boxed numbers and of equal strings differs between platforms **[V]** (E-P2, the `eq` column of 6.2). A consumer for which instances matter (an ORM's entity collection with id-based `equals`) uses a list with `Equality.reference` or a map keyed by id. A mirror applies `removed` before `added`. A set change says nothing about iteration order.

### 7.6 Map changes

Per key, net relative to the listener's baseline, from the operation log **[D]**:

| At the baseline | Now | Step |
|---|---|---|
| absent | present `v` | `Added(k, v)` |
| present `o` | absent | `Removed(k, o)` |
| present `o` | present `v`, not equal to `o` by the map's value `Equality` | `Replaced(k, o, v)` |
| absent / present `o` | absent / present `v` equal to `o` | none |

Steps are ordered by the first change of each key. A map change describes content per key by the value `Equality`, not instances and not iteration order: `remove(k); put(k, v2)` with `v2` equal to the old value reports nothing, although the stored instance changed and the key moved to the end of the iteration order (7.2). A consumer for which value instances matter creates the map with `Equality.reference` for its values; one that mirrors a map keys it by key, not by position. Key instances are not part of a map change either: keys are compared by `==` and `##`, and a step reports the key as first seen since the baseline, which need not be the instance the map holds (a `put` on a present key keeps the stored key instance).

### 7.7 No mutation path bypasses observability

* No inherited mutation method exists (7.1); the adapters and iterators have no mutation methods; snapshots copy.
* The backing collection is never exposed; the classes are final and the read-only traits cannot be implemented outside the core **[V]** (E-P2, negative compile) **[D]** ADR-P02.
* Every mutation method of 4.3 goes through the node's log; the conformance suite checks, for random operation sequences in random batches, that a mirror updated only from the delivered changes satisfies the invariant of 7.3 and equals the collection when each drain ends (22.3) **[D]**.

### 7.8 Collections as dependencies

`lines()` inside `computed` makes the derived value depend on the whole collection; any change invalidates it. `computed { lines().size }` is the idiom for derived counts. A body must derive a value from the collection (`lines().size`, `lines().snapshot`): `computed { lines() }` returns the property itself, which equals itself under `Equality.natural`, so the derived value is re-evaluated but never changes. Every other read of a collection inside `computed` (`lines.size`, `lines(0)`, `scores(k)`) is untracked and compiles, which is a source of stale values (R-P5). Finer-grained dependencies (one element, one key) are not offered in 1.0 **[D]**.

### 7.9 Collections that load on access

A list, set or map property can be *not loaded*. `unload(loader)` makes an empty collection not loaded; its next read
or write calls `loader`, which must `fill` it, and the operation then proceeds on the loaded elements. This is the ORM's
lazy collection (14.1, 14.2; the ORM's XR-O2, 19.5) **[D]** (Q-P70). To listeners and derived values a collection that
is not loaded is empty until `fill` reports what it stores.

* **What loads.** Every read and every write of 4.3: `size`, `isEmpty`, `apply(i)`, `contains`, `get`, `indexOf`,
  `iterator`, `snapshot`, `toSet`, the tracked read `apply()`, the reads of the adapters `asSeq`, `asSet` and `asMap`,
  every mutation method and `load()`. A write loads first, so that its change is computed against the loaded elements
  (the ORM's 4.3). What does not load: `isLoaded`, `toString` (it says "not loaded"), the registration of a listener
  and the creation of an adapter, whose `knownSize` is -1 while the collection is not loaded **[D]**.
* **`unload(loader)`** only on an empty collection; else `PropertyException`. That is a freshly constructed entity's
  during hydration (14.2), or one its owner cleared for a refresh: `if c.isLoaded then c.clear(); c.unload(loader)`,
  where the listeners see the `clear` as a change. Listeners and derived values may observe it. Its version moves, so
  that a cold derived value that read it while it was empty reads it again, and loads it (5.3). A collection that is
  not loaded takes the new loader; one being loaded cannot be unloaded **[D]**.
* **`fill(elements)`** only on a collection that is not loaded; else `PropertyException`. It makes the collection
  loaded and stores the elements into it as an ordinary write (5.5): a list's change is `Inserted(0, elements)`, a set
  reports its distinct elements (the first of equal ones) as added, a map one `Added` per key (the last value of a key
  given twice). While nobody observes the collection the write reaches nothing and notifies nobody, as hydration
  (14.2, ADR-P12); else it is logged and delivered and marks the derived values, inside a batch with the batch, and a
  mirror kept from the changes stays equal to the collection (22.3). A fill that stores nothing is a change all the
  same, from not loaded to loaded: the version moves, invalidation listeners and derived values learn of it, change
  listeners receive nothing. One load may fill several collections that are not loaded (a batch fetch) **[D]**.
* **The loader** runs once per access that finds the collection not loaded. While it runs, an access to the same
  collection and its `unload` fail with `PropertyException`. If it throws, or returns without filling, the collection
  stays not loaded with the same loader, nobody is notified, and the access fails with what the loader threw, or with
  a `PropertyException`; the next access calls the loader again **[D]**.
* **Where a load must not happen.** `Property.inPropagation` is true inside `Property.batch`, during a delivery to
  listeners and inside the body of a derived value, where the propagation context is not empty and where no code may
  suspend (16.3); false between operations. A loader that may suspend, or that must not run there, refuses with an
  exception of its own: the ORM throws `LoadInBatch` (its Q-O13). The core itself refuses only what 5.4 refuses: inside
  a derived value's body, a collection that is observed cannot be filled, since its fill is a write there
  (`PropertyException`). A collection nobody observes yet can be loaded anywhere by a loader that fills synchronously
  **[D]**.
* **Derived values.** The tracked read `apply()` loads before it records the dependency, so that the first evaluation
  of a hot derived value does not yet observe the collection it fills. If the load fails, the dependency is recorded all
  the same: the derived value is computed again once the collection is loaded, a cold one because `fill` moves the
  version, a hot one because `fill` marks it **[D]** (E-P77, scenarios `load-in-propagation`,
  `load-cold-derived-value`).

The rules of sections 5 to 11 are unchanged for a collection that is loaded, which every collection is when it is
created. Eight conformance scenarios (`load-*`) print identical logs on HotSpot, on Node.js, in a native image and on
Scala Native, and `apiCheck` finds only additions against the core before the change **[V]** (E-P77).

### 7.10 Containment hooks (1.1)

A list, set or scalar holder can carry one *containment hook*, which it calls synchronously inside every operation
that changes its content, with the elements that left and the elements that entered. It is the ORM's XR-O5 (19.5): the
ORM's hook keeps an owned entity's `@Owner` member right the moment `add` returns, also inside a batch and inside a
listener (the ORM's 14.3) **[D]** (Q-P71).

Three points of the request as recorded did not agree with each other or with the API (the stack audit's 6.2); they are
settled here. *Maps*: E-P79's first record names list, set and map holders, its addendum and the ORM's 14.1 name list,
set and the scalar holder of an owned to-one entity; maps take no hook, since the ORM owns no entities in a map, and
one can be added later without a break. *`retain`*: the API has none; its operation is `removeIf` with the negated
predicate (and `setAll`), which reports what it removes. *A set's replacements*: a set never replaces an element by an
equal one (7.5, Q-P39), so there is nothing to report; an equal `add` is no change.

```scala
trait Containment[-A]:
  def left(element: A): Unit      // an element left the holder
  def entered(element: A): Unit   // an element entered the holder

// on ListProperty[T] and SetProperty[T] with Containment[T], on Property[T] with Containment[T]
def containment(hook: Containment[T]): Unit
```

* **Registration.** At most one hook per holder, for the holder's life, as the ORM sets it once with the loader of
  7.9: a second fails with `PropertyException`, `null` with `NullPointerException`. A scalar holder's hook receives the
  old and the new value: for the ORM's owned to-one entity, a `Property[Option[E]]`, two `Option`s. A bound `Property`
  (9.1) takes no hook, and a `Property` with one cannot be bound (`PropertyException`): a bound value is computed, never
  written, so nothing would call it. A write through a bidirectional binding (9.2) is a write of the partner, whose
  hook runs.
* **When.** Inside the operation, after it stored its elements and after steps 4 to 7 of 5.5 (the version, the queue,
  the marking, a scalar's bidirectional partners), before the operation returns and before any listener runs. The
  ORM's wording, "before its listeners are queued", is met in its purpose, not in its letter: the hook runs after the
  holder's version moved, so that whatever it reads sees the new content, a cold derived value over the holder too; a
  hook called before the version moved reads that value's stale cache (E-P80, scenario 15). Listeners run only when
  the outermost operation, batch or drain ends (8.5), so code after the operation and every listener see the hook's
  writes. The holder's listeners are delivered before those of what the hook writes (8.3, the order of first
  mutation).
* **Always inside a batch.** A holder with a hook enters the propagation context for every operation, also while
  nobody observes it, as an observed holder does (5.5 step 3): the hook's writes join the operation's implicit batch,
  so their listeners run after the operation, never in its middle, and coalesce with it (11.3). Inside
  `Property.batch` and inside a listener the hook still runs at once, inside the operation; only listeners wait
  (E-P80, scenarios 3 and 4).
* **What it reports.** What the operation's change says (7.3 to 7.5), whether or not the holder logs:

  | Operation | Calls |
  |---|---|
  | list `add`, `addAll`, `insert`, `insertAll` | `entered` for each inserted element, in order |
  | list `update(i, x)` with `x` not equal to the element by the list's equality | `left(old)`, then `entered(x)` |
  | list `removeAt`, `removeRange`, `remove`, `removeIf`, `clear` | `left` for each removed element, in index order |
  | list `setAll` | `left` for each element the diff of 7.4 removes, then `entered` for each it inserts; an element that it removes and inserts elsewhere (a reordering the diff does not express as `Moved`) is reported as left and then entered |
  | list `move`, `sortInPlace` | nothing (`Moved`, `Permuted`) |
  | set `add`, `addAll` | `entered` for each added element; an element equal to one present is no change and reported never: a set replaces nothing (Q-P39) |
  | set `remove`, `removeAll`, `removeIf`, `clear` | `left` with the stored instance |
  | set `setAll` | `left` for each removed element, then `entered` for each added one |
  | `Property.set`, `modify`, a write through a bidirectional binding | `left(old)`, then `entered(new)`, when the write is effective by the property's equality (6.3) |

  Within one operation every `left` comes before every `entered`, so that a hook that sets an owner when an element
  enters and clears it when it leaves ends with the owner set for an element the operation both removes and inserts.
  Since the hook's own writes are coalesced with the operation, the owner's listeners then see no change (E-P80,
  scenario 5).
* **Occurrences, not elements.** A list can hold an element twice; removing one occurrence reports `left` although the
  other one remains (E-P80, scenario 13). The hook runs after the change and may read the holder: a hook that must
  know asks `contains`. The ORM refuses an owned entity held twice by its own rules (its 3.1).
* **Not for loading.** `fill` and the loader's fill (7.9) call no hook, and a hook does not make a fill count as
  observed: a holder nobody observes loads anywhere, inside a derived value's body too, as 7.9 says (E-P80, scenario 17).
  The operation that caused the load then runs and reports as usual. `unload` reports nothing.
* **Inside a derived value's body.** For the write check of 5.4 a holder with a hook counts as observed: an operation
  on it inside a derived value's body fails with `PropertyException` before it changes anything, whether or not the
  members the hook would write are observed (E-P80, scenario 10).
* **The hook's own writes** are ordinary writes (5.5): their listeners are notified as usual, and they load nothing.
  `Property.inPropagation` is true while the hook runs (the operation's batch is open), which matters only to a loader:
  the core refuses no write there. A hook may write another holder with a hook, whose hook then runs inside it (E-P80,
  scenario 16).
* **Failures.** If the hook throws, what the operation stored stays a change: it is committed, delivered and marks
  derived values, and the throwable propagates from the operation as a listener's would (8.7, 11.5); the elements the
  operation had not yet reported are not reported (E-P80, scenario 8).
* **Cost.** A holder without a hook pays one field read per operation, on the path that reads its listeners and
  dependents already (5.5 step 3). For `Property.set` that is the unobserved path of 6.3, so the budget the hook
  touches first is B-P2, not B-P1, which a read meets without any write path; then B-P3, B-P6, B-P7 and B-P11. A holder
  with a hook enters the context for every operation, and a list's `removeRange`, `removeIf`, `clear` and `setAll`
  collect the elements that leave before they are removed. Measured against 1.0.0 (E-P81): the field read costs an
  effective unobserved `set` 0.65 ns (3.77 to 4.42 ns, B-P2 still met); a suppressed `set`, B-P3, B-P6, B-P7, B-P8
  and B-P11 are within the noise of the run, and no operation allocates more. With a hook, an unobserved `set` takes
  7 ns and a list's `add` and `remove` without a listener 14 ns, without allocating.

The rules of sections 5 to 11 are unchanged for a holder without a hook. The rules above were modelled on a copy of
the core in a scala-cli program before they were built: 17 scenarios, identical on HotSpot and on Node.js, with G1 to
G3 of 8.2 and the list invariant of 7.3 holding in each **[V]** (E-P80).

---

## 8. Event model

### 8.1 Two kinds of listener

| Kind | Registered with | Receives | Evaluates derived values? |
|---|---|---|---|
| Invalidation | `onInvalidate(() => …)` on every observable | nothing: "may have changed since your last call" | not at delivery |
| Change | `onChange` on the scalar, list, set and map types; `observe` on scalars | scalar: `(old, new)`; list, set, map: `ListChange`, `SetChange`, `MapChange` | yes, at delivery |

Invalidation listeners are justified by three concrete needs **[D]** (Q-P23): (1) a lazy derived value must be able to depend on something without computing anything when it changes; the core's own dependents use exactly this mechanism, through marking; (2) a renderer schedules one frame for many changes and reads current values when it draws, which is what the browser UI and the Saga Engine's HUD do (2.5); (3) a consumer that only needs to know *that* something changed, such as an ORM marking an entity dirty, should not pay for an old value or a list of steps. Change listeners are needed by every consumer that updates its own state incrementally.

For a source, an invalidation listener is called at a delivery if the source's version moved beyond the listener's baseline. For a derived value it is called if the value went from valid to invalid after the listener's baseline; after that, further changes upstream do not invalidate it again until something reads (validates) it. This is the classic lazy contract, "it may have changed; read it if you care". Registration validates a derived value (5.3), so a new invalidation listener always waits for the next transition **[D]**.

### 8.2 Rules of notification

**[D]**

1. A listener is called only after the mutation that caused it is complete and stored, never in its middle.
2. A delivery calls each listener of the observable at most once.
3. An invalidation listener is called according to 8.1.
4. A change listener is called if the observable's version moved beyond the listener's baseline and the change from the baseline to the delivery's end position (5.6) is not empty: for a scalar, the two values differ by the property's `Equality` (with `Equality.never`, any version change is a change); for a derived value, the validated value differs from the baseline value; for a collection, there are steps or net changes.
5. After a delivery, a listener's baseline is the delivery's end position, or its own baseline if that is further (after `skipPending()`, 10.4).

From these rules follow the three guarantees the framework makes to every listener:

* **G1 — in order, without gaps or overlaps.** The events a listener receives describe the changes made after its registration, each event starting where the previous one ended.
* **G2 — current at the end.** When the drain ends, every listener has received every change made after its registration, unless it skipped them with `skipPending()` or a limit set them aside (8.6); the last event each change listener received carried the state the observable has now. For an invalidation listener of a derived value, "every change" means every transition to invalid.
* **G3 — no repetition.** An observable is delivered again within a drain only if it changed after its previous delivery in that drain began.

A listener may see `get` ahead of the event it is handling: when an earlier listener of the same delivery wrote the property, the event says what changed up to the start of the delivery, and the further change follows in a later event (8.5). The guarantees deliberately do not promise "the event equals `get`" during a drain; they promise G2 at its end.

### 8.3 Order

**[D]** (Q-P24)

* **Between observables:** a drain delivers queued sources before queued derived values; each queue is first in, first out, in the order the observables became queued (a source by its first effective mutation, a derived value when marking first reached it, depth first in the order its sources' dependents subscribed). A source queued by a listener during the drain is delivered before any derived value still queued. Delivering sources first means that listeners which correct other sources run before derived values are evaluated, so a derived value over several corrected sources is delivered once with the corrected state rather than once before and once after the correction.
* **Within an observable:** listeners in registration order, invalidation and change listeners interleaved as registered.
* **Determinism:** the order depends on program order only, never on hash codes, garbage collection, timers or the platform. The same program produces the same sequence of listener calls on the JVM, in a native image and on Scala.js, checked by the conformance suite's golden logs (22.2).

### 8.4 Consistency (no glitches)

Every value a listener reads is consistent: sources are stored before any listener runs, and derived values are validated by pulling from their sources. A listener never sees a derived value that disagrees with its sources **[D]**:

```scala
val a = Property(1)
val b = computed { a() * 2 }
val c = computed { a() + 1 }
val d = computed { b() + c() }
d.onChange((o, n) => println(s"$o -> $n"))
a.set(2)   // prints once: 4 -> 7; never 4 -> 6 (b fresh, c stale) and never twice
```

`d` is marked once although two paths lead to it (marking stops at a node already invalid), and validated once, at its delivery, when `b` and `c` are both invalid and pull the new `a`.

### 8.5 Reentrant modifications

A listener may write any property, also the one it listens to. The write is stored at once, so every later reader, including later listeners of the same delivery, sees it; its notification is queued **[D]** ADR-P03 (Q-P4):

```scala
country.onChange((_, _) => city.set(""))                         // dependent reset
name.onChange((_, n) => if n != n.trim then name.set(n.trim))    // normalisation of its own value
```

With `name.set("  Ann ")`: listeners of `name` receive `("", "  Ann ")`; the normalising listener stores `"Ann"`; listeners registered after it see `name.get == "Ann"` although their event says `"  Ann "`; in a later delivery of the same drain every listener receives `("  Ann ", "Ann")` (G1, G2). This replaces the current `scalajs-ui` rule, which throws when a property is set while its own listeners run.

**The own-write idiom changes.** Code that sets a flag around its own write so that its own listener ignores the write (`writing = true; p.set(v); writing = false`, with `if !writing` in the listener) works only if the listener runs before `set` returns. Under queued delivery that holds for a write at top level but not for a write inside a batch or inside a listener: the listener runs after the flag is cleared and takes the component's own write for a foreign one **[V]** (independent review's model of draft 0.1; `renderingErrors` of the `scalajs-ui` forms is such a flag, E-P6). The replacement is `skipPending()` on the listener's own subscription, called after the own write inside a batch: it moves the listener's baseline to the current position, so the own write is never delivered to it (10.4) **[D]** (Q-P27).

The alternative, nested delivery as in JavaFX, runs the inner change's listeners before the outer change's remaining listeners, so those later receive an event whose new value is already outdated, and the stack grows with every reaction. Section 18.2 compares them; this is the decision with the widest consequences (Q-P4).

### 8.6 Termination

Listeners that keep changing each other's values would never settle. Two limits, both constants, not settings (no hidden global configuration), both counting only *repeat* deliveries, so that a correct program, however many observables it changes in one batch, never meets them **[D]** (Q-P13):

* After an observable has been delivered 100 times in one drain, every further attempt to deliver it sets it aside and keeps its undelivered changes (`hasRecord`). The drain continues with the other observables (Q-P36).
* After 100,000 repeat deliveries, the next repeat delivery eligible under the per-observable limit stops the drain before it runs. Every observable still queued keeps its undelivered changes.

A delivery counts as a repeat only if the same node was already delivered in the same drain of the same context (5.6), so a graph handed between threads is never charged with another thread's deliveries. In both cases `PropagationLimitException` names the affected observables using their stored values at the end of the drain. The context releases its queues and collected failures before formatting those values. A non-fatal formatting failure substitutes a stable description and joins the suppressed failures. An observable that kept its changes is queued again by the next write that reaches it, directly or through marking (5.5), and its listeners then receive everything from their baselines on. A derived value that reads itself while evaluating raises `CycleException` (9.5).

### 8.7 Exceptions during dispatch

* **What is collected.** A throwable thrown by a listener, produced by validating a derived value at a delivery, or thrown by a bidirectional conversion is collected, unless it is fatal; a result that a derived value cached in an earlier drain is not collected again, and the same throwable is collected once even if several listeners rethrow it. The remaining listeners and deliveries still run **[D]** (Q-P5).
* **What is thrown.** When the drain ends, the call that started it (6.4) throws the first collected throwable that accepts suppressed exceptions, with the others attached; a throwable that refuses them (a `boundary.Break`, any throwable constructed with suppression disabled) is never chosen as the carrier while another one can carry the rest. `addSuppressed` behaves alike on all four platforms **[V]** (E-P2); attaching a throwable to itself is an `IllegalArgumentException`, which the de-duplication avoids.
* **Fatal** means `VirtualMachineError` and `LinkageError`, nothing else: `InterruptedException` and every other throwable are collected. A fatal error stops the drain at once and propagates after the context resets. Queued and interrupted deliveries keep their records. A listener whose callback already ran keeps its advanced baseline, including when that callback threw the fatal error (5.6, 8.6). A stack overflow is a fatal `StackOverflowError` on the JVM and an ordinary JavaScript exception on Scala.js, where it is collected (15.3).
* **Non-local control flow** out of a listener or a derived body (`boundary.break`, a `return` out of a lambda) is **[U]**: such a throwable is collected like any other and rethrown when the drain ends, which is not where its label expects it.
* **Batch bodies.** When the body throws a non-fatal throwable, the batch still drains and places the body's throwable first when selecting a carrier. If a listener's failure is chosen as the carrier, the body's throwable, including a `boundary.Break`, is attached to it as suppressed **[D]** (Q-P37, E-P21). A fatal error from the body resets the context and propagates immediately. The changes keep their records (8.6).
* No mutation is undone. The caller of `set` may receive an exception although the value was stored and every other listener was notified; the API documentation says so.
* Nothing goes to a global handler (no hidden global state). A consumer that wants isolation catches inside its own listener **[D]**.

### 8.8 Changes to the listener set during dispatch

* **Closing** takes effect at once: a closed listener is never called again, also not later in the running delivery **[D]**, as `scalajs-ui` does after its fix (2.2).
* **Registering** sets the record's baseline to the current position (validating a derived value, 5.3): for a scalar its version and value, for a collection its log position. A listener registered while its observable has undelivered changes receives at the next delivery only what changed after its baseline; a listener registered during the delivery of its own observable is not called in that delivery (its baseline is the delivery's end position or later) **[D]**.
* **`skipPending()`** moves a record's baseline to the current position (10.4).
* Delivery iterates the copy-on-write listener array as it was when the delivery began; nothing is copied per notification (5.1).

### 8.9 Summary of guarantees

| Guarantee | Section |
|---|---|
| A listener runs after the mutation is complete, on the writer's thread, before the outermost call returns | 6.4, 8.2 |
| Each delivery calls each listener at most once, with the changes since its baseline coalesced | 8.2, 11.3 |
| G1: every listener receives the changes after its registration in order, without gaps or overlaps | 8.2 |
| G2: when the drain ends, every listener's last event carried the current state, unless it skipped changes or a limit set them aside | 8.2, 8.6 |
| G3: an observable is delivered again in a drain only after it changed again | 8.2 |
| Derived values agree with their sources whenever a listener reads them | 8.4 |
| Order is deterministic and identical on every platform | 8.3 |
| No change is lost; a change set aside by a limit is delivered with the next change that reaches its observable | 8.6 |
| Failures are collected once. The selected carrier holds the other failures as suppressed when it accepts them, including a `boundary.Break` from a batch body | 8.7 |

---

## 9. Binding model

### 9.1 Unidirectional binding

`target.bind(source): Subscription` makes `target` follow `source` **[D]**:

* `target`'s node switches to bound mode over `source` and keeps its identity, listeners, dependents and version (5.8): `get` validates and returns the source's value; `set` throws `BoundPropertyException`; `isBound` is true.
* If the bound value differs from the value `target` had, that is a change of `target`, delivered like any other.
* Binding an already bound property throws `PropertyException` ("unbind first"); so does binding a property that takes part in a bidirectional binding, binding a property to itself, and binding it to a source that is bound, directly or through other bound properties, to it (`CycleException`). Cycles through computed values are caught when validated (9.5).
* `unbind()` validates first, then takes the current value as the property's own and makes it a source again. If the result was a failure, returning the last good value advances the version and marks dependents (5.8, Q-P38). Pending changes are delivered from each listener's own baseline. Closing the subscription unbinds if it still owns the binding.
* If the drain that `bind` starts (6.4) throws, the property is unbound again, keeping its value, and the exception propagates: no binding exists without a subscription that someone holds.
* While nobody observes `target`, it is cold (5.3): it validates against the source on every `get`, and the source holds no reference to it. Forgetting to unbind a property nobody observes leaks nothing.

### 9.2 Bidirectional binding

`a.bindBidirectional(b)` keeps two writable properties equal **[D]** (Q-P12):

* **Start.** `a` adopts `b`'s value, with a change of `a` if it differs: the receiver adopts the argument's value, as `target.bind(source)` follows its argument; `scalajs-ui`'s `subscribeBidirectional(a, b)` does the opposite. With conversions, `a` adopts `from(b.get)`; if that throws, `bindBidirectional` throws and no binding exists. If the drain started by the adoption throws (a failing listener), the binding is closed again, both keep their values, and the exception propagates.
* **Propagation at the write.** A write to either side writes the converted value into the other within the same call and the same implicit batch (5.5, 5.7), also inside an explicit batch and inside a drain. When a write returns, both sides agree; the last write wins, with and without a batch; listeners of both sides run after both are written. A listener of `a` that corrects `a` through `b` (`b.set(0)`) writes `a` within that call, so the pair never diverges.
* **Echo suppression.** While a binding writes into one side, it does not propagate that side's write back. A text field holding `"007"` bound to an `Int` is therefore not rewritten to `"7"` while the user types: the binding writes `7` into the number and stops there.
* **Equality.** Each side's own `Equality` decides whether the propagated value is a change; an equal value is suppressed and propagates no further.
* **Conversion failures.** If `to` or `from` throws, the side that was written keeps its new value, the other side keeps its old one, and the failure is collected (8.7): it reaches the writer when the drain ends. Turning conversion failures into validation messages is the forms layer's job, inside its conversion functions or its listeners. Conversion functions must not write properties; a conversion that writes is **[U]**.
* **Chains and rings.** `a↔b`, `b↔c` propagate along the chain within one write; in a ring the propagation stops at the binding that is already writing, so it terminates also when conversions do not round-trip.
* **Restrictions.** A property cannot be bound bidirectionally to itself, nor twice to the same partner (`PropertyException`); unidirectional and bidirectional binding of the same property are mutually exclusive, checked when the second is made.
* **Closing** the returned subscription removes the binding from both sides; both keep their values.

### 9.3 Computed values and `map`

```scala
val first = Property("John")
val last  = Property("Smith")
val full  = computed { s"${first()} ${last()}" }

val visible = computed { if collapsed() then "" else details() }    // dynamic dependencies
val upper   = full.map(_.toUpperCase)                                // computed { full().toUpperCase }
val small   = computedWith(Equality.reference) { scene().visibleProps }
```

* `computed` returns a read-only, lazy, derived value with the semantics of 5.3 and 6.6.
* Dependencies are those read with `p()` during the last evaluation; they may differ from one evaluation to the next.
* `map` is `computed` with one dependency. `flatMap` is not offered: `computed { outer()() }` reads the current inner property, and the dependency on the inner property changes with the outer one. The ten revision counters of `scalajs-ui` become computed values over their real sources **[D]**.
* A body must not write properties (5.4) and must not let its tracker escape (5.4).

### 9.4 Lazy versus eager

There is one evaluation strategy: lazy, cached, with cut-off **[D]**. A derived value is evaluated only when it is validated and a dependency's version changed (5.3); it is validated by `get`, by a hot dependent's evaluation, by a registration of a change listener, and at a delivery if it has change listeners. It is never evaluated because one of its sources changed while nobody needs its value. "Eager" is thus a consequence of being observed with change listeners, not a mode to choose. A derived value with only invalidation listeners is evaluated once, to learn its dependencies, and afterwards only when read.

### 9.5 Cycle detection

**[D]**

| Cycle | Detected | Result |
|---|---|---|
| A derived value that reads itself, directly or through others, during evaluation | at validation, by the node's `evaluating` flag | `CycleException` naming the node; the evaluation is abandoned and its failure becomes the node's result (5.3) |
| `a.bind(b)`, `b.bind(a)`, or a longer chain of bound properties | at `bind`, by following the bound sources | `CycleException`; nothing changes |
| A binding through computed values (`a.bind(computed { b() })`, `b.bind(a)`) | at validation | as the first row |
| Bidirectional rings | not an error | propagation stops at the binding already writing (9.2) |
| Listeners writing each other | at delivery | `PropagationLimitException` (8.6) |

### 9.6 Explicit or automatic dependencies

| | Explicit lists (`computed(a, b)((x, y) => …)`) | Automatic, thread-local (`computed { a.get + b.get }`) | Context function (decided) |
|---|---|---|---|
| Conditional dependencies | over-subscribe | exact | exact |
| Hidden state | none | a per-thread "current computation" read by every `get` | none; the compiler passes the tracker |
| Cost of an untracked `get` | none | a thread-local lookup on every read | none |
| Accidental dependencies (a read for logging) | impossible | silent | only where `p()` is written |
| Missed dependencies | impossible | impossible | a read written without `()` is untracked and compiles (R-P5); `p()` in a helper without `using Tracking` does not compile |
| Many sources | verbose | concise | concise |

The context function is the Scala 3 answer the brief asks for (brief 4: "contextual abstractions"): it has the conciseness of automatic tracking without its hidden state, and the compiler rejects a tracked read outside a tracked evaluation **[V]** (E-P2) **[D]** ADR-P05 (Q-P6). Its weak point is the untracked read that compiles, which a lint can find (Q-P15).

### 9.7 Collection bindings and what is not provided

* **Collection content binding** (a list that follows another list, or two lists kept equal) is not in 1.0: a listener that applies the steps of a `ListChange` to a target list is a few lines, and none of the consumers has asked for more **[D]** (Q-P29).
* No stream operators (debounce, throttle, switch, merge), no asynchronous computed values, no schedulers, no derived collections (filtered, sorted, mapped list views): the brief asks for no complete reactive framework without concrete requirements (brief 7), and none of the consumers needs one today. A UI that debounces does so in its listener; a filtered table is `computed { lines().snapshot.filter(p) }` or a list property maintained by a listener (Q-P17) **[D]**.

---

## 10. Listener lifecycle

### 10.1 Subscriptions

Every registration returns a `Subscription`, which is `AutoCloseable`: `scala.util.Using`, try-with-resources, the Saga Engine's `Life` and component lifecycles can own it (2.5). `Subscription.onClose { … }` wraps any clean-up in the same type. `Subscriptions` collects them: a UI component holds one and closes it on unmount; a CDI bean closes its group in `@PreDestroy`; the Saga Engine closes a region's group when the region is replaced. A group closes its members in reverse order of addition, continues after a failure and rethrows the first, with the others suppressed; adding to a closed group closes the new subscription at once; `-=` removes a member without closing it; members closed on their own are dropped from the group when it next grows, so a long-lived group does not accumulate closed members **[D]** (Q-P22).

```scala
final class OrderView(order: Order) extends AutoCloseable:
  private val subs = Subscriptions()
  subs += order.total.observe(t => totalLabel.text = t.toString)
  subs += order.lines.onChange(applyToTable)
  subs += editor.text.bindBidirectional(order.note)
  def close(): Unit = subs.close()
```

### 10.2 `observe`

`observe(l)` registers `l` with the current value `v0 = get` as its baseline (validating a derived value), then calls `l(v0)` as a delivery: writes made by that call are queued like writes of any listener, and the drain runs afterwards if the call is outermost (6.4). If the first call throws, the registration closes before the queued writes are delivered and the exception propagates. If the drain that `observe` starts throws, the registration closes before `observe` propagates the failure (L-P3). Inside a batch the first call runs at once: it is the one listener call a batch allows, because the caller asked for the current value now; its writes are delivered at the batch's end **[D]** (Q-P28). Registering before the first call is what `scalajs-ui` does today (2.2).

### 10.3 Registration and removal during dispatch

8.8 states the rules. Implementation: listener records in a copy-on-write array; a delivery iterates the array it started with and skips records whose `closed` flag is set; registration copies the array and records the listener's baseline.

### 10.4 A component's own writes: `skipPending`

```scala
final class ErrorList(errors: ListProperty[String]) extends AutoCloseable:
  private var rendering = false
  private val sub = errors.onChange(c => if !rendering then markExternal(c))
  def render(messages: Seq[String]): Unit =
    rendering = true; errors.setAll(messages); rendering = false   // breaks inside a batch or a listener (8.5)

final class ErrorList2(errors: ListProperty[String]) extends AutoCloseable:
  private val sub = errors.onChange(markExternal)
  def render(messages: Seq[String]): Unit =
    Property.batch {
      errors.setAll(messages)
      sub.skipPending()                       // this listener never receives the component's own write
    }
```

`skipPending()` moves the listener's baseline to the current position, so that every change made so far is never delivered to *this* listener; other listeners of the same observable are unaffected **[D]** (Q-P27):

* **Use it inside a batch, after the own write.** Outside a batch and outside a drain, a write is delivered before it returns (6.4), so the listener would have received it before `skipPending()` runs. The batch defers the delivery until after the call, also when `render` is itself called inside a batch or a listener.
* **It drops everything pending for that listener**, the component's own write and any foreign change made before it in the same batch or drain. A listener that mirrors the observable must re-read the state it skipped (here, the component knows it, since it wrote it); one that only reacts to foreign changes loses those that coincided with its own write, which is what the flag idiom did as well.
* **On a derived value** `skipPending()` validates first; the baseline becomes the validated value, or, if the validation fails, the current version with the last good value.
* A delivery that is running when `skipPending()` is called does not move the baseline back (5.6, `max`).

It replaces the flag idiom, which breaks under queued delivery (8.5), and serves the ORM's refresh of a managed entity (14.2).

The phase 4 forms pilot reproduced the four guards of `scalajs-ui`'s forms with the flag and with their replacement, on all four targets **[V]** (E-P39, `docs/phase4/report.md`). There are three kinds of guard, each with its own replacement:

| Guard in `scalajs-ui` | Kind | What the flag does under queued delivery | Replacement |
|---|---|---|---|
| `Control.renderingErrors` | own-write filter | a validation inside a batch or a listener is taken as an external error, and stays after a reset | `skipPending()` after the own write (this section) |
| `ComboBox.syncingValueAndSelection` | own-write filter whose echo is not idempotent | with multiple selection, loading `[c, d]` leaves only `[c]` selected | `skipPending()` in both directions; the display counter becomes a `computed` value |
| `ArrayForm.synchronizingControls` | cycle guard over an idempotent echo | nothing: the same result with and without it | none: equality ends the echo (6.3) |
| `MediaCodec.syncing` | cycle guard over a conversion that is not idempotent | the converted value comes back as a new instance; 9 conversions instead of 4 | `bindBidirectional` with the two conversions, which convert within the write and suppress the echo (9.2) |

### 10.5 Who holds whom

```text
source ──listener records──▶ listener closures ──▶ whatever they capture (views, components, entities)
source ──dependents────────▶ hot derived nodes ──▶ their listeners
cold derived node ──────────▶ its recorded dependencies   (one way: the sources do not know it)
bound target (cold) ────────▶ its source                   (one way)
bound target (hot)  ◀──────▶ its source
a ◀── bidirectional binding ──▶ b
```

The only references from a long-lived object to a short-lived one are listener records, the dependents of hot derived values, and bidirectional bindings, and each exists because of a registration that returned a subscription **[D]**. The leak rules of 17.3 follow.

### 10.6 No weak listeners

JavaFX lets bindings hold their listeners weakly. This framework does not **[D]** ADR-P06. The decisive reason is determinism: a listener that fires until the garbage collector happens to run makes behaviour depend on the collector, on every platform. A second reason is portability: `java.lang.ref.WeakReference` is not part of Scala.js's own library; it links only with the separate library `scalajs-weakreferences` and an ECMAScript 2021 target **[V]** (E-P2). Hot and cold derived nodes (5.3) give the leak freedom weak references were used for, without depending on the collector.

### 10.7 Derived values need no disposal

A computed value or a bound property becomes cold when its last observer closes and then holds no subscription. There is no `dispose` on derived values; there is nothing to forget **[D]**.

---

## 11. Batch update semantics

### 11.1 Is a batch needed?

Yes **[D]**. The JSON mapper writes many properties of an object graph and should notify once, after the graph is consistent (13); a UI that applies a form or a server snapshot should render once; an ORM refresh changes many properties at once (14); the Saga Engine applies a scene per tick and wants listeners at the tick boundary (2.5). Without a batch, every listener would run after every single write and would see intermediate states such as a new street with the old city.

### 11.2 Semantics

```scala
Property.batch {
  person.name.set("John")
  person.age.set(42)
  person.roles.add(admin)
}
```

**[D]** ADR-P08.

* `Property.batch(body)` runs `body` and returns its result. It is an `inline` method with an `inline` parameter, so a batch allocates no closure, which the Saga Engine's per-frame rule needs (2.5). While a batch is open on the thread, no listener runs, with one exception: the first call of an `observe` registered inside the batch (10.2).
* Mutations inside the batch take effect at once and are visible to the code of the batch, including reads of derived values, which validate against the current state. Bidirectional partners follow within each write (9.2). The intermediate states are visible to the batch's own code and to nothing else, because no listener runs.
* When the outermost batch ends, the queued observables are delivered as in section 8, before `batch` returns.

### 11.3 Coalescing

**[D]**

| Observable | Delivered once, for each listener, with |
|---|---|
| Scalar | `(value at the listener's baseline, value when the delivery began)`; nothing to change listeners if equal |
| List | all steps after the listener's baseline, in order (7.3) |
| Set, map | the net change after the listener's baseline (7.5, 7.6) |
| Derived value | its validated value, if it differs from the listener's baseline |

### 11.4 Ordering, nesting, reentrancy

**[D]**

* Observables are delivered in the order of 8.3: sources by their first effective mutation in the batch, then derived values.
* Nested batches are flattened: only the end of the outermost batch drains.
* A batch opened inside a listener is part of the running drain: its mutations are queued and delivered by that drain, not at the batch's end.
* The body of a batch runs no listener, so it cannot be re-entered by one.

### 11.5 Exceptions

If the body throws a non-fatal throwable, the batch delivers the queued changes and then throws the carrier selected by 8.7. If a listener's failure is the carrier, the body's throwable is attached as suppressed (Q-P37). A fatal error from the body resets the context and propagates immediately. The changes keep their records and are delivered with the next change that reaches them (8.6). Nothing is rolled back **[D]**.

### 11.6 Notification batching is not a transaction

| | Notification batch (this framework) | Transaction (not this framework) |
|---|---|---|
| Purpose | fewer, consistent notifications | all or nothing |
| Visibility of intermediate state | to the batch's own code | isolated |
| On exception | changes stay and are delivered | changes undone |
| Who provides it | `Property.batch` | the consumer: the JSON mapper validates before it writes (13.3); the ORM's transaction covers the database, not the objects in memory |

A rollback of in-memory objects would need an undo log of every mutation, also of mutations made by listeners, which may have side effects outside the properties (a DOM node, a socket message) that no log can undo. The change events of section 8 carry enough information for a consumer to build an undo log for its own scope (an editor's undo stack); the core offers none **[D]** (alternative 18.6).

### 11.7 Threads

A batch belongs to the thread that opened it and must end on it; the body is synchronous. A batch cannot span an asynchronous boundary (`Future`, a JavaScript promise, a virtual-thread hand-off): code after the boundary runs outside the batch **[D]**.

---

## 12. Reflection integration

### 12.1 Who is responsible for what

| Layer | Responsible for | Not responsible for |
|---|---|---|
| **1. Scala EE Reflection** | Members as written: name, kind (`Val`, `Var`, `LazyVal`, `Def`), declared type with type arguments, readability and writability *of the member*, annotations with site and provenance, the getter and setter dispatch, base types | Any knowledge of property types (G9, Refl. 2.1) |
| **2. Property core** | Observable state, its events, bindings and batches; erasure-safe run-time operations on instances (`get`, `set`, collection operations through `Property[Any]`, `ListProperty[Any]`, …) | Metadata, names, annotations, logical types |
| **3. Property resolution engine** | Turning members into logical properties: recognising the core's types, the logical value, element, key and value types, static logical writability, instance access, dynamic state (`isBound`); the resolution of canonical paths, which the path artifact defines (section 23) | Policy: names, inclusion, null handling, matching keys, cascades, access rules, SQL aliases |
| **4. Consumer policies** | JSON naming and null rules, ORM mapping and dirty tracking, validation rules, UI pairing, access (the Property Policy, 23.5) | Recognising property types themselves (they ask the engine) |

Layers 1 and 2 do not know each other; 3 knows both; 4 knows 2 and 3. There is no cycle (3.2) **[D]** ADR-P10.

### 12.2 What Reflection reports today

The probe E-P4 described a class with every kind of property member through the published plugin `sbt-scala-ee-reflection` 0.1.0-SNAPSHOT, the property types coming from a module built without the plugin, as the core will be **[V]** (E-P4). Its lines, identical on the JVM and in a native image built with `--exact-reachability-metadata`:

| Member | Reflection: declared type | kind | member writable | annotations | Logical property: the classification of 12.3, as the probe computed it |
|---|---|---|---|---|---|
| `@Label("Name") val name = Property[String]("")` | `Property[String]` | Val | false | `Label@Field` | scalar `String`, writable |
| `val age = Property[Int](0)` | `Property[Int]` | Val | false | | scalar `Int`, writable |
| `var nick: Property[String]` | `Property[String]` | Var | true | | scalar `String`, writable |
| `val alias: Name` (`type Name = Property[String]`) | `Property[String]` (dealiased) | Val | false | | scalar `String`, writable |
| `val maybe = Property[Option[String]](None)` | `Property[Option[String]]` | Val | false | | scalar `Option[String]`, writable |
| `val home = Property[Address](Address())` | `Property[Address]` | Val | false | | scalar `Address`, writable |
| `val fullName = computed(...)` | `ReadOnlyProperty[String]` | Val | false | | scalar `String`, read-only |
| `val counter = Counter()` (a user subtype of `ReadOnlyProperty[Int]`, possible only with the probe's open stand-in; ADR-P02 forbids it) | `Counter` | Val | false | | scalar `Int`, read-only, found through `Counter`'s base types (the route an open hierarchy would need; under ADR-P02 the recognition table of 12.3 is complete without it) |
| `val addresses = ListProperty[Address]()` | `ListProperty[Address]` | Val | false | | list of `Address`, writable |
| `val roles = SetProperty[Role]()` | `SetProperty[Role]` | Val | false | | set of `Role`, writable |
| `val scores = MapProperty[String, Int]()` | `MapProperty[String, Int]` | Val | false | | map `String` → `Int`, writable |
| `var plain: Int` | `Int` | Var | true | | plain `Int`, writable |
| `def display: String` | `String` | Def | false | | plain `String`, read-only |

Further lines of the probe **[V]** (E-P4): the member's getter returns the object's own `Property` instance (`eq` holds), and a write through that instance is seen by the object, so identity is kept; the typed annotation instance is available (`annotation[Label]` gives `Some(Name)`); `typed[Property[String]]` succeeds on the member and `typed[String]` does not, since the member's type is the holder's; the member's `runtimeClass` is the erased holder class, and Reflection offers no run-time class for the type argument (RR-P2).

With `reflectionScope := Annotated` and `@reflect` on `Person`, Reflection describes `Person` and the classes its signatures reach through type arguments (`Address`, `Role`, `Counter`) and leaves out the unreferenced `Unrelated` (R122) **[V]** (E-P4). So the brief's `@reflect class Person` is right exactly in that scope; in the default scope `All` it changes nothing. The meaning of `@reflect` on a class that is not an annotation class awaits the owner's confirmation in Reflection (its Q-38) **[V]** (E-P8). The property types themselves need no descriptor: recognition uses their `SymbolId`s only.

**Result:** Reflection needs no change for the resolution engine on the JVM and in a native image **[V]** (E-P4).

### 12.3 Recognition

The engine recognises a member by the type constructor of its declared type (after Reflection's dealiasing), from a closed table **[D]**:

| Constructor `SymbolId` | Logical kind | Logical type(s) | Static writability |
|---|---|---|---|
| `com/anjunar/scalaee/property/ReadOnlyProperty#` | scalar | argument 0 | read-only |
| `…/Property#` | scalar | argument 0 | writable |
| `…/ReadOnlyListProperty#`, `…/ListProperty#` | list | element: argument 0 | read-only, writable |
| `…/ReadOnlySetProperty#`, `…/SetProperty#` | set | element: argument 0 | read-only, writable |
| `…/ReadOnlyMapProperty#`, `…/MapProperty#` | map | key, value: arguments 0, 1 | read-only, writable |
| anything else | plain | the declared type | the member's `isWritable` |

* The core's hierarchy is closed (ADR-P02), so no other class can be a property and the table is complete. The probe also showed the route a later, open hierarchy would need: the base types of a *described* subtype yield `ReadOnlyProperty[Int]` for `Counter` **[V]** (E-P4); for an undescribed subtype it would need Reflection's `typeInfo` and skeletons (Refl. 6.5, phase 4).
* Members whose declared type merely *contains* a property are plain: `Option[Property[T]]`, `List[Property[T]]`, `Property[T] | Null`, an intersection, an opaque type over a property. The engine reports them as plain, never guesses, and its `describe` output says so **[U]** at first.
* Reflection describes public members, and private ones only with `derives PrivateAccess` (Refl. ADR-027). Without it, the idiom `private val _total = Property(0); val total: ReadOnlyProperty[Int] = _total` yields one logical read-only property `total` **[D]**. With it, both members are listed: `_total` as a writable property whose `visibility` is `Private`, which `describe` prints. Whether a consumer includes non-public members is its policy; the mapper's recommended default leaves them out (13.4) **[D]** (Q-P45; phase 3 review, F7).
* **Generic classes.** In `class Box[T] { val value = Property[T](…) }` the declared type is `Property[T]` with `T` a type parameter; seen from `final class IntBox extends Box[Int]`, Reflection substitutes it to `Property[Int]` (Refl. 7.3). The engine reports the logical type as Reflection gives it, a `Type.Param` on `Box` itself and `Int` on `IntBox` **[D]**. `resolve[Box[Int]]` gives the model of the applied type: every member type with `Box`'s type parameters replaced by the token's arguments (Reflection's `Type.substitute`), so `value` is a scalar `Int` and `set` checks it as one; the model is cached per applied type and names its `typeArguments`. `resolve(descriptor)` and a token without arguments give the class's own model **[D]** (Q-P43; phase 3 review, F4).
* **Wildcard arguments.** A writable holder type with a wildcard argument (`Property[?]`, `ListProperty[? <: Animal]`, or a Java raw `Property`, which Reflection reports as `Property[?]`) is read-only. Its `set` takes a captured type, so the declared type admits no write, and treating it as writable would be the downcast that rule 3 of 12.4 rejects **[D]** (Q-P42; phase 3 review, F3).
* **Holders of holders.** `Property[Property[Int]]` is a scalar whose logical type is `Property[Int]`; the engine does not unwrap recursively, and what a consumer does with a holder as a value is its policy **[D]**.
* **Holders returned by a `def`.** `def label = computed { … }` is a member of kind `Def` whose declared type is a holder, but every read creates a new holder: a listener registered on one is attached to an object nobody else sees. The engine classifies it by its type and marks it `isStable = false` (only `Val`, `LazyVal` and `Var` members are stable, and of Java members a `JavaField`; a `JavaBean` getter and a `JavaRecordComponent` accessor are methods that may compute, so they are not); a consumer reads its value but must not register on it **[D]** (Q-P31; the Java kinds from phase 3).
* **Replaceable holders.** `isStable` says that the engine reads the same holder on every read. The application can still assign a `var` or a non-final Java field another holder (the member is writable), which the engine never does (12.4 rule 2); listeners registered on the old holder do not follow. The reason line marks such a member *replaceable*, and a consumer that keeps listeners on it re-registers when the application replaces the holder **[D]** (Q-P44; phase 3 review, F6).
* **Annotated types.** A type annotation at the top of the declared type (`Property[Int] @unchecked`) or of a type argument does not change what the type is; the engine looks through it, recursively, for the classification and for the value check **[V]** (E-P44). Reflection reports annotated types as `Type.Annotated` from its snapshot of 2026-12-04 on (built from its commit 0edbb13, Refl. 6.3); its snapshot of 2026-12-03 converted them to `Type.Unsupported`, which made such a member plain and left an annotated argument unchecked (phase 3 review, F1; A-P7). A type Reflection does not model is plain, with a reason that says so. Any other type that merely contains a holder stays plain (phase 3).
* **Singleton types and `Observable`.** `val same: name.type = name` and a member declared with the core's `Observable` are plain, each with a reason of its own: the first one's holder is classified where it is declared, the second has no value (phase 3 review, F10).

### 12.4 Logical model

```scala
package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.reflection.{Property as MemberProperty, *}
import com.anjunar.scalaee.property.*

/** Resolves and caches logical models. Holds no application objects; one per consumer, or shared: immutable results. */
final class PropertyResolver:
  def resolve[T](descriptor: ClassDescriptor[T]): PropertyModel[T]
  def resolve[T](using TypeToken[T]): PropertyModel[T]

final class PropertyModel[T](val descriptor: ClassDescriptor[T], val typeArguments: Seq[Type], val properties: Seq[LogicalProperty[T]]):
  def property(name: String): Option[LogicalProperty[T]]
  def describe: String                                    // one line per member: how it was classified, and why

sealed trait LogicalProperty[T]:
  def name: String
  def member: MemberProperty[T, ?]                       // Reflection's member
  def declaredType: Type                                 // Property[String]; with an applied token's arguments (Q-P43)
  def annotations: Seq[Annotation]                       // the member's effective annotations (Refl. 8.7)
  def isReadable: Boolean                                // the member's isReadable (Refl. 7.3): a getter exists
  def visibility: Visibility                             // Public, or Private/Protected with PrivateAccess (Q-P45)
  def isWritable: Boolean                                // static logical writability (below)
  def isStable: Boolean                                  // a val, lazy val, var or Java field: the same holder on every read (12.3)
  def reason: String                                     // why it was classified so; "replaceable" for a var holder (Q-P44)

object LogicalProperty:
  final class Plain[T](...) extends LogicalProperty[T]:
    def valueType: Type
    def get(target: T): Any
    def set(target: T, value: Any): Unit                 // through the member's setter; only if isWritable

  final class Scalar[T](...) extends LogicalProperty[T]:
    def valueType: Type                                  // String
    def instance(target: T): ReadOnlyProperty[Any]       // the object's own property
    def writable(target: T): Option[Property[Any]]       // Some only if isWritable
    def get(target: T): Any                              // instance(target).get
    def set(target: T, value: Any): Unit                 // validates what it can (below), then writes the instance
    def isBound(target: T): Boolean                      // dynamic: a bound property refuses writes

  final class ListOf[T](...) extends LogicalProperty[T]:
    def elementType: Type
    def instance(target: T): ReadOnlyListProperty[Any]
    def writable(target: T): Option[ListProperty[Any]]

  final class SetOf[T](...) extends LogicalProperty[T]:
    def elementType: Type
    def instance(target: T): ReadOnlySetProperty[Any]
    def writable(target: T): Option[SetProperty[Any]]

  final class MapOf[T](...) extends LogicalProperty[T]:
    def keyType: Type
    def valueType: Type
    def instance(target: T): ReadOnlyMapProperty[Any, Any]
    def writable(target: T): Option[MapProperty[Any, Any]]
```

**Writability [D].** A logical property is writable when its declared type is one of the writable holder types, or, for a plain member, when Reflection reports the member writable. Three rules:

1. A `val` holding a `Property` is a writable logical property; the member's read-only status concerns replacing the holder, which no consumer should do (brief 9).
2. A `var` holding a `Property` is also writable through the holder; the engine never assigns the `var`, so identity, listeners and bindings survive. A consumer that wants to replace holders must say so in its own policy.
3. Writability is decided by the declared type, never by the run-time class: a member declared `ReadOnlyProperty[Int]` stays read-only even though its instance is a `Property[Int]`. A downcast would break the author's encapsulation.

On top comes the dynamic state: a writable scalar whose instance is bound refuses writes (`isBound`), and the consumer's policy decides whether that is skipped, reported or an error (13.4). `isBound` is false for a read-only logical property, whose instance the engine never treats as writable (rule 3). `set` on a read-only logical property, scalar or plain, throws `UnsupportedOperationException`; `instance(target)` of a member that holds `null` (read during construction) throws `IllegalStateException` naming the member (phase 3). `set`, plain or scalar, reports an argument of the wrong class, the value or the target, as `IllegalArgumentException`, with Reflection's `ArgumentTypeException` as its cause where Reflection's dispatcher found it; the read methods (`get`, `instance`, `writable`, `isBound`) pass that `ArgumentTypeException` through for a target of the wrong class (phase 3 review, F12).

**Values through erased types.** `writable(target).get.set(value)` stores whatever it is given: after erasure nothing checks that `value` is a `String`. `Scalar.set` validates where it can, against the run-time classes of primitive types and their Java boxes (every numeric holder declared in Java is `Property<Integer>` or similar), `String`, the core's holder types (a holder as a value, checked by its class) and described classes, and throws `IllegalArgumentException` for a value of the wrong class; it leaves the rest to the consumer, who produced the value from `valueType` (RR-P2). A consumer that writes through `writable(target)` directly bypasses that check **[D]**. `null` passes where the type admits it (6.5) and fails for a primitive type and for a value class. The checks are the platform's own: on Scala.js every number is one JavaScript number, so a number passes the check of every numeric type but `Long` whose range holds it (`2.0` and a `Short` for an `Int`, `1` for a `Byte`, `2.5` for a `Float`), and fails it on the JVM, where reading it back would fail; the conformance suite pins both (E-P44; phase 3 review, F9). A described class is checked by its erasure through the descriptor's `isInstance`; type arguments stay unchecked (RR-P2) (phase 3).

**Readability.** A member is readable when Reflection could generate its getter (`isReadable`, Refl. 7.3); an unreadable member, whose type is outside Reflection's renderable subset, is reported as such and is never classified as a holder, since its instance cannot be obtained **[D]**. The engine checks readability before anything else; a member of a context function type is the case Reflection reports today (Refl. R112) **[V]** (E-P33).

**Caching and threads.** Models are immutable and cached per descriptor and applied type in the resolver (Q-P43); the cache holds metadata only, never application objects, and is bounded by the number of described classes and the applied types a program resolves. A resolver is safe to share between threads, as Reflection's registry is (Refl. 9.7); the instances it hands out follow section 16 **[D]**.

### 12.5 Annotations on property members

Annotations written on a property-holding `val` are the member's, with site `Field` (or `Getter` without storage), inherited along the override chain (Refl. 8.4, 8.7) **[V]** (E-P4). Validation reads `@NotBlank val name = Property("")` through `LogicalProperty.annotations`; the JSON mapper reads its naming annotations the same way. The core defines no annotation **[D]** ADR-P11: anything an annotation could say (a name, a constraint, an exclusion) is a consumer's policy, and an annotation in the core would make it a metadata framework.

### 12.6 The name `Property`

Reflection's member descriptor and this framework's holder are both called `Property`. With both packages imported by wildcard, every use of the simple name is ambiguous; the probe imports Reflection's under another name (`import com.anjunar.scalaee.reflection.{Property as MemberProperty, *}`) **[V]** (E-P4). The existing JSON mapper adds a third `Property`, with `ListProperty` and `SetProperty` (2.3). Only framework code that uses both packages meets the clash; domain code imports only the core. Q-P2 asks the owner whether to keep it so, or to rename Reflection's descriptor before Reflection's API freeze (its phase 6).

### 12.7 Requirements on Reflection

| Id | Requirement | Priority |
|---|---|---|
| RR-P1 | Scala.js support of the registry, descriptors, members and annotations, before Reflection 1.0, so that the resolution engine runs in the browser, where forms and the JSON layer of `scalajs-ui` need it. The link check of Reflection's phase 3 already runs the AP0 registry dump on Node.js identically (Refl. 13.7, E-42 there). Accepted by Reflection: on the owner's decision on Q-P11 it supports its core on Scala.js before 1.0, in a work package that runs before its phase 4 (Refl. N6, 13.7; E-P14) | high, for the UI (Q-P11); met by the published snapshot of 2026-12-03 (`_sjs1` api and runtime): the engine runs on Node.js identically **[V]** (E-P33). The plugin of that snapshot put the runtime in `Runtime` on Scala.js, so a consumer's Scala.js build had to add it to `Compile` (E-P37); the plugin republished on 2026-12-04 from Reflection's commit 0edbb13 does it itself, and the line is gone **[V]** (E-P45) |
| RR-P2 | The run-time class of a member type's type arguments, or a mapping from `Type` to the run-time class for described and standard classes, so that the engine can validate a value written through an erased holder | low; consumers can validate themselves |
| RR-P3 | Keep `Property.tpe` "as seen from the descriptor" with type arguments, `kind`, the `Val`/`Var` distinction and field-site annotations stable through Reflection's API freeze: the engine relies on them | constraint on later changes |
| RR-P4 | The decision on the shared name `Property` (Q-P2). This framework keeps `Property` for its holder (Q-P2, decided 2026-12-03); whether Reflection renames its member descriptor is Reflection's decision, to be asked of its owner session | before Reflection's API freeze |

CDI's RR-5 (traits and stereotyped classes not described under `reflectionScope := Annotated`) applies here too: a trait that declares property members must be described or flattened into its described subclasses for its members to appear; flattening already covers the common case (Refl. 7.4) **[V]** (E-P9, E-P8).

### 12.8 Properties behind CDI proxies

A normal-scoped CDI bean is reached through a JDK interface proxy over its traits; a `val name: Property[String]` declared in such a trait is read through the proxy and resolved on the current target on every call (CDI 9, Refl. 11.5) **[V]** (E-P9). The returned `Property` is the target's own instance, not a proxy: a listener registered on it stays attached to that instance, also after the context has moved on to another target (a new request). Consumers that listen to properties of contextual beans must register per target and close their subscriptions when the context ends, for example in the bean's `@PreDestroy` **[D]**.

### 12.9 Validation and UI binding

* **Validation** resolves the model, reads constraint annotations from `LogicalProperty.annotations`, validates `get` values, and for live validation subscribes `onChange` on the instances. Error messages per field can themselves be properties (`ListProperty[String]`), as the forms of `scalajs-ui` do today **[V]** (E-P6) **[D]**.
* **UI binding** pairs a control's value property with a model's logical property by name through the resolution engine, and binds them with `bindBidirectional` and a conversion where the types differ. This replaces the string comparison with `"ui.core.state.Property"` and the binding of erased `Property[Any]` pairs without conversion in `scalajs-ui` (2.2) **[D]**. On the JVM, the JavaFX bridge of section 24 presents single observables to JavaFX's controls; it pairs nothing by name, and a binding by name for JavaFX can be built on the bridge and the engine **[D]** (ADR-P14).

---

## 13. JSON Mapper integration

### 13.1 Division of labour

The core provides holders, change events, `setAll`, `Property.batch` and binding state; the resolution engine provides logical properties; the JSON mapper owns every JSON concept: names, inclusion rules, projections, schemas, converters, null and absence rules, the matching of incoming objects to existing ones, the `EntityLoader`, error collection **[R]** (brief 10) **[D]**. Nothing in the core or the engine mentions JSON.

### 13.2 Serialisation

```scala
final class Person:
  val name  = Property("John")
  val roles = SetProperty(Role.Admin)
  val label = computed { name().toUpperCase }
```

```json
{ "name": "John", "roles": ["Admin"], "label": "JOHN" }
```

For every logical property admitted by its policy, the mapper writes the logical value: a scalar's `get`, a collection's elements through `iterator`, a map's entries; it never writes the holder's structure. A computed, read-only property is serialised like any other; whether to include read-only properties is the mapper's policy **[D]**.

### 13.3 Deserialisation into existing objects

The existing mapper's two phases (2.3) fit the core unchanged, with one batch around the second **[D]**:

```text
phase 1 (no mutation): walk the JSON, resolve logical properties, decode values, match nested objects and collection
                       elements to existing ones, validate; collect errors; record write actions
phase 2 (only without errors):
    Property.batch {
      for each recorded action:
        scalar:  property.set(target, value)                    // equal value: no change, no event
        list:    property.writable(target).get.setAll(elements) // the few steps of 7.4
        set:     ….setAll(elements)
        map:     per key put / remove, or setAll(entries)
        nested:  merge recursively into the existing object (identity kept), or set a new one (13.6)
    }                                                            // listeners run once, after the whole graph is written
```

What this gives:

* **Identity** of every holder and collection is kept: the mapper writes *into* the instances, so listeners, bindings and the UI's references survive.
* **No spurious events**: unchanged values are suppressed by equality, unchanged list elements by `setAll`. Today every setter fires (2.3).
* **One coalesced notification per property**, after the graph is consistent, in a deterministic order.
* **No rollback needed**: phase 1 validates everything before phase 2 writes, including the conditions under which a write would throw (`isWritable`, `isBound`, the value's class), which the engine exposes. Listeners do not run inside the batch, so a listener's exception cannot interrupt phase 2; it surfaces when the batch ends, after every write was made and delivered (11.5). A bidirectional conversion that fails in phase 2 is collected the same way (9.2).

### 13.4 Read-only, bound, missing and null

The cases, with the recommended defaults for the mapper's policy; each one is the mapper's decision **[P]**:

| Incoming | Logical property | Recommended default |
|---|---|---|
| Key missing | any | leave unchanged (merge semantics, as today) |
| Value | writable scalar | `set` |
| Value | read-only (declared `ReadOnly…`, computed) | ignore, or an error in strict mode |
| Value | writable but bound (`isBound`) | ignore with a diagnostic, or an error in strict mode; never unbind |
| Value | bidirectionally bound | `set`: the binding propagates, which is the point of binding a form to a model |
| `null` | `Property[Option[T]]` | `None` |
| `null` | `Property[T]`, `T` a reference type | an error (Scala EE avoids `null`, Refl. G1); a lenient policy may store `null` |
| `null` | list, set or map | clear, or an error; never `addAll(null)` (today a `NullPointerException`, 2.3) |
| Value of the wrong type | any | an error from phase 1, with the path |
| any | non-public (`visibility` not `Public`; only a class that derives `PrivateAccess` has such members) | not part of the document: neither written nor read; the class author's public view is the property (12.3, Q-P45) |

### 13.5 Collection reconciliation

For a list of objects the mapper (1) matches each incoming element to an existing one by its policy (an id, a key, the position), (2) merges matched elements in place recursively, (3) creates or loads unmatched ones, (4) computes the resulting sequence and calls `setAll(sequence)` once. Because the sequence consists mostly of the existing elements, `setAll` reports only real insertions, removals and replacements (7.4). Elements that are merged in place report their own changes as their own properties' events, not as list steps (7.3). For sets the same with `SetProperty.setAll` (net change); for maps per key **[D]**.

### 13.6 Nested objects

`val home = Property[Address](…)` admits two policies, chosen by the mapper (for example by whether the incoming object carries the id of the current one):

* **merge**: write into the current `Address` recursively; `home` itself does not change and reports nothing; `home.get.street` reports;
* **replace**: create or load another `Address` and `set` it; `home` reports `(old, new)`.

`val home: Address` without a holder is a plain member; it can only be merged into **[D]**.

### 13.7 Schemas and projections

The logical type of every property (`valueType`, `elementType`, `keyType`) comes from the engine and feeds JSON Schema export and projections exactly as the declared type does today. Typed projections (`Projection[Person]` selecting `_.name`) select members, and the engine maps them to logical properties **[D]**. With section 23 they select canonical paths of any depth (`_.home.get.street`, `_.addresses.each.city`; several at once through `PropertyPath.all`), and the mapper asks the Property Policy by the path of the type it is at (23.5, 23.7) **[P]**, the mapper's design.

### 13.8 What the mapper must not do

Replace a holder instance (it would drop listeners and bindings), downcast a read-only declared holder, call `unbind`, or depend on the core's internal package. The resolution engine gives it everything else **[D]**.

---

## 14. ORM integration

### 14.1 Division of labour

The core provides change events, batches and identity-preserving collections; the ORM owns entity identity, relationship ownership, cascading, lazy loading, flushing, transactions and dirty-tracking policy **[R]** (brief 11). Lazy loading in Scala EE is planned through explicit references, not proxies (Refl. 2.3, 11.1), so a `ListProperty` of entities is a plain list property whose contents the ORM loads: at once, or on the first access, through a loader it sets with `unload` during hydration or after a refresh (7.9, Q-P70) **[D]**. From 1.1 the ORM also sets a containment hook on each owned holder, with which it keeps the owned entities' `@Owner` members right inside the mutating call (7.10, the ORM's XR-O5 and 14.3) **[P]** (Q-P71).

### 14.2 Hydration

A freshly constructed entity has no listeners, so hydrating it through the resolution engine (`writable(entity).get.set(column)`, `setAll(rows)`) notifies nobody and costs only the writes. The ORM registers its own listeners after hydration. No suppression mechanism is needed **[D]** ADR-P12.

Re-hydrating a *managed* entity that a UI observes (refresh, a reload after a concurrent update) is different: the UI must see the new values, and the ORM must not record them as dirty. The ORM writes the refreshed values inside a batch and, still inside it, calls `skipPending()` on its own tracking subscriptions of the properties the refresh writes, and of no other (10.4): `Property.batch { refresh(entity, columns); for c <- columns do tracking(c).skipPending() }`; or it closes those subscriptions before the refresh and registers them again after it. The ORM therefore keeps one tracking subscription per property, not one group per entity, and resets its snapshot of the refreshed properties only. Changes made to a refreshed property before the refresh in the same batch are dropped for the tracker too, which is right, since the refresh overwrote them; unflushed changes of the properties the refresh does not write stay tracked and are flushed. Skipping the whole entity would lose them: the entity keeps the new value in memory, the flush sends nothing and the database keeps the old one **[D]** (Q-P46; phase 4 review F1). A flag of the ORM set around the refresh does not work: inside a batch or a listener the ORM's listener runs after the flag is cleared (8.5). A core switch that silenced all listeners would also silence the UI **[D]**. The phase 4 ORM pilot shows it: a flagged refresh inside a batch or run from a listener makes the Change strategy record the refreshed columns as dirty and flush three `UPDATE`s whose optimistic checks compare with the values before the refresh; with `skipPending()`, and with either kind of refresh at top level, the tracker learns nothing and the flush is empty, while the UI sees the new values in each case **[V]** (E-P39). After the review a refresh from a listener is covered too, with the same result as inside a batch, and a refresh of one column after local changes of another column and of a collection flushes those changes under all three strategies, at top level and in a batch **[V]** (E-P46).

A collection that loads on access (7.9) is hydrated by `unload(loader)` while it is empty and nobody observes it. A
refresh can make it not loaded again, also while a UI observes it: `if c.isLoaded then c.clear(); c.unload(loader)`,
inside the refresh's batch. The UI sees the collection emptied, and at its next access the loaded elements, since a
`fill` is an ordinary write. A loader that must keep the load from its own tracking fills the same way the refresh
writes: `Property.batch { c.fill(rows); tracking(c).skipPending() }` (10.4) **[D]** (Q-P70).

### 14.3 Scalar dirty tracking

Three strategies, all possible on the core, chosen by the ORM **[D]**:

| Strategy | Listener | What the ORM learns | Fits |
|---|---|---|---|
| Invalidation | `onInvalidate` per property | that the property was written effectively; the ORM compares with its loaded snapshot at flush | the simplest; no old values kept |
| Change | `onChange` per property | the first old value (the loaded one) and the current value | minimal `UPDATE` statements, optimistic checks on columns |
| Snapshot | none | nothing until flush; the ORM compares every managed property with its snapshot | no registrations at all; costs a comparison per property at flush |

A property written to a value and back within a transaction ends equal to its snapshot; the invalidation strategy sees a write, the change strategy sees no net change if both happened in one batch, and the snapshot strategy sees nothing. Comparing with the snapshot at flush gives the same result for all three.

### 14.4 Collection dirty tracking

A list property's steps tell the ORM which elements were inserted and removed and where (7.3; `netRemoved` for orphan removal), and `Moved` and `Permuted` tell it which positions of an ordered collection changed; set and map changes give the net added and removed elements or entries. Changes *inside* an element entity are that entity's own property changes, tracked by its own listeners: a collection never reports them (7.3). This is the distinction the brief asks for between structural changes and changes within elements **[D]**.

### 14.5 Identity, bulk updates, lifecycle, threads

* **Identity.** The ORM never replaces a collection holder: it loads into it (`setAll`, or `fill` from a loader for a collection that is not loaded, 7.9), so the entity's references, the UI's subscriptions and any binding survive.
* **Bulk updates.** A bulk operation of the application runs in `Property.batch`; the ORM's listeners receive one coalesced change per property and collection.
* **Listener registration and disposal.** The ORM registers per managed entity and keeps the subscriptions in a `Subscriptions` of its persistence context, closed when the entity is detached or the context ends. Memory per registration is not a criterion (E-P11); leaks are prevented by closing (10.5).
* **Threads.** A persistence context and its managed entities are used by one thread at a time (section 16), which is the norm for persistence contexts.
* **Queries and fetch plans.** The ORM's draft 0.2 names columns and fetch paths through alias instances of the entity class (ORM 7). Section 23 offers canonical paths instead: queries through the capture protocol and fetch plans through selectors, with no entity constructed and no value readable. Adopting them reverses the ORM draft's decision 6, which is the ORM's to take (23.7, Q-P54) **[P]**.

---

## 15. Platform compatibility

### 15.1 Targets

| Target | Core | Resolution engine | Status of the claim |
|---|---|---|---|
| JVM (HotSpot, JDK 25) | yes | yes | **[R]** brief 3 |
| GraalVM native image (25.3) | yes, without any reachability metadata | yes, with Reflection's metadata | **[R]**; the platform facts **[V]** (E-P2), the engine's path **[V]** (E-P4) |
| Scala.js (1.22 or later; the experiments ran on 1.22.0) | yes | yes, since phase 3 (RR-P1, E-P33) | **[R]** brief 3; the platform facts **[V]** (E-P2) |
| Scala Native (0.5.12 or later) | linked in a check | linked, run and compared with the golden files, with the path artifact, since phase 6; no support promise | **[D]** (Q-P14, extended by Q-P57); the platform facts **[V]** (E-P2) |

### 15.2 What the shared code may use

Verified on all four platforms by E-P2 **[V]**: `java.lang.ThreadLocal`, `Throwable.addSuppressed`, `scala.util.control.NonFatal`, `System.identityHashCode`, `scala.collection.mutable.ArrayBuffer`, `LinkedHashSet` and `LinkedHashMap` (insertion order, also after a key is removed and added again), context functions and `@implicitNotFound`.

Forbidden in the core **[D]**, checked by a bytecode scan on the JVM and by linking on Scala.js (22.4):

* `java.lang.ref.*`: `WeakReference` is not part of Scala.js's own library and does not link on Scala.js 1.22.0 or 1.23.0 without the separate library `scalajs-weakreferences` and an ECMAScript 2021 target **[V]** (E-P2); and weak listeners would make behaviour depend on the garbage collector (10.6).
* `java.lang.reflect.*`, `Class.forName`, `ServiceLoader`, any class-path or file access: not needed, and forbidden by the family (Refl. ADR-007).
* `synchronized`, `java.util.concurrent.locks`, atomics on the write path: the core is not thread-safe by design (section 16).
* Hash-ordered iteration where order is observable (7.2, E-P2).
* `lazy val` (Refl. 13.1, rule 2).
* `scala.scalajs.js.*` in shared code: the existing `ListProperty` put `js.Array` into its API, which made it Scala.js-only (2.2).

### 15.3 Platform differences the semantics hide

| Difference | Where it would show | How the semantics hide it |
|---|---|---|
| `==` on boxed `NaN` depends on box identity: false on HotSpot, true in a native image and on Scala Native | equality of writes | `Equality.natural` (6.2) **[V]** (E-P2) |
| `equals` across numeric types is true on Scala.js only | equality of `Property[Any]` writes | `Equality.natural` uses `==` (6.2) **[V]** (E-P2) |
| Hash order of identity-hashed objects differs between platforms and with unrelated program details | set and map iteration, event order | insertion-ordered storage (7.2) **[V]** (E-P2) |
| `NaN` inside containers (`Some(NaN)`, `List(NaN)`) and `NaN` as a set element or map key: equal in a native image and on Scala Native, unequal on HotSpot and Scala.js | equality of such values, set and map membership | not hidden: **[U]** (6.2) **[V]** (E-P2, NaN containers) |
| A stack overflow is a fatal `StackOverflowError` on the JVM and an ordinary JavaScript exception on Scala.js | a listener or body that recurses without end | the JVM resets the drain, Scala.js collects the failure (8.7); both end with an exception from the writer **[D]** |
| No weak references in Scala.js's own library | weak listeners | none are used (10.6) **[V]** (E-P2) |
| Scala.js does not check casts in `fullLinkJS` (Refl. 13.7) | a wrong value written through an erased holder | the engine validates what it can (12.4); the error surfaces at the reader on Scala.js, as a `ClassCastException` on the JVM |
| One thread on Scala.js | confinement | trivially satisfied; the thread-local is a field (5.2) |

### 15.4 Native image

The core uses no reflection, no resources and no class loading by name, so a native image needs no metadata for it **[V]** for the platform facts (E-P2, built with `--exact-reachability-metadata`). The resolution engine uses Reflection's public API only; Reflection's metadata is found as Reflection documents (Refl. 13.2) **[V]** (E-P4). Build-time initialisation of the core's classes is possible but not needed: the core has no static state except the thread-local's declaration **[D]**.

---

## 16. Concurrency model

### 16.1 Decision

**[D]** ADR-P09. Properties are **thread-confined**: a connected set of properties (linked by listeners, bindings or computed dependencies) is used by one thread at a time. They are not internally thread-safe; there are no locks, no volatile fields and no atomics on the read and write paths. A graph may move to another thread when the program establishes a happens-before edge (an executor hand-off, a queue, a future's completion), as with any unsynchronised Scala collection.

Why not internal thread safety: (1) no consumer needs concurrent writers to one graph: UI code runs on its event loop, the Saga Engine's state on its game thread, a persistence context and a JSON mapping run on one request's thread (2.5, 14.5, 13); (2) synchronous delivery to listeners while holding a lock invites deadlocks and makes listener code run under a foreign lock; (3) atomic updates per property would not make multi-property invariants consistent, which needs a batch or a transaction anyway; (4) the cost would fall on every read and write, including the Saga Engine's ticks. External synchronisation remains possible: a lock that a consumer holds around all access to a graph, including batches, is correct; the core does not hold one.

### 16.2 What the per-thread context implies

The propagation context (5.2) is per thread, so a batch, a drain and their listeners run on one thread. Two consequences **[D]**: a write on thread B to a graph whose batch is open on thread A is a confinement violation (the write is delivered on B, outside A's batch); and listeners run on the writer's thread. A consumer that needs listener code on another thread (a UI thread, an actor) forwards from its listener. Detection of violations is not built into the core; an opt-in check in a test kit is Q-P15.

### 16.3 Environments

| Environment | Model |
|---|---|
| Server, request scope | One request's objects (a JSON mapping, a persistence context, a request-scoped bean) are confined to the request's thread, virtual or not. Thread-locals work per virtual thread. |
| Server, application scope | CDI shares application-scoped instances between threads and states no rule on their state (2.4). Mutable property graphs in such beans need confinement by the application: a single-threaded executor that owns the graph, or immutable snapshots published to readers (`Property[Snapshot]` updated on the owner thread and read through a safe publication of the snapshot by the consumer). The core gives no thread-safe variant **[D]**. |
| Asynchronous code | A batch or delivery never spans an asynchronous boundary (11.7). Code continued on another thread must establish happens-before, which every standard executor does. |
| Scala.js | One thread; the JavaScript event loop gives confinement for free. With WebAssembly and JSPI (direct style, Scala EE Servlet's Q-S1 and the ORM's Q-O5), a call can suspend its stack and let other turns run on the one thread before it returns: a suspension is an asynchronous boundary inside a call, and none may lie inside a batch, a delivery or the evaluation of a derived value, or the turns that run meanwhile write into the open batch and their listeners run when it ends (11.7; Scala EE Servlet's XR-S3, 19.5). The core detects none; `Property.inPropagation` tells code whether it runs there, so that a loader that may suspend can refuse (7.9; the ORM's XR-O2, 19.5). |
| Saga Engine | The game thread owns the state; worker threads hand over immutable values (2.5); properties live on the game thread; one batch per tick delivers at the tick boundary. |

---

## 17. Performance and memory budgets

### 17.1 What is budgeted

The owner decided that memory consumption is not a criterion (E-P11). This section therefore sets **no bytes-per-property budget**; it records the measured sizes as information, budgets time and allocation per operation, and keeps the rules that prevent leaks, because a leak is unbounded growth, not a constant cost **[D]** (E-P11, E-P13).

### 17.2 Measured facts (information)

On HotSpot 25.0.4.1, compressed references, measured with JOL **[V]** (E-P3):

| Object | Default object headers | Compact object headers (`-XX:+UseCompactObjectHeaders`) |
|---|---|---|
| A layout with two references (value and one more field) | 24 B | 16 B |
| A layout with three references | 24 B | 24 B |
| A boxed `Double` / a boxed `Integer` | 24 B / 16 B | 16 B / 16 B |
| The existing `scalajs-ui` `Property` layout with an empty value, deep | 176 B | 168 B |
| An empty `ArrayBuffer` (default), deep | 104 B | 104 B |
| An empty `LinkedHashSet`, `LinkedHashMap`, deep | 112 B | 112 B |
| A `Function2` lambda capturing one reference | 16 B | 16 B |

Allocation per write of a candidate write path (stored value, equality check, one direct listener call), after warm-up, 10,000,000 writes **[V]** (E-P3):

| Case | Allocated per write |
|---|---|
| `Property[Int]`, values in the `Integer` cache, with and without one listener | 0 B |
| `Property[String]`, one listener; also with an equal value (suppressed) | 0 B |
| `Property[Int]`, values outside the cache | 16 B (the box) |
| `Property[Double]` | 16 to 24 B (the box) |

On this candidate path the only allocation is the box of a primitive value, which the caller creates when it calls a generic method. Whether the full path of 5.5 (context, queue, marking, delivery) stays free of the core's own allocations was assumption A-P1; phase 1 measured 0 B per operation for B-P3 and B-P4 with the allocation profiler **[V]** (E-P18).

### 17.3 Budgets

Decided as written after the measurement of phase 5 **[D]** (Q-P49, under the owner's delegation, 2026-12-04; E-P47, E-P48), B-P12 with the allowance of Q-P55. Times are medians on HotSpot C2 after warm-up on the reference machine, measured with JMH before a release, not in CI. A native image built with profile-guided optimisation may take up to twice the value of a time budget (B-P1 to B-P5, B-P12, B-P13); that is not yet measured as budget evidence (Q-P55). A native image without a profile, a JVM with an AOT cache and Scala.js are measured and reported, not budgeted.

| Id | Operation | Budget |
|---|---|---|
| B-P1 | `get` on a source property | a field read: within 1 ns of a plain field read; no allocation; no context access |
| B-P2 | `set` on an unobserved property, effective or suppressed | ≤ 5 ns; 0 B allocated by the core; no context access |
| B-P3 | `set` with one change listener, outside a batch | ≤ 40 ns plus the listener; 0 B allocated by the core |
| B-P4 | `set` inside a batch of 1,000 writes to 1,000 observed properties, delivery included | ≤ 60 ns per write plus listeners; 0 B per write allocated by the core in the steady state |
| B-P5 | re-evaluation of a hot computed value with unchanged dependencies | ≤ 50 ns plus the body; 0 B for tracking |
| B-P6 | a list mutation with one change listener | one step object and the copy of the inserted or removed elements; O(k) for k elements, O(n) only where the operation is (insert in the middle, sort) |
| B-P7 | `setAll` of n elements | O(n) time and O(n) allocation |
| B-P8 | registering and closing a listener with l listeners present | O(l) (copy-on-write) |
| B-P9 | `get` on a cold derived value whose dependencies did not change | O(number of paths to its sources), no body run, 0 B allocated (R-P10) |
| B-P10 | marking | O(1) per hot dependent that was valid; a dependent already invalid stops the walk |
| B-P11 | a set or map mutation with one change listener | O(1) amortised plus one log entry; the fold at delivery O(log entries) |
| B-P12 | a write to a bidirectionally bound property | ≤ twice a plain `set` plus the conversion, plus 5 ns for the context access of the implicit batch (Q-P55); "twice a plain `set`" is the measured pair of two unobserved `set`s |
| B-P13 | `get` on a cold bound property | the source's `get` plus ≤ 5 ns |

Budgets for property paths, B-P14 (a cached `resolve`: ≤ 50 ns, 0 B) and B-P15 (a selector of three steps: ≤ 200 ns, O(steps) allocation), are stated in 23.8; phase 6 measured them with JMH, met with a wide margin (E-P63, and again after the review on Reflection 1.0, E-P68: the slowest budgeted resolve at 60 % of B-P14, a selector of three steps at 27 ns), and they are decided as proposed under the delegation **[D]** (Q-P58).

Phase 5 measured every budget on the final code with JMH and the allocation profiler (E-P47), and B-P2 and B-P12 again in a paired run with their baselines, five forks of ten iterations (E-P48; `docs/phase5/report.md`, section 4). Every budget is met **[V]**, B-P12 with its allowance. An unobserved effective `set` takes 3.80 ns, a suppressed one 0.68 ns. A bound write takes 9.52 ns against 4.95 ns for the pair of two plain writes: 4.6 ns above it, as in phase 1, and within the 5 ns that phase 1 proposed for the context access of the implicit batch (9.95 ns; margin 4 %). Q-P49 had compared the write with twice that pair, four plain writes, and dropped the allowance; the independent review of phase 5 found the error (F3), and Q-P55 restores the allowance. `setAll` carries the constant of Q-P41's search: a short list whose middle cannot be matched within 64 edits pays about 6 to 8 µs and 20 KB (7.4), which is O(1) and within B-P7. The plain harness, which is information and not budget evidence (E-P50), ran a native image with a profile within twice the value of every time budget in one run, B-P12 at 16.1 ns against twice 13.3 ns; without a profile, a bound write took 30 to 43 ns in three measurements (E-P19, E-P32, E-P50) **[E]**. The scalar properties of `scalajs-ui`, ported to the JVM as the comparison baseline of 17.4, take 19 ns and 176 B for an unobserved write, 40 ns and 288 B with one listener, and 76 ns and 392 B for a bound write, where the core allocates nothing (E-P47).

1.1 (XR-O5, 7.10) adds one field read to every write path of a holder: the hook. Measured against 1.0.0 in an A/B on the same machine (E-P81), an effective unobserved `set` takes 4.42 ns instead of 3.77 ns, so B-P2 holds with a margin of 0.58 ns; B-P3, B-P6, B-P7, B-P8 and B-P11 and every allocation are unchanged within the run's noise **[V]**. What a holder with a hook pays is information, not a budget (E-P81).

XR-O2 (7.9) puts `node.ensureLoaded()` in front of every read and write of a collection: a field read and a branch while the collection is loaded. Measured in an A/B of the tree before XR-O2 against v1.0.0, which has it and no other change of the core, at the benchmarks' own sizes on the performance cores (E-P82, the Anjunar stack plan's A-P2), B-P6, B-P7, B-P8 and B-P11 are unchanged: the geometric mean of B/A over two rounds is 0.999 (0.897 to 1.138 in single cells, none repeated in the other round, a baseline without this repository's code at 1.104 once), every allocation per operation is the same, and every budget is met as its complexity bound **[V]**. A collection's first access, its load, is the loader's cost, not a budget of this repository.

History: the initial phase 1 run (E-P18, `docs/phase1/report.md`, section 7) met each measured budget except B-P12 for an unobserved pair (9.8 ns against 5.1 ns for two plain writes): a bound write reaches the context and opens the implicit batch of 5.5 and 5.7. In phase 1's shorter repeat (E-P24, section 11), B-P2 effective writes took 8.79 ns and B-P12 22.27 ns against 11.87 ns; both baselines and operations ran slower than in E-P18, and the paired run of phase 5 replaced that measurement.

Phase 2 measured B-P6, B-P7, B-P8 and B-P11 on HotSpot C2 with the allocation profiler, each at two or three sizes (E-P31, `docs/phase2/report.md`, section 8). Each meets its complexity bound **[V]**. With one change listener, a list `add` plus `removeAt(last)` takes 54 ns and 272 B, `list(i) = x` 30 ns and 176 B, and a set `add` plus `remove` 58 ns and 216 B; all three are constant in the collection's size. A map replacement takes 29 ns and 128 B. An insertion in the middle is O(n) in time, from the array copy, and constant in allocation. `setAll` is linear in time and allocation; an unchanged `setAll` allocates nothing. Registration with l listeners present is linear in l. A batch of 200 set operations folds in 32 to 34 ns per operation.

Leak rules **[D]**:

| Id | Rule |
|---|---|
| L-P1 | No global registry: the core keeps nothing per property outside the property; the only per-thread state, the propagation context, is empty between operations |
| L-P2 | A cold derived value holds no subscription; it references its sources, they do not reference it (5.3) |
| L-P3 | Every reference from a source to a listener or dependent results from a registration that returned a subscription (10.5) |
| L-P4 | No weak references; leak freedom does not depend on the garbage collector (10.6) |
| L-P5 | A `Subscriptions` group drops members that were closed on their own (10.1) |

### 17.4 Benchmark strategy

* **Microbenchmarks with JMH** on HotSpot for B-P1 to B-P8, in three JVM configurations as in Reflection (plain, with an AOT cache, native image through a plain harness; Refl. 13.6), with the allocation profiler (`-prof gc`) for every "0 B" budget. Phase 5 measured all three, the native image with and without profile-guided optimisation (E-P47, E-P50).
* **Comparison baselines**: a plain field write and a direct listener call, so that budgets read as overheads; the current `scalajs-ui` properties ported to the JVM for reference (its scalar properties, phase 5, E-P47; its list property is built on `js.Array` and is not ported).
* **Binding overhead** (brief 12): bound `get` cold and hot, a bidirectional write with and without conversion, a computed chain of depth 10 with and without cut-off (B-P5, B-P12, B-P13).
* **Scenario benchmarks**: a form of 50 fields bound bidirectionally and merged from JSON in one batch; a list of 10,000 rows with 1,000 random mutations in batches and a mirror listener; a 60 Hz loop that writes 1,000 observed properties per tick inside a batch (the Saga Engine's declaration state); a diamond-heavy graph of 10,000 computed values.
* **Scala.js** on Node.js, `fullLinkJS`, with a simple harness; numbers reported per phase, and the linked size of the core reported (Q-P20).
* **Leak tests** on the JVM: cold derived values, closed subscriptions and unbound properties become unreachable (checked with weak references in *test* code, which the JVM allows) **[D]**.

### 17.5 Boxing

A `Property[Double]` allocates a box per write (E-P3). For UI, domain and JSON state that is irrelevant. For the Saga Engine it conflicts with its rule of no allocation per frame (2.5) only if properties hold per-frame values, which section 2.5 advises against. Primitive specialisations (`DoubleProperty`, `IntProperty`, … as JavaFX has) would remove the box at the cost of eight more public classes and of the generic API's simplicity; they are not part of 1.0 (Q-P9) and can be added later without breaking anything (Q-P9) **[D]**.

Phase 4's Saga pilot measured a HUD's declaration state on properties, written by the game loop in every frame inside one batch (E-P40, `docs/phase4/report.md`):

| Frame | C2 | `-Xint` |
|---|---|---|
| no input changed (an `Int` inside `Integer`'s cache, a `Boolean`, a `String` the engine holds) | 0 bytes over 1,000,000 frames | 0 bytes over 20,000 frames |
| no input changed, the `Int` outside the cache (1000) | 16 bytes per frame | 16 bytes per frame |
| the same, comparing before the write (`if p.get != v then p.set(v)`) | 0 bytes | 0 bytes |
| an input changed: the view is rebuilt | 320 bytes per frame | 544 bytes per frame |

A write of an equal value stores nothing and notifies nobody, but the caller boxes a primitive before `set` sees it, and C2's escape analysis does not remove that box. `get` returns the stored value unboxed, so comparing first allocates nothing. The engine builds its HUD in every frame (600 times in 600 frames); with the view as a `computed` value observed by the renderer, the pilot built it 8 times. Q-P9 stands: values that change every frame stay plain fields (2.5), and a per-frame path that writes declaration state of a primitive type compares first **[V]** (E-P40).

---

## 18. Architectural alternatives and trade-offs

### 18.1 Decision records

Each record states context, decision, consequences and when to revisit. The owner decided them together with the open questions of 19.4: on 2026-12-03 every record was accepted as proposed (E-P13). "Accepted" means accepted for implementation; a later change to a record needs the owner's decision and is recorded in the record, with its date.

**ADR-P01 — An independent core; consumers above it.** *Accepted* on 2026-12-03 (E-P13; Q-P1).
Context: the brief requires an independently usable framework without dependencies on CDI, the JSON mapper or the ORM (brief 3), and the Saga Engine excludes reflection. Decision: the core depends on the Scala library only; the resolution engine is a separate module above the core and Reflection; consumers depend on both (3.2). Consequences: two artifacts instead of one; no cycle. Revisit: never for the core's independence; the split of the engine if it stays tiny.

**ADR-P02 — A closed type hierarchy.** *Accepted* on 2026-12-03 (E-P13; Q-P7).
Context: the propagation protocol (marking, versions, records, baselines) is internal; an outside implementation could not take part in it, and a subclass could override a mutation method without notifying. Decision: read-only types are traits with a package-private abstract member, which no class outside the core can implement **[V]** (E-P2, negative compile); writable types are final classes. Consequences: the resolution engine's recognition table is complete (12.3); custom observables are built by composition (`computed`, a property updated by a listener); adapters for foreign sources (a JavaScript object, a remote list) wrap a `Property` instead of implementing a trait. Revisit: if a consumer needs its own observable kind; opening the hierarchy later is compatible, closing it later is not.

**ADR-P03 — Immediate mutation, queued and coalescing synchronous delivery.** *Accepted* on 2026-12-03 (E-P13; Q-P4, Q-P24).
Context: brief 5 asks for defined ordering, reentrancy and coalescing; the existing properties throw on reentrant writes (2.2); JavaFX nests. Decision: sections 5.5, 5.6 and 8: mutations take effect at once; delivery happens when the outermost write, batch or drain ends; sources before derived values, each queue first in, first out; writes by listeners queued; per-listener baselines; guarantees G1 to G3. Consequences: no glitches, bounded deliveries, one rule for single writes and batches; a listener may see `get` ahead of its event while a further event is queued for it, and the flag-around-own-write idiom no longer works, which `skipPending()` replaces (R-P1). Revisit: if the phase-4 pilots show that queued delivery makes common code harder than nesting would.

**ADR-P04 — One default equality, the same on every platform for plain values.** *Accepted* on 2026-12-03 (E-P13; Q-P3, Q-P26).
Context: E-P2 showed that `==`, `equals` and `eq` on values of a generic type differ between HotSpot, native image, Scala.js and Scala Native. Decision: `Equality.natural` (`==` with top-level NaN equal to NaN) as the default for scalars, derived values, list elements and map values; `reference`, `never` and custom equalities per property and per list; sets and map keys use `==` and `##`. Consequences: deterministic suppression on every platform for values without `NaN` in a generic position; `-0.0` over `0.0` and `1.0` over `1` (in `Property[Any]`) are no changes; `NaN` inside containers and as set elements or map keys is platform-dependent and unsupported **[V]** (E-P2). Revisit: if a consumer needs `equals` semantics by default.

**ADR-P05 — Tracked reads through a context function.** *Accepted* on 2026-12-03 (E-P13; Q-P6).
Context: brief 7 compares explicit and automatic dependency tracking and asks for Scala 3's contextual abstractions. Decision: `computed(body: Tracking ?=> T)` and `p()` as the tracked read; `get` and every other read method untracked; the tracker closed after its evaluation (5.4, 9.6). Consequences: no hidden per-thread computation state, no cost on `get`, compile-time rejection of tracked reads outside a computation **[V]** (E-P2); an untracked read inside `computed` compiles and yields a stale value (R-P5). Revisit: if authors find `p()` error-prone in practice (phase 4 pilots).

**ADR-P06 — Lazy derived values with version cut-off; hot and cold; no weak references.** *Accepted* on 2026-12-03 (E-P13; Q-P32).
Context: derived values subscribed to long-lived sources leak; JavaFX answers with weak listeners, which are GC-dependent and are not part of Scala.js's own library **[V]** (E-P2); recomputing unchanged intermediate values wastes work. Decision: 5.3: derived values subscribe only while observed; version stamps decide whether a body runs; no `java.lang.ref`. Consequences: no leak through forgotten derived values; bodies run only when a dependency changed; a cold `get` walks its dependency graph per path (R-P10). Revisit: if a global epoch per thread proves cheaper than per-path validation for cold graphs; it would change no API.

**ADR-P07 — Dedicated collection API with structural steps.** *Accepted* on 2026-12-03 (E-P13; Q-P8).
Context: brief 6 asks whether to implement Scala's mutable collection interfaces. Decision: no (7.1); a dedicated API, read-only adapters, `ListStep`, `SetChange` and `MapStep` events. Consequences: meaningful events for every operation **[V]** (E-P1), identity equality; consumers convert with `asSeq`, `asSet`, `asMap` and snapshots where they need Scala's API. Revisit: never for the mutable traits; read-only `collection.Seq` inheritance only if content equality ever stops mattering.

**ADR-P08 — Batches are notification batches, not transactions.** *Accepted* on 2026-12-03 (E-P13; Q-P33).
Context: brief 8 asks to distinguish notification batching from transactional state changes. Decision: section 11. Consequences: no undo log in the core; atomicity is the consumer's (validate before writing). Revisit: if two consumers build the same undo log on change events, it may become a module of its own, never part of the core's batch.

**ADR-P09 — Thread confinement with a per-thread propagation context.** *Accepted* on 2026-12-03 (E-P13; Q-P34).
Context: brief 13. Decision: section 16; the context in a `ThreadLocal`, which works on all platforms **[V]** (E-P2). Consequences: no synchronisation cost; consumers own cross-thread hand-off. Revisit: if a consumer needs shared mutable graphs across threads, a confined-executor wrapper in a separate module, not locks in the core.

**ADR-P10 — The resolution engine recognises holders by declared type, on Reflection's public API.** *Accepted* on 2026-12-03 (E-P13; Q-P1).
Context: brief 9; Reflection is domain-neutral and has no generator plug-ins. Decision: section 12. Consequences: no change to Reflection **[V]** (E-P4); logical writability from declared types, never run-time classes. Revisit: when Reflection's phase 4 adds conformance, the engine may accept subtypes of an open hierarchy (if ADR-P02 is ever revised).

**ADR-P11 — No annotations in the core.** *Accepted* on 2026-12-03 (E-P13; Q-P35).
Context: every annotation candidate (names, exclusions, constraints, read-only marks) is a consumer's policy; Reflection requires framework annotations to be marked `@reflect`. Decision: the core defines none; the resolution engine reads the member's annotations for consumers. Revisit: if two consumers need the same annotation, it goes into the family's shared annotation artifact (CDI's `scala-ee-annotation`), not into the core.

**ADR-P12 — No switch that silences listeners.** *Accepted* on 2026-12-03 (E-P13; Q-P27).
Context: brief 11 asks whether hydration needs suppression. Decision: no global or per-property switch (14.2); a listener can drop its own pending changes with `skipPending()`. Consequences: hydration of fresh objects is free; refreshing live objects keeps the UI correct; the ORM filters its own writes per listener. Revisit: if a consumer shows a case `skipPending()` cannot cover.

**ADR-P13 — One structural metamodel: logical properties and canonical paths, selected through macros.** Proposed in draft 0.11, 2026-12-04; *Accepted* under the owner's delegation on 2026-12-05, after the independent review (E-P56; Q-P50, Q-P51), with the placement decided by the owner (Q-P56, E-P57).
Context: the JSON mapper's schemas, the JPA metamodel behind the Hibernate DSL, the ORM draft's alias instances and validation's selector macro each describe members and chains of members anew (23.1, E-P53, E-P54). Decision: the engine's logical properties are the canonical descriptors; the canonical path `PropertyPath[E, V]` (root type and steps) is the one new concept; selectors are lambdas whose parameter has the entity's type, turned into paths by a macro and never called; consumer DSLs capture paths through one shared protocol; paths are resolved at run time on Reflection's metadata and cached per path; paths, selectors and the protocol in an artifact of their own that needs Reflection's api only, their resolution in the engine (23.2). Consequences: no generated metamodel, no entity instance for selection, one key for rules, plans and caches across consumers, the mechanism identical on the JVM, Scala.js and Scala Native **[V]** (E-P51, E-P52, E-P58); two macros in the path artifact, a protocol that must keep working across compiler versions (R-P12), a classification that must stay the engine's (R-P17), public expansion targets and protocol types frozen with 1.1 (R-P18), and paths that compile but fail to resolve for undescribed classes (R-P14). Revisit: if Reflection gains generator plug-ins, if a compiler version breaks the capture protocol in a way the slot and root markers do not cover, or if the siblings decline paths (Q-P54).

**ADR-P14 — The JavaFX bridge: a JVM module of this repository that presents the core's observables as JavaFX's types.** Proposed in draft 0.16, 2026-12-05, with the placement decided by the owner (Q-P63, E-P69); *Accepted* by the owner the same day, with Q-P64 to Q-P66 as recommended (E-P72). Implemented in phase 7a (draft 0.17): A-P14 failed (E-P74), and the owner decided that the bridge computes each list change itself, so a delivery still reaches JavaFX as one change (Q-P68); rule 2's limit at JavaFX's `bindBidirectional` is documented (Q-P69, E-P75); the package keeps its name (Q-P67, E-P73).
Context: JavaFX's controls accept only JavaFX's types; an application whose view models are this framework's properties needs them at its controls (JCommander, E-P71); 18.5 rejects building the core on JavaFX, ADR-P01 keeps the core free of dependencies, ADR-P02 closes its types. Decision: section 24: the module `scala-ee-property-javafx`, a JVM row on the core and `javafx-base` (`Provided`), no UI library (Q-P64); adapters `asObservable`, `asFxProperty` with typed variants, `asObservableList` (a mirror of delivered changes) and `follow`; every connection owned by an `FxScope` with `own`, `checkThread` and `report` (Q-P65); the rules of 24.5. Consequences: the core, the path artifact and the engine unchanged; applications write no listeners between the two models; the adapter from a UI library's components to `FxScope` is a few lines in each application; the delivery semantics exist a second time, in JavaFX's change model, and must be kept in step (R-P20); JavaFX's `equals`-based suppression of change listeners shows through (24.5, rule 10); a list shown by JavaFX is held twice. Revisit: when a second application needs the same adapter for `scala-jfx` (a small module of its own then); if JavaFX changes its change model or the contract of `ListChangeListener.Change`, which the bridge's own list changes rely on (Q-P68).

### 18.2 Queued versus nested delivery

| | Queued (decided) | Nested (JavaFX) | Throw on reentrancy (`scalajs-ui` today) |
|---|---|---|---|
| A listener writes another property | stored; its listeners run after the deliveries already queued | its listeners run at once, inside the current listener | allowed for other properties, nested |
| A listener writes its own property | stored; delivered again later in the drain | delivered at once, nested; outer listeners later receive an outdated event | `IllegalStateException` |
| Events a listener receives | in order without gaps (G1); the last one current when the drain ends (G2) | possibly out of date and out of order with respect to `get` | in order |
| Flag around a component's own write | works only at top level; inside a batch or a listener the listener runs after the flag is cleared; `skipPending()` replaces it | works | works |
| Stack depth | bounded by the depth of the dependency graph (marking and validation recurse), not by the number of reactions | grows with every reaction | grows |
| Batches | the same mechanism | a separate one | none |
| Surprise | `get` may be ahead of the event being handled while a further event is queued | events older than the state | exceptions in legitimate code (dependent resets, normalisation) |

### 18.3 Change listeners only, invalidation only, or both

Change listeners alone force every derived value with any listener to evaluate at every change, also when the listener only schedules a frame. Invalidation alone gives a UI and the ORM's simplest strategy what they need but makes every incremental consumer re-read and compare whole states, which for collections is what the brief rules out (brief 6). Both, with invalidation never evaluating anything at delivery, cost one more registration method **[D]** (8.1, Q-P23).

### 18.4 Event objects versus parameters

Scalar change listeners receive `(old, new)` as parameters, not an event object: nothing is allocated per notification **[V]** for the candidate path (E-P3), and a listener knows its source because it closes over it. Collection changes are objects because they carry a variable number of steps **[D]**.

### 18.5 Wrapping JavaFX or another library

Rejected by the brief (brief 1). JavaFX's properties are also JVM-only, nest their notifications, use weak listeners and model a list property as an object property holding an observable list, which is the "scalar holding a collection" the brief excludes (brief 6). Reactive libraries (ZIO, Cats Effect, Monix, Laminar's Airstream, scala.rx) bring effect systems, schedulers or their own ownership models, none of which a domain object needs **[D]**. The JavaFX bridge of section 24 is not such a wrapper: it presents the core's observables to JavaFX's controls, from a module of its own, and the core stays independent of JavaFX **[D]** (ADR-P14).

### 18.6 Transactions in the core

An undo log in the core would make every write allocate, could not undo listener side effects, and would conflate batching with transactions (brief 8). The change events make an undo log in a consumer straightforward **[D]**.

### 18.7 Recognition inside Reflection

Teaching Reflection's generator to mark property members (a flag on the member, the logical type precomputed) would save the engine a table lookup and cost Reflection its domain neutrality (G9) and a dependency direction; it is rejected **[D]**.

### 18.8 Primitive specialisations now

`IntProperty`, `LongProperty`, `FloatProperty`, `DoubleProperty`, `BooleanProperty` and their read-only twins would remove boxing (17.5) and double the public API. Memory is not a criterion (E-P11); the remaining argument is allocation per write in per-frame code, where properties are not advised. Deferred (Q-P9) **[D]**.

### 18.9 Bidirectional binding by listeners or at the write

Draft 0.1 propagated a bidirectional binding through internal listeners at delivery, with a remembered value to suppress the echo. Under queued delivery that lost writes in a batch (`a.set(1); b.set(2)` ended with both at 1), let a listener's correction through the partner leave the pair unequal, and left the remembered value without a defined lifetime **[V]** (independent review's model of draft 0.1). Propagation within the write (5.7, 9.2) has none of these problems; its cost is that conversion functions run inside the writer's call **[D]**.

### 18.10 Selecting properties: instances, refinements, generated classes or macros

Compared in 23.3 with evidence: alias instances run constructors and leave values readable; `Selectable` roots need a transparent macro per type and give an IDE nothing to complete; generated selector classes are a second metamodel and need a generator Reflection does not offer (Refl. 5.5); strings are unchecked. Macros over lambdas typed by the entity meet every constraint and are decided **[D]** (Q-P51, ADR-P13).

---

## 19. Risks and unresolved design decisions

### 19.1 Risks

| Id | Risk | Mitigation |
|---|---|---|
| R-P1 | Authors used to nested delivery assume `get == newValue` in a listener, or guard their own writes with a flag, which under queued delivery works only at top level | The rules are stated in the API documentation of `onChange`; `skipPending()` replaces the flag; `observe` passes values in order; the phase-4 forms pilot classifies every existing guard (21) (ADR-P03). Phase 4: the four guards of `scalajs-ui`'s forms are two own-write filters (replaced by `skipPending`) and two cycle guards (dropped, or replaced by `bindBidirectional` with the conversion); the ORM pilot shows the flag idiom failing inside a batch (E-P39, `docs/phase4/report.md`) |
| R-P2 | The resolution engine cannot run on Scala.js until Reflection supports Scala.js; Reflection builds that for its core before its 1.0, on the owner's decision on Q-P11 (E-P14). Resolved in phase 3 against the published snapshot (E-P33, E-P37) | RR-P1; Reflection's link check already runs its registry on Node.js; until then a browser UI pairs controls by hand or through the owner's older macros (Q-P11) |
| R-P3 | Boxing allocates per write of primitive values, which per-frame Saga Engine code must avoid | Properties for declaration state only (2.5); primitive specialisations later (Q-P9). Phase 4: the Saga pilot's frames allocate nothing while no input changes, on C2 and under `-Xint`; an equal `Int` outside `Integer`'s cache costs its box (16 bytes) unless the path compares before it writes (17.5, E-P40) |
| R-P4 | Three uses of the name `Property` (Reflection, the old JSON mapper, this framework) confuse framework authors | Renaming imports; Q-P2 |
| R-P5 | An untracked read inside `computed` (`p.get`, `lines.size`, `scores(k)`) compiles and gives a stale derived value | Documentation; a lint in a test kit that flags any read of a property inside a `computed` body other than `p()` (Q-P15); the compiler already rejects the opposite mistake |
| R-P6 | Prefix/suffix `setAll` reports a reordering as one large replacement, which makes a UI re-create rows | `move` and sort produce `Moved` and `Permuted`. Phase 4: `setAll` diffs the middle minimally within 64 edits, so a merge that changes few elements reports few (Q-P41, E-P38); a reordering is still reported as removals and insertions; moves in `setAll` are not in 1.0 (Q-P10) |
| R-P7 | Confinement violations (two threads on one graph) corrupt state silently | Documentation; an opt-in check (Q-P15); consumers' own confinement (16.3) |
| R-P8 | A `ThreadLocal` holding the context on pooled threads keeps the core's classes reachable from those threads | Irrelevant without hot redeployment, which the family excludes (Refl. N2); the context holds no application objects between operations (L-P1) |
| R-P9 | Listener exceptions surface at the writer although its own write succeeded | Stated in 8.7; consumers that want isolation catch inside their listeners |
| R-P10 | A cold derived value validates its dependencies once per path on every `get`; a deep graph with many shared cold nodes makes reads slow | Observe values that are read often (they become hot and cache); a per-thread epoch could cut the walk without an API change (ADR-P06); B-P9 measures it |
| R-P11 | `NaN` inside containers and as set elements or map keys behaves differently on HotSpot and Scala.js than in a native image and on Scala Native | Unsupported and documented (6.2); a property whose values may contain `NaN` uses its own `Equality`; the conformance suite pins the difference (22.2) |
| R-P12 | (Section 23.) The capture protocol relies on how the compiler expands inline calls inside the argument of an outer inline macro; the order depends on the compiler version and on whether a consumer declares its entry point `transparent` | One order is supported, the one the API produces: `rooted1` to `rooted4` are plain inline, so a consumer's entry point, plain or transparent, expands to a call whose argument the compiler expands first, on 3.9.0 and 3.10.1 **[V]** (E-P67: `capture-orders`). The reverse order, which only a macro of its own as the entry point produces, is refused with a message, not captured wrongly **[V]** (E-P67: `CaptureCompileSuite`; Q-P62). Draft 0.14's claim that both orders were handled and tested was wrong: its transparent entry point produced the first order too (phase 6 review, F1). A compiler that changed the order would fail to compile such DSLs, loudly; the selector form does not depend on it |
| R-P13 | (Section 23.) `.get` on a holder inside a selector looks like a read, and authors may expect a value or fear a load; with a wrapper such as `Ref`, `.get` has three meanings by static type | Documented as notation; the lambda is never called; inside a DSL a real read is a compile error (N1) **[V]** (E-P51) |
| R-P14 | (Section 23.) A path the compiler accepts fails to resolve when a class on it is outside Reflection's scope or a member is not described | The message names path, step and cause **[V]** (E-P52); consumers resolve their paths when they build a policy, plan or query type, at startup |
| R-P15 | (Section 23.) A DSL body builds its paths, and one scope per entry point, on every evaluation: a query in a hot loop pays for them | Measured with JMH: a selector of three steps 15 ns and 160 B, a capture of three paths with its scope 55 ns and 560 B **[V]** (E-P63; E-P51's crude loops gave hundreds of nanoseconds); paths in a `val` are built once (23.8) |
| R-P16 | (Section 23.) The siblings keep their own mechanisms: validation's accepted ADR-V08 forbids its core the Property Framework, and the ORM's draft chose alias instances instead of macros (its decision 6, E-O7 there); the family keeps several metamodels | Paths in an artifact that needs Reflection's api only, which validation's core could admit (Q-P56); Q-P54: requests to their owner sessions, with section 23 and its evidence; their decisions are theirs |
| R-P17 | (Section 23.) Two classifiers, the macro's and the resolver's, decide what a holder, an `Option` and a collection are; where they disagree a path compiles with a `V` the resolver does not reach, or resolves to another property (review F5, F6) | Both classify by type constructor from one table (12.3, 23.3) **[V]** (E-P58); `V` equals `valueType` for every row of 23.3, and a test in the engine checks the path artifact's holder names against the core's classes and the two closed tables against each other **[V]** (E-P64, criterion 2). The review of phase 6 found more than a dozen shapes outside the table where they still disagreed (its F2, F3, F5, F6); the selector now rejects what Reflection does not describe and seen-from, wildcard and bound rules are shared, 48 rows compared **[V]** (E-P66, E-P67; Q-P61) |
| R-P18 | (Section 23.) What the macros expand to, and the protocol's public types (`PathStep`, `PathScope`, `Captured`, `fromSteps`), are frozen with 1.0 (Q-P60); changing what compiles or a public type later is a major version (review F7, F13) | The scope is part of `Captured` from the start; the expansion targets are public and checked by `apiCheck` (23.4); `PathStep` is closed until 2.0; the findings of the phase 6 review that change what compiles were decided before 1.0 (Q-P61, Q-P62); what else 1.0 freezes is listed in 23.4 (review F16) |
| R-P19 | (Section 23.) The resolved-path cache grows with the distinct paths resolved, so a consumer that builds paths from data grows it with its input (review F12) | `child`, `elements`, `keys` and `values` are not cached; consumers walk data beside a tree compiled from their paths (23.3, 23.8) |
| R-P20 | (Section 24.) The JavaFX bridge implements the core's delivery semantics (steps, batches, queued delivery, `skipPending()`) a second time, in JavaFX's change model; a change of a rule of sections 7, 8, 10 or 11 can break it while every test of the core passes | The bridge lives in this repository, and its mirror and conformance tests run in the same build (24.7, Q-P63); a rule change names section 24 among the sections it affects |
| R-P21 | (Section 24.) An application writes a property that a control shows from a thread other than JavaFX's; JavaFX does not detect every such access | The bridge checks the owner's thread before each delivery into JavaFX and throws; the core rethrows at the writer, on the wrong thread (24.4, 8.7) |

### 19.2 Verified capabilities

| Capability | Evidence |
|---|---|
| Inherited bulk methods of Scala's mutable traits produce meaningless event streams | E-P1 |
| Equality of generic values differs across platforms for `==` (NaN), `equals` (numeric types) and `eq`; `Equality.natural` closes the gaps for plain values, not for `NaN` inside containers or in sets and map keys | E-P2 |
| `ThreadLocal`, `addSuppressed`, `NonFatal`, insertion-ordered `LinkedHashSet` and `LinkedHashMap` work alike on the JVM, a native image, Scala.js and Scala Native | E-P2 |
| `WeakReference` does not link on Scala.js 1.22.0 and 1.23.0 by itself; it does with `scalajs-weakreferences` and an ECMAScript 2021 target | E-P2 |
| Tracking through a context function works on all four platforms; a tracked read outside a computation does not compile, with the intended message | E-P2 |
| A trait with a package-private abstract member cannot be implemented outside its package | E-P2 |
| A write path with equality check and a direct listener call allocates nothing apart from boxes | E-P3 |
| Reflection reports for property-holding members everything the engine needs, identically on the JVM and in a native image; its Annotated scope reaches the type arguments' classes | E-P4 |
| The public signatures of section 4 and the examples of 4.6 compile on the JVM and on Scala.js | E-P12 |
| Canonical property paths, their resolution and the capture protocol give identical results on HotSpot, in a native image, on Node.js and on Scala Native, on Scala 3.9.0 and 3.10.1; no entity is constructed or read | E-P64 |
| Artifacts built with Scala 3.9.0, macros included, work under an application compiled with 3.10.1 | E-P61 |

### 19.3 Assumptions

| Id | Assumption | Verified in |
|---|---|---|
| A-P1 | The full write path of 5.5 and 5.6 allocates nothing of the core's own for an observed scalar write (B-P3, B-P4) | phase 1: verified **[V]** (E-P18, E-P24) |
| A-P2 | Re-evaluating a hot derived value with unchanged dependencies allocates nothing for tracking (B-P5) | phase 1: verified **[V]** (E-P18, E-P24) |
| A-P3 | The budgets of 17.3 are reachable with the design of section 5 | phases 1, 2 and 5. Phase 1: B-P12 missed in the initial run, B-P2 and B-P12 in the shorter repeat (E-P18, E-P24). Phase 2: B-P6, B-P7, B-P8 and B-P11 met (E-P31). Phase 5: every budget met on HotSpot, B-P2 and B-P12 in a paired run too, B-P12 with phase 1's allowance of 5 ns (9.52 against 9.95 ns; Q-P55) **[V]** (17.3, E-P47, E-P48). A native image with profile-guided optimisation stayed within twice the value of every time budget in one run of the plain harness, which is information, not budget evidence **[E]** (E-P50). |
| A-P4 | Queued delivery with `skipPending()` is understandable to authors of forms and UI components | phase 4 pilots: each guard of `scalajs-ui`'s forms has a short replacement, and the pilot runs identically on all four targets **[V]** (E-P39); whether authors find the rule natural shows in the migration (2.2) |
| A-P5 | Prefix/suffix `setAll` suffices for JSON merges and server snapshots | phase 4 pilots: refuted. A merge that changes two of 1000 elements carried 818 elements and re-created 650 rows on average (E-P38); replaced by the minimal diff of Q-P41 |
| A-P6 | The conformance logs are identical on the JVM, a native image and Scala.js (and Scala Native), apart from the pinned [U] cases | phases 1 and 2. Phase 1 verified for the scalar core **[V]** (E-P15, E-P24). Phase 2 verified for collections: 90 scenarios identical on all five targets **[V]** (E-P26, E-P30). |
| A-P7 | The resolution engine's classification is stable under Reflection's phases 4 to 6 (RR-P3) | phase 3, then each Reflection release. Phase 3: verified against the published snapshot (ABI 3) **[V]** (E-P33); verified again against the snapshot of 2026-12-04, built from Reflection's commit 0edbb13 (ABI 4): one difference, annotated types reported as `Type.Annotated` instead of `Unsupported`, which the engine already looked through, so `annotated` in `resolution-describe-edges` became a scalar; everything else identical **[V]** (E-P44, E-P45). Verified again against Reflection 1.0 (1.0.0-SNAPSHOT, the code of its tag v1.0.0): no golden file changed for the switch, every log identical to them on every target **[V]** (E-P67). To be repeated with each published release |
| A-P8 | Version stamps and the marking rule of 5.5 meet B-P5, B-P9 and B-P10 on the scenario benchmarks of 17.4 | phase 1: verified on the diamond-heavy graph **[V]** (E-P18) |
| A-P9 | Conditional dependencies (a read the body skips) are tracked exactly on every platform; the experiment's conditional case read both cells | phase 1: verified **[V]** (E-P15) |
| A-P10 | (Section 23.) The resolution of paths, verified on the JVM (E-P52), gives identical results in a native image, on Scala.js and on Scala Native; it adds no platform API to the engine (E-P33). The independent review ran it in a native image and on Node.js with identical output, which is not evidence of this project (E-P56) | phase 6, step 6a: verified **[V]**: the engine's conformance program with the paths and capture sections gives identical logs on HotSpot, in a native image, on Node.js (`fastLinkJS`, `fullLinkJS`) and on Scala Native, on both Scala versions; the engine's forbidden-API scan passes unchanged (E-P64) |
| A-P11 | (Section 23.) A wrapper described by Reflection, such as the ORM's `Ref[T]` with `def get: T`, is passed by an ordinary property step `get` in its applied model (Q-P43), so Property needs no knowledge of it; the review ran a sealed `Ref[T]` so (not evidence, E-P56) | phase 6, step 6c: verified **[V]**: the ORM pilot's paths through `Ref[Customer]` resolve `get` as an ordinary plain step (`plain get in Ref[Customer] -> Customer`), and the ORM recognises its own step by its owner type (E-P64). It holds because the pilots' `Ref` is declared in a module that Reflection's plugin describes; an ORM that ships `Ref` in a library must have that library described, or every path through a reference fails with "Ref is not described by Reflection" (phase 6 review, F20; the ORM's requirement, part of the request of Q-P54) |
| A-P12 | (Section 23.) The inline expansion of every path in a DSL keeps compile times and generated code acceptable for a module with many queries; the review measured 1.5 to 4 s added to a cold compile by 100 queries (not evidence, E-P56) | phase 6, step 6c: verified as a measurement **[V]**: 100 queries of four or five paths add 1.1 to 1.5 s to a warm and 4.1 to 5.0 s to a cold compilation, and 517 bytes of class file each, on Scala 3.10.1 and 3.9.0 alike (E-P62) |
| A-P13 | (Section 23.) An IDE completes members on the selector's parameter and shows no false errors in selector and DSL lambdas; the path's `V`, computed by a transparent macro, it shows as `?` unless it expands macros | phase 6, by hand in IntelliJ IDEA: not checked; it needs a person at the IDE and stays an assumption for the owner (`docs/phase6/report.md`, section 11) |
| A-P14 | (Section 24.) JavaFX's `ObservableListBase` represents every sequence of the core's steps within one `beginChange` … `endChange` correctly, permutations mixed with insertions and removals included; its change builder is written for that mixture (E-P70) | phase 7, criterion (1) of 24.7. **Failed [V]** (E-P74): the builder throws `NullPointerException` when a removal follows a permutation that separates added elements (OpenJFX 25 to 27), and names wrong indices when an element added in the same change is removed again (25 and 26), also without a permutation. The bridge computes each change itself (Q-P68) |
| A-P15 | (Section 24.) The classes of `javafx-base` the bridge uses need neither JavaFX's toolkit nor a display, and run in a native image without reachability metadata | phase 7, criteria (1) and (2) of 24.7. **Holds [V]** (E-P76): the bridge's suites and its conformance program run with `javafx-base` only, and the native image built with `--exact-reachability-metadata` and no metadata file prints the JVM's log |

### 19.4 Questions for the owner

Each has a recommendation, on which the body was built. On 2026-12-03 the owner accepted every recommendation at once (E-P13), and with them every decision record of 18.1. A new question for the owner gets the next number and stays open, marked **[Q-Pn]** in the text, until the owner decides it.

| Id | Question | Recommendation | Decision |
|---|---|---|---|
| Q-P1 | Names: root package `com.anjunar.scalaee.property`, artifacts `scala-ee-property` and `scala-ee-property-resolution`, organisation `com.anjunar`; the engine as a separate module (ADR-P01, ADR-P10)? | Yes, as the family scheme (3.3) | As recommended, 2026-12-03 **[D]** |
| Q-P2 | The simple name `Property` exists in Reflection (member descriptor) and here (holder). Keep both, with renaming imports in framework code, or rename Reflection's descriptor (for example `PropertyMember`) before Reflection's API freeze? | Keep `Property` for the holder: domain code writes it most. Ask Reflection's owner session to decide its name before its phase 6; until then renaming imports (12.6) | As recommended, 2026-12-03 **[D]** |
| Q-P3 | Default equality: `Equality.natural` (`==` with top-level NaN equal to NaN), plain `==`, or `equals`? | `Equality.natural` (6.2, E-P2) | As recommended, 2026-12-03 **[D]** |
| Q-P4 | Reentrant writes in listeners: queued delivery, nested delivery (JavaFX) or an exception (`scalajs-ui` today)? | Queued (8.5, 18.2) | As recommended, 2026-12-03 **[D]** |
| Q-P5 | Exceptions: collect each throwable once and continue; rethrow with the first throwable that accepts suppression carrying the others; fatal means `VirtualMachineError` and `LinkageError` only; a fatal body throwable resets without a drain? | Yes to all (8.7) | As recommended, 2026-12-03 **[D]** |
| Q-P6 | Dependency tracking: a context function with tracked reads `p()`, automatic tracking through a thread-local, or explicit dependency lists? | Context function (5.4, 9.6) | As recommended, 2026-12-03 **[D]** |
| Q-P7 | Closed hierarchy (no outside implementations) or open traits? | Closed for 1.0 (ADR-P02); opening later is compatible | As recommended, 2026-12-03 **[D]** |
| Q-P8 | Collection properties with a dedicated API and read-only adapters, not Scala's mutable collection traits? | Yes (7.1, E-P1) | As recommended, 2026-12-03 **[D]** |
| Q-P9 | Primitive specialisations (`IntProperty`, `DoubleProperty`, …) in 1.0? | No; revisit with Saga Engine benchmarks (17.5) | As recommended, 2026-12-03 **[D]** |
| Q-P10 | `setAll` on lists: prefix/suffix diff, or a full minimal diff with moves? And should the steps of a batch be compacted? | Prefix/suffix and no compaction in 1.0; measure in phase 4 pilots (7.4) | As recommended, 2026-12-03 **[D]**. The diff was refined after the phase 4 measurement by Q-P41; no moves and no compaction stand |
| Q-P11 | The resolution engine on Scala.js needs Reflection on Scala.js before Reflection 1.0 (RR-P1). Ask Reflection to support its descriptor subset on Scala.js early? | Yes: the browser forms and JSON layer need it, and Reflection's link check shows the path works | As recommended, 2026-12-03 **[D]**. Reflection builds its Scala.js core before its 1.0 on this decision (Refl. N6, 13.7; E-P14) |
| Q-P12 | Bidirectional binding: the receiver adopts the argument's value at the start (JavaFX, consistent with `bind`; `scalajs-ui` does the reverse); propagation within the write, last write wins? | Yes to both (9.2) | As recommended, 2026-12-03 **[D]** |
| Q-P13 | Propagation limits: 100 deliveries per observable and 100,000 per drain, as constants; set-aside observables keep their changes? | Yes (8.6) | As recommended, 2026-12-03 **[D]** |
| Q-P14 | Scala Native: link-check the core in CI, or leave it out until it is a goal? | Link-check it, without a support promise (15.1) | As recommended, 2026-12-03 **[D]**. Extended by Q-P57 to the path artifact and the resolution engine (2026-12-05) |
| Q-P15 | A test kit with an event recorder, a confinement check (owner thread per graph) and a lint for untracked reads inside `computed`? | Later, when the first consumer asks; not part of the core | As recommended, 2026-12-03 **[D]** |
| Q-P16 | A read-only view object (`asReadOnly`) that prevents downcasting a `Property` exposed as `ReadOnlyProperty`? | No: the declared type decides for consumers (12.4) | As recommended, 2026-12-03 **[D]** |
| Q-P17 | Derived collections (filtered, sorted, mapped list views) in 1.0? | No (9.7) | As recommended, 2026-12-03 **[D]** |
| Q-P18 | Drop from the core what `scalajs-ui` has and the new design does not need: `isDirty`, `setDefault`, `reset`, `setAlways`, `notified()`, the owner registration, `flatMap`, `observeWithoutInitial` and the list change `Reset`? | Yes (6.7, 2.2) | As recommended, 2026-12-03 **[D]** |
| Q-P19 | Should domain classes carry `@reflect` as in the brief's example? It only matters under `reflectionScope := Annotated`, and its meaning there awaits Reflection's Q-38 | Not required; recommend it only for modules that use the Annotated scope (12.2) | As recommended, 2026-12-03 **[D]** |
| Q-P20 | A size budget for the core on Scala.js (download size, not memory)? | Measure and report per phase; set a budget only if the UI asks (17.4) | As recommended, 2026-12-03 **[D]** |
| Q-P21 | Baseline Scala 3.9 LTS, which excludes consumers on 3.3 (the current `json-mapper` 1.2.0)? | Yes, as the family (3.4) | As recommended, 2026-12-03 **[D]** |
| Q-P22 | The subscription type: `Subscription` with `close()` (`AutoCloseable`), or `Disposable` with `dispose()` as in `scalajs-ui`? | `Subscription`: `Using`, `Life` and try-with-resources work with it (10.1) | As recommended, 2026-12-03 **[D]** |
| Q-P23 | Both listener kinds, invalidation and change, with invalidation of derived values once per valid-to-invalid transition? | Yes (8.1) | As recommended, 2026-12-03 **[D]** |
| Q-P24 | Delivery order: sources before derived values, each first in, first out (proposed), or one first-in-first-out queue? | Sources first: fewer repeated deliveries of derived values when listeners correct sources (8.3) | As recommended, 2026-12-03 **[D]** |
| Q-P25 | Insertion order of sets and maps as an API guarantee? | Yes: determinism across platforms needs it (7.2, E-P2) | As recommended, 2026-12-03 **[D]** |
| Q-P26 | Element equality: lists take an optional `Equality` (default `natural`); sets and map keys fixed to `==` and `##`, so equal elements are interchangeable and an equal-instance replacement is no change; `NaN` elements and keys unsupported? | Yes (7.2, 7.5) | As recommended, 2026-12-03 **[D]** |
| Q-P27 | `Subscription.skipPending()`, used inside a batch after the own write, as the replacement for flags around a component's own writes and as the ORM's refresh tool? A scoped form (`sub.skipping { … }`) could package the batch | Yes, without the scoped form in 1.0 (10.4, 14.2) | As recommended, 2026-12-03 **[D]** |
| Q-P28 | `observe` inside a batch: its first call runs at once (proposed) or is deferred to the batch's end? | At once: the caller asked for the current value now (10.2) | As recommended, 2026-12-03 **[D]** |
| Q-P29 | Collection content binding (a list following another list) in 1.0? | No: a listener applying the steps is a few lines (9.7) | As recommended, 2026-12-03 **[D]** |
| Q-P30 | Names for observables in diagnostics (`Property(…).named("firstName")`)? | Not in 1.0; `toString` and the resolution engine's member names suffice; revisit if cycle and limit messages prove hard to read | As recommended, 2026-12-03 **[D]** |
| Q-P31 | Holders returned by a `def`: classified as properties with `isStable = false` (proposed), or as plain members? | As properties with `isStable = false` (12.3) | As recommended, 2026-12-03 **[D]** |
| Q-P32 | Version stamps with cut-off for derived values, and cold derived values without subscriptions (ADR-P06)? | Yes (5.3) | As recommended, 2026-12-03 **[D]** |
| Q-P33 | Batches as notification batches only, without rollback (ADR-P08)? | Yes (section 11) | As recommended, 2026-12-03 **[D]** |
| Q-P34 | Thread confinement without internal synchronisation, with a per-thread propagation context (ADR-P09)? | Yes (section 16) | As recommended, 2026-12-03 **[D]** |
| Q-P35 | No annotations in the core (ADR-P11)? | Yes (12.5) | As recommended, 2026-12-03 **[D]** |
| Q-P36 | After 100 deliveries, does the observable stay set aside for the rest of that drain even if it is queued again? | Yes. Test `deliveries >= 100` before every repeat, and count only repeat deliveries toward the drain limit (5.6, 8.6) | As recommended, 2026-12-03 **[D]** (E-P21) |
| Q-P37 | If a `boundary.Break` leaves a batch body and a listener failure becomes the carrier, does it carry the `Break` as suppressed? | Yes (8.7, 11.5; `failures-break-out-of-a-batch`) | As recommended, 2026-12-03 **[D]** (E-P21) |
| Q-P38 | Should `unbind()` advance the target's version when it replaces a failed bound result with the last good value? | Yes. Dependents that cached the failure can then recover. Keep the version when validation returns a value (5.8, 9.1) | As recommended, 2026-12-03 **[D]** (E-P22) |
| Q-P39 | Is a set backed by a `LinkedHashMap` from each element to its stored instance instead of the `LinkedHashSet` of 5.1 and 7.2? A `LinkedHashSet` cannot return the stored instance of an equal element, so `remove(e2)` with `e2 == e1` could only report the argument, not the element that was in the set (7.5) | Yes. The change and `remove` report the stored instance, as a list does; order, equality and the net rule of 7.5 are unchanged (5.1, 7.2; phase 2 report) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P40 | Do all traversals of `asSeq` fail fast, as 7.2 said of "the adapters"? Scala's `IndexedSeq` implements `map`, `foldLeft`, `foldRight`, `reverse`, `zipWithIndex` and `view` by index, not through the fail-fast iterator (phase 2 review, F4) | No. Iterators and the traversals that use them fail fast; index-based traversals of `asSeq` read the live list, and a structural change during them is **[U]** (unspecified result, possibly `IndexOutOfBoundsException`; the list is never affected). Overriding the index-based members would tie the adapter to one library version's internals (7.1, 7.2) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P41 | Does `setAll` keep the prefix/suffix rule of Q-P10 after the phase 4 measurement (A-P5)? A JSON merge that changes two of 1000 elements reported 818 elements and made an index-based renderer re-create 650 rows on average (E-P38) | No. Within `DiffLimit` = 64 edits it reports a minimal diff of the middle (Myers), hunk by hunk as `Replaced`, or `Removed` and `Inserted`; beyond the limit the middle stays one hunk; kept elements keep their stored instances; no moves and no compaction (Q-P10). The list invariant of 7.3 holds on 800,000 random step sequences and the diff is minimal on 20,000 cases (E-P38); the conformance suite pins the steps (7.4) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P42 | Is a writable holder type with a wildcard argument (`Property[?]`, a Java raw `Property`) a writable logical property? Phase 3 classified it writable and unchecked, so the engine wrote a `String` into a `Property(1)` whose declared type admits no write (phase 3 review, F3) | No: read-only, with a reason that names the wildcard. The author's declared type admits no write; writing would be the downcast that rule 3 of 12.4 rejects. Alternative: writable, checked against the wildcard's upper bound (12.3) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P43 | What does `resolve[T]` give for an applied type `T` such as `Box[Int]`? Phase 3 ignored the token's arguments: the generic model, unchecked, so a `String` was stored into a `Box[Int]`, which a production Scala.js build reads back as a wrong number without an error (phase 3 review, F4) | The model of `T`: member types with the class's type parameters replaced by the token's arguments (Reflection's `Type.substitute`), cached per applied type; `PropertyModel.typeArguments` names them. Alternatives: document that the token gives the class's model, or reject applied tokens (12.3, 12.4) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P44 | Is a `var` holder (or a non-final Java field) stable, when the application can assign it another holder and a consumer's listener on the old one then hears nothing (phase 3 review, F6)? | Yes, with the meaning made precise: the engine reads the same holder on every read and never assigns it; the reason line marks the member *replaceable*, and a consumer that keeps listeners on it re-registers when the application replaces the holder. Making it unstable would forbid binding every `var` holder, also those the application never replaces (12.3, 12.4) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P45 | 12.3 said the idiom `private val _total; val total: ReadOnlyProperty[Int] = _total` yields one read-only property; with `derives PrivateAccess` the private holder is a second, writable one, and nothing in the model showed that it is private (phase 3 review, F7) | Both are listed; `LogicalProperty.visibility` reports Reflection's visibility and `describe` prints a non-public one; the statement of 12.3 holds without `PrivateAccess`; the mapper's recommended default leaves non-public members out (13.4) | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P46 | 14.2's refresh recipe, `Property.batch { refresh(entity); tracker.skipPending() }`, skipped every tracking subscription of the entity. A refresh that writes some columns then loses the unflushed local changes of the other columns and of the collections: the entity keeps them in memory, the flush sends nothing (phase 4 review, F1). Scope the recipe to the properties the refresh writes, or define a refresh as a full reload of every tracked property? | Scope it: the ORM skips and resets the tracking of the properties the refresh writes, and of no other, with one tracking subscription per property; a full reload is the case in which that is every property, so the recipe is right for both. 14.2 says so; the ORM pilot does it, and `orm-refresh-partial` shows the other changes flushed under all three strategies | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P47 | An `Equality` whose answer changes between calls can make the prefix loop say "different" and the diff then find the middles equal: `setAll` stored and reported nothing and the list stayed unequal to the target, against 7.4's first sentence (phase 4 review, F5). State a contract, guard against it, or both? | Both: 6.2 states that an `Equality` must be a function of its arguments (not necessarily reflexive, as `Equality.never` is not); `setAll` treats a zero-edit result for differing middles as one hunk, so the list always ends equal to the target. The guard costs one comparison of an array length | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P48 | What does 1.0 promise about compatibility, and how is it checked (phase 5, the API freeze)? | Early semantic versioning (`versionScheme := early-semver`, the convention of Scala libraries): within a major version no binary or TASTy break of the public API, which is everything outside the core's internal package and outside `private[property]` and `private[resolution]`, plus the internal members that public `inline` code compiles into its callers (3.4; added after the phase 5 review, F1); checked by `apiCheck` against the last release, in CI. The JVM rows are compared; the Scala.js rows are built from the same sources. The version itself is set by the owner when releasing | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25) |
| Q-P49 | Are the budgets of 17.3 confirmed after the phase 5 measurement (A-P3)? Phase 1 proposed adding 5 ns to B-P12 and left open how 17.3's "a native image may take up to twice as long" reads, since its native image exceeded twice HotSpot's time for B-P9, B-P12 and B-P13 (E-P19) | Confirm B-P1 to B-P13 as written: each is met on HotSpot C2 (E-P47), B-P2 and B-P12 also in the paired run (E-P48: 3.80 ns; 9.52 ns against 9.90 ns). Drop the allowance for B-P12, which the write no longer needs; a later miss reopens the question. The budgets are HotSpot's, measured with JMH on the reference machine before a release; CI does not run them, since shared runners measure their neighbours. The native image's factor of two applies to a budget's value, for an image built with profile-guided optimisation, which meets every budget so read (E-P50); a native image without a profile (B-P12 took 30 to 43 ns in three measurements), a JVM with an AOT cache and Scala.js are reported, not budgeted | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25). The B-P12 part and the native-image part are corrected by Q-P55: the 9.90 ns were twice the measured pair, and E-P50 is not budget evidence |
| Q-P50 | Section 23: adopt one structural metamodel for the family, with the engine's `LogicalProperty` as the canonical descriptor (no new `PropertyDescriptor[E, V]`), one new value type `PropertyPath[E, V]` with its resolution into `ResolvedPath`, resolved by the engine and none of it in the core (23.2, ADR-P13; the placement is Q-P56)? | Yes. Every consumer needs the same four things (23.1); a typed descriptor beside Reflection's member and the logical property would be a third; the path's root is Reflection's `TypeToken`, which the core may not see. Budgets B-P14 and B-P15 proposed, decided after phase 6's measurement | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56), after the independent review (`docs/phase6/report.md`, section 2); the placement is an artifact of its own by the owner's decision Q-P56 |
| Q-P51 | How are paths written in code: (a) a macro over lambdas whose parameter has the entity's type, with `.get` on holders and `Option` as notation and the markers `each`, `eachKey`, `eachValue`, plus one capture protocol for consumer DSLs (`policy[User] { u => … }`, `query[User] { u => … }`); (b) the selector macro alone, each DSL written with selectors (`policy[User](readable(_.id))`); (c) alias instances, `Selectable` roots or generated selector classes? | (a). It is the only option that meets every constraint of the request without a second metamodel, on all platforms (23.3; E-P51, E-P52). (b) is the smaller first step and remains possible: the capture protocol is additive | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56), with the review's corrections: the selector classifies by the engine's table (E-P58), `Captured` carries a scope, `PathCapture.path` checks the exact type, both expansion orders are handled (23.3) |
| Q-P52 | Where does the Property Policy live? | In a consumer module of its own above the engine (its name the owner's, for example `scala-ee-policy`), used by the JSON mapper, forms and API layers; neither in Property nor in the JSON mapper (23.5). Its design is not part of this document | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56); what the policy must design itself (rules per type, inheritance, recursion) is stated in 23.5 |
| Q-P53 | When do paths ship? | As 1.1 after 1.0: the additions are compatible under early semantic versioning (Q-P48), and 1.0 is not delayed for them (23.10) | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56); **revised by the owner the same day: paths ship with 1.0 (Q-P60)**, since the review of phase 6 found the 1.1 plan impossible to carry out from this tree (its F4) |
| Q-P54 | Ask the siblings' owner sessions to adopt paths: the ORM to replace alias instances and its `Fetch` lambdas (ORM 4.2, 7), which reverses its decision 6 (E-O7 there); validation to name dependencies by `PropertyPath` and to build its violation `Path` as a canonical path with positions (Validation 5.4, 7.2), which in its core means admitting the path artifact under ADR-V08 and exempting `com.anjunar.scalaee.property.path` from its scan? The ORM's request names A-P11's precondition: its `Ref` must be described by Reflection (phase 6 review, F20). | Yes, now that Q-P50, Q-P51 and Q-P56 are decided, with section 23 and E-P51 to E-P54 and E-P58, as RR-P4 was asked of Reflection; their decisions are theirs (R-P16) | **[D]** 2026-12-08 (E-P78): the ORM adopts paths now, in its own repository; validation 1.0 stays as it is and adopts `PropertyPath` in 1.1, as an addition without a break |
| Q-P55 | The independent review of phase 5 found that Q-P49 rests on two errors (F3, F6). B-P12's baseline `baselineTwoUnobservedSets` already performs two `set`s (4.95 ns, E-P48), so the 9.90 ns of Q-P49 were four plain writes; read as phase 1 read it, the bound write (9.52 ns) misses the budget by 4.6 ns, and phase 1's allowance is what it needs. And E-P50 calls itself information, not budget evidence: one run, a profile trained on the harness it then measured, no allocation measured, and complexity budgets that "twice" cannot apply to. How are B-P12 and the native-image rule stated? | B-P12: "≤ twice a plain `set` plus the conversion, plus 5 ns for the context access of the implicit batch", where "twice a plain `set`" is the measured pair (phase 1's proposal, `docs/phase1/report.md` section 7; E-P18): met at 9.52 against 9.95 ns, a margin of 4 %; a later miss reopens it. The native image's factor of two applies to the time budgets B-P1 to B-P5, B-P12 and B-P13, for an image built with profile-guided optimisation; it is not yet shown: E-P50 is information **[E]**, and the rule becomes a release criterion only once it is measured as budget evidence (several process runs, a profile trained on another workload than the one measured, allocation measured). The rest of Q-P49 stands | As recommended, under the owner's delegation, 2026-12-04 **[D]** (E-P25, E-P55); the owner may revisit it |
| Q-P56 | Where do paths live? The independent review of section 23 (F1) found that validation's accepted ADR-V08 (validation draft 0.8) forbids validation's core any dependency on the Property Framework and scans its sources for the package `com.anjunar.scalaee.property`; a path type in the resolution engine would be usable by `scala-ee-validation-property` only | A small artifact `scala-ee-property-path` that depends on `scala-ee-reflection-api` only: `PropertyPath`, the selector macro, the capture protocol. The engine adds `resolve(path)`. Validation's core could use it if validation relaxes ADR-V08; that request goes through Q-P54 (23.2) | Decided by the owner, 2026-12-05 **[D]** (E-P57) |
| Q-P57 | Scala Native for paths and their resolution? The owner's request of section 23 names identical semantics on the JVM, Scala Native and Scala.js (review finding F2), Q-P14 left the engine out of Scala Native, and Reflection's api and runtime are now built for Scala Native | A Scala Native row for the path artifact and the engine: linked, run, the log compared with the golden files, as for the core; no support promise. Q-P14 is extended accordingly (15.1) | Decided by the owner, 2026-12-05 **[D]** (E-P57) |
| Q-P58 | Phase 6 measured the budgets proposed for paths in 23.8 with JMH (E-P63): a cached `resolve` from `User` 9.24 ns (3 paths cached) and 13.18 ns (1,000), from `Box[Int]` 17.53 and 35.31 ns, 0 B in every case; a selector of three steps 15.23 ns and 160 B. Are B-P14 and B-P15 decided as proposed? | Yes, as written in 23.8: both are met, the slowest budgeted case (`Box[Int]` with 1,000 paths cached) at 71 % of B-P14, and nothing in the measurement argues for another form. The deep root (`Box[Map[String, List[Folder]]]`, 49 and 88 ns) stays reported, not budgeted; the slower resolves with 1,000 paths cached are reported, not explained | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56, E-P63); the owner may revisit it |
| Q-P59 | Reflection's version: Property builds on Reflection's verified snapshot `0.1.0-SNAPSHOT` (master 0edbb13, E-P45); Reflection tagged v1.0.0 on 2026-12-05, not yet on Maven Central. Validation's owner session asked for a common move, since its form module would otherwise hold two Reflection ABIs, and for Property's artifacts in `~/.ivy2/local` for its phase V4 | Move to Reflection 1.0 after the review of phase 6 is resolved, then repeat the whole verification: Property 1.0 cannot be released on a snapshot of Reflection. Then publish one snapshot of Property (core, path artifact, engine; JVM and Scala.js) to `~/.ivy2/local`, built against Reflection 1.0, after a green verification | As recommended, by the owner, 2026-12-05 **[D]** (E-P65); the move and the publication are recorded in E-P67; until Reflection 1.0 is on Maven Central the build consumes `1.0.0-SNAPSHOT` from `~/.ivy2/local`, which E-P67 shows to be the code of its tag v1.0.0, and the CI workflow builds it from that commit's parent with the snapshot version (67db965); `1.0.0-SNAPSHOT` and `1.0.0` are not mixed in one build, as Reflection's owner session asks (reported by validation's session, not checked here); the move to `1.0.0` is made together with validation. *Draft 0.18 (2026-12-05):* the build consumes Reflection's release `1.0.0` (the tag v1.0.0, `12364f9`), from `~/.ivy2/local` until the owner publishes the family to Maven Central once every member is at 1.0; CI builds it from that commit; validation follows in its own repository |
| Q-P60 | When do paths ship? The review of phase 6 (F4) found Q-P53's "1.1 after 1.0" impossible from this tree: the only tree contains phase 6, the engine depends on the path artifact, and `publish` would release the path artifact with 1.0, unfrozen and without its API check | Paths in 1.0: the core, the path artifact and the engine ship together as 1.0, compared with one API baseline; the findings that change what compiles are decided first (Q-P61, Q-P62) | As recommended, by the owner, 2026-12-05 **[D]** (E-P65); it revises Q-P53. One variable, `SCALA_EE_API_BASELINE`, names the release for all three artifacts (`project/ApiCheck.scala`) |
| Q-P61 | What does the selector accept? The review of phase 6 (F2, F3, F5, F6) found shapes the selector accepted and the resolver did not resolve (a wildcard argument, a singleton type, an object nested in the entity, a non-public member, an `@unreflected` member, an inner class, a step into an opaque type, a refinement), shapes whose `V` was not the type reached (a covariant override, a type the root binds), compiler crashes where `V` depends on the instance, Java accessors named otherwise than by Reflection, and the exact check's rejection of numeric literals of another width (F7) | The selector accepts exactly what the resolver resolves: it rejects what Reflection does not describe or convert, each with a message; it takes member types as seen from the type reached, a wildcard by its upper bound in the macro and the resolver, a type the root binds through the root and one it does not bind by its upper bound, so that `V` is the resolved type, or in a helper over a bounded type parameter an upper bound of it; Java accessors as Reflection names them (a record component as written, `isX` over `getX`); numeric literals of another width stay rejected, documented in 23.9 | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56, E-P66, E-P67); decided before 1.0 because it changes what compiles (R-P18) |
| Q-P62 | Which expansion orders does the capture protocol support? The review of phase 6 (F1) found that the outer-first order cannot occur with the shipped API, since `rooted1` to `rooted4` are plain inline, that draft 0.14's test of it had tested the first order twice, and that its code did not work | One order: the operators first. An operator that meets a parameter the entry point already replaced fails with "the entry point was expanded before this operator …", shown by a test-only macro entry point; the lambda parameter must have the entry point's entity type (F8) | As recommended, under the owner's delegation, 2026-12-05 **[D]** (E-P56, E-P66, E-P67); criterion (7) and R-P12 revised accordingly |
| Q-P63 | Where does the bridge between this framework and JavaFX live? Asked by the JCommander architecture, whose view models are built on this framework and whose controls are JavaFX's (E-P71) | None given here: the owner decided before this document made a recommendation; the JCommander draft had placed the bridge in `scala-jfx` | Decided by the owner, 2026-12-05 **[D]** (E-P69): a module of its own in this repository, `scala-ee-property-javafx` (section 24) |
| Q-P64 | The bridge's dependencies and platforms: the core and `javafx-base` as `Provided`, a JVM row only, no UI library (24.2)? Alternatives: depend on `scala-jfx` and give its type classes instances for the core's types (this repository would depend on a UI library and its releases, while `scala-jfx` already takes the bridge's `ObservableValue`, E-P71); `javafx-base` as a compile dependency (it would fix a JavaFX version and platform classifier for every application) | Yes, as proposed (24.2) | As recommended, by the owner, 2026-12-05 **[D]** (E-P72) |
| Q-P65 | The owner of a connection: a context `FxScope` with `own`, `checkThread` and `report`, `FxScope.manual` for tests and plain JavaFX, the adapter for a UI library in the application (24.4)? Alternatives: each adapter returns a subscription the caller must close (a forgotten close leaks, and every call site handles two values); a dependency on one UI library's component model | Yes, as proposed (24.4) | As recommended, by the owner, 2026-12-05 **[D]** (E-P72) |
| Q-P66 | When does the bridge ship? Q-P60 ships the core, the path artifact and the engine together as 1.0 | Not with 1.0, which it must not delay: with the first release after phase 7, at the build's version, and in `apiCheck` from that release on (24.7) | As recommended, by the owner, 2026-12-05 **[D]** (E-P72); *revised by the owner on 2026-12-05 (draft 0.19):* since nothing was published before phase 7, the bridge ships with 1.0, together with the core, the path artifact and the engine |
| Q-P67 | (Phase 7a.) The bridge's package `com.anjunar.scalaee.property.javafx` (24.2) shadows JavaFX's root package `javafx` in every file that imports `com.anjunar.scalaee.property.*`: after it, `import javafx.scene.control.TextField` and every qualified `javafx.…` fail to compile (E-P73). Rename the package? Alternatives: `property.fx`, `property.jfx` | `property.fx`: the name collides with nothing | Keep `property.javafx`, by the owner, 2026-12-05; the trap and its workarounds are documented (24.2, the guide) **[D]** (E-P73) |
| Q-P68 | (Phase 7a.) JavaFX's list change builder builds wrong changes for some sequences of steps within one `beginChange` … `endChange`, so A-P14 fails (E-P74). How does a list delivery reach JavaFX? Alternatives: one JavaFX change per step (correct, but a batch of k steps reaches a control as k changes, against rule 3); the builder with cuts before the two known failing shapes (fragile: it assumes there are no others) | The bridge computes the change of each delivery from its steps and fires it with `fireChange`; JavaFX's builder is not used; rule 3 holds (24.5, rule 4) | As recommended, by the owner, 2026-12-05 **[D]** (E-P74) |
| Q-P69 | (Phase 7a.) Rule 2 of 24.5 said that a model listener's correction reaches the control. A control bound with `bindBidirectional` to the property of `asFxProperty` keeps the value it wrote: the correction arrives while JavaFX's binding writes, and the binding ignores changes while it writes, as between two JavaFX properties (E-P75). What holds? Alternative: a direct connection to a control's own property (`p.bindFx(control.textProperty())` with typed and `Option` variants, about six methods), whose nested write the toolkit's controls would have to take | Document the limit: the correction reaches the bridge's property, not such a control; a normalisation the control must show belongs at the control (a `TextFormatter`); the API stays, and a direct connection is added if JCommander's spike needs it | As recommended, by the owner, 2026-12-05 **[D]** (E-P75). Found afterwards: rule 9's correction of a refused write is the same case, and rule 9 says so (E-P76, section 5) |
| Q-P70 | (The ORM's XR-O2, 19.5.) The ORM loads a collection of an entity on its first access (its 4.2, 4.3, Q-O12, Q-O13): a collection property in a state "not loaded" with a loader that fills it without events, and a way for the loader to know that it runs inside a batch, a delivery or a derived value, where the ORM refuses to load (`LoadInBatch`). Into the core's API of 1.0? Alternative: the ORM's own wrapper around each collection, which every read must go through | Yes, as an addition without a break (7.9): `isLoaded` and `load()` on the read-only types, `unload(loader)` and `fill(elements)` on the writable ones, `Property.inPropagation`; every read and write loads first; `fill` is an ordinary write into the empty collection, which notifies nobody while nobody observes it | As recommended, by the owner, 2026-12-08 ("alles wie empfohlen") **[D]** (E-P77) |
| Q-P71 | (The ORM's XR-O5, 19.5; 1.1.) The shape and the rules of the containment hook (7.10): `Containment[-A]` with `left` and `entered` per element, registered with `containment(hook)` on the list, set and scalar holders, one for the holder's life; called after the holder's version moved, not before its listeners are queued as the ORM worded it; every `left` of an operation before every `entered`; a reordering `setAll` reports the element as left and entered; occurrences, not elements; a holder with a hook counts as observed for the write check of 5.4, not for `fill`; a failure of the hook keeps the change and propagates. Alternatives: a hook that receives the operation's change (`ListChange`, `SetChange`), which allocates for every operation while the ORM needs elements; cancelling a reordered element's pair in `setAll` by the list's equality, O(n·m) for an equality without a hash, while coalescing already hides the pair from the owner's listeners; several hooks per holder, which no consumer needs and which can be added later without a break | As 7.10 states. The ORM's thread agreed on 2026-12-08, with one condition: inside `Property.batch` the hook runs at once, inside the operation, not when the batch delivers, which 7.10 meets (E-P80, scenario 3) | **[D]** as recommended, under the owner's delegation of 2026-12-08 ("Kläre so viel wie möglich selbst"); built for 1.1 in draft 0.25 (E-P81) |

### 19.5 Requests of the family's other members

The other members of the Scala EE family name what they need of Property in their own documents. Recorded here on
2026-12-08 with their state; an open one waits for the owner's word, as every change of the public API does
(`apiCheck`, Q-P48). What Property asks of others is Q-P54 (19.4) and RR-P1 to RR-P4 (12.7).

| Id | From | Request | State |
|---|---|---|---|
| XR-S3 | Scala EE Servlet (its 17.4) | The rule that no suspension point lies inside a batch, a delivery or anything that holds the propagation context, stated in the guide; optionally a guard. Needed for direct style on Node.js only | The rule **met** in draft 0.20 (16.3, the guide's section 8). The guard is part of XR-O2: `Property.inPropagation` (7.9) |
| XR-O2 | Scala EE ORM (its 14.1, Q-O12, Q-O13) | Collection holders (`ListProperty`, `SetProperty`, `MapProperty`) with a state "not loaded" and a loader the ORM sets: the first read or write calls the loader, which fills the holder without events (as hydration, 14.2), then the operation proceeds; `isLoaded` tells the state; and a way to know whether the holder is inside a batch or a listener, where a load must fail (`LoadInBatch`) | **Met** in draft 0.21 (7.9; Q-P70 **[D]**, the owner's yes of 2026-12-08): `unload(loader)`, `fill`, `isLoaded`, `load()` and `Property.inPropagation`, an addition without a break (E-P77); published locally as 1.0.0-SNAPSHOT for the ORM; its cost on B-P6, B-P7, B-P8 and B-P11 measured afterwards: nothing measurable (E-P82, 17.3) |
| XR-O5 | Scala EE ORM (its 14.1 and 14.3, Q-O15, draft 0.18; the owner's decision of 2026-12-08) | A synchronous hook on the mutations of a `ListProperty`, a `SetProperty` and the scalar holder of an owned to-one entity (`Property[Option[E]]`), registered by the ORM once per holder as it sets the loader of 7.9, with which it keeps a child's `@Owner` member right: (1) called inside the mutating call, after the content changed and before the listeners are queued, also inside `Property.batch` and inside a listener; (2) with the elements that entered and left, for every mutation (`add`, `insert`, `remove`, `update` by index, `setAll`, `clear`, `retain`, a set's replacements), a moved element being neither; (3) not for hydration: `fill` and the loader's filling (14.2, 7.9) do not call it; (4) the hook's write of the element's `@Owner` member is an ordinary write, notified as usual, neither a load nor refused under `inPropagation`; (5) nothing for a holder without a hook | **In 1.1** **[D]** (E-P79), an addition without a break; nothing in 1.0. Maps are not asked. **Designed** in draft 0.24 (7.10, Q-P71 **[P]**, E-P80): entered and left from the operation's change (7.3 to 7.5), so that moved and permuted steps give neither and a replaced step gives both; occurrences of an element in a list; every `left` before every `entered`, the hook's writes coalesced with the operation in its implicit batch (11.3) and queued like a listener's (8.5); an exception from the hook keeps the change (8.7); the hook runs after the holder's version moved, which meets (1) in its purpose (7.10); maps, `retain` and a set's replacements settled (7.10); the budgets the hook touches are B-P2, B-P3, B-P6, B-P7 and B-P11, measured with and without a hook. The ORM's thread agreed on 2026-12-08 |
| XR-PP4 | The Property Policy (its 11.1) | None for the API. The policy's place in this repository in the documents, and two notes in section 23: the example of 23.4 shows a policy per root where rules are per type, and rules by route are not taken up | **Met** in draft 0.20 (23.4, 23.5) |
| XR-UI1 | Scala EE UI (its 21.4) | Published Scala Native artifacts of the core, which link and run unpublished today | **After 1.0.** Q-P57 **[D]** publishes no Native row in 1.0; Scala EE UI needs them for its iOS row (UI7), which is not part of its 1.0 |
| XR-UI5 | Scala EE UI (its 21.4) | A way for a test to read how many listeners a holder has; optional | **After 1.0**, as an addition (a test-kit reading, not the core's API) if the owner wants it |
| XR-V1 | Scala EE Validation (its 15.4) | Nothing beyond 12.9; that `LogicalProperty.annotations` carries constraints declared on case-class constructor parameters that hold properties | Nothing asked of the core; the check is Validation's (its A-marked 15.4) |
| XR-J2 | JSON Mapper | None | |

---

## 20. Incremental implementation roadmap

The owner approved this document on 2026-12-03 by accepting Q-P1 to Q-P35 and ADR-P01 to ADR-P12 (E-P13). Phase 0 is done. Phase 1 was implemented, reviewed and verified on Windows (E-P24, `docs/phase1/report.md`), phase 2 likewise under the owner's delegation (E-P25; E-P26 to E-P32, `docs/phase2/report.md`), phase 3 under the same delegation (E-P33 to E-P37, `docs/phase3/report.md`), phase 4 likewise (E-P38 to E-P41, `docs/phase4/report.md`), and phase 5 likewise up to what is the owner's, publishing and the first CI run (E-P42 to E-P50, `docs/phase5/report.md`). Phase 6, section 23, followed the owner's delegation of 2026-12-04 and his decisions of 2026-12-05 and is done (E-P56, E-P57; E-P60 to E-P64, `docs/phase6/report.md`); it was independently reviewed, every finding is resolved, and paths ship with 1.0 (E-P65 to E-P67; Q-P59 to Q-P62). Phase 7, the JavaFX bridge (section 24), was decided in draft 0.16 (Q-P63 to Q-P66, ADR-P14; E-P69, E-P72); the owner started it on 2026-12-05, and 7a is implemented and verified, with the owner's decisions on the three questions it raised (Q-P67 to Q-P69; E-P73 to E-P76, `docs/phase7/report.md`); 7b is JCommander's. Each phase ends with a report in `docs/phaseN/` with evidence, as in Reflection.

| Phase | Goal | Deliverables | Depends on | Size |
|---|---|---|---|---|
| 0 | Architecture | This document; the owner's decisions on 19.4 and 18.1 | n/a | done (2026-12-03, E-P13) |
| 1 | Scalar core on three platforms | `Observable`, `ReadOnlyProperty`, `Property`, `Subscription`, `Subscriptions`, `Equality`, `computed`, `map`, `bind`, `bindBidirectional`, `Property.batch`, the propagation engine of sections 5 and 8; `projectMatrix` build (JVM, Scala.js, Scala Native link check); the conformance suite's scalar part with golden logs on the JVM, a native image and Node.js; forbidden-API scan; JMH for B-P1 to B-P5, B-P9, B-P10, B-P12, B-P13 | 0 | Done and reviewed (2026-12-03, E-P24, `docs/phase1/report.md`) |
| 2 | Collection properties | `ListProperty`, `SetProperty`, `MapProperty` and their read-only types, change types, adapters, `setAll`, logs and folds; property-based conformance (the mirror invariant); JMH for B-P6 to B-P8 and B-P11 | 1 | Done and reviewed (2026-12-04, E-P26 to E-P32, `docs/phase2/report.md`) |
| 3 | Resolution engine | `PropertyResolver`, `PropertyModel`, the logical kinds of 12.4, `describe`; tests against Reflection's plugin on the JVM and in a native image; on Scala.js as soon as RR-P1 is met | 2; Reflection phase 3 (done) | Done (2026-12-04, E-P33 to E-P37, `docs/phase3/report.md`), on Scala.js too |
| 4 | Consumer pilots | (a) a JSON merge prototype on the engine (two phases, batch, `setAll`), (b) the forms and list rendering of `scalajs-ui` moved onto the core in a branch, (c) an ORM-style dirty tracker over a test schema, (d) one Saga Engine declaration state (HUD or inventory) on properties; each pilot's findings fed back as changes or decisions | 3 | Done (2026-12-04, E-P38 to E-P40, `docs/phase4/report.md`); all four pilots in `pilots/` of this repository, since `scalajs-ui` is read-only for this project: (b) reproduces its guards, and the list rendering is measured as rows re-created (E-P38) |
| 5 | 1.0 | Benchmarks of 17.4 complete, budgets confirmed or re-based by the owner; API freeze with MiMa and TASTy-MiMa; documentation; publishing | 4 | Done up to the owner's part (2026-12-04, E-P42 to E-P50, `docs/phase5/report.md`) and independently reviewed (E-P55): budgets decided under the delegation (Q-P49, Q-P55), `apiCheck` with MiMa and TASTy-MiMa (Q-P48), the CI workflow, the user guide; the reviews of phases 3 and 4 resolved. Publishing and the first CI run need the owner (no remote yet) |
| 6 | Unified property metamodel (section 23) | 6a the artifact `scala-ee-property-path` (paths, the selector macro, the markers) and the resolution of paths in the engine, both with Scala Native rows; 6b the capture protocol for consumer DSLs, with scopes; 6c pilots: a policy over paths, a path-to-JPQL adapter, an ORM-style query and fetch plan; JMH for B-P14 and B-P15 (23.10) | 3 and 5; Q-P50 to Q-P53 under the delegation (E-P56), Q-P56 and Q-P57 by the owner (E-P57); released with 1.0 (Q-P60, revising Q-P53) | Done under the delegation (2026-12-05, E-P60 to E-P64, `docs/phase6/report.md`): every criterion of 23.10 met; B-P14 and B-P15 decided (Q-P58); independently reviewed, every finding resolved (E-P65 to E-P67; Q-P59 to Q-P62); Q-P54 and A-P13 the owner's |
| 7 | JavaFX bridge (section 24) | 7a the module `scala-ee-property-javafx` (JVM): `FxScope`, the adapters, its scan, a conformance program, mirror and leak tests; 7b a consumer spike in JCommander's repository (24.7) | 5; Q-P63 to Q-P66, decided (E-P69, E-P72) | 7a done in draft 0.17 (`docs/phase7/report.md`; Q-P67 to Q-P69); 7b JCommander's |
| 8 | 1.1 | XR-O5 (19.5): the synchronous hook on the mutations of list, set and scalar holders for the ORM's `@Owner` members; conformance and mirror tests for it; JMH for B-P2, B-P3, B-P6, B-P7 and B-P11 with and without a hook; `apiCheck` against 1.0 | 5 to 7; Property 1.0 published; the ORM's requirements (its 14.1, XR-O5, and 14.3) | Decided for 1.1 by the owner (2026-12-08, E-P79); designed and modelled in draft 0.24 (7.10, Q-P71, E-P80); built and verified in draft 0.25 (E-P81) |

Phases 1 and 2 could be one; they are split so that the scalar semantics, which everything else rests on, are reviewed on their own first. Phase 3 can start in parallel with phase 2 for scalars. Phase 4's pilots are independent of each other.

---

## 21. Acceptance criteria

### Phase 1

1. Every rule of sections 6, 8, 9, 10 and 11 for scalars has at least one conformance scenario, and the scenario's event log is identical on HotSpot, in a native image built with `--exact-reachability-metadata` and no metadata file, and on Node.js after `fastLinkJS` and `fullLinkJS`.
2. The scenarios include at least:
   * equality: the rows of 6.2, and the [U] rows (`NaN` in containers) pinned per platform;
   * suppression, and coalescing A→B→A;
   * the diamond of 8.4; cut-off (a body not re-run when its dependency's value did not change);
   * queued reentrancy of 8.5 (dependent reset, self-normalisation), with G1 to G3 checked;
   * the flag idiom inside a batch (showing why it fails) and `skipPending()` inside a batch replacing it, also when called for a later listener during a delivery;
   * both propagation limits, with the set-aside observables (scalar and derived) delivering their kept changes at the next change that reaches them; a batch writing more than 100,000 observed properties meets no limit; a graph handed between threads meets no limit;
   * a listener exception collected with later ones suppressed; the same throwable rethrown by two listeners collected once; a cached failure not collected again; a fatal error resetting the context; a `boundary.break` out of a batch body with a failing listener;
   * closing during a delivery; registering during a pending batch with its baseline; registering a change listener on a stale derived value inside a batch (the case `batch { a.set(2); d.onChange(L); a.set(3) }` delivers `(4, 6)` to `L`); a cold derived value becoming hot and cold again while queued (the drain skips the stale queue entry); a derived value whose delivery fails and later recovers (events carry values, never failures); an invalidation listener registered on an invalid derived value;
   * `observe` with a failing first call, and with a first call that writes;
   * `bind`, `unbind` with an undelivered change, a cold computed over a property that is bound, written through its source and unbound (no stale value), rebind rejection, bind cycles, a failing listener during `bind` and `bindBidirectional`;
   * bidirectional binding: both sides written in one batch (the last write wins), a correction through the partner, conversion with `"007"`, a failing conversion, rings, self-binding and double binding rejected;
   * computed cycles, detected again on every later read; a write inside a body of an observed property rejected before anything is stored; a tracked read through a closed tracker rejected;
   * nested batches; an exception in a batch body.
3. Hot and cold derived values: a cold computed value and an unobserved bound property are unreachable after the program drops them (JVM leak test).
4. The budgets of phase 1 (20) measured with JMH and the allocation profiler; each met, or reported with a proposal to the owner.
5. The forbidden-API scan of 22.4 passes; Scala.js and Scala Native link the conformance program.

### Phase 2

1. Every operation of 4.3 produces the steps of 7.3 to 7.6, checked against a table of expected steps, including `Moved` per its definition and `netRemoved` / `netInserted`.
2. Property-based: for random operation sequences (all operations, including sort, move and `setAll`) in random batch groupings, with listeners registered and closed at random points and with reentrant writes from listeners, a mirror updated only from delivered changes satisfies the invariant of 7.3 at every delivery and equals the collection when each drain ends; on the JVM and Node.js.
3. Set and map baselines: listeners registered at different points of one batch each receive the net change from their own baseline; removing an element and adding an equal other instance is no change, identically on every platform; a map value replaced by an equal instance is no change.
4. Iterators fail fast on concurrent modification; adapters reflect live state and have no mutation methods; bulk operations with the collection's own adapter as argument are defined.
5. The budgets of phase 2 (20) measured.

### Phase 3

1. The classification of 12.3 and the writability rules of 12.4, including `var` holders, read-only declared holders that hold writable instances, aliases, generic classes, holders of holders, `def` holders (`isStable = false`), containers of holders reported as plain, inherited members from traits and annotations, are tested against Reflection's plugin, on the JVM and in a native image with identical lines.
2. `describe` prints one line per member with its classification and reason; `Scalar.set` rejects a value of a wrong, checkable class.

### Phase 4

1. Each pilot runs and reports what it needed changed. The JSON pilot merges a nested graph with lists into existing objects in one batch, keeps identities, listeners and bindings, and produces no event for unchanged values. The forms pilot classifies each existing guard (cycle workaround or own-write filter) and replaces each with queued delivery or `skipPending()`. The ORM pilot tracks scalar and collection changes with each strategy of 14.3 and refreshes a managed entity with `skipPending()`. The Saga pilot keeps its per-frame path allocation-free. Met on 2026-12-04 (E-P38 to E-P40, `docs/phase4/report.md`), the Saga pilot's path allocation-free in frames in which no input changes (a frame that rebuilds the view allocates 320 bytes on C2; 17.5, E-P40); the forms pilot found a third replacement, `bindBidirectional` with a conversion, for a cycle guard around a conversion that is not idempotent (10.4). The independent review found no blocker and no major error; its three minor and four informational findings are resolved (E-P46): the ORM pilot's refresh skips only the properties it writes (Q-P46), the conformance program pins every row of 7.4's table and the limit, and `setAll` survives an equality that is not a function of its arguments (Q-P47).

### Phase 5

1. All budgets met or re-based by the owner; API frozen; MiMa and TASTy-MiMa in CI; CI green on Linux and Windows for every platform row.

State on 2026-12-04 (`docs/phase5/report.md`, section 3): every budget met on HotSpot and decided under the delegation, B-P12 re-based to phase 1's allowance after the independent review of phase 5 found that Q-P49 had compared it with four plain writes (Q-P49, Q-P55; E-P47, E-P48). The API check is in place, including the internal members that the inline `Property.batch` compiles into its callers, and the freeze takes effect with the first release (Q-P48, E-P43, E-P55). The workflow runs MiMa and TASTy-MiMa on both operating systems and both Scala versions, and compares with the release on the 3.9.0 rows. It has not run yet, because the repository has no remote; locally on Windows every platform row passes on both Scala versions (E-P49). Open, and the owner's: the repository and its first CI run, and publishing.

### Phase 6

1. The criteria (1) to (11) of 23.10: paths resolve as specified and identically on HotSpot, in a native image, on Node.js after `fastLinkJS` and `fullLinkJS` and on Scala Native; `V` equals the resolved `valueType` for every shape; every rejection of E-P58 and every selector mistake of E-P51 is a negative compile test on both Scala versions; the path artifact uses no class of the core and only Reflection's api; `apiCheck` covers the expansion targets and shows additions only; the requested `policy` and `query` forms, a self-join and a correlated subquery give the expected paths, scopes and slots on all targets, with no entity constructed or read, through plain and transparent entry points, the reverse expansion order refused (Q-P62); the pilots run on the JVM, Node.js and Scala Native; B-P14 and B-P15 measured; the compile time of 100 queries measured.

State on 2026-12-05 (`docs/phase6/report.md`, section 8): all eleven criteria met on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image, on Node.js (`fastLinkJS`, `fullLinkJS`) and on Scala Native, in a clean run with a fresh build cache (E-P64); `apiCheck` and a test against a reconstructed baseline show additions only (E-P60); the 3.9.0 artifacts work under an application compiled with 3.10.1 (E-P61); B-P14 and B-P15 met (E-P63); 100 queries add 1.1 to 1.5 s warm and 4.1 to 5.0 s cold (E-P62). The independent review of phase 6 found 20 findings, none a blocker; each is resolved or, where the limit stays, documented, and every criterion holds again, as revised, on Reflection 1.0 (`docs/phase6/report.md`, section 15; E-P66, E-P67). Open, and the owner's: Q-P54 and A-P13.

### Phase 7

1. The criteria (1) to (5) of 24.7. Criterion (6), the consumer's spike, is reported, not a release criterion.
2. 7a done (draft 0.17): criteria (1) to (5) met on Scala 3.9.0 and 3.10.1 (E-P74, E-P76; `docs/phase7/report.md`).

---

## 22. Cross-platform test strategy

### 22.1 Layers

| Layer | What | Where |
|---|---|---|
| L1 Unit | Nodes, versions, marking, logs and folds, diff, the context; white-box where the internal package needs it | JVM, Node.js |
| L2 Conformance | Scenario programs that print a deterministic event log | JVM, native image, Node.js (`fastLinkJS`, `fullLinkJS`), Scala Native link check |
| L3 Property-based | Random operation sequences against the mirror invariant (7.3), the net-change rules (7.5, 7.6) and G1 to G3 | JVM, Node.js |
| L4 Integration | The resolution engine against Reflection's plugin; consumer pilots | JVM, native image |
| L5 Benchmarks and leak tests | 17.4 | JVM, native image harness, Node.js |
| L6 Static checks | Forbidden-API scan, link check, compile checks of negative cases (untracked read outside `computed`, implementing a read-only trait) | JVM bytecode, Scala.js linker, compiler |

### 22.2 Conformance logs

A scenario is a small program that builds properties, registers recording listeners and performs mutations; every listener call appends a line (`#3 name change ("", "Ann") get=Ann`). Each platform must print every scenario from the golden files exactly once and match the corresponding log. The test suite formats values without platform-specific number formatting or class names (Refl. 13.7). The unsupported cases of 6.2 (`NaN` in containers, in sets and as keys) have per-platform golden files, so that a change of their behaviour is noticed **[D]**. This follows Reflection's and CDI's practice of identical lines across platforms (Refl. 14; CDI 18).

### 22.3 Property-based tests

Generators produce operation sequences over lists, sets and maps, batch boundaries, listener registrations and closings at random points, `skipPending()` calls, and reentrant writes from listeners. Oracles: for every delivery, the steps applied to the listener's mirror give the collection as it was when the delivery began (recorded by the test harness at delivery start); when each drain ends, every mirror equals the collection; each delivery calls each listener at most once; no closed listener is called; G1 to G3. A test library (ScalaCheck or MUnit's) is a test dependency only **[D]**.

### 22.4 Static checks

* **Forbidden APIs** in the core's bytecode: `java.lang.reflect`, `java.lang.ref`, `java.lang.invoke` except what the compiler emits for lambdas and string concatenation, `ServiceLoader`, `Class.forName`, `monitorenter`, `java.util.concurrent.locks` and atomics, file and class-path APIs, the packages `com.anjunar.scalaee.reflection` and `com.anjunar.scalaee.cdi`, and `scala.scalajs.js` in shared code. The scanner is Reflection's approach (Refl. 13.5), written in Java against the JDK class-file API.
* **Link check**: a conformance program linked with `fastLinkJS` and Scala Native's `nativeLink`, which is what catches JVM-only APIs in shared code (Refl. 13.7).
* **API compatibility** (phase 5): `apiCheck` runs MiMa and TASTy-MiMa on a self-test, on the core and the engine against themselves, and against the last release, including the internal members that the inline `Property.batch` compiles into its callers; CI runs it on both operating systems and both Scala versions and compares with the release on the 3.9.0 rows, the version the release is built with (3.4, Q-P48; E-P43, E-P55). The resolution engine's scan also forbids Reflection's SPI and internals (`…/reflection/spi/`, `…/internal/`, `…/intercept/`): the engine uses Reflection's API only (3.1; E-P44). The path artifact's scan forbids the same and, in addition, every class of the core: it names the core's holders by class name only (23.2).
* **The JavaFX bridge** (section 24, phase 7a; `javafxForbiddenApiCheck`): its scan forbids, in the bridge's own bytecode, the list above, every JavaFX package outside `javafx.beans`, `javafx.collections` and `javafx.util`, JavaFX's `Weak…Listener` classes and the core's internal package. The core's scan does not change, so JavaFX cannot enter the core **[D]** (Q-P64). The one exception is what the inline `Property.batch` compiles into every caller, the bridge included: the internal `Context` and its members `current`, `enterBatch`, `exitBatch` and `failedInBatch`, which are API for that reason (E-P55, `api-check/exclusions.txt`); the scan allows exactly those references **[V]** (E-P76).

### 22.5 Matrix

Scala 3.9.0 LTS and 3.10.1 Next; JDK 25 (HotSpot) and GraalVM 25.3 native image; Scala.js 1.23 on Node.js; Scala Native 0.5.12 or later as a check without a support promise, for the core and, since phase 6, for the path artifact and the engine (Q-P14, Q-P57); the JavaFX bridge, once built, on HotSpot and in a native image only, against OpenJFX 25 (24.2, Q-P64); Linux and Windows in CI, as the family's projects run **[D]**.

---

## 23. Unified property metamodel

**Status.** Proposed in draft 0.11 (2026-12-04) at the owner's request *Scala EE Property – Unified Property Metamodel*, reviewed independently (Claude Fable, effort max, a nested session, E-P56) and revised in draft 0.13 (2026-12-05): the review found 8 major, 10 minor and 4 informational findings and no blocker, and left the mechanism standing; every finding was checked here and is resolved in this section (`docs/phase6/report.md`, section 2; the review's own report is `docs/phase6/section23-review.md`, a record, not evidence). The owner decided two of the findings himself: paths live in an artifact of their own that needs Reflection's api only (Q-P56), and paths and their resolution get a Scala Native row (Q-P57) (E-P57). Q-P50 to Q-P53 and ADR-P13 are decided as recommended under the owner's delegation of 2026-12-04 (E-P56); Q-P54, the requests to the siblings, waits for the owner's own yes. The section changes no rule of sections 4 to 17: the core is untouched; a new artifact holds paths, and the resolution engine resolves them beside its models. Phase 6 implements it (23.10, 21). Four experiments ground it: selectors, their compile errors and two consumer DSLs, on the JVM with Scala 3.9.0 and 3.10.1, on Scala.js and on Scala Native **[V]** (E-P51); the resolution of paths through the real engine on Reflection's generated metadata, on the JVM **[V]** (E-P52); the path artifact compiled without the core, with `V` computed as the resolver reaches it and every member of a holder, an `Option` or a collection rejected, on both Scala versions **[V]** (E-P58); the inventory of what it would replace in the existing application **[V]** (E-P53, E-P59). **Phase 6 implemented it** (draft 0.14): every criterion of 23.10 is met on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image, on Node.js and on Scala Native; three pilots needed no change to Property; B-P14 and B-P15 are met and decided (Q-P58) **[V]** (E-P60 to E-P64, `docs/phase6/report.md`). Where the built API differs from the draft, 23.4 says so.

**Guiding principle.** One semantic property metamodel, several independent consumers. Reflection describes classes, members and types; Property describes logical properties and the paths between them; the Property Policy decides visibility and access; the JSON mapper encodes, decodes and validates input; the SQL DSL and the ORM query and persist. Nothing SQL-, JSON- or policy-specific enters Property, and every dependency points towards the foundations (3.2). The requested DSL syntax is a goal, not a justification: 23.3 weighs each mechanism against its cost.

### 23.1 The existing metamodels

Seven descriptions of "a member of a type" exist or are proposed in the family and in the application that will use it:

| # | Metamodel | Where | What describes a property | How code names one | Instance-free | Platforms |
|---|---|---|---|---|---|---|
| 1 | Reflection's descriptors | `scala-ee-reflection` (12.2) | `ClassDescriptor[T]`, the member `Property[T, V]` (name, kind, `Type`, declaring class, getter and setter dispatch, annotations), `TypeToken[T]` | by name, `descriptor.property("name")`; types through `TypeToken` | yes | JVM, native image, Scala.js; api and runtime built for Scala Native (E-P57) |
| 2 | The engine's logical model | this project (12.4) | `PropertyModel[T]` and `LogicalProperty[T]`: kind, logical value, element, key and value types, writability, stability | by name, `model.property("name")` | yes | JVM, native image, Scala.js |
| 3 | The JSON mapper's schemas, the old Property Policy | `json-mapper` 1.2.0 `BeanSchema[T]`, `schema.property.Property[T, V]`, `VisibilityRule[E]`; used by the application | an accessor, a descriptor and a rule class per member; nested schemas found lazily through a provider with Java reflection | `property(_.member, classOf[Rule])`, `reference`, `list`, `set`: a macro of `scala-reflect`, one member deep | the schema yes; a rule decides per instance (`isVisible(instance, property)`) | JVM |
| 4 | The JPA metamodel behind the Hibernate DSL, and the search framework | `json-mapper` `EntitySchema` (its properties implement JPA's `SingularAttribute`, `SetAttribute`, `ListAttribute` and delegate to the `EntityManager`'s metamodel); the application's `RepositoryContext` and `platform/hibernate/search` | the JPA attribute | `root.get(Audio.schema.visibility)`; strings `X.schema.member.name`, `root.get[T]("member")`, `query("member" -> …)`; JPQL strings; sort keys by name from the request | yes, but a schema is constructed with an `EntityManager` | JVM |
| 5 | Alias instances of the ORM draft | `scala-ee-orm` draft 0.2, 4.2 and 7; its decision 6 proposes them "instead of a generated metamodel, or macros" (E-O7 there) | none of its own: the holder *instance* of an alias object, mapped back through the engine's `instance(alias)` | lambdas over alias instances; fetch plans `Fetch[Order](_.customer, _.lines.each(_.product.andThen(_.manufacturer)))` | no: the entity's constructor runs per alias, values are readable | all |
| 6 | Validation's references and paths | `scala-ee-validation` draft 0.8, 5.4 and 7.2; its core depends on Reflection's api only and scans its sources for the package `com.anjunar.scalaee.property` (ADR-V08) | `PropertyRef` (a name checked by a selector macro); `Path` of `PathNode.Property`, `Index`, `Key`, `MapKey` for violations | `dependency(_.start)`, one member deep | yes | all |
| 7 | `scalajs-ui`'s JSON and forms | `scalajs-ui` (2.2) | the string `"ui.core.state.Property"` and `scala-reflect` macros | names | yes | Scala.js |

Rows 1 and 2 are read in 12.2 and 12.4 **[V]** (E-P4, E-P33), rows 3 and 7 in 2.3 and 2.2 **[V]** (E-P7, E-P6), rows 3 and 4 in the application, with the counts below **[V]** (E-P53, E-P59), row 5 in the ORM's draft **[V]** (E-P54), row 6 in validation's draft 0.8 (E-P57, which records the reading).

**What they share.** Every consumer needs the same four things: (a) *one attribute of one type*, with its value type, its kind (scalar, list, set, map, plain) and whether it can be written; (b) a *chain* of attributes through nested objects, collections and maps; (c) a *stable key* under which rules, plans and caches are kept; (d) a *typed way to name* such a chain in code, checked by the compiler. They differ only in what they attach to it: access rules, JSON names, SQL aliases and joins, positions in an instance (indices and keys).

**What is duplicated.** (a) exists twice in the new family by design, as the member and as the logical property (layers 1 and 3 of 12.1), and once more in each old metamodel. The application restates its entities in 136 schema classes with 715 member declarations (424 `property`, 253 `reference`, 36 `list`, 2 `set`), 614 of which name a rule class; the rules proper are 23 classes **[V]** (E-P53, E-P59). Its criteria queries select through the schemas 47 times, through the schemas' names, as strings, 50 times, and through string literals `root.get[T]("member")` 10 times; 16 selections `query("member" -> …)` name members by string; there are 9 criteria subqueries, and 191 queries are JPQL strings on one line **[V]** (E-P53, E-P59). Beside them, a search framework of its own (`platform/hibernate/search`, 550 lines) binds request parameters to search beans whose fields carry `@RestPredicate` (52) or `@RestSort` (41) with a CDI provider (49 predicate and 40 sort providers), and sorts by property names that arrive with the request, admitted when the schema's rule for that name is publicly visible (`QuerySurface.isSortable`) **[V]** (E-P59). (b) and (c) exist only implicitly: nested schemas, JPA `Path` chains, alias graphs, validation's instance paths. (d) exists three times, with three mechanisms: `scala-reflect`'s macro, validation's selector macro, and the ORM's alias instances.

**What is reused.** Reflection for classes, members, types and `TypeToken` (12.2); the engine's logical properties with their caches per class and applied type, unchanged (12.4, Q-P43); validation's finding that a selector macro yields exact types and compile errors (Validation 5.4, E-V16 there); the ORM prototype's finding that typed operators on the covariant `ReadOnlyProperty[+T]` let the compiler widen `T` and accept `o.status === 5` (ORM 7, E-O7 there; reproduced, E-P51, mistake N3), which the capture protocol answers with an exact type check (23.3). **Not reused:** the schemas of rows 3 and 4, which restate what Reflection already knows, are JVM-only, and in row 4 need an `EntityManager` to exist; alias instances (23.3).

### 23.2 Target architecture

```text
 Scala EE Reflection api                     ClassDescriptor, member Property[T, V], Type, TypeToken
      ▲                 ▲
      │        scala-ee-property-path        PropertyPath[E, V], PathStep, the selector macro and markers,     (new)
      │        (Reflection's api only)       PathCapture, PathScope, Captured
      │                 ▲
      │                 │        scala-ee-property (core)    holders; unchanged, knows neither Reflection nor paths
      │                 │                ▲
 scala-ee-property-resolution                PropertyResolver, PropertyModel, LogicalProperty (12.4);
                                             resolve(path), ResolvedPath, ResolvedStep                         (new)
      ▲
 consumers: the Property Policy, the JSON mapper, the SQL DSL and the ORM, validation's property module, UI binding.
 A consumer that names paths but resolves none (validation's core, if ADR-V08 admits it) uses the path artifact alone.
```

| Concept | What it is | Type | Identity and equality | Where |
|---|---|---|---|---|
| Logical property | one attribute of one described type: the canonical descriptor | `LogicalProperty[E]` | one object per resolver, type and member | engine, exists (12.4) |
| Model | the logical properties of one class or applied type | `PropertyModel[E]` | one per resolver and type, cached (Q-P43) | engine, exists |
| Canonical path | a root type and a sequence of steps | `PropertyPath[E, V]` | a value: equal when root type and steps are equal | path artifact, new **[D]** |
| Resolved path | a canonical path with the logical property and the reached type of each step | `ResolvedPath[E, V]` | one per resolver and canonical path, cached | engine, new **[D]** |
| Contextual use | a canonical path in a context: an SQL alias, an instance's indices, a JSON position, an access rule | the consumer's | the consumer's | consumers |

Rules **[D]** (Q-P50, Q-P56, Q-P57; ADR-P13):

1. **The canonical descriptor is the logical property.** No `PropertyDescriptor[E, V]` is introduced. It would be a third typed member descriptor beside Reflection's `Property[T, V]` and `LogicalProperty[E]`, and its `V` can be supplied soundly only by code the compiler checks; run-time resolution knows `V` only as a `Type`. The typed view of one property is a path with one step.
2. **The one new concept is the canonical path.** `PropertyPath[E, V]` holds a root type, as Reflection's `TypeToken[E]`, and its steps; no instance, no resolver, no context. `E` is the root's Scala type. `V` is the type the resolver reaches at the last step (23.3): a scalar's logical value type, otherwise the last member's declared type, after a marker the element, key or value type. Both are fixed by the compiler where the path is written.
3. **Resolution at run time on generated metadata.** The engine resolves a path step by step, through the models it already builds from Reflection's descriptors, into a `ResolvedPath`; models are cached per type as today, resolved paths per canonical path. Nothing is generated beyond Reflection's descriptors, and nothing uses run-time Java reflection.
4. **Selectors are lambdas whose parameter has the entity's type.** A macro turns the lambda into a path at compile time; the lambda is never called, so no entity is constructed, no value is read and nothing is loaded (23.3).
5. **Context belongs to consumers.** SQL aliases, joins, indices, JSON names and positions, and access rules are attached to canonical paths by the consumer. For DSLs whose lambdas take entity parameters and name several paths, the path artifact offers one capture protocol that hands the consumer each path together with the scope and position of the parameter it starts at (23.3, 23.4).
6. **Placement.** Paths live in `scala-ee-property-path`, package `com.anjunar.scalaee.property.path`, which depends on `scala-ee-reflection-api` only. It recognises the core's holder types by the names of their type constructors, from the closed table of 12.3, never as types, so it compiles and is used without the core **[V]** (E-P58: the library compiled alone; an application without the core on its class path uses it). The resolution engine depends on it and adds `resolve(path)`, since only the engine knows both the core and Reflection (3.2). The core is unchanged and knows neither. Decided by the owner (Q-P56, E-P57): validation's core may not depend on the Property Framework (ADR-V08), so a path type in the engine would have been usable by `scala-ee-validation-property` only; whether validation admits the path artifact is its decision (Q-P54).
7. **Platforms.** The path artifact and the engine are built for the JVM, a native image and Scala.js, as the engine is, and get a Scala Native row: linked, run, and their logs compared with the golden files, as the core's, without a support promise. Decided by the owner (Q-P57, E-P57), which extends Q-P14; Reflection's api and runtime are built for Scala Native (E-P57).

### 23.3 Technical realisation of the resolution

**From a selector to a canonical path (compile time).** The macro walks the lambda's body from the parameter outwards. At each element it classifies the type reached by its type constructor, with the engine's closed table (12.3) and the closed table of standard collections below, never by subtyping, so that the macro accepts exactly what the resolver resolves and `V` is the type the resolver reaches **[V]** (E-P58, on Scala 3.9.0 and 3.10.1; the independent review had found the spikes' macro deciding by subtyping, F5, F6). The independent review of phase 6 found more than a dozen shapes outside that table where the two still disagreed, or the compiler crashed (its F2, F3); they are now decided (Q-P61) and tested **[V]** (E-P66, E-P67):

| The type reached, by its constructor | What may follow | Step | Example |
|---|---|---|---|
| an entity: a public class outside `scala.*` and `java.*` that Reflection describes, top-level or nested in an object; a type parameter by its upper bound | a parameterless public member declared outside the standard library, not `@unreflected`: `val`, `var`, `lazy val`, parameterless `def`; a non-public one only of a class whose companion derives `PrivateAccess` (12.3) | `Member(name)` | `_.name`, `_.nick` (plain), `_.label` (a `def` holder) |
| a scalar holder, `ReadOnlyProperty[T]` or `Property[T]`, as a member's declared type | `.get`: notation for the holder's value, never a read, since the lambda is not run; nothing else | none | `_.home.get.street` |
| `Option[T]`, declared or a holder's value | `.get`, notation, followed by a member of `T`; a path does not end with it | none | `_.billing.get.city`, `_.shipping.get.get.street` |
| a list or set holder, a collection of the closed table | `.each` | `Element` | `_.addresses.each.city`, `_.legacy.each.street` |
| a map holder, a map of the closed table | `.eachKey`, `.eachValue` | `Key`, `Value` | `_.quotas.eachValue.street` |
| anything else: a holder held as a value (`Property[Property[Int]]` after `.get`, 12.3), a standard library type other than `Option` and the table (`String`, `Some[A]`), a union, an intersection, an opaque type | nothing: the path may end here | none | `_.pp.get`, `_.maybe` |
| a singleton type (`keeper.type`), a refinement (`Property[String] { def extra: Int }`), an inner class of a class or trait, an object nested in the entity | nothing: such a member is rejected, since Reflection does not describe or convert it (Refl. 7.4) | none | — |

`V` is the type reached at the end: `PropertyPath[User](_.name)` and `PropertyPath[User](_.name.get)` are both `PropertyPath[User, String]`, `_.addresses` is a `PropertyPath[User, ListProperty[Address]]`, `_.billing` a `PropertyPath[User, Option[Address]]`, `_.pp` a `PropertyPath[User, Property[Int]]` and `_.maybe` a `PropertyPath[User, Property[String] | Null]`; each ascription compiles and a wrong one is rejected **[V]** (E-P58). Without explicit nulls Scala treats `T | Null` as `T`, so the resolver's `Property[String] | Null` and the selector's `Property[String]` count as equal (23.9). The member's type is taken as seen from the type reached, so a covariant override in a subclass gives the subclass's type (`PropertyPath[Sub](_.title)` is `String` where `Base.title` is `Any`). A wildcard argument is taken by its upper bound, in the macro and in the resolver alike: `_.w` for `Property[? <: Animal]` is `Animal`, `_.ws.each` for `ListProperty[? <: Animal]` too. A class type parameter or an abstract type member that the root binds is seen through the root (`PropertyPath[LongKeyed](_.key)` and `PropertyPath[Ticket](_.id)` are `Long`); one the root does not bind is widened to its upper bound **[V]** (E-P67: `paths-value-types`, 48 rows). A trailing `.get` on an `Option` is rejected because it would give a second `V` for the same canonical path. `V` is computed by a transparent macro: the path artifact cannot name the core's holder types in an overload (E-P58); an IDE that does not expand macros sees `PropertyPath[User, ?]` (A-P13). A conformance test compares `V` with the resolved `valueType` for every row of the table (23.10, criterion 2).

The compiler rejects, each with a message that names the cause **[V]** (E-P58, both Scala versions): a member of a holder, an `Option` or a collection (`_.addresses.size`, `_.name.isBound`, `_.billing.isEmpty`, `_.tags.size`), a trailing `.get` on an `Option`, a step into a holder held as a value (`_.pp.get.get`), into a standard type (`_.name.get.length`, `_.some.get.get.street`) or a union (`_.maybe.get`), a member of `Any` (`_.##`), a marker on a receiver without elements or entries (`_.buffer.each` for an `ArrayBuffer`, `_.name.each`, `_.quotas.each`, `_.addresses.eachKey`), a method with arguments and another object (`u => User().name`); and **[V]** (E-P51) an operator, a conditional and a local value. Where the selector does not type at all (`_.home.street`, `.get` missing), the type checker's own message names the cause. The markers `each`, `eachKey` and `eachValue` exist only in paths: they expand to `@compileTimeOnly` methods, which Scala 3 checks after macro expansion, so a use the selector consumed is fine and any other fails to compile ("each may only be used inside a property path") **[V]** (E-P51, E-P58). A marker on a receiver without elements expands to a marker of its own rather than failing: a transparent extension whose expansion fails is reported as "value each is not a member of …", which hides the cause (E-P58).

The root's `TypeToken[E]` is derived where the selector is written, by Reflection's macro; for a type parameter it needs a `TypeToken` in scope and does not compile without one, so a generic method writes `def boxed[T: TypeToken] = PropertyPath[Box[T]](_.value)` **[V]** (E-P52). A type parameter with an upper bound is classified by the bound: `def idPath[E <: Base: TypeToken] = PropertyPath[E](_.id)` is a `PropertyPath[E, Long]` **[V]** (E-P58 for the typing). Where the bound's member type depends on the class the helper is called with (an overridden member, a class type parameter, an abstract type member), `V` is the bound's view, an upper bound of the value type that the resolver reaches for that class: `titlePath[Sub]` is a `PropertyPath[Sub, Any]` that resolves to `String`. The path is the same canonical path as the one written for `Sub`, so one canonical path can have two static `V` **[V]** (E-P67: `paths-value-types`; Q-P61); that `idPath[User]` equals `PropertyPath[User](_.id)`, by `TypeToken`'s structural equality, and hashes equal **[V]** (E-P64: `paths-equality`, `SeparateCompilationSuite`). Several selectors at once, for a consumer's API such as `Projection[User](_.name, _.home.get.street)`, go through `PropertyPath.all`, to which a consumer's `inline` method forwards its `inline` varargs **[V]** (E-P58).

**Java members [D].** A selector names a Java bean getter by the property Reflection gives the member of kind `JavaBean` (12.3): `_.getName` and `_.getName()` give `Member("name")`, `_.isActive` on a `boolean` gives `active`, `_.getURL` gives `URL`, decapitalised as `java.beans.Introspector` does, which is Reflection's rule too; a record accessor and a field are named as written, a record component named like a getter too (`_.getLabel` for a component `getLabel` gives `getLabel`). A Java method that is no getter (`size()`, a `void` `getNothing()`, an `isBoxed()` returning `Boolean`) is rejected with "is a Java method, not a bean getter"; a record's method that is no component (`shout()`, `getUpper`) with "is a method of the record"; a `getX` beside a `boolean` `isX` with a message that names `isX`, since Reflection reads the property `x` through `isX` (phase 6 review, F5). Scala 3.10 flags a record's accessors as synthetic, which 3.9.0 does not; the selector rejects a synthetic member only if it is not defined in Java **[V]** (E-P64: `JavaGetterSuite`, `JavaMembersSuite`, both Scala versions; JVM only, since Scala.js and Scala Native compile no Java sources). Decided in phase 6a; the limit that draft 0.13 listed in 23.9 is lifted.

**From a canonical path to a resolved path (run time).**

```text
current := the root's Type (with its type arguments: Box[Int])
for each step
  Member(n):       look through Option; current must be a class Reflection describes,
                   else fail "T is a holder held as a value / a standard type: it has no logical properties"
                   model := resolver.resolve(current)                                 (cached per class / applied type)
                   p := model.property(n), or fail "T has no logical property n"
                   current := p's logical value type for a scalar or plain member,
                              p's declared holder type for a list, set or map     (an Element, Key or Value step follows)
  Element:         current is a list or set holder, or a collection of the closed table: current := its element type
  Key, Value:      current is a map holder, or a map of the closed table:        current := its key or value type
the steps with their logical properties and reached types form the ResolvedPath, cached under the canonical path
```

E-P52 resolves 17 paths this way, among them a cycle (`User.manager.manager.name`), an `Option` (`User.billing.city`), a list, a set, both sides of a map, a plain member, a plain Java set, a plain `List`, a `def` holder, three applied generic roots and a composed path; equal paths built in different places resolve to the same cached object, and a step's logical property is the engine's own object **[V]** (E-P52). A cycle in the object graph costs nothing: each step resolves one model, cached, never the graph. Failures name the path, the step and the reason. E-P52 shows one, a class outside Reflection's scope (`User.secret.pin, step 2: Secret is not described by Reflection (…)`) **[V]**; a missing property, a collection outside the table, a holder or standard type reached, a union and a type parameter fail likewise, thirteen kinds in all **[V]** (E-P64: `paths-failures`). A root built by hand is checked first: a type that is no class with properties, a class Reflection does not describe, a generic class with the wrong number of type arguments; and a `null` step; each with `PathResolutionException` (phase 6 review, F14) **[V]** (E-P67: `paths-failures`). Reflection's exception, where it is the cause, is chained. Their exception is `PathResolutionException` in the engine's package, its message prefixed `[scala-ee-property]` (2.4) **[D]**.

**Caching.** A resolved path is cached per resolver under its canonical path. The cache holds metadata only, never application objects, and grows with the number of distinct canonical paths a program resolves: bounded for paths written in code, unbounded for paths built from data. `child`, `elements`, `keys` and `values` (23.4) are therefore not cached, and a consumer that walks data never builds a path per node: it walks a tree compiled from its paths beside the data (23.8). A failed resolution is not cached; it throws, and consumers resolve their paths when they are built (R-P14) **[D]** (review F12).

**The closed table of standard collections [D].** Plain members are walked into by `each` only for `scala.collection` and `scala.collection.immutable` `Iterable`, `Seq`, `IndexedSeq`, `List`, `Vector` and `Set`, the immutable and general `Map`, and Java's `Collection`, `List`, `Set`, `SortedSet` and `Map`. The macro checks against the same table, so that a path the compiler accepts is not refused by the resolver for its collection type **[V]** (E-P58: a `scala.collection.mutable.ArrayBuffer` is rejected).

**Wrappers.** `Option` is looked through because it is the standard library's and Reflection does not describe the standard library. Any other wrapper is not special: the ORM's reference `Ref[T]` with `def get: T` (ORM 3.2) gives `_.customer.get.get.name` the steps `customer` (holder notation), `get` (an ordinary parameterless member of `Ref`) and `name`, resolved through Reflection's description of `Ref`, applied to `Ref[Customer]` (Q-P43). The ORM recognises its own step on its own type; Property knows nothing of `Ref` **[V]** (A-P11; E-P64: the ORM pilot resolves `plain get in Ref[Customer] -> Customer`, joins on it and loads through it). The cost is that `.get` has three meanings by static type, a holder's notation, an `Option`'s notation and a member of `Ref`, and every other consumer of such a path meets the step `get`.

**Static types only.** A step resolves in the type the previous step declares. A `Property[Animal]` holding a `Dog` gives a path into `Animal`'s properties only; narrowing to a subtype is not a step **[U]**. A narrowing step would be a new kind of `PathStep`, which consumers match exhaustively, so it is left to a major version (23.4).

**Selectors: the alternatives compared.** The request asks whether the entity itself can be the selector. It can be the selector's *type*, not an *instance*:

| | A. Alias instances (ORM draft 0.2) | B. `Selectable` roots | C. Generated selector classes | **D. Macros over lambdas typed by the entity** | E. Strings |
|---|---|---|---|---|---|
| Entity constructed | yes, per alias; constructors must be free of effects | no | no | **no**: the lambda is never called **[V]** (E-P51: 0 constructions) | no |
| A value can be read, a lazy load triggered | yes: `o.status.get` returns the initial value, a `def` runs (ORM 7) | no | no | **no**: rejected at compile time (N1, N7, N8) **[V]** (E-P51: 0 loads) | no |
| Misspelt member, wrong value type | compile errors (E-O7) | compile errors only through the refinement a transparent macro computes | compile errors | **compile errors** (N3, N4) **[V]** (E-P51, E-P58) | at run time |
| Completion on `u.` in an IDE | yes | the refinement exists only after macro expansion, which an IDE with its own type checker does not perform **[A]** | yes | **yes**: the lambda is ordinary Scala typed against the entity class **[A]**; the result's `V` only after expansion (A-P13) | no |
| Generics, cycles, collections | through the instance | per refinement | the generator must handle them | `TypeToken`, step markers **[V]** (E-P52, E-P58) | by hand |
| Platforms | all | all | a generator per build; Reflection has no generator plug-ins (Refl. 5.5) | **all**: E-P51's four runs on three platforms (the JVM with two Scala versions, Scala.js, Scala Native) print identical output **[V]**; the native image and the path artifact on Scala.js and Scala Native in 6a | all |
| A second metamodel | no, but an identity map from holder instances back to members at run time | no | **yes**: one class per entity | **no** | no |
| Cost | no macro; the semantic hazards above | a transparent macro per root type | a build plug-in and generated sources | two macros in a small artifact: E-P58's selector with its classification is about 250 lines, E-P51's capture protocol 265, E-P52's resolution 90 | none; unsafe |

Recording proxies (an alias that records the members called on it) would need bytecode generation or a JDK interface proxy over an entity *class*; both are excluded (the owner's rules), so they are not a column. **D is decided** (Q-P51): it is the only mechanism that meets every constraint of the request (no constructor effects, no value reads, no lazy loading, no global context, generics, identical semantics on all platforms) without a second metamodel. It reverses the ORM draft's decision 6, which is the ORM's to take (23.7, Q-P54).

**The capture protocol [D].** A selector names one path. A policy body or a query names several, starting at entity parameters of the consumer's own lambda: `policy[User] { u => readable(u.id); writable(u.name) }`. Two kinds of inline call cooperate (E-P51 for the mechanism):

1. The consumer's operators (`readable`, `===`, `like`, `asc`) are `inline` and pass their path argument to `PathCapture.path[T](p)`, with `T` the operator's own type for the value. The macro checks that `p` is a path that starts at an entry point's parameter, by the rules of the selector table, and that `T` is *exactly* the path's `V`; it expands to the canonical path plus a marker naming the parameter it starts at. The exact check rejects `u.status === 5`, where an operator defined on every type, or on the covariant `ReadOnlyProperty[+T]`, infers `T` as `Status | Int`; so operators may be defined on plain types, which is what the application's JPA entities need (review F21, reproduced there) **[V]** (E-P64: `CaptureRejectionSuite`, `PathPilotRejectionSuite`).
2. The consumer's entry point (`policy`, `query`) is `inline` and passes its lambda to `PathCapture.rooted1` (or `rooted2` for two parameters, up to `rooted4`), a macro that **removes the lambda's parameters**. It creates one `PathScope` per evaluation and turns each marker that names one of its parameters into `Captured(scope, slot, path)`: that scope, the parameter's position and the canonical path. The body is spliced in without the lambda, so it runs without any entity. Any other use of a parameter, reading `u.name.get`, passing `u` to a function, building a predicate outside a query, is left as a call of a `@compileTimeOnly` method and fails to compile with a message that says so (N1, N7, N8, N11) **[V]** (E-P51).

**Nested entry points.** A subquery inside a query has parameters of its own scope. In `query[User] { u => select(u).where(exists(query[Order] { o => select(o).where(o.customer.get.id.sameAs(u.id)) })) }` the outer `u` and the inner `o` are both slot 0, and only the scope tells them apart: E-P51's protocol, which carried the slot alone, produced `t0.city = t0.name` for such a correlation (review F7). The scope is a run-time identity, one small object per evaluation of an entry point, compared by `eq`: an `inline` method that contains an entry point is expanded at each call, so a compile-time constant such as a source position could repeat. It is not a thread-local and not a global; a policy in a `given` creates its scope once.

**Expansion order [D].** The protocol needs the operators expanded before the entry point's macro runs, and that is the only order the shipped API produces: `rooted1` to `rooted4` are plain `inline` methods that splice the macro, so an entry point declared `inline` or `transparent inline` expands to a call of them, and Scala 3.9.0 and 3.10.1 expand the argument's inline calls first (traced: "u: 1 slot marker(s) of expanded paths, 0 other use(s)" for both kinds of entry point) **[V]** (E-P67: `capture-orders`). Only a macro of its own as the entry point, which a consumer cannot write since the macro implementation is internal, would run first. Draft 0.14 handled that second order with root markers and called both orders tested; the independent review of phase 6 showed that its "transparent" entry point had produced the first order too and that the second order's code did not work (its F1). The second order is therefore refused, not supported: an operator that meets a parameter the entry point has already replaced fails with "the entry point was expanded before this operator …", which a test-only transparent macro entry point shows (Q-P62) **[V]** (E-P67: `CaptureCompileSuite`). What a consumer receives is `Captured(scope, slot, path)`, the canonical path equal to the one the selector form gives **[V]** (E-P51: "canonical paths equal to the selector form: true"; E-P67: `capture-orders`). A lambda parameter must have the entry point's entity type: `query[Order] { (e: Entity) => … }` compiles in Scala, since a function of a supertype is a function of `Order`, and would capture paths rooted at `Entity`; it is rejected (phase 6 review, F8) **[V]** (E-P67: `CaptureRejectionSuite`).

**Fragments.** A fragment that takes the entity parameter, `isActive(u)`, must be an `inline` method with an `inline` parameter: a plain method would receive an entity, and none exists, so it is rejected (23.9). Criteria chosen by name at run time, as the application's sort parameters are (23.6), are not written as lambdas: the consumer looks the name up in the model and extends a resolved path with `child` (23.4).

**Critically: is the capture protocol worth it?** The selector macro alone serves every consumer that names paths one at a time: fetch plans, projections, validation dependencies, and a policy written as `policy[User](readable(_.id), writable(_.name))`. The capture protocol is needed for lambdas that combine several paths with operators: the SQL DSL, on the application's plain JPA entities as well as on property entities. Without it the SQL DSL would need alias instances or macros of its own, which is the duplication this section removes; with it the policy gets the requested form at no further cost. Q-P51 decides both; the protocol's public types, `PathScope` and `Captured`, are frozen with 1.0 (Q-P60, which revised Q-P53), which is why the scope is part of them from the start.

### 23.4 Public API

Signatures **[D]** (Q-P50, Q-P51, Q-P56). E-P58 compiled the selector, `all` and the markers with a `String` root; E-P52 the `TypeToken` root and the resolution; E-P51 the capture protocol without scopes. Phase 6 built and tested all of it, `PropertyPath.root`, `fromSteps`, `/`, `child`, `elements`, `keys`, `values`, `rooted3`, `rooted4`, `PathScope` and the exact type check included **[V]** (E-P64). As built, `apply` and `all` take the root's `TypeToken` as a `using` parameter, which draft 0.13 left out of their signatures, and `fromSteps` takes its steps as varargs, so that each selector expands to one call (`docs/phase6/report.md`, section 4.2).

```scala
package com.anjunar.scalaee.property.path                 // artifact scala-ee-property-path; Reflection's api only

import com.anjunar.scalaee.reflection.TypeToken

enum PathStep:                                            // closed until 2.0 (below)
  case Member(name: String)                               // a member of the type reached so far
  case Element                                            // each element of a list or set (holder or collection of the table)
  case Key                                                // each key of a map
  case Value                                              // each value of a map

/** A canonical path: a root type and steps. Immutable, instance-free, equal by root type and steps. */
final class PropertyPath[E, V] private (…):
  def root: TypeToken[E]
  def steps: IndexedSeq[PathStep]
  def /[W](next: PropertyPath[V, W]): PropertyPath[E, W]  // composition
  def render: String                                      // "User.addresses[*].city", for people and logs

object PropertyPath:
  transparent inline def apply[E](inline select: E => Any)(using TypeToken[E]): PropertyPath[E, ?]  // typed PropertyPath[E, V] (23.3)
  inline def all[E](inline selectors: (E => Any)*)(using TypeToken[E]): Seq[PropertyPath[E, ?]]   // several selectors at once
  def root[E](using TypeToken[E]): PropertyPath[E, E]                         // the empty path: the root itself
  def fromSteps[E](root: TypeToken[E], steps: PathStep*): PropertyPath[E, ?]   // V unknown until resolved; steps copied

// Markers; only inside a selector or a captured path, anywhere else a compile error (23.3)
extension [C](inline c: C)
  transparent inline def each: Any                        // typed as the element type
  transparent inline def eachKey: Any                     // typed as the key type
  transparent inline def eachValue: Any                   // typed as the value type

/** For authors of consumer DSLs, not for application code. */
object PathCapture:
  inline def path[V](inline p: Any): Captured[V]          // inside an inline operator; V must be exactly the path's type
  inline def rooted1[A, R](inline body: A => R): R        // the DSL's entry point; rooted2, rooted3, rooted4
final class PathScope                                     // one per evaluation of an entry point; compared by identity
final case class Captured[V](scope: PathScope, slot: Int, path: PropertyPath[?, V])
```

```scala
package com.anjunar.scalaee.property.resolution          // the engine (12.4), extended

final class PropertyResolver:
  def resolve[E, V](path: PropertyPath[E, V]): ResolvedPath[E, V]   // cached per canonical path; PathResolutionException

final class ResolvedPath[E, V]:
  def path: PropertyPath[E, V]
  def steps: IndexedSeq[ResolvedStep]
  def valueType: Type                                     // the type reached, V as Reflection's Type
  def child(p: LogicalProperty[?]): ResolvedPath[E, ?]    // a Member step; p must belong to the type reached; not cached
  def elements: ResolvedPath[E, ?]                        // an Element step; keys and values likewise; not cached
  def keys: ResolvedPath[E, ?]
  def values: ResolvedPath[E, ?]

final case class ResolvedStep(step: PathStep, owner: Type, property: Option[LogicalProperty[?]], reached: Type)
final class PathResolutionException(message: String, cause: Throwable) extends RuntimeException  // "[scala-ee-property] …"
```

**Doors into paths.** Application and DSL code name paths through selectors. A framework that walks models starts at `resolver.resolve(PropertyPath.root[User])` and extends it with `child` and `elements` from the logical properties it holds; a name that arrives at run time is looked up with `PropertyModel.property(name)` (12.4) before `child`, so it is checked against the model. `fromSteps` builds a path from steps, including names, with `V` unknown until it is resolved; it is public because the macros expand to it (below). It copies its steps, so that a caller who passes an array (`fromSteps(root, array*)`) and changes it afterwards changes no path (phase 6 review, F9) **[V]** (E-P67: `paths-equality`). `resolve` checks a root built by hand before it resolves anything (23.3).

**What call sites reference is binary API [D].** A compiled selector or captured path references `PropertyPath.fromSteps`, `PathStep.Member.apply`, `PathStep.Element`, `Key` and `Value`, `PathScope`'s constructor and `Captured.apply`, besides Reflection's construction of a `TypeToken`, which is Reflection's API (review F13, which found the spike's factory outside the API check). All of them are public members of the path artifact, so `apiCheck` compares them, and a new expansion target is a public addition. The macro implementations and the markers (`PathMacros`, `HolderNames`, `PathMarker`, `CaptureMacros`, `CaptureMarker`) run at compile time only and are `private[property]`, which the API check's existing rule for the package covers: a marker that survives expansion is a compile error, so no compiled call site references one. Each public inline method that splices a macro object makes the compiler generate a public accessor beside it (`PropertyPath$.inline$PathMacros` and two more); a call site's class files and TASTy never refer to them, so they are not API, and `api-check/exclusions.txt` excludes them: without the rule, an internal refactoring of the macro objects failed TASTy-MiMa (phase 6 review, F12) **[V]** (E-P66). `apiCheck` compares the path artifact with itself without a problem, and a test against a reconstructed baseline shows that it reports a removed member and accepts an added one **[V]** (E-P60). `PathStep` is closed until 2.0: consumers match it exhaustively, so a new kind of step, such as a narrowing to a subtype (23.3), is a major version.

**What 1.0 freezes [D].** Paths ship with 1.0, together with the core and the engine (Q-P60, which revised Q-P53). From then on, by R-P18, changing what compiles or a public type is a major version, so the findings of the independent review of phase 6 that changed what compiles were decided before (Q-P61, Q-P62). Beyond the signatures above, 1.0 freezes (review F16): `Captured` as a case class, with its `copy`, `unapply` and product members, so a fourth field is a major version; `ResolvedStep` as a case class; `PathScope`'s public constructor, which the JPQL pilot calls; `ResolvedPath`'s identity only for `resolve`, since `child`, `elements`, `keys` and `values` build new objects; the macros' recognition of the markers by the names of their objects, so a rename of `PathMarker` or `CaptureMarker` breaks expansion; and every expanded call site's construction of Reflection's `TypeToken`, so a consumer's class files depend on the binary API of `scala-ee-reflection-api`, which Property 1.0 needs as a release (Q-P59).

**Examples.**

```scala
import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.*

final class Address:
  val street = Property("")
  val city   = Property("")

final class User:
  val id        = Property(0L)
  val name      = Property("")
  val email     = Property("")
  val active    = Property(true)
  val home      = Property(Address())
  val manager   = Property[User](null)                // a cycle
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[String]()
  val quotas    = MapProperty[String, Address]()

val name    = PropertyPath[User](_.name)                      // PropertyPath[User, String]
val street  = PropertyPath[User](_.home.get.street)           // User.home.street
val cities  = PropertyPath[User](_.addresses.each.city)       // User.addresses[*].city
val chief   = PropertyPath[User](_.manager.get.manager.get.name)
val quota   = PropertyPath[User](_.quotas.eachValue.street)   // User.quotas{value}.street
val same    = PropertyPath[User](_.home) / PropertyPath[Address](_.street)   // == street

val resolver = PropertyResolver()                             // one per application, shared (23.8)
val r        = resolver.resolve(cities)                       // steps: list addresses, element, scalar city
r.valueType.show                                              // "String"
```

A consumer DSL built on the capture protocol, in the consumer's module (here the policy's and the SQL DSL's), and its use; the first two exactly as requested, all on the same canonical paths (E-P51 for the first three; the correlated subquery in 6b):

```scala
// application code
given Policy[User] = policy[User] { u =>
  readable(u.id)
  writable(u.name)
  writable(u.email)
  readable(u.addresses.each.city)
}

val active = query[User] { u =>
  select(u).where(u.name.like("%test") && u.active === true).orderBy(u.name.asc)
}
// select t0 from User t0 where (t0.name like ? and t0.active = ?) order by t0.name asc     (E-P51)

val managedBy = query2[User, User] { (u, m) =>                       // a self-join: one scope, two slots
  selectBoth(u, m).where(u.manager.get.id.sameAs(m.id) && m.name.like("A%"))
}

val withOrders = query[User] { u =>                                  // a correlated subquery: two scopes
  select(u).where(exists(query[Order] { o => select(o).where(o.customer.get.id.sameAs(u.id)) }))
}

// consumer code (sketch): the operator's T must be exactly the path's type
inline def query[E](inline body: E => Query[E])(using TypeToken[E]): Query[E] = PathCapture.rooted1(body)
extension [T](inline p: Property[T])
  inline def ===(value: T): Predicate = Predicate.Equal(PathCapture.path[T](p), value)
```

*Note (draft 0.20, the Property Policy's XR-PP4):* the policy as built (`docs/policy/ARCHITECTURE.md`, the module `policy/`) states its rules per type with one-step paths and applies them wherever the type appears, as 23.5 describes; the example's `policy[User]` with paths of several steps from one root shows what the capture protocol can express, not the policy's form.

What the compiler rejects in a DSL, each with the message E-P51 records (the messages are asserted in `CaptureRejectionSuite` and `CaptureCompileSuite`, E-P67): reading a value through the parameter (`println(u.name.get)`), a path kept in a local value, a value of the wrong type (`u.status === 5`), a misspelt member, a method call in a path, a path of another entity in a policy, a value of the entity inside an operator's argument, passing the parameter on, a selector that does not start at its parameter, a conditional selector, a predicate built outside a query, and `each` outside a path **[V]** (E-P51, N1 to N12, on 3.9.0 and 3.10.1, on the JVM); with the rejections of the selector table (E-P58).

### 23.5 Integration of the Property Policy

The Property Policy decides which logical properties of which entity a caller may read and write. It is a consumer in a module of its own above the engine, not part of Property and not part of the JSON mapper, so that the JSON mapper, a form layer and an API layer ask the same policy **[D]** (Q-P52). The module lives in this repository as `policy/` (artifact `scala-ee-property-policy`, with `policy-testkit/` and `policy-tests/`), by the owner's decision on the policy's Q-PP1, and is not published with Property's 1.0; its architecture is `docs/policy/ARCHITECTURE.md` (XR-PP4, draft 0.20). Its design is the policy's; this section says what it needs from Property and what it must decide itself.

| Old (`json-mapper` 1.2.0, E-P7, E-P53, E-P59) | New |
|---|---|
| a schema class per entity, restating its members (136 classes, 715 declarations) | nothing: the members are Reflection's, the logical properties the engine's |
| `property(_.member, classOf[OwnerRule])`, one member deep | `readable(u.home.get.street)`, `writable(u.addresses.each.city)`: paths of any depth, through collections and maps |
| a rule class per member, instantiated through CDI per run | rules as values attached to paths; how a rule reaches the current identity (a parameter, a CDI bean) is the policy's design |
| nested schemas resolved lazily through a provider with Java reflection | the engine's models, cached per type |
| keyed by schema property objects; rules per class, inherited members declared once in `AbstractEntitySchema[E]` | keyed by one-step paths per type, applied wherever the type appears; deeper paths where the route matters (below) |

**Rules per type, not per root.** The existing policy states its rules per class and member and applies them wherever an object of that class appears in a graph; the inherited members (`id`, `version`, `links`, `modified`, `created`) are declared once, in `AbstractEntitySchema[E]`, for 134 schema classes (review F11). Paths anchored at a root do not do that by themselves: `PropertyPath[Base](_.id)`, `PropertyPath[User](_.id)` and `PropertyPath[Admin](_.id)` are three unequal paths, and a recursive reference (`User.manager.manager…`) cannot be enumerated. So the policy keys a type's rules by one-step paths of that type and applies them where the type appears, walking beside the data as the JSON mapper does (13.2): a nested entity's rules are its own, and a recursive reference needs nothing more. An inherited member is matched through its declaring class (Reflection's `Member.declaringClass`) and the base types of the class reached (`ClassDescriptor.baseTypes`), so that a rule written for `Base` applies to `User` and `Admin`; a generic helper writes it once for every subtype, `def idPath[E <: Base: TypeToken] = PropertyPath[E](_.id)` (23.3). Paths of several steps serve rules that depend on the route, such as a city readable under `addresses` but not under `home` **[P]**, the policy's design. *Not taken up by the policy as built* (its 3.3; XR-PP4, draft 0.20). The pilot of 6c does all of it on the capture protocol, `rules[User] { u => readable(u.nickName); writable(u.email, Rule.owner); ownedBy(u.id) }`: the rules written once for `AbstractEntity` apply to every subclass through `baseTypes`, `User.info` has rules of its own, `User.manager` recurses without more rules, the owner is passed down the walk, and the view walks beside the graph with the engine's models **[V]** (E-P64: `policy-model`, `policy-view`, `policy-write`, `policy-failures`). Writing a nested object's property needs the owner of the object it is nested in; that is the policy's design.

What the policy relies on from Property: canonical paths as keys; their resolution, which tells it at startup whether a path exists and whether its last step is writable (`writable(u.handle)` on a read-only plain member fails when the policy is built, with the reason; on a holder declared `ReadOnlyProperty` it is a compile error if the policy declares an overload of `writable` for `ReadOnlyProperty` that calls `compiletime.error`: without one, overload resolution picks the overload for plain members, and the exact type check rejects the call with a message about types, which is correct but says less **[V]** (E-P64: `PathPilotRejectionSuite`)); and the logical properties, through which a rule reads an instance's values (`get(target)`, 12.4). What it must not expect: Property stores no access information and evaluates no rule. A policy resolves all its paths when it is built, so that a path into an undescribed class fails at startup, not at the first request (R-P14).

### 23.6 Integration of the existing Hibernate SQL DSL

The existing DSL has three parts (E-P53, E-P59): the JPA Criteria API fed by the schemas' JPA attributes, with selections through schema properties (47), their names (50) and string literals (10), and 9 subqueries; the search framework of `platform/hibernate/search`, whose predicate providers select through the schemas (`context.root.get(Commission.schema.status)`) and whose sort provider sorts by names from the request, checked against the schemas' rules; and JPQL strings (191) and selections `query("member" -> …)` (16). Its entities are plain JPA classes with `var` members and `java.util` collections, which Reflection describes as plain members and the engine resolves (E-P52: `User.nick`, `User.legacy[*].street`). The integration is an adapter, in the application or in a Hibernate support module, never in Property **[P]**:

```scala
// the adapter (sketch): a canonical path to a JPA path; strings appear only inside, produced from the steps
def at[E, V](root: jakarta.persistence.criteria.From[?, E], path: PropertyPath[E, V]): jakarta.persistence.criteria.Path[V]
// Member(n) after a singular step: from.get(n); Member(n) of a list or set followed by Element: from.join(n);
// a map followed by Key or Value: a MapJoin's key() or value()

// before (E-P53):  root.get(Commission.schema.buyer).get[UUID](User.schema.id.name)
// after:           at(root, PropertyPath[Commission](_.buyer.id))
```

* **Selections** through schemas and strings (107 places) become paths, without changing the entities. Joins along collection steps are the adapter's choice, as are aliases and fetch joins.
* **The lambda form** works on these entities as they are: operators defined on plain types pass their path to `PathCapture.path[T]`, whose exact type check rejects `u.status === 5` (23.3), so `query[Commission] { c => select(c).where(c.status === CommissionStatus.Open) }` needs neither holders nor wrappers such as `col(…)` (review F21, reproduced there) **[V]** (E-P64: the JPQL pilot, `query[Commission] { c => select(c).where(c.status === CommissionStatus.Open) … }` on `var` members and `java.util` collections; `c.status === 5` and `c.price gt "a"` do not compile). Operators on plain types and on holders share one scope when they are overloads of one name, as the policy pilot's `readable` and `writable` are: an overload for `ReadOnlyProperty[T]` beside one for any `V`, overload resolution picking the holder overload for a scalar holder and the `V` overload for a collection property or a plain member (`writable(u.handle)`), in one `rules` body; two operators of one name imported from two objects were not tried. An operator's precedence is Scala's: an alphanumeric operator such as `gt` binds more weakly than `||`, so `(c.tags.each.label === "urgent") || (c.price gt 1000L)` needs its parentheses.
* **The search framework.** Predicate providers select through paths, by the adapter or the lambda form. A sort key that arrives with the request is a name at run time: it is looked up in the model and checked against the Property Policy (`resolver.resolve(PropertyPath.root[Commission]).child(model.property(name).get)` and a readable check), which replaces `QuerySurface.isSortable`'s lookup of the schema's rule. How search beans are bound to request parameters (their annotations, read today through `scala-universe`'s introspector) is the search framework's design, not Property's.
* **Subqueries**, correlated ones included (`BlogPostSearch` compares a subquery's root with the outer root), are nested entry points with scopes of their own (23.3).
* **JPQL strings** stay as they are; a path can render its steps for them, but string assembly is not a goal.

### 23.7 Use by the JSON mapper, the ORM and validation

**JSON mapper** (section 13) **[P]**. It walks models, not selectors: for each logical property admitted by its policy it reads or writes values (13.2, 13.3). Canonical paths give it (a) typed projections, `Projection[User](_.name, _.home.get.street)` through `PropertyPath.all` (23.3), which 13.7 already planned as selections of members; (b) the key under which it asks the Property Policy: the one-step path of the type it is at (23.5), or, without allocation, a node of a tree the policy compiled from its paths (23.8); (c) error positions: a decode error at `addresses[2].city` is the canonical path `User.addresses[*].city` plus the index 2, a contextual use that is the mapper's. Names, inclusion and null rules stay the mapper's (13.4).

**ORM** **[P]**. Its draft 0.2 proposes alias instances for queries and lambdas over them for fetch plans (ORM 4.2, 7), and its decision 6 chose them "instead of a generated metamodel, or macros", on its prototype E-O7. Adopting paths reverses that proposal; it is the ORM's decision. On this section both become paths: queries through the capture protocol, which gives the ORM's own syntax without instances (`s.query[Order].where(o => o.status === OrderStatus.Open)`; the review ran `join`, `groupBy`, tuple selections and a builder method on the protocol), and fetch plans through selectors, `Fetch[Order](_.customer, _.lines.each.product.get.get.manufacturer)`. The ORM keeps everything relational: tables, columns, joins and their aliases, `Ref` handling, statement shapes; its column per logical property comes from its own naming and annotations (14.1). The constructor-cost and readable-value caveats of its section 7 disappear. The request to the ORM's owner session is Q-P54; the owner decided on 2026-12-08 that the ORM adopts paths now (E-P78).

**Validation** **[P]**. `dependency(_.start)` and `validateProperty(value, _.end)` name one member through a selector macro of validation's own (Validation 5.4); a `PropertyPath` names any depth with the same checks. Validation's `Path` of a violation (Validation 7.2) is the contextual form: a canonical path plus the indices and keys of the instance. Validation's core may depend on Reflection's api only and scans its sources for the package `com.anjunar.scalaee.property` (ADR-V08, validation draft 0.8). The path artifact depends on Reflection's api only, so the core could use it if validation admits that one artifact and exempts its package, `com.anjunar.scalaee.property.path`, from the scan; `scala-ee-validation-property` can use the resolution. Both are validation's decisions (Q-P54); the owner decided on 2026-12-08 that validation 1.0 stays as it is and adopts paths in 1.1, as an addition without a break (E-P78).

**UI binding** (12.9) pairs by name today; a form that binds nested fields can name them by path. No change is proposed.

### 23.8 Performance concept

| Concern | Design | Measured |
|---|---|---|
| Structural resolution once per type | `PropertyModel` per class and applied type, cached (12.4, Q-P43); models are resolved per step on demand, never for a whole graph | — |
| Canonical, immutable descriptors | logical properties shared by every path through them, one object per resolver **[V]** (E-P52: the step's logical property is the engine's own) | — |
| Resolution of a path | once per resolver and canonical path, in a concurrent map; the path's hash is computed when it is built; failures are not cached (23.3) | a cached `resolve` 9.2 ns from `User`, 17.5 ns from `Box[Int]`, 13.2 and 35.3 ns with 1,000 paths cached, 0 B, with JMH on HotSpot **[V]** (E-P63); E-P52's crude loop gave 23 ns |
| Building a path | the macro emits the steps as constants; building allocates the path and its step vector | three steps 15.2 ns and 160 B, with JMH on HotSpot **[V]** (E-P63); E-P52's 98 ns were without warm-up |
| A DSL evaluation | each evaluation of a `policy` or `query` body builds its paths anew and one `PathScope` per entry point | a capture of three paths with its scope and their list 55 ns and 560 B, with JMH on HotSpot **[V]** (E-P63); E-P51's crude loops, without scopes and with the predicates, gave 730 to 755 ns on HotSpot, 220 ns on Node.js, 527 ns on Scala Native |
| Walking a graph (JSON, policy) | no path per node: a consumer compiles its paths into a tree keyed by resolved steps and walks it beside the object graph, which allocates nothing; `child` is for building such trees, not for walking data (23.3) | — **[P]** |
| Threads | paths, resolved paths and models are immutable; the caches are concurrent maps that only grow, holding metadata, never application objects (12.4), bounded by the distinct paths resolved (23.3); the capture protocol has no global state; a DSL builder is created per call | — |
| Allocation of the domain objects | none: no selector is ever called, no instance is constructed or read | **[V]** (E-P51, E-P52; E-P64: `capture-effects`, 0 constructions, 0 loads) |

Budgets, measured with JMH in phase 6 (E-P63) and decided as proposed, as Q-P49 did for B-P1 to B-P13 **[D]** (Q-P58):

| Id | Operation | Budget |
|---|---|---|
| B-P14 | `resolve` of a path equal to one the same resolver has resolved, whose root is a class or a class applied to classes (`User`, `Box[Int]`), with up to 1,000 paths cached | ≤ 50 ns; 0 B allocated. Deeper roots (`Box[Map[String, List[Folder]]]`) are reported, not budgeted |
| B-P15 | building a path of three steps from a selector | ≤ 200 ns; O(steps) allocation |

Both are met **[V]** (E-P63): B-P14 at 9.24 and 13.18 ns from `User`, 17.53 and 35.31 ns from `Box[Int]` (3 and 1,000 paths cached), 0 B; B-P15 at 15.23 ns and 160 B. The deep root takes 48.73 and 88.46 ns, 0 B. Measured again after the review of phase 6, on Reflection 1.0, both are still met **[V]** (E-P68, on a machine that other builds disturbed for part of the run, so its times are upper bounds): B-P14 at 11.62 and 13.95 ns from `User`, 18.97 and 30.23 ns from `Box[Int]`, 0 B; B-P15 at 26.85 ns and 208 B, and 38.49 ns and 272 B for six steps. A path now costs 48 B and about 11 ns more to build, since `fromSteps` copies its steps into an array of its own (review finding F9, E-P66). Why the resolves are slower with 1,000 paths cached, where the baseline `HashMap.get` is not, was not examined (`docs/phase6/report.md`, 7.1).

Paths in a `val` (a policy in a `given`, a fetch plan in a companion) are built once. A DSL evaluated in a hot loop pays for its paths on every evaluation (R-P15); a cache per call site would need a global table, which 23.9 excludes, so none is proposed.

### 23.9 Risks and technical limits

Risks R-P12 to R-P19 are in 19.1, assumptions A-P10 to A-P13 in 19.3. The limits **[D]**, each by design:

| Limit | Why | What a user does instead |
|---|---|---|
| A path is a chain of parameterless members, `.get` as notation, and the three markers; no method with arguments, no conditional, no local value inside a DSL (N2, N5, N10) **[U]** | a path is structure; anything else would need evaluation | compose paths with `/`; pass a `PropertyPath` value where a DSL accepts one |
| Static types only; no narrowing to a subtype **[U]** | a step resolves in the declared type | a path rooted at the subtype |
| Plain collections only from the closed table (23.3) **[U]** | the standard library is not described by Reflection | a collection property, or a type of the table |
| A holder held as a value, a standard type other than `Option`, a union, an intersection, an opaque type end a path **[U]** | the engine does not unwrap them (12.3); Reflection does not describe them | a property of a described class |
| A member whose type is a singleton or a refinement, an object nested in the entity, a member of an inner class of a class or trait, an `@unreflected` member and, in a class without `PrivateAccess`, a non-public member are rejected by the selector **[U]** (Q-P61) | Reflection does not describe or convert them (12.3, Refl. 7.4), so the resolver could not resolve the path | a public member of a described class; `derives PrivateAccess` for non-public members (12.3) |
| A selector in a helper over a bounded type parameter types `V` by the bound: an upper bound of what the resolver reaches where the member's type depends on the class (`titlePath[Sub]` is `PropertyPath[Sub, Any]`, resolving to `String`); one canonical path can then have two static `V` **[U]** (Q-P61) | the helper's body is expanded once, for the bound | a selector written for the class itself, or an ascription at the call |
| `T \| Null` without explicit nulls is `T` for the selector; with `-Yexplicit-nulls` a Java member's `V` is a flexible type that Reflection's `TypeToken` macro cannot convert (`Unsupported`), while the capture protocol works (review F19) **[U]** | Scala's own typing of nulls | compile the model without `-Yexplicit-nulls`; the project claims no support for it |
| A marker inside the body of an `inline` method does not compile ("value city is not a member of Any"): a fragment that walks into a collection, `inline def inCity(inline u: User, c: String) = u.addresses.each.city === c`, and a selector with a marker inside an `inline def` (review F10) **[U]** | the markers are transparent inline extensions, and the compiler does not expand a transparent call inside an inline method's body | write the marker at the call, or pass a `PropertyPath` value |
| A collection inside an `Option` is not walked: `_.optList.get.each` is rejected with "each cannot follow .get on an Option" **[U]** | the table of 23.3 looks through an `Option` only to a member of the class inside it | a collection property, or a collection that is no `Option`'s value |
| The exact type check of an operator on plain types rejects a numeric literal of another width: `a.price gt 1000` for a `Long` member, "an operator's type must be exactly the path's type" (review F7) **[U]** (Q-P61) | an operator on every type infers `Long \| Int`; accepting widening literals would weaken the check that rejects `u.status === 5` | `1000L`; or operators on the holder types, which accept `o.total === 1` |
| A path the compiler accepts can fail to resolve, for a class on it that is outside Reflection's scope **[V]** (E-P52) | the compiler sees Scala's types; resolution sees Reflection's descriptions | consumers resolve their paths when they are built, at startup (R-P14) |
| `.get` in a selector looks like a read (R-P13), and has three meanings by static type: a holder's value, an `Option`'s value, a member of a wrapper such as `Ref` | Scala has no other member that names a holder's value without reading it | in a DSL the read is rejected (N1); in a selector it is notation, and the lambda is never run |
| A fragment that takes the entity parameter must be an `inline` method with an `inline` parameter; an `inline` method with a plain parameter is accepted too, since the compiler passes the parameter's reference through, and a use of the parameter in code the compiler removes (`if false then …`) is not rejected (review F18) | no entity exists to pass to a plain method | `inline def isActive(inline u: User) = u.active === true` |
| The capture protocol needs an entry point's operators expanded first; an entry point that is a macro of its own, which only internal code can write, is refused (23.3, R-P12, Q-P62) | the protocol's markers are expanded by the operators' macros | an entry point declared `inline` or `transparent inline` that calls `rooted1` to `rooted4` |
| Names that arrive at run time are not selectors | a selector is checked at compile time | `PropertyModel.property(name)` and `ResolvedPath.child` (23.4) |
| Logical properties are identical only within one resolver **[V]** (E-P52: another resolver has a model of its own) | caches belong to the resolver; no global registry (L-P1) | one resolver per application, shared; compare paths by equality, not identity |
| The resolved-path cache grows with the distinct paths resolved | paths built from data are unbounded | walk data beside a compiled tree; never build a path per node (23.8) |
| `V` is computed by a transparent macro; an IDE that does not expand macros shows `PropertyPath[User, ?]`, and the macros' messages only when it compiles **[A]** (A-P13) | the path artifact cannot name the core's holder types in an overload (E-P58) | an explicit type where the IDE's view matters |
| The markers are extensions on every type wherever the path package is imported; an IDE offers them everywhere | an extension on the core's collection holders would need the core | a misuse fails to compile ("each may only be used inside a property path") |
| Each inline operator expands its path at its call site: generated code and compile time grow with the number of paths: 100 queries of four or five paths add 1.1 to 1.5 s to a warm and 4.1 to 5.0 s to a cold compilation, 517 bytes of class file each **[V]** (A-P12, E-P62) | inline expansion | a module of thousands of queries splits them, as it would any inline-heavy code |
| Scala Native: linked, run and compared with the golden files, without a support promise (Q-P57) | as for the core (Q-P14) | — |

### 23.10 Implementation phases and acceptance criteria

Phase 6 implements this section under the owner's delegation (E-P56) and his decisions on placement and Scala Native (E-P57); it ships with 1.0, together with the core and the engine (Q-P60, which revised Q-P53's 1.1). Each step ends like the earlier phases, with a report in `docs/phase6/` and evidence. Targets, as for the core: HotSpot, a native image built with `--exact-reachability-metadata` and no metadata file, Node.js after `fastLinkJS` and `fullLinkJS`, and Scala Native.

| Step | Deliverables | Acceptance criteria |
|---|---|---|
| 6a Paths | The artifact `scala-ee-property-path` with rows for the JVM, Scala.js and Scala Native: `PropertyPath`, `PathStep`, the selector macro with the classification of 23.3 and the closed table, `all`, the markers, `root`, `fromSteps`, `/`, `render`. In the engine: `PropertyResolver.resolve(path)`, `ResolvedPath` with `child`, `elements`, `keys` and `values`, `ResolvedStep`, `PathResolutionException`; a Scala Native row for the engine (Q-P57). Java bean getters decided (23.3). | (1) Every path of E-P52 and E-P58, and paths through `Option` (declared and in a holder), cycles, all three collection kinds as holders and from the closed table, plain members, generic roots (applied, through a `TypeToken` in scope, a bounded type parameter), composition and `root` with `child`, `elements`, `keys` and `values`, resolve with the expected steps; the conformance log is identical on all targets (A-P10). (2) For every row of 23.3's table, `V` equals the resolved `valueType`; a test in the engine, which sees both, checks the path artifact's names of the core's holder types against the core's classes (R-P17). (3) Each rejection of E-P58 and each selector mistake of E-P51 is a negative compile test on Scala 3.9.0 and 3.10.1, with its message; a marker outside a path is a compilation that must fail. (4) Equal paths written in different modules and through generic helpers are equal and hash equal; a cached resolution allocates nothing; each kind of resolution failure of 23.3 names path, step and cause. (5) The path artifact's scan finds no class of the core, no `java.lang.reflect`, nothing of 22.4's list and nothing of Reflection but its api; the engine's scan passes unchanged; `apiCheck` covers the new artifact and the expansion targets of 23.4 and shows only additions; the artifacts built with 3.9.0 work under an application compiled with 3.10.1. |
| 6b Capture protocol | `PathCapture` with `path`, `rooted1` to `rooted4`, `PathScope`, `Captured`; a test DSL with policy-like and query-like operators, on holders and on plain types, with subqueries, in the test sources (not shipped) | (6) Every mistake N1 to N12 is rejected on both Scala versions with its message, and `u.status === 5` by the exact type check for operators on plain types and on `ReadOnlyProperty`; the requested `policy` and `query` forms, a self-join and a correlated subquery produce the expected paths, scopes and slots on all targets. (7) Both expansion orders are tested, with a plain `inline` and a `transparent inline` entry point, on both Scala versions (R-P12); nested entry points give distinct scopes. As revised after the review of phase 6 (Q-P62): plain and transparent entry points capture the same paths and slots, the reverse order is refused with its message. (8) Entities constructed and values read during DSL evaluation: zero. |
| 6c Pilots | in `pilots/`: a policy over paths for three entities modelled on the application's schemas, with an inherited member, a nested entity with rules of its own, a recursive reference and an owner rule; a path-to-JPQL adapter with join aliases, the lambda form on plain entities, a correlated subquery and a sort key by name checked against the policy, compared with golden output; an ORM-style query and a fetch plan over `Ref`-like wrappers (A-P11) | (9) Each pilot runs identically on the JVM, Node.js and Scala Native and reports what it needed changed. (10) B-P14 and B-P15 measured with JMH; met, or reported with a proposal. (11) The compile time of a file with 100 queries measured on both Scala versions (A-P12). |

**State after phase 6 (2026-12-05).** All eleven criteria are met (`docs/phase6/report.md`, section 8): (1) to (8) on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image, on Node.js after `fastLinkJS` and `fullLinkJS` and on Scala Native, in a clean run (E-P64); (5) with `apiCheck` and a test against a reconstructed baseline (E-P60) and the 3.9.0 artifacts under an application compiled with 3.10.1 (E-P61); (9) the three pilots on all targets, with nothing changed in Property (E-P64); (10) B-P14 and B-P15 met (E-P63, Q-P58); (11) measured (E-P62). Java bean getters are named as Reflection names them (23.3). Not done: A-P13, which needs a person at the IDE.

**After the independent review of phase 6 (2026-12-05).** The review (Claude Fable, effort max, a nested session; `docs/phase6/review-findings.md`, a record) found 4 major, 9 minor and 7 informational findings and no blocker; each was reproduced here and resolved or, where the limit stays, documented in 23.9 (`docs/phase6/report.md`, section 15; E-P66). Two criteria were met in their letter, not their intent: (2) compared `V` with `valueType` for the 36 rows of the table, while more than a dozen other shapes compiled with another `V`, failed to resolve or crashed the compiler (F2, F3); and (7) tested two entry points that both produced the first order (F1). Both are met as revised: the selector rejects what the resolver cannot resolve and `V` is the resolved type (for `T | Null`, `T`), or an upper bound of it in a bounded helper, for 48 rows (Q-P61); the protocol supports one order and refuses the other (Q-P62). Paths ship with 1.0 (Q-P60). Every criterion holds again on Scala 3.9.0 and 3.10.1 and all five targets, on Reflection 1.0 (E-P67).

---

## 24. JavaFX bridge

**Status.** Written in draft 0.16 (2026-12-05), at the request of the JCommander architecture, and decided by the owner the same day; implemented by phase 7a in draft 0.17 (`docs/phase7/report.md`; E-P73 to E-P76). The owner decided that the bridge between this framework and JavaFX lives in this repository, as a module of its own (Q-P63, E-P69), and accepted the recommendations of Q-P64 to Q-P66 and with them ADR-P14 (E-P72). The section is therefore **[D]**. Phase 7a fixed the signatures of 24.3, checked the assumptions (A-P14 failed, E-P74; A-P15 holds, E-P76), and raised three questions, which the owner decided: the package's name (Q-P67), how a list change reaches JavaFX (Q-P68, rule 4) and what of a correction reaches a control (Q-P69, rule 2). The section changes no rule of sections 4 to 17; the core, the path artifact and the engine are untouched. Its first consumer is JCommander, a file manager on JavaFX whose view models hold their state in this framework's properties and whose controls are built with `scala-jfx` **[V]** (E-P71).

**Guiding principle.** View models hold their state in this framework's properties; JavaFX keeps its own properties at its controls only; one module connects the two, and nothing else does. The bridge connects. It does not format, it converts only between the core's values and the boxes JavaFX demands, and its only state is a mirror of what it delivered last (24.5).

### 24.1 Why a bridge, and why here

JavaFX's controls accept only JavaFX's types: an `ObservableValue` to read, a JavaFX `Property` to bind in both directions, an `ObservableList` for items. This framework's types depend on nothing (ADR-P01) and are closed (ADR-P02), so they cannot be JavaFX's types. 18.5 rejects building the core on JavaFX; the bridge goes the other way and presents the core's observables to JavaFX, at the edge of an application **[D]**.

It is narrower than the UI binding of 12.9: it pairs nothing by name and does not use the resolution engine. It adapts one observable to one JavaFX type at a time. A binding by name for JavaFX forms can be built later on the bridge and the engine, as a consumer of both.

It lives here, not in a UI library, by the owner's decision (Q-P63, E-P69). Two observations support it. The bridge translates the core's delivery semantics into JavaFX's change model: the steps of 7.3, batches (11.2), queued delivery (8.5) and `skipPending()` (10.4); a change of those rules breaks it in the same build (R-P20). And every JavaFX application on this framework can use it, with or without `scala-jfx`, while `scala-jfx` stays free of this framework.

### 24.2 Module, dependencies, platforms

| Module | Platforms | Depends on | Contains | Must not contain |
|---|---|---|---|---|
| `scala-ee-property-javafx` | JVM and native image; no Scala.js and no Scala Native row, since JavaFX runs on neither | the core; `org.openjfx:javafx-base` as `Provided` | `FxScope` and the adapters of 24.3 | Reflection, the path artifact, the engine, any UI library (`scala-jfx`), JavaFX modules other than `javafx-base`, JavaFX's weak listeners, the core's internal package |

Rules **[D]** (Q-P64):

* **Only applications depend on the bridge.** The core keeps the Scala library as its only dependency and its four targets; the path artifact and the engine do not know the bridge (3.2).
* **`javafx-base` only**: `javafx.beans`, `javafx.collections`, `javafx.util`. Everything the bridge needs is there: `ObservableValueBase`, `ObservableListBase` and `javafx.util.Subscription`, which JavaFX has since 21. `Platform`, and with it the test for JavaFX's application thread, is in `javafx-graphics` **[V]** (E-P70); the thread check therefore comes from the owner (24.4).
* **`Provided`.** The application brings JavaFX's version and its platform classifier: JavaFX publishes its jars per operating system, and a library that fixed one would fix it for every application. The bridge is built against OpenJFX 25, the version `scala-jfx` is built against; JCommander runs it on 26.
* **Package** `com.anjunar.scalaee.property.javafx` (3.3). Like the engine's package, it sees `private[property]` members of the core. The bridge uses the core's public API only; its scan rejects the internal package (22.4), a review the rest. **The name shadows JavaFX's root package** **[V]** (E-P73): `import com.anjunar.scalaee.property.*` brings the sub-package `javafx` into scope, and after it `import javafx.scene.control.TextField` and every qualified `javafx.…` fail to compile. The owner kept the name (Q-P67). An application imports JavaFX before that wildcard import, imports the core's types one by one, or writes `_root_.javafx`; `import com.anjunar.scalaee.property.javafx.*` alone shadows nothing.
* **No weak listeners**: the core has none (10.6), and the bridge does not use JavaFX's `WeakChangeListener`, `WeakInvalidationListener` or `WeakListChangeListener`. Lifetimes come from the owner, never from the garbage collector.

```scala
// build.sbt – sketch
lazy val javafxMatrix = projectMatrix
  .in(file("javafx"))
  .withId("scalaEePropertyJavaFx")
  .dependsOn(coreMatrix)
  .settings(
    name := "scala-ee-property-javafx",
    libraryDependencies += "org.openjfx" % "javafx-base" % javafxV % Provided classifier javafxClassifier
  )
  .jvmPlatform(scalaVersions = Seq(scalaV), settings = jvmSettings)   // no JS and no Native row;
                                                                      // apiBaselineSettings from its first release (Q-P66)
```

### 24.3 API

The elements are decided (ADR-P14) **[D]**; phase 7a fixed their signatures **[V]** (E-P76):

```scala
package com.anjunar.scalaee.property.javafx

trait FxScope:
  def own(subscription: javafx.util.Subscription): Unit   // ended by the owner when the owner ends
  def checkThread(): Unit                                 // throws off the owner's thread
  def report(error: Throwable): Unit                      // an exception caught at the crossing (24.5, rule 9)

object FxScope:
  def manual(report: Throwable => Unit): FxScope & AutoCloseable   // the creating thread is the owner's thread

extension [T](p: ReadOnlyProperty[T])         def asObservable(using FxScope): ObservableValue[T]
extension [T](p: ReadOnlyProperty[Option[T]]) def asNullableObservable(using FxScope): ObservableValue[T]
extension (p: ReadOnlyProperty[Boolean])      def asObservableBoolean(using FxScope): ObservableBooleanValue
extension (p: ReadOnlyProperty[Int])          def asObservableInteger(using FxScope): ObservableIntegerValue
extension (p: ReadOnlyProperty[Long])         def asObservableLong(using FxScope): ObservableLongValue
extension (p: ReadOnlyProperty[Double])       def asObservableDouble(using FxScope): ObservableDoubleValue

extension [T](p: Property[T])
  def asFxProperty(using FxScope): javafx.beans.property.Property[T]
  def follow(source: ObservableValue[? <: T])(using FxScope): Unit
extension [T](p: Property[Option[T]])
  def asNullableFxProperty(using FxScope): javafx.beans.property.Property[T]
  def followNullable(source: ObservableValue[? <: T])(using FxScope): Unit
extension (p: Property[Boolean])
  def asFxBooleanProperty(using FxScope): BooleanProperty
  def followBoolean(source: ObservableValue[? <: java.lang.Boolean])(using FxScope): Unit
extension (p: Property[Int])
  def asFxIntegerProperty(using FxScope): IntegerProperty
  def followInteger(source: ObservableValue[? <: Number])(using FxScope): Unit
extension (p: Property[Long])
  def asFxLongProperty(using FxScope): LongProperty
  def followLong(source: ObservableValue[? <: Number])(using FxScope): Unit
extension (p: Property[Double])
  def asFxDoubleProperty(using FxScope): DoubleProperty
  def followDouble(source: ObservableValue[? <: Number])(using FxScope): Unit

extension [T](l: ReadOnlyListProperty[T])
  def asObservableList(using FxScope): ObservableList[T]
```

| Element | From → to | Direction | Behaviour |
|---|---|---|---|
| `asObservable` | `ReadOnlyProperty[T]` → `ObservableValue[T]` | model → JavaFX | `getValue` gives the value of the last delivery; invalidation and change listeners are JavaFX's |
| `asObservableBoolean`, `asObservableInteger`, `asObservableLong`, `asObservableDouble` | `ReadOnlyProperty[Boolean]`, `[Int]`, `[Long]`, `[Double]` → JavaFX's typed observable values | model → JavaFX | What JavaFX's typed `bind` and `Bindings` take; the values are `java.lang.Boolean` and `Number` |
| `asFxProperty` | `Property[T]` → a JavaFX `Property[T]` the bridge owns | both | Kept equal to the model; a control binds to it with JavaFX's `bind` or `bindBidirectional` |
| `asFxBooleanProperty`, `asFxIntegerProperty`, `asFxLongProperty`, `asFxDoubleProperty` | `Property[Boolean]`, `[Int]`, `[Long]`, `[Double]` → JavaFX's typed properties | both | JavaFX's typed properties are properties of `java.lang.Boolean` and `Number`; the generic form does not fit their `bindBidirectional`. `String` needs no variant |
| `asObservableList` | `ReadOnlyListProperty[T]` → `ObservableList[T]` | model → JavaFX | An unmodifiable mirror (24.5, rules 4 and 5) |
| `follow` | a JavaFX `ObservableValue` → `Property[T]` | JavaFX → model | Binds the property (9.1) to a property the bridge owns and writes from JavaFX: while the scope is open the property is bound, and a write to it throws `BoundPropertyException`; when the scope ends it is unbound and keeps its last value. A property that cannot be bound (bound already, or part of a bidirectional binding) throws at the call, and nothing is connected. Typed variants `followBoolean`, `followInteger`, `followLong`, `followDouble` for JavaFX's boolean and numeric values |
| for sets and maps | `SetProperty`, `MapProperty` → `ObservableSet`, `ObservableMap` | model → JavaFX | Not proposed; added when a consumer needs them |

The `Option` variants `asNullableObservable`, `asNullableFxProperty` and `followNullable` map `None` to `null` and back (rule 6). The typed `follow` variants and the typed properties map a `null` from JavaFX to `false` and 0, as JavaFX's own typed `bind` does **[V]** (E-P76, scenario `rule-07-follow`). Every element takes its owner as a context parameter and registers one `javafx.util.Subscription` with it; the JavaFX object it returns is the only thing a caller keeps.

### 24.4 The owner: `FxScope`

JavaFX has no component lifecycle; a `Node` has no end. Each UI library brings its own: `scala-jfx` ends its components when they are unmounted, an FXML controller lives as long as its window. The bridge knows none of them (24.2). `FxScope` is the smallest contract between the bridge and an owner **[D]** (Q-P65):

* **`own(subscription)`.** Every connection hands its teardown to the owner as a `javafx.util.Subscription`, the handle `scala-jfx`'s components already own (`addSubscription`) **[V]** (E-P71). Ending it removes the bridge's listener from the model's observable and the bridge's listener from the JavaFX side. The adapter then keeps the value of its last delivery and never changes again.
* **`checkThread()`.** Called when a connection is made and before each crossing: each delivery into JavaFX and each write from JavaFX into the model. JavaFX's scene graph belongs to its application thread, and a graph of this framework belongs to one thread (ADR-P09); for a UI they must be the same thread. A write from another thread violates 16.2, which the core does not detect. The bridge detects it where it would do harm: the exception is thrown in the bridge's listener, and the core rethrows it at the writer (8.7), on the wrong thread, where the mistake was made **[D]**. A write from JavaFX on the wrong thread is stopped the same way; JavaFX gives the exception to that thread's uncaught-exception handler (rule 9) **[V]** (E-P76, scenario `rule-09-exceptions`).
* **`report(error)`.** Where an exception would cross from one model into the other (24.5, rule 9).
* **`FxScope.manual(report)`** is a scope for tests and for JavaFX code without a UI library: `close()` ends what it owns, in reverse order; its thread is the one that created it.

The adapter between an owner and the bridge belongs to the application. For `scala-jfx` it is four lines (JCommander's, E-P71):

```scala
given componentScope(using c: AbstractComponent, errors: UiErrorHandler): FxScope with
  def own(s: javafx.util.Subscription): Unit = c.addSubscription(s)
  def checkThread(): Unit                    = FxThreadGuard.requireFxThread("bridge")
  def report(e: Throwable): Unit             = errors.handle(e, "bridge")
```

It lives in neither library, because neither may know the other. When a second application needs it, it becomes a small module of its own (ADR-P14, revisit).

### 24.5 Semantics

Each rule is a criterion of 24.7 **[D]** (ADR-P14).

1. **The model wins at the start.** An adapter starts with the model's value. A control bound to it with JavaFX's `bindBidirectional` adopts that value: JavaFX's receiver adopts the argument's value, as the core's does (9.2, Q-P12).
2. **No echo.** A value the bridge carries from JavaFX into the model is not carried back: the bridge writes `Property.batch { p.set(v); own.skipPending() }` (10.4). In the other direction a guard flag around the bridge's own write into JavaFX suffices, because JavaFX delivers synchronously and nested, where the flag idiom works. A model listener that corrects the value (normalisation, 8.5) is delivered to the bridge afterwards, and the correction reaches the bridge's JavaFX property. It does not reach a control bound to that property with `bindBidirectional` whose write it corrects: the correction arrives while JavaFX's binding still writes, and the binding ignores changes while it writes, as it does between two JavaFX properties **[V]** (E-P75). The control keeps the value it wrote, and a later change of the model reaches it; a normalisation the control must show belongs at the control, a `TextFormatter` **[D]** (Q-P69).
3. **One delivery, one JavaFX change.** What the core delivers to the bridge's listener once, JavaFX receives once: a batch (11.2) or a drain with several writes reaches a control as one change, with the net value for scalars (8.2) and with all its steps for lists.
4. **Lists step by step, on a mirror; the bridge computes the change.** The JavaFX list is a mirror updated from delivered changes, as 7.3 defines a mirror, not a view of the live list. The bridge applies a delivery's steps to the mirror one by one and computes the delivery's JavaFX change from them, which it fires with `ObservableListBase.fireChange` **[D]** (Q-P68). JavaFX's own change builder (`beginChange` … `endChange` with `nextAdd`, `nextRemove`, `nextPermutation`) is not used: it throws or names wrong indices for some sequences of steps in one change, on OpenJFX 25 to 27, so A-P14 fails **[V]** (E-P74). The change: the steps leave a prefix and a suffix of the list untouched; in the window between them, each element of the new list either is an element of the old list that the delivery kept or was added by it, and the table below says how each step counts. If the kept elements keep their order, the change has one sub-change per run of removed and added elements between two kept ones; otherwise a permutation comes first, as JavaFX orders sub-changes, which puts the kept elements in their new order and the removed ones after them. A delivery that leaves the window as it was (an insertion removed again) fires no change. Each step costs time linear in the window; a sort's window is the sorted range. A mirror costs a second array of references; memory is not a criterion (E-P11).
5. **The list is read-only for JavaFX.** Its mutators throw `UnsupportedOperationException`. Sorting, reordering and editing are intentions sent to the view model. A control that sorts its items in place, a `TableView` with its default sort policy, needs a sort policy that asks the model.
6. **`null` at the crossing.** The core gives `null` no meaning and expresses absence as `Option` (6.5); JavaFX uses `null` for absence (no selected item). The `Option` variants convert between the two; elsewhere a `null` passes unchanged.
7. **A JavaFX value becomes a real property.** The bridge never implements a read-only trait over a JavaFX value (ADR-P02); `follow` binds a property to one the bridge owns (9.1).
8. **No leaks.** While its scope is open, a connection holds the model's observable through one listener, which makes a derived value hot (5.3). When the scope ends, the listener is closed, the derived value becomes cold again, and no reference leads from the model to JavaFX (10.5).
9. **Exceptions do not cross.** JavaFX passes an exception thrown by its listeners to the thread's uncaught-exception handler, not to the caller **[V]** (E-P70); the core collects a listener's exception and rethrows it at the writer (8.7). The bridge stands where one model calls the other and catches there: an exception that reaches it from either side goes to `report`. If a write from JavaFX into the model fails (a bound property, a failing listener), the bridge reports it and sets its JavaFX property to the model's value, so the two do not diverge. That is a correction like rule 2's: a control bound to the property with `bindBidirectional`, whose write failed, keeps the value it wrote until the model changes again **[V]** (E-P76, section 5; Q-P69). JavaFX delivers that correction nested inside its notification of the failed value, so its listeners after the bridge see the correction first and then the outer change with the current value ("typed -> source", then "source -> source"), as with JavaFX's own `BidirectionalBinding` **[V]** (E-P76). A failed thread check is the exception: it is thrown, to reach the writer (24.4).
10. **Equality at the crossing.** JavaFX calls change listeners only when `equals` reports a difference **[V]** (E-P70), the core when the property's `Equality` does (6.2). A property whose `Equality` sees a change between values that `equals` finds equal (`reference`, `never`) reaches JavaFX's invalidation listeners, but not its change listeners. For what controls show this does not matter; a consumer that needs such changes in JavaFX uses values that `equals` distinguishes.
11. **No thread changes.** The bridge never moves work to another thread and cannot reach `Platform.runLater` (24.2). A consumer that computes elsewhere hands the result to the UI thread before it writes a property (16.2, 16.3).

| Step (7.3) | In the JavaFX change (Q-P68) |
|---|---|
| `Inserted(index, elements)` | the elements are added |
| `Removed(index, elements)` | the elements are removed |
| `Replaced(index, old, new)` | the old elements are removed and the new ones added |
| `Moved(from, to)` | the element is removed and added: JavaFX has no move |
| `Permuted(from, permutation)` | the elements keep their identity: if the kept elements change their order, a permutation (`getPermutation(i)`, the new index of the element at `i`) |

### 24.6 What the bridge does not do

* No conversion beyond JavaFX's boxes (`java.lang.Boolean`, `Number`) and `null`: formatting and parsing belong in a `computed` value or in `bindBidirectional` with conversions inside the model (9.2).
* No binding by name and no resolution engine (24.1).
* No instances of a UI library's type classes: `scala-jfx` takes the `ObservableValue` of `asObservable` through its own instances **[V]** (E-P71).
* Nothing on Scala.js: `scalajs-ui` binds on the core (12.9).

### 24.7 Phase 7 and acceptance criteria

Phase 7 implements this section; its questions are decided (Q-P63 to Q-P66; E-P69, E-P72), and so are the three that 7a raised (Q-P67 to Q-P69; E-P73 to E-P75). Its tests need `javafx-base` only, neither the JavaFX toolkit nor a display (A-P15). Controls are the consumer's to test: JCommander's spike puts 100,000 rows in a `TableView`.

| Step | Deliverables | Acceptance criteria |
|---|---|---|
| 7a Bridge | The module `scala-ee-property-javafx` with `FxScope`, `FxScope.manual`, the adapters of 24.3, its scan, a conformance program, mirror and leak tests | (1) Property-based: for random sequences of the core's list operations, batches and reentrant writes, a mirror updated only from JavaFX's `ListChangeListener.Change`s equals the core's list when each drain ends, and each delivery reaches JavaFX as one change, permutations mixed with insertions and removals included (A-P14; it failed, and the bridge computes the change, Q-P68). (2) Every rule of 24.5 has a conformance scenario whose log is identical on HotSpot and in a native image built with `--exact-reachability-metadata` and no metadata file (A-P15). (3) After a scope ends, no listener of the bridge remains on any observable, a derived value observed only through the bridge is cold, and dropped adapters are unreachable (JVM leak test). (4) The scan of 22.4 for the bridge passes; the core's scan is unchanged. (5) `apiCheck` covers the module from its first release (Q-P66). |
| 7b Consumer | JCommander's spike in its own repository: a `ListProperty` of 100,000 rows in a `TableView` with light cells, a two-way text binding without echo | (6) Reported, not a release criterion: what the bridge needed changed, and the time from a `setAll` of 100,000 rows to the table's update, as information |

No budget is proposed: per delivery, the bridge adds one listener call to JavaFX's own work, and for a list the computation of the change, linear per step in the window the steps touched (rule 4).

**7a, done** **[V]** (draft 0.17; E-P74, E-P76; `docs/phase7/report.md`), on Scala 3.9.0 and 3.10.1: (1) 1000 random sequences per run, about 12,000 deliveries, 3,919 with two or more steps and 816 with a permutation mixed with other steps: the copy equals the list after every delivery, and each delivery reaches JavaFX as one change at most, as one when it changes the list; (2) 13 scenarios, one per rule and two more (the typed variants, `FxScope.manual`), 192 lines, identical on HotSpot and in the native image (A-P15 holds); (3) the leak suite passes; (4) the bridge's scan passes with no violation, and the core's is unchanged; (5) `apiCheck` compares the bridge with itself until its first release (Q-P66).

---

## Appendix A — Evidence

Experiments ran on 2026-12-03 on the owner's Windows 11 machine: Oracle GraalVM 25.3.4.1 (JDK 25.0.4.1), scala-cli 1.16.0, sbt 2.1.2, Scala 3.9.0, Node.js 26.4.0, LLVM 23.1.6. Spike sources are in `spikes/`, their output in `docs/evidence/` (index with commands: `docs/evidence/README.md`).

| Id | Kind | What | Where |
|---|---|---|---|
| E-P1 | exp | Primitive operations called by the inherited methods of `mutable.IndexedBuffer`, `mutable.Set`, `mutable.Map` (Scala 3.9.0 library) | `spikes/collection-traits/`, `docs/evidence/E-P1-collection-traits.txt` |
| E-P2 | exp | Platform semantics on HotSpot, native image (`--exact-reachability-metadata`), Scala.js 1.22.0 on Node.js, Scala Native 0.5.12: equality of generic values; `ThreadLocal`; `WeakReference` (Scala.js 1.22.0 and 1.23.0 without, and 1.22.0 with `scalajs-weakreferences` 1.0.0 and ES2021); hash versus insertion order (and three further HotSpot runs); tracking through a context function; `addSuppressed`; `NaN` inside containers, in `LinkedHashSet` and as `LinkedHashMap` keys, and `LinkedHashMap` order after remove and re-add, on all four platforms; negative compiles for an untracked read and for implementing a closed trait | `spikes/platform-semantics/`, `docs/evidence/E-P2-*.txt` |
| E-P3 | exp | Object sizes with JOL 0.17 (default and compact object headers) and allocated bytes per write of a candidate write path (`ThreadMXBean`), HotSpot | `spikes/footprint/`, `docs/evidence/E-P3-*.txt` |
| E-P4 | exp | What Scala EE Reflection (plugin `sbt-scala-ee-reflection` 0.1.0-SNAPSHOT from the local repository) reports for property-holding members, scope `All` and `Annotated`, JVM and native image; the name clash | `spikes/reflection-probe/`, `docs/evidence/E-P4-*.txt` |
| E-P5 | src | `scalajs-ui` `ui.core.state` (629 lines), read in full | `scalajs-ui/scala/scalajs-ui-core/src/main/scala-3/ui/core/state/` |
| E-P6 | src | Uses of `ui.core.state` across `scalajs-ui` (core, forms, json, bridge, controls, editor, router, demo), its tests and git history | `scalajs-ui/scala/` |
| E-P7 | src, doc | `json-mapper` 1.2.0: property resolution, schemas, merge algorithm, null handling, threading; `docs/architektur-review.md`; `scala-universe`, `scala-reflect` as far as used | `json-mapper/`, `scala-universe/`, `scala-reflect/` |
| E-P8 | doc, src | Scala EE Reflection architecture draft 0.9 revision 7 (sections 1 to 3, 5 to 9, 13, 15, 18) and its public API (`Descriptors.scala`, `Annotations.scala`, `annotation/reflect.scala`) at `cf90778` | `scala-ee-reflection/` |
| E-P9 | doc | Scala EE CDI architecture draft 0.3 (working tree) | `scala-ee-cdi/docs/ARCHITECTURE.md` |
| E-P10 | src, doc | Saga Engine: `CLAUDE.md`, `README.md`, design documents, state classes, game loop, threading | `saga-engine/` |
| E-P11 | rec | The owner's decisions of 2026-12-03, in the session that wrote drafts 0.1 to 0.3: memory consumption is not a criterion ("Speicherverbrauch ist irrelevant, wir haben genug davon"); the effort of integrating the new properties into `scalajs-ui` is not to be considered; the owner creates the repository and its commits; an independent review at maximum effort was allowed | the session of drafts 0.1 to 0.3 |
| E-P12 | exp | The public signatures of section 4 and the examples of 4.6 (draft 0.2, unchanged in 0.3 and 0.4), compiled with Scala 3.9.0 for the JVM and Scala.js | `spikes/api-signatures/`, `docs/evidence/E-P12-api-signatures.txt` |
| E-P13 | rec | The owner's decision of 2026-12-03 on draft 0.3, asked whether to accept every recommendation at once and name only deviations, or to discuss the largest ones singly: "Alle Empfehlungen annehmen". Every recommendation of 19.4 (Q-P1 to Q-P35) and every decision record of 18.1 (ADR-P01 to ADR-P12) is accepted as proposed, with no deviation | the session that wrote draft 0.4 |
| E-P14 | doc | Scala EE Reflection architecture draft 0.9 revision 9 (`607d1e6`), status, N6 and 13.7: the Scala.js core (registry, descriptors, members, annotations, the plugin for Scala.js projects, the module list) is supported before Reflection 1.0, proxies stay JVM-only, Scala Native is linked without a support promise; decided by the owner on 2026-12-03 as Q-P11 of this framework; the work package "Scala.js core" runs before Reflection's phase 4 | `scala-ee-reflection/docs/ARCHITECTURE.md` |
| E-P15 | impl | Phase 1: the conformance program (55 scalar scenarios) on HotSpot, on Node.js after `fastLinkJS` and `fullLinkJS`, as a native image (`--exact-reachability-metadata`, no metadata file) and linked with Scala Native, each log compared with the golden files | `tests/`, `tests/golden/`, `docs/evidence/E-P15-conformance.txt`, `docs/phase1/report.md` |
| E-P16 | impl | Phase 1: the forbidden-API scan of 22.4 over the core's class files, and the scanner's self-test | `project/ForbiddenApiScan.scala`, `docs/evidence/E-P16-forbidden-api-scan.txt` |
| E-P17 | impl | Phase 1: unit (white-box), property-based (ScalaCheck), negative-compile tests on the JVM and Node.js; leak tests on the JVM | `tests/src/test/`, `docs/evidence/E-P17-tests-*.txt` |
| E-P18 | exp | Phase 1: JMH 1.37 on HotSpot C2 with `-prof gc` for B-P1 to B-P5, B-P9, B-P10, B-P12, B-P13, their baselines, and the diamond-heavy scenario of 17.4 | `benchmarks/`, `docs/evidence/E-P18-*` |
| E-P19 | exp | Phase 1: a plain timing harness on the JVM, in a native image and on Node.js (information, 17.4); the linked size of the core on Scala.js (Q-P20) | `benchmarks/plain/`, `docs/evidence/E-P19-plain-harness.txt`, `docs/evidence/E-P19-size-probe.txt` |
| E-P20 | impl | Phase 1 on Scala 3.10.1 (the Next axis): tests, scan, conformance and native link; a compiler crash of 3.10.1 in `compileErrors`, reproduced | `docs/evidence/E-P20-scala-next.txt`, `spikes/scala-next-typecheckerrors/` |
| E-P21 | rec | Owner decisions of 2026-12-03 on the Phase 1 delivery limit and batch exception handling (Q-P36, Q-P37) | `docs/evidence/E-P21-phase1-decisions.txt` |
| E-P22 | exp, rec | Reproduced a cached failure after `unbind()`, modelled recovery with a new version and checked G1 to G3. The owner confirmed Q-P38 on 2026-12-03. | `spikes/unbind-recovery/`, `docs/evidence/E-P22-unbind-recovery.txt` |
| E-P23 | exp | Hot computed re-evaluation and its baseline after the phase-1 fixes, measured with the JMH allocation profiler. | `docs/evidence/E-P23-hot-recheck.txt` |
| E-P24 | impl, exp | Phase 1 review snapshot, both Scala axes across the conformance targets, API scan, scalability probes and JMH recheck. | `docs/evidence/E-P24-phase1-final.txt`, `spikes/dependency-scalability/`, `docs/phase1/report.md` |
| E-P25 | rec | The owner's delegation of 2026-12-03 for phases 2 to 5 (decide every open question as recommended, without asking; every further agent a nested session) and the rule for the models of further sessions (Claude Fable at xHigh only for delicate matters, sparingly; Claude Opus at xhigh otherwise); "dann mal weiter" on 2026-12-04 | `docs/evidence/E-P25-phase2-delegation.txt` |
| E-P26 | impl | Phase 2: the conformance program (90 scenarios, 26 of them for collections) on HotSpot, Node.js after `fastLinkJS` and `fullLinkJS`, a native image (`--exact-reachability-metadata`, no metadata file) and Scala Native, each log identical to the golden files | `tests/golden/`, `docs/evidence/E-P26-conformance.txt`, `docs/phase2/report.md` |
| E-P27 | impl | Phase 2: the forbidden-API scan of 22.4 over the core's class files (87), and the scanner's self-test | `docs/evidence/E-P27-forbidden-api-scan.txt` |
| E-P28 | impl | Phase 2: unit, property-based (`CollectionPropertySuite`, `CollectionItemPropertySuite`), negative-compile, leak and fatal-error tests: 49 on the JVM, 38 on Node.js | `tests/src/test/`, `docs/evidence/E-P28-tests-*.txt` |
| E-P29 | exp | Phase 2: a mutation check of the collection tests: five defects planted in the engine, each caught | `spikes/collection-mutations/`, `docs/evidence/E-P29-mutations.txt` |
| E-P30 | impl | Phase 2 on Scala 3.10.1 (the Next axis): tests, scan, conformance and native link | `docs/evidence/E-P30-scala-next.txt` |
| E-P31 | exp | Phase 2: JMH 1.37 on HotSpot C2 with `-prof gc` for B-P6, B-P7, B-P8, B-P11, their baselines and a list scenario of 17.4 | `benchmarks/`, `docs/evidence/E-P31-*` |
| E-P32 | exp | Phase 2: the plain timing harness with the collection rows on the JVM, in a native image and on Node.js (information, 17.4) | `benchmarks/plain/`, `docs/evidence/E-P32-plain-harness.txt` |
| E-P33 | impl | Phase 3: the resolution engine's conformance program (8 scenarios, 94 lines) on HotSpot, Node.js after `fastLinkJS` and `fullLinkJS`, and a native image (`--exact-reachability-metadata`, no metadata file), each log identical to the golden files | `resolution-tests/golden/`, `docs/evidence/E-P33-resolution-conformance.txt`, `docs/phase3/report.md` |
| E-P34 | impl | Phase 3: the forbidden-API scan of 22.4 over the resolution engine (Reflection permitted), the core and the self-test; array class constants resolved | `docs/evidence/E-P34-forbidden-api-scan.txt` |
| E-P35 | impl | Phase 3: every test on Scala 3.9.0 after the phase 3 build changes (144: the core's 49 and 38, the engine's 29 and 28 on the JVM and Node.js), with every check | `docs/evidence/E-P35-tests.txt` |
| E-P36 | impl | Phase 3 on Scala 3.10.1: the engine's tests, scan and conformance on all four targets | `docs/evidence/E-P36-scala-next.txt` |
| E-P37 | exp | Phase 3, finding R1: the published Reflection plugin puts the runtime in `Runtime` on Scala.js, so the linker misses `RuntimeProvider`; the jar predates Reflection's Scala.js plugin support (`bf85d4b`) | `docs/evidence/E-P37-reflection-runtime-on-js.txt` |
| E-P38 | exp | Phase 4, Q-P41: `setAll` with the prefix/suffix rule against a minimal diff of the middle bounded by 64 edits. The list invariant of 7.3 on 800,000 random step sequences, minimality on 20,000 cases; for merge-like edits the elements carried and the rows an index-based renderer re-creates (n = 1000, two edits: 818 and 650 against 3 and 2.5); time per diff | `spikes/setall-diff/SetAllDiff.scala`, `docs/evidence/E-P38-setall-diff.txt` |
| E-P39 | impl | Phase 4: the pilots' conformance program (19 scenarios, 281 lines: JSON, forms, ORM, Saga) on HotSpot, Node.js after `fastLinkJS` and `fullLinkJS`, and a native image (`--exact-reachability-metadata`, no metadata file), each log identical to the golden files | `pilots/golden/`, `docs/evidence/E-P39-pilots-conformance.txt`, `docs/phase4/report.md` |
| E-P40 | impl | Phase 4: every test and check on Scala 3.9.0 after Q-P41 and with the pilots: the core's, the engine's and the pilots' suites on the JVM and Node.js (the JSON merge on 300 random graphs; the Saga frames' allocation on C2 and under `-Xint`), the scans, and the three conformance checks on every target | `docs/evidence/E-P40-tests.txt` |
| E-P41 | impl | Phase 4 on Scala 3.10.1: the same tests and checks | `docs/evidence/E-P41-scala-next.txt` |
| E-P42 | exp | Phase 5: TASTy-MiMa on sbt 2.1 and Scala 3.9/3.10. No sbt 2 plug-in; the library 1.4.1 runs with tasty-query 1.10.0 through its Java interface, compiled with Scala 3.10.1, with the JDK given as `java.base`; it finds the fixtures' three incompatibilities and none between the core and itself | `spikes/tasty-mima/`, `docs/evidence/E-P42-tasty-mima.txt` |
| E-P43 | impl | Phase 5: the API check (`apiCheck`): MiMa and TASTy-MiMa on a self-test, on the core and the engine against themselves, and against a published baseline. What is not API is three rules (`api-check/exclusions.txt`): the internal package, and `private[property]` members as artifact-private for TASTy-MiMa; MiMa reads their Scala visibility itself. Internal changes pass; a removed public method fails in both tools. The test covered no member that inline code compiles into its callers; E-P55 adds that case and the rule it needs | `project/ApiCheck.scala`, `api-check/`, `spikes/api-baseline/`, `docs/evidence/E-P43-api-check.txt` |
| E-P44 | impl | Phase 3 review: its twelve findings reproduced and resolved; the conformance program's 13 scenarios on every target (one per platform by design), the engine's tests on the JVM and Node.js, the scan with Reflection's SPI forbidden, the pilots' tests | `docs/evidence/E-P44-phase3-review.txt` |
| E-P45 | impl | Phase 5: every check and test against Reflection's snapshot of 2026-12-04 (master 0edbb13, ABI 4), without the build lines of E-P37: all pass; tests 69 and 58 (core, JVM and Node.js), 43 and 38 (engine), 4 and 2 (pilots); the API check with `api-check/exclusions.txt` | `docs/evidence/E-P45-reflection-snapshot.txt` |
| E-P46 | impl | Phase 4 review: its seven findings reproduced and resolved (Q-P46, Q-P47); the review's `setAll` oracle passes 15,001 cases on the JVM and Node.js against the changed core; `list-set-all` pins every row of 7.4's table and the limit; the ORM pilot refreshes per property; every check and test passes | `spikes/setall-oracle/`, `docs/evidence/E-P46-phase4-review.txt` |
| E-P47 | exp | Phase 5: JMH 1.37 on HotSpot C2 with `-prof gc`, every benchmark on the final code: B-P1 to B-P13 met; the scenarios of 17.4 (the form, the list, the 60 Hz batch, the diamond graph); the scalar properties of `scalajs-ui` ported to the JVM as the comparison baseline | `benchmarks/`, `docs/evidence/E-P47-*` |
| E-P48 | exp | Phase 5: the paired repeat of B-P2 and B-P12 with their baselines, five forks of ten iterations: B-P2 3.80 ns, B-P12 9.52 ns against the pair of plain writes, 4.95 ns (plus phase 1's 5 ns: 9.95 ns, Q-P55) | `benchmarks/`, `docs/evidence/E-P48-*` |
| E-P49 | impl | Phase 5: every check and test on the final tree, on Scala 3.10.1 and 3.9.0: the forbidden-API scans, the conformance checks of the core (90 scenarios), the engine (13) and the pilots (20) on four targets, the Scala Native link check, `apiCheck`, and the suites of the core, the engine and the pilots on the JVM and Node.js; all pass. The first 3.10.1 run showed the E235 warning in every caller of the inline `Property.batch`; `batch` now catches untyped, which warns nowhere and compiles to the same bytecode (spike) | `spikes/e235-inline-catch/`, `docs/evidence/E-P49-final-verification.txt` |
| E-P50 | exp | Phase 5: the plain harness in every configuration of 17.4: the JVM with Graal and with C2, C2 with an AOT cache (used for 1,312 of 1,380 classes), a native image without and with profile-guided optimisation, Node.js. Information, not budget evidence: one run each, through one shared loop; the image with a profile stayed within twice the value of every time budget in that run (Q-P55) | `benchmarks/plain/`, `docs/evidence/E-P50-plain-harness.txt` |
| E-P51 | exp | Section 23: typed property paths from selector lambdas whose parameter is the entity type, and a policy DSL and a query DSL on one capture protocol, against the real core. The library compiled on its own to a jar on Scala 3.9.0 and 3.10.1, the application against it; on Scala.js (Node.js) and Scala Native compiled together. Identical output in all four runs (the JVM with 3.9.0 and with 3.10.1, Scala.js and Scala Native with 3.9.0: three platforms, no native image; the negative cases on the JVM only): 12 selectors (scalars, nested, list, set, both map sides, a cycle, plain members, a plain `List`, a lazy-load stand-in, generic roots), typed ascriptions, composition, the requested `policy` and `query` forms, a self-join with two slots, canonical paths equal to the selector form, 0 entities constructed, 0 loads; the outer macros' trace (inner calls expanded first); 12 mistakes, each rejected on both versions with its message; crude costs | `spikes/property-paths/`, `docs/evidence/E-P51-property-paths.txt` |
| E-P52 | exp | Section 23: canonical paths with a `TypeToken` root resolved step by step through the unchanged resolution engine on Reflection's generated metadata (plugin 0.1.0-SNAPSHOT, the snapshot of E-P45), JVM, Scala 3.9.0: 17 paths (a cycle, `Option`, list, set, map keys and values, a plain member, a plain Java set and `List`, a `def` holder, applied generic roots, a generic method with a `TypeToken` in scope, composition); equal paths resolve to the same cached object; the step's logical property is the engine's own; a path into a class outside Reflection's scope fails with path, step and cause; 0 entities constructed; crude costs of building and of a cached resolution | `spikes/path-resolution/`, `docs/evidence/E-P52-path-resolution.txt` |
| E-P53 | src | Section 23.1: the application `anjunar-stack` at `38b80ce8` (read only): schema classes, property declarations, rule classes, criteria selections through schemas and their names, string selections, queries from JPQL strings, counted by a script; read with `json-mapper`'s `BeanSchema`, `VisibilityRule` and `EntitySchema` (E-P7) and the application's `RepositoryContext` | `spikes/metamodel-inventory/count.sh`, `docs/evidence/E-P53-metamodel-inventory.txt` |
| E-P54 | doc | Section 23.1: Scala EE ORM architecture draft 0.2 (sections 1.2, 3.2, 4.2, 7: references, fetch plans, alias instances, its prototype E-O7) and Scala EE Validation architecture draft 0.4 (5.4 type-safe property references, 7.2 paths), working trees of 2026-12-04 | `scala-ee-orm/docs/ARCHITECTURE.md`, `scala-ee-validation/docs/ARCHITECTURE.md` |
| E-P55 | impl | Phase 5 review: the eleven findings of the independent review of phase 5 checked and resolved (`docs/phase5/report.md`, section 12). The baseline test of E-P43 extended: with the new `api` rule a changed `Context.exitBatch` (D) and a renamed `Context.current` (F), which the inline `Property.batch` calls, fail in both tools; the core compiled with Scala 3.10.1 passes with the release not compared (E); A to C as in E-P43. `apiCheck` in the working tree on Scala 3.9.0 and 3.10.1 | `spikes/api-baseline/baseline-test.ps1`, `api-check/`, `project/ApiCheck.scala`, `.github/workflows/ci.yml`, `docs/evidence/E-P55-phase5-review.txt` |
| E-P56 | rec | The owner's delegation of phase 6, 2026-12-04: section 23 first reviewed independently by Claude Fable at effort max, then Q-P50 to Q-P53 decided as recommended and phase 6 implemented in the resolution module (1.1); Q-P54 waits for the owner's own yes | `docs/evidence/E-P56-phase6-delegation.txt` |
| E-P57 | rec | The owner's decisions of 2026-12-05 on two findings of the independent review of section 23: paths in an artifact of their own, `scala-ee-property-path`, that depends on Reflection's api only (F1, Q-P56), and a Scala Native row for paths and their resolution (F2, Q-P57); the questions and the chosen options verbatim | `docs/evidence/E-P57-section23-owner-decisions.txt` |
| E-P58 | exp | Section 23 after the review (Q-P56; F5, F6, F20, F22): the path library compiled alone, without the core, on Scala 3.9.0 and 3.10.1; the selector classifies the type reached by its constructor with the engine's table and the closed table of collections, and computes `V` as the resolver reaches it with a transparent macro: 25 typed paths (holders, `Option` declared and in a holder, holders of holders, a union, `Some`, all three collection kinds as holders and plain, a `def` holder), several selectors through a consumer's inline varargs, a bounded type parameter; 22 rejections, each with its message; an application without the core on its class path; a marker outside a path fails to compile | `spikes/path-artifact/`, `docs/evidence/E-P58-path-artifact.txt` |
| E-P59 | src | Section 23.1 after the review (F17): E-P53's script extended and run again on `anjunar-stack` at `38b80ce8` (read only): E-P53 reproduces; schema member declarations by method (424 `property`, 253 `reference`, 36 `list`, 2 `set`; 614 naming a rule class), the search framework (49 predicate and 40 sort providers, 52 `@RestPredicate`, 41 `@RestSort`), 16 selections `query("member" -> …)`, 10 `root.get[T]("member")`, 9 subqueries; the search framework read | `spikes/metamodel-inventory/count.sh`, `docs/evidence/E-P59-metamodel-inventory-recount.txt` |
| E-P60 | exp | Phase 6, criterion (5): `apiCheck` covers the path artifact (path-itself 0/0 problems) and, in a copy of the repository against a reconstructed baseline published to a file repository inside the copy, shows the engine of 1.1 and the path artifact as additions only (A passes), reports a changed engine signature and a removed `PropertyPath./` (B and D fail, 1 binary and 1 TASTy problem each) and accepts a public addition (C passes) | `docs/evidence/E-P60-api-additions.txt` |
| E-P61 | exp | Phase 6, criterion (5): the core, the path artifact and the engine built with Scala 3.9.0, published to a private file repository, used by an application compiled with Scala 3.10.1 (selectors, composition, `elements`, a capture DSL in both expansion orders, a computed value): the output is identical to the same application compiled with 3.9.0. And a finding for Reflection: the generated code for the wrapper class of a top-level `@main` method does not compile, on both versions | `docs/evidence/E-P61-scala-next-consumer.txt` |
| E-P62 | exp | Phase 6c, criterion (11), A-P12: 100 queries of four or five captured paths, in the JPQL pilot's lambda form, add 4.1 to 5.0 s to a cold and 1.1 to 1.5 s to a warm compilation on Scala 3.10.1 and 3.9.0 (medians of two runs), 517 bytes of class file per query | `docs/evidence/E-P62-compile-time.txt` |
| E-P63 | exp | Phase 6c, criterion (10), B-P14 and B-P15 with JMH on HotSpot C2, forks pinned to the performance cores: a cached `resolve` 9.24 to 35.31 ns and 0 B for the budgeted roots, 48.73 to 88.46 ns for the deep root; a selector of three steps 15.23 ns and 160 B; a capture of three paths 55.00 ns and 560 B | `docs/evidence/E-P63-jmh-paths.txt`, `docs/evidence/E-P63-jmh-paths.json` |
| E-P64 | exp | Phase 6, the final verification: every test and check of the CI workflow, on Scala 3.10.1 and 3.9.0, each with a fresh sbt disk cache and the projects cleaned: the core's, the path artifact's, the engine's and the pilots' tests on the JVM and Node.js; the three forbidden-API scans; the conformance programs of the core, the engine (with the paths and capture sections) and the pilots on HotSpot, in a native image and on Node.js (`fastLinkJS`, `fullLinkJS`), and on Scala Native; `apiCheck` | `docs/evidence/E-P64-phase6-verification.txt` |
| E-P65 | rec | The owner's decisions around the independent review of phase 6, 2026-12-05, verbatim: the review itself ("Yes, review it"), Scala EE Reflection 1.0 after the review with one local snapshot of Property for validation (Q-P59), the paths in 1.0 (Q-P60, revising Q-P53) | `docs/evidence/E-P65-phase6-review-owner-decisions.txt` |
| E-P66 | exp | The review of phase 6 reproduced and its fixes checked: the review's probe of 226 cases on the reviewed tree (8 compiler crashes, 21 selectors that did not resolve, 12 with another `V`) and on the final tree on Scala 3.9.0 and 3.10.1 (no crash; one unresolved root and six differing `V`, each a documented rule); the F12 experiment (an internal refactoring of the macro objects: TASTy-MiMa 1 problem without the exclusion rule, 0 with it); `Vector.from` keeps a varargs caller's array on Scala Native only | `docs/evidence/E-P66-phase6-review-fixes.txt` |
| E-P67 | exp | After the review, on Scala EE Reflection 1.0.0-SNAPSHOT (the code of its tag v1.0.0, compared entry by entry with a build of its commit 67db965): every test and check of the CI workflow on Scala 3.10.1 and 3.9.0, fresh caches, every project cleaned: all 26 groups exit 0; tests 67/56 and 69/58 (core), 10/5 (paths), 78/61 (engine), 7/5 (pilots), none failed; every conformance log identical to the golden files on all five targets; `~/.ivy2/local/com.anjunar` unchanged | `docs/evidence/E-P67-phase6-final-verification.txt` |
| E-P68 | exp | After the review, on Scala EE Reflection 1.0.0-SNAPSHOT, B-P14 and B-P15 measured again as in E-P63, with a selector of six steps added; the machine was shared and other builds disturbed part of the run (logged): a cached `resolve` 11.62 to 30.23 ns and 0 B for the budgeted roots; a selector of three steps 26.85 ns and 208 B, of six 38.49 ns and 272 B; the 48 B and about 11 ns more than E-P63 per path are the copy of F9 | `docs/evidence/E-P68-jmh-paths.txt`, `docs/evidence/E-P68-jmh-paths.json` |
| E-P69 | rec | The owner's decision of 2026-12-05, in the session of the JCommander architecture: the bridge between this framework and JavaFX is a module of this repository ("das Brückenmodul bitte in scala-ee-property rein"), and section 24 with an ADR is written here ("Ja, ADR schreiben"); the words verbatim, with what is and is not decided | `docs/evidence/E-P69-javafx-bridge-owner-decision.txt` |
| E-P70 | src | OpenJFX 25.0.5.1, the classes and sources of `javafx-base` and the classes of `javafx-graphics`: the packages of `javafx-base`; `Subscription` (since 21), `ObservableValueBase` and `ObservableListBase` in it, `Platform` in `javafx-graphics`; change listeners called only when `equals` differs, listener exceptions sent to the uncaught-exception handler; the change builder merging a permutation with earlier additions and removals and reading the list's size while it builds | `docs/evidence/E-P70-javafx-base.txt` |
| E-P71 | src, doc | What the first consumer needs: `scala-jfx`'s core (its type classes for read-only sources, `AbstractComponent.addSubscription` with `javafx.util.Subscription`, `FxThreadGuard` on `Platform`, `UiErrorHandler`), working tree of 2026-12-05; the JCommander architecture draft of 2026-12-05, sections 3.1, 7.7, 15.1 and 17 | `docs/evidence/E-P71-scala-jfx-and-jcommander.txt`; `scala-jfx/scala/scala-jfx-core/`, `jcommander/ARCHITECTURE.md` |
| E-P72 | rec | The owner's decision of 2026-12-05, in the session of the JCommander architecture, on Q-P64 to Q-P66: asked "Q-P64 bis Q-P66 wie empfohlen entscheiden?", chose "Wie empfohlen"; with Q-P63, ADR-P14 is accepted | `docs/evidence/E-P72-javafx-bridge-owner-decisions.txt` |
| E-P73 | exp, rec | Phase 7a: the bridge's package name `javafx` shadows JavaFX's root package after `import com.anjunar.scalaee.property.*` (the first test suite's compile error; three scala-cli programs with a library package of either name and the workarounds); the owner's decision to keep the name (Q-P67), verbatim | `spikes/javafx-package-shadowing/`, `docs/evidence/E-P73-javafx-package-shadowing.txt` |
| E-P74 | exp, rec | Phase 7a: JavaFX's `ListChangeBuilder` builds wrong changes for some sequences of steps in one change: `NullPointerException` when a removal follows a permutation that separates added elements (OpenJFX 25.0.5.1, 26.0.2 and 27.0.1.1), wrong indices when an element added in the same change is removed again (25 and 26); found by the bridge's property test, reproduced with `javafx-base` alone, the causes in its sources; the bridge's own change and the suites that pass with it, with what the property test covers; the owner's decision (Q-P68), verbatim | `spikes/javafx-change-builder/`, `docs/evidence/E-P74-javafx-change-builder.txt` |
| E-P75 | exp, rec | Phase 7a: a correction made while JavaFX's `bindBidirectional` writes does not reach the property the value came from: the bridge's conformance program, JavaFX's properties alone on OpenJFX 25 to 27, and `BidirectionalBinding`'s source; the owner's decision (Q-P69), verbatim | `spikes/javafx-bidirectional-correction/`, `docs/evidence/E-P75-javafx-bidirectional-correction.txt` |
| E-P76 | exp | Phase 7a, the final tree, on Scala 3.10.1 and 3.9.0 with a fresh cache each and the bridge's projects cleaned: the bridge's suites (9 tests), its conformance program on HotSpot and in a native image built with `--exact-reachability-metadata` (13 scenarios, 192 lines, identical to the golden files on both), its scan (no violation) and the scans of the core, the engine and the path artifact, and `apiCheck` (the bridge against itself); the warnings; afterwards the guide's examples (`GuideBridgeSuite`), which showed that rule 9's correction does not reach a control bound with `bindBidirectional` either | `docs/evidence/E-P76-phase7-verification.txt` |
| E-P77 | exp, rec | XR-O2, collections that load on access (7.9): the owner's decision of Q-P70, verbatim; eight conformance scenarios (`load-*`) on HotSpot, Node.js (fastLinkJS and fullLinkJS), in a native image and on Scala Native, identical; the guide's example as a test on the JVM and Scala.js; `apiCheck` against the core before the change: additions only (one internal member excluded); every test and check of the modules above the core green | `docs/evidence/E-P77-loading-on-access.txt` |
| E-P78 | rec | Q-P54 decided by the owner: the ORM adopts paths now, validation in 1.1; the question as put to him and his answer, verbatim | `docs/evidence/E-P78-q-p54-decided.txt` |
| E-P79 | rec | XR-O5 decided by the owner for 1.1: bidirectional associations in the ORM's 1.1 as an `@Owner` field, a synchronous hook on collection mutations in Property's 1.1; his decision as relayed, verbatim | `docs/evidence/E-P79-xr-o5-for-1.1.txt` |
| E-P80 | exp, rec | XR-O5, the containment hook (7.10): the model, a copy of the 1.0 core with the hook (`prototype.patch`) and a scala-cli program of 17 scenarios with checks, run on HotSpot and on Node.js with identical output, all checks passed; scenario 15 run with the hook before and after the version moved; the ORM thread's answer to the proposed shape, as relayed | `spikes/xr-o5-containment/`, `docs/evidence/E-P80-xr-o5-model.txt` |
| E-P81 | exp, src | XR-O5 built and verified (7.10): the conformance program on HotSpot, Node.js (fastLinkJS and fullLinkJS), in a native image and on Scala Native against its golden files, the suites on the JVM and on Node.js, `apiCheck` against 1.0.0; an A/B of B-P2, B-P3, B-P6, B-P7, B-P8 and B-P11 with their baselines against v1.0.0, two clean rounds on the performance cores, and JMH of holders with a hook | `core/`, `tests/`, `benchmarks/.../ContainmentBenchmarks.scala`, `spikes/xr-o5-containment/ab/`, `docs/evidence/E-P81-xr-o5-verification.txt` |
| E-P82 | exp | XR-O2's cost (17.3; the Anjunar stack plan's A-P2): JMH 1.37 on HotSpot C2 with `-prof gc`, B-P6, B-P7, B-P8 and B-P11 with their baselines at the benchmarks' own sizes, the tree before XR-O2 (7d8d35d) against v1.0.0 (e10f215), alternately in three rounds on the performance cores, round 1 discarded for another session's load: B/A 0.999 (geometric mean of rounds 2 and 3), allocation identical, the bounds met | `spikes/xr-o2-cost/ab/`, `docs/evidence/E-P82-xr-o2-cost.txt` |

The independent reviews of drafts 0.1 and 0.2 (Appendix C) built executable models of the drafts' delivery rules and compiled the draft's signatures in scratch directories outside the repository; where this document cites it, it says so, and the findings it relies on were either reproduced as evidence (E-P2: `WeakReference` with the library, `NaN` in containers and sets; E-P12) or follow from the draft's own text.

## Appendix B — Sources

* The brief: *Scala EE – Native Scala Property Framework*, sections 1 to 15.
* Scala EE Reflection, `docs/ARCHITECTURE.md`, draft 0.9 revision 7, and `scala-ee-reflection-api` at `cf90778`; revision 9 at `607d1e6` for its Scala.js support (N6, 13.7).
* Scala EE CDI, `docs/ARCHITECTURE.md`, draft 0.3.
* `scalajs-ui` 1.1.7 (`bd67654`), `json-mapper` 1.2.0, `saga-engine` (master).
* Scala 3.9.0 standard library (`scala.collection.mutable`), Scala.js 1.22.0 and 1.23.0 linkers, `scalajs-weakreferences` 1.0.0, Scala Native 0.5.12, GraalVM 25.3.4.1, JOL 0.17, as exercised by the experiments.
* JavaFX properties and observable collections, as conceptual reference only (brief 1).
* For section 24: OpenJFX 25.0.5.1 (`javafx-base` and `javafx-graphics`), `scala-jfx` and the JCommander architecture draft of 2026-12-05 (E-P70, E-P71).

## Appendix C — Change log

| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-03 | First draft |
| 0.2 | 2026-12-03 | Revised after an independent adversarial review (2 blockers, 8 major, 7 minor findings). Bidirectional binding propagates within the write instead of through delivery (5.7, 9.2, 18.9). Derived values specified with `valid` and `queued` flags, version stamps and cut-off, a marking rule, failures as results, baselines at registration, and invalidation once per valid-to-invalid transition (5.3, 5.5, 6.6, 8.1). Delivery order: sources before derived values (8.3). "Round" replaced by delivery and drain; the guarantees restated as G1 to G3; the list invariant now refers to the state at the start of the delivery (7.3, 8.2). Set and map changes computed from operation logs per listener baseline (5.9, 7.5, 7.6). `skipPending()` replaces the flag idiom; 14.2's refresh recipe corrected; the claim that the forms' guards all disappear withdrawn (2.2, 10.4). `observe` specified as register-then-deliver (10.2). Propagation limits keep undelivered changes; the fatal set named; non-suppressible body throwables handled; stack overflow per platform (8.6, 8.7, 15.3). Equality claims narrowed: `NaN` in containers and in sets and keys unsupported, with new evidence (6.2, E-P2). Writes inside computed bodies and escaped trackers rejected or unsupported (5.4). API: `modify` instead of `update(f)`, `inline` batch, `Subscriptions.-=` and pruning, `Subscription.onClose` and `skipPending`, list element `Equality`, `netRemoved`/`netInserted`, change types as case classes with an `IndexedSeq` permutation, set `snapshot` as an ordered `Vector`, map `asMap` and value equality, `sortInPlaceBy` removed; engine `isReadable`, `isStable`, validating `Scalar.set`; generic classes, holders of holders and `def` holders (4, 12.3, 12.4), all compiled (E-P12). `WeakReference` statement corrected (links with an extra library), hash-order statement corrected, the 12.2 table's classification marked as a proposal, extension methods and collection bindings addressed, an API map from `scalajs-ui`, budgets B-P9 to B-P13, open questions Q-P23 to Q-P35, risks R-P10 and R-P11. |
| 0.3 | 2026-12-03 | Revised after a second independent review, which tested 0.2 with an executable model of sections 5.1 to 5.7 (1 blocker, 9 major, 5 minor findings). Every listener record carries its own baseline (version and value, or log position), so nodes keep no old value and baselines only move forward (5.1, 5.6, 8.2, 8.8). `skipPending()` is used inside a batch after the own write and drops everything pending for that listener (10.4, 14.2). Every write that reaches the context opens an implicit batch, so bidirectional partners are written before anything drains (5.5, 5.7). `inQueue` and `hasRecord` are separate; kept changes are queued again by the next write or marking that reaches them, also for derived values (5.5, 5.6, 8.6). The limits count repeat deliveries only and are stamped with the context, so correct programs and graphs handed between threads never meet them (8.6). Failures are collected once, cached failures are not collected again, the carrier is the first throwable that accepts suppression, a fatal body throwable resets without a drain (8.7, 11.5). Cycle detection spans the whole validation (5.3). Derived events start from the last good value, never from a failure (5.3, 6.6). The drain skips queue entries of nodes that became cold (5.3, 5.6). Sets net by `==` again, without an instance rule, which would differ by platform; maps by value equality (7.5, 7.6). `bind` and `unbind` keep one node and one version (5.8, 9.1). Registration validates derived values for every listener kind (5.3, 8.1). Writes inside bodies are rejected before anything is stored, through an evaluation depth in the context (5.2, 5.4). A failing drain at `bind` or `bindBidirectional` closes the binding again (9.1, 9.2). `observe`'s first call is the one listener call a batch allows (10.2, 11.2). Logs exist only while a node has listeners (5.5, 5.9). |
| 0.4 | 2026-12-03 | The owner's decisions (E-P13): every recommendation of 19.4 and every decision record of 18.1 accepted as proposed, without deviation. No rule of sections 3 to 16 changed. Status, section 1 and the roadmap record the approval; phase 0 is done (section 20). Every proposal covered by the decisions is marked **[D]**; **[P]** remains for the recommended defaults of the JSON mapper's policy (13.4) and the budgets of 17.3, which the owner confirms after measurement. The records of 18.1 are *Accepted*; 19.4 has a decision column; section 4 is titled "Public API". Reflection's revision 9 builds its Scala.js core before its 1.0 on the decision on Q-P11 (E-P14): 2.1, RR-P1, RR-P4 and R-P2 updated. |
| 0.5 | 2026-12-03 | Phase 1 implemented and reported (`docs/phase1/report.md`). No rule of sections 3 to 16 changed. Two details the text left open or stated twice differently became questions for the owner: Q-P36 (whether the set-aside test of 5.6 reads `>= 100`, as the prose of 8.6 requires) and Q-P37 (whether a `boundary.Break` out of a batch body is attached to the carrier of 8.7 or lost); 5.6 and 8.7 point to them. Assumptions A-P1, A-P2, A-P8 and A-P9 verified, A-P6 for the scalar core (19.3; the markers of 5.4 and 17.2 updated). 17.3 records the measured budgets and the B-P12 proposal. Appendix A: E-P15 to E-P20. |
| 0.6 | 2026-12-03 | The owner confirmed Q-P36, Q-P37 and Q-P38 (E-P21, E-P22). Sections 5.6 and 8.6 specify how the limits count and retain pending changes. Sections 8.7, 8.9 and 11.5 specify how the carrier retains a `boundary.Break` as suppressed. Sections 5.8 and 9.1 specify recovery from a failed binding on `unbind()`. Section 5.3 states when a cyclic graph cools. |
| 0.7 | 2026-12-04 | Phase 2 implemented, independently reviewed (12 findings, all resolved) and reported (`docs/phase2/report.md`), under the owner's delegation (E-P25). Two questions decided as recommended: Q-P39 (a set is a `LinkedHashMap` from element to stored instance) and Q-P40 (index-based traversals of `asSeq` are [U]). From the review: an operation decides first and stores nothing if its user code changes the collection (`ConcurrentModificationException`), builds its entries and reserves log room before the store, and commits inside its `try` (5.5); a failed fold moves no baseline (5.6); listeners with the same baseline share a fold when consecutive (5.9); 7.2, 7.3 (net complexity and caching), 7.6 (key instances) and 7.8 (`computed { lines() }`) made precise. A-P3 verified for the collection budgets, A-P6 for collections (19.3); 17.3 records the phase 2 measurements. Appendix A: E-P25 to E-P32. |
| 0.8 | 2026-12-04 | Phase 3 implemented and reported (`docs/phase3/report.md`) under the owner's delegation (E-P25): the resolution engine runs on the JVM, in a native image and on Scala.js with identical conformance lines. No rule of sections 5 to 11 changed. Made precise from the implementation: 12.3 (Java members: a `JavaField` is stable, a bean getter or record accessor is not; a top-level type annotation is looked through, anything else that contains a holder stays plain); 12.4 (readability is checked first; a read-only logical property refuses `set` with `UnsupportedOperationException` and is never bound; `null` and the platform's own value checks in `Scalar.set`, a described class checked by its erasure; a member that holds `null` during construction). RR-P1 met by the published snapshot, with one build line for its plugin on Scala.js (E-P37); R-P2 resolved; A-P7 verified for ABI 3. 3.1 and 15.1: the engine on Scala.js. The forbidden-API scanner resolves array class constants. Appendix A: E-P33 to E-P37. |
| 0.9 | 2026-12-04 | Phase 4 ran and is reported (`docs/phase4/report.md`) under the owner's delegation (E-P25): four consumer pilots in `pilots/` on the core and the resolution engine, identical on all four targets. One rule changed, modelled first: Q-P41, `setAll` reports a minimal diff of the middle within 64 edits (7.4 and the diff bullet of 5.9), since the prefix/suffix rule refuted A-P5 (E-P38); Q-P10 notes the refinement. 10.4 classifies the guards of `scalajs-ui`'s forms and names the third replacement, `bindBidirectional` with a conversion; 14.2 records the ORM pilot's failing flag; 17.5 and 2.5 record the Saga pilot's allocation, including the box a caller makes for an `Int` outside `Integer`'s cache. R-P1, R-P3, R-P6, A-P4 and A-P5 updated; section 20 and 21 phase 4 done. Appendix A: E-P38 to E-P41. |
| 0.10 | 2026-12-04 | Phase 5 done up to the owner's part (`docs/phase5/report.md`) under the owner's delegation (E-P25). The independent reviews of phases 3 and 4 are resolved (E-P44, E-P46): Q-P42 to Q-P45 (12.3, 12.4, 13.4: a holder with a wildcard argument is read-only, `resolve` of an applied type, a `var` holder is stable and replaceable, `LogicalProperty.visibility`), Q-P46 (14.2: a refresh skips and resets the tracking of the properties it writes only) and Q-P47 (6.2, 7.4: an `Equality` is a function of its arguments, and `setAll` stays correct if it is not; checked with the review's randomised oracle). Everything verified against Reflection's snapshot of 2026-12-04 (E-P45). The API check with MiMa and TASTy-MiMa, and early semantic versioning from 1.0 on (3.4, 22.4, Q-P48; E-P42, E-P43). The budgets of 17.3 measured on the final code, met and decided as written; phase 1's allowance for B-P12 dropped; the native image's factor of two read as twice a budget's value for an image built with profile-guided optimisation (17.3, 17.4, Q-P49; E-P47, E-P48, E-P50). A-P3 verified; [P] now marks only the consumers' policy defaults. Status, section 20 and 21 phase 5 updated. Appendix A: E-P42 to E-P50. |
| 0.11 | 2026-12-04 | Section 23, a proposal at the owner's request *Scala EE Property – Unified Property Metamodel*, not yet decided: an analysis of the seven existing and proposed metamodels (E-P53, E-P54); the engine's logical properties as the canonical descriptors and one new value type, the canonical path `PropertyPath[E, V]`, resolved on Reflection's metadata and cached per path; selectors as lambdas whose parameter has the entity's type, turned into paths by a macro and never called; one capture protocol for consumer DSLs, which gives `policy[User] { u => … }` and `query[User] { u => … }` without an entity instance; the integration of the Property Policy, the existing Hibernate DSL, the JSON mapper, the ORM and validation; performance, risks, limits, phase 6. Grounded in two spikes (E-P51 on four targets and two Scala versions, E-P52 on the real engine and Reflection's plugin). No rule of sections 4 to 17 changed; the core is untouched. New: ADR-P13 (*Proposed*), 18.10, R-P12 to R-P16, A-P10 to A-P13, Q-P50 to Q-P54, proposed budgets B-P14 and B-P15 (23.8), phase 6 in sections 20 and 21; pointers in 1, 3.1, 3.3, 12.1, 13.7 and 14.5. Appendix A: E-P51 to E-P54. |
| 0.12 | 2026-12-04 | The independent review of phase 5 (a nested session, Opus 5.5, in a copy of the repository) found 1 blocker, 4 major, 2 minor and 4 informational findings; each was checked here and resolved (E-P55, `docs/phase5/report.md`, section 12). Q-P49 had compared B-P12 with four plain writes and dropped phase 1's allowance; Q-P55 restores it (met, 9.52 against 9.95 ns) and records the native image's measurement as information, not budget evidence (17.3, A-P3, 21 phase 5). The API check missed changes to the internal members that the inline `Property.batch` compiles into its callers; a fourth rule keeps them checked (3.4, 22.4, Q-P48). The release is compared on the Scala version it is built with only, 3.9.0 (3.4). The CI workflow pins Reflection by its full commit id and upgrades the Windows runner's LLVM as Reflection's workflow does. The user guide and the README corrected. No rule of sections 4 to 16 changed; the core's code is unchanged but for a comment. New: Q-P55. Appendix A: E-P55. |
| 0.13 | 2026-12-05 | Section 23 reviewed independently (Claude Fable, effort max, a nested session, on the owner's delegation E-P56): 8 major, 10 minor and 4 informational findings, no blocker; the mechanism held. Each finding was checked here and resolved (`docs/phase6/report.md`, section 2). The owner decided the two that the delegation did not cover: paths live in `scala-ee-property-path`, which needs Reflection's api only, since validation's ADR-V08 forbids its core the Property Framework (Q-P56), and paths and their resolution get a Scala Native row (Q-P57) (E-P57). A spike showed the path artifact without the core: the selector classifies by the engine's table, so `V` is the type the resolver reaches and members of holders, `Option` and collections are rejected (E-P58); the inventory was recounted (715 declarations, 614 with a rule class) and the search framework added (E-P59). Further: `Captured` carries a scope for nested entry points; `PathCapture.path` checks the exact type, so operators on plain types serve the application's JPA entities; both expansion orders; the expansion targets are public API, `PathStep` closed until 2.0, `PathStep.Property` renamed `Member`; per-type policy rules, inheritance and recursion (23.5); the cache's bound; the budgets name the root's shape; the hoisting sentence dropped; [V] markers ahead of their evidence corrected. Q-P50 to Q-P53 and ADR-P13 decided as recommended under the delegation; Q-P54 open. New: Q-P56, Q-P57, R-P17 to R-P19. Appendix A: E-P57 to E-P59. No rule of sections 4 to 17 changed. |
| 0.14 | 2026-12-05 | Phase 6 done under the owner's delegation (E-P56; `docs/phase6/report.md`): the path artifact, the resolution of paths and the capture protocol implemented; three pilots in `pilots/` (a policy, a JPQL adapter on plain JPA-style entities, an ORM over `Ref` wrappers), which needed no change to Property; every criterion of 23.10 met on both Scala versions and all five targets: HotSpot, a native image, Node.js with fastLinkJS and fullLinkJS, Scala Native (E-P60 to E-P64; "four" until draft 0.15, review F13). Q-P58 decides B-P14 and B-P15 as proposed (17.3, 23.8); A-P10 to A-P12 verified, A-P13 left to the owner (19.3); R-P12, R-P15 and R-P17 updated (19.1); 19.2 gains two rows. 23.3: Java bean getters named as Reflection names them, record accessors allowed for although Scala 3.10 flags them synthetic, the limit of 23.9 lifted; failures, generic helpers, wrappers (A-P11) and both expansion orders verified. 23.4: `apply` and `all` take the root's `TypeToken` as a `using` parameter, `fromSteps` takes varargs, the internal objects are `private[property]`. 23.5 and 23.6: what the pilots showed (overloads for read-only holders, precedence, operators on holders and plain types in one scope). 23.8: the JMH figures replace the crude ones. Sections 1, 17.3, 20 and 21 updated; Appendix A: E-P60 to E-P64. The core is unchanged; nothing is published. |
| 0.15 | 2026-12-05 | Phase 6 reviewed independently at the owner's request (Claude Fable, effort max, a nested session; E-P65): no blocker, 4 major, 9 minor, 7 informational findings, each resolved or documented (`docs/phase6/report.md`, section 15; the findings as a record in `docs/phase6/review-findings.md`; E-P66 to E-P68). The owner decided that the paths ship with 1.0 (Q-P60, revising Q-P53; one API baseline for the three artifacts) and that Property moves to Scala EE Reflection 1.0 with one local snapshot for validation (Q-P59). 23.3: what a selector accepts and the value type it computes (Q-P61: members as seen from the type reached, wildcards by their upper bound, types the root binds through the root; rejected with a message: singleton and refinement types, nested objects, `@unreflected` and non-public members without `PrivateAccess`, inner classes, opaque types, a record method that is no component, a `getX` beside a boolean `isX`); one expansion order for the capture protocol, a lambda parameter of the entry point's type (Q-P62). 23.4: `fromSteps` copies its steps, `PathResolutionException` chains its cause, roots built by hand are checked, what 1.0 freezes. 23.8, 17.3 and Q-P58: the figures without "a wide margin", B-P15 at three and six steps (E-P68). 23.9: eight rows for the documented limits. 23.10, sections 1, 19 (R-P12, R-P17, R-P18, A-P11, Q-P53, Q-P59 to Q-P62), 20 and 21 updated; Appendix A: E-P65 to E-P68. Verified again on Reflection 1.0, both Scala versions and all five targets (E-P67). The core is unchanged. |
| 0.16 | 2026-12-05 | Section 24, the JavaFX bridge, at the request of the JCommander architecture. The owner decided that the bridge lives in this repository as a module of its own (Q-P63, E-P69) and, the same day, accepted the recommendations of Q-P64 to Q-P66 and ADR-P14 (E-P72). Decided, not implemented: `scala-ee-property-javafx`, a JVM row on the core and `javafx-base` (`Provided`), no UI library; the adapters `asObservable`, `asFxProperty` with typed variants, `asObservableList` (a mirror of delivered changes) and `follow`; every connection owned by an `FxScope` (owner, thread check, error route); eleven rules of semantics (24.5); phase 7 with its criteria (24.7). Grounded in readings of `javafx-base` 25, `scala-jfx` and the JCommander draft (E-P70, E-P71). New: ADR-P14 (*Accepted*), Q-P63 to Q-P66 (decided), R-P20, R-P21, A-P14, A-P15, phase 7 in sections 20 and 21; pointers in the header, 1, 3.1, 3.2, 3.3, 12.9, 18.5, 22.4 and 22.5. Appendix A: E-P69 to E-P72. No rule of sections 4 to 17 changed; the core is unchanged. |
| 0.17 | 2026-12-05 | Phase 7a, the JavaFX bridge, implemented and verified (`docs/phase7/report.md`; E-P73 to E-P76). Three findings went to the owner. The package name `javafx` shadows JavaFX's root package after a wildcard import of the core's package; the owner kept the name, against the recommendation, and the trap is documented (Q-P67, E-P73). JavaFX's list change builder throws or names wrong indices for some sequences of steps in one change, also without a permutation, so A-P14 fails; the bridge computes each list change itself and fires it, one per delivery (Q-P68, E-P74; rule 4 and its table rewritten). Rule 2 promised that a model listener's correction reaches the control; with `bindBidirectional` it reaches the bridge's property only, as between two JavaFX properties, and the rule says so (Q-P69, E-P75); the guide's examples then showed the same for rule 9's reset after a refused write, and rule 9 says so too (E-P76, section 5). The signatures of 24.3 fixed, with read-only typed variants and the `Option` and typed `follow` variants; `checkThread` also guards writes from JavaFX (24.4); 22.4 names the `Context` references the inline `Property.batch` puts into the bridge. A-P15 holds. No rule of sections 4 to 17 changed |
| 0.18 | 2026-12-05 | Release preparation for 1.0 (`docs/release.md`): Reflection 1.0.0 instead of its snapshot (Q-P59, `build.sbt`, `project/plugins.sbt`, CI at the release commit `12364f9`); `version.sbt` at `1.0.0-SNAPSHOT`; POM metadata, the MIT licence (`LICENSE`, the owner's choice of 2026-12-05 for every member of the family), sbt-pgp, `localStaging`, the aliases `publishAllLocal` and `publishAllSigned`, `scripts/publish-central.ps1`. The family is published to Maven Central together once every member is at 1.0 |
| 0.19 | 2026-12-05 | Q-P66 revised by the owner: the JavaFX bridge ships with 1.0 (`publishedProjects`, `apiCheck` against the release, the POM's `javafx-base` without classifier; `docs/release.md`, `CHANGELOG.md`) |
| 0.20 | 2026-12-08 | The requests of the family's other members recorded with their state (19.5). Scala EE Servlet's XR-S3 met by documentation: a suspension under JSPI is an asynchronous boundary inside a call and must not lie inside a batch, a delivery or a derived value (16.3, the guide's section 8). The Property Policy's XR-PP4: its place in this repository (23.5) and two notes (23.4, 23.5). XR-O2 (the ORM), XR-UI1 and XR-UI5 (Scala EE UI) recorded, not built. The core is unchanged |
| 0.21 | 2026-12-08 | Collections that load on access (7.9), the ORM's XR-O2, decided by the owner as recommended (Q-P70): `unload(loader)`, `fill(elements)`, `isLoaded` and `load()` on list, set and map properties; every read and write loads first; `fill` is an ordinary write into the empty collection, silent while nobody observes it, so that a refresh can unload an observed collection; `Property.inPropagation` for a loader that must refuse inside a batch, a delivery or a derived value (16.3). 4.2, 4.3, 14.1, 14.5, 16.3 and 19.5 (XR-O2 met, XR-S3's guard) follow. Eight conformance scenarios on all platforms; `apiCheck` against the core before the change finds additions only (E-P77) |
| 0.22 | 2026-12-08 | Q-P54 decided by the owner (E-P78): the ORM adopts canonical paths now, in its own repository; validation 1.0 stays as it is and adopts `PropertyPath` in 1.1, as an addition without a break. 19.4, 23.7 and the next step updated; nothing else changed. |
| 0.23 | 2026-12-08 | XR-O5 decided by the owner for 1.1 (E-P79): a synchronous hook on collection mutations, for the ORM's `@Owner` fields of bidirectional associations, recorded in 19.5 with the ORM's five requirements (its 14.1, draft 0.18) and the points Property's design settles, and as phase 8, 1.1, in section 20; 1.0 unchanged |
| 0.24 | 2026-12-08 | XR-O5 designed for 1.1 (7.10, E-P80): the containment hook, its registration, when it runs (after the version moved, before any listener; the ORM's "before the listeners are queued" met in its purpose), what each operation reports, occurrences, loading, the write check of 5.4, the hook's own writes, failures and cost; the three points of the request the stack audit found inconsistent (maps, `retain`, a set's replacements) settled, and B-P2 named as the budget the hook touches; modelled before it is built. 4.2, 4.3, 5.5, 14.1, 19.5 and 20 follow; Q-P71 asks the owner to confirm the shape. 1.0 unchanged |
| 0.25 | 2026-12-08 | XR-O5 built for 1.1 (E-P81): `Containment[-A]` and `containment(hook)` in the core as 7.10 describes them, with the conformance scenarios `containment-*`, `ContainmentSuite` and a hooked property in `CollectionPropertySuite`; verified on HotSpot, on Node.js, in a native image and on Scala Native, `apiCheck` against 1.0.0 additions only. An A/B against v1.0.0 on the reference machine's performance cores: an effective unobserved `set` pays 0.65 ns for the hook field (3.77 to 4.42 ns, B-P2 still met), the other budgets the hook touches and every allocation are unchanged; 7.10 records it. Q-P71 decided as recommended under the owner's delegation of 2026-12-08; roadmap row 8 built. The rules of 7.10 are those modelled in E-P80 |
| 0.26 | 2026-12-08 | XR-O2's cost measured (E-P82; the Anjunar stack plan's A-P2, approved by the owner on 2026-12-08): 17.3 gains a paragraph, B-P6, B-P7, B-P8 and B-P11 unchanged by `ensureLoaded()` in an A/B of the tree before XR-O2 against v1.0.0 on the performance cores (B/A 0.999, allocation identical); 19.5's XR-O2 row points to it. No rule and no budget changed |
