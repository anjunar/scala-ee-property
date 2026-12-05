# Phase 5 report: toward 1.0

Phase 5 of `docs/ARCHITECTURE.md` section 20: the benchmarks of 17.4 completed and the budgets of 17.3 decided, the API
frozen with MiMa and TASTy-MiMa, continuous integration, documentation. Publishing is the owner's. Date: 2026-12-04.
Machine and tools as in phases 1 to 4: the owner's Windows 11 machine (Intel i7-14700KF), Oracle GraalVM 25.3.4.1
(JDK 25.0.4.1), sbt 2.1.2, Scala 3.9.0 (and 3.10.1 as the Next axis), Scala.js 1.23.0 on Node.js 26.4.0, Scala
Native 0.5 with LLVM 23.1.6, MUnit 1.2.0, JMH 1.37; Scala EE Reflection 0.1.0-SNAPSHOT as republished in `~/.ivy2/local`
on 2026-12-04 from its master at 0edbb13, consumed read-only.

The phase ran under the owner's delegation of 2026-12-03 (E-P25). The decisions it needed, Q-P42 to Q-P49, were taken
as recommended and are named here (section 8) so that the owner can revisit them. Section references are to the
architecture document; ids as there.

## 1. Summary

Phase 5 brings the framework to 1.0, up to what needs the owner: the repository, the first CI run and publishing.

* **Budgets.** Every budget of 17.3 is met on HotSpot C2 (E-P47), B-P12 with the allowance that phase 1 proposed. The
  paired run that phase 1 asked for puts B-P2 at 3.80 ns and a bound write at 9.52 ns against 4.95 ns for the pair of
  plain writes (E-P48): 4.6 ns above the pair, as in phase 1, and within phase 1's 5 ns (9.95 ns). Q-P49 had compared
  the write with twice the pair, four plain writes, and dropped the allowance; the review of this phase found the error,
  and Q-P55 restores it (section 12). A native image built with profile-guided optimisation stayed within twice the
  value of every time budget in one run of the plain harness, which is information, not budget evidence (E-P50,
  Q-P55). The budgets are decided as written, B-P12 with the allowance (Q-P49, Q-P55). The scalar properties of
  `scalajs-ui`, ported to the JVM as 17.4's comparison baseline, take 2.3 to 8 times as long for an effective write and
  allocate 176 to 392 B where the core allocates nothing. Two observations without a budget: Q-P41's search costs a short list replaced wholesale 6 to 8 µs (258 ns
  before Q-P41), and the diamond scenario takes 233 to 256 µs against 174 µs in phase 1, cause unknown.
* **API.** `apiCheck` runs MiMa and TASTy-MiMa on a self-test, on the core and the engine against themselves, and
  against the last release once there is one. Three rules say what is not API; a fourth keeps checked the internal
  members that the inline `Property.batch` compiles into every caller, which the review found unchecked (section 12).
  A baseline test shows each rule at work (E-P42, E-P43, E-P55). From 1.0 on, no binary or TASTy break within a major
  version (Q-P48); the release is compared on the Scala version it is built with, 3.9.0.
* **CI.** A workflow for Linux and Windows and both Scala versions runs every check, test and the API check. It has
  not run: the repository has no remote. The review found two errors that would have failed it at once, a short commit
  id for Reflection's checkout and the Windows runner's old LLVM; both are fixed (section 12).
* **Documentation.** A user guide (`docs/guide.md`) whose examples are tests.
* **Reviews and Reflection.** The findings of the independent reviews of phases 3 and 4 are resolved (E-P44, E-P46;
  Q-P42 to Q-P47), and everything is verified against Reflection's snapshot of 2026-12-04 (E-P45).
* **Verification.** Every check and test passes on Scala 3.9.0 and 3.10.1 on Windows (E-P49). The 3.10.1 run found
  that the inline `Property.batch` made every caller's build warn (E235), fatal under `-Werror`; it no longer does
  (section 9).
* **Review.** An independent review of this phase found 1 blocker, 4 major, 2 minor and 4 informational findings.
  Each was checked here and is resolved; the API check runs again on both Scala versions (section 12, E-P55).

## 2. What phase 5 delivered

| Part | Where | What |
|---|---|---|
| Budgets | `benchmarks/`, `docs/evidence/E-P47-jmh-phase5.txt`, `E-P48-jmh-paired.txt`, `E-P50-plain-harness.txt` | Every JMH benchmark of phases 1 and 2 again, on the code as it is now (after Q-P41, Q-P47 and the review fixes); two new shapes of B-P7 from the phase 4 review; the form scenario and the `scalajs-ui` baseline of 17.4; a longer paired run for B-P2 and B-P12; the plain harness on the JVM (with and without an AOT cache), in a native image (with and without profile-guided optimisation) and on Node.js. The budgets decided as written (Q-P49; section 4) |
| API check | `project/ApiCheck.scala`, `api-check/` (`tool/`, `fixtures/`, `exclusions.txt`), `spikes/tasty-mima/`, `spikes/api-baseline/` | The root task `apiCheck`: MiMa and TASTy-MiMa on a self-test, on the core and the engine against themselves, and against the release `SCALA_EE_API_BASELINE` names. TASTy-MiMa has no sbt 2 plug-in, so a program runs both tools in its own JVM (E-P42). Three rules say what is not API, a fourth what stays API although its package is not (E-P43, E-P55; section 5) |
| Continuous integration | `.github/workflows/ci.yml` | Linux and Windows, Scala 3.9.0 and 3.10.1: every test, scan and conformance check, the Scala Native link check and `apiCheck`, one sbt invocation per check; Reflection built from source at the commit the local snapshot came from; on Windows a current LLVM, as in Reflection's workflow. Not run yet: the repository has no remote (section 11) |
| Compatibility | `build.sbt` | `versionScheme := early-semver` (Q-P48) |
| Documentation | `docs/guide.md`, `README.md` | A user guide for the core and the engine whose examples are tests (`GuideSuite` on the JVM and Node.js, `GuideResolutionSuite` for the engine) |
| Phase 3 review | `docs/phase3/report.md`, section 10; E-P44 | Twelve findings resolved, four decisions (Q-P42 to Q-P45) |
| Phase 4 review | `docs/phase4/report.md`, section 10; E-P46 | Seven findings resolved, two decisions (Q-P46, Q-P47) |
| Reflection's new snapshot | E-P45 | Everything verified against it; the build lines of E-P37 removed; CI pins the commit it came from |

## 3. Acceptance criterion (section 21, phase 5)

| Criterion | Result | Evidence |
|---|---|---|
| All budgets met or re-based by the owner | **met**, B-P12 re-based under the delegation: B-P1 to B-P13 on HotSpot C2, B-P2 and B-P12 also in a paired run, B-P12 with phase 1's allowance of 5 ns (9.52 against 9.95 ns). Decided under the delegation (Q-P49, Q-P55); the owner may revisit it. The native image is reported: E-P50 is information, not budget evidence | E-P47, E-P48 |
| API frozen | **in place**: `apiCheck` fails on the binary and TASTy breaks that MiMa and TASTy-MiMa report for the public API against a baseline, including the internal members that the inline `Property.batch` compiles into its callers; it cannot see a change of behaviour. The freeze takes effect with the first release, when the owner sets `SCALA_EE_API_BASELINE` to it | E-P43, E-P55 |
| MiMa and TASTy-MiMa in CI | **in place, not run**: the workflow's step "API check" runs `apiCheck` on both operating systems and both Scala versions and compares with the release on the 3.9.0 rows, the version the release is built with | `.github/workflows/ci.yml`, E-P55 |
| CI green on Linux and Windows for every platform row | **open, the owner's**: the repository has no remote, so the workflow has not run. Locally on Windows every row is green on both Scala versions: JVM, Node.js (`fastLinkJS`, `fullLinkJS`), native image, Scala Native link check | E-P45, E-P46, E-P49 |

## 4. Budgets (17.3)

**How.** JMH 1.37 on HotSpot C2 (`-XX:-UseJVMCICompiler`) with the allocation profiler, the forks at high priority on
the performance cores, as in phases 1 and 2. E-P47 runs every benchmark of `benchmarks/`, two forks of five
one-second iterations after five of warm-up. E-P48 repeats B-P2 and B-P12 with their baselines in the same run, five
forks of ten iterations after ten of warm-up: the paired measurement that phase 1 asked for before the budgets are
decided (17.3), since phase 1's shorter repeat (E-P24) had run both the baselines and the operations slower. Times are
medians. "0 B" means what phase 1 identified as the harness's own allocation, about 7 KB per one-second iteration
whatever the operation does: up to 0.13 B per operation for the slower benchmarks (the unchanged `setAll` of 10,000,
the fan-out of 1,000). The diamond graph's mean of 43 B per write is the same, 1.6 B per write, plus the `@TearDown`'s
`println` in each fork's last iteration (202 and 213 B), exactly as in phase 1.

| Budget | Measured | Verdict |
|---|---|---|
| B-P1 `get` on a source: within 1 ns of a field read, 0 B | 0.77 ns against 0.31 ns; 0 B | **met** |
| B-P2 unobserved `set`: ≤ 5 ns, 0 B | effective 3.80 ns (E-P48; 4.81 ns in E-P47, whose error is ±1.68 ns), suppressed 0.68 ns; 0 B. A field write: 0.83 ns | **met** |
| B-P3 `set` with one listener: ≤ 40 ns plus the listener, 0 B | 17.5 ns, the listener included; 0 B | **met** |
| B-P4 a write in a batch of 1,000 observed: ≤ 60 ns plus listeners, 0 B | 14.5 ns per write, delivery included; 0 B | **met** |
| B-P5 a hot re-evaluation: ≤ 50 ns plus the body, 0 B | 23.2 ns, the body (1.1 ns alone) included; 0 B. Cold: 10.4 ns | **met** |
| B-P6 a list mutation: one step and the copy; O(k), O(n) only where the operation is | `add` + `removeAt(last)` 52.5 to 52.8 ns and 272 B at n = 10, 1,000, 100,000; `list(i) = x` 29.5 ns, 176 B; `addAll` of 3 + `removeRange` 68 ns, 240 B; insertion and removal in the middle 81 ns, 284 ns, 5.08 µs (the array copy), 272 B | **met**: constant in n, O(n) only in the middle |
| B-P7 `setAll` of n: O(n) time and allocation | see below | **met**: no shape grows faster than n |
| B-P8 register and close with l present: O(l) | scalar 7.8, 23.1, 76.7, 737 ns for l = 0, 10, 100, 1,000; list 10.1, 23.1, 75.9, 1,040 ns (±481 ns); 64, 160, 880, 8,080 B | **met**: linear |
| B-P9 a cold, unchanged derived value: no body, 0 B | 3.54 ns; a chain of 10, 30.5 ns; 0 B | **met** |
| B-P10 marking: O(1) per valid hot dependent; an invalid one stops | already invalid: 5.65, 5.66, 6.26 ns for k = 10, 100, 1,000; a fan-out of k valid dependents: 163 ns, 1.68 µs, 18.0 µs | **met** |
| B-P11 a set or map mutation: O(1) amortised plus one entry; the fold O(entries) | set `add` + `remove` 58.3 and 59.9 ns, 216 B at n = 10, 10,000; map replacement 29.5 and 31.5 ns, 128 B; `put` + `remove` 61.9 and 60.6 ns, 280 B; a batch of 200, one fold: 6.71 and 6.45 µs (32 to 34 ns per operation), 29.8 KB | **met** |
| B-P12 a bidirectionally bound write: ≤ twice a plain `set` plus the conversion, plus 5 ns (Q-P55) | 9.52 ns against the pair of plain writes, 4.95 ns, plus 5 ns = 9.95 ns (E-P48; 9.51 against 4.93 + 5 = 9.93 ns in E-P47); with a conversion 10.03 ns; an observed pair with a listener on each side 27.1 ns; 0 B | **met** with phase 1's allowance (margin 4 %); without it missed by 4.6 ns, as in phase 1 |
| B-P13 `get` on a cold bound property: the source's `get` plus ≤ 5 ns | 1.70 ns against 0.64 ns; bound to a computed value 4.74 ns against 3.56 ns | **met** |

**B-P7 in detail.** Phase 4 made `setAll` compute a minimal diff within 64 edits (Q-P41), and the phase 4 review asked
for two more shapes (a short list replaced wholesale under a user `Equality`, and 64 insertions spread over the list):

| Shape | n = 100 | n = 10,000 | Phase 2 (E-P31), n = 100 and 10,000 |
|---|---|---|---|
| the middle third replaced | 6.49 µs, 19.6 KB | 33.9 µs, 33.0 KB | 258 ns, 568 B; 28.4 µs, 14.0 KB |
| reversed, with `netRemoved` and `netInserted` read | 17.3 µs, 49.6 KB | 738 µs, 3.24 MB | 5.81 µs, 30.5 KB; 722 µs, 3.22 MB |
| two elements changed | 0.69 µs, 1.8 KB | 21.1 µs, 1.8 KB | not measured |
| the same elements (no change) | 76 ns, 0 B | 17.2 µs, 0 B | 70.6 ns; 9.39 µs; 0 B |
| a wholesale replacement, user `Equality` | 8.27 µs, 19.6 KB | 34.6 µs, 59.2 KB | not measured |
| 64 insertions spread over the list | 22.3 µs, 30.0 KB | 63.2 µs, 30.0 KB | not measured |

Each shape stays within O(n). The price of Q-P41 is the constant of the search, as 7.4 states: a short list whose
middle cannot be matched within 64 edits pays the search to the limit, about 6 to 8 µs and 20 KB, where phase 2's
prefix/suffix rule paid 258 ns; a long list pays it once and hardly notices (33.9 µs against 28.4 µs). The unchanged
case of 10,000 elements takes 17.2 µs against 9.39 µs in phase 2 and still allocates nothing; its scan is the same
comparison of prefix and suffix, and the cause of the difference was not investigated. Neither is a budget question.

**Scenarios of 17.4 (information).**

| Scenario | Measured |
|---|---|
| A form of 50 fields bound bidirectionally, merged in one batch (new in phase 5, `FormMerge`) | 1.01 µs per merge, 50 bound writes and 50 renderer calls: about 20 ns per field; 0 B |
| A list of 10,000 rows, 1,000 random mutations in batches, a mirror listener | 606 µs, 75.8 KB (612 µs in E-P31) |
| The 60 Hz loop: 1,000 observed properties written per tick in a batch (B-P4) | 14.5 µs per tick, 0.09 % of a 16.7 ms frame; 0 B |
| The diamond-heavy graph of 10,000 computed values, one source written | 233 µs (E-P47), 256 µs in a repeat with four forks; 174 µs in E-P18 |

The diamond graph varies more between forks than within one: 209 to 356 µs per fork in the repeat, 231 to 244 µs in
E-P47, 166 to 197 µs in phase 1 (per fork values in E-P47). It is slower than in phase 1, while the operations it
consists of are not: B-P5 hot 23.2 against 26.1 ns, B-P10 fan-out unchanged, B-P9 unchanged. It has no budget; the
difference is recorded, not explained, and the repository has no history to bisect it.

**The comparison baseline of 17.4.** The scalar properties of `scalajs-ui` as they are (`ui/core/state` at 65e5fa3),
ported to the JVM unchanged but for names (`benchmarks/…/bench/reference/UiState.scala`), in the same shapes (E-P47,
second run). Information, not budgeted; their semantics differ (nested synchronous notification, no batch, no
derived values):

| Operation | Core | `scalajs-ui` |
|---|---|---|
| `get` | 0.77 ns, 0 B | 0.39 ns, 0 B |
| unobserved `set`, effective | 3.80 ns, 0 B | 19.1 ns, 176 B |
| unobserved `set`, suppressed | 0.68 ns, 0 B | 0.39 ns, 0 B |
| `set` with one listener | 17.5 ns, 0 B | 40.0 ns, 288 B |
| a bidirectionally bound write | 9.52 ns, 0 B | 75.9 ns, 392 B |

The old property's effective write builds a propagation context (a `DynamicVariable` and a `HashSet`) and a copy of
its listeners each time; the core keeps its context per thread and allocates nothing. Its `get` is a plain field
read; the core's goes through the node, 0.4 ns more, within B-P1.

**Other platforms (E-P50, information).** JMH reaches neither a native image nor Scala.js, so phase 1's plain harness
runs the operations in every configuration of 17.4. Its numbers compare configurations only roughly: one shared loop
and lambda call serve every row, so a row depends on the profile the compiler collected before it, and rows vary
between runs by up to a factor of two (compare E-P19, E-P32 and E-P50). Nanoseconds per operation, medians:

| Operation | JVM, Graal JIT | JVM, C2 | C2, AOT cache | native image | native image, PGO | Node.js |
|---|---:|---:|---:|---:|---:|---:|
| field read (baseline) | 0.40 | 0.49 | 0.50 | 1.57 | 1.79 | 2.64 |
| B-P1 `get` | 0.74 | 0.82 | 0.72 | 1.61 | 1.14 | 2.11 |
| field write (baseline) | 0.92 | 1.30 | 8.31 | 1.41 | 1.93 | 1.06 |
| B-P2 unobserved `set`, effective | 3.50 | 5.50 | 30.88 | 5.84 | 4.14 | 6.79 |
| B-P2 unobserved `set`, suppressed | 0.54 | 1.48 | 5.03 | 1.14 | 1.84 | 3.62 |
| B-P3 `set` with one listener | 18.5 | 26.7 | 104.2 | 36.7 | 30.3 | 30.8 |
| B-P4 per write, batch of 1,000 | 13.5 | 19.6 | 62.0 | 42.3 | 24.9 | 29.9 |
| B-P5 a write re-evaluating a hot computed value | 29.1 | 35.3 | 36.8 | 79.2 | 53.8 | 150.4 |
| B-P9 cold computed, unchanged | 4.38 | 4.73 | 4.88 | 8.97 | 5.49 | 16.89 |
| B-P12 a bound write | 14.7 | 19.7 | 16.6 | 29.7 | 16.1 | 68.3 |
| B-P13 cold bound `get` | 3.12 | 2.69 | 2.68 | 3.77 | 3.19 | 12.55 |
| B-P6 list `add` + `removeAt(last)` | 96 | 51 | 51 | 275 | 75 | 429 |
| B-P7 `setAll` of 100, middle third | 17,807 | 21,983 | 7,573 | 21,646 | 16,646 | 41,765 |
| B-P8 register and close, 10 present | 29 | 28 | 27 | 31 | 27 | 135 |
| B-P11 set `add` + `remove` | 107 | 61 | 67 | 113 | 65 | 221 |
| B-P11 map replacement | 73 | 38 | 38 | 69 | 39 | 185 |

* **Native image.** Without a profile (optimisation level 2) it takes 1.0 to 3.1 times the JVM's time; with
  profile-guided optimisation (Oracle GraalVM, level 3) 0.5 to 1.9 times, except the suppressed write (1.84 against
  0.54 ns). Read against twice the value of each time budget (B-P1 to B-P5, B-P12, B-P13; phase 1's reading of 17.3's
  "twice as long"), with B-P12 as Q-P55 states it, the image with a profile stays within every bound in this run,
  B-P12 at 16.1 ns against twice 13.3 ns (twice its own plain `set` of 4.14 ns, plus 5 ns). Without a profile B-P12
  took 29.7 ns here (against twice 16.7 ns), 39 and 43 ns in phases 1 and 2. This is information, not budget evidence
  (Q-P55; review F6): one run of a harness whose rows vary between runs by up to a factor of two, B-P12's own rounds
  reaching 24.2 ns; a profile recorded by running the same harness that was then measured, the best case for exactly
  that loop; no allocation measured; and the complexity budgets B-P6 to B-P11 have no value to double.
* **AOT cache** (JDK 25, `-XX:AOTCache`). The cache is used: 1,312 of 1,380 classes come from it. With it the first
  rows of the harness are much slower (B-P2 30.9 against 5.5 ns, B-P3 104 against 27 ns, the field write 8.3 against
  1.3 ns); the later rows match the run without the cache. A possible cause is that JDK 25 keeps method profiles in the
  cache, so that the shared loop starts with the training run's profile, which saw every operation; it was not tested
  (review F7). If it holds, it is a property of AOT caches, not of this harness alone: an application whose training
  run differs from its production load would see the same. What was shown is only that the operations measured with
  the cache were slower in this harness. Oracle GraalVM's launcher enables JVMCI even for C2, and the JVM reports that
  this disables its optimised module handling.
* **`setAll` of 100** takes 7.6 to 22 µs here against 6.5 µs in JMH: the search of Q-P41 is the row most sensitive to
  the shared loop's profile (its rounds vary from 7 to 53 µs).
* **Node.js** is reported, not budgeted. It takes 1.7 to 6.7 times the JVM's time (Graal JIT), the suppressed write the
  most (3.62 against 0.54 ns); `setAll` of 100, 42 µs.

**The decision (Q-P49 and Q-P55, under the delegation).** The budgets of 17.3 are confirmed as written and become [D],
B-P12 with phase 1's allowance:

1. B-P1 to B-P11 and B-P13 stand unchanged. Every one is met on HotSpot C2 (E-P47, E-P48).
2. B-P12 reads "≤ twice a plain `set` plus the conversion, plus 5 ns for the context access of the implicit batch",
   where "twice a plain `set`" is the measured pair of two unobserved `set`s, as phase 1 proposed (Q-P55). The bound
   write meets it, 9.52 against 9.95 ns, a margin of 4 %; a later miss reopens the question, it does not change the
   rule silently.
3. The budgets are HotSpot's, measured with JMH on the reference machine before a release. CI does not run them:
   shared runners measure their neighbours.
4. "A native image may take up to twice as long" means twice the value of a time budget (B-P1 to B-P5, B-P12,
   B-P13), as phase 1 proposed, for a native image built with profile-guided optimisation. That is not yet shown: the
   plain harness is information, not budget evidence, and the rule becomes a release criterion once it is measured as
   budget evidence, with several process runs, a profile trained on another workload than the one measured, and
   allocation measured (Q-P55). A native image without a profile, a JVM with an AOT cache and Node.js are reported,
   not budgeted.

Items 2 and 4 as first recorded under Q-P49 compared B-P12 with twice the measured pair, four plain writes (9.90 ns),
dropped the allowance, and called the native image's run budget evidence. The review of this phase found both (F3,
F6); Q-P55 corrects them (section 12). The alternative to item 4 was to budget the native image without a profile.
That would budget the configuration whose ratio to HotSpot varies most between runs (B-P5: 2.0, 3.9 and 2.7 times in
E-P19, E-P32 and E-P50).

## 5. The API check

**What runs.** `apiCheck` (root task, `project/ApiCheck.scala`) starts `api-check/tool` (`ApiCheckMain`) in its own JVM
three times or more:

1. **Self-test.** Two versions of a fixture (`api-check/fixtures/v1`, `v2`) that differ by a removed method, a changed
   result type and a new abstract method of a sealed trait. Each tool must report at least one problem; both report
   three. This shows that the tools ran and read the files at all.
2. **The API against itself.** The core and the engine against their own classes: no problem, which shows that both
   tools read the class files and the TASTy of this Scala version (MiMa 1.2.1 and TASTy-MiMa 1.4.1 with tasty-query
   1.10.0, which reads Scala 3.9 and 3.10; E-P42).
3. **The API against the baseline**, if `SCALA_EE_API_BASELINE` names a release (MiMa's plug-in resolves it,
   `mimaPreviousArtifacts`) and the build runs on the Scala version releases are built with, 3.9.0: no problem
   allowed. Before 1.0 there is none, and the summary says so; on 3.10.1 the summary says that the release is not
   compared.

**What is not API** (`api-check/exclusions.txt`, three rules), and **what stays API although its package is not** (a
fourth):

* the core's `internal` package, whose classes are public to both tools (`exclude …internal\..*`);
* `private[property]` members, which MiMa recognises by itself from their Scala visibility, and which TASTy-MiMa needs
  to be told about: the core's and the engine's packages are artifact-private (`private-package`);
* but not the members that public `inline` code compiles into its callers. `Property.batch` expands into calls of
  the object `Context`'s `current` and of `enterBatch`, `exitBatch` and `failedInBatch`, so a change to them
  breaks every library and application compiled against an earlier release that calls `batch`: `NoSuchMethodError`
  on the JVM, a link error on Scala.js. The rule `api …Context…` keeps them checked (`ApiCheckMain --api`; review
  F1). `batch` is the only `inline` member of the public API; a new one needs its own `api` rule.

A baseline test in a copy of the repository shows each rule at work (E-P43, E-P55,
`spikes/api-baseline/baseline-test.ps1`). The baseline is the core with two extra `private[property]` members, one in
the class `Property` and one in the trait `Observable`, published to a file repository of the copy. The new core lacks
them, and has a changed internal method (`Context.reset`) and a changed `private[property]` method of the internal
package (`Tracker.end`):

| Run | MiMa | TASTy-MiMa | Result |
|---|---|---|---|
| A. no rule | `Context.reset` | all four changes | FAIL, as it must |
| B. the three rules | `Context.reset` excluded | `Context.reset` excluded | PASS |
| C. as B, `Property.modify` removed | `modify` | `modify` | FAIL, as it must |
| D. as B, `Context.exitBatch(outermost)` with a defaulted second parameter (source-compatible) | `exitBatch` | `exitBatch` | FAIL, as it must (F1) |
| E. as B, the new core compiled with Scala 3.10.1 | not compared | not compared | PASS; the summary says the release is not compared on 3.10.1 (F4) |
| F. as B, `Context.current` renamed | `current` of the object `Context` | `Context.current` | FAIL, as it must (F1) |

Earlier drafts of the rules also excluded the `node` accessors and the tracker's methods by name; run A shows that
neither tool needs that (and the tracker is in the internal package anyway), so those rules were removed. Runs D to F
were added after the review. Before it, the rules were three and the report called them "exactly what is needed":
with them run D passed, and the review's user program, compiled against the baseline, failed against the new core with
`NoSuchMethodError: Context.exitBatch(boolean)`.

**Scope.** The JVM rows are compared. The Scala.js artifacts are built from the same sources, so their API is the
same; their IR is not compared. The resolution engine is compared like the core: its public API is everything outside
`private[resolution]`. The release is built with Scala 3.9.0 and compared on that axis only
(`ApiCheck.releaseScalaVersion`): Scala 3.10 writes other Java generic signatures for the same declarations
(`Function1<T, Boolean>` for `Function1<T, Object>` in `removeIf`), which MiMa reports as
`IncompatibleSignatureProblem` without any change to the source, nine of them in the review's run R3 (F4).
`SCALA_EE_API_BASELINE` and `SCALA_EE_SCALA_VERSION` are read when sbt starts; a thin-client server keeps the values
it started with, so `sbt --client shutdown` comes first (F11).

## 6. The reviews of phases 3 and 4

Both reviews ran as nested sessions (Opus 5.5) from the brief and the documents only, in copies of the repository.
Their findings, reproductions and resolutions are in the phase reports' sections 10.

* **Phase 3** (resolution engine): 1 major, 7 minor and 4 informational findings, all resolved (E-P44). The major one:
  an annotated holder type (`Property[Int] @unchecked`) was plain and read-only, because the snapshot of 2026-12-03
  reported annotated types as `Unsupported`. The engine now looks through `Type.Annotated` recursively. The snapshot
  of 2026-12-04 reports `Type.Annotated`, so the member is now a writable scalar (E-P45). Four decisions: Q-P42
  (wildcard holders are read-only), Q-P43 (`resolve[Box[Int]]` gives the applied type's model), Q-P44 (a `var`
  holder is stable and marked *replaceable*), Q-P45 (`LogicalProperty.visibility`; the mapper leaves non-public
  members out).
* **Phase 4** (pilots and `setAll`): no blocker and no major error; 3 minor and 4 informational findings, all
  resolved (E-P46). The review's randomised oracle for `setAll` is kept (`spikes/setall-oracle/`). Two decisions:
  Q-P46 (a refresh skips the tracking of the properties it writes only) and Q-P47 (an `Equality` must be a function
  of its arguments; `setAll` stays correct if it is not). The core's `setAll` no longer searches when no script
  within the limit can exist.

## 7. Scala EE Reflection's new snapshot

Reflection's snapshot in `~/.ivy2/local` was republished on 2026-12-04 between 17:21 and 17:24, from Reflection's own
checkout (master 0edbb13, clean tree), not from this project. It is ABI 4 and reports annotated types as
`Type.Annotated`. Against it, everything was verified again (E-P45):

* every check and test passes; the only changed lines are those of the annotated members (A-P7 holds);
* its plug-in puts the runtime on `Compile` for Scala.js, so the two build lines of E-P37 are removed (RR-P1 met
  without a workaround);
* the CI workflow builds Reflection from source at `REFLECTION_REF`, the commit the verified snapshot came from, in
  full (`0edbb130ac086d465f7270d74bb180f1a2371870`): `actions/checkout` takes only a full commit id as a commit
  (review F2).

## 8. Decisions under the delegation

| Id | Decision | Where |
|---|---|---|
| Q-P42 | A writable holder type with a wildcard argument is read-only | 12.3, 12.4; phase 3 review F3 |
| Q-P43 | `resolve[T]` for an applied type gives its own model, member types substituted, cached per applied type | 12.3, 12.4; F4 |
| Q-P44 | A `var` holder stays stable; its reason marks it replaceable | 12.3, 12.4; F6 |
| Q-P45 | `LogicalProperty.visibility`; `describe` prints a non-public visibility; the mapper's default leaves non-public members out | 12.3, 13.4; F7 |
| Q-P46 | A refresh skips and resets the tracking of the properties it writes only | 14.2; phase 4 review F1 |
| Q-P47 | An `Equality` is a function of its arguments; `setAll` treats a zero-edit diff of differing middles as one hunk | 6.2, 7.4; F5 |
| Q-P48 | Early semantic versioning: from 1.0 on, no binary or TASTy break of the public API within a major version, checked by `apiCheck` against the last release | 3.4, 21 |
| Q-P49 | The budgets of 17.3 confirmed as written; budgets are HotSpot's, measured with JMH before a release, not in CI; a native image built with profile-guided optimisation may take twice a budget's value; a native image without a profile and a JVM with an AOT cache are reported, not budgeted. Its B-P12 and native-image parts are corrected by Q-P55 | 17.3; section 4 |
| Q-P55 | After the review: B-P12 keeps phase 1's allowance of 5 ns against the measured pair of plain writes (met, 9.52 against 9.95 ns); the native image's factor of two applies to the time budgets and is not yet shown, E-P50 is information | 17.3; sections 4 and 12; F3, F6 |

## 9. Verification

* **Checks and tests** on Scala 3.9.0, after every change of this phase (E-P45, E-P46) and on the final tree (E-P49):
  the forbidden-API scans (the core's; the engine's, which now also forbids Reflection's SPI and internals), the
  core's conformance check (90 scenarios) on the JVM, Node.js (`fastLinkJS`, `fullLinkJS`) and a native image, the
  Scala Native link check, the engine's (13 scenarios) and the pilots' (20 scenarios) conformance checks on the same
  four targets, `apiCheck`, and 214 tests: the core's 69 (JVM) and 58 (Node.js), the engine's 43 and 38, the pilots'
  4 and 2. None failed.
* **Scala Next.** The same on Scala 3.10.1 on the final tree (E-P49): every check passes with the same logs, and the
  tests pass (the core's 67 and 56: the LTS-only `ClosedHierarchyCompileSuite` is left out, E-P20).
* **Found by the 3.10.1 run: a warning in every caller's build.** Scala 3.10 warns about `case t: Throwable` (E235).
  Phases 1 and 2 left the warnings of the core's own deliberate catches visible (8.7). But `Property.batch` is
  `inline`, so its catch is compiled into the caller: a user's build on 3.10 warned at every `batch`, and with
  `-Werror` it would fail. A spike shows it with the library compiled on its own, as a user sees the core
  (`spikes/e235-inline-catch/`, E-P49): the typed catch warns at the caller; `@nowarn("id=E235")` silences 3.10 only
  on the expression, not on the method, and is itself a warning on 3.9 ("Unknown error message number"); an untyped
  `case t =>` warns nowhere and compiles to the same bytecode. `batch` now catches with `case t =>`, with a comment
  saying why. The final run is on that tree: no `batch` call site warns any more. The warnings that remain on 3.10
  are the core's own catches in its own build and the test programs' catches.

## 10. Assumptions and risks

| Id | State after phase 5 |
|---|---|
| A-P3 | **Verified** on HotSpot for every budget (E-P47, E-P48), B-P12 with phase 1's allowance (Q-P55); phase 1's misses of B-P2 and B-P12 in its shorter repeat (E-P24) do not recur in the paired run. A native image with a profile stayed within twice the value of every time budget in one run of the plain harness, which is information, not budget evidence (E-P50) |
| A-P7 | Verified again against Reflection's snapshot of 2026-12-04 (ABI 4): only the annotated members changed, as the snapshot's new `Type.Annotated` intends (E-P45) |
| R-P1 | The ORM pilot now shows the flag failing from a listener as well as inside a batch (E-P46) |

## 11. What remains for the owner

* **Publishing.** Nothing is published. A release needs the version (1.0.0), publishing metadata that only the owner
  can give (licence, SCM, developers) and the credentials of the target repository. After it, `SCALA_EE_API_BASELINE`
  is set to the release in the workflow, and the freeze is in force; the release is compared on the 3.9.0 rows.
* **The repository and CI.** The owner creates the repository and its remote; the workflow's first run will show what
  is unverified: the runners themselves, and the Windows runner's LLVM for Scala Native, which the workflow upgrades
  before use (`choco upgrade llvm`), as Reflection's workflow does since its runs found the runner's own LLVM too old
  for the Visual Studio headers (review F5). Reflection is not published to a repository a runner can reach, so the
  workflow builds it from source at `REFLECTION_REF`.
* **Q-P2 / RR-P4.** The request to rename Reflection's member descriptor `Property` remains with Reflection's owner.
* **The delegated decisions.** Q-P39 to Q-P49 and Q-P55 were taken as recommended under E-P25; each is listed in 19.4 with its
  reasons, for the owner to revisit.

## 12. Review

An independent, adversarial review ran as a nested session (Opus 5.5) on 2026-12-04, from the brief and the documents
only, on the scope of this phase: the API check, the CI workflow, the budget decision Q-P49, the user guide and its
tests, the change to `Property.batch` and the status texts. It worked in a copy of the repository with a private sbt
cache and published its baselines to a file repository inside the copy; it changed nothing in the working tree, in
Reflection's repository or in `~/.ivy2/local`. Its findings, programs and outputs are in `target/phase5-review/`
(`findings.md`, `copy/`, `out/`). It did not run JMH.

It confirmed most of the phase: the API check's mechanics and the exclusion of `private[property]` and
`private[resolution]` members (its runs R2 and R4), that the engine's class files reference nothing of the core's
internal package, TASTy-MiMa 1.4.1 on tasty-query 1.10.0 (only three generic-signature changes between the two
tasty-query versions), Reflection's project ids and the pinned commit, every budget number of section 4 apart from the
findings below, the bytecode of the untyped catch in `batch`, and every example of the user guide. It found 1
blocker, 4 major, 2 minor and 4 informational findings. Each was checked here and is resolved:

| Id | Severity | Finding | Resolution |
|---|---|---|---|
| F1 | major | The rule that excludes the internal package also excluded the members that the inline `Property.batch` compiles into every caller (`Context.current`, `enterBatch`, `exitBatch`, `failedInBatch`). A defaulted second parameter on `exitBatch` passed `apiCheck`, and the review's user program, compiled against the baseline, failed against the new core with `NoSuchMethodError: Context.exitBatch(boolean)` | A fourth rule, `api`, keeps these members and the object `Context` checked (`ApiCheckMain --api`, `exclusions.txt`); the baseline test's runs D (`exitBatch`) and F (`current`) fail in both tools, as they must. `Context`'s comment, 3.4, 22.4 and Q-P48 say so; "exactly what is needed" is withdrawn (section 5; E-P55) |
| F2 | blocker | `REFLECTION_REF: 0edbb13`: `actions/checkout` takes only a full commit id (40 or 64 hex digits) as a commit and looks for a branch or tag of any other value, so every job would have failed at Reflection's checkout | The full id, `0edbb130ac086d465f7270d74bb180f1a2371870`, with a comment (section 7). Checked against the action's source as the review quoted it and against the commit's id; not run, since the repository has no remote |
| F3 | major | B-P12 was compared with twice the measured pair, `baselineTwoUnobservedSets`, which already performs two `set`s: four plain writes. Read as phase 1 read it, the bound write misses by 4.6 ns, and the allowance that Q-P49 dropped is what it needs | Q-P55: B-P12 with phase 1's allowance of 5 ns against the measured pair, met at 9.52 against 9.95 ns (section 4). "9.90 ns for two plain writes" is corrected in sections 1, 3, 4, 8 and 10, in 17.3, A-P3, Q-P49, 21 and Appendix A; the numbers are E-P48's |
| F4 | major | Once `SCALA_EE_API_BASELINE` is set, both 3.10.1 rows fail without any change: Scala 3.10 writes other Java generic signatures, which MiMa reports (nine `IncompatibleSignatureProblem`s in the review's run R3) | The release is compared on the Scala version it is built with only (`ApiCheck.releaseScalaVersion`, 3.9.0); on 3.10.1 the summary says it is not compared. Run E of the baseline test; 3.4, 22.4 and the workflow's comment (section 5; E-P55) |
| F5 | major | The Windows runner's LLVM is older than its Visual Studio headers accept for Scala Native's C++ runtime; Reflection's workflow at the pinned commit already upgrades it | The workflow copies Reflection's step (`choco upgrade llvm`, `clang --version` before and after) before the Scala Native link check (section 11). Read in Reflection's workflow at 0edbb13, which cites its failing run; not reproduced, since there is no Windows runner here |
| F6 | minor | "A native image with profile-guided optimisation is within twice every budget" was marked verified on evidence that calls itself "not budget evidence": one run, B-P12 with a margin of 3 %, a profile trained on the harness it then measured, no allocation measured, and complexity budgets that "twice" cannot apply to | Information **[E]**. The native-image rule covers the time budgets B-P1 to B-P5, B-P12 and B-P13 and becomes a release criterion once measured as budget evidence (Q-P55); section 4, 17.3, A-P3 and E-P50's row say so |
| F7 | minor | The AOT cache was said to change "start-up, not the operations", against the phase's own measurement | Reduced to what was shown; the explanation is marked as untested (section 4) |
| F8 | info | Two ranges left out their outliers | Node.js "1.7 to 6.7 times"; `scalajs-ui` "for an effective write" (sections 1, 4) |
| F9 | info | The baseline script wrote into the repository it said it only read, and covered no member that inline code calls | `-Out` names where the summaries go; the header says what is written; runs D to F added |
| F10 | info | Three inaccuracies in the user guide | `nativeLinkCheck` links and runs the program; the conformance logs are identical except the rows with per-platform golden files; a cold derived value can be collected without its sources |
| F11 | info | `SCALA_EE_API_BASELINE` is read when sbt starts; a running thin-client server keeps the old value | README and 3.4 say so, with `sbt --client shutdown` first |

After the fixes the extended baseline test gives the six expected results (A FAIL, B PASS, C FAIL, D FAIL, E PASS
with the release not compared, F FAIL), and `apiCheck` passes in the working tree on Scala 3.9.0 and 3.10.1 with the
new rule (E-P55). The core's code is unchanged but for `Context`'s comment; no rule of sections 4 to 16 changed, so
the conformance checks and tests of E-P49 stand. The budget decision is Q-P55's, taken as recommended under the
delegation; the owner may revisit it, like Q-P39 to Q-P49.

## 13. How to reproduce

From PowerShell in the repository root:

```powershell
$env:SBT_LOCAL_CACHE="$PWD/target/sbt-local-cache"; $env:LLVM_BIN='C:/Program Files/LLVM/bin'
sbt --client "forbiddenApiCheck; resolutionForbiddenApiCheck; conformanceCheck; nativeLinkCheck; resolutionCheck; pilotsCheck; apiCheck"
sbt --client "scalaEePropertyTests/testFull; scalaEePropertyTestsJS/testFull; scalaEePropertyResolutionTests/testFull; scalaEePropertyResolutionTestsJS/testFull; scalaEePropertyPilots/testFull; scalaEePropertyPilotsJS/testFull"
sbt --client "benchmarks/Jmh/run -prof gc -rf json -rff <abs>/jmh-full.json -jvmArgsAppend -XX:-UseJVMCICompiler"
sbt --client "benchmarks/Jmh/run -f 5 -wi 10 -i 10 -prof gc -rf json -rff <abs>/jmh-paired.json -jvmArgsAppend -XX:-UseJVMCICompiler .*Scalar.baselineFieldWrite .*Scalar.bp2Set.* .*Bidirectional.baselineTwoUnobservedSets .*Bidirectional.bp12BidirectionalWrite.*"
sbt --client "benchmarks/Jmh/run -f 4 -prof gc -rf json -rff <abs>/jmh-reference.json -jvmArgsAppend -XX:-UseJVMCICompiler .*ScalajsUiReference.* .*DiamondGraph.*"
node benchmarks/summarize-jmh.mjs <abs>/jmh-full.json "title"
```

The forks ran with high priority on the performance cores, as in phases 1 and 2 (a watcher raised each fork's
priority and affinity; the machine was otherwise idle). The plain harness's commands (E-P50) are in the header of
`benchmarks/plain/PlainHarness.scala`; the AOT cache and the profile-guided native image add:

```powershell
java -XX:-UseJVMCICompiler -XX:AOTCacheOutput=target/plain.aot -jar target/plain.jar
java -XX:-UseJVMCICompiler -XX:AOTMode=on -XX:AOTCache=target/plain.aot -jar target/plain.jar
native-image --pgo-instrument --exact-reachability-metadata -jar target/plain.jar -o target/plain-instr
cd target; .\plain-instr.exe; cd ..
native-image --pgo=target/default.iprof --exact-reachability-metadata -jar target/plain.jar -o target/plain-pgo
```

The API check against a baseline (E-P43, E-P55) runs in a copy: `spikes/api-baseline/baseline-test.ps1 -Repo
<repository> -Copy <copy> [-Out <directory>]`; of the repository only `-Out` is written, by default
`target/phase5`. `apiCheck` writes `target/phase5/api/summary.txt`. `SCALA_EE_API_BASELINE` and
`SCALA_EE_SCALA_VERSION` are read when sbt starts: `sbt --client shutdown` before changing them.

## 14. Files

Nothing is committed; the owner commits (CLAUDE.md).

| Area | Files |
|---|---|
| API check (new) | `project/ApiCheck.scala`, `api-check/tool/src/main/scala/com/anjunar/scalaee/property/apicheck/ApiCheckMain.scala`, `api-check/fixtures/{v1,v2}/src/main/scala/probe/Api.scala`, `api-check/exclusions.txt`, `spikes/tasty-mima/`, `spikes/api-baseline/baseline-test.ps1` |
| Build (changed) | `build.sbt` (the API check's projects and task, `mimaPreviousArtifacts`, `versionScheme`, the resolution scan's extra rules, the E-P37 lines removed), `project/plugins.sbt` (MiMa), `project/ForbiddenApiScan.scala` (`extra`) |
| Core (changed) | `core/src/main/scala/com/anjunar/scalaee/property/Property.scala` (`batch` catches with an untyped pattern, section 9; E-P49). The changes from the phase 4 review are in `docs/phase4/report.md`, section 12 |
| Spike (new) | `spikes/e235-inline-catch/` (`lib/Lib.scala`, `user/User.scala`, `run.ps1`) |
| CI (new) | `.github/workflows/ci.yml` (after the review: the full commit id, the Windows LLVM step, comments) |
| Review fixes (section 12) | `api-check/exclusions.txt` (the `api` rule), `ApiCheckMain.scala` (`--api`, the problem's name in each line), `project/ApiCheck.scala` (`api`, `releaseScalaVersion`, `releaseFor`), `build.sbt` (the default Scala version and `mimaPreviousArtifacts` from `ApiCheck`), `core/src/main/scala/com/anjunar/scalaee/property/internal/Context.scala` (comment only), `spikes/api-baseline/baseline-test.ps1` (`-Out`, runs D to F), `docs/guide.md`, `README.md`, `docs/evidence/E-P55-phase5-review.txt`, `docs/ARCHITECTURE.md` (draft 0.12), `CLAUDE.md` |
| Documentation | `docs/guide.md` (new), `tests/src/test/scala/com/anjunar/scalaee/property/GuideSuite.scala` (new), `pilots/src/test/scala/com/anjunar/scalaee/property/pilots/GuideResolutionSuite.scala` (new), `README.md`, `CLAUDE.md` |
| Phase 3 review | see `docs/phase3/report.md`, section 12 |
| Phase 4 review | see `docs/phase4/report.md`, section 12 |
| Benchmarks | `benchmarks/src/main/scala/com/anjunar/scalaee/property/bench/CollectionBenchmarks.scala` (two B-P7 shapes), `ScenarioBenchmarks.scala` (the form scenario, `FormMerge`), `ReferenceBenchmarks.scala` and `reference/UiState.scala` (new: the `scalajs-ui` baseline) |
| Report and evidence | `docs/phase5/report.md`; `docs/evidence/E-P42-tasty-mima.txt` to `E-P50-plain-harness.txt`, `E-P55-phase5-review.txt`; `docs/evidence/README.md`; `docs/ARCHITECTURE.md` (draft 0.10, 0.12 after the review) |
