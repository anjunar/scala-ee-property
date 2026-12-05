# Phase 7a — JavaFX bridge: report

Status: done (2026-12-05). Criteria (1) to (5) of 24.7 are met on Scala 3.9.0 and 3.10.1, on HotSpot and in a native
image (E-P74, E-P76). Implementation raised three questions, and the owner decided all three (Q-P67 to Q-P69). The
core, the path artifact and the engine are unchanged. 7b, JCommander's spike, is the consumer's. Phase 7a has not been
reviewed independently: the owner decided against a review (2026-12-05). Nothing is committed, pushed or published.

## 1. Summary

Phase 7a implements section 24 of `docs/ARCHITECTURE.md` (draft 0.16, decided: Q-P63 to Q-P66, ADR-P14; E-P69,
E-P72). Draft 0.17 records the results. The module `scala-ee-property-javafx` presents the core's observables as
JavaFX's types: values in both directions, lists as an unmodifiable mirror, and JavaFX values as properties the model
follows. It depends on the core and on `javafx-base` as `Provided`, and on nothing else.

The outcome, in short:

* **All five release criteria of 24.7 are met** (section 5). A thousand random sequences of list operations reach
  JavaFX as one valid change per delivery. Thirteen conformance scenarios give identical logs on HotSpot and in a
  native image built with no metadata file. The leak suite passes. The bridge's scan finds no violation, and
  `apiCheck` compares the bridge with itself until its first release.
* **A-P14 failed** (E-P74). JavaFX's own list change builder (`beginChange` … `endChange`) throws or names wrong
  indices for some sequences of steps in one change, on OpenJFX 25 to 27. The bridge therefore computes each JavaFX
  change itself (Q-P68). Rule 3, one delivery as one JavaFX change, holds.
* **Rule 2 has a limit at JavaFX's `bindBidirectional`** (E-P75). A model listener can correct a value a control has
  just written. The correction reaches the bridge's JavaFX property, but not the control, because JavaFX's binding
  ignores changes while it writes. Two JavaFX properties behave the same way. The owner chose to document the limit
  (Q-P69). The guide's examples later showed that rule 9's correction after a refused write is the same case
  (E-P76, section 5); rule 9 now says so.
* **The package name shadows JavaFX's root package** after `import com.anjunar.scalaee.property.*` (E-P73). The owner
  kept the name (Q-P67). The workarounds are documented in 24.2, the guide and `CLAUDE.md`.
* **A-P15 holds** (E-P76). The bridge needs neither JavaFX's toolkit nor a display. Its native image needs no
  reachability metadata.
* **Nothing below the bridge changed.** The core's suites and its conformance program (90 scenarios on four targets)
  pass unchanged on the final tree (E-P76).

## 2. Decisions

| Decision | By | Date | Record |
|---|---|---|---|
| Q-P67: the package stays `com.anjunar.scalaee.property.javafx`; that it shadows JavaFX's root package is documented, with its workarounds | the owner, against the recommendation (`property.fx`) | 2026-12-05 | E-P73 |
| Q-P68: the bridge computes the JavaFX change of each list delivery from its steps and fires it with `fireChange`; JavaFX's change builder is not used | the owner, as recommended | 2026-12-05 | E-P74 |
| Q-P69: rule 2's limit documented: a correction reaches the bridge's JavaFX property, not a control bound to it with `bindBidirectional`; a normalisation the control must show belongs at the control (`TextFormatter`); a direct connection to a control's property only if JCommander's spike needs it | the owner, as recommended | 2026-12-05 | E-P75 |

The signatures of 24.3 were fixed while implementing. They are additions within ADR-P14, not decisions of their own:

* typed read-only variants (`asObservableBoolean`, `asObservableInteger`, `asObservableLong`, `asObservableDouble`),
  which JavaFX's typed `bind` and `Bindings` take;
* typed `follow` variants that map a `null` from JavaFX to `false` and 0, as JavaFX's own typed `bind` does;
* the `Option` variants `asNullableObservable`, `asNullableFxProperty` and `followNullable`.

## 3. What was built

* **The module** `scala-ee-property-javafx` (`javafx/`), package `com.anjunar.scalaee.property.javafx`. It has a JVM
  row only, because JavaFX runs neither on Scala.js nor on Scala Native; the native image is checked by `javafxCheck`.
  It depends on the core and on `org.openjfx:javafx-base:25.0.5.1` as `Provided`, with the platform's classifier.
  * `FxScope.scala`: the owner contract (`own`, `checkThread`, `report`, 24.4) and `FxScope.manual`. `close()` ends
    what the scope owns in reverse order and rethrows the first failure with the others suppressed. A subscription
    handed to a closed scope ends at once. `checkThread()` throws on any thread but the creating one.
  * `Bridge.scala`: the extension methods of 24.3. Each takes its owner as a context parameter, checks the thread,
    hands the owner one `javafx.util.Subscription` and returns the only object a caller keeps.
  * `Connections.scala`: the connections behind them.
    * Values: a mirror holds the value of the last delivery and notifies JavaFX's listeners once per delivery.
    * The two-way property: JavaFX → model is written as `Property.batch { p.set(v); own.skipPending() }`; model →
      JavaFX uses a guard flag; a failed write is reported and corrected.
    * `follow`: the property is bound to a property the bridge owns.
    * `ListMirror`, an unmodifiable `ObservableListBase`, applies each delivery's steps and computes its JavaFX
      change itself (section 4.2).
    * Every crossing between the two models catches, reports and rethrows only fatal errors (rule 9).
* **Tests** (`javafx-tests/`, JVM):
  * The conformance program `conformance/Main.scala`: 13 scenarios, one per rule of 24.5, plus `typed-variants` and
    `scope-manual`. Its golden files are in `javafx-tests/golden/` (192 lines).
  * `BridgeSuite` (6 tests): an owner that refuses a subscription, `follow` on a property that cannot be bound, a
    failing write from JavaFX, one change per drain round, the deliveries of E-P74, the close order of
    `FxScope.manual`.
  * `ListMirrorPropertySuite`: criterion (1), ScalaCheck, 1000 random sequences per run. The operations are
    add, insert, update, remove, remove a range, move, sort, `setAll`, `removeIf`, clear and batches of these. Writers
    on both sides of the bridge add reentrant writes.
  * `LeakSuite` (2 tests): criterion (3), with weak references and the GC.
  * After the verification, `guide/GuideBridgeSuite` (3 tests): the guide's examples (section 7).
* **Checks** (`build.sbt`, `project/Checks.scala`, `project/ForbiddenApiScan.scala`):
  * `javafxForbiddenApiCheck`, the scan of 22.4 for the bridge. Its rules are listed in E-P76. Its self-test runs
    over the conformance program, which reads the core's internals and starts threads.
  * `javafxCheck`: the conformance program on the JVM and as a native image (`--exact-reachability-metadata`, no
    metadata file), compared with the golden files through the core's `Conformance.run`, which is unchanged.
  * `apiCheck` compares the bridge with itself, and `api-check/exclusions.txt` excludes its package's private
    classes for the comparison with the first release (Q-P66).
* **CI** (`.github/workflows/ci.yml`): the bridge's tests, its scan, `javafxCheck` on the JVM and in a native image,
  and `target/phase7/` in the reports.

## 4. Found while implementing

### 4.1 The package shadows JavaFX's (Q-P67, E-P73)

The first test suite did not compile. After `import com.anjunar.scalaee.property.*`, the name `javafx` refers to the
bridge's package, so `import javafx.beans.property.SimpleStringProperty` and every qualified `javafx.…` fail. Three
scala-cli programs show that a library package named `fx` shadows nothing, and that three workarounds compile:

* import JavaFX before the wildcard import;
* write `_root_.javafx`;
* import only `com.anjunar.scalaee.property.javafx.*`.

The owner kept the name. The bridge's own tests write `_root_.javafx`. The guide's suite imports JavaFX first.

### 4.2 JavaFX's change builder (Q-P68, E-P74)

Criterion (1) failed in its first runs. With one `beginChange` … `endChange` per delivery and one builder call per step,
as draft 0.16 described, the property test found two faults in JavaFX's `ListChangeBuilder`:

* **A.** A `NullPointerException` (`removed` is null) when a removal follows a permutation that separates added
  elements. Reproduced on OpenJFX 25.0.5.1, 26.0.2 and 27.0.1.1.
* **B.** Wrong indices when an element added in the same change is removed again, also without a permutation. It
  appears on 25 and 26 and is fixed in 27.

The cause of each is in the builder's sources (E-P74, section 3).

Cutting a delivery into several JavaFX changes before each permutation, the fallback A-P14 named, removed fault A but
not fault B. It would also have broken rule 3.

The owner decided that the bridge computes the change itself. `ListMirror` applies the steps to the mirror one by one
and tracks, over the window the steps touched, where each element came from: an old index, or added. From that it
derives the change. If the kept elements kept their order, the change has one sub-change per run of removed and added
elements. Otherwise a permutation comes first, then the runs. A delivery that leaves the window unchanged fires
nothing. `MirrorChange`, a `ListChangeListener.Change` over those sub-changes, is fired with `fireChange`.

The property test passes. Four deliveries of the failing shapes are fixed tests in `BridgeSuite`, each with the exact
change JavaFX receives.

### 4.3 A correction does not reach a control bound with `bindBidirectional` (Q-P69, E-P75, E-P76)

The conformance scenario of rule 2 failed: a model listener trimmed the typed text, and the control kept the untrimmed
text. JavaFX's `BidirectionalBinding` ignores changes of either side while it writes (`updating`). The correction
arrives during that write: the bridge's listener runs inside JavaFX's notification of the typed value. JavaFX's
properties alone behave the same way, on OpenJFX 25 to 27 (E-P75).

The owner chose to document the limit. A normalisation the control must show belongs at the control, as a
`TextFormatter`. The alternative, a direct connection to a control's own property, waits until JCommander's spike
needs it.

The guide's examples (section 7) later showed the same for rule 9. When the model refuses a control's write, the
bridge reports it and sets its JavaFX property back to the model's value. The control keeps what it wrote until the
model changes again. Rule 9, the Q-P69 row of 19.4 and the bridge's doc comment say so.

## 5. Acceptance criteria (24.7)

| Criterion | Met by | Evidence |
|---|---|---|
| (1) Random list operations, batches and reentrant writes; a copy kept from JavaFX's changes equals the list; one change per delivery, permutations mixed in | `ListMirrorPropertySuite`: 1000 sequences, about 12,000 deliveries per run, 3,919 with two or more steps, 816 with a permutation mixed with other steps. The copy equals the list after every delivery and at the end of every drain. Each delivery is at most one change, and exactly one when it changes the list. Plus four fixed deliveries of the failing shapes in `BridgeSuite` | E-P74 (counts, section 5), E-P76 |
| (2) A conformance scenario per rule of 24.5, identical on HotSpot and in a native image without metadata | 13 scenarios, 192 lines, identical to the golden files on both and to each other, on both Scala versions | E-P76 |
| (3) After a scope ends, no listener of the bridge remains, a derived value seen only through the bridge is cold, dropped adapters are unreachable | Scenario `rule-08-no-leaks` (listener counts and hotness, on both platforms); `LeakSuite` (reachability, JVM) | E-P76 |
| (4) The bridge's scan passes; the core's is unchanged | 22 class files, 0 violations; self-test 6 violations; the core's scan unchanged and passing | E-P76 |
| (5) `apiCheck` covers the module from its first release | The bridge is compared with itself (0/0) until its first release; its private package is excluded for the comparison with that release | E-P76 (unverified against a baseline, section 8) |
| (6) JCommander's spike (7b) | Reported by the consumer, not a release criterion | — |

## 6. Verification (E-P76)

`target/phase7/verify.ps1` ran on the final tree, for Scala 3.10.1 and then 3.9.0. Each version had a fresh
`SBT_LOCAL_CACHE`, the bridge's projects cleaned, and each check as an sbt call of its own. All 14 calls exited 0:

| Check | 3.10.1 | 3.9.0 |
|---|---|---|
| The bridge's suites | 3 suites, 9 tests, passed | the same |
| The core's suites (a guard) | 8 suites, 67 tests (without the LTS-only compile suite) | 9 suites, 69 tests |
| Scans: core, engine, path artifact, bridge | PASS, 0 violations each; both self-tests PASS | the same |
| `javafxCheck` | 192 lines on the JVM and in the native image (built in 42.6 s) | the same (built in 35.3 s) |
| `conformanceCheck` (the core, a guard) | 90 scenarios on four targets, identical | the same |
| `apiCheck` | PASS | PASS |

On 3.10.1 the bridge's build has 8 warnings, all E235 ("Catching Throwable"), at its deliberate catches where one
model calls the other. As with the core's (E-P49), they stay visible. The bridge has no public inline member, so no
caller's build sees them. Scala 3.9.0 gives no warning.

After the verification the guide's suite was added and run on both versions (E-P76, section 5). Only doc comments
changed in `javafx/` since then.

## 7. The user guide

`docs/guide.md` has a new section 11, *The JavaFX bridge*. It covers the dependency, the import order, the owner,
values in both directions, the typed and `Option` variants, `follow`, lists and sorting, corrections and refused
writes, exceptions, threads and lifetimes. Its examples are `GuideBridgeSuite`, in an application's package with
JavaFX imported first. A JavaFX property stands for each control's property, because the tests have `javafx-base`
only. *Common mistakes* is now section 12, with three rows for the bridge.

## 8. Assumptions and risks

| Id | State after phase 7a |
|---|---|
| A-P14 | **Failed** (E-P74): JavaFX's change builder is wrong for some sequences of steps in one change. The bridge computes the change (Q-P68) |
| A-P15 | **Holds** (E-P76): `javafx-base` without the toolkit or a display; a native image without metadata prints the JVM's log |
| R-P20 | Unchanged: the bridge's mirror and conformance tests run in the same build as the core and in CI. A change of the core's delivery rules fails them |
| R-P21 | Met as designed: `checkThread()` before every crossing. A write on the wrong thread throws at the writer; a write from JavaFX on the wrong thread goes to that thread's uncaught-exception handler (scenario `rule-09-exceptions`) |
| New, information | The bridge relies on the contract of `ListChangeListener.Change` (sub-changes in ascending order, a permutation first), not on JavaFX's builder. ADR-P14's revisit clause names a change of that contract |
| Open | The `apiCheck` exclusion `private-package com.anjunar.scalaee.property.javafx` is unverified until a baseline of the bridge exists |

## 9. What remains for the owner

* **7b**, JCommander's spike on the bridge (24.7, criterion 6), in JCommander's repository. Its report would answer
  whether the API needed anything and whether the Q-P69 alternative (a direct connection to a control's property) is
  wanted.
* **A bug report to OpenJFX** for fault A of E-P74 (still present in 27), if the owner wants one. The spike
  `spikes/javafx-change-builder/` reproduces it with `javafx-base` only. Filing it is outward-facing and the owner's.
* **The bridge's first release** (Q-P66). It is not part of 1.0 (Q-P60). From that release on, `apiCheck` compares the
  bridge with it.
* **Adapters for sets and maps** (24.3) are not built; they wait for a consumer.

## 10. How to reproduce

From PowerShell at the repository root:

* the final verification (E-P76): `.\target\phase7\verify.ps1`. It writes `target/phase7/verification/` with one log
  per call and `summary.txt`. `target/` is not versioned; the script is quoted in E-P76;
* the guide's suite (E-P76, section 5): `sbt --server -batch "scalaEePropertyJavaFxTests/testOnly
  com.anjunar.scalaee.property.javafx.guide.GuideBridgeSuite"`, as is and with `$env:SCALA_EE_SCALA_VERSION =
  '3.10.1'`;
* the change builder's faults (E-P74): `scala-cli run spikes/javafx-change-builder --server=false`, and the same from
  a copy whose `//> using dep` names javafx-base 26.0.2 or 27.0.1.1;
* the bidirectional correction (E-P75): `scala-cli run spikes/javafx-bidirectional-correction --server=false`;
* the package shadowing (E-P73): `scala-cli run javafx-name --server=false` in `spikes/javafx-package-shadowing/`, and
  the same for `fx-name` and `workarounds`.

To rewrite the golden files after a deliberate change, set `$env:SCALA_EE_UPDATE_GOLDEN = '1'`, run `javafxCheck`
once, and review the diff.

## 11. Files

Added or changed in this phase (the repository has no commits; nothing is committed, pushed or published). The core
(`core/`, `tests/`), the path artifact (`path/`) and the engine (`resolution/`, `resolution-tests/`) are unchanged.

| Area | Files |
|---|---|
| Bridge (new) | `javafx/src/main/scala/com/anjunar/scalaee/property/javafx/`: `FxScope.scala`, `Bridge.scala`, `Connections.scala` |
| Bridge's tests (new) | `javafx-tests/src/main/scala/…/javafx/conformance/`: `Main.scala`, `Support.scala`; `javafx-tests/src/test/scala/…/javafx/`: `BridgeSuite.scala`, `ListMirrorPropertySuite.scala`, `LeakSuite.scala`, `guide/GuideBridgeSuite.scala`; `javafx-tests/golden/*.log` (13) |
| Build and checks | `build.sbt` (the bridge's two projects, `javafxForbiddenApiCheck`, `javafxCheck`), `project/Checks.scala`, `project/ForbiddenApiScan.scala` (restricted packages, allowed references), `project/ApiCheck.scala` (the bridge compared with itself), `api-check/exclusions.txt`, `.github/workflows/ci.yml` |
| Spikes (new) | `spikes/javafx-package-shadowing/` (E-P73), `spikes/javafx-change-builder/` (E-P74), `spikes/javafx-bidirectional-correction/` (E-P75) |
| Documents | `docs/ARCHITECTURE.md` (draft 0.17), this report, `docs/guide.md` (section 11), `docs/evidence/README.md`, `docs/evidence/E-P73` to `E-P76` files, `README.md`, `CLAUDE.md` |
