# Changelog

Scala EE Property follows semantic versioning from 1.0.0 (Q-P48).

## 2.0.0 (2026-12-28)

- Release the typed PropertyPath and reactive property APIs with the Scala EE 2.0 family.

## 1.1.0 (2026-12-13)

Additions only; `apiCheck` compares 1.1 with 1.0.0.

- **Containment hooks** (7.10, the ORM's XR-O5): `containment(hook)` on `ListProperty`, `SetProperty` and `Property`,
  with `trait Containment[-A] { def left(element: A); def entered(element: A) }`. The holder calls the hook inside each
  operation that changes its content, after the change and before any listener, with every `left` before every
  `entered`; `move`, `sortInPlace`, `fill` and loading report nothing. A holder with a hook runs each operation as a
  batch and counts as observed for the write check inside a derived value's body. A holder without a hook behaves as
  in 1.0; its unobserved effective `set` reads one field more, 0.65 ns on the reference machine (4.42 ns, within
  B-P2's 5 ns; the other budgets unchanged, E-P81).
- **A CDI module for the policy**, `scala-ee-property-policy-cdi` (JVM and Scala.js; policy 11.4, Q-PP9,
  `docs/policy/cdi-module.md`): `PolicyCaller`, the request's caller as a request-scoped bean that the authentication
  sets once, `PolicyFacts` beans that give a session its fact loaders, and the request's `PolicySession` from the
  application's one `Policy` bean, on Scala EE CDI 1.0.0. The policy itself is unchanged.
- **Fix: the policy's `prepare` walks collections in plain members** (policy 7.2, draft 0.10, E-PP13; the Anjunar
  stack's F-C4-15). A member such as `var modules: Vector[ApplicationModule]` was taken for an object without rules and
  not entered, so the elements' facts were never loaded and a later decision failed with `FactNotLoaded`. The elements
  of a Scala collection or of an array of objects, a map's values and what an `Option` holds are now entered at the
  same node of the bounds, as a holder's are; a map given as the root of `prepare` gives its values too.

## 1.0.0 (2026-12-08)

The first release: the core `scala-ee-property`, the path artifact `scala-ee-property-path` and the resolution engine
`scala-ee-property-resolution`, for the JVM and Scala.js, and the JavaFX bridge `scala-ee-property-javafx` for the JVM,
on Scala EE Reflection 1.0.1, the release the whole family moves to (Q-P60, Q-P66). What they contain is
described in the [user guide](docs/guide.md) and in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md); the phase reports
in `docs/phase1` to `docs/phase7` record how each part was built and verified.

- **The core** (phases 1 to 4): read-only and writable properties, list, set and map properties, change and
  invalidation listeners, computed values with tracked reads, bindings, batches; queued delivery with a baseline per
  listener; the same behaviour on the JVM, in a native image and on Scala.js.
- **Collections that load on access** (7.9, the ORM's XR-O2): `unload(loader)`, `fill`, `isLoaded` and `load()` on
  list, set and map properties, and `Property.inPropagation`, where a loader can refuse to load.
- **The resolution engine** (phase 3): classifies Reflection's members by declared type into logical properties.
- **Property paths** (phase 6): `PropertyPath`, the selector macro and the capture protocol for consumer DSLs.
- **The API check** (phase 5): MiMa and TASTy-MiMa against the last release from 1.0 on.
- **The JavaFX bridge** (phase 7a): the core's observables as JavaFX's types, values in both directions, lists as an
  unmodifiable mirror; `javafx-base` is provided by the application.
- **The Property Policy** (`scala-ee-property-policy` and its conformance kit `scala-ee-property-policy-testkit`, for
  the JVM and Scala.js; phases PP1 to PP5, [`docs/policy/ARCHITECTURE.md`](docs/policy/ARCHITECTURE.md)): who may
  read and write which logical property, managed visibility, facts and loaders, conditions for queries. Published with
  1.0.0 because Scala EE JSON Mapper's bridge `scala-ee-json-mapper-policy` 1.0.0 depends on it (Q-PP6 allowed it to
  follow later; its API is frozen since PP5).
