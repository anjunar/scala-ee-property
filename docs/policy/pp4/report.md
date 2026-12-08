# Phase PP4 — the consumers: report

**8 December 2026 · draft 0.8 · `docs/policy/ARCHITECTURE.md` 18.2**

PP4 is the consumers', each in its own repository (18.2): the JSON mapper's bridge (its J5b) and one adapter for the
store and for conditions, here the ORM's (XR-PP2). Neither changed the policy's API. This report gathers what they show
for this document; their own reports hold the details: the mapper's `docs/j5b/report.md` (commit `f1b425a` of
`scala-ee-json-mapper`) and the ORM's `docs/pp4/report.md` (commit `a370bb2` of `scala-ee-orm`, E-O31 there). Evidence
here: E-PP10 (`../evidence/E-PP10-pp4-consumers.txt`).

## 1. Acceptance (18.2, row PP4)

| Criterion | Result |
|---|---|
| The mapper's own for J5b (JM 21.2), with A-PP2 | **Met** by J5b: the bridge `PolicyAccess` on the SPI as built, A-J11 verified against the policy as built, the application's 19 rule classes asked through the mapper for five callers, the eight points of XR-PP1; its conformance program identical on HotSpot, in a native image and on Node.js |
| A-PP3 | **Failed as built, then fixed (PP5).** A request-scoped `PolicySession` made by a producer had no client proxy: neither trait was described by Reflection, so its plug-in registered no proxy shape (R131, R136) and CDI refused the deployment. The policy now describes `PolicySession` and `ObjectDecisions` (`@reflect`, as the mapper's `AccessControl`); the ORM's `PolicyCdiSuite` reaches a session through the proxy, generic methods and default arguments included. Section 3 |
| The adapter passes the kit against PostgreSQL (A-PP7) | **Met** by the ORM's `scala-ee-orm-policy` on PostgreSQL 19.0: 30 worlds, 3780 conditions (3540 exact, 240 strict), 14877 decisions compared, no disagreement |
| A-PP9 | **Met** for the ORM's `Ref`: an owner path `leader.get.id` is the reference's own id, read with no statement and the target left unloaded; as a condition it is the foreign key, without a join. On today's Hibernate entities it stays the application's to keep (A-PP9's own text) |
| B-PP5 | **Not measured as such.** J5b measured B-J2 with `permitAll` (unchanged from J4) and not the bridge against it; its F-J5b-6 notes one small object per object, which B-PP2 covers. Declared information (15.2) |

## 2. What the consumers found

* **Owner paths read stored values, also in a consumer's own wrapper.** The ORM's `Ref.id` was a `def` in its trait,
  and the build refused `ownedBy(g.leader.get.id)` with 5.8's message. The ORM made it a `val`; no change here (ORM
  P4-F1). 5.8 holds as written.
* **A section for a universal base class.** Rules on the ORM's `Root` or `Entity` made the completeness check demand
  every property of every described subclass in the registry, the ORM's own test models included. 11.6's advice for
  `AbstractEntity` (a generic helper until the last feature) applies to every such base; the guide says so.
* **Opaque parts are refused by the adapter**, which receives the exact condition or its `strict` form (9.2); the kit
  gives both and the adapter passes both.
* **The store is not tenant-scoped** in the ORM: principals are unique across tenants (ORM P4-F3). Nothing for 8.3.
* **A Reflection-described module in a published jar.** The kit's jar packs its model's descriptors without the TASTy
  files their class files name; MiMa fails on them. `apiCheck` compares the kit's release without them (PP5 report 2),
  as the mapper's did for its own (its commit `b0090c8`). The descriptors are not API.

## 3. A-PP3

11.4 sketched a request-scoped `PolicySession` bean and assumed that its traits, being traits of `def`s, could stand
behind a client proxy as the mapper's SPI does. They could not: a generated proxy dispatches through a descriptor, and
the policy described nothing. The ORM's test (`PolicyBeans.scala`, `PolicyCdiSuite`) showed it on the JVM:

    [warn] [reflection] warning R136 … PolicySessions.session carries @RequestScoped, which requests the proxy shape of its
    result type com.anjunar.scalaee.property.policy.PolicySession, but … is not proxyable: it has no descriptor

The fix is in the policy's module, not in Property's core, CDI or Reflection: Reflection's plug-in runs on `policy/`
with `reflectionScope := ReflectionScope.Annotated`, and the two traits carry `@reflect`. Nothing else of the policy is
described. With it, the same test passes: the bean is a proxy, `on(member)` and `on(member, State.Existing)` (default
arguments), `condition(path)` and `condition(path, Mode.Read)` (a generic method with a default), and a second request
gets a new session. The proxy is generated at build time for every platform, as the mapper's `AccessControl` proxy is,
which J5b and the mapper's CDI program run on HotSpot, in a native image and on Node.js (JM E-J8); the policy's own
proxy was run on HotSpot only, since the ORM's CDI tests are JVM-only. A-PP3 is marked verified for the JVM, with the
other platforms resting on the mechanism that the mapper verified.

What changed with it: `policyForbiddenApiCheck` 0 violations for the policy and the kit; the policy's suites (75 tests)
and its conformance program (24 scenarios, 878 lines, identical on HotSpot, after both links on Node.js and in a native
image); `apiCheck` passes (PP5 report 2). The policy and its kit were published locally again as 1.0.0-SNAPSHOT, so
that the ORM's test compiles against it.
