# A CDI module for the policy (A-P3, Q-PP9)

Status: built for 1.1 on `master`, 2026-12-08 (section 6, E-PP12): sections 2 and 3, Property's part. Section 4's
requests: XR-PP-C1 is built by the JSON mapper, XR-PP-C2 by the mapper and JAX-RS (section 4, "State"). The request: A-P3 of the Anjunar stack plan (`IdeaProjects/ANJUNAR-STACK-PLAN.md`,
approved by the owner on 2026-12-08): "A CDI module for the policy (Q-PP9): the request-scoped caller, the producers,
`prepare` before a mapper call; the stack would otherwise write it in every application". Q-PP9 was decided for the
first build as "not yet, three producer methods are enough" (ARCHITECTURE 11.4, 17); the audit of the stack
(`IdeaProjects/ANJUNAR-STACK-AUDIT.md` 6.2, F-AS20) found what an application writes instead, and that a request-scoped
caller written as a class with a `var` gets no client proxy (E-PP10).

## 1. What an application writes today

The guide's section 7 and ARCHITECTURE 11.4:

| Piece | Today | Generic? |
|---|---|---|
| The policy | `@Produces @Singleton def policy(resolver): Policy[Caller, UUID] = Policy.build(resolver, Access)(sections*)` | No: the vocabulary, the caller type and the sections are the application's |
| The caller of the request | A request-scoped bean the authentication fills; as a class with a `var` it has no proxy (E-PP10) | Yes, but for its type |
| The session | `@Produces @RequestScoped def session(policy, caller, store): PolicySession = policy.session(caller.value).using(Access.sharing, store.loader)` | Yes, but for the fact loaders |
| The mapper's access control | `@Produces @RequestScoped def access(session, mapper): AccessControl = PolicyAccess(session, mapper)` | Yes |
| `prepare` before a mapper call | In the REST glue: `access.prepare(entity, view, Mode.Read)` before `write`, `Mode.Input` before a merge; `prepareAsync` and an await on Node.js | Yes |

## 2. Where each part goes

The dependencies decide it. The policy depends on Property's resolution only; the mapper's bridge
(`scala-ee-json-mapper-policy`) depends on the policy; JAX-RS's mapper glue (`scala-ee-jax-rs-json-mapper`) depends on
the mapper. A module of this repository that named the mapper would make Property depend on a member that depends on
Property, and the release order would need a cycle. So:

| Part | Where | Owner |
|---|---|---|
| The request's caller, the session bean, the fact loaders as beans | `scala-ee-property-policy-cdi`, new, this repository (JVM and Scala.js, as the policy) | Property |
| The access control bean `PolicyAccess(session, mapper)` and `PolicyAccess.check` at deployment | The mapper's repository: a CDI part of its bridge, or two lines of the application | The mapper (XR-PP-C1) |
| `prepare` before each mapper call | The mapper's `AccessControl` SPI, so that no glue writes it: proposed in section 4 | The mapper and JAX-RS (XR-PP-C2) |

## 3. `scala-ee-property-policy-cdi` [P]

```scala
/** The caller of the current request, set once by the authentication's glue (a filter), read by the session. */
@reflect trait PolicyCaller:
  def get: Any                  // IllegalStateException while not set
  def isSet: Boolean
  def set(caller: Any): Unit    // once per request; a second set is an IllegalStateException

/** What a session needs besides the caller: the loaders of the vocabulary's facts and the mode for a missing fact. */
@reflect trait PolicyFacts:
  def bind(session: PolicySession): PolicySession

// The beans of the module
@RequestScoped final class RequestPolicyCaller extends PolicyCaller     // reached through PolicyCaller's proxy
@Singleton object PolicyBeans:
  @Produces @RequestScoped
  def session(policy: Policy[?, ?], caller: PolicyCaller, facts: Instance[PolicyFacts]): PolicySession
```

* **The caller is untyped** (`Any`): CDI makes a generic managed bean `@Dependent` (S §3.1; CDI's C117), so a
  request-scoped holder cannot be `PolicyCaller[C]`. The session hands it to the application's one `Policy[C, K]`
  bean; a caller that the policy's DSL cannot take (its `principal` throws a `ClassCastException`) fails at `session`
  with its class named.
* **The holder is a trait**, its bean a class behind the trait's client proxy: F-AS20's case cannot happen. The module
  generates the client proxies of `PolicyCaller` and `PolicySession` (`reflectionProxyShapes`, as the mapper's CDI module
  does for `AccessControl`).
* **The session** is `policy.session(caller.get)`, then every `PolicyFacts` bean's `bind`, in no defined order (each
  binds its own facts). The injection point `Policy[?, ?]` resolves to the application's one `Policy` bean (CDI's
  unbounded wildcard, CDI 5.1, row "required type with unbounded wildcard"); none or two is the usual deployment
  error.
* **What stays the application's**: the `Policy` producer (its vocabulary and sections), setting the caller, and its
  `PolicyFacts` beans (`session.using(Access.sharing, store.loader)`).
* **Versions.** The module builds on Scala EE CDI 1.0.0 (`scala-ee-cdi-api`; its tests on `-runtime` and `-testkit`),
  released on Maven Central, so that the CI resolves it; nothing of CDI 1.1 is needed. Property's core, resolution
  engine and paths do not depend on it; Scala EE CDI does not depend on Property, so the release order has no cycle.
* Tests: a small model on the CDI test kit (JVM and Node.js): a request with a caller, the session's decisions
  through its proxy in two requests, a fact loader from a bean, the missing caller and the wrong caller's class, the
  missing and the double `Policy` bean as deployment problems.

## 4. Requests to the siblings

* **XR-PP-C1, to the JSON mapper.** A request-scoped `AccessControl` bean from a `PolicySession` bean:
  `PolicyAccess(session, mapper)`, with `PolicyAccess.check(policy, mapper)` when the container starts. Where the
  mapper's CDI module requires exactly one `AccessControl` bean, a library bean would collide with an application's
  own; so a separate artifact that the application adds when it wants the policy as its access control.
* **XR-PP-C2, to the JSON mapper and to JAX-RS.** `prepare` belongs where the mapper's call is: an optional hook of
  `AccessControl`, `prepare(root: Any, reach: Reach, call: <the mapper's own kind of call: write or merge>)` with a
  default that does nothing, called by `JsonMapper.write` and by a merge before their first decision (the bridge's
  `found` is already such a hook for the objects a merge finds; the bridge maps a write to the policy's `Mode.Read`
  and a merge to `Mode.Input`), and an asynchronous variant, `prepareAsync` with the default `Future.unit`, that JAX-RS's
  `JsonMapperFeature` awaits before it calls the mapper where the loaders are asynchronous (Node.js). Then no
  application and no glue writes `prepare`, and the policy's bridge implements both. Today JAX-RS's 12.6 leaves it to
  a `CallPreparation` bean of the application over the bridge's `prepare` and `prepareAsync`; its `MapperCall` names
  the type and the view but not the root object (the entity to write, the merge's target), so even that bean cannot
  be written once for every application. The alternative without the mapper's SPI change, `MapperCall` with the root
  and a `CallPreparation` in a module that depends on JAX-RS and the bridge, puts the policy into JAX-RS's
  dependencies.

**State on 2026-12-08, 20:50** (from the siblings' logs, read only). XR-PP-C1: built by the JSON mapper in `9cfce6a`
(its draft 0.31, 1.1.0-SNAPSHOT published locally), the module `scala-ee-json-mapper-policy-cdi`: `PolicyAccessExtension`
adds a request-scoped `AccessControl` bean, `PolicyAccess(session, mapper)` on the application's `PolicySession` bean and
the mapper bean, and runs `PolicyAccess.check` with the one `Policy` bean when the deployment is validated; it does not
depend on this module, which gives it the session and the session's proxy shape. XR-PP-C2: the mapper's part is built in
`17b2fe1` (its draft 0.30): `AccessControl.prepare(root, reach, call)`, `prepareAsync` and `preparesAsync`, called by the
mapper before a call, and `PolicyAccess` implements them. JAX-RS's part, `JsonMapperFeature` awaiting `prepareAsync`
before it calls the mapper, is not built (JAX-RS `master` at `e928e15`).

**State on 2026-12-08, 21:05.** JAX-RS built its part in `4f1f7da` (its draft 0.22, 1.1.0-SNAPSHOT published locally
at 20:59): where the access control sets `preparesAsync`, `JsonMapperFeature` awaits `prepareAsync` with the root, the
type and the view the call gets, before the writer and before a merge into a loaded object. XR-PP-C2 is met: no
application writes a `CallPreparation` to load a call's facts, and the policy's loaders may answer through a `Future` on
Node.js. Nothing in this module changes for it.

## 5. Not decided here

Whether the stack's authentication sets `PolicyCaller` in a JAX-RS filter or in Scala EE Security's identity store
(the stack's phase C); the policy's own API does not change.

## 6. As built

`policy-cdi/` (artifact `scala-ee-property-policy-cdi`, JVM and Scala.js, in `publishedProjects`), one source,
`PolicyCdi.scala`: `PolicyCaller`, `PolicyFacts`, `RequestPolicyCaller` and `PolicyBeans.session` as section 3 has
them, on `scala-ee-cdi-api` 1.0.0; `reflectionProxyShapes` generates the client proxies of `PolicyCaller` and
`PolicySession`. The beans are discovered like an application's (Reflection's registry, CDI 4.4); an application that
wants its own session producer instead selects it with `@Alternative @Priority`. `policy-cdi-tests/` (not published):
`PolicyCdiSuite` on CDI's test kit with the conformance kit's policy (`KitPolicy`), a `Policy` producer and a
`PolicyFacts` bean of the store's sharings. `policyForbiddenApiCheck` scans the module too: CDI's api, nothing of CDI's
runtime, of Reflection's internals, of the core's internals or of a framework above the policy. The CI's policy step runs
its suites. It is not in `apiCheck` until its first release.

Verified (E-PP12): six tests on the JVM, five on Node.js, on Scala 3.9.0 and 3.10.1:

* Each request has its own caller and session behind the traits' proxies; `prepare` calls the `PolicyFacts` bean's
  loader once per request (for another caller's object: the sharings of `nickName` and `birthDate`), a second `prepare`
  in the same request loads nothing, a new request loads again; the decisions are the policy's (owner, another member,
  an administrator).
* The caller is set once (a second `set` and `null` refused) and only inside a request (`ContextNotActiveException`).
* A session used before the caller is set fails with "no caller is set for this request".
* A caller of another type fails with its class named, on the JVM. **Finding:** on Scala.js a failed cast is undefined
  behaviour (an `UndefinedBehaviorError`, which must not be caught), so the session cannot name it there; the test is
  skipped on Node.js and the trait's documentation says so.
* **Finding:** without a `PolicyFacts` bean the session has no loader, and `prepare` fails at once ("the session has no
  loader for the fact sharing") rather than at the first decision (`OnMissing.Fail`); the policy's 7.1 as built.
* No `Policy` bean is CDI's C201 at the producer's parameter (`Policy[?, ?]`, unsatisfied), two are C202 (ambiguous,
  both producers named): deployment problems, as section 3 says.
