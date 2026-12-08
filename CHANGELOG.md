# Changelog

Scala EE Property follows semantic versioning from 1.0.0 (Q-P48).

## 1.0.0 (unreleased)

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
