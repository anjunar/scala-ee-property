# Phase 2 report: collection properties

Phase 2 of `docs/ARCHITECTURE.md` section 20: the list, set and map properties on the JVM, in a GraalVM native image
and on Scala.js, with a Scala Native link check. Date: 2026-12-04. Machine and tools as in phase 1: the owner's
Windows 11 machine, Oracle GraalVM 25.3.4.1 (JDK 25.0.4.1), sbt 2.1.2, Scala 3.9.0 (and 3.10.1 as the Next axis),
Scala.js 1.23.0 on Node.js 26.4.0, Scala Native 0.5.13 with LLVM 23.1.6, JMH 1.37 through sbt-jmh, MUnit 1.2.0 with
ScalaCheck.

The phase ran under the owner's delegation of 2026-12-03 (E-P25): every decision that the architecture document
reserves to the owner was taken as recommended and is named here (section 10), so that the owner can revisit it.
Section references (5.3, 8.7, ...) are to the architecture document; ids (ADR-Pn, Q-Pn, A-Pn, B-Pn, E-Pn) as there.

## 1. Summary

Phase 2 is implemented in the working tree, independently reviewed, and every finding of the review is resolved
(section 12). The core still depends on the Scala standard library only.

Every acceptance criterion of section 21 for phase 2 is met (section 3):

* 26 conformance scenarios for collections, 90 in all, cover every operation's steps (7.3 to 7.6), `setAll`, baselines,
  iterators and adapters, collections as dependencies, and the rules of sections 8 to 11 for collections. Their logs
  are identical to the reviewed golden files on HotSpot, on Node.js after `fastLinkJS` and `fullLinkJS`, in a native
  image built with `--exact-reachability-metadata` and no metadata file, and on Scala Native (E-P26).
* Two property-based suites run on the JVM and on Node.js: 1,000 random operation sequences on an `Int` list, set and
  map with random batches, listeners registered, closed and skipped at random points (also inside callbacks, during a
  delivery) and reentrant writes; and 500 sequences over equal but distinct instances, with a natural and a reference
  list, a set and a map with reference value equality. A mirror updated only from delivered changes satisfies the
  invariant of 7.3 (and its analogues for sets and maps) at every delivery and equals the collection when each drain
  ends; `netRemoved` and `netInserted` are the multiset differences; no derived value glitches; no log entry is retained
  (E-P28).
* A mutation check plants five realistic defects in the engine; the tests catch every one (E-P29).
* The forbidden-API scan finds nothing in the core (E-P27).
* JMH with the allocation profiler measures B-P6, B-P7, B-P8 and B-P11 (E-P31, section 8): each meets its complexity
  bound. A list pair `add`/`removeAt(last)` with a listener takes 54 ns and 272 B, `list(i) = x` 30 ns, a set pair
  58 ns, a map replacement 29 ns; `setAll` and registration are linear. The plain harness repeats the operations on
  the JVM, on Node.js and in a native image (E-P32).

Two questions were decided under the delegation: **Q-P39** (a set is backed by a `LinkedHashMap` from element to stored
instance) and **Q-P40** (index-based traversals of `asSeq` read the live list; a structural change during them is
[U]). On Scala 3.10.1 all checks pass (section 11, E-P30).

## 2. Implementation

| Part | Where | What |
|---|---|---|
| Public API | `ListProperty.scala`, `SetProperty.scala`, `MapProperty.scala`, `Changes.scala` | The read-only traits (implementable only by the core, ADR-P02) and the final writable classes of 4.3; `ListChange` with `ListStep` (`Inserted`, `Removed`, `Replaced`, `Moved`, `Permuted`), `netRemoved` and `netInserted`; `SetChange`; `MapChange` with `MapStep`; the tracked read `p()` (7.8); fail-fast iterators, snapshots and live read-only adapters (`asSeq`, `asSet`, `asMap`) |
| Engine | `internal/CollectionNode.scala` | The node of every collection, a source (5.1): the modification count for fail-fast iteration (7.2); the log of effective operations, kept only while the node has change listeners (5.9); the operation path of 5.5; the delivery of 5.6 that folds each listener's change from its own baseline to the delivery's end position, shares one fold between consecutive listeners with the same baseline, and trims the log afterwards |
| List | `internal/ListNode.scala` | An `ArrayBuffer`; every operation of 7.3 builds its steps before it stores; `setAll` by common prefix and suffix (7.4); a stable merge sort reported as one `Permuted` |
| Set and map | `internal/SetMapNodes.scala` | A `LinkedHashMap` from element to stored instance (Q-P39) and a `LinkedHashMap` of entries; operations build their plans (the log entries themselves) before anything is stored; folds per element and per key into the net changes of 7.5 and 7.6 |

Three rules shape every operation; they are stated in 5.5:

1. **Decide first.** All user code an operation runs (the list's equality, an element's `==` and `##`, the map's value
   equality, a predicate, an ordering) runs before anything is stored. An operation that changes nothing returns
   without reaching the context, so it is neither rejected inside a computed body nor delivered. If the user code
   changes the collection, the operation throws `ConcurrentModificationException` and stores nothing.
2. **Build, then store.** The log entries are built, and room for them is reserved, before the store: nothing
   allocates between a store and its entry, so an `OutOfMemoryError` cannot leave a stored change without its entry.
3. **One `try`.** The store, the log, the version, marking and queueing run inside the operation's `try`, as a scalar
   write's store and marking do; every throwable reaches the failure handling of 8.7, and a fatal one resets the
   context. What an operation stored before a failure is a change and is delivered; nothing is undone (8.7, 11.6).

**Allocation.** A single operation allocates its step or entry and its copy of the elements (B-P6, B-P11). A delivery
folds into exact-size arrays wrapped as immutable sequences; a set or map delivery of one operation takes a fast path
without a hash table; `netRemoved` and `netInserted` are computed on first use and kept, by hash for `natural` and
`reference` equality (7.3).

## 3. Acceptance criteria (section 21, phase 2)

| # | Criterion | Result | Evidence |
|---|---|---|---|
| 1 | Every operation of 4.3 produces the steps of 7.3 to 7.6, checked against a table of expected steps, including `Moved` per its definition and `netRemoved` / `netInserted` | **met**: `list-steps`, `list-batch-example` (7.3's example), `list-set-all` (every row of 7.4), `list-net-removed-and-inserted`, `list-sort-and-move`, `list-remove-if`, `set-operations`, `map-operations`; the golden files are the reviewed tables. `CoreSuite` checks the net differences for large changes and every equality | E-P26, E-P28 |
| 2 | Property-based: random operations (all, with sort, move and `setAll`) in random batches, listeners registered and closed at random points, reentrant writes; the mirror invariant at every delivery and equality at each drain's end; on the JVM and Node.js | **met**: `CollectionPropertySuite` (1,000 sequences) and `CollectionItemPropertySuite` (500), both on the JVM and Node.js | E-P28 |
| 3 | Set and map baselines per listener within one batch; an equal other instance is no change on every platform; a map value replaced by an equal instance is no change | **met**: `set-baselines` (also boxed numbers, which are separate boxes on HotSpot and one value on Scala.js), `map-baselines-and-value-equality`; identical on all five targets | E-P26 |
| 4 | Iterators fail fast; adapters are live and have no mutation methods; bulk operations with the collection's own adapter are defined | **met**: `collection-iterators-and-adapters`, `collection-adapters-by-index` (and Q-P40 for index-based traversals), `list-set-all` with `items.asSeq` | E-P26 |
| 5 | The budgets of phase 2 measured | **met**: B-P6, B-P7, B-P8 and B-P11 (section 8) | E-P31, E-P32 |

## 4. Conformance suite

The conformance program of phase 1 (22.2) gained 26 collection scenarios; every list, set and map watch keeps a mirror
updated only from delivered changes and checks, at each event, that the change applies to the mirror and that the
mirror afterwards equals the collection as it was when the delivery began (captured by an invalidation probe
registered before every other listener, 22.3); G2 where the scenario asks.

| Rule | Scenarios |
|---|---|
| Steps of every operation (7.3 to 7.6), `setAll` (7.4) | `list-steps`, `list-batch-example`, `list-set-all`, `list-net-removed-and-inserted`, `list-element-equality`, `list-sort-and-move`, `list-remove-if`, `list-invalid-arguments`, `set-operations`, `map-operations` |
| Baselines, equal instances (7.5, 7.6, 21.3) | `set-baselines`, `map-baselines-and-value-equality` |
| Iterators and adapters (7.1, 7.2, 7.7) | `collection-iterators-and-adapters`, `collection-adapters-by-index` |
| User code that changes the collection (5.5, 7.2) | `collection-user-code-changes-the-collection` |
| Collections as dependencies (7.8), order (8.3) | `collection-computed`, `collection-order-sources-first` |
| Reentrant writes (8.5), `skipPending` (10.4), listener set during a delivery (8.8) | `collection-reentrant`, `collection-skip-pending`, `collection-listener-set-during-delivery` |
| Failures (8.7): listener failures, a failing fold, fatal errors in a listener, a batch body and a derived listener | `collection-failures`, `collection-fold-failure`, `collection-fatal-error` |
| Limits (8.6): per collection and per drain | `collection-limit`, `collection-limit-per-drain` |
| A write inside a computed body (5.4) | `collection-write-in-computed` |

**Results (E-P26).** All 90 scenarios (26 of them for collections, one with per-platform golden files from phase 1)
are identical to the golden files on HotSpot, on Node.js after `fastLinkJS` and `fullLinkJS`, in a native image built
with `--exact-reachability-metadata` and no metadata file, and on Scala Native: 885 lines on the JVM and Node.js, whose
raw output is identical, and 884 in the native image and on Scala Native, which print the per-platform scenario of
6.2 with one line less. No line contains `FAIL`.

The golden files of the collection scenarios were written by the program's first run and then reviewed line by line
against sections 7 to 11 (the step tables, the net rules, the order of 8.3, the limits and the failure rules).

## 5. Unit, property-based, negative-compile, leak and fatal-error tests

On Scala 3.9.0, 49 tests in 8 suites pass on the JVM and 38 tests in 6 suites on Node.js (E-P28); the JVM-only suites
are `LeakSuite` and `FatalSuite`. MUnit counts a property-based suite's property as one test; the sequences it runs are
in the table.

| Suite | Platforms | What it adds in phase 2 |
|---|---|---|
| `CollectionPropertySuite` | JVM, Node.js | 1,000 random sequences on an `Int` list, set and map (all operations, batches to depth two, listeners registered, closed and skipped at top level, in batches and inside callbacks, reentrant writes from list to set to map). Oracles at every event: the change applies to the mirror, is not empty, and is net for sets and maps; the mirror equals the collection when the delivery began; `netRemoved` / `netInserted` equal the multiset differences; no closed listener is called; a derived value read inside a listener equals its oracle (no glitch, 8.4); no map step replaces a value by an equal one. After every top-level operation: G2, the derived value's G1 and G2, an empty context, no retained log entry |
| `CollectionItemPropertySuite` | JVM, Node.js | 500 random sequences over `Item`s equal by id (two instances per id): a natural list, a reference list, a set, a map with reference value equality. The list and map mirrors are compared instance by instance with the collection when the delivery began; the net differences by the list's equality (by identity for the reference list) |
| `CoreSuite` | JVM, Node.js | White-box: logging only while change listeners exist; an unobserved collection write starts no drain; a shared fold; a set-aside collection keeps its log; operations that change nothing do not count as modifications; `netRemoved` / `netInserted` for large changes, `NaN` and reference equality |
| `LeakSuite` | JVM | An element removed from observed collections is unreachable once delivered (the log is trimmed, 5.9) |
| `FatalSuite` | JVM | A real `StackOverflowError` while a scalar, list, set or map write marks a chain of 50,000 hot derived values, on a thread with a 256 KiB stack: the context is empty afterwards and a later write is delivered (review finding F1) |

## 6. Mutation check

`spikes/collection-mutations/Run-Mutations.ps1` applies one defect at a time to the core, runs
`CollectionPropertySuite`, `CollectionItemPropertySuite` and `CoreSuite`, and restores the file (E-P29). Every mutation
is caught, and every file was restored:

| Mutation | Caught by |
|---|---|
| M1 a delivered listener's baseline moves to the log end instead of the delivery's end position (G1) | `CollectionPropertySuite` (mirror invariant), `CoreSuite` (set-aside log) |
| M2 the set fold reports an element removed and added again as added | both property suites |
| M3 `sortInPlace` logs the inverse permutation | both property suites |
| M4 the map fold drops the old value of a key removed and put again | both property suites |
| M5 the hashed net difference keeps a cancelled element at the head of its chain | `CoreSuite`, `CollectionPropertySuite` |

## 7. Static checks

* **Forbidden APIs (22.4), E-P27.** The scan reads 87 class files of the core (2,819 references, 68 `invokedynamic`
  constants) and finds no violation; the packages it references outside the core are `java.lang`, `java.util`,
  `java.lang.invoke` (lambdas and string concatenation only), `java.io` (`Serializable` only) and the Scala library.
  Its self-test finds the two thread operations of the conformance program, so the scanner checks something.
* **Link checks.** The conformance program, with every collection scenario, links with `fastLinkJS`, `fullLinkJS` and
  Scala Native's `nativeLink` and runs identically there (E-P26); nothing JVM-only reached shared code.
* **Negative compile checks.** `NegativeCompileSuite` and `ClosedHierarchyCompileSuite` (phase 1) still pass: an
  untracked read outside `computed` and an implementation of a read-only trait outside the core do not compile, now
  also for the collection traits.

## 8. Budgets (17.3) and benchmarks

JMH 1.37 on HotSpot C2 (`-XX:-UseJVMCICompiler`), two forks of five one-second iterations after five of warm-up, with
the allocation profiler; the forks ran with high priority on the performance cores, as in phase 1 (E-P31). Every
mutation has one change listener; times are medians, allocation per operation. The budgets of phase 2 are complexity
bounds, so each benchmark runs at two or three sizes.

| Budget | Benchmark | Sizes | Time | Allocated | Verdict |
|---|---|---|---|---|---|
| B-P6 list mutation: one step and the copy of the elements; O(k), O(n) only where the operation is | `add` then `removeAt(last)` (a pair) | n = 10, 1,000, 100,000 | 54.4, 53.7, 53.8 ns | 272 B | **met**: constant in n |
| | `list(i) = x` | same | 30.3, 30.1, 29.9 ns | 176 B | **met** |
| | `addAll` of 3, then `removeRange` of them | same | 68.7, 69.3, 69.7 ns | 240 B | **met**: O(k) |
| | `insert` and `removeAt` in the middle | same | 81.5, 286, 4,922 ns | 272 B | **met**: O(n) time from the array copy, constant allocation |
| | baseline: `ArrayBuffer` add and remove with two direct calls | same | 4.1 ns | 0 B | information |
| B-P7 `setAll` of n: O(n) time and allocation | middle third replaced | n = 100, 10,000 | 258 ns, 28.4 µs | 568 B, 14.0 KB | **met**: linear |
| | the same elements again (no change) | same | 70.6 ns, 9.39 µs | 0 B | **met**: linear, nothing allocated |
| | reversed, with `netRemoved` and `netInserted` read by the listener | same | 5.81 µs, 722 µs | 30.5 KB, 3.22 MB | **met**: linear (×124 for ×100); the hashed net difference dominates (boxed keys and chains) |
| B-P8 register and close with l listeners present: O(l) | on a list | l = 0, 10, 100, 1,000 | 8.0, 25.3, 86.9, 810 ns | 64, 160, 880, 8,080 B | **met**: linear, copy-on-write |
| | on a scalar (phase 1's, for comparison) | same | 8.0, 23.8, 86.1, 764 ns | same | identical |
| B-P11 set or map mutation: O(1) amortised plus one entry; the fold O(entries) | set `add` then `remove` (a pair) | n = 10, 10,000 | 57.9, 59.6 ns | 216 B | **met**: constant in n |
| | map `put` replacing a value | same | 29.2, 31.4 ns | 128 B | **met** |
| | map `put` then `remove` (a pair) | same | 63.5, 65.7 ns | 280 B | **met** |
| | a batch of 100 adds and 100 removes, one fold | same | 6.44, 6.86 µs (32 to 34 ns per operation) | 29.8 KB | **met**: the fold is linear in its 200 entries |
| | baseline: `LinkedHashSet` add and remove with two direct calls | same | 20.0, 22.3 ns | 40 B | information |
| scenario of 17.4 | a list of 10,000 rows, 1,000 random mutations in batches, a mirror listener | | 612 µs | 75.8 KB | information |

Compared with the first run before the review fixes (E-P31's predecessor in this phase), the pair `add`/`removeAt(last)`
went from about 70 ns to 54 ns and a set pair from about 122 ns to 58 ns: entries are now the plans themselves, and a
delivery of one operation folds without a hash table (section 2). The plain harness gives the same picture on the JVM,
on Node.js and in a native image (E-P32, below).

**Plain harness (E-P32, information).** The same operations, one change listener each, the median of nine rounds
(no forking, no blackhole, so the JVM column is less exact than JMH):

| Operation | JVM (HotSpot) | native image | Node.js (`fullLinkJS`) |
|---|---|---|---|
| B-P6 list `add` + `removeAt(last)`, 1,000 elements (pair) | 96 ns | 180 ns | 386 ns |
| B-P7 `setAll` of 100, middle third replaced | 465 ns | 729 ns | 1,644 ns |
| B-P8 register and close with 10 listeners present | 30 ns | 49 ns | 205 ns |
| B-P11 set `add` + `remove`, 1,000 elements (pair) | 117 ns | 181 ns | 387 ns |
| B-P11 map `put` replacing a value, 1,000 entries | 77 ns | 123 ns | 295 ns |

The native image takes 1.5 to 1.9 times the harness's JVM time for these rows, within the factor of two that 17.3
allows; Node.js is reported, not budgeted. The scalar rows of phase 1 were measured again in the same runs and are in
E-P32 too.

## 9. Assumptions of 19.3

| Id | Assumption | Phase 2 result |
|---|---|---|
| A-P3 | The budgets of 17.3 are reachable with the design of section 5 | For the collection budgets B-P6, B-P7, B-P8 and B-P11: **verified** on HotSpot (E-P31). The scalar budgets B-P2 and B-P12 stay open as in phase 1, for the paired measurement of phase 5 |
| A-P6 | The conformance logs are identical on the JVM, a native image and Scala.js (and Scala Native), apart from the pinned [U] cases | For collections: **verified**, 90 scenarios on five targets on 3.9.0 and on 3.10.1 (E-P26, E-P30) |
| A-P5 | Prefix/suffix `setAll` suffices for JSON merges and server snapshots | Unchanged: phase 4's JSON pilot decides. Phase 2 shows the cost of a worst case (a reversal) is linear (B-P7) |

## 10. Interpretations and decisions

| # | Where | What the text says | What the implementation does | Status |
|---|---|---|---|---|
| 1 | 5.1, 7.2, 7.5 | A set is a `LinkedHashSet` | A `LinkedHashMap` from each element to its stored instance, so that `remove(e2)` with `e2 == e1` and the change report the instance that was in the set, as a list does; order, equality and the net rule are unchanged | **Q-P39 [D]** under the delegation (E-P25) |
| 2 | 7.2, 21 phase 2 item 4 | "Iterators and the adapters throw `ConcurrentModificationException`" | Iterators and the traversals that use them fail fast; Scala's `IndexedSeq` implements some traversals of `asSeq` by index, which read the live list; a structural change during them is [U]. 7.2 now says so | **Q-P40 [D]** under the delegation (E-P25) |
| 3 | 7.5, 7.6 `setAll` | "Makes the set (map) equal to the argument" | First the elements (keys) not in the argument are removed, in iteration order; then the absent ones are added (the entries put) in the argument's order; elements present in both keep their instance and position | interpretation, documented in the API |
| 4 | 7.6, 8.7 | A map change compares values by the value equality | A value equality that throws while a fold compares a key's first and last value counts as "not equal": the step is `Replaced` and the failure is collected | interpretation |
| 5 | 8.7, 11.6 | Nothing is undone | An operation that stored part of its plan before a failure (a fatal error in the middle of a bulk operation) commits and delivers what it stored | as specified |
| 6 | 7.2 | The modification count | Counts effective element changes, `update` included, so an iterator also fails after `list(i) = e` with an unequal `e` | interpretation |
| 7 | 5.5, 7.2 | User code must not change the collection | Checked: the operation throws `ConcurrentModificationException` and stores nothing; what the user code itself did stays (review F3) | extension, now in 5.5 and 7.2 |
| 8 | 7.3 | `netRemoved` and `netInserted` | Computed on first use and kept; by hash for `natural` (every `NaN` alike) and `reference`, linearly for other equalities; under `Equality.never` nothing cancels | detail, now in 7.3 |
| 9 | 7.6 | Content per key | A step reports the key as first seen since the baseline; key instances are not part of a map change (review F10) | now in 7.6 |
| 10 | 7.8 | `lines()` makes a derived value depend on the collection | `computed { lines() }` returns the property itself and never changes; a body must derive a value (review F11) | now in 7.8 |

## 11. Scala Next (3.10.1)

The whole phase was repeated with `SCALA_EE_SCALA_VERSION=3.10.1` and its own sbt cache (E-P30): 47 tests in 7 suites
on the JVM and 36 in 5 on Node.js pass (the LTS-only `ClosedHierarchyCompileSuite` is left out, E-P20); the
conformance program prints all 90 scenarios identically to the golden files on the JVM, on Node.js (both linker
modes), in a native image and on Scala Native; the forbidden-API scan finds nothing. 3.10.1 warns about catching
`Throwable` (E235), 37 times in the JVM test build: the engine catches every throwable on purpose (8.7), so the
warning is expected and changes nothing.

## 12. Review

The independent adversarial review ran on 2026-12-04 in the nested Claude Code session `Scala EE Property Phase 2
review` (Claude Opus at effort xhigh, as the owner's rule for reviews that are not delicate asks, E-P25). It received
the brief, the architecture document and the implementation, not this session's conclusions, reproduced its findings
with programs against a copy of the core, and ran a stress test of its own (4,000 trials with listeners that register,
close and skip others inside their callbacks). Its report is kept as `docs/phase2/review-findings.md`.

| Finding | Severity | Resolution |
|---|---|---|
| F1: a failure in `commit` (marking, queueing) left the context's batch depth raised, so no later write on the thread was ever delivered; reproduced with a real `StackOverflowError` on the JVM and a `RangeError` on Node.js | major | The commit runs inside the operation's `try`, once; a commit that fails inside the failure handling adds its failure (a fatal one wins). `FatalSuite` reproduces the review's trigger for every kind of write; `collection-fatal-error` covers fatal errors in a listener, a batch body and a derived listener |
| F2: a fold that threw advanced the listener's baseline without calling it, so the change was lost for that listener | minor | A failed fold is collected and moves nothing: the record keeps its baseline and the node `hasRecord`; the next change delivers the whole change (5.6). `collection-fold-failure` |
| F3: user code (`==`/`##`, an equality) that changed the collection during `update`, `indexOf`, `put` or the set and map planning went undetected and produced wrong steps | minor | Every operation checks the modification count after each piece of user code and throws `ConcurrentModificationException` before it stores anything (5.5, 7.2). `collection-user-code-changes-the-collection` |
| F4: index-based traversals of `asSeq` do not fail fast | minor | Q-P40: 7.2 narrowed; `collection-adapters-by-index` pins both behaviours |
| F5: `netRemoved` / `netInserted` were quadratic and recomputed on every call | minor | Hashed for `natural` and `reference`, computed once (7.3); `CoreSuite` and mutation M5 |
| F6: test coverage gaps (no in-callback listener changes, `Int`-only elements, no fatal, fold-failure or drain-limit tests for collections, adapters only through `foreach`) | minor | In-callback `Listen`, `Close` and `Skip` in `CollectionPropertySuite`; `CollectionItemPropertySuite`; the scenarios of F1 to F4 and `collection-limit-per-drain` |
| F7: listeners with the same baseline share a fold only when adjacent | info | 5.9 says "consecutive"; a cost, not a correctness question |
| F8: a fatal error between a store and its log append would lose the step | info | Entries are built and log room reserved before the store (5.5 rule 2) |
| F9: 5.5 and 5.6 said "listeners" where change listeners are meant | info | Reworded |
| F10: `MapStep.Added` reports the first key instance | info | 7.6: key instances are not part of a map change |
| F11: `computed { list() }` never changes | info | 7.8 says so |
| F12: E-P25 and E-P31 had no row in Appendix A or the evidence index | info | Rows E-P25 to E-P32 added |

## 13. How to reproduce

All commands from the repository root. From PowerShell, with the sbt thin client:

```powershell
$env:SBT_LOCAL_CACHE="$PWD/target/sbt-local-cache"; $env:LLVM_BIN='C:/Program Files/LLVM/bin'
sbt --client "scalaEePropertyTests/testFull; scalaEePropertyTestsJS/testFull"
sbt --client "forbiddenApiCheck; conformanceCheck; nativeLinkCheck"
./spikes/collection-mutations/Run-Mutations.ps1
sbt --client "benchmarks/Jmh/run -prof gc -rf json -rff <abs>/jmh.json -jvmArgsAppend -XX:-UseJVMCICompiler"
node benchmarks/summarize-jmh.mjs <abs>/jmh.json "title"
```

The sbt server reads environment variables only when it starts: for `SCALA_EE_SCALA_VERSION=3.10.1`,
`SCALA_EE_UPDATE_GOLDEN=1` or `SCALA_EE_SKIP_NATIVE_IMAGE=1`, run `sbt --client shutdown` first and start it again
with the variable set (and a private `SBT_LOCAL_CACHE` for 3.10.1). The plain harness's commands are in the header of
`benchmarks/plain/PlainHarness.scala`.

## 14. Files

Nothing is committed; the owner commits (CLAUDE.md). Phase 2 added or changed:

| Area | Files |
|---|---|
| Core API | `core/src/main/scala/com/anjunar/scalaee/property/`: `ListProperty.scala`, `SetProperty.scala`, `MapProperty.scala`, `Changes.scala` |
| Engine | `core/src/main/scala/com/anjunar/scalaee/property/internal/`: `CollectionNode.scala`, `ListNode.scala`, `SetMapNodes.scala`, `Node.scala` |
| Conformance | `tests/src/main/scala/com/anjunar/scalaee/property/conformance/`: `CollectionScenarios.scala`, `CollectionSupport.scala`, `Support.scala`; the collection golden files in `tests/golden/` |
| Tests | `tests/src/test/scala/com/anjunar/scalaee/property/`: `CollectionPropertySuite.scala`, `CollectionItemPropertySuite.scala`, `CoreSuite.scala`; `tests/src/test/scalajvm/com/anjunar/scalaee/property/`: `LeakSuite.scala`, `FatalSuite.scala` |
| Benchmarks | `benchmarks/src/main/scala/com/anjunar/scalaee/property/bench/CollectionBenchmarks.scala`, `benchmarks/plain/PlainHarness.scala` |
| Spikes | `spikes/collection-mutations/Run-Mutations.ps1` |
| Documents | `docs/ARCHITECTURE.md` (draft 0.7), `docs/phase2/report.md`, `docs/phase2/review-findings.md`, `docs/evidence/E-P25` to `E-P32`, `docs/evidence/README.md` |
