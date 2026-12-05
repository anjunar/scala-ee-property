# Phase 1 report: the scalar core

Phase 1 of `docs/ARCHITECTURE.md` section 20: the scalar core on the JVM, in a GraalVM native image and on Scala.js,
with a Scala Native link check. Date: 2026-12-03. Machine and tools: the owner's Windows 11 machine, Oracle GraalVM
25.3.4.1 (JDK 25.0.4.1), sbt 2.1.2, Scala 3.9.0 (and 3.10.1 as the Next axis), Scala.js 1.23.0 on Node.js 26.4.0,
Scala Native 0.5.13 with LLVM 23.1.6, JMH 1.37 through sbt-jmh 0.4.8, MUnit 1.2.0 with ScalaCheck.

Section references (5.3, 8.7, ...) are to the architecture document; ids (ADR-Pn, Q-Pn, A-Pn, B-Pn, E-Pn) as there.

## 1. Summary

Phase 1 is implemented in the working tree. The scalar core implements the phase-1 part of the public API of
section 4 and the propagation engine of sections 5 and 8, using only the Scala standard library. The results below
describe the initial implementation. Section 11 records the follow-up fixes and verification.

Every acceptance criterion of section 21 for phase 1 is met (section 3):

* 55 conformance scenarios cover the rules of sections 6 and 8 to 11 for scalars and every case that 21 lists. Their
  logs are identical to the reviewed golden files on HotSpot, on Node.js after `fastLinkJS` and `fullLinkJS`, in a
  native image built with `--exact-reachability-metadata` and no metadata file, and on Scala Native; only the pinned
  [U] scenario of `NaN` in containers differs, as E-P2 predicted (E-P15).
* 27 unit, property-based (1,000 random graphs and operation sequences against an oracle for G1, G2 and glitches),
  negative-compile and leak tests pass on the JVM, 21 on Node.js; cold computed values, unobserved bound properties,
  closed listeners and former partners become unreachable (E-P17).
* The forbidden-API scan finds nothing in the core, and its self-test proves that it finds what it should (E-P16).
* JMH with the allocation profiler (E-P18): B-P1 to B-P5, B-P9, B-P10 and B-P13 are met, and the core allocates nothing.
  **B-P12 is missed** for a bidirectionally bound pair that nobody observes: 9.8 ns against 5.1 ns for two unobserved
  `set`s, because a bound write needs the context and the implicit batch of 5.5 and 5.7. Proposal: "≤ twice a plain
  `set` plus the conversion, plus 5 ns" (section 7). With listeners the bound write is within the budget.
* A-P1, A-P2, A-P8 and A-P9 are verified, A-P6 for the scalar core (section 8).

The owner confirmed **Q-P36**, **Q-P37** and **Q-P38** on 2026-12-03 (E-P21, E-P22). Section 9 records how the
decisions apply to the implementation. The **B-P12 proposal** remains for phase 5. In the plain harness, native image timings range from
1.5 to 3.0 times HotSpot's and exceed the factor of two for B-P9, B-P12 and B-P13. The absolute times for B-P9 and
B-P13 stay within twice their budgets (section 7). On Scala 3.10.1 all active checks pass. The two closed-hierarchy
assertions use the LTS suite because of the Scala 3.10.1 `compileErrors` crash described in section 10.
Section 11 records the independent review and the checks on the reviewed snapshot.

## 2. Initial implementation

| Part | Where | What |
|---|---|---|
| Core (`scala-ee-property`) | `core/src/main/scala/com/anjunar/scalaee/property/` | `Observable`, `Subscription` (with `empty`, `onClose`), `Subscriptions`, `Equality` (`natural`, `reference`, `never`), `ReadOnlyProperty`, `Property` (with `batch`), `Tracking`, `computed`, `computedWith`, `map`, `bind`/`unbind`/`isBound`, `bindBidirectional` (both forms), the four exceptions of 4.1 |
| Propagation engine | `core/.../property/internal/` | `Node` (listener records with per-record baselines, dependents, dependencies, versions, flags of 5.1 and 5.3, marking, delivery), `ScalarNode` (source and bound mode, unidirectional and bidirectional bindings), `DerivedNode` (validation, evaluation, failures as results, cut-off), `Tracker` (5.4), `Context` and `NodeQueue` (5.2, 5.6, 8.6, 8.7) |
| Build | `build.sbt`, `project/` | sbt 2.1.2, `projectMatrix` rows JVM, Scala.js and Scala Native for the core and the tests (3.4, Q-P14); `SCALA_EE_SCALA_VERSION` selects the Scala version (3.9.0 by default, 3.10.1 as Next); tasks `forbiddenApiCheck`, `conformanceCheck`, `nativeLinkCheck` on the root project |
| Conformance suite (L2) | `tests/src/main/scala/.../conformance/`, golden logs in `tests/golden/` | 55 scenarios, one program linked for every platform (22.2) |
| Unit, property-based, negative-compile and leak tests (L1, L3, L6) | `tests/src/test/` | `CoreSuite` (white-box), `PropagationPropertySuite` (ScalaCheck), `NegativeCompileSuite` and `ClosedHierarchyCompileSuite`, `LeakSuite` (JVM only) |
| Static checks (L6) | `project/ForbiddenApiScan.scala`, `project/ClassFileScan.java` | the scan of 22.4 against the JDK class-file API, with a self-test |
| Benchmarks (L5) | `benchmarks/` | JMH for B-P1 to B-P5, B-P9, B-P10, B-P12, B-P13 with baselines, and the diamond-heavy scenario of 17.4; `benchmarks/summarize-jmh.mjs` turns the JSON result into a table |

The core has 1,305 lines in 10 files and depends on the Scala standard library only. It uses no `lazy val`, no
reflection, no `synchronized`, no volatile field, no atomic and no weak reference (22.4, E-P16). The public API is
the subset of section 4 that phase 1 covers; collection properties (phase 2) and the resolution engine (phase 3) do
not exist yet.

## 3. Acceptance criteria (section 21, phase 1)

| # | Criterion | Status | Evidence |
|---|---|---|---|
| 1 | Every rule of sections 6, 8, 9, 10 and 11 for scalars has at least one conformance scenario, and its log is identical on HotSpot, in a native image built with `--exact-reachability-metadata` and no metadata file, and on Node.js after `fastLinkJS` and `fullLinkJS` | **met** (also on Scala Native, and on Scala 3.10.1) | 4.2, 4.3; E-P15, E-P20 |
| 2 | The scenarios include at least the listed cases | **met**: every case has a scenario | 4.1 |
| 3 | A cold computed value and an unobserved bound property are unreachable after the program drops them (JVM leak test) | **met**, together with a chain that became cold, a closed listener and a former bidirectional partner | 5; E-P17 |
| 4 | The budgets of phase 1 measured with JMH and the allocation profiler; each met, or reported with a proposal | **met**: every phase-1 budget measured, 0 B per operation where a budget asks for it; all met except B-P12 for a pair nobody observes, reported with a proposal | 7; E-P18 |
| 5 | The forbidden-API scan of 22.4 passes; Scala.js and Scala Native link the conformance program | **met** | 6; E-P16, E-P15 |

## 4. Conformance suite

One program, `com.anjunar.scalaee.property.conformance.Main`, runs every scenario and prints one section per scenario:
`=== <name>`, then numbered lines (`#3 p ("", "Ann") get="Ann"`). Values are printed by a formatter of the suite, so
that number formatting and class names, which differ by platform, never reach the log (22.2). A line containing `FAIL`
is an expectation the scenario checks itself (G1 at every event of a watched listener, G2 at chosen points, expected
values and exceptions, an empty propagation context after every scenario); the golden comparison treats it as a
difference. `conformanceCheck` runs the program on HotSpot, on Node.js after `fastLinkJS` and after `fullLinkJS`, and
as a native image built with `--exact-reachability-metadata` and no metadata file (`--no-fallback` is passed as well,
which GraalVM 25 ignores with a warning), and compares every
scenario's section with `tests/golden/<scenario>.log`. `nativeLinkCheck` links the same program with Scala Native's
`nativeLink`, runs it and compares its log too. Scenarios whose behaviour is platform-dependent by design (the [U] rows
of 6.2) print `[per-platform]` first and have one golden file per platform.

### 4.1 Coverage of the scenarios that 21 names

| 21, phase 1, item 2 | Scenarios |
|---|---|
| Equality: the rows of 6.2; the [U] rows pinned per platform | `equality-natural-rows`, `equality-writes` (also `null`, 6.5), `equality-reference-and-never`, `equality-custom-throwing`, `equality-nan-in-containers` (per platform) |
| Suppression; coalescing A→B→A | `write-suppression`, `coalescing-a-b-a` |
| The diamond of 8.4; cut-off | `diamond`, `cut-off` |
| Queued reentrancy of 8.5 with G1 to G3 | `reentrant-dependent-reset`, `reentrant-self-normalisation` |
| The flag idiom inside a batch; `skipPending()` replacing it, also for a later listener during a delivery | `flag-idiom-fails-in-batch`, `skip-pending-replaces-flag`, `skip-pending-during-delivery` |
| Both limits; set-aside scalar and derived values delivering their kept changes later; a batch over 100,000 observed properties; a graph handed between threads | `limit-per-observable-scalar`, `limit-per-observable-derived`, `limit-per-drain`, `no-limit-for-a-large-batch` (100,001 properties), `no-limit-for-a-graph-handed-between-threads` |
| Failures: collected with later ones suppressed; the same throwable once; a cached failure not again; a fatal error resetting the context; `boundary.break` out of a batch body with a failing listener | `failures-collected`, `failures-same-throwable-once`, `failures-cached-not-collected-again`, `failures-fatal-resets-the-context`, `failures-break-out-of-a-batch` |
| Closing during a delivery; registering during a pending batch; a change listener on a stale derived value in a batch (`(4, 6)`); cold, hot, cold while queued; a derived value failing and recovering; an invalidation listener on an invalid derived value | `close-during-delivery`, `register-during-a-pending-batch-and-delivery`, `register-on-a-stale-derived-value-in-a-batch`, `cold-hot-cold-while-queued`, `derived-failure-and-recovery`, `invalidation-listener-on-an-invalid-derived-value` |
| `observe` with a failing first call and with a first call that writes | `observe` |
| `bind`; `unbind` with an undelivered change; a cold computed over a bound, written and unbound property; rebind rejection; bind cycles; a failing listener during `bind` and `bindBidirectional` | `bind-basic`, `bind-unbind-with-an-undelivered-change`, `bind-cold-computed-no-stale-value`, `bind-rejections-and-cycles`, `bind-and-bind-bidirectional-with-a-failing-listener` |
| Bidirectional: both sides in one batch; a correction through the partner; `"007"`; a failing conversion; rings; self and double binding rejected | `bidirectional-basic`, `bidirectional-batch-last-write-wins`, `bidirectional-correction-through-the-partner`, `bidirectional-conversion-007`, `bidirectional-conversion-failure`, `bidirectional-chains-and-rings`, `bidirectional-rejections` |
| Computed cycles, again on every later read; a write inside a body rejected before anything is stored; a tracked read through a closed tracker | `computed-cycle`, `computed-write-rejected`, `computed-escaped-tracker` (a stored `Tracking` and a `LazyList` forced later) |
| Nested batches; an exception in a batch body | `batch-nesting-and-result` (also a batch inside a listener, 11.4), `failures-batch-body`, `batch-return-from-the-body` |

Further scenarios: `delivery-timing` (6.4), `order-sources-first` (8.3), `computed-lazy-and-cached` (6.1, 9.4, also a
derived value with only invalidation listeners), `computed-conditional-dependencies` (5.4, A-P9, hot and cold), `map`
(9.3), `subscriptions-group` (10.1, L-P5).

### 4.2 Rules of sections 6, 8, 9, 10 and 11

| Rule | Scenarios (and tests) |
|---|---|
| 6.1 reading: source `get`, derived `get` validates or rethrows; no read notifies | `computed-lazy-and-cached`, `derived-failure-and-recovery`, `bind-cold-computed-no-stale-value` |
| 6.2 equality, its consequences, `reference`, `never`, a throwing `Equality`, the [U] rows | `equality-*` |
| 6.3 writing: bound, suppressed, effective, coalesced, `modify`, a write by an own listener | `bind-basic`, `write-suppression`, `coalescing-a-b-a`, `reentrant-self-normalisation` |
| 6.4 when listeners run; which calls start a drain | `delivery-timing`, `observe`, `bind-basic`, `bidirectional-basic` |
| 6.5 `null` | `equality-natural-rows`, `equality-writes` |
| 6.6 derived values: not writable, change by validated value, failures, invalidation per transition | `bind-basic`, `map`, `cut-off`, `derived-failure-and-recovery`, `invalidation-listener-on-an-invalid-derived-value` |
| 8.1 two kinds of listener | `coalescing-a-b-a`, `invalidation-listener-on-an-invalid-derived-value`, `computed-lazy-and-cached`, `order-sources-first` |
| 8.2 rules and G1 to G3 | every watched listener (G1 at each event, G2 where checked); `reentrant-*`; `PropagationPropertySuite` |
| 8.3 order | `order-sources-first`, `delivery-timing` |
| 8.4 no glitches | `diamond`, `reentrant-dependent-reset`; `PropagationPropertySuite` (every `get` inside a listener against an oracle) |
| 8.5 reentrant modifications | `reentrant-dependent-reset`, `reentrant-self-normalisation`, `delivery-timing`, `flag-idiom-fails-in-batch` |
| 8.6 termination | `limit-*`, `no-limit-*` |
| 8.7 exceptions | `failures-*`, `equality-custom-throwing`, `bidirectional-conversion-failure` |
| 8.8 listener set during dispatch | `close-during-delivery`, `register-during-a-pending-batch-and-delivery`, `skip-pending-during-delivery`, `register-on-a-stale-derived-value-in-a-batch` |
| 9.1 unidirectional binding | `bind-*`; `CoreSuite`, `LeakSuite` (cold bound property) |
| 9.2 bidirectional binding | `bidirectional-*`, `bind-and-bind-bidirectional-with-a-failing-listener` |
| 9.3, 9.4 computed values, `map`, laziness | `computed-lazy-and-cached`, `computed-conditional-dependencies`, `map`, `cut-off` |
| 9.5 cycles | `computed-cycle`, `bind-rejections-and-cycles`, `bidirectional-chains-and-rings`, `limit-*` |
| 9.6 tracking by context function | `NegativeCompileSuite` (untracked read outside `computed` does not compile), `computed-escaped-tracker` |
| 10.1 subscriptions | `subscriptions-group` |
| 10.2 `observe` | `observe` |
| 10.3, 8.8 registration and removal during dispatch | as 8.8 |
| 10.4 `skipPending` | `flag-idiom-fails-in-batch`, `skip-pending-replaces-flag`, `skip-pending-during-delivery`, `subscriptions-group` |
| 10.5 to 10.7 who holds whom, no weak listeners, no disposal | `LeakSuite`, `CoreSuite` (cold nodes hold no subscription) |
| 11.2 semantics, 11.4 nesting and reentrancy | `batch-nesting-and-result`, `delivery-timing`, `observe` |
| 11.3 coalescing | `coalescing-a-b-a`, `equality-reference-and-never` (`never` coalesces), `register-on-a-stale-derived-value-in-a-batch` |
| 11.5, 11.6 exceptions, not a transaction | `failures-batch-body`, `failures-break-out-of-a-batch`, `failures-fatal-resets-the-context`, `batch-return-from-the-body` |
| 11.7 threads | `no-limit-for-a-graph-handed-between-threads` (JVM, native image, Scala Native; on Node.js the hand-off runs inline) |

### 4.3 Results

`conformanceCheck` and `nativeLinkCheck` (E-P15) pass on all five targets:

| Target | Lines | Result |
|---|---:|---|
| HotSpot (JDK 25.0.4.1) | 446 | identical to the golden files |
| Node.js 26.4.0 after `fastLinkJS` | 446 | identical; raw output identical to HotSpot's |
| Node.js after `fullLinkJS` | 446 | identical; raw output identical to HotSpot's |
| Native image (GraalVM 25.3.4.1), `--exact-reachability-metadata`, no metadata file | 445 | identical to the golden files |
| Scala Native 0.5.13 (`nativeLink`, LLVM 23.1.6) | 445 | identical to the golden files |

The one scenario with per-platform golden files, `equality-nan-in-containers`, shows the [U] rows of 6.2 as E-P2
predicted: `Some(NaN) == Some(NaN)`, `List(NaN) == List(NaN)` and `Map("a" -> NaN) == Map("a" -> NaN)` are false on
HotSpot and Node.js and true in the native image and on Scala Native, so that a write of `Some(NaN)` over `Some(NaN)`
is delivered as a change on the former and suppressed on the latter (hence one line fewer); `(NaN, 1) == (NaN, 1)` is
false everywhere. Every other scenario is platform-identical (A-P6).

The golden files were written by the first run and reviewed line by line against the rules of sections 6 to 11 before
they were accepted; `equality-writes` was written again after the scenario was extended by `null` (6.5) and reviewed
again: a write of `null` over a value is a change, a second write of `null` is suppressed.

## 5. Unit, property-based, negative-compile and leak tests

| Suite | Layer (22.1) | Platforms | What |
|---|---|---|---|
| `CoreSuite` (15 tests) | L1, white-box | JVM, Node.js | versions move on effective writes only; an unobserved write starts no drain (B-P2); cold derived values and unobserved bound properties hold no subscription, a registration makes a chain hot and closing makes it cold (L-P2, 9.1); marking stops at an invalid dependent (B-P10); a cold computed value is not re-evaluated without a change (B-P9); cut-off; dependency de-duplication and dynamic dependencies; the node queue's order and stale entries; the carrier rule; `Equality`; `Subscriptions` pruning (L-P5); a closed record leaves the array at once; `skipPending`. After every test the propagation context must be empty (L-P1) |
| `PropagationPropertySuite` (1 property, 1,000 cases) | L3 (22.3) | JVM, Node.js | random graphs of 4 sources, 5 computed values (sums, scalings and conditionals over earlier nodes) and 2 bindable properties; random sequences of writes (also to bound properties, which must throw), nested batches, registrations of change listeners (some writing a later source, some normalising their own), closings, `skipPending()`, reads, `bind` and `unbind`. Oracles: G1 at every event, no event without a change, no closed listener called, every `get` inside a listener equal to the oracle recomputed from the sources (no glitch), and after every top-level operation G2 for every open listener, every derived and bound value equal to the oracle, the context empty |
| `NegativeCompileSuite` (4 tests), `ClosedHierarchyCompileSuite` (1 test, in `src/test/scala-lts`, compiled on Scala 3.9 only: section 10) | L6 | JVM, Node.js | from a package outside the core: `p()` outside `computed` does not compile and shows the `@implicitNotFound` message; `Tracking`, `ReadOnlyProperty` (the error names the missing package-private `node`) and `Property` cannot be implemented, extended or constructed (ADR-P02); a helper with `using Tracking` compiles |
| `LeakSuite` (6 tests) | L5 (17.4, 21 item 3) | JVM | with weak references in test code and `System.gc()`: a cold computed value, an unobserved bound property that is never unbound, a chain that was hot and became cold, a closed listener and a former bidirectional partner become unreachable while their sources stay reachable; the context is empty after a failure |

The first run of the property-based suite failed on a defect of the oracle (it recorded the expected value of a write
after the write, whose listeners run inside it), which shows that the glitch oracle is live; the oracle was corrected,
the core was not changed.

Results (E-P17, `testFull`, nothing replayed from sbt's cache): on the JVM 27 tests (15 + 1 + 4 + 1 + 6), on Node.js 21
(without `LeakSuite`), all passed. The property-based suite ran 1,000 cases on each platform.

## 6. Static checks

**Forbidden APIs (22.4).** `forbiddenApiCheck` reads every class file of the core's JVM row with the JDK class-file
API (`project/ClassFileScan.java`; Reflection's approach, Refl. 13.5) and checks every class, field and method
reference of the constant pool, every descriptor, `synchronized` methods, `monitorenter`/`monitorexit` and volatile
fields against the list of 22.4, 15.2 and 3.1: `java.lang.reflect`, `java.lang.ref`, `java.lang.invoke` beyond
`LambdaMetafactory`, `StringConcatFactory` and the types their bootstrap descriptors name (`MethodHandles` only as the
outer class of `MethodHandles$Lookup` in the `InnerClasses` attribute, never a member of it), `VarHandle`,
`ServiceLoader`, `Class.forName` and introspection, class loaders, locks and atomics, `sun.misc.Unsafe`, `jdk.internal`,
file, channel, network, jar and zip APIs, `java.io` except `Serializable`, `System.out`/`err`/`in`/`getenv`/
`getProperty`, `Runtime`, blocking `Thread` methods, Scala's `LazyVals` (a `lazy val`), `Selectable`, `Enumeration`,
`Console`, `scala.io`, `sys.process`, `scala.scalajs`, and the packages `com.anjunar.scalaee.reflection` and
`com.anjunar.scalaee.cdi`. Before it scans the core, it scans the conformance program, which starts threads on the JVM
(`Platform.scala`), and fails if it finds nothing there, so that a scanner that silently checks nothing is noticed.

Result (E-P16): the self-test finds the two expected violations in the conformance program (`Thread.start`,
`Thread.join`); the core's 38 class files, 892 references and 32 `invokedynamic` constants have none. The packages the
core references outside itself: `java.io` (`Serializable` only), `java.lang`, `java.lang.invoke` (lambda bootstraps),
`scala`, `scala.collection`, `scala.collection.mutable`, `scala.runtime` and its function packages.

**Link checks (22.4, Q-P14).** The conformance program, which uses every public operation of the core, links with
`fastLinkJS`, `fullLinkJS` and Scala Native's `nativeLink`, and runs on all three (section 4.3). The linked sizes, as
information for Q-P20 (E-P19): a program that uses every public operation of the phase-1 core once
(`benchmarks/plain/size/WithCore.scala`) links with `fullLinkJS` to 76,575 bytes (22,820 gzipped), the same program
without the core (`Empty.scala`) to 6,744 bytes (2,571); the core with the parts of the standard library it pulls in
therefore costs about 70 KB, 20 KB gzipped. The conformance program, with its 55 scenarios, links to 1,195,681 bytes
with `fastLinkJS` and 687,046 bytes with `fullLinkJS`; its Scala Native executable is 3.3 MB, its native image 14.7 MB.

## 7. Budgets (17.3) and benchmarks

**Method.** JMH 1.37 on HotSpot with C2 (`-XX:-UseJVMCICompiler`; Oracle GraalVM's default JIT is the Graal
compiler, C2 is what most deployments run), the allocation profiler `-prof gc`, 2 forks of 5 warm-up and 5 measured
iterations of 1 s each; the table shows medians (E-P18, which also has means and errors). Values are `String`s or
`Integer`s from the integer cache, so that the caller allocates no box (17.5): every byte the profiler reports would be
the core's. Baselines as 17.4 asks: a plain field read and write, a write with a direct listener call. Another
session's native-image builds ran on the same machine during the runs and slowed unprotected forks down by up to ten
times after a few seconds; the forks were therefore given high priority and the performance cores (a watcher script
outside the repository, which changes neither the JVM nor its options). Earlier runs without it are discarded.

| Budget (17.3) | Benchmark | Median | Baseline (median) | Allocated | Status |
|---|---|---:|---|---:|---|
| B-P1: within 1 ns of a field read; 0 B; no context access | `Scalar.bp1GetSource` | 0.53 ns | field read 0.31 ns | 0 B | **met** (+0.22 ns) |
| B-P2: ≤ 5 ns; 0 B; no context access | `bp2SetUnobservedEffective`, `bp2SetUnobservedSuppressed` | 3.69 ns, 0.67 ns | field write 0.83 ns | 0 B | **met** |
| B-P3: ≤ 40 ns plus the listener; 0 B | `bp3SetWithOneListener` | 17.49 ns | write and direct listener call 1.35 ns | 0 B | **met** (+16.1 ns) |
| B-P4: ≤ 60 ns per write plus listeners; 0 B | `bp4BatchOf1000ObservedWrites`, per write, delivery included | 14.83 ns | 1,000 writes and direct calls, per write 1.40 ns | 0 B | **met** (+13.4 ns) |
| B-P5: ≤ 50 ns plus the body; 0 B for tracking | `bp5HotReevaluation`: a write, marking, the drain, the re-evaluation and the listener | 26.07 ns | the same write to a property with one listener 15.14 ns; the body alone 1.10 ns | 0 B | **met**: the re-evaluation adds about 9.8 ns, the whole operation is within the budget too |
| (information) | `bp5ColdReevaluation`: an unobserved write and a cold `get` that re-evaluates | 14.98 ns | | 0 B | |
| B-P9: O(paths to the sources), no body run, 0 B | `bp9ColdGetUnchanged` (two dependencies); a chain of 10 | 3.57 ns; 30.62 ns | source `get` 0.64 ns | 0 B | **met**: about 3 ns per node walked |
| B-P10: a dependent already invalid stops the walk | `bp10ChainAlreadyInvalid`, chain length k = 10, 100, 1,000 | 5.38, 5.37, 5.42 ns | | 0 B | **met**: independent of k |
| B-P10: O(1) per valid hot dependent | `bp10FanOutOfValidDependents`, k = 10, 100, 1,000 valid dependents, each marked, delivered to an invalidation listener and read again | 164, 1,718, 18,350 ns: 16.4, 17.2, 18.3 ns per dependent | | 0 B | **met**: the cost per dependent grows by 12 % over a hundredfold k (cache effects of the larger graph) |
| B-P12: ≤ twice a plain `set` plus the conversion | `bp12BidirectionalWrite`, neither side observed | 9.81 ns | two unobserved `set`s 5.07 ns (one: 3.69 ns) | 0 B | **missed** by 4.7 ns against the measured pair (2.4 ns against twice B-P2's measurement); see below |
| | `bp12BidirectionalWriteWithConversion` (`_ - 1`, `_ + 1`) | 12.95 ns | | 0 B | the conversion adds about 3.1 ns |
| | `bp12BidirectionalWriteWithListeners`, a change listener on each side | 30.54 ns | one `set` with one listener 16.76 ns, twice: 33.5 ns | 0 B | **met** |
| B-P13: the source's `get` plus ≤ 5 ns | `bp13ColdBoundGet`; bound to a computed value | 1.72 ns; 4.72 ns | source `get` 0.54 ns; computed `get` 3.59 ns | 0 B | **met** (+1.2 ns, +1.1 ns) |

"No context access" for B-P1 and B-P2 follows from the code path (`ScalarNode.set` writes an unobserved property
without reaching `Context.current`) and is checked by `CoreSuite` ("an unobserved write starts no drain").

**Allocation.** Every benchmark of a budget allocates 0 B per operation in every iteration (A-P1, A-P2). The fan-out
benchmark shows 0.001 to 0.127 B per operation: about 7 KB per one-second iteration whatever the operation does, which
is the harness's, not the core's. The diamond scenario below shows 1.1 to 1.4 B per write in eight of its ten
iterations, the same 7 KB per iteration, and about 150 B per write in the last iteration of each fork, which contains
the benchmark's `@TearDown` and its `println` (the per-iteration values are in E-P18's JSON); the mean of 31.8 B per
write is therefore no allocation of the core. A JFR allocation recording of that benchmark found core allocations only
in its setup (the dependency arrays of the first evaluations).

**B-P12 and a proposal.** A plain unobserved `set` never reaches the propagation context (B-P2). A bidirectionally bound
property is not unobserved: its binding makes every write reach the context and open the implicit batch of 5.5 and 5.7,
so that both partners are written before anything drains. The partner's write then reuses the writer's context and
batch (`ScalarNode.setFromBinding`); before that change the same write took 14.1 ns. What remains above two unobserved
`set`s, about 4.7 ns, is the thread-local lookup of the context, the implicit batch's entry and exit with its check for
an empty drain, and the binding's guard against its own echo. When the properties are observed, so that a plain `set`
reaches the context too, the bound write is within the budget (30.5 ns against 33.5 ns). Avoiding the context for an
unobserved pair would need a second write path whose failures of a conversion are not collected (8.7), for 4 ns.
Proposal for the owner's confirmation of the budgets (phase 5; B-P12 is [P]): **"≤ twice a plain `set` plus the
conversion, plus 5 ns for the context access of the implicit batch"**, which the write meets (9.81 ns against 10.07 ns).
The alternative, measuring against two observed writes, hides the constant in a larger baseline.

**The diamond-heavy scenario of 17.4 (A-P8).** `DiamondGraph`: 100 sources and 100 layers of 100 computed values
(10,000), each reading two values of the layer above in a ring; a change listener on every value of the last layer
keeps the graph hot; one operation writes one source. A write re-evaluates 4,906 values on average (printed by the
benchmark; the write's cone has 5,149 values, cut-off stops the rest) and takes 174 µs median: about 35.5 ns per
re-evaluated value, marking, queueing, validation, body and the 100 deliveries included; each value is evaluated at
most once per write (8.4), and the core allocates nothing (see above).

**Not covered in phase 1.** Of 17.4: the AOT-cache configuration, the `scalajs-ui` properties as a baseline, and the
scenario benchmarks of the form, the list and the 60 Hz loop, which need collections (phase 2) or are phase 5's; the
budgets B-P6, B-P7 and B-P11 are phase 2's. B-P8 (registering and closing with l listeners present, O(l)) applies to
scalars too but was not in phase 1's list: the record array is copied on registration and on closing, which is O(l) by
construction, and not measured. A chain of depth 10 is measured cold (B-P9); with and without cut-off it
is covered by the conformance scenario `cut-off`, not by a benchmark.

**Native image and Node.js (information, E-P19).** JMH does not reach a native image or Scala.js, so a plain harness
(`benchmarks/plain/PlainHarness.scala`) runs the same operations everywhere: no fork, no blackhole, every row through
one shared loop and lambda call, the median of nine rounds. Its numbers are comparable across platforms, not with
JMH's (on HotSpot, with the Graal JIT that Oracle GraalVM uses by default, its B-P12 row is 15.1 ns against JMH's 9.8).

| Operation (ns per operation, median) | HotSpot | Native image | Ratio | Node.js (`fullLinkJS`) |
|---|---:|---:|---:|---:|
| field read (baseline) | 0.39 | 1.10 | | 2.20 |
| B-P1 `get` on a source | 0.74 | 1.35 | 1.8 | 2.03 |
| field write (baseline) | 0.92 | 1.29 | | 0.21 |
| B-P2 unobserved `set`, effective / suppressed | 3.52 / 0.55 | 5.38 / 1.10 | 1.5 / 2.0 | 6.56 / 3.58 |
| B-P3 `set` with one listener | 18.35 | 29.41 | 1.6 | 29.65 |
| B-P4 per write in a batch of 1,000 | 13.48 | 21.49 | 1.6 | 29.59 |
| B-P5 a write re-evaluating a hot computed value | 29.38 | 59.68 | 2.0 | 141.67 |
| B-P9 `get` on an unchanged cold computed value | 4.23 | 12.62 | 3.0 | 17.18 |
| B-P12 a bidirectionally bound write | 15.05 | 39.43 | 2.6 | 66.19 |
| B-P13 `get` on a cold bound property | 3.11 | 7.29 | 2.3 | 7.40 |

17.3 allows a native image up to twice HotSpot's time. Measured in the same harness, the native image (default `-O2`,
no profile-guided optimisation) takes 1.5 to 3.0 times as long; B-P9, B-P12 and B-P13 exceed the factor of two. In
absolute terms the native image is still within twice every budget except B-P12 (twice "twice a plain `set`" is
about 21 ns there): B-P1 within 0.25 ns of its field read, B-P2 5.4 ns, B-P3 29 ns, B-P4 21 ns, B-P5 60 ns for the whole
operation, B-P13 the source's `get` plus 5.9 ns. Proposal: keep the factor of two as written for the absolute budgets,
which the native image meets, and measure a native image with PGO in phase 5 before the owner confirms them. Node.js
is reported, not budgeted (17.3); its B-P5 and B-P12 rows vary between rounds by a factor of two (min 80 and 35 ns).
The thread-local that 5.2 lets a platform seam replace on Scala.js shows no outstanding cost (B-P3 29.7 ns, as in the
native image), so phase 1 adds no seam.

## 8. Assumptions of 19.3

| Id | Assumption | Result | Evidence |
|---|---|---|---|
| A-P1 | The full write path of 5.5 and 5.6 allocates nothing of the core's own for an observed scalar write | **verified**: 0 B per operation in every iteration of B-P3 and B-P4, also of B-P5 and of B-P12 with listeners | E-P18 |
| A-P2 | Re-evaluating a hot derived value with unchanged dependencies allocates nothing for tracking | **verified**: 0 B for `bp5HotReevaluation`. The tracker is one object per derived value, created with it; it allocates only when an evaluation's reads differ from the previous dependency list (the rest of the old list is set aside) | E-P18 |
| A-P3 | The budgets of 17.3 are reachable with the design of section 5 (phases 1 and 2) | **for phase 1, yes with one exception**: every measured budget is met except B-P12 for a pair that nobody observes, 4.7 ns above twice a plain `set`, for which section 7 proposes a constant | E-P18 |
| A-P6 | The conformance logs are identical on every platform apart from the pinned [U] cases (phases 1 and 2) | **verified for the scalar core**: 55 scenarios, identical on HotSpot, Node.js (`fastLinkJS`, `fullLinkJS`), a native image and Scala Native; the only difference is the pinned [U] scenario. Phase 2 repeats it for collections | E-P15 |
| A-P8 | Version stamps and the marking rule meet B-P5, B-P9 and B-P10 on the scenario benchmarks | **verified** on the diamond-heavy graph of 10,000 values, the only scenario of 17.4 that needs no collections: about 35.5 ns per re-evaluated value, each at most once per write, cut-off effective, nothing allocated; B-P5, B-P9 and B-P10 met | E-P18 |
| A-P9 | Conditional dependencies are tracked exactly on every platform | **verified**: `computed-conditional-dependencies`, hot and cold: a write to a source the body skipped neither notifies nor re-evaluates; after the branch switches, the newly read source is a dependency and the one no longer read is dropped; identical on all five targets. `CoreSuite` checks the dependency list after each evaluation | E-P15, E-P17 |

The former [A] markers of 5.4 and 17.2 and the rows of 19.3 now point to these results.

## 9. Interpretations and questions for the owner

This table records the implementation's readings of draft 0.5. The owner confirmed Q-P36 and Q-P37 on 2026-12-03
(E-P21). Draft 0.6 also records Q-P38 (E-P22), the decision that `unbind()` advances the version when it clears a
failed bound result. An `unbind()` with a valid result preserves the version and pending delivery.

| # | Where | What the text says | What the implementation does | Status |
|---|---|---|---|---|
| 1 | 5.6 pseudo-code, 8.6 | The draft incremented `n.repeats` on each repeat attempt and tested `n.repeats == 100`. The prose set the node aside for the rest of the drain. | Each poll of a node that has reached 100 deliveries sets it aside again. The drain counts actual repeat deliveries. `CoreSuite` covers a set-aside node queued again during the same drain. | **Q-P36 [D]** (E-P21) |
| 2 | 8.7 "Batch bodies", 11.5 | The draft gave conflicting rules for preserving a `boundary.Break` when a listener failure became the carrier. | `boundary { batch { q.set(1); break(6) } }` with a failing listener throws `Boom(9) suppressed=[Break]` (`failures-break-out-of-a-batch`). | **Q-P37 [D]** (E-P21) |
| 3 | 8.7 cached failures | "A result that a derived value cached in an earlier drain is not collected again" | Each failure is stamped with the drain it belongs to: the running drain, or, outside a drain (a `get` in a batch body), the next one. A delivery collects the node's failure only if it belongs to the running drain. A failure produced by a read inside a batch is therefore reported by the batch's drain once, and never again | interpretation |
| 4 | 8.2, 5.1 invalidation baselines | "the version or the invalidation count it last saw" | One counter, `invalidations`, for every node: a source's effective write increments it with the version; a derived node's valid-to-invalid transition increments it | equivalent |
| 5 | 6.4 | `unbind` is among the calls that start a drain | `unbind` starts none: validating the bound value queues nothing (a cold target has no records; a hot one was queued when it was marked), and outside a batch the queues are empty (L-P1), so the drain would be empty | equivalent |
| 6 | 5.4 | A write inside a body is rejected if it reaches the context | `bind` and `bindBidirectional` inside a body are rejected the same way, since they are effective mutations of an observed property | extension of 5.4 |
| 7 | 5.7, 9.2 rings | Propagation stops at the binding already writing; it terminates also when conversions do not round-trip | As written; the value propagated is the value written (5.7's pseudo-code), so the final values of a ring whose conversions do not round-trip depend on the order of the bindings (`bidirectional-chains-and-rings` pins them) | as specified |
| 8 | 10.1, L-P5 | Members closed on their own are dropped when the group next grows | They are dropped when the array is full and a member is added, before it grows | as specified |
| 9 | 5.9 messages | `toString` names the stored value and never evaluates | A cold bound property prints the value it stored at its last validation, which may be older than its source (`Binding Property(2) to Property(2)` in `bind-rejections-and-cycles`) | as specified |
| 10 | 5.4 | Reads of the same dependency twice in one body | Recorded once (the second read finds it in the list); the dependency list is the order of first reads | detail |
| 11 | 8.7, 15.3 | A stack overflow is fatal on the JVM and an ordinary exception on Scala.js | The scenario `failures-fatal-resets-the-context` throws a constructed `StackOverflowError` and `OutOfMemoryError`, which are fatal on every platform; a real stack overflow, whose classification differs by platform, is not exercised | test scope |

## 10. Scala Next (3.10.1)

The whole phase runs on Scala 3.10.1 as well (E-P20, with `SCALA_EE_SCALA_VERSION=3.10.1` and its own sbt cache):
26 tests on the JVM and 20 on Node.js pass, the forbidden-API scan finds nothing in the core (and its two expected
violations in the self-test), and the conformance program's logs are identical to the same golden files on HotSpot,
Node.js after `fastLinkJS` and `fullLinkJS`, in a native image and on Scala Native. Two findings:

* **A compiler crash in 3.10.1.** `compileErrors` (MUnit's name for `scala.compiletime.testing.typeCheckErrors`) on
  a snippet that implements `ReadOnlyProperty` outside the core, which misses the package-private abstract member
  `node`, crashes the compiler: a `StringIndexOutOfBoundsException` in `RefChecks.addMissingMethodsActionPatch`,
  which builds the "add missing methods" code action with an offset of the enclosing file on the snippet's text.
  Scala 3.9.0 returns the error as a value. `spikes/scala-next-typecheckerrors/ReproCore.scala` reproduces it with
  scala-cli against the core's sources, in braces and in indentation syntax; a stand-alone trait with a package-private
  member in one file did not reproduce it, so the reproduction depends on the core. No compiler flag turns the code
  actions off. That one test therefore moved to `ClosedHierarchyCompileSuite` in `tests/src/test/scala-lts`, which
  the build compiles on 3.9.x only; its assertion became stronger (the error must name `node`). The check of ADR-P02
  for `ReadOnlyProperty` still runs on the LTS, and a normal compilation of such a class fails on 3.10.1 with the expected error and
  no crash (`spikes/scala-next-typecheckerrors/Outside.scala`, E-P20): the crash is in the code action under
  `typeCheckErrors`, not in the check. The crash should be reported to the Scala
  compiler with the reproduction; that is outside this repository and was not done.
* **Warning E235.** 3.10 warns "Catching Throwable can lead to unexpected behavior" at every `case t: Throwable`:
  21 places in the core, a few in the tests. Each is deliberate: 8.7 collects every throwable and rethrows the fatal
  ones at once, after the context is reset. The warnings are left visible; silencing them (`@nowarn` or `-Wconf` for
  3.10 only) is a choice for the build when 3.10 becomes the LTS.

## 11. Review

The independent adversarial review ran on 2026-12-03 in the Claude Code session `Scala EE Property Phase 1 review`
with Claude Fable at effort `max`. The session received the original brief, architecture and implementation.
The reviewer traced the public API, G1 to G3, reentrant writes, dependency tracking and failure recovery, then
re-read the changes made during the review. The reviewer did not execute the suite.

| Review finding | Resolution |
|---|---|
| F1: the source snapshot changed during the review and the original evidence describes an earlier implementation. | E-P15 to E-P20 remain the initial measurements. The final verification uses a fixed working-tree snapshot of the build, core, tests, goldens and benchmarks. |
| F2: initial or reordered dependency reads and closing shared chains could take quadratic time. | The tracker indexes dependencies when their order first differs and retains the unchanged-order fast path. It finishes index updates before recursive validation. Cooling checks each ambiguous branch once per teardown and caches both live and orphaned paths when multiple nodes share dependents. The 10,000-node and 10,000-input probes are in E-P24. |
| F3: several rules had only unit tests or no conformance coverage. | Added conformance scenarios for custom computed equality, last-observer cooling, a failed `skipPending` validation, observation and binding cleanup, and pending deliveries and listener baselines after fatal errors and limits. |
| F4: formatting an application value for a limit diagnostic could mask failures and leave the context unable to drain. | The queues and failure state are detached before formatting. Non-fatal formatting failures produce a fallback description and are collected. The new scenario exercises both limits and a fatal description failure. |
| F5: `Observable` was implementable outside the core. | The package-private node moved to `Observable`. The LTS negative compile suite covers both `Observable` and `ReadOnlyProperty`. A direct compile confirms the restriction on Scala 3.10.1 (E-P24). |

The review also corrected the `BoundPropertyException` documentation. It identified public members in the internal
package and ignored scala-cli output under the source tree as informational findings.

Additional findings reproduced during verification:

| Finding | Resolution |
|---|---|
| §5.3, L-P2: a cycle of hot derived values retained its subscriptions after its last listener closed. | The remaining dependents keep a node hot only while a user listener is reachable. `CoreSuite` checks both release after the last close and recovery with a surviving listener. |
| §5.8, Q-P38: a dependent retained a cached bound failure after `unbind()` restored the last good value. | An `unbind()` that clears a failure advances the version and marks dependents. `unbind-recovers-from-a-bound-failure` checks hot and cold dependents and delivery from the listener's baseline. |
| §10.2, L-P3: a listener failure during the drain that `observe` started left its registration behind. | `observe` closes the registration before propagating the drain's failure. `CoreSuite` checks that a later write cannot call the listener. |
| §8.7, §9.1: recovery on unbind could mask the original failure if unbinding after a failed bind also triggered a listener failure. | `bind` keeps the original failure as the first candidate for the exception carrier and includes the cleanup failure. `CoreSuite` checks the original and suppressed failures and the released binding. |
| §5.5, §8.6, §8.7: pending deliveries could be stranded behind an invalid intermediate node after a fatal abort. A fatal validation could also lose the current delivery's record. | Advancing the recovery epoch lets a later write revisit invalid branches and queue retained deliveries. A fatal interruption keeps the current node's record and the baselines of listeners already called. Three `CoreSuite` tests cover these cases. |

`CoreSuite` also covers a set-aside node queued again during the same drain (Q-P36). The conformance checker rejects
missing, duplicate and empty scenario output. A local check exercised all three failure paths using the JVM
conformance log as input.

| Scala version | JVM tests | Scala.js tests | Golden log comparisons | Forbidden-API scan |
|---|---:|---:|---|---|
| 3.9.0 | 36 passed | 30 passed | 64 scenarios on each of five targets | 0 violations in the core |
| 3.10.1 | 34 passed | 28 passed | 64 scenarios on each of five targets | 0 violations in the core |

The five targets were HotSpot, Node.js after `fastLinkJS` and `fullLinkJS`, GraalVM native image and Scala Native.
These runs were on Windows. All 32 JMH rows ran on the same frozen inputs (E-P24). The hot computed re-evaluation
took 41.06 ns with 0.000 B/op to profiler precision. The already-invalid chains took 13.22 to 14.72 ns per write
across lengths 10, 100 and 1,000. The effective unobserved write took 8.79 ns (B-P2 budget 5 ns), and the unobserved
bidirectional write took 22.27 ns against 11.87 ns for the paired plain writes (B-P12). Both budgets remain for the
owner's phase 5 decision. Repeat the longer paired run then to check the B-P12 proposal under comparable conditions.

The frozen rerun used one fork and three measurements per row. E-P18 preserves the longer initial run. E-P23 preserves
the interim B-P5 spot checks, including a noisy unpaired run. The two 1,000-node B-P10 cases had initially failed
during cold setup. After the tracker split, both targeted checks and both rows of the complete rerun passed with the
default JVM stack.

## 12. How to reproduce

All commands from the repository root, in Git Bash (sbt's thin client works only from PowerShell; from Git Bash use
`sbt --server -batch`). A private `SBT_LOCAL_CACHE` keeps sbt 2 from replaying cached results of other builds.

```bash
export SBT_LOCAL_CACHE=$PWD/target/sbt-local-cache
export LLVM_BIN="C:/Program Files/LLVM/bin"           # Scala Native
sbt --server -batch "scalaEePropertyTests/testFull; scalaEePropertyTestsJS/testFull"   # L1, L3, L6, leak tests (sbt 2: test is incremental)
sbt --server -batch "conformanceCheck"                # JVM, Node.js fastLinkJS and fullLinkJS, native image
sbt --server -batch "nativeLinkCheck"                 # Scala Native
sbt --server -batch "forbiddenApiCheck"               # 22.4, with the scanner's self-test
SCALA_EE_SCALA_VERSION=3.10.1 sbt --server -batch "..."   # the Next axis, with its own SBT_LOCAL_CACHE
MSYS_NO_PATHCONV=1 sbt --server -batch "benchmarks/Jmh/run -prof gc -rf json -rff <abs>/jmh-c2.json -jvmArgsAppend -XX:-UseJVMCICompiler"
node benchmarks/summarize-jmh.mjs <abs>/jmh-c2.json "title"
```

`SCALA_EE_UPDATE_GOLDEN=1` makes `conformanceCheck` and `nativeLinkCheck` write missing golden files instead of
failing; the files were then reviewed line by line against the rules (section 4.3). `SCALA_EE_SKIP_NATIVE_IMAGE=1`
skips the native image. Reports go to `target/phase1/`; the copies kept as evidence are in `docs/evidence/` (E-P15 to
E-P19).

## 13. Files

The changes are in the working tree. This list describes the original phase 1 implementation. Follow-up files are
listed below.

| Area | Files |
|---|---|
| Build | `build.sbt`, `project/build.properties`, `project/plugins.sbt`, `project/Checks.scala`, `project/Conformance.scala`, `project/ForbiddenApiScan.scala`, `project/ClassFileScan.java` |
| Core | `core/src/main/scala/com/anjunar/scalaee/property/`: `Equality.scala`, `Exceptions.scala`, `Observable.scala`, `Property.scala`, `ReadOnlyProperty.scala`, `Tracking.scala`; `internal/`: `Context.scala`, `DerivedNode.scala`, `Node.scala`, `ScalarNode.scala` |
| Conformance program | `tests/src/main/scala/com/anjunar/scalaee/property/conformance/`: `Support.scala`, `EqualityScenarios.scala`, `DeliveryScenarios.scala`, `ListenerScenarios.scala`, `FailureScenarios.scala`, `ComputedScenarios.scala`, `BindingScenarios.scala`; `Platform.scala` in `tests/src/main/scalajvm`, `scalajs` and `scalanative` |
| Golden logs | `tests/golden/*.log`: 55 scenarios, 58 files (one scenario with four per-platform files) |
| Tests | `tests/src/test/scala/com/anjunar/scalaee/property/CoreSuite.scala`, `PropagationPropertySuite.scala`; `tests/src/test/scala/example/NegativeCompileSuite.scala`; `tests/src/test/scala-lts/example/ClosedHierarchyCompileSuite.scala`; `tests/src/test/scalajvm/com/anjunar/scalaee/property/LeakSuite.scala` |
| Benchmarks | `benchmarks/src/main/scala/com/anjunar/scalaee/property/bench/ScalarBenchmarks.scala`, `ScenarioBenchmarks.scala`; `benchmarks/summarize-jmh.mjs`; `benchmarks/plain/PlainHarness.scala`; `benchmarks/plain/size/Empty.scala`, `WithCore.scala` |
| Spike | `spikes/scala-next-typecheckerrors/ReproCore.scala`, `Outside.scala` |
| Report and evidence | `docs/phase1/report.md`; `docs/evidence/E-P15-conformance.txt`, `E-P16-forbidden-api-scan.txt`, `E-P17-tests-jvm.txt`, `E-P17-tests-js.txt`, `E-P18-jmh-c2.txt`, `E-P18-jmh-c2.json`, `E-P19-plain-harness.txt`, `E-P19-size-probe.txt`, `E-P20-scala-next.txt` |

Changed: `docs/ARCHITECTURE.md` (draft 0.5: status, section 1's next step, the [A] markers of 5.4 and 17.2, a note
after the table of 17.3, the markers of Q-P36 after 5.6's pseudo-code and of Q-P37 in 8.7, Q-P36 and Q-P37 in 19.4,
results in 19.3, the phase 1 row of section 20, Appendix A rows E-P15 to E-P20, Appendix C row 0.5);
`docs/evidence/README.md` (rows E-P15 to E-P20); `README.md` (status, layout, commands).

Follow-up files:

| Area | Files |
|---|---|
| Core | `Observable.scala`, `ReadOnlyProperty.scala`, `Tracking.scala`, `Exceptions.scala`, `internal/Context.scala`, `internal/Node.scala`, `internal/ScalarNode.scala` |
| Checks and tests | `project/Conformance.scala`, `CoreSuite.scala`, `ClosedHierarchyCompileSuite.scala`, `BindingScenarios.scala`, `ComputedScenarios.scala`, `FailureScenarios.scala`, `ListenerScenarios.scala`, `LimitDiagnosticsScenarios.scala`, `Support.scala`, and nine new `tests/golden/*.log` files |
| Evidence and reports | `spikes/unbind-recovery/`, `spikes/dependency-scalability/`, E-P21 to E-P24, `docs/evidence/README.md`, `docs/phase1/report.md`, `docs/ARCHITECTURE.md`, `CLAUDE.md`, `README.md` |
