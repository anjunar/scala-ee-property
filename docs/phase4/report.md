# Phase 4 report: the consumer pilots

Phase 4 of `docs/ARCHITECTURE.md` section 20: four pilots that use the core and the resolution engine the way the
family's consumers will, each reporting what it needed changed. Date: 2026-12-04. Machine and tools as in phases 1 to
3: the owner's Windows 11 machine, Oracle GraalVM 25.3.4.1 (JDK 25.0.4.1), sbt 2.1.2, Scala 3.9.0 (and 3.10.1 as the
Next axis), Scala.js 1.23.0 on Node.js 26.4.0, Scala Native 0.5 with LLVM 23.1.6, MUnit 1.2.0; Scala EE Reflection
0.1.0-SNAPSHOT as published in `~/.ivy2/local` on 2026-12-03, consumed read-only.

The phase ran under the owner's delegation of 2026-12-03 (E-P25): the one decision it needed, Q-P41, was taken as
recommended and is named here so that the owner can revisit it. Section references are to the architecture document;
ids as there.

## 1. Summary

* **Four pilots run on every target.** A JSON mapper, the guards of `scalajs-ui`'s forms, an ORM persistence context
  and a Saga Engine HUD live in `pilots/`. One conformance program prints 19 scenarios (281 lines) that are identical
  to the reviewed golden files on HotSpot, on Node.js after `fastLinkJS` and `fullLinkJS`, and in a native image built
  with `--exact-reachability-metadata` and no metadata file (E-P39). Two test suites add a randomised JSON merge (300
  graphs, JVM and Node.js) and the Saga frames' allocation (C2 and `-Xint`).
* **One rule changed: `setAll` (Q-P41).** The JSON pilot showed the prefix/suffix rule of 7.4 to be too coarse for
  merges (A-P5 refuted). A merge that changes two elements of a list of 1000 reported 818 elements, and an index-based
  renderer re-created 650 rows. `setAll` now reports a minimal diff of the middle within 64 edits, which carries 3
  elements and re-creates 2.5 rows (E-P38). The rule was modelled first (800,000 random step sequences, list invariant
  of 7.3) and then implemented in the core. The core's tests, conformance and Scala Native link check pass with two
  golden lines changed, as expected.
* **The forms pilot classifies every guard.** The four guards are two own-write filters, replaced by `skipPending()`,
  and two cycle guards. One cycle guard is simply dropped. The other is replaced by `bindBidirectional` with the
  conversion, a third kind of replacement that the phase 4 criterion did not name (10.4).
* **The ORM pilot reproduces R-P1.** A flag set around a refresh inside a batch, or around one run from a listener, makes
  the Change strategy flush three `UPDATE`s with stale optimistic checks. `skipPending()` flushes nothing (14.2).
* **The Saga pilot's frames allocate nothing while no input changes.** This holds over 1,000,000 frames on C2 and
  20,000 under `-Xint`. A caller does box an `Int` outside `Integer`'s cache, 16 bytes per frame even on C2, unless
  the path compares before it writes (17.5, E-P40).
* **What the pilots needed changed.**
  * The core: only Q-P41.
  * The resolution engine and Scala EE Reflection: nothing.
  * The JSON mapper's policy cases of 13.4 all worked on the engine's public API.
* **Tests.** 150 tests pass on Scala 3.9.0:
  * the core's 50 (JVM) and 39 (Node.js);
  * the engine's 29 and 28;
  * the pilots' 3 and 1.

  Every scan and conformance check passes, on Scala 3.10.1 as well (E-P40, E-P41).
* **Review.** An independent review found no blocker and no major error, and three minor and four informational
  findings (section 10). All are reproduced and resolved; two needed a decision, taken as recommended under the
  owner's delegation: the ORM's refresh skips only the properties it writes (Q-P46), and `setAll` treats an
  equality that is not a function of its arguments safely (Q-P47). The core's `setAll` no longer searches when no
  script within the limit can exist (E-P46).

## 2. Implementation

All pilots are in one sbt project, `scalaEePropertyPilots` (JVM and Scala.js rows, directory `pilots/`). It depends on
the resolution engine and enables Reflection's plugin for the pilots' model only (`reflectionInclude`). The pilots use
the core's public API, the engine and Reflection, nothing else. The neighbouring repositories stay read-only
(CLAUDE.md), so the forms pilot reproduces `scalajs-ui`'s guards here instead of in a branch there.

| Part | Where | What |
|---|---|---|
| Model | `pilots/src/main/scala/com/anjunar/scalaee/property/pilots/model/Model.scala` | `Customer` (nine scalars including an `Option`, a nested `Address`, lists of addresses and orders, a set of an `enum`, a list of strings, a map, a `computed` label), `Order` (lines, tags, attributes, a `computed` total), `OrderLine`, `Address`, `Role` |
| JSON | `json/Json.scala`, `json/JsonMapper.scala` | A small JSON tree and parser; a mapper on the engine: `write` serialises logical values (13.2), `merge` runs phase 1 (decode by logical type, match by `id`, check writability and binding, collect errors with paths) and then phase 2 (all writes in one `Property.batch`, only without errors) (13.3 to 13.6); `Policy(strict)` for the cases of 13.4 |
| Forms | `forms/Forms.scala` | `Control`'s errors, `ComboBox`'s value and selection, `ArrayForm`'s items and controls, `MediaCodec`'s binding: each with the guard ported literally (`Guard.Flag`) and with its replacement (`Guard.Replaced`) |
| ORM | `orm/PersistenceContext.scala` | Hydration through the engine (14.2), the three scalar strategies of 14.3 (`Invalidation`, `Change`, `Snapshot`), collection tracking from steps with net insertions and removals (14.4), statements with optimistic checks, refresh with `skipPending()` or with a flag, detach and close (14.5) |
| Saga | `saga/HudState.scala` | The HUD's declaration state as properties, the view as a `computed` value observed by a renderer, the per-frame path as one inline batch of three writes |
| Program | `pilots/.../pilots/Main.scala`, `pilots/golden/` | 19 scenarios; the root task `pilotsCheck` runs them on four targets (`project/Checks.scala`) |
| Tests | `pilots/src/test/scala/.../json/JsonMergeSuite.scala`, `pilots/src/test/scalajvm/.../saga/SagaAllocationSuite.scala` | The randomised merge (JVM, Node.js); the allocation probe (JVM, with a child JVM under `-Xint`) |
| Core | `core/.../internal/ListNode.scala` | `setAll` with the minimal diff of Q-P41 (`minimalHunks`, `ListNode.DiffLimit = 64`) |
| Spike | `spikes/setall-diff/SetAllDiff.scala` | The model of Q-P41: both rules, the list invariant, minimality, the merge-like edits, time |

## 3. Acceptance criteria (section 21, phase 4)

| # | Criterion | Result | Evidence |
|---|---|---|---|
| 1a | The JSON pilot merges a nested graph with lists into existing objects in one batch, keeps identities, listeners and bindings, and produces no event for unchanged values | **met**. `json-merge-graph`: the first listener runs after the whole graph is written (15 calls, one batch); `home`, address 12, order 100 and lines 1000 and 1001 keep their instances; a bidirectional binding still works both ways. `json-merge-unchanged`: an object's own JSON changes nothing and notifies nobody. `JsonMergeSuite` checks the same on 300 random graphs: the JSON is equal afterwards, matched objects are the same instances, and a second merge notifies no listener | E-P39, E-P40 |
| 1b | The forms pilot classifies each existing guard and replaces it with queued delivery or `skipPending()` | **met**, with a third replacement (section 5.2): two own-write filters → `skipPending()`; one cycle guard → nothing; one cycle guard over a conversion → `bindBidirectional` with the conversion. For each guard the flagged variant is printed next to the replacement, and the flagged one fails where 10.4 predicts | E-P39 |
| 1c | The ORM pilot tracks scalar and collection changes with each strategy of 14.3 and refreshes a managed entity with `skipPending()` | **met**: `orm-scalars` and `orm-collections` flush the same statements under all three strategies; the Change strategy takes collection statements from the steps, including orphan deletion and moves; `orm-refresh` refreshes at top level and inside a batch, with `skipPending()` and with a flag | E-P39 |
| 1d | The Saga pilot keeps its per-frame path allocation-free | **met**: 0 bytes over 1,000,000 unchanged frames on C2 and over 20,000 under `-Xint`, asserted by the test; the view is built 8 times in 600 frames, only in frames in which an input changed | E-P39, E-P40 |
| 1e | Each pilot runs and reports what it needed changed | **met**: section 5 | — |

## 4. The pilots

### 4.1 JSON (13)

The mapper reads only the engine's logical properties. Phase 1 decodes every value by its logical type (`String`,
`Int`, `Long`, `Boolean`, `Option`, Reflection enums, described classes) and records write actions. Phase 2 runs the
actions in one `Property.batch`, and only if phase 1 found no error.

* **Matching (13.5, 13.6).** Nested objects and list elements are matched by an `id` property. A matched object is
  merged in place. An unmatched one is constructed through Reflection's constructor dispatcher, filled, and placed by
  `set` or by one `setAll`.
* **Errors (13.3).** `json-merge-errors` collects nine errors, each with its path. Examples: `$.orders[0].lines[0].quantity:
  99999999999 is not an Int` and `$.roles[1]: Boss is not a Role`. Nothing is written and nobody is notified.
* **Policies (13.4).** `json-merge-policies` runs the recommended lenient defaults and a strict policy on the same
  input. Leniently, a read-only property, a bound property, an unknown key and `null` for a collection are ignored or
  cleared with a note. Strictly, each of them is an error and nothing is written. A bound property is never unbound.
  A missing key leaves its value.
* **Listener failures (11.5).** `json-merge-listeners` covers a listener that writes back and a listener that throws.
  Every write is made and delivered, then the merge throws: no rollback is needed.
* **Steps.** `json-merge-graph` shows the effect of Q-P41. The addresses `[11, 12]` merged into `[12, 13]` now report
  `Removed(0, [Address#11])` and `Inserted(1, [Address#13])`; before, they reported one `Replaced` of both elements.

### 4.2 Forms (2.2, 8.5, 10.4)

Each guard of `scalajs-ui` is modelled without a DOM with exactly the listener structure of the file it cites. Each
runs once with the guard ported literally and once with its replacement. The flagged variants are wrong in the cases
the architecture predicts.

| Guard | Kind | Flag, under queued delivery | Replacement |
|---|---|---|---|
| `Control.renderingErrors` | own-write filter | inside a batch or a listener, the control's own validation is taken as an external error and survives a reset | `Property.batch { errors.setAll(…); sub.skipPending() }` |
| `ComboBox.syncingValueAndSelection` | own-write filter; the echo is not idempotent with multiple selection | loading `[c, d]` leaves `[c]` selected | `skipPending()` in both directions; the display revision counter becomes a `computed` value |
| `ArrayForm.synchronizingControls` | cycle guard; the echo is idempotent | the same result as without it | no guard: equality ends the echo (6.3) |
| `MediaCodec.syncing` | cycle guard over a conversion that is not idempotent | the converted value comes back as a new `Media` instance; 9 conversions instead of 4 | `media.bindBidirectional(js, toJs, fromJs)`: the conversion runs within the write and does not echo (9.2) |

### 4.3 ORM (14)

A persistence context hydrates entities through the engine. A fresh entity has no listeners, so hydration notifies
nobody and the first flush is empty under every strategy. The context then manages the entities and flushes
statements in the order of management and of Reflection's members.

* **Scalar strategies (14.3).** `Invalidation` learns which columns were written. `Change` learns each column's first
  old value. `Snapshot` registers nothing. All three flush the same `UPDATE`s, with the optimistic check on the old
  value.
* **Collections (14.4).** The Change strategy derives its collection statements from the steps, across deliveries and
  with net cancellation. They cover orphan deletion, insertion at an index, moves, set additions and removals, and map
  puts and removals. The other two strategies derive the same statements by comparing with a snapshot.
* **Refresh.** `orm-refresh` refreshes a managed entity that a UI observes, at top level, inside a batch and from a
  listener (the last added after the review, F2), with `skipPending()` and with a flag. The flag fails inside a batch
  and from a listener, which both deliver after the flag is cleared (8.5):
  * under `Invalidation`, the tracker records three spurious written columns, which the flush's comparison then
    discards;
  * under `Change`, the tracker records the pre-refresh values as first old values, and the flush sends three
    `UPDATE`s whose `WHERE` clauses compare with values the database no longer holds.

  With `skipPending()` the tracker learns nothing in all six cases, and the UI sees the new values in every case.
  `orm-refresh-partial` (added after the review, F1) refreshes one column after local changes of another column and
  of a collection: the refresh skips and resets only the column it writes (Q-P46), so the flush still sends the other
  changes, under all three strategies, at top level and in a batch.
* **Bulk update, detach, close (14.5).** 100 writes in a batch call the UI's listener once and produce one `UPDATE`. A
  detached entity is no longer tracked. Closing the context closes the ORM's subscriptions only, not the UI's.

### 4.4 Saga Engine (2.5, 17.5)

The HUD's inputs (place, the aimed object, the conversation partner, the chosen answer, a waiting flag, quests,
inventory) are properties. The view is a `computed` value that a renderer observes. The game loop writes three inputs
per frame in one inline batch.

| Frame | C2 | `-Xint` |
|---|---|---|
| no input changed | 0 bytes over 1,000,000 frames | 0 bytes over 20,000 frames |
| no input changed, the `Int` input 1000 (outside `Integer`'s cache) | 16 bytes per frame | 16 bytes per frame |
| the same, comparing before the write | 0 bytes | 0 bytes |
| the chosen answer changes every frame (the view is rebuilt) | 320 bytes per frame | 544 bytes per frame |

The engine itself builds its `Hud` in every frame and compares it by equality: 600 builds in 600 frames. The pilot
built the view 8 times, once when it was first observed and then once in each of the 7 frames in which an input changed.
`saga-hud-life` shows that the renderer's subscription is owned like a `Life` resource: once it is closed, the view is
cold, and a read still computes the current value.

## 5. Findings fed back

### 5.1 `setAll` reports a minimal diff (Q-P41, decided under the delegation)

Phase 2 shipped the prefix/suffix rule of Q-P10, with "measure in phase 4 pilots" as its condition. The measurement
(E-P38, `spikes/setall-diff/`) compared that rule with a minimal diff. It used merge-like edits of lists of unique
elements, the case of 13.5, with 2000 cases per row. Each cell gives the mean number of elements the steps carry, then
the rows an index-based renderer such as `scalajs-ui`'s `Foreach` re-creates.

| n | edits | prefix/suffix | minimal, limit 64 |
|---|---|---|---|
| 100 | 1 | 18.0 / 9.3 | 1.5 / 1.3 |
| 100 | 4 | 133.2 / 114.2 | 5.9 / 4.9 |
| 1000 | 2 | 817.7 / 650.1 | 3.0 / 2.5 |
| 1000 | 8 | 1630.8 / 1462.6 | 11.9 / 9.9 |

**Decision:**
* Within `DiffLimit` = 64 edits, `setAll` reports a minimal diff of the middle (Myers), hunk by hunk. A hunk becomes a
  `Replaced` if both sides have the same length, otherwise a `Removed` and an `Inserted`. Beyond the limit, the middle
  stays one hunk.
* Kept elements keep their stored instances.
* There are still no moves and no compaction (Q-P10).

**Cost.** The search is bounded by (2 · 64 + 1) matching comparisons per element of the shorter middle, plus O(64²),
so B-P7 stays linear. In the spike it took 1 to 3 µs for a few edits in 100 to 1000 elements and about 10 µs when it
gives up at the limit. Phase 5 re-measures B-P7 on the core.

**Safety.**
* The equality's user code runs before anything is stored. A change of the list by that code throws
  `ConcurrentModificationException`.
* Every step is built and its log room reserved before the first store (5.5).
* The list invariant of 7.3 held on 800,000 random step sequences, including lists with duplicates. The diff was
  minimal on 20,000 cases.
* The core's property-based tests and the 90-scenario conformance check pass. Two golden lines changed:

  | `list-set-all` | Before | Now |
  |---|---|---|
  | #17 | `[a b c d]` → `[d c b a]` was one `Replaced` | a `Removed` and an `Inserted` |
  | #21 | `[a b c d]` → `[a c]` was one `Replaced` | two `Removed` |

One CoreSuite oracle had to become precise. `netRemoved` gives the removed elements "in the order they were removed".
With several hunks, that order is the order of the steps, not of the old list. The test now compares multisets and
checks that order.

Documents: 7.4 rewritten with an extended table, 5.9's diff bullet, Q-P10 (note), Q-P41 (new), R-P6, A-P5 (refuted).

### 5.2 Guards: three kinds of replacement

The criterion of 21 named two replacements: queued delivery, which makes a cycle guard unnecessary, and
`skipPending()` for an own-write filter. `MediaCodec` is a third case: a cycle guard around a conversion that is not
idempotent. Equality cannot end that echo, because `fromJs(toJs(m))` is a new instance. `skipPending()` is the wrong
tool, because it is a binding, not a component's own write. `bindBidirectional` with the two conversions is the
replacement (9.2). 10.4 now has the table of 4.2; R-P1 and A-P4 are updated.

### 5.3 The flag fails in the ORM exactly as 14.2 says

14.2 already ruled out the flag, so this needs no change. The pilot adds the evidence: three wrong `UPDATE`s, sent
inside a batch or from a listener (the second case added after the review, F2), as 14.2 and 8.5 say. A test at top
level would not have found them. 14.2 now cites it.

### 5.4 Boxing on the per-frame path

R-P3 assumed boxing per write of a primitive. The pilot shows the precise case:
* A write of an equal value stores nothing.
* The caller still boxes an `Int` outside `Integer`'s cache before `set` sees it.
* C2's escape analysis does not remove that box.

Comparing first (`if p.get != v then p.set(v)`) avoids it. 17.5 records the table of 4.4, and 2.5 points to it.
Q-P9 (no primitive specialisations in 1.0) stands: the HUD's per-frame path needs none.

### 5.5 What the engine and Reflection did not need

The JSON mapper decodes by logical type, so it never needed a public value check before `set`. The engine's internal
`accepts` stays internal, and `Scalar.set`'s checks remain a safety net. Constructing an unmatched object used
Reflection's `primaryConstructor` dispatcher. Enums used `EnumDescriptor.valueOf`. Neither needs anything new
(RR-P1 to RR-P4 unchanged).

## 6. Interpretations and decisions

| # | Where | What the text says | What the pilots do | Status |
|---|---|---|---|---|
| 1 | 7.4, Q-P10 | Prefix/suffix `setAll`; "measure in phase 4 pilots" | A minimal diff within 64 edits | Q-P41, decided as recommended under the delegation, 2026-12-04 |
| 2 | 20 (b) | "the forms and list rendering of `scalajs-ui` moved onto the core in a branch" | The guards reproduced in this repository; list rendering measured as rows re-created (E-P38) | as CLAUDE.md requires (neighbouring repositories read-only) |
| 3 | 13.4 | The recommended defaults of the mapper's policy are the mapper's ([P]) | The pilot implements them as the lenient policy and offers a strict one; both work on the engine | the defaults stay [P], the mapper's to decide |
| 4 | 13.5, 13.6 | Matching is the consumer's policy | By an `id` property; a class without one is merged in place | the pilot's policy, not the core's |

## 7. Static checks and verification

* **Forbidden APIs (22.4).** The core's scan is unchanged in scope and finds nothing after Q-P41. The engine's scan
  finds nothing either. The self-test finds its two violations (E-P40). The pilots are consumer code and are not
  scanned. They use `ThreadMXBean` in JVM-only test code only.
* **Conformance.**

  | Check | Scenarios | Targets |
  |---|---|---|
  | The core's | 90 | four, plus the Scala Native link check |
  | The engine's | 8 | four |
  | The pilots' | 19 (20 after the review) | four |

  Every log is identical to its golden files (E-P39, E-P40).
* **Tests.** The 150 tests of section 1 pass (E-P40).

## 8. Scala Next (3.10.1)

With `SCALA_EE_SCALA_VERSION=3.10.1` and its own cache, everything passes (E-P41):
* every test (the core's test project has one suite fewer on that axis, as in E-P20 and E-P30);
* both scans;
* the three conformance checks on all targets;
* the Scala Native link check.

The 3.10.1 run predates the last two changes: the boxing probe of 4.4 and a corrected comment in `ListNode`. The probe
is JVM test code, and the comment changes no behaviour.

## 9. Assumptions and risks

| Id | State after phase 4 |
|---|---|
| A-P4 | Every guard of the forms has a short replacement, and the pilot runs identically everywhere **[V]** (E-P39). Whether authors find the rule natural shows in the migration (2.2). |
| A-P5 | Refuted (E-P38). Replaced by Q-P41. |
| R-P1 | Reproduced in the ORM pilot; the replacements are documented in 10.4. |
| R-P3 | Made precise: an equal value outside `Integer`'s cache costs its box, avoided by comparing first (17.5). |
| R-P6 | Mitigated by Q-P41 for merges. A reordering still appears as removals and insertions. |

## 10. Review

An independent, adversarial review ran as a nested session (Opus 5.5) on 2026-12-04, from the brief and the documents
only. It worked in a copy of the repository and changed nothing in the working tree; its findings, programs and outputs
are in `target/phase4-review/` (`findings.md`, `copy/`, `out/`). Scala EE Reflection was republished during the
review (0edbb13); the review ran `pilotsCheck` and the tests against both snapshots with the same result.

It reproduced the phase's results: `pilotsCheck` with 19 scenarios identical on all four targets, the core's
conformance check, the Saga numbers of 4.4 exactly, and E-P38's spike. It checked the new `setAll` with a randomised
oracle of its own, 3,000 seeds × 5 equalities on the JVM, fastLinkJS, fullLinkJS and a native image, with 0 failures:
the invariant of 7.3 by identity, minimality against an LCS oracle and the limit, the hunk structure, `netRemoved` and
`netInserted`, kept instances, G1 and G2 under batches and writes by listeners, user code that changes the list or
throws, and the cost bound. The oracle is kept as `spikes/setall-oracle/SetAllCheck.scala`.

It found no blocker and no major error. Every finding was reproduced here and is resolved:

| Id | Severity | Finding | Resolution |
|---|---|---|---|
| F1 | minor (spec, pilot) | The ORM pilot's refresh skipped and reset the tracking of the whole entity, so a refresh of some columns lost the unflushed changes of the others and of the collections: in memory and database differed, the flush sent nothing. 14.2's recipe implied it | Q-P46: the recipe skips and resets the tracking of the properties the refresh writes, and of no other, with one subscription per property (14.2). The pilot does so; `orm-refresh-partial` flushes the other changes under all three strategies |
| F2 | minor (report, test gap) | The report said the flag fails "only inside a batch"; it fails from a listener too, as 14.2 and 8.5 say, and `orm-refresh` did not cover that | The report says "inside a batch or from a listener" (sections 1, 4.3, 5.3); `orm-refresh` refreshes from a listener too, with the same result as inside a batch |
| F3 | minor (test gap) | The conformance program pinned six of the eight rows of 7.4's table; two `Replaced` hunks, the limit and the 64/65 boundary ran nowhere but in the JVM and Node.js tests | `list-set-all` pins the two-`Replaced` row, 64 edits (two hunks), 65 edits (one hunk) and a middle whose lengths differ by more than the limit, with the equality calls, on all four targets and Scala Native |
| F4 | info (cost) | The diff searched to the limit even when no script within it can exist (lengths differing by more than 64): up to 2,147 equality calls for nothing; a short list replaced wholesale pays O(64²); the store shifts the tail once per one-sided hunk | `setAll` skips the search when the lengths differ by more than the limit (2 calls instead of up to 2,147); 7.4 states the two remaining costs; B-P7 is measured with a short list replaced wholesale, a user equality and spread insertions (phase 5) |
| F5 | info (robustness) | An equality whose answer changes between calls could leave the list unequal to the target, with no step reported | Q-P47: 6.2 states the contract (a function of its arguments, not necessarily reflexive); `setAll` treats a zero-edit result for differing middles as one hunk, so the list always ends equal to the target |
| F6 | info (test scope) | "No event for unchanged values" was tested on a hand-picked subset of the graph's properties | `JsonMergeSuite` registers its listeners through the engine on every stable logical property of the whole graph |
| F7 | info (wording) | Section 21 recorded criterion 1d ("allocation-free") without the qualification the report makes | Section 21 says "in frames in which no input changes", with the 320 bytes of a frame that rebuilds the view |

After the fixes the setAll oracle passes on the JVM and Node.js (15,001 cases each, including the flaky equality), and
every check and test passes (E-P46).

## 11. How to reproduce

From PowerShell in the repository root:

```powershell
$env:SBT_LOCAL_CACHE="$PWD/target/sbt-local-cache"; $env:LLVM_BIN='C:/Program Files/LLVM/bin'
sbt --client "pilotsCheck; scalaEePropertyPilots/testFull; scalaEePropertyPilotsJS/testFull"
sbt --client "scalaEePropertyTests/testFull; scalaEePropertyTestsJS/testFull; forbiddenApiCheck; conformanceCheck; nativeLinkCheck"
scala-cli run spikes/setall-diff/SetAllDiff.scala
scala-cli run core/src/main/scala spikes/setall-oracle/SetAllCheck.scala -S 3.9.0 --server=false -- 3000
scala-cli run core/src/main/scala spikes/setall-oracle/SetAllCheck.scala -S 3.9.0 --js --server=false -- 3000
```

`pilotsCheck` writes its logs and summary to `target/phase4/pilots/`.

## 12. Files

Nothing is committed; the owner commits (CLAUDE.md).

| Area | Files |
|---|---|
| Pilots (new) | `pilots/src/main/scala/com/anjunar/scalaee/property/pilots/{Main.scala, model/Model.scala, json/Json.scala, json/JsonMapper.scala, forms/Forms.scala, orm/PersistenceContext.scala, saga/HudState.scala}`, `pilots/src/test/scala/.../json/JsonMergeSuite.scala`, `pilots/src/test/scalajvm/.../saga/SagaAllocationSuite.scala`, `pilots/golden/*.log` (19) |
| Core (changed) | `core/src/main/scala/com/anjunar/scalaee/property/internal/ListNode.scala` (`setAll`, `minimalHunks`, `DiffLimit`) |
| Tests (changed) | `tests/src/test/scala/com/anjunar/scalaee/property/CoreSuite.scala` (the Q-P41 test, the `netRemoved` oracle), `tests/golden/list-set-all.log` (#17, #21) |
| Spike (new) | `spikes/setall-diff/SetAllDiff.scala` |
| Build (changed) | `build.sbt` (`pilotsMatrix`, the root aggregate, `pilotsCheck`), `project/Checks.scala` |
| After the review (section 10) | `core/.../internal/ListNode.scala` (no search beyond the limit, Q-P47's guard); `pilots/.../orm/PersistenceContext.scala` (tracking per property, Q-P46); `pilots/.../Main.scala` (`orm-refresh` from a listener, `orm-refresh-partial`); `pilots/src/test/.../json/JsonMergeSuite.scala` (listeners through the engine); `tests/src/main/.../conformance/CollectionScenarios.scala` and `tests/golden/list-set-all.log` (#36 to #42); `pilots/golden/orm-refresh.log`, `orm-refresh-partial.log`; `spikes/setall-oracle/SetAllCheck.scala`; `docs/ARCHITECTURE.md` (6.2, 7.4, 14.2, 19.4, 21); `docs/evidence/E-P46-phase4-review.txt` |
| Documents | `docs/ARCHITECTURE.md` (draft 0.9), `docs/phase4/report.md`, `docs/evidence/E-P38-setall-diff.txt`, `E-P39-pilots-conformance.txt`, `E-P40-tests.txt`, `E-P41-scala-next.txt`, `docs/evidence/README.md`, `README.md`, `CLAUDE.md` |
