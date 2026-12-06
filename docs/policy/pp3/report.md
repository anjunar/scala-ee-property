# Property Policy, phase PP3 — conditions for queries and the conformance kit: report

Phase PP3 of `docs/policy/ARCHITECTURE.md` (18.2), built on 2026-12-06 after the owner's word to start it ("dann mal
los"). Its code was committed locally as `6307966` on his word of the same evening ("oh ja mache das mal"), so that the
JSON mapper's thread can publish the policy locally for J5b. At the mapper's request for J5b, `Policy.resolver` followed
as `3df3bb1`, published locally the same way (XR-PP1 point 7, F13). This report, its evidence and draft 0.7 of the
document follow in a third local commit. Nothing is pushed.

## 1. Summary

A rule now has its second evaluation. `session.condition(path)` gives, for the property a path ends at, the rows of the
root type on which the session's caller may read it (or write it), in the algebra of 9.2: `Always`, `Never`,
`OwnerIs`, `Shared`, `And`, `Or`, `Not` and `Opaque`, simplified as the table says. `Policy.holds` is the reference
interpreter that defines what each node means on an object in memory. The new module `scala-ee-property-policy-testkit`
is the conformance kit that every store and condition adapter of PP4 has to pass.

* **The property of 9.5 holds** [V]: on generated worlds, for every caller and path, reading and writing, an exact
  condition holds on a row exactly where the decisions along the path admit it, and the strict form of one that is not
  exact holds on no row they refuse. It holds for the test model's policy, for rules with `!` over caller rules,
  `owner` and tests, and for 40 policies with random rules built from every kind of leaf (section 5).
* **A deliberately wrong simplification fails it** (A-PP8, verified): twelve faults put into the simplifier, `strict`,
  the translation and the interpreter, one at a time; each failed at least one of the three tests on generated worlds
  (E-PP9).
* **Every row of the table of 9.2** is shown caller by caller in the conformance program and asserted in the suite;
  **both limits of 9.1** give an opaque condition; **`strict`** admits no row the decision refuses, also below one and
  two `Not`s, on generated worlds and on 5,000 random conditions under every answer of their opaque parts.
* **The kit passes against the interpreter**, and it finds three adapters that are wrong on purpose (two translations
  of `Shared`, one store).
* **B-PP7** (information): 0.6 to 0.8 µs and about 1.5 KB per condition of one to three steps (section 7).
* **Verified** on Scala 3.9.0 and 3.10.1: 24 conformance scenarios, 878 lines, identical to the golden files on
  HotSpot, Node.js (fast and full linking) and in a native image; 75 test cases on the JVM and 62 on Node.js pass; the
  API scan finds nothing in the policy and the kit (section 6).
* **One observation for PP4** (4.2): an unloaded reference gives no owner in memory, while an adapter that compares the
  foreign key finds one. The kit loads every reference and cannot see the difference; 5.8 names the owner path that
  avoids it.

## 2. Decisions

The owner's word covers the phase as draft 0.6 describes it. Q-PP4 shapes what a query does with a condition and stays
as decided (9.3); the phase builds the conditions and the kit, not a query. No decision of the owner was reopened. The
points of section 4 are within draft 0.6's proposals ([P], ADR-PP08); draft 0.7 records each, and the owner may revisit
any of them. `Policy.resolver` is the one addition to the API that the phase did not plan: the mapper's thread asked for
it to build XR-PP1 point 7, and the owner's word for the local publication for J5b covered it.

## 3. What was built

| Part | What |
|---|---|
| `policy/…/policy/Condition.scala` | New: `enum Condition[E]` with the eight cases of 9.2, `&&`, `\|\|`, `!` (simplified), `isExact`, `strict` (by polarity, F15), `render`; `Condition.and`, `or`, `not` |
| `policy/…/policy/internal/Conditions.scala` | New: `condition(path, mode)` per 9.1 (the steps as the engine resolves them, the owner per step, the two limits as opaque leaves), the table of 9.2 as a translation of compiled rules, and the interpreter (`holds`, `read`) |
| `policy/…/policy/` | Changed: `Policy.holds`, `PolicySession.condition`; `Policy.resolver`, the resolver the policy was built with, which the mapper's bridge compares with its own at startup (XR-PP1 point 7, F13); `Builder` records, for every class, which properties have another rule in a described subtype and whether a subtype finds its owner otherwise; `CompiledRule` keeps the caller rule's test; `Compiled` keeps an owner path's `PropertyPath` |
| `policy-testkit/` | New module `scala-ee-property-policy-testkit` (JVM, Scala.js): its own model (`KitMember`, `KitProfile`, `KitGroup`, `KitRef`), described by Reflection's plugin; `KitPolicy` with every kind of node of 9.2; generated worlds; `ConditionAdapter`, `PolicyKit.check`, `KitReport`; `PathDecisions.along`, the decisions along a path as a walk makes them; `InterpreterAdapter` |
| `policy-tests/` | `Team` in the model (owned through a reference, members in a list) and its section in PP1's `Sections`. `ConditionWorlds.scala`: `NegatedSections`, `RandomSections`, generated worlds, the paths and the check of 9.5. `ConditionScenarios.scala`: five scenarios, run before PP2's asynchronous one; `WrongAdapters`. `ConditionSuite`, `KitSuite` (JVM and Node.js); B-PP7 in `PolicyAllocationSuite` |
| `build.sbt` | The kit's module, aggregated; `policyForbiddenApiCheck` scans it too; the conformance check's title |

## 4. Found while implementing

### 4.1 The interpreter is `Policy.holds`, not `condition.holds`

9.5 wrote the interpreter as a method of the condition. A condition is a plain immutable value; to read an owner path
on an object the interpreter needs what the decisions use: the policy's resolver (the steps and their properties) and
its `ReferenceSupport` (a declared wrapper's loaded target). So it is `policy.holds(condition, root, sharings)`, with
`sharings` the store's answers by owner and setting. It throws on a condition that is not exact, since an opaque part
has no answer on a row; the strict form always has one. Draft 0.7 records this in 9.5 and 12.1.

### 4.2 An unloaded reference: the decision and a foreign key differ

An owner path through a reference's target (`ownedBy(p.author.get.get.id)`) yields no owner when the reference is not
loaded (F16, 5.8): the decision refuses `owner`, and the interpreter agrees, as `conditions-interpreter` shows. An
adapter that translates the step as 9.1 suggests, by comparing the foreign key without a join, finds the owner on the
same row. For such an object the search admits what the walk then refuses. That is the safe side (nothing leaks), but
the two evaluations differ (R-PP1), and the kit cannot see it: its graphs load every reference, because "not loaded"
has no meaning in a database.

5.8 already names the remedy: an owner path that ends at the wrapper's own id (`ownedBy(p.author.get.refId)`) needs no
target. A test now shows that both evaluations then find the owner of an unloaded reference [V]
(`ConditionSuite`, 5.8). Draft 0.7 adds the observation to 5.8; whether the ORM's adapter loads targets or the
application writes its owner paths through the wrapper's id is PP4's (XR-PP2).

### 4.3 The limits of 9.1 apply where the owner is needed

The two limits make the leaves opaque that need the owner (`owner`, `managed`), not the whole condition:
`Team.members[*].id` stays exact where its rules read the caller alone, `Team.members[*].nickName` is opaque, and the
opaque leaf names its rule and the limit. "Another rule in a described subtype" is decided when the policy is built:
a property whose compiled rule in a described subtype is not the declared type's, by identity, or that a subtype hides.
Subtypes that inherit their rules (`Admin`, `GhostPost`) leave conditions exact. A class without rules gives `Never`,
as every decision on it refuses (5.7), and `Opaque` where a described subtype has rules.

### 4.4 Smaller points

* **`Mode.Input` is refused** by `condition`: it is what a walk loads (7.2), not a question about a row.
* **Rendering**: a comparison below a `!` is parenthesised, `!(owner(Note.authorId) = ann)`. Paths render as the engine
  names their steps: the selector's `.get` on a holder is notation, the reference's `get` a step, so the owner of
  `Post.author.get.get.nickName` renders as `Post.author.get.id`; a step into a collection as `[*]`.
* **A new entity class changes PP1's logs.** The policy is closed (Q-PP2): `Team` needed a section in PP1's `Sections`,
  and the PP1 scenarios `assumptions`, `coverage`, `describe` and `failures` each gained its line. The golden files
  were edited for exactly those lines; the rest is unchanged.
* **The kit's report says "not passed"**, not "FAILED": the conformance check counts every line with `FAIL` as an
  expectation that was not met, and the scenario `kit` prints the reports of the wrong adapters on purpose.
* **PP2's asynchronous scenario stays last**: `ManagedScenarios.run` takes the later phases' scenarios as a function
  and runs them before it.

## 5. Acceptance (the PP3 row of 18.2)

| Criterion | Result |
|---|---|
| The property of 9.5 on generated graphs, callers and sharings | `ConditionSuite`: the test model's policy on 30 worlds, `NegatedSections` on 30, 40 policies with random rules on 3 worlds each; seven callers (anonymous, three users, an administrator with and one without rows of his own, an operator); 37 paths, reading and writing: holders, `Option`, references loaded, unloaded and missing, collections, the root `AbstractEntity` with `UserInfo` rows. Users without an id and posts without an author or with an unloaded reference give rows without an owner (F16). 0 disagreements. Conformance `conditions-interpreter`: a smaller run with its counts |
| A deliberately wrong simplification fails it (A-PP8) | Twelve faults, one at a time (E-PP9): six in the simplifier and `strict` (a `Never` ends an `Or`; a wrong De Morgan; repeated parts found by their kind of node; an `Or` flattened into an `And`; the empty conjunction `Never`; `strict` without polarity), six in the translation and the interpreter (the owner path without the path to its type; no limit beyond a collection; no limit for a subtype's rule; `whileNew` always; `managed` never for anonymous callers; the interpreter forgets public settings). Each failed at least one of the three tests on generated worlds; the wrong De Morgan only the one with random rules |
| Every row of the table of 9.2 | Conformance `conditions-table`: every row for anonymous, ann, an administrator and an operator, with `!` from `NegatedSections`; `ConditionSuite`: each row asserted |
| The two limits of 9.1 give an opaque condition | Conformance `conditions-paths`; `ConditionSuite`: `Team.members[*].nickName` (the owner beyond a collection), `AbstractEntity.id` and `.version` (another rule, a hidden property in `UserInfo`); paths through collections whose elements inherit the owner stay exact |
| `strict` admits no row the decision refuses, also below one and two `Not`s | On generated worlds (above); and on 5,000 random conditions, built unsimplified and simplified, under every answer of the atoms and of the opaque parts, with more than 100 opaque parts below none, one and two `Not`s each. The simplified condition means the unsimplified one, case by case |
| The kit passes against the interpreter | `KitSuite`: 30 worlds, every caller and the kit's 14 paths; conformance `kit` on 10 worlds. Three wrong adapters are found |
| B-PP7 | Measured (section 7) |

## 6. Verification (E-PP8)

The code of `3df3bb1`, on Scala 3.9.0 and 3.10.1, with the command of section 10; both runs exited with 0 (E-PP8).

| Check | 3.9.0 | 3.10.1 |
|---|---|---|
| `policyCheck`: 24 scenarios, 878 lines, against the golden files | identical on HotSpot, fastLinkJS, fullLinkJS and in a native image; the raw output of all four identical | the same |
| `policyForbiddenApiCheck`, the policy | PASS, 0 violations; 121 class files, 4,159 references | PASS, 0 violations; 121 class files, 4,145 references |
| `policyForbiddenApiCheck`, the kit | PASS, 0 violations; 36 class files, 1,383 references | PASS, 0 violations; 36 class files, 1,377 references |
| MUnit on the JVM | 75 cases in 6 suites, 0 failures | the same cases in the same order |
| MUnit on Node.js | 62 cases in 4 suites, 0 failures, exactly the JVM's cases of those suites | the same |

PP3 added five scenarios (`conditions-table` 122 lines, `conditions-paths` 59, `conditions-strict` 37,
`conditions-interpreter` 59, `kit` 14) and 20 test cases on the JVM (`ConditionSuite` 16, `KitSuite` 3, B-PP7 in
`PolicyAllocationSuite`), 19 on Node.js, on top of PP2's 55 and 43. The four PP1 golden files that `Team` changed were
edited for its line only (4.4).

## 7. Budgets (E-PP9)

| Budget | Result |
|---|---|
| B-PP7: `session.condition(path)` (information) | 603.7 ns and 1,505 bytes per condition on 3.9.0, 754.7 ns and 1,527 bytes on 3.10.1 (the verification); 807.1 ns and 1,621 bytes in a first run. Four paths in turn: one step, two through a holder, three through a reference, one into a collection; a caller with a principal; 200,000 conditions after 20,000 for warm-up |
| The budgets of PP1 and PP2, run again | Their directions hold: B-PP1 0 bytes (13 to 19 ns), for `managed` 0 bytes (20 to 24 ns); B-PP2 0 bytes for a shareable class and one object of 48 bytes otherwise; `-Xint` as in E-PP7; B-PP4 0.56 and 0.64. The times move against E-PP7 (B-PP1 13 to 19 ns against 16; a shared tag 46 to 48 ns against 22 to 33) on a machine that ran other builds at the same time |

A condition is built anew on each call, with no cache. That is enough for a query, which asks for one condition per
path and statement; an adapter caches its statements by the condition's shape (9.3).

## 8. Assumptions and risks

* **A-PP8 is verified** (E-PP9): the generated cases find every one of twelve faults.
* **R-PP1** (two evaluations) is reduced as 9.5 plans: one rule value, a reference interpreter, the property over
  generated cases, and a kit for adapters. It stays medium until an adapter passes the kit against its database
  (A-PP7, PP4), and 4.2 names one difference the kit cannot see.
* **A-PP7** (one meaning of `Shared` in every adapter) is PP4's: the kit is what checks it.

## 9. What remains for the owner

Nothing blocks the next phase. What is his to see when he wants:

* The points of section 4, recorded in draft 0.7 (9.1, 9.5, 12.1, 5.8).
* The observation of 4.2, for the ORM's adapter (XR-PP2) and the application's owner paths.
* The open questions (Q-PP5 to Q-PP10, Q-PP12) stay open with their recommendations.

PP4 is the consumers' phase, each in its own repository: the mapper's bridge (J5b) and one adapter for the store and for
conditions, which has to pass the kit against PostgreSQL.

## 10. How to reproduce

From PowerShell in the repository root:

```text
sbt --batch "policyForbiddenApiCheck; policyCheck; scalaEePropertyPolicyTests/testFull; scalaEePropertyPolicyTestsJS/testFull"
```

and the same with `$env:SCALA_EE_SCALA_VERSION="3.10.1"` (after `sbt --batch shutdown`). The faults of A-PP8: the
script `docs/policy/evidence/E-PP9-pp3-budgets-and-faults.txt` describes them; each is one substitution in
`Condition.scala` or `internal/Conditions.scala`, followed by
`sbt --batch "scalaEePropertyPolicyTests/testOnly com.anjunar.scalaee.property.policy.tests.ConditionSuite com.anjunar.scalaee.property.policy.tests.KitSuite"`.

## 11. Files

New: `policy/…/policy/Condition.scala`, `internal/Conditions.scala`; the module `policy-testkit/` (`KitPolicy.scala`,
`PolicyKit.scala`, `model/KitModel.scala`); `policy-tests/…/tests/ConditionWorlds.scala`, `ConditionScenarios.scala`,
`ConditionSuite.scala`, `KitSuite.scala`; five golden files (`conditions-table`, `conditions-paths`,
`conditions-strict`, `conditions-interpreter`, `kit`); this report; `docs/policy/evidence/E-PP8-pp3-verification.txt`
and `E-PP9-pp3-budgets-and-faults.txt`. Changed: `policy/…/policy/Policy.scala`, `internal/Builder.scala`,
`Compiled.scala`, `CompiledRule.scala`, `SessionImpl.scala`; `policy-tests/…/tests/Access.scala`, `Main.scala`,
`ManagedScenarios.scala`, `model/Model.scala`, `PolicySuite.scala`, `PolicyAllocationSuite.scala`, four golden files
(`assumptions`, `coverage`, `describe`, `failures`); `build.sbt`; `docs/policy/ARCHITECTURE.md` (draft 0.7);
`CLAUDE.md`.
