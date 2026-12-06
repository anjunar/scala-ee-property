# Property Policy, phase PP1 — the module: report

Phase PP1 of `docs/policy/ARCHITECTURE.md` (18.2), built on 2026-12-06 after the owner approved draft 0.4 ("Ist okay
so...", E-PP2). Its document is draft 0.5, which records what this phase settled. Nothing is committed; the owner
commits (CLAUDE.md).

## 1. Summary

The module `scala-ee-property-policy` (`policy/`, JVM and Scala.js rows, Q-PP1) implements the policy of draft 0.4
without facts: the vocabulary object, rules (everyone, nobody, `caller`, `owner`, `whileNew`, `test`, and `&&`, `||`,
`!`), grants, `hidden`, `default`, `ownedBy`, reference wrappers through a `ReferenceSupport`, `Policy.build` with the
failures of 5.7 reported together, the lookup of 5.4, sessions with caller slots and shared decisions, `ObjectDecisions`
with the containment check of 5.5, `explain`, `policy.describe` and `coverage`.

* **A-PP1, A-PP5 and A-PP6 hold** on HotSpot, in a native image and on Node.js, on Scala 3.9.0 and 3.10.1 (section 4).
  A-PP4 holds as B-PP1. A-PP10 holds by reading the application (4.4).
* **Every failure of 5.7** that PP1 covers is a negative test with its exact message; the DSL's compile errors are
  tested by running the compiler (section 5).
* **The application's rule classes** are grants on a test model, each with a caller it admits and one it refuses.
* **Conformance**: one program, 13 scenarios, 365 lines, identical on HotSpot, in a native image and on Node.js after
  `fastLinkJS` and `fullLinkJS`, on 3.9.0 and 3.10.1. The scan of the class files finds no violation (E-PP4).
* **Budgets**: B-PP1, a decision allocates nothing (about 10 to 12 ns); B-PP2, entering an object of a shareable class
  allocates nothing, any other object exactly one (48 bytes), also in the interpreter; B-PP6, a policy of the
  application's size builds in 51 to 58 ms cold after the engine's models, 0.5 to 1.7 ms warm (E-PP5).
* **One finding changed the build** (4.1): a reference wrapper that is not declared cannot be recognised, so an owner
  path now reads stored values only. It makes the sentence of 5.8 true that draft 0.4 could not keep.

## 2. Decisions

The owner approved draft 0.4 after his review (E-PP2). Q-PP5 to Q-PP10 and Q-PP12 stay open; their recommendations were
PP1's working assumptions, and PP1 touches only Q-PP10 (no Scala Native row: none was built) and Q-PP12 (the names,
changeable until PP5). No decision of the owner was reopened. The refinements of section 4 are within draft 0.4's
statements; draft 0.5 records each, and the owner may revisit any of them.

## 3. What was built

| Part | What |
|---|---|
| `policy/…/policy/` | The public API: `PolicyDsl[C, K]`, `Rule[-C]`, `TypeRules[C, K]` and `Grants`, `Policy[C, K]` with `build`, `describe` and `coverage`, `Uncovered`, `PolicySession`, `ObjectDecisions`, `State`, `ReferenceSupport`, `PolicyException` |
| `policy/…/policy/internal/` | `Builder` (the checks of 5.7 and the tables), `Compiled` (tables per class, owner paths, `describe`), `CompiledRule` (three-valued evaluation without allocation, `explain`), `SessionImpl` and `DecisionsImpl` (slots, shared decisions, the containment check), `IdentitySet` |
| `policy-tests/` | A model modelled on the application's (`AbstractEntity`, `User`, `Admin`, a described trait, `UserInfo`, `Address`, `EMail`, `Commission`, `Gift`, `Note`, `Draft`, `Post` behind a `Ref` wrapper, a `Rulebook` with one property per rule class, `Box[T]`, …), the vocabulary `Access`, the application's sections, the conformance program `Main` with its golden files, MUnit suites |
| `policy-bench/` | B-PP6: 140 generated classes and their sections (`project/PolicyBenchModel.scala`), not aggregated, run on demand |
| `build.sbt`, `project/Checks.scala` | The four projects; `policyForbiddenApiCheck` and `policyCheck` |

The module depends on the engine and Reflection's api only. Of the API of 12.1, PP1 has what needs no facts; `managed`,
`asks`, `sharing`, facts and loaders, `Mode`, `OnMissing`, `prepare`, `condition`, `session.describe` and
`ObjectDecisions.describe` belong to PP2 and PP3. Settled in PP1 (12.1 of draft 0.5):

* `Rule[-C]` is contravariant, so a rule of a supertype of the caller fits a section; a rule of a vocabulary with
  another caller type does not compile.
* `PolicySession.root(target, model, state, owner)` and `on(target, state, owner)`; `ObjectDecisions` has `mayRead`,
  `mayWrite`, `nested`, and `mayRead`/`mayWrite` by a path of one step from the object's class or a base type of it.
* `PolicyException.problems` lists the problems one per line, the message adds the header of 5.7.
* `default(read = …, write = …)`: the write of a `default` applies only to properties that can be written; a
  `default` decides a property only where it states both accesses (F5).

## 4. Found while implementing

### 4.1 A reference wrapper that is not declared cannot be recognised

Draft 0.4 said in 5.8: "Without a `ReferenceSupport`, a step through a wrapper fails the build." The build cannot see a
wrapper that is not declared: Property resolves the step `get` of `Ref` as a member like any other (Prop. 23.3), and
the owner path `Post.author.get.id` built. At run time, reading it calls `Ref.get`, which throws on a reference that is
not loaded; the ORM's `get` would load. Both break 14.1 row 2 and 5.5 ("reading the owner is a read of the object as
it is").

**Settled**: an owner path reads stored values only. A step whose member is a `def`, a `lazy val` or a Java bean getter
fails the build, unless it is the declared dereference of a `ReferenceSupport`:

```text
rules[Post]: ownedBy(Post.author.get.id) reads Ref[User].get, a def, which computes its value; an owner path reads
stored values only, and the step through a reference wrapper is declared by a ReferenceSupport (5.5, 5.8)
```

A wrapper's `get` reaches a target that may not be loaded, so it is a computation; the rule catches every such
wrapper, and the owner paths of A-PP1 (holders, `val`s, `Option`) are unaffected. Grants are not affected: they name
one property and read nothing. Draft 0.5 states the rule in 5.5, 5.7 and 5.8.

### 4.2 Reflection builds a class's name on each call

`ClassDescriptor.name` is `id.simpleName`, computed from the symbol on every call. The first measurement of B-PP2 found
192 bytes per entered object where one object of 48 bytes was expected: the decisions object's name. The tables now
keep the name once, and a decisions object computes its type's name only for a text. Entering became four times faster
as well (from about 75 to about 15 ns). This is no defect of Reflection; a consumer on a hot path keeps the name.

### 4.3 Smaller points

* **Tables are keyed by Reflection's member**, which the engine's own and applied models share and which is equal by
  identity, not by the `LogicalProperty`. The failure F13 feared (a property of an applied model not found in the
  table of its class) cannot occur.
* **The messages for undecided properties** name the remedy that works: the declaring class's section where it has
  one (`… or a default`); the class's own section where the declaring class has none (a `default` there covers only
  its own members, so it is not offered); and both classes when neither has rules ("neither GhostPost nor Post has
  rules; GhostPost inherits those of AbstractEntity for 6 properties").
* **A path that does not resolve** arises only from a path built from names at run time (`PropertyPath.fromSteps`):
  the DSL refuses a member Reflection does not describe at compile time, through the capture protocol.
* **`explain`** shows a constant rule by its name only, and an access with neither grant nor default as "no grant and
  no default (5.4, step 3)".
* **Companion objects are described classes** too; `coverage` takes the classes a consumer binds, so the mapper passes
  its bound classes, not the registry's.

### 4.4 A-PP10 by reading

PP1 cannot build the application's policy; the application is not on Scala EE. Read instead, in `anjunar-stack`
(`38b80ce8`, as E-PP1): the nine classes that implement `OwnerProvider` (`User`, `UserInfo`, `Address`, `EMail`,
`ManagedProperty`, `BlogPost`, `BlogComment`, `BlogCommentReply`, `CourseGrant`) extend `AbstractEntity` directly, which
is not an owner provider, and no class of the main sources extends one of them. So the refusal of F11 costs the
application nothing **[V]** by reading; building its policy remains the final check when it migrates.

## 5. Acceptance (the PP1 row of 18.2)

| Criterion | Result |
|---|---|
| A-PP1, A-PP5 and A-PP6 first, as tests | Held, before anything else was built; in the conformance program (`assumptions`) and the suite |
| The pilot's four scenarios (E-P64) on the module | `pilot-model`, `pilot-view`, `pilot-write`, `pilot-failures` |
| Every failure of 5.7 as a negative test with its message | Every row except "two settings with one name", which needs `managed` (PP2); conformance `failures` and `PolicySuite` |
| The compile errors by running the compiler | `PolicyCompileSuite`: `writable` on a read-only holder, `ownedBy` not ending at `K`, the parameter outside a path, another lambda's parameter, a rule and a section of a vocabulary with another caller type |
| The application's rule classes as grants, each with a caller it admits and one it refuses (RQ11) | `rule-classes` (19 rule classes on `Rulebook`, the buyer, group and library rules on their types, for five callers on existing and new objects); the managed one in PP2 |
| Conformance identical on HotSpot, a native image and Node.js (both links), on 3.9.0 and 3.10.1 | Yes, E-PP4 |
| The scan of the class files | No violation, E-PP4 |
| B-PP1, B-PP2, B-PP6 | Measured, E-PP5 and section 7 |

The security tests of 18.4 that need no facts are in `PolicySuite`: a class without rules, a property without a grant
and an object that is not described are refused; an anonymous caller reads what is public and is the owner of
nothing; an object placed under a holder that does not hold it has no owner there, also in collections above the
linear limit (F10); a `test` on an object that does not exist yet is no without being called (F17); a caller's rule is
evaluated once per session; an exception of a rule's function leaves the call (14.1 row 2); a property may be written
and not read (F1). The tests through the mapper (F10 in J5b) and of descriptions are PP2 and J5b.

## 6. Verification (E-PP4)

| | 3.9.0 | 3.10.1 |
|---|---|---|
| `policyCheck`: JVM, `fastLinkJS`, `fullLinkJS`, native image | 13 scenarios, 365 lines, identical to the golden files | the same |
| `policyForbiddenApiCheck` | 59 class files, 0 violations | 0 violations |
| `scalaEePropertyPolicyTests/testFull` (JVM) | 44 tests passed | 44 passed |
| `scalaEePropertyPolicyTestsJS/testFull` (Node.js) | 34 tests passed | 34 passed |

The scan forbids, besides 22.4 (`java.lang.reflect` among them), Reflection's SPI and internals, the core's internal
package, `jakarta.`, `javax.`, and the packages of the mapper, the ORM, CDI, Validation and the servlet layer (18.4).

## 7. Budgets (E-PP5)

| Budget | Result |
|---|---|
| B-PP1: a decision whose rule reads the caller, the owner, the state or the object | 0 bytes over 1,000,000 decisions, also in the interpreter (`-Xint`); 10 to 12 ns each on HotSpot. The comparison with the mapper's `permitAll` is the mapper's (J5b) |
| B-PP2: entering an object | A shareable class: 0 bytes. Any other: exactly one object of 48 bytes, the containment check included, for a scalar holder and a list of up to 16 elements (`-Xint`: 48 bytes each); 14 to 38 ns |
| B-PP6: `Policy.build` for 141 types and 982 decided properties (700 declared) | Cold in a fresh JVM: sections 70 to 78 ms, the engine's models 138 to 164 ms, the build 51 to 58 ms. Warm: 1.2 to 1.7 ms with a new resolver, 0.5 ms with its models cached. Information; the comparison is the mapper's `preload` (JM B-J6) |

## 8. Assumptions and risks

* A-PP1, A-PP5, A-PP6 and A-PP4 are verified; A-PP10 by reading (4.4). A-PP2, A-PP3, A-PP7 to A-PP9 are later phases'.
* R-PP9 (a decision costs more than the mapper allows) is reduced by B-PP1 and B-PP2; B-PP5 is the mapper's.
* New, low: an application that declares a wrapper's target as a stored `val` of the wrapper could pass an owner path
  through it without a `ReferenceSupport`; reading a stored value loads nothing, so 5.5 holds, but `prepare` (PP2) would
  not know the wrapper. The ORM's `Ref` computes its target, so the rule of 4.1 applies to it.

## 9. What remains for the owner

Nothing to decide for PP1. The refinement of 4.1 is new in its form (owner paths read stored values only) and is in
draft 0.5 for him to see. The commit is his. PP2 (facts, `managed`, `prepare`) starts on his word.

## 10. How to reproduce

From PowerShell in the repository root:

```text
sbt --batch "policyForbiddenApiCheck; policyCheck; scalaEePropertyPolicyTests/testFull; scalaEePropertyPolicyTestsJS/testFull"
sbt --batch "scalaEePropertyPolicyBench/run"
```

and the same with `$env:SCALA_EE_SCALA_VERSION="3.10.1"` (after `sbt shutdown`, since the server keeps its
environment). `SCALA_EE_SKIP_NATIVE_IMAGE=1` skips the native image. `SCALA_EE_UPDATE_GOLDEN=1` writes missing golden
files.

## 11. Files

New: `policy/` (6 public and 4 internal sources), `policy-tests/` (model, vocabulary, sections, fixture, conformance
program, 13 golden files, `PolicySuite`, `PolicyCompileSuite`, `PolicyAllocationSuite`), `policy-bench/` (`Main`),
`project/PolicyBenchModel.scala`, this report, `docs/policy/evidence/E-PP4-pp1-verification.txt` and
`E-PP5-pp1-budgets.txt`. Changed: `build.sbt`, `project/Checks.scala`, `docs/policy/ARCHITECTURE.md` (draft 0.5),
`docs/policy/evidence/E-PP2-owner-decisions.md`, `CLAUDE.md`.
