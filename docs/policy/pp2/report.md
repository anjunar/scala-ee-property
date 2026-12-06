# Property Policy, phase PP2 — facts, `prepare`, managed visibility: report

Phase PP2 of `docs/policy/ARCHITECTURE.md` (18.2), built on 2026-12-06 after the owner's word to go on and to commit
("ja mach das mal weiter und committe mal alles"). PP1 and the architecture documents were committed locally before it
(`5f267de`, not pushed). Its document is draft 0.6, which records what this phase settled.

## 1. Summary

The module now has rules that read data, and the machinery that loads it before a walk: facts and loaders in a
synchronous and an asynchronous form, `prepare` and `prepareAsync` with `Mode.Read`, `Write` and `Input`, bounds, the
three `OnMissing` modes, `load`, `loadAsync` and `forget`; `managed(setting)` on the vocabulary's fact `sharing`,
settings and sharings with a store in memory for the tests; `asks` for facts of the application's own; and descriptions
for clients, `session.describe(target, state, owner)`.

* **The table of 8.2 is `ManagedRule.isVisible` case by case** [V]: 160 cases in the conformance program and 1,344 in
  the suite, every combination of its inputs, agree with the rule written down from the application's source; the fact
  is read exactly where `isVisible` reads its stored row, never in rows 0 to 3 (section 5).
* **B-PP3 holds as a test**: one loader call per fact with open questions, for pages of 1, 10 and 200 users; none
  where no rule on the way reads a fact.
* **The property of 7.2 holds on random graphs, bounds and documents** [V]: after `prepare`, a walk within the same
  bounds never meets a fact that is not loaded, for output, for objects reached under two owners and for a merge with
  `Mode.Input`. Four deliberate faults in `prepare` were each caught by it (section 5).
* **On Node.js a loader that answers through a `Future`** completes after `main` has returned, and the decisions that
  follow find every fact; the log is identical to the JVM's and the native image's (E-PP6).
* **A description names a setting for its owner and for nobody else**, and decides as `mayRead` and `mayWrite` do.
* **Budgets** (E-PP7): B-PP1 holds for `managed`, 0 bytes per decision, also in the interpreter; B-PP4 holds against the
  stand-in for the mapper's write, which does not exist yet (section 7).
* **One finding changed the design** (4.1): `managed` and `asks` are no on every object the call creates, not only on
  one that is not constructed yet. Without it no `prepare` could cover a merge that creates objects.

## 2. Decisions

The owner's word to go on covers the phase as draft 0.5 describes it. Q-PP3 and Q-PP5 shape it and stay as decided or
recommended: managed visibility as in the application, behind a store SPI (Q-PP3, decided), and `OnMissing` with
`Fail` as the default (Q-PP5, open, its recommendation built). No decision of the owner was reopened. The refinements of
section 4 are within draft 0.5's proposals ([P], ADR-PP06, ADR-PP07); draft 0.6 records each, and the owner may revisit
any of them.

## 3. What was built

| Part | What |
|---|---|
| `policy/…/policy/` | New: `Fact`, `FactLoader`, `AsyncFactLoader`, `Asked` (`Fact.scala`); `Managed`, `Sharing`, `SharingKey`, `SettingRef`, `PropertyAccess` (`Managed.scala`); `Bounds`. Changed: `PolicyDsl` (`sharing`, `managed`, `asks`), `Rule` (two leaves), `State.scala` (`Mode`, `OnMissing`), `Policy.scala` (the session's PP2 members, `ObjectDecisions.describe`, `FactNotLoaded`) |
| `policy/…/policy/internal/` | `CompiledRule`: `SettingLeaf`, the rows 0 to 5 of 8.2 without allocation, and `AsksLeaf`. `FactTable` and `SharingTable` (sharings by owner, then by setting name, A-PP4). `Builder`: fact slots, the problems of two settings or two facts with one name and of a `managed` of another vocabulary. `SessionImpl`: loaders, `OnMissing`, the walk of `prepare` keyed by object, owner, state and bounds node, `describe` |
| `policy-tests/` | `Profiles.scala`: the application's settings, facts of the test application's own (friends, editors), the sections of 12.2 with `managed`, a store and loaders in memory, `ManagedRule.isVisible` written down from its source, a bounded walk. `ManagedScenarios.scala`: six scenarios, the asynchronous one last. `Platform` per platform (where a future completes, how `main` waits). `ManagedSuite` (JVM and Node.js); `PolicyAllocationSuite` extended |
| `build.sbt` | The conformance check's title and output directory (`target/policy/`) |

## 4. Found while implementing

### 4.1 A rule on a fact cannot be prepared for an object the call creates

Draft 0.5 made a `test` no on an object that does not exist yet, meaning one the mapper has not constructed (F17), and
said nothing more for `managed` and `asks`. Building `prepare` for a merge showed the gap: the mapper constructs an
object the document brings and then decides on it with `State.New`. Its owner is either its holder's, or its own
`ownedBy`, which may read a value the document set (a diary's writer); its question is then known only during the merge,
so no `prepare` before the call can load it. Under `Fail` such a merge would fail on the first new object with a rule on
a fact.

The rule is now: `managed` and `asks` are no on every object whose state is `New`, constructed or not, without reading
the fact and without calling the application's functions (5.2, 8.2 row 0). For `managed` it changes nothing the
application does: today's `isVisible` is asked on output only, where objects exist, and starts with
`instance == null → false` **(src)**. For `asks` it means that a grant which is to admit somebody to an object being
created says so with `whileNew`, as the write rules of today's application do. A `test` keeps F17, since it reads the
object in memory. The scenario `prepare` shows it on a diary: carl, the writer's editor, writes an existing diary's
title and not one the call creates; its writer does both.

### 4.2 `prepare` and the walk it precedes cost about the same, until `prepare` stopped asking the engine

The first measurement of B-PP4 put `prepare` of a page of 50 users at 1.04 times the walk that decides and renders the
page. Half of it was the walk itself, where every nested object went through Reflection's registry and the engine's
model cache (which builds a type key per call); the other half was collecting and storing the questions. `prepare` now
finds a nested object's table by its class (one map, built with the policy), walks the table's properties in the model's
order without a lookup per property, and collects questions straight into the sets the loaders receive. The ratio is
now below 1 (section 7). The walk skips a class without rules, since every access to it is refused.

### 4.3 Smaller points

* **Two facts with one name** fail the build like two settings with one name; a fact's name identifies it in messages.
* **A `managed` of another vocabulary object** fails the build: its fact `sharing` is not the policy's, so the session's
  `using(Access.sharing, …)` would never reach it (F21).
* **`loadAsync`** was added beside `load`, for a glue on Node.js that knows its questions.
* **`OnMissing.Load` with an asynchronous loader, or none,** fails with the message of `Fail` and a sentence saying why
  it could not load.
* **An `asks` allocates in the interpreter** (128 bytes per decision under `-Xint`: the `Asked` it hands over and the
  application's `Option`); with the JIT the allocation is removed. B-PP1 names `managed` only, which allocates nothing.
* **The PP1 logs** changed in one place: `coverage` lists the two new classes of the test model, which PP1's policy does
  not cover.

## 5. Acceptance (the PP2 row of 18.2)

| Criterion | Result |
|---|---|
| The table of 8.2 row by row, beside the cases of `ManagedRule.isVisible` written down from its source | Conformance `managed-table`: each row with its explanation, then 160 cases; `ManagedSuite`: 1,344 cases (an object that exists, one the call creates, none; anonymous and three principals; three owners or none; two public and two private settings; seven stored rows). All agree, and the fact is read exactly where `isVisible` reads its row |
| B-PP3 as a test | `ManagedSuite`: one call per fact for 1, 10 and 200 users with diaries, none after the walk; none for a policy without rules on facts, within bounds that reach none, for the owner, and for objects the call creates. Conformance `prepare` and `facts`: the counts and the questions of each call |
| On random graphs, bounds and documents, a walk after `prepare` within the same bounds never meets a fact that is not loaded | `ManagedSuite`, 150 seeds × 4 walks for output (users, posts with loaded and unloaded references, summaries, diaries), 60 seeds for objects shared by two to three users, 150 seeds × 4 merges with `Mode.Input` (existing users and diaries, and ones the call creates, with random documents up to three levels deep). Every session's loaders are called at most once |
| … also for an object reached under two owners and for a merge | As above; conformance `prepare` shows one address under ann and bob, its street visible under bob only |
| A program on Node.js whose loader answers through a `Future` | Conformance `async`, last: on Node.js its callbacks run after `main` returns; the log is identical on the JVM, after `fastLinkJS` and `fullLinkJS`, and in the native image |
| A description names a setting for its owner and for nobody else | Conformance `managed-describe`; `ManagedSuite` over 40 random worlds, every caller, users, infos and addresses |
| B-PP4 | Measured against the stand-in walk (section 7); the mapper's write is J5b's |

The property test was checked against four faults put into `prepare` one at a time: `Mode.Input` without write rules,
`Mode.Input` without read rules, visits keyed without the owner, and references not followed. Each failed the suite
with the fact, the question and the property it missed (E-PP6). The walk that decides in these tests is the suite's own
stand-in for the mapper: a read walk within bounds, and a merge that asks `mayRead` and then `mayWrite` per key,
merges where it may write, compares by reading where it may only read, and creates where the target holds nothing
(JM 9.2). It does not model the mapper's resolver: objects the resolver finds are prepared where they are found (7.2,
R-PP3), which is J5b's.

## 6. Verification (E-PP6)

| | 3.9.0 | 3.10.1 |
|---|---|---|
| `policyCheck`: JVM, `fastLinkJS`, `fullLinkJS`, native image | 19 scenarios, 571 lines, identical to the golden files | the same |
| `policyForbiddenApiCheck` | PASS, 0 violations (95 class files, 3,147 references) | PASS, 0 violations (95 class files, 3,132 references) |
| `scalaEePropertyPolicyTests/testFull` (JVM) | 55 cases pass: `PolicySuite` 34, `PolicyCompileSuite` 7, `ManagedSuite` 9, `PolicyAllocationSuite` 5 | the same 55 cases, in the same order |
| `scalaEePropertyPolicyTestsJS/testFull` (Node.js) | 43 cases pass: `PolicySuite` 34, `ManagedSuite` 9 | the same 43 cases |

## 7. Budgets (E-PP7)

| Budget | Result |
|---|---|
| B-PP1 for `managed`: a decision whose rule reads a loaded sharing | Holds: 0 bytes per decision with the JIT and in the interpreter, 20 to 21 ns. A-PP4 is verified for sharings |
| B-PP3 | Holds, as tests (section 5) |
| B-PP4: `prepare` of a page against the write it precedes | Holds against the stand-in: `prepare` 50 to 91 µs, the walk 89 to 128 µs, ratio 0.56 to 0.71 in five runs (the first measurement, before 4.2, was 1.04) |
| An `asks` with its fact loaded (information) | 0 bytes with the JIT, 29 to 38 ns; 128 bytes in the interpreter (4.3) |

B-PP1 for PP1's rules and B-PP2 allocate exactly as in PP1. Their times are higher than in E-PP5 (16 ns against 10 to
12 for a decision); PP2 changed the evaluation (three values) and how a nested object is entered, and the machine ran
other builds at the time, and the two were not measured apart. Times are information. Draft 0.6 proposes the budgets
as the suites assert them (15.2): no allocation for B-PP1 and B-PP2 as measured, the count of B-PP3, and B-PP4 below 1,
to be measured again against the mapper's `write` in J5b.

## 8. Assumptions and risks

* A-PP4 is verified for `managed` (E-PP7): the sharing is found by owner and setting name without making a key.
* R-PP3 (the walk that prepares and the walk that decides reach different objects) is reduced: the property of 7.2
  holds on random graphs, bounds and documents, and four faults of `prepare` were caught. It stays medium until the
  bridge prepares the resolver's objects per round (XR-PP1), which J5b builds.
* R-PP6 (`Deny` hides a missing `prepare`): `misses` counts every refusal; `Fail` remains the default.

## 9. What remains for the owner

Nothing blocks the next phase. Three things are his to see or set when he wants:

* The refinement of 4.1 (a rule on a fact is no on every object the call creates) is in draft 0.6 (5.2, 8.2 row 0).
* The proposed budgets of 15.2: B-PP1 and B-PP2 without allocation as measured, B-PP3 as a count, B-PP4 below 1.
* Q-PP5 (`OnMissing`, `Fail` as the default) and the other open questions stay open with their recommendations.

The commit of PP2 is local, as he asked; nothing is pushed. PP3 (conditions for queries, 9) is next.

## 10. How to reproduce

From PowerShell in the repository root:

```text
sbt --batch "policyForbiddenApiCheck; policyCheck; scalaEePropertyPolicyTests/testFull; scalaEePropertyPolicyTestsJS/testFull"
```

and the same with `$env:SCALA_EE_SCALA_VERSION="3.10.1"` (after `sbt --batch shutdown`, since the server keeps its
environment). `SCALA_EE_SKIP_NATIVE_IMAGE=1` skips the native image; `SCALA_EE_UPDATE_GOLDEN=1` writes missing golden
files.

## 11. Files

New: `policy/…/policy/Fact.scala`, `Managed.scala`, `Bounds.scala`, `internal/FactTable.scala`;
`policy-tests/…/tests/Profiles.scala`, `ManagedScenarios.scala`, `Platform.scala` (JVM and Scala.js),
`ManagedSuite.scala`; six golden files (`managed-table`, `managed-describe`, `managed-failures`, `facts`, `prepare`,
`async`); this report; `docs/policy/evidence/E-PP6-pp2-verification.txt` and `E-PP7-pp2-budgets.txt`. Changed:
`policy/…/policy/Policy.scala`, `PolicyDsl.scala`, `Rule.scala`, `State.scala`, `internal/Builder.scala`,
`Compiled.scala`, `CompiledRule.scala`, `SessionImpl.scala`; `policy-tests/…/tests/Main.scala`, `model/Model.scala`,
`PolicyAllocationSuite.scala`, `golden/coverage.log`; `build.sbt`; `docs/policy/ARCHITECTURE.md` (draft 0.6);
`CLAUDE.md`.
