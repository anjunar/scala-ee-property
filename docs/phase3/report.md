# Phase 3 report: the resolution engine

Phase 3 of `docs/ARCHITECTURE.md` section 20: `scala-ee-property-resolution`, the module that turns the members Scala
EE Reflection describes into logical properties (section 12). Date: 2026-12-04. Machine and tools as in phases 1 and
2: the owner's Windows 11 machine, Oracle GraalVM 25.3.4.1 (JDK 25.0.4.1), sbt 2.1.2, Scala 3.9.0 (and 3.10.1 as the
Next axis), Scala.js 1.23.0 on Node.js 26.4.0, MUnit 1.2.0; Scala EE Reflection 0.1.0-SNAPSHOT as published in
`~/.ivy2/local` on 2026-12-03 (its plugin, api and runtime for the JVM and Scala.js, ABI 3), consumed read-only.

The phase ran under the owner's delegation of 2026-12-03 (E-P25). Section references are to the architecture
document; ids as there.

## 1. Summary

The resolution engine is implemented in the working tree and verified on every target the phase asks for, and on
Scala.js too:

* The classification of 12.3 and the writability rules of 12.4 hold for every case the phase 3 criteria list (section
  3): writable and read-only holders of all four kinds, `var` holders, read-only declared holders with writable
  instances, a type alias, a generic class seen from itself and from a subclass, a holder of a holder, a `def` holder
  (`isStable = false`), a `lazy val` holder, containers of holders and a union with `Null` reported as plain, the
  private-holder idiom, members and annotations inherited from a trait, a member Reflection cannot read, and ordinary
  members.
* The conformance program `resolution-tests/.../model/Main.scala` prints eight scenarios (94 lines) that are identical
  to the reviewed golden files on HotSpot, in a native image built with `--exact-reachability-metadata` and no metadata
  file, and on Node.js after `fastLinkJS` and `fullLinkJS` (E-P33).
* 29 tests on the JVM and 28 on Node.js pass (E-P35); the forbidden-API scan of 22.4 finds nothing in the engine, with
  Reflection's API as its one permitted dependency (E-P34). On Scala 3.10.1 everything passes as well (E-P36).
* RR-P1 is met by the published snapshot: the engine runs on Scala.js. The published plugin needs one line in a
  consumer's Scala.js build (finding R1, E-P37); nothing in Reflection or `~/.ivy2/local` was changed.
* An independent review found 1 major, 7 minor and 4 informational findings; all were reproduced and resolved, four of
  them by decisions taken as recommended under the delegation (Q-P42 to Q-P45). The engine now has 13 conformance
  scenarios and 43 tests on the JVM, 38 on Node.js (section 10, E-P44).

## 2. Implementation

| Part | Where | What |
|---|---|---|
| Resolver and model | `resolution/src/main/scala/com/anjunar/scalaee/property/resolution/PropertyResolver.scala` | `PropertyResolver.resolve(descriptor)` and `resolve[T]` (through `TypeToken`), a `ConcurrentHashMap` cache per class symbol that keeps the first model built (`putIfAbsent`); `PropertyModel` with `properties` in Reflection's order, `property(name)` and `describe` |
| Logical kinds | `LogicalProperty.scala` | The sealed `LogicalProperty` with `Plain`, `Scalar`, `ListOf`, `SetOf`, `MapOf` as in 12.4; each knows its member, declared type, annotations, readability, static writability, stability and the reason for its classification |
| Recognition | `Recognition.scala` (internal) | The closed table of 12.3 by `SymbolId`; readability first; the reasons `describe` prints; the value checks of `Scalar.set` |
| Tests | `resolution-tests/` | A domain model compiled with Reflection's plugin (`model/Model.scala`), the conformance program (`model/Main.scala`) with golden files in `resolution-tests/golden/`, `PropertyResolverSuite` (JVM, Node.js) and `ConcurrentResolutionSuite` (JVM) |
| Build | `build.sbt`, `project/` | The projects `scalaEePropertyResolution` (JVM, Scala.js) and `scalaEePropertyResolutionTests`; the tasks `resolutionCheck` and `resolutionForbiddenApiCheck`; Reflection's plugin in `project/plugins.sbt`, enabled only on the test project (it is `noTrigger`) |

The engine depends on the core and on `scala-ee-reflection-api`, nothing else (3.2). It uses no Java reflection: the
holder is read through Reflection's generated getter (`member.get`), plain members are written through its setter
(`member.setAny`), and a value of a described class is checked with the descriptor's `isInstance`.

**A model line.** `describe` prints a header and one line per member, for example:

```text
com.anjunar.scalaee.property.resolution.model.Person: 23 members (13 scalar, 2 list, 1 set, 1 map, 6 plain)
  nick: scalar String, writable, stable, set checks String; declared Property[String] (Var); a var holding a writable holder: writes go through the holder, the engine never assigns the var (12.4 rule 2)
  label: scalar String, read-only, unstable; declared ReadOnlyProperty[String] (Def); a read-only holder type: writability follows the declared type, never the instance's class (12.4 rule 3); unstable: a def may return a new holder on every read, register no listener on it (12.3, Q-P31)
  orNull: plain Property[String] | Null, read-only, stable; declared Property[String] | Null (Val); the declared type contains a property type but is none: plain, never guessed (12.3, [U])
```

## 3. Acceptance criteria (section 21, phase 3)

| # | Criterion | Result | Evidence |
|---|---|---|---|
| 1 | The classification of 12.3 and the writability rules of 12.4 (`var` holders, read-only declared holders with writable instances, aliases, generic classes, holders of holders, `def` holders with `isStable = false`, containers of holders as plain, inherited members from traits and annotations) tested against Reflection's plugin, on the JVM and in a native image with identical lines | **met**, and on Node.js too: `resolution-describe-person` (23 members), `resolution-describe-others` (`Address`, the trait `Audited`, `Box[T]` with `Box#0`, `IntBox` with `Int`), `resolution-annotations`, `resolution-scalar-instances`, `resolution-collection-instances`, `resolution-plain`; `PropertyResolverSuite` checks the same table member by member | E-P33, E-P35 |
| 2 | `describe` prints one line per member with its classification and reason; `Scalar.set` rejects a value of a wrong, checkable class | **met**: every `describe` line names the kind, the logical types, writability, stability, the check of `set`, the declared type, the member kind and the rule; `resolution-set-checks` rejects `"x"`, `null`, `41L` and `2.5` for an `Int`, `5` for a `String`, `"x"` for a described `Address` and for `IntBox.value`, and stores nothing | E-P33 |

## 4. Conformance program

| Scenario | What it shows |
|---|---|
| `resolution-describe-person` | Every member of `Person`, one line each (the table of 12.3 as the engine applies it) |
| `resolution-describe-others` | A described class, a described trait whose members `Person` inherits, a generic class (`Property[Box#0]`, unchecked) and its subclass (`Property[Int]`, checked) |
| `resolution-annotations` | Field-site annotations on property-holding `val`s, also inherited from a trait, and their typed instances (12.5) |
| `resolution-scalar-instances` | The instance is the object's own; a logical write reaches the object's listener; a `var` holder is written through, never reassigned; a read-only declared holder refuses `set` and offers no `writable`; a `def` holder is a new holder on every read; a `lazy val` holder is stable; a holder of a holder; `isBound` and `BoundPropertyException` while bound |
| `resolution-collection-instances` | List, read-only list, set and map instances and writes through `writable` |
| `resolution-plain` | A plain `var` written through Reflection's setter; a plain `def` that refuses `set`; a container of holders as a plain value |
| `resolution-set-checks` | The checks of `Scalar.set` (section 5, item 6) |
| `resolution-cache` | One model per class and resolver, through `TypeToken` and through the descriptor; another resolver builds an equal model |
| `resolution-describe-edges`, `resolution-edges` | The review's cases (section 10): annotated types, a value class, an enum, wildcard arguments, a Java box, a holder as a value, a replaceable `var` holder, a singleton type, `Observable`, a member that holds `null`, wrong targets and values, members flattened from an undescribed trait |
| `resolution-applied-types` | `resolve[Box[Int]]`: the substituted model, cached per applied type (Q-P43) |
| `resolution-private-access` | `derives PrivateAccess`: the private holder with its visibility (Q-P45) |
| `resolution-set-checks-numbers` | The numeric checks, per platform: JVM and native image against Node.js (F9) |

The golden files were written by the JVM's first run and reviewed line by line against 12.3 and 12.4.

## 5. Interpretations and decisions

| # | Where | What the text says | What the implementation does | Status |
|---|---|---|---|---|
| 1 | 12.3 | "only `Val`, `LazyVal` and `Var` members are stable" | Java members too: a `JavaField` is read as a field, so it is stable; a `JavaBean` getter and a `JavaRecordComponent` accessor are methods that may compute, so they are not | interpretation, now in 12.3 |
| 2 | 12.3 | Recognition by the type constructor of the declared type | A type annotation (`Property[Int] @unchecked`) is looked through; anything else that merely contains a holder stays plain. The review showed that Reflection's snapshot of 2026-12-03 reported annotated types as `Unsupported`, so the look-through never took effect; its snapshot of 2026-12-04 reports `Type.Annotated`, and it does (F1, E-P44) | interpretation, now in 12.3, corrected after the review |
| 3 | 12.4 | `Scalar.set` "only if `isWritable`" | A read-only logical property throws `UnsupportedOperationException`, as does `Plain.set` on a member that is not writable | detail, now in 12.4 |
| 4 | 12.4 | `isBound(target)`: dynamic state | False for a read-only logical property: the engine never looks at the instance's class beyond the declared type (rule 3) | detail, now in 12.4 |
| 5 | 12.4, 6.5 | `Scalar.set` validates against primitive types, `String` and described classes | `null` passes where the type admits it (6.5) and fails for a primitive type; the checks are the platform's own, so an `Int` passes the check of a `Double` property on Scala.js, where both are one JavaScript number, and fails it on the JVM, where reading it would fail; a described class is checked by its erasure, type arguments unchecked (RR-P2) | detail, now in 12.4 |
| 6 | 12.4 | `instance(target)`: the object's own property | A member that holds `null` (read during construction) throws `IllegalStateException` naming the member | extension, now in 12.4 |
| 7 | 12.4 | Readability | Checked before classification: an unreadable member is plain whatever its type, with the reason "not readable" (Refl. R112: a context function type) | as specified |
| 8 | 3.1 | The engine on Scala.js "once Reflection supports it" | It runs on Scala.js now, against the published snapshot, with the runtime added to the consumer's Compile configuration on Scala.js (R1, E-P37) | 3.1 and RR-P1 updated |

## 6. Findings about Reflection

| Id | Finding | Consequence |
|---|---|---|
| R1 | The published plugin (jar of 2026-12-03 03:11) adds `scala-ee-reflection-runtime` in the `Runtime` configuration on Scala.js as on the JVM; the Scala.js linker reads `Compile / fullClasspath`, so `RuntimeProvider` is not linked and every registry access throws "No ReflectionProvider found". Reflection's source has handled Scala.js since `bf85d4b` (05:45 the same day); the jar predates it (E-P37) | One line in the Scala.js row of the consumer's build (`build.sbt`, `scalaEePropertyResolutionTests`), to be removed when Reflection republishes. No requirement on Reflection: its source already does it |
| R2 | A member whose type is a context function type is described but not readable (Refl. R112), with a build warning | As 12.4 specifies; the model keeps the warning visible on purpose |

## 7. Static checks

* **Forbidden APIs (22.4), E-P34.** The engine's 17 class files (753 references) contain no violation; the scan permits
  `com.anjunar.scalaee.reflection` for this module only (3.2). The scanner now also resolves array class constants
  (`[Ljava/lang/reflect/Method;`) to their element class, so a forbidden class that appears only as an array type is
  found too (it missed them before); the core's scan is unchanged: 87 class files, no violation.
* **Link check.** The engine and the conformance program link with `fastLinkJS` and `fullLinkJS` and run identically
  (E-P33): no JVM-only API reaches the engine's shared code. `ConcurrentHashMap` exists in Scala.js's library.

## 8. Scala Next (3.10.1)

With `SCALA_EE_SCALA_VERSION=3.10.1` and its own cache, Reflection's generator (run with the 3.10.1 TASTy Inspector)
describes the model, 29 tests on the JVM and 28 on Node.js pass, the scan finds nothing, and all four targets print the
golden files (E-P36).

## 9. Assumptions and risks

* **A-P7** (the classification is stable under Reflection's phases 4 to 6): verified for the published snapshot (ABI
  3) **[V]** (E-P33); Reflection's source has since moved to ABI 4 (generated proxies), so the check repeats with each
  published release.
* **R-P2** (the engine on Scala.js depends on Reflection): resolved for the published snapshot (E-P33, E-P37).

## 10. Review

An independent, adversarial review ran as a nested session (Opus 5.5) on 2026-12-04, from the brief and the documents
only. It worked in a copy of the repository and changed nothing in the working tree; its findings, reproductions and
outputs are in `target/phase3-review/` (`findings.md`, `out/`). It reproduced the phase's own results (29 tests on the
JVM, 28 on Node.js, `resolutionCheck` identical on all four targets) and found 1 major, 7 minor and 4 informational
findings. Every finding was reproduced here: each is now a golden line of the conformance program or a test, and all of
them are resolved. Four needed a decision and were decided as recommended under the owner's delegation (Q-P42 to Q-P45,
E-P25).

| Id | Severity | Finding | Resolution |
|---|---|---|---|
| F1 | major | `Property[Int] @unchecked` was plain and read-only with the false reason "not a property type": the published Reflection reports annotated types as `Type.Unsupported`, never `Type.Annotated`, so the look-through of 12.3 (section 5, item 2) never took effect, and no test had an annotated type | The engine unwraps `Annotated` recursively, for the classification and for the value check; `Unsupported` has its own reason; `annotated` and `innerAnnotated` are golden lines (`resolution-describe-edges`). While the fix was verified, Reflection's snapshot was republished from its commit 0edbb13 (2026-12-04, 17:21 to 17:24, not by this project), which reports `Type.Annotated`: `annotated` is now a scalar `Int`, checked as one; no other line of the engine changed (A-P7, E-P44) |
| F2 | minor | `Scalar.set` accepted `null` for a value class; reading it back failed differently on each platform | A value class admits no `null` (Reflection's `isValueClass`); `length` in `resolution-edges` |
| F3 | minor | `Property[?]` and a Java raw `Property` were writable and unchecked: the engine wrote a `String` into a `Property(1)` | Q-P42: read-only, with a reason that names the wildcard (12.3); `wild`, `wildList`, `JHolder.raw` |
| F4 | minor | `resolve[Box[Int]]` ignored the token's arguments: the generic, unchecked model, shared with `Box[String]`; a `String` stored into a `Box[Int]` read back as a wrong number on `fullLinkJS` | Q-P43: the model of the applied type, member types substituted, cached per applied type; `PropertyModel.typeArguments` (12.3, 12.4); `resolution-applied-types` |
| F5 | minor | The Java boxes were unchecked, so no numeric holder declared in Java was checked; a holder as a value was unchecked | Boxes are checked like their primitives, with `null` admitted; a holder as a value is checked by the core's class (12.4); `boxed`, `holderValue`, `JHolder.count` |
| F6 | minor (spec) | `isStable` was true for a `var` that the application can replace, detaching a consumer's listener silently | Q-P44: stable keeps its value, its meaning is made precise, and the reason marks the member *replaceable* (12.3, 12.4); `swap` replays the detachment |
| F7 | minor (spec) | With `derives PrivateAccess` the private holder `_total` was a second, writable property, and nothing showed it was private | Q-P45: `LogicalProperty.visibility`, printed by `describe`; 12.3 made conditional; 13.4 recommends leaving non-public members out, which the JSON pilot now does; `resolution-private-access` |
| F8 | minor | No test covered Java members, annotated types, the member that holds `null`, the flattening of an undescribed trait (the model's comment called the described `Audited` flattened), the per-platform checks, value classes, enums, wildcards, generic tokens or private access | All covered: `Edges`, `Secret`, `Numbers` and `Undescribed` in the model, five new scenarios, ten tests, and the JVM-only `JavaMembersSuite` on a Java fixture (`resolution-tests/src/main/scalajvm/.../jmodel/`); `Audited`'s comment corrected |
| F9 | info | Scala.js accepts more than the one case 12.4 named | 12.4 states the rule (every numeric type but `Long` whose range holds the number); `resolution-set-checks-numbers` has per-platform golden files |
| F10 | info | A singleton type of a holder and the core's `Observable` were plain with the reason "not a property type" | Reasons of their own; a bullet in 12.3 |
| F11 | info | The engine's forbidden-API scan exempted all of Reflection, its generated-code SPI and internals included | The scan forbids `…/reflection/spi/`, `…/internal/` and `…/intercept/` inside the exemption (`ForbiddenApiScan`'s `extra`) |
| F12 | info | `Plain.set` reported a value of the wrong class with Reflection's `ArgumentTypeException`, `Scalar.set` with `IllegalArgumentException` | `set` reports a wrong value or target as `IllegalArgumentException`, with Reflection's exception as the cause; the read methods pass it through for a wrong target (12.4) |

The review confirmed the rest: the recognition table, readability first, writability rules 1 to 3, `isBound`, the
generic route through a subclass, the Java kinds, the flattened route, the value checks of primitives, `String`,
described classes and enums, the thread safety of a shared resolver (a stress run of 13 classes × 32 threads × 200
rounds), and identical engine output on the JVM and in the native image. After the fixes the conformance program prints
13 scenarios, identical on every target except the per-platform one, and the tests pass on the JVM and Node.js (E-P44).

## 11. How to reproduce

From PowerShell in the repository root:

```powershell
$env:SBT_LOCAL_CACHE="$PWD/target/sbt-local-cache"; $env:LLVM_BIN='C:/Program Files/LLVM/bin'
sbt --client "scalaEePropertyResolutionTests/testFull; scalaEePropertyResolutionTestsJS/testFull"
sbt --client "resolutionForbiddenApiCheck; resolutionCheck"
```

`resolutionCheck` writes its logs and summary to `target/phase3/resolution/`; `SCALA_EE_UPDATE_GOLDEN=1` (set before
the sbt server starts) writes missing golden files; `SCALA_EE_SKIP_NATIVE_IMAGE=1` leaves out the native image.

## 12. Files

Nothing is committed; the owner commits (CLAUDE.md).

| Area | Files |
|---|---|
| Engine | `resolution/src/main/scala/com/anjunar/scalaee/property/resolution/`: `PropertyResolver.scala`, `LogicalProperty.scala`, `Recognition.scala` |
| Tests | `resolution-tests/src/main/scala/com/anjunar/scalaee/property/resolution/model/`: `Model.scala`, `Main.scala`; `resolution-tests/golden/` (8 files); `resolution-tests/src/test/scala/.../PropertyResolverSuite.scala`; `resolution-tests/src/test/scalajvm/.../ConcurrentResolutionSuite.scala` |
| Build | `build.sbt`, `project/plugins.sbt`, `project/Checks.scala`, `project/Conformance.scala` (a title), `project/ForbiddenApiScan.scala` (a subject, exemptions, array class constants) |
| Documents | `docs/ARCHITECTURE.md` (draft 0.8), `docs/phase3/report.md`, `docs/evidence/E-P33` to `E-P37`, `docs/evidence/README.md` |
| After the review (section 10) | The three engine files; `Model.scala` (`Edges`, `Secret`, `Numbers`, `Undescribed`, `Meter`) and `Main.scala` (five scenarios); `resolution-tests/golden/` (15 files: `resolution-describe-person.log` changed, the new scenarios added, `resolution-set-checks-numbers` per platform); `PropertyResolverSuite.scala` (ten tests); `resolution-tests/src/main/scalajvm/.../jmodel/{JHolder,JRecord}.java` and `resolution-tests/src/test/scalajvm/.../JavaMembersSuite.scala` (new); `project/ForbiddenApiScan.scala` and `build.sbt` (F11); `pilots/.../json/JsonMapper.scala` (13.4, Q-P45); `docs/ARCHITECTURE.md` (12.3, 12.4, 13.4, A-P7, Q-P42 to Q-P45); `docs/evidence/E-P44-phase3-review.txt` |
