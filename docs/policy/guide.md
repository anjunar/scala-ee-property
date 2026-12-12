# Property Policy — guide

**The policy's chapter of the user guide (`docs/guide.md`), written with its freeze (PP5, `docs/policy/ARCHITECTURE.md`
18.2).** Artifacts `com.anjunar::scala-ee-property-policy` and, for adapters, `scala-ee-property-policy-testkit`, JVM
and Scala.js. The architecture is `docs/policy/ARCHITECTURE.md`; section numbers below are its own.

The policy says who may read and who may write which logical property of which object (Property 23.5). It is written
once, per type, built at startup, and asked in two ways: per object, by a walk such as the JSON mapper's (decisions),
and per query, by a store such as the ORM's (conditions). Both answers come from one rule (5.2).

## 1. A vocabulary

A vocabulary names the caller's type `C`, the principal's type `K`, and the rules the application's sections use.

```scala
import com.anjunar.scalaee.property.policy.*

final case class Caller(user: Option[UUID], roles: Set[String])

object Access extends PolicyDsl[Caller, UUID]:
  def principal(caller: Caller): Option[UUID] = caller.user          // None: anonymous
  val administrator = caller("administrator")(_.roles("Administrator"))
  val stored        = test[MailTemplate]("stored")((_, t) => !t.builtIn.get)
```

The rules it inherits: `everyone`, `nobody`, `owner` (the caller's principal is the object's owner), `whileNew` (the
object is created by this call), `caller(name)(…)` (the caller alone, evaluated once per session), `test[E](name)(…)`
(the object, typed), `managed(setting)` (the owner's sharing, 8), `asks(fact)(…)(…)` (a fact of the application's own,
7.1). Rules combine with `&&`, `||` and `!`.

`whileNew` is yes for every object the call creates, a nested one too. A document that gives a child without its
identity puts a new object in the place of the stored one, so who may write the holder's property can set on that
new child everything that is writable `whileNew`, also what no rule lets him change on the stored child. A property
that must not change hands that way, such as a child's role or its owner, takes a rule without `whileNew`, or the
holder's property one that only the right callers pass.

## 2. Sections

A section is the rules of one type: `rules[E] { e => … }`. The lambda's parameter is no object; its paths are captured
at compile time (Property 23.4).

```scala
import Access.*

val nickName = Managed("nickName", public = true)

val users = rules[User] { u =>
  ownedBy(u.id)
  readable(u.id); readable(u.version)
  readable(u.nickName, managed(nickName)); writable(u.nickName, owner)
  readable(u.email, owner || administrator); writable(u.email, owner)
  readable(u.info); writable(u.info, owner)
  hidden(u.password)
}

val posts = rules[Post] { p =>
  ownedBy(p.author.get.id)                    // a reference's own id: read without a load (5.8)
  default(read = everyone, write = owner)     // the members Post declares itself and names nowhere else
}
```

* `readable(p)`, `readable(p, rule)`, `writable(p)`, `writable(p, rule)`, `hidden(p)` decide a property. A holder
  declared read-only cannot be `writable`: a compile error with the policy's message.
* `ownedBy(path)` names the owner: a path of stored values (holders, plain members, `Option`, a declared reference
  wrapper's dereference) that ends at `K` or `Option[K]`. A `def`, a `lazy val` or a step through a collection fails
  the build (5.5, 5.8). An object whose type has no `ownedBy` takes its owner from where it is held (5.5).
* `default(read, write)` covers the members the section's own type declares, never a subclass's (5.4; R-PP4).
* A section for a trait applies to its implementations (A-PP5). A section for a base class that every entity
  extends forces every subclass in the registry to be decided; write such grants per class or with a generic helper
  (ORM PP4 report, P4-F2).

## 3. Building

```scala
val policy: Policy[Caller, UUID] =
  Policy.build(resolver, Access, references = OrmReferences)(users, posts /*, … */)
```

The policy is closed (Q-PP2): `build` fails with every problem at once (`PolicyException.problems`) when a property of
a type with rules, or of one of its described subtypes, is decided by nothing, when an owner path is not a stored
value, or when a subtype states its own `ownedBy` below one that has one (5.7). Build it at startup, so that a member
added without a grant fails the deployment with what to write. `resolver` is the `PropertyResolver` the mapper uses too
(F13); `references` declares a reference wrapper such as the ORM's `Ref` (5.8). `policy.describe` prints every
decision, a golden file for reviews (6.3); `policy.coverage(classes)` lists what a consumer binds outside the policy.

## 4. Sessions and decisions

One session per caller and request:

```scala
val session = policy.session(caller)
  .using(Access.sharing, store)               // the loader of the owners' sharings, one call per prepare (B-PP3)
  .onMissing(OnMissing.Fail)                  // the default (Q-PP5); Deny and Load as settings

session.prepare(page, within = Bounds(PropertyPath[User](_.info)), mode = Mode.Read)  // load the facts the walk needs
val d = session.on(user)
d.mayRead(PropertyPath[User](_.email))        // or mayRead(logicalProperty)
d.nested(property, value, model, state)       // an object held by `user`, with its inherited owner
```

A decision never loads (ADR-PP06): what a rule reads from a fact is loaded before the walk by `prepare`
(`prepareAsync` on Node.js, whose loaders answer through a `Future`). A missing fact fails with `FactNotLoaded` naming
fact, question and property, unless the session says otherwise. `session.describe(target)` lists each property with its
access and, for the owner only, the settings he may change (8, F18). A decision allocates nothing; entering an object
allocates nothing for a class marked shareable and one object otherwise (B-PP1, B-PP2).

With the JSON mapper, the bridge does this: `PolicyAccess(session, mapper)` is the mapper's `AccessControl`, and
`PolicyAccess.check` at startup compares resolvers and coverage (JM J5b).

## 5. Conditions for queries

```scala
val c: Condition[User] = session.condition(PropertyPath[User](_.nickName))   // Mode.Read by default
s.query[User].withPred(PolicyConditions.pred(c))                             // the ORM's adapter
```

A condition is the rule's second evaluation over rows (9.2): `Always`, `Never`, `OwnerIs`, `Shared`, `And`, `Or`,
`Not`, and `Opaque` for what a store cannot evaluate (a `test`, an `asks`). An adapter translates exact conditions and
refuses `Opaque`; `condition.strict` replaces each opaque part so that nothing the decision refuses is admitted (9.2).
A search filters by a property only together with its condition, and sorts by a key from the request only where the
caller's condition is `Always` (Q-PP4). `Policy.holds` is the reference interpreter that defines every node.

## 6. Managed visibility

`managed(setting)` reads the owner's sharing of a setting (8.1, 8.2): stored, it admits everyone or the principals it
names; not stored, the setting's default decides (`public = true`: everyone). The store is the application's or the
ORM's (`PolicySharings`: `share`, `unshare`, `removePrincipal`, `removeOwner`, `loader`); the policy loads it through
the vocabulary's fact `sharing`. On an object being created, `managed` and `asks` say no without reading their fact
(8.2 row 0): an object a caller creates needs `whileNew` in its grants.

## 7. CDI

No module of its own (Q-PP9). An application produces the policy as a singleton and the session per request; both
`PolicySession` and `ObjectDecisions` are described by Reflection, so CDI reaches a request-scoped session through
its client proxy, generic methods and default arguments included (11.4, A-PP3):

```scala
@Singleton object Policies:
  @Produces @Singleton def policy(resolver: PropertyResolver): Policy[Caller, UUID] = Policy.build(resolver, Access)(sections*)
  @Produces @RequestScoped def session(policy: Policy[Caller, UUID], caller: CurrentCaller, store: SharingStore): PolicySession =
    policy.session(caller.value).using(Access.sharing, store.loader)
```

## 8. Writing an adapter

An adapter of another store implements the kit's `ConditionAdapter` (`store(world)`, `select(root, condition)`,
`sharings`) over its database and calls `PolicyKit.check(adapter)`; the report must say passed (9.5, A-PP7). The kit
generates worlds, callers and sharings, asks every condition of its model, and compares the rows the adapter selects
with the decisions. The ORM's `OrmKitAdapter` (ORM `poc-tests`) is the example.

## 9. What is not in 1.0

Rules that depend on the route to an object (Q-PP7); hiding elements or rows (3.3); conditions for `test` and `asks`,
which stay opaque (9.2); evaluation in a browser, where the client uses the mapper's `permitAll` (RQ12); a CDI module
(Q-PP9); a Scala Native row (Q-PP10) (18.5). On the ORM's side: sharings loaded with a graph, and conditions a query
adds by itself (ORM PP4 report, P4-F6).
