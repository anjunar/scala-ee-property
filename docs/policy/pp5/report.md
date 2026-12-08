# Phase PP5 — the freeze: report

**8 December 2026 · draft 0.8 · `docs/policy/ARCHITECTURE.md` 18.2**

PP5 freezes the policy after the mapper's bridge and one adapter have run against it (R-PP10): `apiCheck` for the
module, a chapter of the guide, the budgets set. Its acceptance: every assumption verified or the design revised; every
budget of 15.2 set or declared information; what the owner accepted marked **[D]**. Evidence: E-PP11
(`../evidence/E-PP11-pp5-freeze.txt`).

## 1. What the owner decided

On 8 December 2026 the coordinator put the ORM's twelve open points to the owner, among them two of this document's;
he answered "alles wie empfohlen" (ORM 14.2, its E-O22; E-PP11 here):

* **Point 5:** Q-PP5, Q-PP7, Q-PP8, Q-PP9, Q-PP10 and Q-PP12 as built: `OnMissing.Fail` the default with `Deny` and
  `Load` as settings; no rules by route; the glue's links for settings, never the policy's; no CDI module of the
  policy's own; no Scala Native row; the names as published.
* **Point 6:** B-PP1 to B-PP4 as proposed in 15.2.
* **Point 4:** the policy module may follow the family's first joint release, which answers Q-PP6 as recommended.

## 2. `apiCheck`

The policy and its kit are in Property's `apiCheck` (MiMa and TASTy-MiMa), like the core, the path artifact, the
engine and the JavaFX bridge: each against itself, and each against the release `SCALA_EE_API_BASELINE` names, from
its first one on (`apiBaselineSettings` on both JVM rows). What is not API is written in `api-check/exclusions.txt`:
the package `policy.internal` and the members that are `private[policy]` (a fourth `private-package` line and a second
`exclude` line). The public inline operators of `PolicyDsl` reference `Grants`, `PathCapture` and the vocabulary's
rules only, which are API, so no `api` rule is needed.

One finding: the kit's jar holds the descriptors Reflection's plug-in generates for its model (`…$$Reflection`) without
the TASTy files their class files name, and a generated module class; MiMa fails on the first and counts the second
missing, since the "itself" rows read the compiler's classes only. Neither is API. Since PP5 the policy's own jar holds
the same for its two described traits. The release comparison unpacks both jars without them (`build.sbt`, the
`apiCheck` task). The mapper found the same for its own release comparison
(its commit `b0090c8`); that Reflection packs class files without the TASTy files they name is Reflection's to know of.

Result against the local 1.0.0-SNAPSHOT as baseline: `policy-itself`, `policy-testkit-itself`, `policy-release`,
`policy-testkit-release` each 0 problems for both tools; the self-test finds its three problems per tool; the result is
PASS. The baseline is a snapshot of the same tree, so the comparison shows that the check runs, not that the API kept;
the freeze is in force with the first published release, as for the core (Property 21).

## 3. Assumptions

| Id | State |
|---|---|
| A-PP1, A-PP4 to A-PP6, A-PP8, A-PP10 | Verified in PP1 to PP3, unchanged |
| A-PP2 | **[V]** J5b (JM A-J11) |
| A-PP3 | **Failed as built and revised**: the policy describes `PolicySession` and `ObjectDecisions`; then **[V]** on the JVM (PP4 report 3) |
| A-PP7 | **[V]** for the ORM's SQL with principals as an array column. JPA criteria are the application's adapter's, if its backend moves before the ORM (JM Q-J5); the kit is its acceptance |
| A-PP9 | **[V]** for the ORM's `Ref`; for Hibernate entities it stays a rule for the application's own sections (foreign keys the entity holds) |

## 4. Budgets

| | Set |
|---|---|
| B-PP1 | **[D]** 0 bytes per decision whatever its rule reads among the caller, the owner, the state, the object and a loaded sharing, checked in the interpreter. Time information |
| B-PP2 | **[D]** 0 bytes for entering an object of a shareable class, one object otherwise |
| B-PP3 | **[D]** One loader call per fact with open questions, none where no rule on the way reads a fact |
| B-PP4 | **[D]** `prepare` below the walk it precedes; measured against the suite's stand-in for the mapper's `write` (0.56 to 0.71 in PP2). J5b did not measure it against the mapper's `write` itself, which stays to be done when the application's page is written through the bridge |
| B-PP5 | Information. J5b measured B-J2 with `permitAll`, not the bridge against it |
| B-PP6, B-PP7 | Information, as declared |

## 5. Risks after the freeze

* R-PP1: the remaining part, "an adapter passing the kit against its database", is done for the ORM. Owner paths
  through an unloaded reference stay the 5.8 rule; the ORM's recommended path is the reference's own id.
* R-PP10: the API is frozen after the bridge and an adapter ran against it. It changed once in PP4/PP5, additively:
  the two traits are described.

## 6. Changed files

Property, under the coordinator's scope for this phase: `policy/…/Policy.scala` (`@reflect` on the two traits),
`docs/policy/`, and the policy's part of the build: `build.sbt` (Reflection's plug-in on `policy/`, both modules in
`apiCheck` with their baseline) and `api-check/exclusions.txt` (the policy's lines).
