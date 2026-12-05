<!-- The independent review of phase 2 as its session wrote it (target/phase2-review/findings.md), kept unchanged as the
record the phase 2 report (section 12) answers. Line numbers refer to the reviewed snapshot; the reproduction programs
were in target/phase2-review/repro/ and are not part of the repository. -->

# Phase 2 review: collection properties — findings

Independent, adversarial review of the phase 2 implementation (list, set and map properties) of Scala EE Property, against
`docs/ARCHITECTURE.md` sections 1, 4.3, 5, 7, 8, 10.4, 17.4 and 21. Reviewed on 2026-12-04, working tree as found
(nothing committed; no repository file changed except this folder).

Note: `docs/ARCHITECTURE.md` was edited by another session while this review ran (5.1, 5.9, 7.2 and Q-P39 changed
between two reads). Line numbers and quotes below are from the version of 14:57.

## Summary

| Id | Severity | Section | Finding | Status |
|---|---|---|---|---|
| F1 | major | 5.2, 5.5, 8.7, L-P1 | A failure in `commit` (marking, queueing) skips `exitBatch`: the context keeps `batchDepth = 1` and no later write on that thread is ever delivered | reproduced, JVM and Node.js |
| F2 | minor | 5.6, 8.2 (G1, G2), 8.7 | A fold that throws advances the listener's baseline without calling it: the change is lost for that listener for good | reproduced |
| F3 | minor | 5.4/5.5, 7.2, 7.3, 7.6 | `update`, `indexOf`, `put` and the set/map planning do not detect user code (equality, `==`/`##`) that changes the collection; wrong `oldElements`, inapplicable steps | reproduced |
| F4 | minor | 7.2, 21 (phase 2, item 4) | `asSeq` traversals that go through `apply(i)` (`map`, `foldLeft`, `foldRight`, `view`, `reverseIterator`, `zipWithIndex`) do not fail fast | reproduced |
| F5 | minor | 7.3, 17.3 (B-P7) | `netRemoved` / `netInserted` are O(removed × inserted) and recomputed on every call | reproduced (measured) |
| F6 | minor | 21 (phase 2, items 2 and 4), 22.3 | Test coverage gaps: no in-delivery listener changes in the property test, Int-only elements, no collection fatal/fold-failure/drain-stop tests, adapters tested through `foreach` only | checked by an own stress test (no defect found there) |
| F7 | informational | 5.9 | Listeners with the same baseline share one fold only when they are adjacent in the record array | reproduced |
| F8 | informational | 8.7, 7.3 | A fatal error between the store and the log append leaves the log without the step (by construction) | not reproduced |
| F9 | informational | 5.5, 5.6 | Document wording: 5.5 and the 5.6 pseudo-code still say "listeners" where the code, 5.1 and 5.9 mean change listeners | document |
| F10 | informational | 7.6 | `MapStep.Added` reports the key instance of the first log entry, not the key the map holds | reproduced |
| F11 | informational | 7.8 | `computed { list() }` is cut off for ever (its result is the property itself) | reproduced |
| F12 | informational | CLAUDE.md conventions, Appendix A | E-P25 and E-P31 are cited but have no row in Appendix A or `docs/evidence/README.md` | document |

Checked without a finding: the step indices and contents of every operation of 7.3 to 7.6; baselines at registration,
`skipPending`, close, set-aside (8.6) and after fatal and non-fatal failures in batches and deliveries; log retention
(log only while change listeners exist, trimmed after every delivery, the "open record baseline ≥ offset" invariant holds
on every path); operations that change nothing never reach the context (no rejection inside `computed`, R8 below);
forbidden API in the collection code (no `lazy val`, `java.lang.ref`, locks, atomics, reflection or JVM-only API;
`ConcurrentModificationException` and `System.arraycopy` exist on every platform).

## How the reproductions were run

The core's sources were copied to a scratch directory and compiled with each program; copies of the programs are in
`target/phase2-review/repro/`. From PowerShell, with `<core>` the copy of `core/src/main/scala` (compiling the
repository's own folder makes scala-cli write `.scala-build` there):

```text
scala-cli run <core> repro/Repro.scala repro/Fatal.scala --scala 3.9.0 --server=false --main-class com.anjunar.scalaee.property.Repro
scala-cli run <core> repro/Repro.scala repro/Fatal.scala --scala 3.9.0 --server=false --main-class com.anjunar.scalaee.property.FatalRepro --java-opt -Xint
scala-cli run <core> repro/JsRepro.scala --scala 3.9.0 --server=false --js
scala-cli run <core> repro/Repro.scala repro/Stress.scala --scala 3.9.0 --server=false --main-class com.anjunar.scalaee.property.Stress -- 4000
```

The programs live in package `com.anjunar.scalaee.property` so that they can read `node.retainedLog` and the context.

---

## F1 — major — a failure in `commit` leaves the propagation context open for good

**Section.** 5.2 (the context is empty whenever no write, batch or drain is running), 5.5 (steps 4 to 8), 8.7 (a
fatal error resets the context), L-P1.

**Where.** `core/src/main/scala/com/anjunar/scalaee/property/internal/CollectionNode.scala:65-79`, `mutation`:

```scala
    try apply
    catch
      case t: Throwable =>
        if modCount != before then commit(ctx)                       // line 76
        if ctx == null then throw t else ctx.failedInBatch(outermost, t)
    if modCount != before then commit(ctx)                           // line 78: outside the try
    if ctx != null then ctx.exitBatch(outermost)
```

`commit` runs `Node.mark` (recursive, depth = length of the chain of hot dependents) and `ctx.enqueueSource`
(may grow the queue). If either throws on the success path, neither `failedInBatch` nor `exitBatch` runs: `batchDepth`
stays raised, the derived nodes marked so far stay in the derived queue with `inQueue = true`, and every later write on
that thread is "not outermost", so no drain ever runs on that thread again. The same holds for line 76 (a `commit` that
throws inside the catch skips `failedInBatch`). The scalar path does not have this defect: `ScalarNode.set` stores and
marks inside its `try` and resets through `failedInBatch` (`ScalarNode.scala:43-45`).

On the JVM the trigger is a fatal error (a `StackOverflowError` from deep marking, an `OutOfMemoryError`), which 8.7
requires to reset the context. On Scala.js a stack overflow is an ordinary `RangeError` (15.3), so there an ordinary
exception breaks the context.

**Reproduction (reproduced).** `repro/Fatal.scala` (`deepMark`, JVM, 512 KiB thread stack) and `repro/JsRepro.scala`
(Node.js): a chain of 20,000 (JVM) or 100,000 (Node.js) hot computed values over a source, each with an invalidation
listener, built incrementally; then one write to the source; then a write to a fresh observed `Property`:

```text
JVM      scalar.set: StackOverflowError; batchDepth 0, idle true; a later write's listener called: true
JVM      list.add:   StackOverflowError; batchDepth 1, idle false; a later write's listener called: false
Node.js  scalar.set with a chain of 100000: JavaScriptException: RangeError: Maximum call stack size exceeded; batchDepth 0, idle true; a later write's listener called: true
Node.js  list.add with a chain of 100000:   JavaScriptException: RangeError: Maximum call stack size exceeded; batchDepth 1, idle false; a later write's listener called: false
```

**Suggested fix.** Commit inside the `try`, once, and let every throwable reach `failedInBatch`, as the scalar write
does:

```scala
    val before    = modCount
    var committed = false
    try
      apply
      if modCount != before then { committed = true; commit(ctx) }
    catch
      case t: Throwable =>
        if !committed && modCount != before then
          committed = true
          try commit(ctx) catch case u: Throwable => if !(u eq t) then t.addSuppressed(u)  // or prefer a fatal u
        if ctx == null then throw t else ctx.failedInBatch(outermost, t)
    if ctx != null then ctx.exitBatch(outermost)
```

(`committed` is set before `commit` runs so that a partly run commit is not repeated.) Add a conformance scenario or a
CoreSuite test "a fatal error in a collection operation resets the context" next to `failures-fatal-resets-the-context`,
which today covers scalars only.

---

## F2 — minor — a fold that throws advances the baseline without calling the listener

**Section.** 5.6 ("baseline := max(baseline, end position) for an empty event or an entered callback"), 8.2 (G1, G2),
8.7.

**Where.** `CollectionNode.scala:116-128`:

```scala
              try
                change = fold(from, endPosition, ctx)
                ...
              catch case t: Throwable => ctx.collectListenerFailure(t)   // change stays null
            try if change != null then r.listener.asInstanceOf[Any => Unit](change)
            catch case t: Throwable => ctx.collectListenerFailure(t)
            finally if r.baseVersion < endPosition then r.baseVersion = endPosition   // advanced anyway
```

When the fold throws (the set and map folds group the log by `==`/`##` of elements and keys, so a `hashCode` or
`equals` that throws at delivery time makes it throw), the listener is not called but its baseline moves to the end
position. The changes in between are never delivered to it: a gap (G1), and its mirror differs from the collection when
the drain ends (G2). 5.6 allows the move only for an empty event or an entered callback; a failed fold is neither. The
map fold already treats a throwing value equality as "not equal" (and reports `Replaced`), which matches the scalar
rule; only failures outside that try lose changes.

**Reproduction (reproduced).** `repro/Repro.scala`, section R2: a set of elements whose `hashCode` throws only while a
flag is set; `batch { set.add(F1); flag = true }` then `flag = false; set.add(F2)`:

```text
  batch threw hashCode of F1
  listener: SetChange(Vector(F2),Vector())
  mirror Vector(F2), set Vector(F1, F2); G2 holds: false
```

**Suggested fix.** On a non-fatal fold failure, collect it and keep the record's baseline (and keep `hasRecord`, so that
the next change that reaches the node delivers from the old baseline), as 5.6 does for a derived value whose validation
fails. Only the `finally` of the callback should advance the baseline, and only when the callback was entered or the
fold was empty. State in 7.5/7.6 that an element or key whose `==`/`##` throws is [U] beyond "its listener keeps its
baseline".

---

## F3 — minor — user code that changes the collection during an operation's decision is not detected everywhere

**Section.** 5.5 (decide, then store), 7.2 (fail fast), 7.3 (`Replaced(i, [old], [e])`), 7.6; the class comment of
`CollectionNode` ("an operation first decides what it changes, running all user code … before anything is stored").

**Where.** `removeIf`, `sortInPlace` and `setAll` of the list, `removeIf` of set and map, and `planPuts` check
`modCount` after user code and throw `ConcurrentModificationException`. These do not:

* `ListNode.update` (`ListNode.scala:86-94`): `equality.equal(old, element)`, then stores at `index` and logs
  `Replaced(index, [old], …)` with the `old` read before the equality ran.
* `ListNode.indexOf` (`ListNode.scala:23-30`): returns at line 27 before the check of line 28, so `remove(e)` removes
  index `i` even if the equality changed the list.
* `MapNode.put` (`SetMapNodes.scala:167-176`): `valueEquality.equal(old.get, value)`, then logs `hadOld = true` with the
  stale `old`.
* `SetNode.add`, `remove`, `addAll`, `removeAll`, `setAll` (`SetMapNodes.scala:40-99`) and `MapNode.remove`,
  `MapNode.setAll` (`SetMapNodes.scala:178-215`; `setAll` iterates the raw `LinkedHashMap` iterator while running
  `target.contains`, i.e. user `==`/`##`).

A nested write made by the equality is outermost and drains at once, inside the decision of the outer operation; the
outer operation then stores and logs a step computed from the state before the nested write.

**Reproduction (reproduced).** `repro/Repro.scala`, R4a and R4b:

```text
R4a  list ["a","b"], an Equality that inserts "z" at 0 on its first call; batch { list(1) = "x" }
  listener: Vector(Inserted(0,Vector(z)), Replaced(1,Vector(b),Vector(x))) netRemoved Vector(b) netInserted Vector(z, x)
  MIRROR BROKEN: Replaced(1,Vector(b),Vector(x)) does not fit Vector(z, a, b)
  list Vector(z, x, b)            ← "a" was replaced; the step says "b", which is still in the list
R4b  map {k -> 1}, a value Equality that removes k on its first call; map.put("k", 2)
  listener: MapChange(Vector(Removed(k,1)))
  listener: MapChange(Vector(Replaced(k,1,2)))
  MIRROR BROKEN: Replaced(k, 1, 2) but mirror has None
```

An ORM that deletes `netRemoved` orphans would delete `b` in R4a.

**Suggested fix.** Capture `modCount` before the decision and check it after every piece of user code, before
anything is stored, in the operations listed (in `indexOf` also before `return i`). This makes all operations behave
like the ones that already check. Alternatively, declare an equality, `==` or `##` that writes the same collection
[U] in 7.2 — but the code already promises the check for most operations, so making it uniform is cheaper than
documenting the exceptions.

---

## F4 — minor — `asSeq` traversals through `apply(i)` do not fail fast

**Section.** 7.2 ("Iterators and the adapters throw `ConcurrentModificationException` when the collection changes while
they iterate"); 21, phase 2, item 4.

**Where.** `ListNode.scala:256-261`, `ListView` overrides `iterator`, but Scala's `IndexedSeqOps` implements many
methods through `apply(i)` and `IndexedSeqView` (with the length read once), not through `iterator`.

**Reproduction (reproduced).** `repro/Repro.scala`, R3; the function adds an element when it sees `1`:

```text
  iterator, foreach, filter, indexWhere, exists:      ConcurrentModificationException
  map:             NO CME, result Vector(1, 2, 3), list Vector(1, 2, 3, 9)
  map (shrinking): IndexOutOfBoundsException
  foldLeft, foldRight, view.map.toList, zipWithIndex: NO CME
  reverseIterator: NO CME, result List(1, 2, 1)
  asSet.map / foreach, asMap.map / foreachEntry / values.map / view.mapValues: ConcurrentModificationException
```

(`asMap.keySet` is a strict copy, `MapOps.StrictKeySet`, so iterating it while the map changes is copy semantics, not a
defect.) The conformance scenario `collection-iterators-and-adapters` tests only `asSeq.foreach`, which goes through
`iterator`.

**Suggested fix.** Either override in `ListView` the `IndexedSeqOps` members that bypass `iterator` (`view`, `map`,
`foldLeft`, `foldRight`, `reverseIterator`, `stepper`, `zipWithIndex`, …) so that they iterate with a fail-fast
iterator — fragile across library versions, the same argument 7.1 makes against inheriting mutable traits — or
(recommended) narrow 7.2's sentence: "iterators, and adapter traversals that use them, fail fast; index-based
traversals of `asSeq` (`map`, folds, views) read the list as it is at each index and may throw
`IndexOutOfBoundsException`", and add a scenario that pins both behaviours. This is a change of a [D] statement and
therefore the owner's (or Q-P39-style delegated) decision.

---

## F5 — minor — `netRemoved` and `netInserted` are quadratic and not cached

**Section.** 7.3 (`netRemoved` / `netInserted` are "what orphan deletion needs"), 7.4/13.5 (JSON reconciliation with
`setAll`), 17.3 B-P7 (`setAll` of n elements O(n)).

**Where.** `core/src/main/scala/com/anjunar/scalaee/property/Changes.scala:18-37`: for each element on one side a
linear scan of the other side; both are `def`s, recomputed on each call, also when several listeners share one change.

**Reproduction (reproduced, measured).** `repro/Repro.scala`, R15: a list of 20,000 `Int`s, `setAll(reversed)`, one
call of `netRemoved` on the delivered change: `316 ms` (HotSpot, no warm-up). The work grows with the square of the
size; 100,000 rows take seconds. B-P7 budgets `setAll` itself, which is O(n); the consumer-side call that 7.3 recommends
is not budgeted.

**Suggested fix.** For `Equality.natural` and `Equality.reference`, compute the multiset difference with a hash map
(`##` with the `NaN` rule of `natural`; `System.identityHashCode` for `reference`); keep the linear scan only for custom
equalities, and document the cost there. Cache the result in a private `var` (no `lazy val` in the core). Add a JMH
case "setAll of 10,000 reordered rows, then netRemoved" to the B-P7 set.

---

## F6 — minor — test coverage gaps against section 21, phase 2

**Section.** 21, phase 2, items 2 and 4; 22.3.

**Where.** `tests/src/test/scala/com/anjunar/scalaee/property/CollectionPropertySuite.scala`,
`tests/src/main/scala/com/anjunar/scalaee/property/conformance/CollectionScenarios.scala`,
`FailureScenarios.scala`.

* Item 2 asks for listeners "registered and closed at random points". The generator (`CollectionPropertySuite.scala`
  lines 77-118) produces `Listen`, `Close` and `Skip` only at top level and inside batch bodies, never inside a
  listener callback, i.e. never during a delivery. `collection-listener-set-during-delivery` covers one fixed case.
* All random elements are `Int`s 0..7 with `Equality.natural`. No list with `Equality.reference` or a custom equality,
  no equal-but-distinct instances (where 7.3's `netRemoved`, 7.5's "equal other instance" and 7.6's value equality
  matter) occur in the random sequences; only the fixed scenarios with `Item` cover them.
* No collection test for: a fatal error inside a collection operation or delivery (F1, F8); a failing fold (F2);
  user code that changes the collection during `update`/`put` (F3); index-based adapter traversals (F4); the
  per-drain stop of 8.6 (the scenario `collection-limit` covers the per-observable limit only).

**Check made here.** `repro/Stress.scala` adds what the generator lacks: listeners that, inside their callbacks,
register new listeners, close themselves or others, call `skipPending()` on others (also inside a nested batch) and
write the collections. Oracles: the 7.3/7.5/7.6 invariant at every event, G2 after every top-level operation, an
empty context, no retained log. **4,000 trials, 0 failing** against the reviewed core. To show that the oracle bites,
the same program was run against a copy of the core in which the fold ends at the current log end instead of the
delivery's end position: trials 3, 8 and 10 already fail, and the run stops at its fifth failing trial
(`list invariant: Vector(1, 7) vs Vector(1, 4)`, `Removed(2,Vector(7)) does not fit Vector(1, 2)` …). So the
engine handles listener-set changes during deliveries correctly; the gap is in the suite.

**Suggested fix.** Extend the generator's listener actions with in-callback `Listen`/`Close`/`Skip` (as in
`Stress.scala`), add an element domain of `Item`s with a `natural` and a `reference` list, and add the missing
scenarios named above.

---

## F7 — informational — fold sharing only between adjacent records

**Section.** 5.9 ("Listeners with the same baseline share one folded change").

**Where.** `CollectionNode.scala:105-124`: only the last fold is remembered (`sharedFrom`, `shared`).

**Reproduction (reproduced).** `repro/Repro.scala`, R5: listeners a, b, c; `batch { add(2); b.skipPending(); add(3) }`;
a and c have the same baseline but receive two different `ListChange` instances (`shared instance: false`). The events
are correct; only work is repeated.

**Suggested fix.** Remember the folds of the delivery in a small array keyed by baseline (there are few distinct
baselines), or reword 5.9 to "consecutive listeners with the same baseline".

---

## F8 — informational — a fatal error between the store and the log append loses the step

**Section.** 8.7 (fatal errors keep records; deliveries resume later), 7.3.

**Where.** Every operation stores first and then allocates and appends its step: `ListNode.insert`
(`ListNode.scala:55-57`: `elements.insert`, then `Vector(element)`, `ListStep.Inserted`, `entries += …`), `update`,
`move`, `sortInPlace` (`ArraySeq.unsafeWrapArray`), and `SetNode`/`MapNode.applyPlan` per element. A
`StackOverflowError` or `OutOfMemoryError` in that window leaves an element stored and `modCount` changed, so the catch
in `mutation` commits it, but the log has no step: the next delivery's steps do not apply to the listeners' mirrors.
(Steps that copy removed elements are built before the store; those are fine.)

**Reproduction (not reproduced).** `repro/Fatal.scala` sweeps the stack depth at which `list.add` meets a
`StackOverflowError` (600 depths, `-Xint`, 256 KiB threads): it found errors before the store (430), inside the listener
(24, by design) and after the log append (9, delivered correctly later), never in the store-to-log window, whose stack
need is below the store's. Reachable in principle through `OutOfMemoryError` on a large log's growth.

**Suggested fix.** Build the step object before the store and ensure the log's capacity (`entries.sizeHint`) before
storing, so that nothing allocates between the store and the append; or, if a throwable is caught after a store whose
step was not appended, mark the node's change listeners as needing a full reset (not in the API today). The first is
cheap and sufficient for OOM; it also covers the stack, since the append then needs no deeper stack than the store.

---

## F9 — informational — document wording in 5.5 and 5.6

**Section.** 5.5, 5.6 (as of 14:57).

* `docs/ARCHITECTURE.md:628` (5.5): "step 4 also appending the operation to the node's log if the node has listeners. A
  node without listeners keeps no log and is never queued". The code logs only while the node has **change** listeners
  (`CollectionNode.logging`), and a node with only invalidation listeners is queued but keeps no log. 5.1 and 5.9 were
  already corrected to "change listeners".
* `docs/ARCHITECTURE.md:661` (5.6 pseudo-code): "drop log entries below the smallest baseline of the node's listeners";
  the code (and 5.9) use the smallest baseline of the open **change** listeners (invalidation records hold an
  invalidation count, not a log position).

The code is right in both places. Suggested wording: "…if the node has change listeners. A node without change
listeners keeps no log; one without any listener is never queued…", and "…of the node's open change listeners".

---

## F10 — informational — `MapStep.Added` reports the first entry's key instance

**Section.** 7.6.

**Where.** `SetMapNodes.scala:268`: `MapStep.Added(first.key, last.newValue)`.

**Reproduction (reproduced).** `repro/Repro.scala`, R16: keys with id-based `equals`; `batch { put(K1/first, 1);
remove(K1/x); put(K1/second, 1) }` reports `Added(K1/first, 1)`, while the map holds `K1/second`. 7.6 says a map change
describes content per key by `==`, so this is within the contract; it differs from the set, which reports the stored
instance (Q-P39). Using `last.key` when the key was absent at the baseline would report the key that is present now
(for `put` on a present key the map keeps the original key instance, so `last.key` is not always the stored one either;
the exact rule would need the stored key at the end position).

**Suggested fix.** Either report the key the map holds at the end position for `Added` and `Replaced`, or add one
sentence to 7.6: "keys are reported as first seen since the baseline; key instances are not part of a map change".

---

## F11 — informational — `computed { list() }` never changes

**Section.** 7.8, 5.4.

**Where.** `ListProperty.scala:20-22` (and the set and map counterparts): the tracked read returns the property itself.

**Reproduction (reproduced).** `repro/Repro.scala`, R17: `computed { list() }` with a change listener receives nothing
after `list.add(2)`; `computed { list().snapshot }` receives `(Vector(1), Vector(1, 2))`. The derived value is
invalidated and re-evaluated, but its result is the same instance, so `Equality.natural` cuts it off.

**Suggested fix.** One sentence in 7.8 next to the `lines().size` idiom: "a body must derive a value from the
collection (`lines().snapshot`, `lines().size`); `computed { lines() }` returns the property itself and never changes".

---

## F12 — informational — evidence bookkeeping

**Section.** CLAUDE.md conventions ("a row in Appendix A", command in `docs/evidence/README.md`), Appendix A.

E-P25 (the owner's delegation, cited in the marker table and in Q-P39) and E-P31 (`docs/evidence/E-P31-jmh-collections.json`,
the phase 2 JMH run) have no row in Appendix A and no entry in `docs/evidence/README.md` at the time of this review. This
may be pending in the phase 2 report.

**Suggested fix.** Add both rows with their commands before the phase 2 report cites them.
