# Scala EE Property Policy — Architecture Document

| | |
|---|---|
| Status | Draft 0.11 (2026-12-12): `whileNew` and a child that a document replaces, documented (5.6, the guide, 1; the family's security review, PP-1). Draft 0.10 (2026-12-09, for 1.1 on `master`): `prepare` walks the elements of a Scala collection, an array of objects and the values of a map in a plain member, as it walks a holder's (7.2 step 3; the Anjunar stack's F-C4-15, E-PP13). Draft 0.9 took a `Vector[Module]` in a plain member for an object without rules and did not descend, so the elements' facts were never loaded and the mapper's write failed with `FactNotLoaded` once an element's class had a rule on a fact. Draft 0.9 (2026-12-08): a CDI module, `scala-ee-property-policy-cdi` (11.4, Q-PP9; the Anjunar stack plan's A-P3, approved by the owner on 2026-12-08; `docs/policy/cdi-module.md`, E-PP12): the request's caller and its session as beans, from the application's one `Policy` bean and its `PolicyFacts` beans; the policy itself is unchanged. What the mapper and JAX-RS would do so that no application writes the access control and `prepare` is requested of them (XR-PP-C1, XR-PP-C2). Draft 0.8: phases PP4 and PP5 are done (`docs/policy/pp4/report.md`, `docs/policy/pp5/report.md`, E-PP10, E-PP11), and the policy's API is frozen. The mapper's bridge (J5b) and the ORM's adapter (`scala-ee-orm-policy`) ran against the policy; the ORM's passes the conformance kit on PostgreSQL 19 (A-PP7) and reads owners through its `Ref` without a load (A-PP9). A-PP3 failed as built: neither `PolicySession` nor `ObjectDecisions` was described, so CDI had no proxy for a request-scoped session; both now carry `@reflect` (11.4). The policy and its kit are in Property's `apiCheck`; the guide's chapter is `docs/policy/guide.md`. On 2026-12-08 the owner decided Q-PP5, Q-PP7 to Q-PP10 and Q-PP12 as built, Q-PP6 as recommended, and set B-PP1 to B-PP4 as proposed ("alles wie empfohlen", E-PP11). Draft 0.7: phase PP3 is built and verified (`docs/policy/pp3/report.md`, E-PP8, E-PP9): conditions for queries (the algebra of 9.2, `session.condition(path)`, its simplifications and `strict`), the reference interpreter `Policy.holds`, and the conformance kit `scala-ee-property-policy-testkit`, on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image and on Node.js. The property of 9.5 holds on generated worlds for three kinds of policy, and twelve faults put into it one at a time each failed it (A-PP8). One observation for PP4: an owner path through an unloaded reference gives no owner in memory, while an adapter that compares the foreign key finds one; the kit cannot see it, and 5.8 names the owner path that avoids it. The code was committed locally as `6307966` on the owner's word ("oh ja mache das mal"), so that the mapper's thread could publish the policy locally for J5b, and `Policy.resolver`, which the mapper's bridge asked for (11.2 point 7), as `3df3bb1`, published locally the same way; nothing is pushed. No decision of the owner is reopened. Draft 0.6: phase PP2 is built and verified (`docs/policy/pp2/report.md`, E-PP6, E-PP7): facts and loaders in both forms, `prepare` and `prepareAsync` with `Mode.Input`, `OnMissing`, managed visibility with a store in memory, and descriptions for clients, on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image and on Node.js. The table of 8.2 agrees with `ManagedRule.isVisible` in every case, and the property of 7.2 holds on random graphs, bounds and documents. One finding of the build refined 5.2 and 8.2: a rule on a fact is no on every object the call creates (row 0). On the owner's word of 2026-12-06 ("ja mach das mal weiter und committe mal alles") PP1 and the documents were committed locally, and PP2 after it; nothing is pushed. No decision of the owner is reopened; the budgets PP2 measured are proposed for him to set (15.2). Draft 0.5: phase PP1 is built and verified (`docs/policy/pp1/report.md`, E-PP4, E-PP5): the module `policy/` with its conformance program, test suites and API scan, on Scala 3.9.0 and 3.10.1, on HotSpot, in a native image and on Node.js. One finding of the build sharpened 5.5, 5.7 and 5.8: an owner path reads stored values only. No decision of the owner is reopened. Draft 0.4 was approved by the owner on 2026-12-06 after his review ("Ist okay so...", E-PP2). Q-PP5 to Q-PP10 and Q-PP12 stay open, their recommendations the working assumptions PP1 was built on. His earlier answer "Alles ja so..." of the same day decided the mapper's Q-J17 and Q-J18, which settle XR-PP1 points 1 and 4 (11.2). Draft 0.4: the independent review of draft 0.3 (Q-PP11; `docs/policy/review.md`, E-PP3) found 21 points, three of them high: an object without an owner of its own took the owner of wherever a document placed it (F10), a property that may be written and not read cannot be written through the mapper as built (F1), and a merge needs the facts of read rules, also on objects the mapper's resolver finds (F2). All are worked in (Appendix C). None asks to decide Q-PP1 to Q-PP4 again; the two that touch the effect of a `default` under Q-PP2 (F5, F6) are settled in the sense of that decision (17.3.2). What the mapper has to do for them is gathered in XR-PP1 (11.2). Draft 0.3: written on paper, as the owner ordered the work on 2026-12-06 (step (b) of his answer to the JSON mapper's Q-J3). Nothing is implemented. The owner decided on 2026-12-06 ("Alle Punkte freigegeben") the four questions that shape the design, each as recommended: where the module lives (Q-PP1), what applies to a property that no rule mentions (Q-PP2), the model of managed visibility and who stores it (Q-PP3), and what a search may do with a property the caller sees on some rows only (Q-PP4); and that this document is reviewed independently before anything is built (Q-PP11). Each is recorded with its options, the decision and the words the owner was shown (17.3). What the sibling documents fixed is marked **[D]** with its citation; everything else this document adds is still a proposal **[P]**. No experiment was run for it: it rests on readings of source, on the policy pilot of Property's phase 6 (E-P64), on the bridge of the mapper's proof of concept (E-J3) and on one text count (E-PP1). Draft 0.2 recorded the owner's requirement of the same day that the client uses the mapper with everything allowed and without a policy (RQ12, 2.6): the mapper has that mode as built, and the policy gets none. |
| Project | Scala EE Property Policy: who may read and write which logical property. Decided (Q-PP1, 2026-12-06): a module of the repository `scala-ee-property`, directory `policy/`, artifact `scala-ee-property-policy`, organisation `com.anjunar`, package `com.anjunar.scalaee.property.policy` |
| Date | 2026-12-06 |
| Responds to | The owner's requests, in the original: *"Wir haben extra für SQL und die Property Policy scala-ee-property erweitert. Also über die Properties soll die Property Policy laufen."* (2026-12-05); *"Nicht nur readable und writeable brauchen wir, auch eine MangedProperty wie im anjunar stack backend. Das kannst du sehen bei User Entity dort ist es defininiert"* (2026-12-06); and his order of work, *"Ja, genauso machen, ohne alternative"* (2026-12-06): the mapper's CDI modules, then this architecture on paper, then the policy, then the bridge in the mapper. After draft 0.1: *"Wir brauchen noch einen Modus in dem alles erlaubt ist damit wir im client auch den mapper nutzen können, dort brauchen wir aber keine policy"* (2026-12-06). And the JSON mapper's requirement XR-J5, thirteen points (JM 11.3) |
| Builds on | Scala EE Property, draft 0.19 ("Prop."; above all 12.4, 23.2 to 23.5, 23.8 and 23.9) and its pilot `pilots/…/policy/`; Scala EE JSON Mapper, draft 0.8, and draft 0.9 for its Q-J4 ("JM"; 11, 13.3, 16.3), its SPI as built (`mapper/…/spi/AccessControl.scala`) and the bridge of J0 (`j0/…/policy/PolicyAccess.scala`); Scala EE ORM, draft 0.3 ("ORM"), undecided; Scala EE Servlet, draft 0.2, and draft 0.4 for 7.1 and 12.2 ("Servlet"); Scala EE CDI ("CDI"); Scala EE Reflection 1.0 ("Refl."). The system it replaces, read on 2026-12-06: the schema classes, visibility rules and `ManagedProperty` of `anjunar-stack` (`38b80ce8`, "the application") and the rule SPI of `json-mapper` 1.2.0 ("the old mapper") |
| Scope | The model of rules and grants, their inheritance and defaults, owners, the policy's construction and its checks at startup, decisions per caller and request, rules that read data and how that data is loaded, managed visibility, the same rules as conditions for queries, access as data for clients, the modules and the public API, the integration with Property, the JSON mapper, the ORM, CDI and the servlet layer, platforms, security, budgets, the decisions, risks and questions, and the roadmap |
| Not in scope | An implementation; the mapper's bridge (JM J5b) and the ORM's adapter themselves, beyond what they need from the policy; authentication and what a caller is; the application's process layer, which decides whether an operation may run at all; which rows a query returns |

## How to read this document

Every non-trivial statement carries one of these markers, as in the sibling documents. Section 17 collects the risks, assumptions, questions and requests.

| Marker | Meaning |
|---|---|
| **[R]** | Requirement: the owner's request, a rule of the family, or a requirement a sibling document addresses to the policy. |
| **[D]** | Decided: by the owner for this document, cited by its question (17.3) with the date; or elsewhere, in a sibling document, cited. |
| **[P]** | Proposal of this document. It becomes a decision when the owner accepts it; the larger ones have a decision record (ADR-PP*nn*, section 16), *Proposed* unless the record says otherwise. Later sections build on proposals as working assumptions. |
| **[V]** | Verified, by this project's evidence (Appendix A) or a sibling's, cited by its id (`E-P…` Property, `E-J…` the mapper, `E-O…` the ORM). |
| **(src)** | Read in source code on 2026-12-06; **(doc)** read in a sibling document. A reading is not an experiment. |
| **[A]** | Assumption: designed for, not yet verified. Each names the phase that verifies it (17.2). |
| **[Q-PPn]** | Question for the owner, with options and a recommendation (17.3). |
| **[E]** | Experimental: may ship behind an explicit opt-in, may be removed. |
| **[U]** | Explicitly unsupported in 1.0. |

Identifiers carry the letters PP for this project: ADR-PP*nn*, Q-PP*n*, A-PP*n*, R-PP*n* (risks), E-PP*n* (evidence), B-PP*n* (budgets), XR-PP*n* (requests to the sibling projects). XR-J5 is the mapper's requirement on this project; its thirteen points are cited as "XR-J5.1" to "XR-J5.13".

**Names used throughout.** A *logical property* is what Property's resolution engine makes of a member (Prop. 12.4). A *caller* is who asks: a value of a type the application chooses. A *principal* is the key by which callers and owners are compared, in the application a user's id; an anonymous caller has none. The *owner* of an object is the principal it belongs to. A *rule* is a value that answers yes or no for a caller and an object. A *grant* attaches a rule to one logical property of one type, for reading or for writing. A *policy* is the immutable set of all grants, built once at startup. A *session* is the policy as it applies to one caller during one request, with the data its rules have read. A *fact* is data a rule reads that is neither the caller nor the object: above all a *sharing*, the owner's decision who may see one of his properties; the property is then *managed*, and the stored name under which the decision is kept is its *setting*. A *condition* is a rule in the form a database can evaluate. Reflection's member descriptor is written `MemberProperty` where Property's `Property[T]` could be meant (Prop. 12.6).

## Contents

1. [Executive summary](#1-executive-summary)
2. [Starting point](#2-starting-point)
3. [Goals and non-goals](#3-goals-and-non-goals)
4. [Modules and dependencies](#4-modules-and-dependencies)
5. [The model: rules, grants, owners](#5-the-model-rules-grants-owners)
6. [Sessions and decisions](#6-sessions-and-decisions)
7. [Rules that read data](#7-rules-that-read-data)
8. [Managed visibility](#8-managed-visibility)
9. [Conditions for queries](#9-conditions-for-queries)
10. [Access as data for clients](#10-access-as-data-for-clients)
11. [Integration](#11-integration)
12. [Public API](#12-public-api)
13. [Platforms](#13-platforms)
14. [What the policy guarantees](#14-what-the-policy-guarantees)
15. [Performance and budgets](#15-performance-and-budgets)
16. [Decision records](#16-decision-records)
17. [Risks, assumptions, questions and requests](#17-risks-assumptions-questions-and-requests)
18. [Roadmap and acceptance criteria](#18-roadmap-and-acceptance-criteria)

Appendices: [A — Evidence](#appendix-a--evidence), [B — Sources](#appendix-b--sources), [C — Change log](#appendix-c--change-log)

---

## 1. Executive summary

The Property Policy decides which logical properties of which object a caller may read and write. It is the successor of the application's schema classes and visibility rules: 136 schema classes that restate their entities member by member, and 24 rule classes that are instantiated through CDI and asked per instance and property **[V]** (E-P59, E-PP1). It runs in the backend only **[R]**: the server sends what the caller may read and checks again what it receives (JM 11.4). The client uses the mapper without a policy, with everything allowed **[R]** (the owner, 2026-12-06); that mode is the mapper's own `permitAll`, which is built, and not a mode of the policy (2.6, 11.2).

| Today **(src)** | With the policy |
|---|---|
| A schema class per entity restates its members (715 declarations) | Nothing is restated. Grants name members by canonical paths, checked by the compiler and resolved at startup **[D]** (Prop. 23.5) |
| A rule is a class with two methods, `isVisible` and `isWriteable`; reading and writing are tied together in 24 combinations | A rule is a value. Reading and writing are granted separately, and rules are combined with `&&`, `\|\|` and `!`: seven kinds of rule express all 24 classes (11.6) |
| A rule class asks the object for its owner (`OwnerProvider.owner()`), which needs a way back from every child to its owner | The owner is found once per object by a path and passed down the walk **[V]** (E-P64), along containment as it is before the call (5.5); no inverse member is needed |
| `ManagedRule` loads one setting per owner and property on first use, each with a query of its own | Rules that read data say what they will ask. A session collects the questions of a whole graph and has them answered by one call (7) |
| The search repeats `ManagedRule` by hand as a criteria predicate (`ManagedVisibility.visibleTo`) | One rule has two evaluations: a decision in memory and a condition for a query. Both come from the same value (9) |
| `SchemaHateoas` sends the schema with every entity and adds a link to the setting for its owner | The session describes, per object, what the caller may read and write and which settings he may change. The glue makes links of it (10) |
| A whitelist per schema: a member the schema does not register is neither written nor read; a registered member without a rule class is visible and not writable (`DefaultRule`) | Closed: no grant, no access; a type may state a default of its own; a property nobody decided about fails the start (Q-PP2) |

**What the foundations already fix.**

* Property 23.5 **[D]** (Q-P52): the policy is a consumer in a module of its own above the resolution engine, neither part of Property's core nor of the mapper, so that the mapper, a form layer and an API layer ask the same policy. Property stores no access information and evaluates no rule.
* The pilot **[V]** (E-P64): rules written per type with `rules[User] { u => readable(u.nickName); writable(u.email, Rule.owner); ownedBy(u.id) }` on Property's capture protocol; keyed by one-step paths; inherited along `baseTypes`; applied wherever the type appears, so that a nested entity has rules of its own and a recursive reference needs nothing more; the owner passed down the walk; every path resolved when the policy is built. It needed no change to Property. This document starts from it and keeps its notation.
* The mapper's SPI **[D]** (JM ADR-J07, accepted 2026-12-06): `AccessControl.root`, then per object `mayRead`, `mayWrite` and `nested`, with `ObjectState` as the one fact only the mapper has. The pilot's owner rule passed through it in J0 **[V]** (E-J3). The mapper waits for this document to revise its section 11 and for the policy to build its bridge (J5b).
* The owner's requirement of 2026-12-06 **[R]**: managed visibility as in the application. The owner of an object decides per property whether everybody or chosen users may see it; `nickName` and `image` are public until he decides otherwise. From it follow three things, which the mapper's document records as XR-J5.11 to 13: the settings of one request are loaded together, the same rule is a condition for searches, and the owner gets a link to change a setting.

**What this document proposes [P].**

1. **Rules are values with a known shape** (5.2). A rule is built from seven kinds of leaf: everyone, the caller alone, the owner, "while the object is new", a test on the object, a managed setting, and a fact. Because the policy knows what each kind reads, it can evaluate the caller's part once per request, say in advance which data a graph will need, and turn a rule into a condition for a database.
2. **Grants per type, separately for reading and writing** (5.3, 5.4). `readable`, `writable`, `hidden` and a type's `default`. The nearest explicit grant in the linearisation wins, separately for each access, so that a subclass that adds a write rule keeps the inherited read rule.
3. **A closed policy that is complete by construction** (5.7, Q-PP2, decided). For every type that has rules, every logical property is covered by an explicit grant, by `hidden`, or by a default of its type that states both accesses; otherwise the policy does not build. Exposure by omission and silence by omission both fail the start.
4. **One session per caller and request** (6). It evaluates rules, keeps what they have read, and is what the mapper's bridge, a form layer or an endpoint asks. A policy is immutable and shared; a session is cheap and confined to its request.
5. **Decisions never load** (7). A rule that reads data names a *fact* and the question it will ask. Before a walk, `prepare` goes through the graph once, collects the questions and calls each fact's loader once. After that every decision is a lookup in memory. For a merge it collects what read and write rules ask, and the objects the mapper's resolver finds are prepared where they are found. A question nobody loaded fails closed. This is what makes the same policy work on Node.js, where a decision cannot wait for a database (Servlet Q-S1, ORM 10.1).
6. **Managed visibility is a rule like any other** (8): `managed(setting)`, on a declared setting with a stored name and a default. Its data is a fact, loaded through a store SPI. The policy defines the value an owner's decision has; who persists it is an adapter's business (Q-PP3).
7. **Conditions** (9). `session.condition(path)` gives the caller's read rule for a property as a small neutral algebra over canonical paths: always, never, "the row's owner is this principal", "the owner shares this setting with this viewer", and their combinations. The ORM's adapter, or today a JPA criteria adapter in the application, turns it into SQL. A reference interpreter in the policy and a conformance kit hold the two evaluations together.
8. **Access as data** (10). `session.describe(target, state, owner)` lists, per property, whether the caller may read and write it and, for a managed property of his own, the setting he may change. The mapper's access field and the application's links are built from it.
9. **No new requirement on Property, and no new method in the mapper's SPI** (11.1, 11.2). The bridge implements the SPI as it is built. The mapper changes one meaning, so that a property may be written without being read, as today's secrets are (JM Q-J18, decided); it is asked for a turn between its resolver rounds and for the smaller points of XR-PP1 (11.2).

**The four decisions that shape the design**, taken by the owner on 2026-12-06 as recommended **[D]** (17.3, E-PP2), together with Q-PP11, an independent review before anything is built.

| | Question | Decision |
|---|---|---|
| Q-PP1 | Where does the policy live: in the repository `scala-ee-property` as a module of its own, or in a repository of its own? | In this repository, as `scala-ee-property-policy`, like the path artifact and the JavaFX bridge |
| Q-PP2 | What applies to a property that no rule mentions? | Nothing is allowed. A type may state a default for its own properties, and the policy refuses to build while a property of a type with rules is not decided |
| Q-PP3 | Managed visibility: is today's model kept as it is, and who stores the settings? | Kept: per setting "everybody" or chosen users, one flag for "public until decided"; the policy defines the SPI, the ORM's adapter later ships a ready store, and today's `ManagedProperty` entity can stand behind the SPI until then |
| Q-PP4 | May a search filter and sort by a property the caller sees on some rows only? | Filter: yes, always together with the property's condition, which the adapter adds. Sort by a name from the request: only where the caller's condition is "always" |

**The largest risks** (17.1): one rule has two evaluations that must never disagree (R-PP1); the ORM that would store settings and run conditions is an undecided draft (R-PP2); a walk that prepares facts and the mapper's walk may reach different objects, above all in a merge until the mapper gives the bridge a turn between resolver rounds (R-PP3). R-PP14, secrets that the mapper could not write, is closed by the mapper's Q-J18.

---

## 2. Starting point

### 2.1 The pilot

Property's phase 6 built a policy on canonical paths as a pilot, 193 lines **(src)** (`pilots/…/policy/Policy.scala`) **[V]** (E-P64: `policy-model`, `policy-view`, `policy-write`, `policy-failures`). The mapper's J0 put a bridge of 24 lines on it **[V]** (E-J3). What it has and what it lacks:

| The pilot has | It lacks |
|---|---|
| `rules[E] { e => … }` with `readable`, `writable`, `ownedBy` on the capture protocol; `writable` on a `ReadOnlyProperty` is a compile error with the policy's own message | A caller of the application's type: `Identity(name, userId: Long, admin)` is built in |
| A `Rule` with a name and a function of the identity and the owner | Rules that see the object, its state or loaded data (XR-J5.5, 6, 11); combination of rules |
| Entries per class and property name, found along `baseTypes` | Independent inheritance of reading and writing: an entry of a subclass hides the whole entry of its base class. A default; a way to say "deliberately nothing" |
| The owner as a `Long`, from a one-step path, passed down | Owners of the application's type (`UUID`); an owner reached through a reference (`grant.user.id`) |
| `Policy.build` resolves every path and fails on a wrong one | A check that every property is decided; an error for two rules on one property (the last one wins silently) |
| `view` and `write`, a walk of its own for the pilot's log | An object per caller that the mapper asks (XR-J5.4); answers without allocation (XR-J5.10); conditions (XR-J5.12); access as data (XR-J5.9, 13) |

### 2.2 The application's rules

The application declares access in schema classes: one per entity or row class, a `property(_.member, classOf[SomeRule[…]])` per member, 715 member declarations in 136 classes **[V]** (E-P59). A rule is a class that implements `VisibilityRule[E]` with `isVisible(instance, property)` and `isWriteable(instance, property)`, created through CDI so that it can inject the caller **(src)**. There are 24 rule classes and the old mapper's two defaults **[V]** (E-PP1, recount). A member the schema does not register is neither written nor read: a schema is a whitelist **(src)** (`BeanSerializer`, `BeanDeserializer` of the old mapper).

| Rule class | Named | Visible | Writable |
|---|---|---|---|
| `AdministratorRule`, `AccountAdministratorRule` | 459, 5 | everybody | administrators |
| `AudioLibraryRule`, `VideoLibraryRule` | 2, 2 | everybody | administrators, if the medium belongs to the library (`visibility != null`) |
| `AdministratorOnlyRule` | 54 | administrators | administrators |
| `AdministratorReadOnlyRule` | 43 | administrators | nobody |
| `AdministratorSecretRule` | 1 | nobody | administrators |
| `AdministratorCreateRule`, `MailTemplateIdentityRule` | 3, 3 | everybody | administrators, while the object is new |
| `PublicCreateRule` | 14 | everybody | anybody while the object is new, afterwards administrators |
| `OperatorAdministratorRule`, `OperatorReadOnlyRule`, `OperatorSecretRule` | 26, 7, 3 | as the three administrator rules, for administrators of the operator's own site | |
| `ModuleOfferRule`, `ModuleOfferIdentityRule` | 2, 1 | administrators | the operator; the second only while new |
| `OwnerRule`, `OwnerOrAdministratorRule` | 4, 2 | everybody | anybody while new, afterwards the owner; the second also administrators |
| `PrivateOwnerRule` | 2 | the owner | nobody |
| `CommissionBuyerRule`, `GroupBuyerRule`, `GrantReadRule` | 23, 29, 8 | administrators and the buyer, participant or grantee the object belongs to | nobody |
| `GroupRecordRule` | 3 | as `GroupBuyerRule` | administrators |
| `MailTemplateStoredRule` | 1 | unless the template is a built-in default | nobody |
| `ManagedRule` | 11 | by the owner's setting (2.3) | anybody while new, afterwards the owner |
| `DefaultRule` (also where no rule is named), `DefaultWritableRule` | 1, 8 | everybody | nobody; everybody |

Three observations carry the design:

* **Few inputs.** Every rule reads some of five things: the caller, the object's owner, whether the object is new (`version == -1`, `isNew()`), a member of the object, and, `ManagedRule` alone, data loaded from the database **(src)** (E-PP1).
* **Reading and writing are independent axes.** The 24 classes are combinations of a handful of read rules with a handful of write rules; `AdministratorRule` alone accounts for 459 of 717 uses **[V]** (E-PP1). And the old mapper asks them independently: on input it asks `isWriteable` only, so a member that nobody may read can still be written **(src)** (`AdministratorSecretRule`).
* **Ownership needs the way back.** `UserInfo.owner()` is `user.owner()`: the nested entity holds a reference to its user only so that a rule can ask for the owner **(src)**. The pilot's walk makes that member unnecessary, which fits the ORM draft's model without inverse members (ORM 3.1, JM Q-J1).

A second consumer of the rules is the search: a sort key that arrives with a request is admitted when the schema's rule for that name is one of the two defaults or carries the marker trait `PublicVisibility` (`QuerySurface.isSortable`) **(src)**. The process layer has rules of its own for operations (`Precondition`, for example `UserRules.PropertyOwner`); they are not property rules and stay where they are (3.3).

### 2.3 Managed visibility today

Read on 2026-12-06 in `features/user/domain` **(src)**:

| Part | What it does |
|---|---|
| `ManagedProperty` (entity) | One row per owner and property name: `name`, `visibleForAll`, `users` (many-to-many to `User`), reached through `EntityView`, one per user. `configurableNames` lists the nine names that can have one: `nickName`, `image`, `firstName`, `lastName`, `birthDate`, `street`, `number`, `zipCode`, `country`. `defaultVisibleForAll(name)` is true for `nickName` and `image` |
| `ManagedRule.isVisible` | No owner: no. The caller is the owner: yes. The caller is anonymous and the name's default is not public: no. Otherwise the row decides: none, the default; else `visibleForAll`, or the caller is among `users` |
| `ManagedRule.isWriteable` | The object is new, or the caller is the owner |
| `ManagedVisibilityContext` (request-scoped) | A map from owner and name to the row, filled by one query per pair on first use (with Hibernate's query cache) |
| `ManagedVisibility.visibleTo` | The same rule again as a JPA criteria predicate with two subqueries, written by hand; used by `UserSearch` for `nickName`, `firstName` and `lastName`, so that a search cannot find a member by a name the caller may not see |
| `ManagedProperty.ownersHiddenFromPublic` | The rule a third time, as JPQL, for the sitemap: the authors whose `nickName` the public may not see |
| `UserImageAccessPolicy` | Asks `ManagedRule` directly, without a mapper, whether a profile image may be delivered |
| `SchemaHateoas`, `ManagedPropertyLinks` | With every entity the schema is sent; a configurable property of an object the caller owns gets a link `property` to `GET /core/properties/property/{ownerId}/{propertyName}` |
| `ManagedPropertyProcess`, `ManagedPropertyController`, `ManagedPropertyBootstrapService` | The owner reads and updates a setting; it is created on first read, in a transaction of its own because a GET's entity manager is read-only |
| `User.releaseVisibility` | When a user is deleted, he is removed from every `users` set and his own settings go |
| The browser's `ManagedPropertyControl` | Three choices per property: only me, everyone, selected users (with a user search) |

Nine settings, eleven uses, one of them without a setting: `User.nickName` and `image`, four of `UserInfo` (`id`, `firstName`, `lastName`, `birthDate`), four of `Address`, and `nickName` of a row class of the blog, `BlogPostAuthorSummary`, which is no entity and shares the setting of `User.nickName` **[V]** (E-PP1). `UserInfo.id` is the use without a setting: `"id"` is no configurable name and its default is not public, so `ManagedRule` admits the owner alone **(src)** (`UserInfo.Schema`, `ManagedProperty`; F7). `UserInfo`'s other inherited members (`version`, `created`, `modified`, `links`) are not registered in its schema and therefore never written.

Four properties of this model are worth stating, because the design has to keep or change them knowingly:

1. **A setting is addressed by a bare property name.** `firstName` belongs to `UserInfo` and `street` to `Address`, but the stored name carries no type. That is what lets a row class share `nickName`, and it would let two unrelated members of one owner collide.
2. **"Visible for all" has two reaches.** For `nickName` and `image` it includes anonymous visitors. For the other seven it means every signed-in member: an anonymous caller is refused before the row is looked at. One function, `defaultVisibleForAll`, decides both the default and the reach.
3. **The rule exists three times**: in memory, as a criteria predicate, as JPQL. Nothing but care keeps them equal.
4. **Loading is per pair.** A page of fifty users with two managed properties each asks a hundred times; the query cache hides it on the JVM, and on Node.js nothing could.

### 2.4 What the sibling projects fix

| Fact | Source |
|---|---|
| The policy is a module of its own above the engine; its design is the policy's **[D]** | Prop. 23.5, Q-P52 |
| Canonical paths are the keys; the capture protocol gives consumer DSLs their paths; a policy resolves all its paths when it is built **[D]** | Prop. 23.2 to 23.4, R-P14 |
| A consumer that walks graphs compiles its paths into a tree and walks beside the data; it never builds a path per node **[D]** | Prop. 23.8, R-P19 |
| A static path cannot narrow to a subtype **[U]** | Prop. 23.9 |
| The mapper evaluates no rule. It asks `root` once per call, `nested` once per object, `mayRead` or `mayWrite` once per property that binding and view let through; "changing an object is that object's question"; no element of a collection is hidden **[D]**. As built, a merge asks `mayRead` before `mayWrite` for every key, and compares the subtree of a holder it may not write instead of decoding it **(src)** (JM 9.2, refinements 1 and 2; F1, F19; XR-PP1) | JM 11.1, 11.2, 9.2, ADR-J07 |
| The default for a property without a rule is the access control's, and "the first thing the policy's design has to settle" | JM 11.2 |
| The mapper's access control and resolver are synchronous; under CDI they are request-scoped beans behind client proxies, verified on HotSpot, in a native image and on Node.js **[V]** | JM 11.5, 16.3, E-J8 |
| The browser evaluates no policy **[D]**: the client runs the mapper's `JsonMapper.permitAll` without a policy (decided by the owner on 2026-12-06, JM Q-J4, draft 0.9); what the caller may write travels as data **[E]** | JM 11.4, 13.3, Q-J4 |
| On Node.js a database operation returns a `Future`; nothing may block the event loop; the baseline for servlets there is buffered and asynchronous, direct style experimental **[D]** for Servlet, proposed for the ORM | Servlet Q-S1; ORM 10.1 (Q-O5 open) |
| No suspension inside a `Property.batch`, a delivery or the mapper's phase 2 | Servlet XR-S3, ORM 10.1.1 |
| The ORM's queries capture canonical paths; a tenant restriction is added by its statement compiler; references are `Ref[T]`; there are no inverse members (all proposed) | ORM 3.1, 3.2, 7, 8.1 |

### 2.5 What XR-J5 asks, and where it is answered

| # | The mapper asks of the policy (JM 11.3) | Answer |
|---|---|---|
| 1 | Rules per type, inherited along `baseTypes`, applied wherever the type appears | 5.3, 5.4 |
| 2 | The owner, passed down the walk | 5.5 |
| 3 | Every path resolved when the policy is built | 5.7 |
| 4 | An `AccessControl` for a caller | 6.1, 11.2 |
| 5 | Rules that depend on the object's state | 5.2 (`whileNew`), 5.6 |
| 6 | Rules that read data of the object or of the caller | 5.2 (`test`), 7 |
| 7 | A stated default, and a short form for "everything of this type" | 5.3 (`default`), Q-PP2 |
| 8 | A check against bindings | 5.7 (complete by construction), 11.2 (`coverage`) |
| 9 | What a caller may write on an object, as data | 10 |
| 10 | Answers without allocation per property | 6.2, 15 |
| 11 | Per-user visibility as data, loaded at once | 7, 8 |
| 12 | The same rule as a predicate for queries | 9 |
| 13 | What the owner may change about a property's visibility, as data | 8.4, 10 |

### 2.6 The requests, challenged

* **"The policy runs over the properties."** It does, in the sense Prop. 23.5 gives it: its keys are logical properties and its notation is paths. It does not run *in* the properties: a holder knows nothing of access, and a write through `property.set` in application code is never checked. The policy guards the borders where data enters and leaves (the mapper, a form, an endpoint, a query), not the model.
* **"A ManagedProperty as in the application."** Taken as the requirement it is. Two things are not copied: the name of a setting is declared instead of taken from whichever member carries the rule (8.1), and the rule is written once instead of three times (9).
* **"The policy runs in the backend only."** The backend is not the JVM only: the servlet container must run on Node.js **[R]** (Servlet), so the policy is shared code for the JVM, a native image and Scala.js, and must not assume that a decision can wait for a database (7.4).
* **"A mode in which everything is allowed, so that the client can use the mapper; there we need no policy."** (2026-12-06) The mode exists, and it is the mapper's: `AccessControl.permitAll`, and `JsonMapper.permitAll` as the mapper built on it, "for the browser, tests and tools" **(src)** (JM 11.4, 15.1; built in J2, measured in B-J3). It is not made a mode of the policy, for three reasons. A client that needs no policy should not link one: a policy that permits everything would put the module into the browser's bundle only to answer yes. "Closed" would become a switch, and a switch can be set on a server. And the mapper already refuses to be built without naming its access control, so that "everything allowed" is always written out where it is chosen (JM 6.2, R-J6). The closed default of Q-PP2 is therefore the default *of a policy*; where no policy is used, nothing of this document applies. The owner's sentence also decided the mapper's Q-J4, as that document recommended; the mapper's draft 0.9 records it **[D]** (JM Q-J4).
* **"The same rule as a condition."** Not every rule has a form a database can evaluate: a test on the object is a Scala function. The design gives each kind of rule its condition where one exists and says "opaque" where none does, and an opaque condition never widens what a query returns (9.2).

---

## 3. Goals and non-goals

### 3.1 Requirements

| | Requirement | Source |
|---|---|---|
| RQ1 | Read and write access per logical property, per caller | **[R]** the request; Prop. 23.5 |
| RQ2 | Rules per type, inherited, applied wherever the type appears; the owner passed down | **[R]** XR-J5.1, 2; the pilot |
| RQ3 | Managed visibility: the owner decides per property between everybody and chosen users; a stated default; the owner always sees; an anonymous caller sees only what is public | **[R]** the owner, 2026-12-06; XR-J5.11 |
| RQ4 | The data such rules read is loaded together, per request | **[R]** XR-J5.11 |
| RQ5 | The same rule is a condition for queries | **[R]** XR-J5.12 |
| RQ6 | The owner learns, with the data, which settings he may change | **[R]** XR-J5.13 |
| RQ7 | A wrong rule fails the start, not a request | **[R]** XR-J5.3; R-P14 |
| RQ8 | The mapper's SPI is implemented by a bridge; the policy does not depend on the mapper | **[D]** JM ADR-J07; Prop. Q-P52 |
| RQ9 | The JVM, a native image and Scala.js on Node.js from one source; no run-time reflection, no bytecode generation; Scala annotations only | **[R]** the family's rules |
| RQ10 | The backend only: nothing is evaluated in a browser | **[R]** the request; the owner, 2026-12-06 ("dort brauchen wir aber keine policy"); JM Q-J4 |
| RQ11 | The application's 24 rule classes can be expressed | **[R]** JM 21.2, acceptance of J5b, which counts the 19 that extend `VisibilityRule` directly (E-PP1) |
| RQ12 | The client uses the mapper with everything allowed and without a policy; nothing of the policy is linked into a client for it | **[R]** the owner, 2026-12-06. Met by the mapper as built: `AccessControl.permitAll`, `JsonMapper.permitAll` **(src)** |

### 3.2 Goals

1. **One definition per rule**, from which the decision in memory, the condition for a query and the description for a client follow.
2. **Closed and complete**: what nobody granted is refused, and what nobody decided is reported before the first request.
3. **Decisions without I/O**, so that a walk never waits and never issues a query per object.
4. **Small**: one model of rules, one session, one SPI for data. An application writes grants, a handful of caller rules and its settings; it writes no rule class.
5. **Readable**: the whole policy prints as a table that a test can pin (6.3).

### 3.3 Non-goals

* **Authentication, and what a caller is.** The application builds its caller value.
* **Operations.** Whether a caller may run "delete this account" is the process layer's precondition, as today. The policy and the process layer can share caller rules; nothing else.
* **Rows.** Which objects a query returns, and whether a caller may load an object at all, is decided by the query and by the mapper's resolver (JM 9.4). The policy offers conditions (9), it filters nothing itself. No element of a collection is hidden (JM 11.1 **[U]**).
* **Enforcement inside the model.** No interceptor on `Property.set` (2.6).
* **A policy language outside Scala**, roles and permissions as stored data, an administration UI. Rules are code; what is data is what an owner decides (8).
* **Evaluation in the browser** **[R]** (RQ10, RQ12). Nothing prevents linking the module there; nothing is designed for it, and the client's mapper does not need it.
* **A policy, or a session, that permits everything.** The mode without a policy is the mapper's (2.6). Code that asks the policy itself runs in a backend, where "everything" is a caller the application defines and grants name.
* **Rules that depend on the route** to an object (a city readable under `addresses` but not under `home`, Prop. 23.5). The application has none; 5.4 says why the keys leave room (Q-PP7).

---

## 4. Modules and dependencies

### 4.1 Modules

| Module | Platforms | Content | Where |
|---|---|---|---|
| `scala-ee-property-policy` | JVM, Scala.js | Rules, the DSL, `Policy`, `PolicySession`, facts and loaders, managed settings and sharings, conditions with their reference interpreter, descriptions | this repository, `policy/` (Q-PP1) |
| `scala-ee-property-policy-testkit` | JVM, Scala.js | The conformance kit for adapters: generated graphs and settings, and the check that an adapter's store and its translation of conditions agree with the decisions (9.5). Test scope of its users | this repository (Q-PP1) |
| `scala-ee-json-mapper-policy` | JVM, Scala.js | The bridge: the mapper's `AccessControl` on a session (11.2) | the mapper's repository, J5b |
| `scala-ee-orm-policy` | JVM, Scala.js | A store for sharings on the ORM, conditions as the ORM's predicates (11.3) | the ORM's repository, once the ORM exists (XR-PP2) |
| An adapter on JPA criteria and today's `ManagedProperty` | JVM | The same two things for the application as it is, if it moves before the ORM (JM Q-J5) | the application |

No CDI module is proposed for the first build: the policy, a session and the mapper's access control are produced by three producer methods of the application (11.4). Whether one follows, as for Validation and the mapper, is Q-PP9. Since 1.1 one does: `scala-ee-property-policy-cdi` (`policy-cdi/`, JVM and Scala.js), on Scala EE CDI's api, which does not depend on Property (11.4).

### 4.2 Dependency directions

```text
 scala-ee-reflection-api        scala-ee-property (core)
        ▲         ▲                    ▲
        │   scala-ee-property-path     │
        │         ▲                    │
   scala-ee-property-resolution ───────┘
                  ▲
        scala-ee-property-policy                 rules, sessions, facts, conditions; knows no JSON, no SQL, no CDI
          ▲                    ▲
 scala-ee-json-mapper-policy   scala-ee-orm-policy
   (also: the mapper)            (also: the ORM)
```

Rules **[P]**:

* The policy depends on Property's three artifacts and on Reflection's api, and on nothing else of the family. It names no type of the mapper, the ORM, CDI, Validation or the servlet layer; its scan forbids their packages, `java.lang.reflect`, `jakarta.` and `javax.`.
* Nothing below depends on it: Property's core, the path artifact and the engine are unchanged (11.1).
* Adapters depend on the policy and on the framework they adapt. The mapper and the ORM themselves never depend on the policy (JM ADR-J07; ORM 10.2 keeps its adapters optional in the same way).
* The policy uses the core only for the holder types in its operators' signatures (`readable(p: ReadOnlyProperty[T])`), as the pilot does.

### 4.3 Packages and build

`com.anjunar.scalaee.property.policy` holds the public API, `…policy.internal` the compiled form of a policy and the evaluator. The build is the repository's: sbt 2.1, Scala 3.9.0 with 3.10.1 as Next, `projectMatrix` rows for the JVM and Scala.js, conformance programs whose logs are compared with golden files on HotSpot, in a native image and on Node.js after `fastLinkJS` and `fullLinkJS`. No `lazy val` in library code; what is found on first use goes into a concurrent map, as in the engine and the mapper. A Scala Native row is not proposed (Q-PP10).

---

## 5. The model: rules, grants, owners

All of this section is **[P]** (ADR-PP01 to ADR-PP04). Signatures are sketches; phase PP1 settles them (18).

### 5.1 The caller and the principal

The policy does not define what a caller is. The application chooses a type `C` and tells the policy one thing about it: its principal, of a type `K`. Both types are fixed once, in an object that is the application's vocabulary of rules:

```scala
// the application's caller: an immutable value, built once per request after authentication
final case class Caller(user: Option[UUID], roles: Set[String], operator: Boolean)

object Access extends PolicyDsl[Caller, UUID]:                 // C = Caller, K = UUID
  def principal(caller: Caller): Option[UUID] = caller.user    // None: anonymous
  val administrator = caller("administrator")(_.roles("Administrator"))
  val operator      = caller("operator")(c => c.roles("Administrator") && c.operator)
  val member        = caller("member")(_.user.isDefined)
```

* **A value, not a bean.** Today's `CurrentIdentity` is request-scoped and loads the user entity on first access **(src)**. A rule must not load (7), so the caller is what authentication already knows: an id, roles, flags. The application builds it once per request.
* **Principals are compared with `==`.** `K` is the type of the member that names an owner (`User.id`), so that the compiler checks `ownedBy` (5.5).
* **Why a vocabulary object.** Rules that read the caller are functions of `C`; with the type fixed in one place, `rules[User] { … }` needs no type argument for it and no cast, and the three caller rules of the application (administrator, operator, member) have one home. The alternative, a caller interface defined by the policy, would have the policy decide what a role is (ADR-PP02).

### 5.2 Rules

A rule is an immutable value with a name. It is one of seven kinds of leaf, or a combination:

| Rule | Allows when | Reads | Evaluated | As a condition (9) |
|---|---|---|---|---|
| `everyone`, `nobody` | always, never | nothing | when the policy is built | always, never |
| `caller(name)(C => Boolean)` | the function says so | the caller | once per session | always or never |
| `owner` | the caller's principal is the object's owner (5.5) | caller, owner | per object | "the row's owner is this principal"; never for an anonymous caller |
| `whileNew` | the object is created by this call (5.6) | the object's state | per object | never: a stored row is not new |
| `test[E](name)((C, E) => Boolean)` | the function says so | the object | per object | opaque |
| `managed(setting)` | the owner's sharing of the setting admits the caller (8.2) | caller, owner, a fact | per object, from loaded data; no on an object the call creates | "the owner shares this setting with this viewer" |
| `asks(fact)(question)(decide)` | the function says so, given the fact's answer (7.1) | caller, owner, object, a fact | per object, from loaded data; no on an object the call creates | opaque in 1.0 |
| `a && b`, `a \|\| b`, `!a` | as the operators say | what the parts read | short-circuit, left to right | the same combination, simplified |

* **Why kinds and not just functions.** The pilot's rule is a function `(Identity, Option[Long]) => Boolean`. A function can be called and nothing else. Because the policy knows what each kind reads, a session evaluates the caller's leaves once and keeps the answers; `prepare` knows which data a graph will ask for before anything is asked (7.2); a rule has a second form for a database (9); and the policy prints as text (6.3). The price is that a rule outside the seven kinds is a `test` or an `asks`, which are functions again and therefore opaque to a database.
* **`owner` is the owner alone.** The pilot's `Rule.owner` included administrators; the application has both `OwnerRule` and `OwnerOrAdministratorRule` **(src)**. Here `owner || administrator` says the second. An object without an owner has no owner that anybody could be, an anonymous caller included: `owner` is no for both (F21).
* **`test` is typed by the class it reads.** `test[MailTemplate]("stored")((_, t) => !t.builtIn.get)`. It may be attached to a property of `E` or of a subtype of `E`; anything else fails when the policy is built. It reads the object through ordinary members, and it must not load: what it needs beyond the object is a fact.
* **An object that does not exist yet.** The mapper asks before it constructs, and passes no object (JM 11.1). A `test` is then no, without calling the application's function (F17). Today's rules guard the same case by hand (`instance != null` in `AudioLibraryRule`) **(src)**.
* **A rule on a fact is no on an object the call creates** (PP2, report 4.1). `managed` and `asks` are no on every object whose state is `New`, constructed or not, without reading the fact and without calling the application's functions. Such an object's owner can come from the document itself (a diary's writer), so no `prepare` before the call could know the question; and nothing of it is stored yet that a sharing could show. For `managed` this is row 0 of 8.2, today's `instance == null` **(src)**. A grant that is to admit somebody to an object the call creates says so with `whileNew`, as `writable(p, whileNew || owner)` does today. A `test` keeps F17: it reads the object in memory, so a constructed new object is tested.
* **Three values inside.** A session evaluates a rule to yes, no, or *open*: it depends on a fact that is not loaded. `&&` and `||` short-circuit, so `owner || managed(s)` is yes for the owner without the fact. An open result is never returned as a decision (7.3).
* **Names.** A leaf has its name; a combination is rendered from its parts, `whileNew || owner`. A name appears in the policy's description and in explanations, never in a document.

### 5.3 Grants

The pilot's notation is kept. Rules are written per type, in a section:

```scala
import Access.*

val entities: TypeRules[Caller, UUID] = rules[AbstractEntity] { e =>   // the members every entity inherits, once
  readable(e.id)
  readable(e.version)
  readable(e.created)
  readable(e.modified)
  readable(e.links)
  hidden(e.tenant)
}

val users: TypeRules[Caller, UUID] = rules[User] { u =>
  ownedBy(u.id)                                             // a user belongs to himself
  readable(u.nickName, managed(Profile.nickName))           // the owner's setting decides (8)
  writable(u.nickName, whileNew || owner)
  readable(u.info)                                          // no rule: everybody
  writable(u.info, whileNew || owner)
  readable(u.emails, owner)
  writable(u.password, owner)                               // write-only: never read
  hidden(u.locked)                                          // decided: not through the policy at all
}
```

The example shows each operator once; `password` stands for a member that is written and never read, which the application's `User` does not have **(src)**; its site secrets are such members (`AdministratorSecretRule`). The mapper as built cannot write such a property yet (11.2, F1). The user feature as it is appears in 12.2. A section's type carries the vocabulary's two types, so that a section written with another vocabulary does not compile into the policy (F21).

| Operator | Meaning |
|---|---|
| `readable(p)`, `readable(p, rule)` | The read rule of the logical property `p`; without a rule, `everyone` |
| `writable(p)`, `writable(p, rule)` | The write rule. On a holder declared `ReadOnlyProperty` it is a compile error with the policy's message; on a plain member that cannot be written it fails when the policy is built **[V]** (E-P64) |
| `hidden(p)` | Decided: nobody reads or writes `p`. It differs from saying nothing only in that the policy knows somebody decided (5.7) |
| `default(read = r, write = w)` | The rules of every logical property that this type declares itself and that has no entry in this section; each of the two is optional. Only a default that states both decides a property by itself (5.7, Q-PP2) |
| `ownedBy(p)` | The path to the principal an object of this type belongs to (5.5) |

* A grant names **one step**: a property of the section's type. A longer path fails when the policy is built, as in the pilot, with the message that the nested type has rules of its own.
* What a write grant allows is the mapper's table (JM 11.1): a scalar or plain member may be set, a nested object replaced; elements of a list, set or map may be added, removed, replaced and reordered. JM 11.1 says that changing a nested object's own properties is asked of that object alone. The mapper as built also asks the holder: for a holder that may not be written it compares the incoming subtree with the current value and does not descend, as the old mapper did **(src)** (`Reader.scala`, JM 9.2 refinement 1; F19). **[D]** The mapper's document settled it as built (JM Q-J17, decided by the owner on 2026-12-06): a write grant on a nested object's property needs a write grant on its holder; whoever may edit the comments of a post may also add and remove them.
* A type has **one section**. A second section for the same type, and two entries for the same property and access, fail when the policy is built: the pilot lets the last one win silently **(src)**, and a contradiction must not be settled by order.
* A generic helper writes the same grants for several types, as in the pilot: `def entityRules[E <: AbstractEntity: TypeToken] = rules[E] { e => … }` (Prop. 23.3). Rules are keyed by the class, so `rules[Data[User]]` and `rules[Data[Post]]` are two sections for one type and fail the build (F21).

### 5.4 Which rule applies

For a property `p` of an object of class `K`, and for reading and writing separately:

1. Go through `K`'s linearisation (`ClassDescriptor.baseTypes`, `K` first). The first class whose section has an entry for `p` and this access, a grant or `hidden`, gives the rule.
2. Otherwise the class that declares `p`'s member (`Member.declaringClass`) gives its `default` for this access, if its section has one.
3. Otherwise the access is refused.

* **Separately for each access.** In the pilot an entry of a subclass replaces the base class's whole entry, so `writable(u.id, administrator)` in `User` would take away the `readable(e.id)` every entity inherits **(src)**. Here the subclass's write rule and the inherited read rule both apply. `hidden(p)` in a subclass ends both.
* **A default does not travel.** It covers the properties its own class declares, in that class and in every subclass, and nothing a subclass adds. A default in `AbstractEntity` therefore says what happens to the members it declares, and cannot expose `User.password`. This is the "short form for everything of this type" that XR-J5.7 asks for, made narrow on purpose (R-PP4).
* **Base classes with rules must be described.** Reflection gives a member flattened from an undescribed base class the first described subclass as its declaring class **(src)** (`Descriptors.scala`; F21). Each entity's `default` would then cover `id` and `version`. A base class that has a section, or whose members a default should not cover, is therefore inside Reflection's scope; `build` checks that every class named by a section is described.
* **Traits count.** A rule written for a described trait applies to its implementations, since `baseTypes` lists it **[A]** (A-PP5).
* **Type arguments do not.** Rules are keyed by the class, as in the pilot: `Data[User]` and `Data[Post]` share the rules of `Data`. The completeness check asks Reflection for the subtypes of the class itself, not of an applied type, since `subtypesOf` filters by conformance when the type has arguments **(src)** (F21).
* **Subtypes of the data, not of the path.** The class is the object's own, found through Reflection's registry, so a subtype's rules apply where a base type is declared. That is the reason rules are per type and not per path (Prop. 23.5).
* **No rule by route [U].** The key is class and property. A rule that depends on how an object was reached would add a tree of paths beside the table; nothing in the application needs it (3.3). One input of a rule does depend on the route: the owner of an object whose type has no `ownedBy` is that of its holder (5.5). The rule is the same on every route; who counts as the owner may differ (F3).

### 5.5 Owners

`ownedBy(p)` names, for a type, the path to its owner's principal:

```scala
rules[User]       { u => ownedBy(u.id) … }
rules[Commission] { c => ownedBy(c.buyer.get.id) … }        // through a reference to the buyer
rules[UserInfo]   { i => … }                                 // none: it belongs to the user it is nested in
```

* **The owner is found when the walk enters an object** and kept for that object's properties. If the object's type has an `ownedBy`, looked up along the linearisation, the owner is the value of its path; a path that yields no value (`null`, `None`) means the object has no owner, as today, where an object whose `owner()` is `null` is refused **(src)** (`ManagedRule`; F16). If the type has no `ownedBy`, the object inherits the owner of the object that holds it. This is the pilot's rule **[V]** (E-P64). So `UserInfo` and `Address` need neither a member that points back to their user nor a rule that follows it, and `CommissionAnswer` and `CommissionConsentRecord` take the buyer of their commission from the walk.
* **Only along containment, as it is before the call** (F10). An existing object inherits its holder's owner only if the holder holds it at that property *before* the call: `nested(p, value, …, Existing)` compares `value` with the current value of `p` by identity, and for a collection with its elements (one identity set per collection and call). An existing object that a document places somewhere else, under a holder that does not hold it, has no owner there, and `owner` and `managed` refuse. Today the rule reads the owner from the object's own back-reference **(src)** (`Address.owner()`, `UserInfo.owner()`, `EMail.owner()`), so a caller cannot take somebody else's address by putting it into his own document; without the back-reference, which 11.6 and the ORM's model remove (ORM 3.1), this comparison is what keeps that true. It does not depend on the resolver.
* **A path of several steps**, through scalar holders, plain members and `Option` only, each a stored value: a step through a collection fails when the policy is built, and so does a step whose member computes its value, a `def`, a `lazy val` or a Java bean getter, unless it is the dereference of a declared reference wrapper (5.8). A computed member may load or throw, which reading an owner must not (14.1 row 2), and it is how a wrapper that is not declared shows (PP1, report 4.1). Its last step has type `K` or `Option[K]`; anything else is a compile error in `ownedBy`, with the policy's own message through catch-all overloads, as the pilot has for `writable` (F21). The pilot allowed one step and a `Long`; PP1 verified paths through holders, an `Option`, a plain member and a declared wrapper **[V]** (A-PP1, E-PP4).
* **An object that does not exist yet** (the mapper asks before it constructs, JM 11.1) belongs to the owner of the object that will hold it.
* **An object reached on two routes** may have two owners when its type has no `ownedBy`: an image shared by two profiles is the application's case **(src)** (`UserImageAccessPolicy`). Each route decides with its own owner, as the mapper asks once per route (JM 8.5); `prepare` keys what it has visited by object, owner and state (7.2, F3).
* **A root without an owner of its own** has none, and `owner` refuses. Who starts a walk at a nested object can say whom it belongs to: `session.on(info, owner = Some(userId))`.
* **Reading the owner is a read of the object as it is**, before any write of the same call: the mapper asks in phase 1, which changes nothing that exists (JM 9.1). A document can neither change the owner path of an object it changes nor attach an existing object to a holder to inherit its owner (above).
* An object has one owner. Access for several principals is what a sharing is (8); access for the participants of something is a `test` or a fact.

### 5.6 The object's state

A decision can depend on one thing that is neither caller nor data: whether the object is created by this call. The policy has its own two values, `State.Existing` and `State.New`; the bridge passes the mapper's `ObjectState` through (JM 11.1), any other user says which it is. `whileNew` replaces the application's `version == -1` and `isNew()` **(src)**, which read the same fact from the entity.

`whileNew` says nothing about whether the caller may create the object at all. That is the resolver's answer in the mapper (JM 9.4) and the process layer's precondition. A grant `writable(p, whileNew)` means: whoever was allowed to create it may give it this value. A nested object without its identity in the document is created by the call as well, in place of the stored one; who may write the holder's property may give the new child every `whileNew` value (the guide, 1; the family's security review of 2026-12-12, PP-1).

### 5.7 Building a policy, and what fails at startup

```scala
val policy: Policy[Caller, UUID] =
  Policy.build(resolver, Access, references = Ref.policySupport)(entities, users, infos, addresses)
```

`build` resolves every path through the engine, compiles the sections into a table per class, and checks. Each failure is a `PolicyException` that names the type, the property and the cause, and all failures of one build are reported together:

| Failure | Example |
|---|---|
| A path does not resolve (R-P14) | a path a framework builds from names at run time (`PropertyPath.fromSteps`); in the DSL a member Reflection does not describe is a compile error of the capture protocol |
| A grant of more than one step | `readable(u.info.get.firstName)` in `rules[User]` |
| `writable` on a property that cannot be written | a plain `val` |
| Two sections for one type; two entries for one property and access | the same `TypeRules` passed twice; `rules[Box[User]]` and `rules[Box[Post]]` |
| A `test[E]` on a property of a type that is not `E` or a subtype | |
| An `ownedBy` path through a collection, or through a member that computes its value (5.5), such as the `get` of a reference wrapper that is not declared (5.8) | `ownedBy(p.author.get.get.id)` built without a `ReferenceSupport` |
| An `ownedBy` in a subtype of a type that already has one, along the linearisation (F11) | `rules[GhostPost] { g => ownedBy(g.writer.get.id) }` below `rules[Content] { c => ownedBy(c.author.get.id) }` |
| A class named by a section that Reflection does not describe (5.4) | |
| A section written with another vocabulary object (F21) | |
| Two settings with one name | `Managed("nickName")` declared twice (8.1) |
| Two facts with one name (7.1) | `Fact[UUID, Set[UUID]]("friends")` declared twice |
| A `managed` of another vocabulary object, whose fact `sharing` the session never loads (F21) | `Other.managed(Profile.nickName)` in a section of `Access` |
| **A property nobody decided** | below |

An owner path per subtype would let a decision read one owner and a condition, which knows declared types only, another (9.1). The application has no such subtype as far as was read **[A]** (A-PP10).

**Complete by construction** (Q-PP2). For every type that has a section, and for every described subtype of it (`registry.subtypesOf`), each logical property of its model must be decided. A property is decided when step 1 of 5.4 finds an entry for it, a grant for either access or `hidden`, or when the class that declares it has a `default` that states **both** accesses. A property that is granted for reading only is decided, and its writing is refused. A `default` that states one access gives that access to the properties of its class that are decided otherwise, and decides none by itself (F5): `default(write = whileNew || owner)` in `rules[User]` saves the write grants, but a member added to `User` tomorrow still fails the start until somebody writes `readable` or `hidden` for it. A property that is not decided fails the build, with a message that lists all of them:

```text
[scala-ee-property-policy] 2 properties are not decided:
  User.nickNameKey (declared in User): add readable, writable or hidden to rules[User], or a default
  Admin.permissions (declared in Admin): Admin has no rules; it inherits those of User for 11 properties
```

Each line names the remedy that works (PP1, report 4.3): the section of the declaring class where it has one, with `or a default`; the class's own section where the declaring class has none, without it, since a `default` covers its own class's members only; and both classes where neither has rules ("neither GhostPost nor Post has rules; GhostPost inherits those of AbstractEntity for 6 properties"). With other problems the message reads "the policy cannot be built: N problems, and M properties are not decided:" and lists both; `PolicyException.problems` holds the lines.

This closes both gaps a closed policy leaves. A member added later cannot become readable by omission, because nothing is readable without a grant; and it cannot silently vanish from every document either, because the build fails until somebody writes `readable` or `hidden`. The exception is deliberate: a member that the declaring type's `default` covers for both accesses is decided by that default (R-PP4).

A class without a section and without a base type that has one is outside the policy: every access to it is refused. `policy.coverage` lists, for a set of classes, those without rules; the mapper's bridge compares it with the bound classes at startup (XR-J5.8, 11.2).

**A section for a base class puts every described subtype under the check at once** (F6). With `rules[AbstractEntity]` every entity of the application has to be decided before the policy builds. That is the decision of Q-PP2, and it is kept; an application that migrates feature by feature therefore does not write a section for its base class until the last feature has moved, and writes the base class's grants with a generic helper into each migrated type instead (11.6).

### 5.8 Reference wrappers

A reference type such as the ORM's `Ref[T]` stands between an object and the object it refers to; its step `get` reaches a target that may not be loaded (ORM 3.2). Property does not treat wrappers: a path through one has the step `get`, and every consumer meets it (Prop. 23.3) **(doc)**. Without help the policy would meet `Ref` as a class without rules, refuse it, and stop there (F12). So `Policy.build` takes a small SPI **[P]**:

```scala
trait ReferenceSupport:
  def isReference(cls: ClassDescriptor[?]): Boolean
  def dereference: String                          // the member that reaches the target: "get"
  def target(reference: AnyRef): AnyRef | Null      // the loaded target, or null; never loads
```

* **A dereferencing step is transparent.** No rule is asked for it, and it changes no owner: the target's own type decides, with its own `ownedBy` or the owner of the holder of the reference.
* **`prepare` follows loaded targets only**, through `target`. An unloaded reference is not walked; the mapper does not reach its target either.
* **Owner paths and conditions** compose through the target (`Post.author.get.id`); a store adapter that can compare a foreign key without a join translates that step (ORM 7.2; XR-PP2). An owner path that ends at the reference's own id (`Ref.id`) is a member of the wrapper and needs no dereferencing.
* **An unloaded reference gives no owner in memory** (F16), for the decision and for the reference interpreter alike **[V]** (E-PP8). A store adapter that compares the foreign key finds the owner on the same row, so for an object whose reference was not loaded the decision refuses what the condition admits (the stricter side is the decision's, so nothing leaks, but the two evaluations differ, R-PP1). The kit's graphs load every reference, so it cannot see this (PP3, report 4.2). An application whose ORM loads references lazily writes the owner path through the wrapper's own id (`ownedBy(p.author.get.refId)`, the line above), on which both evaluations agree.
* The mapper's reference SPI is still open (JM 16.4); when it reaches a target, it calls `nested` at the same position, so that the decision sees the same owner as here (XR-PP1).
* **A wrapper that is not declared** cannot be recognised by the build: Property resolves its step `get` as a member like any other (Prop. 23.3), and draft 0.4's promise that such a step fails the build had no mechanism (PP1, report 4.1). It fails through the rule of 5.5 instead: a wrapper's `get` reaches a target that may not be loaded, so it computes its value, and an owner path reads stored values only **[V]** (E-PP4):

  ```text
  rules[Post]: ownedBy(Post.author.get.id) reads Ref[User].get, a def, which computes its value; an owner path reads
  stored values only, and the step through a reference wrapper is declared by a ReferenceSupport (5.5, 5.8)
  ```

  A grant names one property and reads nothing, so it is not affected; a wrapper whose target is a stored `val` reads nothing either, and passes (report 8).

---

## 6. Sessions and decisions

### 6.1 The session

**[P]** (ADR-PP05) A policy is immutable, built once and shared by all threads. What belongs to a request is a session:

```scala
val session: PolicySession = policy.session(caller)          // one per caller and request
```

| | `Policy` | `PolicySession` |
|---|---|---|
| Lives | as long as the application | as long as a request or a job step |
| Holds | the compiled tables per class, the resolved owner paths, the settings | the caller and his principal, the answers of the caller's rules, the facts loaded so far, the loaders |
| Threads | shared | confined to its request; on Node.js to the turns of one request |
| Cost | built at startup | one small object; nothing is evaluated until it is asked |

The name follows the ORM's `Session`, which has the same lifetime and the same reason (ORM 4.1). Under CDI a session is a request-scoped bean made by a producer (11.4); without CDI it is passed like any value.

### 6.2 Decisions

A session answers per object, in the same two steps as the mapper's SPI, so that the bridge has nothing to translate:

```scala
trait PolicySession:
  def root(target: AnyRef | Null, model: PropertyModel[?], state: State = State.Existing,
           owner: Option[Any] = None): ObjectDecisions
  def on(target: AnyRef, state: State = State.Existing,
         owner: Option[Any] = None): ObjectDecisions                           // finds the model itself
  …

trait ObjectDecisions:
  def mayRead(property: LogicalProperty[?]): Boolean
  def mayWrite(property: LogicalProperty[?]): Boolean
  def nested(property: LogicalProperty[?], value: AnyRef | Null, model: PropertyModel[?],
             state: State): ObjectDecisions
  def mayRead[E, V](path: PropertyPath[E, V]): Boolean                         // a one-step path, for callers without a model
  def mayWrite[E, V](path: PropertyPath[E, V]): Boolean
```

* **Entering an object** (`root`, `nested`) finds the class's table and the object's owner (5.5). An `ObjectDecisions` holds the object, its state and its owner, because `nested` needs all three: the owner to pass down, and the object for the containment check of 5.5.
* **Sharing** (F14). Objects of one class and state share one `ObjectDecisions` per session only where neither the object nor its owner can matter: no rule of the class reads the owner, the object or a fact, and no property of the class holds a described type that inherits its owner. The build marks such classes. For all others one small object is made per object entered (15). Sharing by class and state alone would lose the owner that a class passes down without reading it.
* **A decision** is a lookup of the property in the class's table and the evaluation of its rule. A rule of the caller alone was evaluated once for the session and is a read of an array.
* **Callers without a mapper** use `on` and a path. The application's endpoint that delivers a profile image is one: today it constructs a `ManagedRule` by hand, for **every** owner of the medium, and admits the caller only if all of them admit him, with a branch of its own for a restricted image without an owner **(src)** (`UserImageAccessPolicy`). With the policy it loads the sharings of those owners and asks each (F8):

  ```scala
  session.load(Access.sharing, owners.map(o => SharingKey(o.id, Profile.image.name)))
  owners.forall(o => session.on(o).mayRead(PropertyPath[User](_.image)))
  ```

  Without the `load` the decision for any caller but the owner meets a fact that was not loaded (7.3). The branch for an image without an owner stays the endpoint's. A sort key that arrives as a name is looked up in the model first, as Prop. 23.6 describes.
* **Proxies.** `on` finds the model through Reflection's registry by the object's class. For objects behind a proxy the session takes an unwrapper, as the mapper and Validation do; the bridge does not need it, since the mapper passes the model.
* The meaning of the answers for collections, nested objects and immutable values is the mapper's table (JM 11.1) and is not repeated here. The policy answers per property; it never hides an element.

### 6.3 Describing and explaining

* `policy.describe` prints the compiled policy, one line per class and property, sorted, with the class each rule comes from. An application pins it as a golden file, so that a change of access shows up in a review:

  ```text
  User.id:        read everyone (AbstractEntity), write -
  User.nickName:  read managed(nickName, public), write whileNew || owner
  User.password:  read -, write owner
  User.locked:    hidden
  ```

* `session.explain(decisions, property)` says why a decision came out as it did: the rule, and the leaf that settled it. It is for logs and tests. It is never part of a response: an explanation tells a caller what he may not know.
* `session.describe(target, state, owner)` is the description for clients (10). It takes the parameters of `on`, since an object that inherits its owner has none of its own when the description starts at it (F18).

### 6.4 What a session does not do

It does not cache decisions per object across calls, since objects change between them. It does not hold objects of the application beyond a call. It does not load (7). And it is not a transaction: a decision is true for the state it was asked on.

---

## 7. Rules that read data

**[P]** (ADR-PP06) The owner's requirement needs a rule whose answer is stored data: who the owner shares a property with (RQ3). Requirement RQ4 asks that such data is loaded together. The platform asks for more: on Node.js a database answers through a `Future`, and the mapper's walk is synchronous (2.4). So the design separates the two completely: **a decision never loads; loading is a step of its own, before the walk.**

### 7.1 Facts and loaders

A *fact* is a kind of data that rules read: a name, the type of a question and the type of an answer.

```scala
final class Fact[Q, A](val name: String)

trait FactLoader[Q, A]:                                   // answers in memory or by a blocking call
  def load(questions: Set[Q]): Map[Q, A]                  // one call for all open questions
trait AsyncFactLoader[Q, A]:                              // where the answer is a Future (Node.js)
  def load(questions: Set[Q]): Future[Map[Q, A]]
```

* A question without an entry in the answer has **no data**. That is different from **not loaded**, and a rule sees the difference: it receives `None` for "no data" and is not evaluated at all while the fact is not loaded.
* Loaders belong to the session: `policy.session(caller).using(Access.sharing, store)`. They are usually bound to the request's database session. A loader for a fact that no rule of the policy reads is accepted and never called (PP2).
* A rule on a fact says which question it asks and what the answer means. The question is computed from what the session knows on entering the object (the caller, the owner, the object, the property's name), never from another fact:

  ```scala
  val friends = Fact[UUID, Set[UUID]]("friends")                       // question: an owner; answer: his friends
  val friendsOnly = asks(friends)(_.owner)((asked, answer) =>
    asked.principal.exists(p => answer.exists(_.contains(p))))
  ```

* `managed(setting)` is such a rule, predefined, on the fact `sharing` of the vocabulary object (8.1). It is the only fact the policy ships, and the only one the application needs today **[V]** (E-PP1). The general form is public because the session's machinery is the same for both, and the next rule of this kind should not need a change to the policy.

### 7.2 Collecting: `prepare`

```scala
session.prepare(root)                             // collect and load what reading `root` will ask
session.prepare(root, within = bounds)            // only within these bounds (the bridge computes them, 11.2)
session.prepare(roots, mode = Mode.Input)         // for a merge: the facts of read and write rules
session.prepareAsync(root, …): Future[Unit]       // the same with asynchronous loaders
```

`prepare` walks the graph once, beside the engine's models, as the pilot's `view` does:

1. On entering an object it finds the owner (5.5) and goes through the properties that have a rule for the mode. For `Mode.Read` these are the read rules. For `Mode.Input` they are the read **and** the write rules: a merge asks `mayRead` for every key of a document before it asks `mayWrite` (JM 9.2, refinement 2), and it compares the subtree of a property it may not write by writing the current value, which asks `mayRead` below it (refinement 1) **(src)** (`Reader.scala`; F2).
2. It evaluates each rule as far as it can. A no ends there. An *open* result gives the questions the rule would ask; they are recorded.
3. Where the result is yes or open, it descends into the property's value: a nested described object, the elements of a list or set, the values of a map, and the target of a reference wrapper if it is loaded (5.8). A plain member is treated as its holder would be: the elements of a Scala collection or of an array of objects, the values of a Scala map and what an `Option` holds are entered at the same node of the bounds, as a holder's are (draft 0.10, the Anjunar stack's F-C4-15, E-PP13); an array of a primitive type holds no object and is not walked. An object already visited **with the same owner and state** is skipped; the same object reached under another owner is walked again, since its decisions differ (5.5). The set of visits stays finite (F3).
4. With `within`, it descends only within the given bounds, with the meaning a view of the mapper has: a path that ends at a property selects everything below it (JM 7.2). The bounds are compiled into a tree and walked beside the data (Prop. 23.8).
5. At the end each fact's loader is called once with the questions that have no answer yet, and the answers are kept in the session.

* **One round.** A question never depends on an answer (7.1), so collecting once is enough.
* **Conservative.** Where a rule is open, `prepare` descends as if it were yes. It may load a sharing that the walk then does not need; it never leaves out one that is needed for an object it reached.
* **Incremental.** A second `prepare` in the same request loads only questions that are still open. Two mapper calls of one request share what was loaded.
* **Nothing else happens.** `prepare` decides nothing and caches no decision.
* **Roots and what is walked** (PP2). `root` is an object, or a collection, an array, a map (its values) or an `Option` of them (a page); each is entered as `on` enters it, with the `state` and `owner` given. A class without rules is not walked, since every access to it is refused and no decision descends into it.
* **Objects the call creates ask no fact** (5.2). `managed` and `asks` are no on them without a question, so the new objects of a merge need nothing, and `prepare` with `state = State.New` loads nothing.
* **Other ways to fill a session.** A caller that already knows the questions asks them directly, `session.load(Access.sharing, keys)`; a loader may answer from objects already in memory, for example from settings an ORM loaded together with their owner (XR-PP2). Neither changes the rule: decisions find the fact loaded.

**The bounds are not the view's paths** (F3). The mapper writes a property marked `@JsonAlways`, and everything below it, whatever the view selects (JM 6.9, 7.2 rule 6); the application's `links` are of that kind. And a binding can narrow a view (11.2). Only the bridge knows bindings, so it computes the bounds of a call, view, narrowings and `@JsonAlways` together, and offers `prepare` with a view: `access.prepare(root, view)` (11.2). An application does not pass `view.paths` itself.

**A merge reaches objects that are not in the target graph** (F2). Every nested object with an identity goes to the mapper's resolver, also one the target holds, and the mapper merges into the object the resolver answers (JM 9.4, rule 1) **(src)** (`Reader.scala`). The application has such a property: `ManagedProperty.users` is a set of `User`, a client sends the owner's whole document back, and the key `nickName` of each resolved user is asked with `mayRead`, whose rule needs a sharing of *that* user. `prepare` of the target cannot know these objects. So whoever resolves prepares:

* **On the JVM** the bridge prepares the objects of each resolver round, as one batch per round and not per object, before the mapper descends into them (XR-PP1).
* **On Node.js** the glue resolves the document's references before the call, as the ORM proposes as its fallback (ORM 10.1.2), and prepares them together with the target. When the mapper gets the asynchronous entry point its rounds allow (JM A-J10), the bridge gets a turn between rounds instead.
* **Until either exists**, a merge that meets a resolved object with a rule on a fact fails closed: `FactNotLoaded` under `Fail`, a dropped change under `Deny`, and under `Load`, on the JVM, one load on the spot (7.3).

The walk that prepares and the walk that decides are two walks. Without `within`, the first is bounded by the policy alone and the second also by the mapper's binding and view, so the first reaches at least what the second reaches, as long as both start at the same root and the mapper reaches no object that is not in the graph (R-PP3). With the bounds the bridge computes they agree by construction for output; for a merge the resolver's objects are prepared where they are found (above). A walk without `within` reads every readable property of the graph in memory; on entities of today's Hibernate model that would trigger lazy loads, so there the bridge's bounds are passed (JM 16.7).

### 7.3 A fact that was not loaded

A decision that needs a fact nobody loaded cannot be given. What happens is the session's setting **[P]** (Q-PP5):

| `OnMissing` | Behaviour | For |
|---|---|---|
| `Fail` (default) | `FactNotLoaded`, naming the fact, the question and the property | every platform; development and tests find a missing `prepare` at once. It is the ORM's `NotLoaded` for references (ORM 3.2) |
| `Deny` | the access is refused and the miss is counted (`session.misses`). On output a field is missing; on input the caller's change is dropped with the mapper's note, or refused under its strict rules (F21) | a production system that prefers a missing field to a failed request, and accepts a dropped change |
| `Load` | the one question is loaded on the spot, through a `FactLoader` only | compatibility with today's behaviour on the JVM; with an asynchronous loader it is `Fail` |

No setting ever allows: an unknown answer is never a yes (14).

### 7.4 Node.js

On Node.js every loader that reads a database is asynchronous, so the glue awaits `prepareAsync` and then calls the mapper, which finds every fact in memory. It goes through the bridge, which computes the bounds of the view (7.2):

```scala
val access = PolicyAccess(session, mapper)
access.prepareAsync(page, UserRow.list)
  .map(_ => mapper.withAccess(access).write(page, UserRow.list))
```

This is the ORM's fallback for the mapper's resolver: what needs I/O happens before the synchronous call, and nothing waits inside it (ORM 10.1.2). For a merge it covers the target and the objects the glue resolved beforehand, not what the resolver finds during the call (7.2). `prepareAsync` runs before the mapper's phase 1 and therefore outside any `Property.batch` (Servlet XR-S3). The session holds no thread-bound state, and a session obtained before the suspension stays usable as a value. Whether CDI's request context is active when the future continues is answered by the servlet layer: every turn of a request runs on the request's own execution, inside its contexts (Servlet 7.1 and 12.2, draft 0.4). So when the access control is a request-scoped bean, the glue continues inside such a turn, for example through `completeWith`, and not on a pool thread of its own (F21).

On the JVM the same glue calls `access.prepare`, or leaves it to the bridge, which prepares when the mapper asks for the root's access (11.2).

---

## 8. Managed visibility

**[R]** The owner of an object decides, per property, who may see it: everybody, or chosen users. Until he decides, a default applies. The owner always sees his own data. **[P]** (ADR-PP07) for everything below; Q-PP3 asks whether the model is kept as it is.

### 8.1 Settings and sharings

```scala
/** A managed setting: the name under which an owner's decision is stored, and what applies until he decides. */
final class Managed(val name: String, val public: Boolean = false)

/** An owner's decision for one setting. */
final case class Sharing[K](everyone: Boolean, principals: Set[K])

final case class SharingKey[K](owner: K, setting: String)

// in PolicyDsl[C, K], so in the application's vocabulary object: the data `managed` reads
val sharing: Fact[SharingKey[K], Sharing[K]]
```

A setting is declared once, as a value, and named in the grants that use it:

```scala
object Profile:                                           // the application's settings; their names are stored data
  val nickName  = Managed("nickName", public = true)
  val image     = Managed("image", public = true)
  val firstName = Managed("firstName")
  val lastName  = Managed("lastName")
  val birthDate = Managed("birthDate")
  val street    = Managed("street")                       // … number, zipCode, country

rules[UserInfo] { i =>
  default(write = whileNew || owner)
  readable(i.firstName, managed(Profile.firstName))
  readable(i.lastName,  managed(Profile.lastName))
  readable(i.birthDate, managed(Profile.birthDate))
}
```

Why a setting is declared and not derived from the member that carries the rule:

* **Its name is data.** Rows are stored under it. A member that is renamed must not orphan its owners' decisions; the name stays where it was declared. The application's `@SchemaId` exists for the same reason (ORM 9).
* **Sharing a setting is visible.** The blog's row class shows an author's `nickName` under the user's own setting **(src)**: both grants name `Profile.nickName`. Two members that merely have the same name do not share anything, and two settings with one name fail the build (5.7).
* **The list of settings exists anyway.** `configurableNames` and `defaultVisibleForAll` are today's declaration **(src)**; this is the same list, typed.

The three states of the browser's control map onto a sharing: only me is `Sharing(false, Set())`, everyone `Sharing(true, …)`, selected users `Sharing(false, users)`. No stored sharing means the owner has not decided.

### 8.2 The decision

`managed(setting)`, for a caller with principal `v` (or none) and an object with owner `o`:

| # | Case | Answer |
|---|---|---|
| 0 | The object does not exist before the call: the call creates it, or it is not constructed yet (5.2) | no, without reading the fact |
| 1 | The object has no owner | no |
| 2 | `v` is `o` | yes, without reading the fact |
| 3 | The caller is anonymous and the setting is not `public` | no, without reading the fact |
| 4 | No sharing is stored for `o` and the setting | `setting.public` |
| 5 | A sharing is stored | `everyone`, or `v` is among `principals` |

This is `ManagedRule.isVisible` case by case **(src)**, row 0 being its `instance == null`, and **[V]** for every combination of its inputs, 1,344 cases: an object that exists, one the call creates, or none; an anonymous caller and three principals; three owners or none; two public and two private settings; seven stored rows. The fact is read exactly where `isVisible` reads its stored row (PP2, E-PP6). It includes the third case: `public` says two things, as `defaultVisibleForAll` does today (2.3). It is the default, and it is how far "everybody" reaches: for a public setting everybody includes anonymous visitors, for the others it means every caller with a principal. A member's birth date can thus be shared with all members and still never reach a search engine. Whether the two meanings should be two parameters is part of Q-PP3.

The write side is not part of `managed`. Today's rule writes "while new, or the owner" **(src)**; here that is an ordinary grant, `writable(p, whileNew || owner)`, or the type's `default`.

Administrators get no exception, as today. An application that wants one writes `administrator || managed(setting)`.

### 8.3 The store

The policy defines what a sharing is and asks for it through the fact's loader. Who persists it is an adapter (Q-PP3):

```scala
// what a store implements, in its synchronous form
final class SharingStore(…) extends FactLoader[SharingKey[UUID], Sharing[UUID]]:
  def load(questions: Set[SharingKey[UUID]]): Map[SharingKey[UUID], Sharing[UUID]] = …   // one statement
```

What the policy expects of a store:

1. **One statement per call**, for all owners and settings asked: `where (owner, name) in (…)`, the principals with it.
2. **An absent row means "not decided".** A store does not create rows when it is read. Today's creation on first read, with a transaction of its own inside a GET (`ManagedPropertyBootstrapService`), is not needed: a setting is created when its owner first changes it, and the endpoint that shows it answers the default until then.
3. **At most one row per owner and setting**, by a unique key.
4. **Deleting a principal** removes it from every sharing and removes its own sharings (`User.releaseVisibility` today).
5. **The same data as a condition** (9.4): the store's adapter is also what translates "the owner shares this setting with this viewer" into its query language, since only it knows its tables.

A session keeps loaded sharings for its lifetime and no longer. A request that changes a setting and then writes the owner's data calls `session.forget(Access.sharing)` in between, or uses a fresh session. Caching across requests is a store's own business and has to be invalidated by it.

Changing a setting is an ordinary operation of the application on the store's data. If the settings are objects the mapper reads and writes, they have rules like any other class: owned by their owner, readable and writable by `owner`.

### 8.4 What the owner may change

XR-J5.13: the owner gets, with the data, a way to the setting. A session knows everything that is needed: a property whose read rule contains `managed(setting)`, on an object whose owner is the caller. `session.describe(target)` reports it as a `SettingRef(owner, setting)` beside the property (10). The link itself is the glue's: the application turns owner and setting name into its URL, as `ManagedPropertyLinks.read(owner, propertyName)` does today **(src)**.

### 8.5 From today's classes

| Today **(src)** | With the policy |
|---|---|
| `ManagedRule` on a schema property | `readable(p, managed(setting))` and a write grant |
| `ManagedProperty.configurableNames`, `defaultVisibleForAll` | The declared settings and their `public` |
| `ManagedVisibilityContext` | The session's loaded facts; one loader call instead of one query per pair |
| `ManagedProperty`, `EntityView` | The store's data. The stored names stay, so existing rows keep their meaning. The policy needs neither class; `EntityView` only groups the settings of one user |
| `ManagedVisibility.visibleTo`, `ManagedProperty.ownersHiddenFromPublic` | `session.condition(path)`, translated by the store's adapter (9); for the sitemap, the condition of an anonymous session |
| `UserImageAccessPolicy` | `session.on(owner).mayRead(PropertyPath[User](_.image))` |
| `SchemaHateoas`, `ManagedPropertyLinks` | `session.describe(target)` and the glue's link (10) |
| `OwnerProvider.owner()` on `User`, `UserInfo`, `Address`, `ManagedProperty` | `ownedBy` on `User`; the nested classes inherit the owner from the walk |
| `UserRules.PropertyOwner`, the process and its controller | Unchanged: an operation of the application |

---

## 9. Conditions for queries

**[R]** (RQ5, XR-J5.12) A search must not find a member by a name the caller may not see. Today the rule is written a second time as a criteria predicate and a third time as JPQL (2.3). **[P]** (ADR-PP08) Here a rule has a second evaluation: the session gives, for a property, the condition under which its caller may read it, in a form a database can evaluate.

### 9.1 The condition of a path

```scala
val c: Condition[User] = session.condition(PropertyPath[User](_.nickName))            // reading
val d: Condition[Post] = session.condition(PropertyPath[Post](_.author.get.get.nickName))
```

`condition(path)` answers: on which rows of the root type may this caller read the property the path ends at? It is computed from the types along the path, with no object and no query:

1. **Every property on the way must be readable.** The result is the conjunction of the read rules of all properties along the path, each as a condition. The mapper's walk reaches `firstName` only through `info`; the condition says the same. The dereferencing step of a declared reference wrapper is no property in this sense: no rule is asked for it (5.8; F12).
2. **The owner is a path from the root.** For each property, the owner is found as in 5.5, on types instead of objects: the `ownedBy` path of the nearest type on the way, appended to the path that leads to that type (`PropertyPath./`, Prop. 23.4). For `User.info.firstName` it is `User.id`. For the path of `d` it is `Post.author.get.get.id`, through the reference's target; an adapter that knows the wrapper compares the foreign key instead and needs no join (5.8; XR-PP2).
3. **The caller's part is a constant.** Rules of the caller alone are already answered by the session; they become always or never and disappear from the result.

Two limits **[U]**, both because a condition knows declared types and no objects (Prop. 23.9):

* If a described subtype of a type on the path has another rule for the property than the declared type, the rows cannot be told apart, and the condition is opaque. Another *owner path* in a subtype would have the same effect; the build refuses it (5.7; F11).
* If the owner would be found beyond a step through a collection or a map (the element type has an `ownedBy` of its own), the condition is opaque. A path through a collection whose elements inherit their owner from the root is fine.

A third limit of draft 0.3, for an owner path that yields no value, is gone with the fallback it came from: such a row has no owner, for the decision as for the condition (5.5; F16).

`session.condition(path, Mode.Write)` gives the write rule in the same way; `whileNew` is never on a stored row.

**As built (PP3)** **[V]** (E-PP8). Each step of the path is taken in the type that declares it, as the engine resolves
the path; the owner of that step is the type's `ownedBy` after the path to it, or the owner carried from the step
before. The details the paragraphs above leave open:

* **A limit makes only the leaves opaque that need the owner.** `Team.members[*].id` stays exact where its rules read
  the caller alone; `Team.members[*].nickName` (`managed`) is opaque. The opaque leaf names its rule and the limit:
  `opaque(managed(nickName, public): User has an owner of its own beyond Team.members)`.
* **Another rule in a described subtype** is found when the policy is built: a property whose compiled rule in some
  described subtype is not the declared type's, by identity, or that a subtype hides. Subtypes that inherit their rules
  (`Admin`, `GhostPost`) change nothing.
* **A class without rules** gives `Never` for its steps, as every decision on it refuses (5.7); `Opaque` where a
  described subtype has rules.
* **`Mode.Input` is refused**: it is what a walk loads, not a question about a row (12.1).
* **Paths render as the engine names their steps**: the selector's `.get` on a holder is notation (Prop. 23.3), the
  reference's `get` is a step, so the owner of `PropertyPath[Post](_.author.get.get.nickName)` renders as
  `Post.author.get.id`, and a step into a collection as `[*]`.

### 9.2 The algebra

```scala
enum Condition[E]:                                                          // immutable; E is the root type of the path
  case Always(), Never()
  case OwnerIs(owner: PropertyPath[E, ?], principal: Any)                   // the row's owner is this principal (of the policy's K)
  case Shared(owner: PropertyPath[E, ?], setting: Managed, viewer: Option[Any])
  case And(parts: Seq[Condition[E]]), Or(parts: Seq[Condition[E]]), Not(part: Condition[E])
  case Opaque(rule: String)                                                 // a rule without a form for a database
```

| Rule | Condition |
|---|---|
| `everyone`; `nobody`; a caller rule | `Always`; `Never`; whichever the session's answer is |
| `owner` | `OwnerIs(owner, v)` for a caller with principal `v`; `Never` for an anonymous caller, and where no type on the way has an owner |
| `whileNew` | `Never` |
| `managed(s)` | for a principal `v`: `Or(OwnerIs(owner, v), Shared(owner, s, Some(v)))`; for an anonymous caller `Shared(owner, s, None)` if `s.public`, else `Never`; `Never` where no type on the way has an owner |
| `test`, `asks` | `Opaque(name)` |
| `&&`, `\|\|`, `!` | `And`, `Or`, `Not`, simplified: `Never` ends an `And`, `Always` an `Or` |

`Shared(owner, s, viewer)` has one meaning, fixed here and implemented by every store's adapter. It is rows 1, 4 and 5 of 8.2: *the row has an owner; and a sharing is stored for that owner and `s`, and it is for everyone or names the viewer; or none is stored and `s.public`.* Without a viewer, "names the viewer" is false. The owner's own case is the separate `OwnerIs`.

**Every node is two-valued.** A condition is true or false on every row, also where a column it reads is `NULL`. A database's third value must not pass a `Not`: an adapter writes each node so that unknown is false (`coalesce(…, false)`, `is not distinct from`) before it negates (F21). A database's unknown can only lose rows against the decision, never add one, but losing them is a difference the conformance kit reports (9.5).

**Opaque is never a yes.** `c.isExact` says that a condition contains nothing opaque. `c.strict` replaces each opaque part by the answer that admits fewer rows of the whole, by polarity: `Never` below an even number of `Not`s (none included), `Always` below an odd number. Equivalently, the condition is brought into negation normal form and every opaque literal, negated or not, becomes `Never`. So `!(!stored)` stays `Never` (F15). The result admits only rows the rule certainly admits. A consumer uses an exact condition, or the strict one; it never drops an opaque part.

### 9.3 What a query does with a condition

The policy gives conditions; it adds nothing to a query by itself. The rules for whoever writes or generates a query **[P]** (Q-PP4):

1. **A predicate on a property goes together with the property's condition.** `nickName like ?` becomes `condition(nickName) and nickName like ?`, which is what `UserSearch.visibleAndSimilar` does by hand today **(src)**. The adapter's operator adds it, so that it cannot be forgotten.
2. **A value used for ranking or ordering is masked**: `case when condition then value end`, as the search's similarity score is today.
3. **A sort key that arrives with a request** is admitted when its condition for this caller is `Always`. This generalises `QuerySurface.isSortable`, which admits a name when its rule is public for everybody **(src)**: an administrator may then also sort by what only administrators see, and nobody sorts by what he sees on some rows only.
4. **A projection can mask the same way**, so that a value the caller may not read does not leave the database. Rows that are loaded as objects are filtered by the mapper as always.
5. **Which rows a query returns is not the policy's question** (3.3). A condition of an anonymous session also serves purposes without a caller: the sitemap's "authors whose `nickName` the public may not see" is the negation of `condition(User.nickName)` for an anonymous session.

A condition belongs to a session: its shape depends on the caller (for an administrator `administrator || owner` is `Always`), its values on the principal. An adapter that caches statements keys them by the shape, as the ORM's draft does for its own structural distinctions (ORM 7.1).

### 9.4 Adapters

Translating a condition needs two things the policy does not have: the query language, and the tables of the store. Both belong to an adapter:

* **The ORM** (`scala-ee-orm-policy`, XR-PP2). An operator inside its query lambdas captures the path with Property's protocol and asks the session, sketched: `s.query[User].where(u => visible(u.nickName) && u.nickName.like(q))`. `OwnerIs` is a comparison of a column with a parameter; through a `Ref` it is the foreign key, without a join (ORM 7.2). `Shared` is an `exists` over the store's table; with the principals in an array column it is one subquery: `exists (select 1 from sharing s where s.owner = u.id and s.setting = $1 and (s.everyone or $2 = any(s.principals)))`, and for a public setting `or (u.id is not null and not exists (… s.owner = u.id and s.setting = $1))`. The test for the owner is the "row has an owner" of the meaning above; `u.id` is never `NULL`, but an owner path through a reference can be (F21).
* **JPA criteria**, for the application as it is. A function from a `Condition[E]` and a `From[?, E]` to a `Predicate`, on the path adapter Prop. 23.6 sketches; its translation of `Shared` is the two subqueries of today's `ManagedVisibility.visibleTo` **(src)**, written once.

### 9.5 Keeping the two evaluations equal

One rule, two evaluations: that is the design's largest risk (R-PP1), and it is met by construction and by test:

* **A reference interpreter** in the policy evaluates a condition on an object in memory: `policy.holds(condition, root, sharings)` (draft 0.6 wrote `condition.holds`; 12.1). It defines what each node means.
* **A property of the policy's own tests**: for generated graphs, callers and sharings, and for every path with an exact condition, the decision of the session on the object equals the interpreter's answer for its row. Every simplification of 9.2 is covered by it. For every condition that is not exact, the strict condition admits no row the decision refuses, including below one and two `Not`s (F15). The generated graphs include objects whose owner path yields no value, and callers without a principal (F16, F21).
* **The conformance kit** (`-testkit`) gives an adapter the same generated cases as data: it stores them, runs its translated condition and its store against its database, and compares the selected rows and the loaded sharings with the decisions. An adapter that has not passed the kit is not an adapter.

**As built (PP3)** **[V]** (E-PP8, E-PP9; PP3 report 5):

* **The property** runs in `ConditionSuite` on the JVM and on Node.js: the test model's policy and one with `!` over
  caller rules, `owner` and tests on 30 generated worlds each, and 40 policies with random rules (every kind of leaf
  of 9.2, with `&&`, `||` and `!`) on 3 worlds each; seven callers, one of them anonymous; 37 paths, each for reading
  and for writing, through holders, `Option`, references loaded, unloaded and missing, and collections. The decisions
  are those of a walk along the path from the row (`PathDecisions.along`, in the kit); a row the path cannot reach (a
  `null`, an unloaded reference, an empty collection) is not compared. A second test checks every simplification on
  5,000 random conditions against the meaning of the unsimplified tree, and `strict` under every answer of the opaque
  parts, with opaque parts below none, one and two `Not`s.
* **A-PP8**: twelve faults put into the simplifier, `strict`, the translation and the interpreter, one at a time, each
  failed the property on generated worlds (E-PP9).
* **The kit** (12.1) passes against the interpreter (`InterpreterAdapter`) and reports three adapters that are wrong on
  purpose. Its graphs load every reference; what an unloaded one means for an adapter that compares foreign keys is in
  5.8.

---

## 10. Access as data for clients

**[R]** (RQ6, XR-J5.9, 13) The browser evaluates no policy, but a form must know which fields to offer and an owner must find his settings. Today the schema, with links, travels with every entity (2.3). **[P]** (ADR-PP09) A session describes one object for its caller:

```scala
final case class PropertyAccess(property: LogicalProperty[?], read: Boolean, write: Boolean,
                                setting: Option[SettingRef])
final case class SettingRef(owner: Any, setting: Managed)       // present where the caller may change the setting

session.describe(target: AnyRef, state: State = State.Existing,
                 owner: Option[Any] = None): Seq[PropertyAccess]   // the object's properties, in the model's order
decisions.describe: Seq[PropertyAccess]                           // the same for an object entered by a walk
```

* **`read` and `write`** are the decisions of 6.2, for the state the object is in.
* **State and owner** are those of `on` (6.2): an object that inherits its owner, such as a user's info or address, has none of its own when the description starts at it, so whoever describes it passes the owner, or describes it from the `ObjectDecisions` the walk entered it with (F18). Seven of the nine settings are on such objects.
* **`setting`** is present for a property whose read rule contains `managed(s)`, on an object whose owner is the caller: only the owner changes a setting, as today (`UserRules.PropertyOwner`) **(src)**. For everybody else it is absent, so that a client cannot even tell which properties of somebody else are managed.
* **Who uses it.** The mapper's proposed access field lists the names the caller may write, from `mayWrite`, which the SPI already gives (JM 13.3 **[E]**). The setting is not part of that SPI. Until the mapper's client phase (J6) decides whether its access field should carry it, the application's glue calls `describe` for the objects it sends and writes its links from the `SettingRef`s, the successor of `SchemaHateoas.propertyLinks` (Q-PP8, XR-PP1).
* **What is never described**: a rule, its name, another user's sharing, or why something is refused.
* It is computed on demand, per object, with the facts the session has; it loads nothing.

---

## 11. Integration

What the policy does in this section is **[P]**; what the siblings fix is cited.

### 11.1 The Property Framework

The policy is a consumer above the engine, as Prop. 23.5 describes it:

| The policy | Uses |
|---|---|
| Names properties in grants | The capture protocol: `PathCapture.rooted1`, `PathCapture.path`, with overloads for holders and plain members as in the pilot (Prop. 23.3, 23.4) |
| Checks at startup | `resolver.resolve(path)`, `LogicalProperty.isWritable` and its reason (Prop. 12.4, 23.5) |
| Finds the rules of a class | `PropertyModel`, `ClassDescriptor.baseTypes`, `Member.declaringClass`, `registry.forClass`, `registry.subtypesOf` (Prop. 12.4; Refl. 9.4) |
| Reads an owner | `LogicalProperty.get` along the resolved steps of the `ownedBy` path (Prop. 12.4) |
| Walks in `prepare` | The models' logical properties and the kinds `Scalar`, `ListOf`, `SetOf`, `MapOf`, `Plain`; a tree compiled from `within`'s paths (Prop. 23.8) |
| Builds owner paths for conditions | `PropertyPath./` (Prop. 23.4) |
| Never | stores anything in a holder, registers a listener, writes a value |

**Nothing is asked of Property** (XR-PP4: none). The pilot needed no change **[V]** (E-P64), and what this document adds to the pilot uses API that exists. Two things in Property's own document are overtaken by this one and should be noted there at its next revision, without changing a decision: the example of 23.4 (`given Policy[User] = policy[User] { … readable(u.addresses.each.city) }`) shows a policy per root with paths of several steps, where 23.5 and the pilot have rules per type with one step; and 23.5's "paths of several steps serve rules that depend on the route" is not taken up (3.3).

### 11.2 The JSON mapper

The bridge `scala-ee-json-mapper-policy` is the mapper's phase J5b and lives in its repository. What it does:

1. **Implements the SPI as it is built, with one meaning changed.** `PolicyAccess(session, mapper)` is an `AccessControl`; `root` and `nested` hand on to the session's methods of the same names and wrap the `ObjectDecisions`; `ObjectState` maps onto `State`. The session's `nested` receives the parent's `ObjectDecisions`, which holds the parent object for the containment check of 5.5 (F10). No method or parameter of the SPI has to change. One meaning has to (F1): the mapper asks `mayRead` before `mayWrite` for every key of a document, on existing and on new objects, and treats an unreadable key as unknown (JM 9.2, refinement 2) **(src)** (`Reader.scala`). So a property that may be written and not read, a password or a site's secret, can never be set through the mapper as built. Today it can: the old mapper asks only `isWriteable` on input, and `AdministratorSecretRule` and `OperatorSecretRule` (4 uses) are exactly that **(src)**. The policy asked the mapper to write such a property without comparing it with the current value, which tells the caller nothing about what is stored (XR-PP1). **[D]** The mapper does so from J5b on (JM Q-J18, decided by the owner on 2026-12-06), so the policy's fallback, refusing a write grant without a read grant, is not needed. A-J11 of the mapper ("the SPI carries the owner passed down, 'only while new' and rules that read data") holds on paper for all three; J5b verifies it.
2. **Prepares.** `access.prepare(root, view)` and `access.prepareAsync(root, view)` call the session's with the bounds of the call, which the bridge computes from the bindings: the view's paths, its narrowings for subtypes (JM 7.2, rule 7), and every property marked `@JsonAlways` with everything below it (JM 6.9; F3). For a merge the mode is `Mode.Input`, so that the facts of read and write rules are loaded (7.2; F2). Where every loader of the session is synchronous the bridge can prepare itself when the mapper asks for the root's access; on Node.js the glue awaits `prepareAsync` first (7.4). Which of the two is the default on the JVM is J5b's to decide and measure. **Objects the resolver finds** during a merge are not in the target graph and need facts as well (7.2): on the JVM the bridge prepares each resolver round's objects in one batch, which needs a turn from the mapper after each round (XR-PP1); on Node.js the glue prepares the objects it resolved before the call, until the mapper's asynchronous entry point gives the bridge that turn (JM A-J10). Until then such a merge fails closed (R-PP3).
3. **Shares one resolver with the mapper** (F13). Decisions are found by the logical property's identity (15.1), and logical properties are identical only within one resolver (Prop. 23.9). The mapper makes a resolver of its own unless it is given one **(src)** (`JsonMapper`), and the bridge of J0 looked rules up by name, so the proof of concept did not meet this. So mapper and policy are built with one resolver; the bridge compares `mapper.properties` with the policy's resolver when it is made and fails if they differ. Without the check every lookup would miss and every access would be refused: closed, but hard to find.
4. **Checks coverage at startup.** The mapper knows which classes are bound, the policy which have rules. The bridge reports every bound class that `policy.coverage` lists as outside the policy, when the mapper is built or preloaded (XR-J5.8). Together with 5.7 this answers R-J6: nothing is exposed by omission, and nothing is left out by omission without a report.
5. **Stays out of the client** (RQ12). The client's mapper is `JsonMapper.permitAll`, or a mapper built with `.access(AccessControl.permitAll)`: every read and every write, one shared object, nothing allocated **(src)**. Neither the bridge nor the policy is on the client's class path. That holds by construction and not by discipline: grants are written beside the model, in the vocabulary object and the sections, never in it; a model class shared between server and client carries no annotation, no import and no member of the policy, so linking the models links nothing of it.

The same model therefore has two mappers, and which one a program has is visible where it is built:

| | Client | Backend |
|---|---|---|
| Mapper | `JsonMapper.permitAll` | `mapper.withAccess(PolicyAccess(session, mapper))`, or the CDI bean with the bridge's `AccessControl` |
| Asked per property | nothing: binding and view only | binding, view, then the policy (JM 11.2) |
| A property without a rule | written and read | refused (Q-PP2) |
| Links | the mapper | the mapper, the bridge, the policy |

A backend can use `permitAll` as well, for a job or a tool that acts for no caller; that is the application's decision at the place where it builds that mapper (R-PP13).

What the mapper's document can revise against this one: the paragraph of JM 11.2 on the default (closed, and complete by construction); the table of JM 11.3, whose thirteen rows are answered in 2.5; and the proposal of JM 13.3, with 10.

**XR-PP1, to the mapper** (J5b and J6): the bridge as described above, and what the review found it needs of the mapper (F1, F2, F3, F10, F12, F13, F19):

1. **Refinement 2** writes a property that may be written and not read, without the comparison with the current value (point 1; F1). **[D]** Decided as asked (JM Q-J18, 2026-12-06); built in J5b.
2. **A turn after each resolver round**, in which the bridge prepares that round's objects, and on Node.js the asynchronous entry point of A-J10 (point 2; F2).
3. **The bounds of a call** from the bindings: view, narrowings and `@JsonAlways`, computed by the bridge (point 2; F3).
4. **The holder's write grant.** JM 11.1 says that changing a nested object's own properties needs no `mayWrite` on the holder; refinement 1 compares the subtree of a holder that may not be written and does not decode it, as the old mapper did **(src)** (`Reader.scala`, `BeanDeserializer.scala`). **[D]** Decided as built (JM Q-J17, 2026-12-06): a grant on a nested object's property needs a write grant on its holder (5.3, 11.6; F19).
5. **A resolver and inherited owners.** The policy keeps inherited owners to containment as it is before the call (5.5), so row 5 of 14.1 holds whatever a resolver answers. Recommended besides: a resolver answers `Existing` for a type that inherits its owner only where the position holds the object; the policy can list those types (F10).
6. **References.** When the mapper's reference SPI reaches a loaded target, it calls `nested` at the position of the reference, so that the decision sees the owner the policy computes (5.8; F12).
7. **One resolver** for mapper and policy, checked by the bridge (point 3; F13). The policy gives the one it was built with as `policy.resolver` (PP3, 12.1).
8. A decision whether the access field of JM 13.3 carries `SettingRef`s, which would need one more question in the SPI, or whether links stay the glue's.

### 11.3 The ORM

The ORM is an undecided draft (R-PP2). The policy depends on nothing of it. What meets it is an adapter module in the ORM's repository, as the draft plans its adapters for the mapper and Validation (ORM 10.2). **XR-PP2, to the ORM's architecture:**

| Meeting point | What is asked |
|---|---|
| The store | A ready store for sharings: an aggregate per owner and setting with `everyone` and the principals (a set of ids, so an array column, ORM 3.4), unique per owner and setting, tenant-scoped like every table (ORM 8.1); a loader that answers all questions of a call in one statement, as a `FactLoader` on `Session` and an `AsyncFactLoader` on `AsyncSession` (ORM 10.1) |
| Conditions | An operator that turns a session's condition into a predicate of a query and into a masked expression (9.3, 9.4); statements cached by the condition's shape |
| Owner paths through `Ref` | `ownedBy(c.buyer.get.id)` reads `Ref.id` of an unloaded reference without loading it, and its condition compares the foreign key without a join (ORM 3.2, 7.2) |
| `Ref` as a reference wrapper | A `ReferenceSupport` for `Ref` (5.8): `get` is the dereferencing step, `target` answers the loaded target without loading. A condition through the target (`Post.author.get.get.id`) is translated to the foreign key, without a join (F12) |
| A resolver and inherited owners | The ORM's adapter for the mapper's resolver answers `Existing` for a type that inherits its owner only where the position holds the object, as ORM 4.3.1 plans for foreign children; recommended, since the policy does not depend on it (5.5; F10) |
| Deleting a principal | Removes it from every sharing (8.3) |
| Optional, later | Sharings of the owners in a graph, loaded by the statement that loads the graph, so that `prepare` finds them in memory (7.2) |
| The conformance kit | The adapter passes it against PostgreSQL (9.5) |

Until the ORM exists, the application can put its own store behind the SPI: a `FactLoader` over today's `ManagedProperty` entity is one JPQL query with `in`, and its condition adapter is 9.4's second.

### 11.4 CDI

No module of the policy's own in the first build (Q-PP9). An application produces three beans; sketched in CDI's terms:

| Bean | Scope | Made from |
|---|---|---|
| `Policy[Caller, UUID]` | `@Singleton`: immutable, shared, no proxy needed (as the mapper's bean, JM 16.3) | `Policy.build(resolver, Access, references = …)(sections*)`, at startup, so that a wrong rule fails the deployment. `resolver` is the `PropertyResolver` bean the mapper uses as well (F13) |
| `PolicySession` | request | `policy.session(caller).using(Access.sharing, store)`, from the request's caller and store |
| The mapper's `AccessControl` | request | `PolicyAccess(session, mapper)`, which checks that the mapper's resolver is the policy's (11.2) |

`PolicySession` and `ObjectDecisions` are traits of `def`s only, described by Reflection (`@reflect`), so that a request-scoped session stands behind a client proxy, as the mapper's SPI does (JM 11.5). Being traits of `def`s was not enough: as first built neither was described, and no proxy was generated (PP4 report 3). Since PP5 both are, and the proxy carries their generic methods (`condition[E, V]`, `mayRead[E, V]`) and default arguments **[V]** on HotSpot (A-PP3, E-PP10). The descriptors this needs cost nothing in a browser, since the policy is not linked there. **XR-PP3, to CDI: none.**

**Since 1.1: `scala-ee-property-policy-cdi`** (Q-PP9 revisited with the Anjunar stack plan's A-P3; `docs/policy/cdi-module.md`, E-PP12) **[V]**. The application still produces its `Policy[C, K]`; the module adds the rest of the session's row above. `PolicyCaller` (a described trait: `get`, `isSet`, `set` once) is a request-scoped bean behind the trait's client proxy, which the application's authentication sets; it is untyped, since a generic bean class must be `@Dependent`. `PolicyFacts` beans (`bind(session)`) give each new session its fact loaders. `PolicyBeans.session`, `@Produces @RequestScoped`, injects `Policy[?, ?]`, so none or two `Policy` beans are deployment problems, and makes `policy.session(caller)` with every `PolicyFacts` bound. The module generates the client proxies of `PolicyCaller` and `PolicySession`. On the JVM a caller of another type fails with its class named; on Scala.js a failed cast is undefined behaviour. The mapper's access control stays the third row, and `prepare` the glue's (11.2), until the mapper and JAX-RS take XR-PP-C1 (a CDI artifact of the bridge for `PolicyAccess`) and XR-PP-C2 (a `prepare` hook of the mapper's `AccessControl`, awaited by JAX-RS where the loaders are asynchronous); both are requests, written in `docs/policy/cdi-module.md` 4.

### 11.5 The servlet layer and the glue

The policy knows no request. The glue, which is the application's today and a REST layer's later (Servlet 12.7), does four things per request: it builds the caller from what authentication established; it makes the session, or lets CDI make it; it prepares before each mapper call that needs facts; and it writes links from `describe`. On Node.js the third is asynchronous, so a request that reads managed data uses the servlet contract that completes later (Servlet 7.3; ORM 10.1.1 says the same of every request that touches the database).

### 11.6 Migrating the application

The schema classes disappear with the old mapper (JM 16.5). Their rule classes become grants **[V]** for the reading of each rule (E-PP1), **[P]** for the grants:

| Today | Read | Write |
|---|---|---|
| No rule, `DefaultRule` | `readable(p)` | |
| `DefaultWritableRule` | `readable(p)` | `writable(p)` |
| `AdministratorRule`, `AccountAdministratorRule` | `readable(p)` | `writable(p, administrator)` |
| `AudioLibraryRule`, `VideoLibraryRule` | `readable(p)` | `writable(p, administrator && library)`, `library` a `test[Audio]` or `test[Video]`: the medium belongs to the library (`visibility != null`) |
| `AdministratorOnlyRule` | `readable(p, administrator)` | `writable(p, administrator)` |
| `AdministratorReadOnlyRule` | `readable(p, administrator)` | |
| `AdministratorSecretRule` | | `writable(p, administrator)` |
| `AdministratorCreateRule`, `MailTemplateIdentityRule` | `readable(p)` | `writable(p, whileNew && administrator)` |
| `PublicCreateRule` | `readable(p)` | `writable(p, whileNew \|\| administrator)` |
| `OperatorAdministratorRule`, `OperatorReadOnlyRule`, `OperatorSecretRule` | as the three administrator rules, with `operator` | |
| `ModuleOfferRule`; `ModuleOfferIdentityRule` | `readable(p, administrator)` | `writable(p, operator)`; `writable(p, whileNew && operator)` |
| `OwnerRule`; `OwnerOrAdministratorRule` | `readable(p)` | `writable(p, whileNew \|\| owner)`; `… \|\| administrator` |
| `PrivateOwnerRule` | `readable(p, owner)` | |
| `CommissionBuyerRule`, `GroupBuyerRule`, `GrantReadRule` | `readable(p, administrator \|\| owner)`, with `ownedBy` the buyer, participant or grantee; the answers and consent records inherit it from the walk or name it by a path | |
| `GroupRecordRule` | `readable(p, administrator \|\| owner)`, as `GroupBuyerRule` | `writable(p, administrator)` |
| `MailTemplateStoredRule` | `readable(p, stored)`, `stored` a `test[MailTemplate]` | |
| `ManagedRule` | `readable(p, managed(setting))` | `writable(p, whileNew \|\| owner)` |

* The seven kinds of 5.2 express all 24 classes; three of them need a `test` (`MailTemplateStoredRule`, `AudioLibraryRule`, `VideoLibraryRule`), and none needs an `asks` (F4). The two library tests read the object, so on a new medium they are "no" without being called (5.2), where today the rule checks `instance != null` itself **(src)**.
* 459 of the 717 uses are `AdministratorRule` **[V]** (E-PP1): a content type states `default(read = everyone, write = administrator)` once and lists only what differs.
* **Secrets.** `AdministratorSecretRule` and `OperatorSecretRule` are write grants without a read grant. They migrate as the table says: the mapper writes such a property without a comparison from J5b on (11.2 point 1, JM Q-J18; F1).
* **Writing below a holder.** A grant on a nested object's own property needs a write grant on the property that holds the object, as today (JM Q-J17; F19). The application's own case, the user's info and address, has both (12.2).
* **One sort key is lost.** `MailTemplateStoredRule` carries `PublicVisibility`, so its property can be sorted by today **(src)**. As a `test` its condition is `Opaque` and never `Always`, so 9.3 rule 3 refuses it as a sort key. The glue can exempt it, or the rule becomes a condition later (F9).
* **Feature by feature.** A feature migrates type by type. The base class `AbstractEntity` gets no section of its own until the last feature has moved, since a section for it puts every entity under the check of 5.7 at once (F6); until then a generic helper of the application (5.3) writes the common members, `readable(e.id)` and the rest of the `entities` section, into each migrated type's own section.
* The marker `PublicVisibility` disappears: whether a property is public is its condition (9.3).
* `OwnerProvider` and the members that exist only to reach an owner disappear (5.5). What the back-references guaranteed, that a caller cannot take another user's address by placing it into his own document, the containment check of 5.5 keeps (F10).
* The preconditions of the process layer stay; they can use the caller rules of the vocabulary object.
* When the backend moves is the mapper's question (JM 16.7, Q-J5): with the ORM, or before it on today's entities, where views limit what `prepare` reads (7.2) and the store and the condition adapter are the application's (11.3).

---

## 12. Public API

All of this section is **[P]**; it collects what sections 5 to 10 introduce. Signatures are settled in the phase that builds them: what PP1 to PP3 built is settled (12.1, after the block).

### 12.1 Overview

```scala
package com.anjunar.scalaee.property.policy

// the application's vocabulary (5.1): caller type C, principal type K
trait PolicyDsl[C, K]:
  def principal(caller: C): Option[K]
  // rules (5.2)
  val everyone, nobody, owner, whileNew: Rule[C]
  def caller(name: String)(test: C => Boolean): Rule[C]
  def test[E](name: String)(test: (C, E) => Boolean)(using TypeToken[E]): Rule[C]
  def managed(setting: Managed): Rule[C]
  def asks[Q, A](fact: Fact[Q, A])(question: Asked[C, K] => Option[Q])(decide: (Asked[C, K], Option[A]) => Boolean): Rule[C]
  val sharing: Fact[SharingKey[K], Sharing[K]]
  // grants (5.3), inside rules[E] { e => … }
  inline def rules[E](inline body: E => Grants ?=> Unit)(using TypeToken[E]): TypeRules[C, K]
  // readable, writable, hidden, default, ownedBy: inline operators on the capture protocol

sealed abstract class Rule[-C]                          // immutable; &&, ||, unary_!; contravariant (PP1)
final class TypeRules[C, K]                             // the section of one type, tied to its vocabulary (F21)
final class Managed(val name: String, val public: Boolean = false)
final case class Sharing[K](everyone: Boolean, principals: Set[K])
final case class SharingKey[K](owner: K, setting: String)
final class Fact[Q, A](val name: String)
trait FactLoader[Q, A];  trait AsyncFactLoader[Q, A]
trait ReferenceSupport                                  // 5.8: isReference, dereference, target
enum Mode { case Read, Write, Input }                    // Input: what a document asks, reading and writing (7.2)
enum State { case Existing, New }
enum OnMissing { case Fail, Deny, Load }

final class Policy[C, K]:                               // immutable, shared (6.1)
  def session(caller: C): PolicySession
  def describe: String
  def coverage(classes: Iterable[ClassDescriptor[?]]): Seq[Uncovered]
  def holds[E](condition: Condition[E], root: E, sharings: SharingKey[K] => Option[Sharing[K]]): Boolean   // 9.5
object Policy:
  def build[C, K](resolver: PropertyResolver, dsl: PolicyDsl[C, K],
                  references: ReferenceSupport = ReferenceSupport.none)(sections: TypeRules[C, K]*): Policy[C, K]

trait PolicySession:                                    // one per caller and request (6)
  def using[Q, A](fact: Fact[Q, A], loader: FactLoader[Q, A]): PolicySession          // and one for an AsyncFactLoader
  def onMissing(mode: OnMissing): PolicySession
  def root(…): ObjectDecisions;  def on(…): ObjectDecisions                 // 6.2
  def prepare(…): Unit;  def prepareAsync(…): Future[Unit]                  // 7.2
  def load[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Unit;  def loadAsync(…): Future[Unit]
  def forget(fact: Fact[?, ?]): Unit
  def condition[E, V](path: PropertyPath[E, V], mode: Mode = Mode.Read): Condition[E]       // 9
  def describe(target: AnyRef, state: State = State.Existing,
               owner: Option[Any] = None): Seq[PropertyAccess]              // 10
  def explain(decisions: ObjectDecisions, property: LogicalProperty[?]): String
  def misses: Int

trait ObjectDecisions                                   // 6.2; mayRead, mayWrite, nested, describe
enum Condition[E]                                       // 9.2: &&, ||, !, isExact, strict, render
final case class PropertyAccess(…);  final case class SettingRef(…)         // 10
final class PolicyException;  final class FactNotLoaded                     // "[scala-ee-property-policy] …"
```

**Settled in PP1** (report 3). Built and settled: `PolicyDsl` without `managed`, `asks` and `sharing`; `Rule[-C]`, contravariant, so that a rule of a supertype of the caller fits and a rule of a vocabulary with another caller type is a compile error; `TypeRules[C, K]`; `ReferenceSupport`; `State`; `Policy`, `build`, `describe`, `coverage`, and `final case class Uncovered(cls: ClassDescriptor[?], reason: String)`; and these:

```scala
trait PolicySession:
  def root(target: AnyRef | Null, model: PropertyModel[?], state: State = State.Existing,
           owner: Option[Any] = None): ObjectDecisions   // target null: an object not constructed yet
  def on(target: AnyRef, state: State = State.Existing, owner: Option[Any] = None): ObjectDecisions
  def explain(decisions: ObjectDecisions, property: LogicalProperty[?]): String

trait ObjectDecisions:
  def mayRead(property: LogicalProperty[?]): Boolean
  def mayWrite(property: LogicalProperty[?]): Boolean
  def nested(property: LogicalProperty[?], value: AnyRef | Null, model: PropertyModel[?], state: State): ObjectDecisions
  def mayRead[E, V](path: PropertyPath[E, V]): Boolean    // a path of one step from the class or a base type of it
  def mayWrite[E, V](path: PropertyPath[E, V]): Boolean

final class PolicyException(val problems: Seq[String], message: String) extends RuntimeException(message)
```

`default(read = …, write = …)` takes `Rule[C] | Null` for an access it does not state; its write applies only to properties that can be written. The rest of the block, and `ObjectDecisions.describe`, are PP2's and PP3's.

**Settled in PP2** (report 3). `managed`, `asks` and `sharing` in `PolicyDsl`; `Managed`, `Sharing`, `SharingKey`, `Fact`, both loaders, `Mode` and `OnMissing` as in the block; and these:

```scala
trait PolicySession:
  def using[Q, A](fact: Fact[Q, A], loader: FactLoader[Q, A]): PolicySession
  def using[Q, A](fact: Fact[Q, A], loader: AsyncFactLoader[Q, A]): PolicySession
  def onMissing(mode: OnMissing): PolicySession
  def prepare(root: Any, within: Bounds = Bounds.everything, mode: Mode = Mode.Read, state: State = State.Existing,
              owner: Option[Any] = None): Unit
  def prepareAsync(root: Any, within: Bounds = Bounds.everything, mode: Mode = Mode.Read, state: State = State.Existing,
                   owner: Option[Any] = None): Future[Unit]
  def load[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Unit
  def loadAsync[Q, A](fact: Fact[Q, A], questions: Iterable[Q]): Future[Unit]
  def forget(fact: Fact[?, ?]): Unit
  def describe(target: AnyRef, state: State = State.Existing, owner: Option[Any] = None): Seq[PropertyAccess]
  def misses: Int

trait ObjectDecisions:
  def describe: Seq[PropertyAccess]

final class Bounds:                                     // 7.2: the paths, compiled into a tree once
  val paths: Vector[PropertyPath[?, ?]]
object Bounds:
  val everything: Bounds
  def apply(paths: PropertyPath[?, ?]*): Bounds         // without paths nothing is selected

final class Asked[C, K]:                                // 7.1: what the functions of an asks receive
  val caller: C;  def principal: Option[K];  def owner: Option[K];  val target: AnyRef;  val property: String

final case class SettingRef(owner: Any, setting: Managed)
final case class PropertyAccess(property: LogicalProperty[?], read: Boolean, write: Boolean, setting: Option[SettingRef])
final class FactNotLoaded(val fact: String, val question: Any, val property: String, message: String)
    extends RuntimeException(message)
```

`loadAsync` is new: on Node.js a glue that knows its questions loads them without a walk (7.2, 7.4). `Bounds` is the policy's own class, which the bridge computes from its bindings (11.2). `Asked.target` is never null, since an object that does not exist before the call never reaches an `asks` (5.2). `prepare` and `prepareAsync` take a page as a collection, an array or an `Option`. Every loader `prepare` calls must be a `FactLoader`; an `AsyncFactLoader` there fails with a message that names `prepareAsync`. The condition of 9 remains PP3's.

**Settled in PP3** (report 3). The algebra of 9.2 as in its block, with these members, and the reference interpreter on
`Policy`:

```scala
enum Condition[E]:                                      // the cases of 9.2
  def &&(other: Condition[E]): Condition[E]             // simplified as condition(path) simplifies (9.2)
  def ||(other: Condition[E]): Condition[E]
  def unary_! : Condition[E]
  def isExact: Boolean                                  // nothing opaque anywhere
  def strict: Condition[E]                              // every opaque part by polarity; exact (F15)
  def render(show: Any => String): String               // for logs and tests: owner(User.id) = ann || shared(…)
  def render: String
object Condition:
  def and[E](parts: Seq[Condition[E]]): Condition[E];  def or[E](parts: Seq[Condition[E]]): Condition[E]
  def not[E](c: Condition[E]): Condition[E]

final class Policy[C, K]:
  def holds[E](condition: Condition[E], root: E, sharings: SharingKey[K] => Option[Sharing[K]]): Boolean
  def resolver: PropertyResolver                        // the one the policy was built with (11.2 point 7; F13)

trait PolicySession:
  def condition[E, V](path: PropertyPath[E, V], mode: Mode = Mode.Read): Condition[E]   // Mode.Input is refused
```

9.5 wrote the interpreter as `condition.holds(root, sharings)`. It is `policy.holds(condition, root, sharings)`: it reads
owner paths with the policy's resolver and its `ReferenceSupport`, exactly as the decisions do, and a condition is a
plain value that carries neither. `holds` on a condition that is not exact throws; its `strict` form has an answer on
every row. `condition(path, Mode.Input)` throws as well: `Input` is what a walk loads, not a question about a row.
`resolver` was added at the mapper's request for J5b: the bridge checks at startup that mapper and policy resolve paths
through the same `PropertyResolver` (11.2 point 7; F13).

The kit is the module `scala-ee-property-policy-testkit` (`policy-testkit/`, JVM and Scala.js), package
`…policy.testkit`:

```scala
trait ConditionAdapter:                                 // what an adapter gives the kit
  def store(world: KitWorld): Unit                      // its members, profiles, groups and sharings, replacing the last
  def select[E](root: KitRoot[E], condition: Condition[E]): Set[UUID]   // the ids its translation selects; exact
  def sharings: FactLoader[SharingKey[UUID], Sharing[UUID]]             // its store as the loader of `sharing`
object PolicyKit:
  def check(adapter: ConditionAdapter, seeds: Range = 1 to 30): KitReport
final case class KitReport(seeds: Int, conditions: Int, exact: Int, strict: Int, rows: Int, failures: Vector[String]):
  def passed: Boolean;  def summary(shown: Int = 5): String
final class InterpreterAdapter extends ConditionAdapter  // the reference: in memory, selects with Policy.holds
object PathDecisions:                                   // the decisions along a path from an object, as a walk makes them
  def along(session: PolicySession, resolver: PropertyResolver, references: ReferenceSupport, root: AnyRef,
            path: PropertyPath[?, ?], mode: Mode): Set[Boolean]
```

with the kit's own model (`KitMember`, `KitProfile`, `KitGroup`, `KitRef`, described by Reflection's plugin in the
kit), its policy (`KitPolicy`, `KitAccess`, `KitSettings`, `KitReferences`), its roots and paths (`KitRoot`,
`KitPaths`) and its generated worlds (`KitWorld`, `KitWorlds.generate(seed)`, the same for a seed on every platform).
An adapter maps the kit's model to its own tables; the kit gives it the strict form of a condition that is not exact,
and compares, for every caller and path of every world, the rows it selects and the sharings its store answers with
the decisions.

### 12.2 An example from end to end

The user feature of the application, on models that hold properties:

```scala
object Profile:
  val nickName  = Managed("nickName", public = true)
  val image     = Managed("image", public = true)
  val firstName = Managed("firstName");  val lastName = Managed("lastName");  val birthDate = Managed("birthDate")
  val street    = Managed("street");     val number   = Managed("number")
  val zipCode   = Managed("zipCode");    val country  = Managed("country")

object UserRules:
  import Access.*
  private val own = whileNew || owner

  val entities: TypeRules[Caller, UUID] = rules[AbstractEntity] { e =>   // once every entity has moved (11.6)
    readable(e.id); readable(e.version); readable(e.created); readable(e.modified); readable(e.links)
    hidden(e.tenant)
  }
  val users: TypeRules[Caller, UUID] = rules[User] { u =>
    ownedBy(u.id)
    default(write = own)                                   // writing of what is decided below; decides nothing itself (5.7)
    readable(u.nickName, managed(Profile.nickName))
    readable(u.image,    managed(Profile.image))
    readable(u.info)
    readable(u.address)
    readable(u.emails, owner);  writable(u.emails, nobody)
    hidden(u.nickNameKey);  hidden(u.locked);  hidden(u.membershipRoles)
    // every further member of User: an entry of its own, or the build lists it (5.7)
  }
  val infos: TypeRules[Caller, UUID] = rules[UserInfo] { i =>          // nested in a user: his owner is theirs
    default(write = own)
    readable(i.id, owner)                                  // today the owner alone (2.3)
    hidden(i.version); hidden(i.created); hidden(i.modified); hidden(i.links)   // today never written
    readable(i.firstName, managed(Profile.firstName))
    readable(i.lastName,  managed(Profile.lastName))
    readable(i.birthDate, managed(Profile.birthDate))
  }
  val addresses: TypeRules[Caller, UUID] = rules[Address] { a =>
    default(write = own)
    readable(a.street,  managed(Profile.street));   readable(a.number,  managed(Profile.number))
    readable(a.zipCode, managed(Profile.zipCode));  readable(a.country, managed(Profile.country))
  }

val policy = Policy.build(resolver, Access)(UserRules.entities, UserRules.users, UserRules.infos, UserRules.addresses)
```

`UserInfo` keeps today's visibility of its inherited members: its `id` for the owner alone, the other four not at all, since its schema does not register them (2.3; F7). Whether they should become public is a decision of its own, not one this migration makes. `Address` registers the members of `AbstractEntitySchema` **(src)** and inherits the `entities` grants.

A request that lists members, on the JVM:

```scala
val session = policy.session(caller).using(Access.sharing, store)       // per request; under CDI a bean
val access  = PolicyAccess(session, mapper)                             // the mapper's bridge (J5b); checks the resolver

val page = users.search(query)                                          // fifty users with info and address
access.prepare(page, UserRow.list)                                      // one statement: the sharings the walk will ask for
val json = mapper.withAccess(access).write(page, UserRow.list)          // every decision in memory
```

The same policy elsewhere:

```scala
session.load(Access.sharing, owners.map(o => SharingKey(o.id, Profile.image.name)))
owners.forall(o => session.on(o).mayRead(PropertyPath[User](_.image)))  // may this caller fetch the profile image? (6.2)
session.condition(PropertyPath[User](_.info.get.lastName))              // for a member v: OwnerIs(User.id, v) || Shared(User.id, lastName, v)
session.describe(user)                                                  // for its owner: nickName → SettingRef(user.id, Profile.nickName), …
session.describe(info, owner = Some(user.id))                           // an info has no owner of its own (10)
```

---

## 13. Platforms

| Target | Status | Note |
|---|---|---|
| JVM (JDK 25) | supported | Synchronous loaders; `prepare` |
| GraalVM native image | supported | Closed world, no metadata file: the policy uses Reflection's descriptors and the engine only |
| Scala.js on Node.js | supported | A backend like the others (2.6). Loaders that read a database are asynchronous; `prepareAsync` (7.4) |
| Scala.js in a browser | not a target | The client runs the mapper's `permitAll` without a policy **[R]** (RQ12). The module would link there, since it uses nothing of a platform; nothing is designed for it |
| Scala Native | not proposed | Property's rows there are built and compared but not published; the policy has no consumer there (Q-PP10) |

The same policy and the same session give the same decisions on every target; the conformance programs compare their logs with golden files on HotSpot, in a native image and on Node.js after `fastLinkJS` and `fullLinkJS` (18). Nothing in shared code blocks, uses a thread-local or a clock.

---

## 14. What the policy guarantees

All of this section is **[P]**: it is what the design promises once it is built, and what its tests have to show (18).

### 14.1 Guarantees

| | Guarantee | Established by |
|---|---|---|
| 1 | **Closed.** An access that no grant allows is refused: a property without an entry, a class without rules, an object whose class is not described | 5.4, step 3; 5.7 |
| 2 | **Unknown is never yes.** A rule that depends on a fact nobody loaded gives no decision: it fails, or refuses (7.3). A condition with an opaque part never admits a row the rule might refuse (9.2). A rule whose function throws gives no decision either: the exception leaves the call | 5.2 (three values inside), 7.3, 9.2 |
| 3 | **Decided before the first request.** Every path resolves; every logical property of every type with rules, and of its described subtypes, is decided; no property has two rules for one access | 5.7 |
| 4 | **One definition.** The decision in memory, the condition for a query and the description for a client are computed from the same rule value. For every exact condition, decision and condition agree | 5.2, 9.5 |
| 5 | **The owner cannot be claimed by a document.** The owner is read from the object as it is before the call's first write. An existing object inherits its holder's owner only where the holder holds it before the call, so a document that places a foreign object under a holder of its own gives that object no owner there, whatever a resolver answers. An object that does not exist yet belongs to the owner of what will hold it | 5.5 (F10); JM 9.1 |
| 6 | **A description tells a caller about himself only.** It holds the caller's own access and, for the owner alone, his settings. No rule name, no explanation and no other user's sharing reaches a response | 6.3, 10 |
| 7 | **The same answer everywhere.** A decision depends on the policy, the caller, the object, its state and the loaded facts, and on nothing else: no clock, no randomness, no order of hashing. HotSpot, a native image and Node.js give the same answers | 13 |
| 8 | **A policy never changes.** It is immutable after `build`; a session changes only by loading facts, and a fact once loaded keeps its answer until the session forgets it | 6.1, 7.2, 8.3 |

### 14.2 What it does not guarantee

* **The model is not guarded.** Application code that calls `property.set` or reads a member is never asked (2.6). The policy holds at the borders that ask it.
* **A mapper without a policy guards nothing.** `permitAll` is the client's mode and allows everything (RQ12). None of the guarantees above holds for a mapper that was built with it, on whichever side it runs (R-PP13).
* **A query that does not ask is not restricted.** A hand-written statement that filters or sorts by a managed column without the property's condition lets a caller find what he may not see. The adapter's operator makes the right form the short one (9.3); it cannot forbid the wrong one.
* **The caller is believed.** The policy does not check where a caller value comes from.
* **Functions are the application's.** The function of a `caller`, a `test` or an `asks` must be pure, must not load and must not block. The policy cannot check that; on Node.js a function that needs a database cannot be written at all, which is the reason facts exist.
* **Facts are as old as their loading.** A sharing that changes while a request runs is seen by the next session, or after `forget` (8.3).
* **No element is hidden**, and no row is filtered (3.3).
* **That a value exists.** A refused property is left out of a document; a client that knows the model knows that something was left out. For a managed property that is by design: the browser shows that the owner keeps it private.
* **`OnMissing.Deny` hides a missing `prepare`**: a field disappears from a document, or a caller's change is dropped, instead of a request failing. The session counts it (R-PP6; F21).
* **Whether an existing object may be attached at a position.** The containment check of 5.5 takes the owner away from a foreign object; a rule that does not read the owner, `everyone` or `administrator`, still decides on it. Whether a caller may place an existing object somewhere is the resolver's question (JM 9.4) and the process layer's, as it is today's reference check's **(src)** (`OwnedReferenceAccess`). XR-PP1 point 5 recommends that a resolver answers such objects only where they are held.

### 14.3 Errors

| Type | When | Carries |
|---|---|---|
| `PolicyException` | `Policy.build`: every failure of 5.7, all of one build together | The types, properties and causes |
| `FactNotLoaded` | A decision under `OnMissing.Fail` (7.3) | The fact's name, the question, the type and property that asked |
| A compile error | `writable` on a holder declared read-only; an `ownedBy` path that does not end at the principal's type; a parameter used outside a path (Prop. 23.3) | The policy's own message |

Messages begin with `[scala-ee-property-policy]`. They name types, properties, rules, settings and the keys of questions, and never the value of a property, so that a log of policy errors holds no data of a user. An exception a rule's function throws is passed on unchanged.

---

## 15. Performance and budgets

### 15.1 Concept

**[P]** What depends on types is computed when the policy is built; what depends on the caller, once per session; a decision only looks up.

| Computed | When | Holds |
|---|---|---|
| The table of a class | `Policy.build`, for every class with rules and every described subtype | Per logical property the read rule and the write rule in compiled form, and which kinds of leaf each contains; the resolved `ownedBy` path; whether any rule of the class reads the owner, the object or a fact |
| The answers of the caller's rules | Per session, each on first use | One slot per `caller` rule of the policy |
| The decisions of a class marked shareable (6.2): its rules read the caller alone, and none of its properties holds a type that inherits its owner | Per session, class and state, on first use | One `ObjectDecisions`, shared by all objects of the class and state (F14) |
| The decisions of any other class | Per object entered | One small object: the table, the owner, the object, the state |
| Facts | Per session, by `prepare` or `load` | Per fact the answers by question; sharings by owner, then by setting |

* **Nothing grows with data** except a session's facts, which grow with the questions of one request and go with it. No cache holds an application object beyond a call (6.4).
* **A decision** is the lookup of the property in the class's table and the evaluation of its rule: for a rule of the caller a read of a slot, for `owner` one comparison, for `managed` at most two lookups in the session's sharings. None of them allocates: **[V]** for the rules of PP1 (E-PP5) and for `managed` (E-PP7, A-PP4), also in the interpreter. An `asks` allocates in the interpreter only, the `Asked` it hands over and the application's `Option` (E-PP7). Property's engine gives a logical property no position in its model **(src)**, so the table is found by the property's identity; PP1 keys it by Reflection's member, which a class's own and applied models share and which is equal by identity, so that F13's case cannot occur.
* **Entering an object** reads the owner along its path: one dispatcher call per step, usually one or two. An existing object that inherits its owner costs the containment check of 5.5 instead: one read of the holder's property and a comparison by identity; for a collection one identity set per collection and call, built on the first element entered (F10).
* **`prepare`** is one walk that reads values and builds no document, and one loader call per fact. A store may answer a session with the principals of each sharing reduced to the session's caller, since a session asks for one caller only; a large sharing then costs a row, not its members.
* **A condition** is a tree of a few nodes, built on demand without I/O. It is not cached by the policy; an adapter caches its statement by the condition's shape (9.3).
* **Memory is not a criterion**, as in Property (the owner, 2026-12-03); budgets are time and allocation per operation. Bundle size is not one either: the policy is linked into backends only (13).

### 15.2 Budgets

All are set after their first measurement, as the siblings do; until then they are directions. The reference graph is the application's: a page of fifty users with `info` and `address`, nine managed properties each, and the mapper's own reference documents (JM 18.2).

| | What | Direction | Phase |
|---|---|---|---|
| B-PP1 | A decision whose rule reads the caller, the owner, the state or a loaded sharing | No allocation (XR-J5.10, JM B-J3); time as information, against the mapper's `permitAll` | PP1, PP2 |
| B-PP2 | Entering an object | Nothing allocated for a class marked shareable (6.2); one object otherwise; for an existing object that inherits its owner, the containment check of 5.5 on top | PP1 |
| B-PP3 | Loader calls of one `prepare`, for a graph of any size | Exactly one per fact with open questions; none where no rule on the way reads a fact. This one is a count, not a time, and holds from the first build | PP2 |
| B-PP4 | `prepare` of the reference page, in memory, against the mapper's `write` of the same page | Cheaper than the write it precedes | PP2 |
| B-PP5 | The mapper's `write` of its reference documents through the bridge, against `permitAll` | Information, then a budget; it is measured in the mapper's J5b | J5b |
| B-PP6 | `Policy.build` for a policy of the application's size, about 140 types and 700 properties, cold and warm | Information; the comparison is the mapper's `preload` (JM B-J6) | PP1 |
| B-PP7 | `session.condition(path)` | Information | PP3 |

Benchmarks live in a module of their own, are run on demand and are not part of the build's verification, as in the siblings.

**Measured in PP1** (E-PP5; report 7), on HotSpot, Scala 3.9.0 and 3.10.1. B-PP1: a decision allocates nothing, also in the interpreter, whether its rule reads the caller, the owner, the state or the object; 10 to 12 ns. B-PP2: entering an object of a shareable class allocates nothing; any other object exactly one of 48 bytes, the containment check included; 14 to 38 ns. B-PP6: a generated policy of 141 types and 982 decided properties (700 declared) builds in 51 to 58 ms cold, after 70 to 78 ms for its sections and 138 to 164 ms for the engine's models, and in 0.5 ms (models cached) to 1.7 ms (a new resolver) warm. The directions of B-PP1 and B-PP2 hold; their budgets are set with PP2's measurement, which adds `managed`.

**Measured in PP2** (E-PP7; PP2 report 7), on HotSpot, Scala 3.9.0 and 3.10.1. B-PP1 for `managed`, rows 2 to 5 of 8.2 with the sharings loaded: 0 bytes per decision, also in the interpreter; 20 to 21 ns. B-PP3 holds as a test for pages of 1, 10 and 200 users (E-PP6). B-PP4: `prepare` of the reference page costs 0.56 to 0.71 of the walk that decides and renders it, in five runs; the walk is the suite's stand-in for the mapper's `write`, since the bridge is J5b's. The first measurement was 1.04, before `prepare` found nested tables by class (PP2 report 4.2).

**Measured in PP3** (E-PP9; PP3 report 7), on HotSpot, Scala 3.9.0 and 3.10.1. B-PP7: `session.condition(path)` costs 0.6 to 0.8 µs and about 1.5 KB per condition, on four paths of one to three steps through a holder, a reference and a collection. A condition is built anew on each call; a query asks for one per path and statement, and an adapter caches its statements by the condition's shape (9.3), so no cache is proposed. The budgets of PP1 and PP2, run again, keep their directions.

**Proposed budgets** [P], each asserted by the suites as written here, for the owner to set (at the latest with PP5, 18.2): B-PP1, 0 bytes per decision whatever its rule reads among the caller, the owner, the state, the object and a loaded sharing, checked in the interpreter; B-PP2, 0 bytes for entering an object of a shareable class and one object otherwise; B-PP3, the count as stated; B-PP4, `prepare` below the walk it precedes, measured again against the mapper's `write` in J5b. Times stay information.

**Set in PP5** [D] (the owner, 2026-12-08, "alles wie empfohlen", E-PP11): B-PP1 to B-PP4 as proposed in the paragraph above. B-PP5, B-PP6 and B-PP7 are information. J5b measured the mapper's B-J2 with `permitAll` and not the bridge against it, so B-PP5 has no figure; B-PP4 against the mapper's own `write` comes when the application's page is written through the bridge (PP5 report 4).

---

## 16. Decision records

Each record states the decision and the alternatives that lost. ADR-PP04, ADR-PP07 and ADR-PP10 are *Accepted* with the owner's answers to Q-PP2, Q-PP3 and Q-PP1 (E-PP2). The others are *Proposed*; ADR-PP08 is tied to Q-PP4 only in what a query does with a condition, which is decided (9.3).

**ADR-PP01 — Rules are values of known kinds, combined by operators.** *Proposed.*

* **Decision.** 5.2: seven kinds of leaf and `&&`, `||`, `!`. The policy knows what each kind reads.
* **Rejected:**
  * Rules as functions, as in the pilot. A function can be called and nothing else: no condition for a query, no collecting of what a graph will ask, no evaluation of the caller's part once, no printed policy.
  * Rule classes created through CDI, as in the application. Twenty-one classes for combinations of a handful of read rules with a handful of write rules (2.2); a class per rule is what the request removes.
  * Annotations on the members. Property's core defines none (ADR-P11), a model class would name the application's roles, and a rule could not be composed.
* **Evidence.** The application's 24 classes written in the seven kinds (11.6); the count of their uses (E-PP1).

**ADR-PP02 — The application fixes the caller's type and the principal's type in one vocabulary object.** *Proposed.*

* **Decision.** 5.1: `object Access extends PolicyDsl[Caller, UUID]`. The policy asks one thing of a caller, its principal.
* **Rejected:**
  * A caller interface of the policy's own (`Identity` with roles). The policy would decide what a role is, and every application would adapt to it.
  * Type parameters on every rule and section. `rules[Caller, UUID, User] { … }` at every use.
  * The current caller from a thread-local or a CDI bean inside the policy. A dependency on CDI, a hidden input, and nothing that survives a suspension on Node.js.

**ADR-PP03 — Grants per type and one step; reading and writing are looked up separately; the owner is passed down.** *Proposed.*

* **Decision.** 5.3 to 5.5. The pilot's shape **[V]** (E-P64), with three corrections: the nearest explicit entry wins per access, a contradiction fails the build, and an owner path may have several steps. Since draft 0.4 an existing object inherits an owner only along containment as it is before the call, and an owner path without a value means no owner (F10, F16).
* **Rejected:**
  * A policy per root type with paths of several steps (the example of Prop. 23.4). A nested type would need its rules restated under every root, a recursive type has no finite set of paths, and a subtype met at run time has no path (Prop. 23.5, 23.9).
  * One entry per property for both accesses, as in the pilot. A subclass that adds a write rule would lose the inherited read rule.
  * The object's owner asked from the object (`OwnerProvider`). Every nested class needs a member that points back to its owner, which the ORM's model does not have (ORM 3.1).
  * Rules by route, in addition. Nothing in the application needs them (Q-PP7).

**ADR-PP04 — Closed, and complete by construction; a default covers only what its type declares.** *Accepted* with Q-PP2 (2026-12-06, E-PP2).

* **Decision.** 5.4, 5.7. Since draft 0.4, in the sense of the decision, a default decides a property by itself only where it states both accesses (F5).
* **Rejected:**
  * Open by default: readable unless a rule says otherwise. A new member is published by omission (JM R-J6). The old mapper is not open: its schemas are whitelists (2.2, F20).
  * Closed without a completeness check, as the pilot. A new member is silently missing from every document, and nobody is told.
  * A default that applies to everything below a type. A default in a base class would decide for members of subclasses its author never saw.
  * No default at all. 459 grants that say the same (E-PP1).
  * A switch that makes a policy permit everything, for the client. The client needs no policy at all (RQ12): the mapper's `permitAll` is that mode, without the policy in the bundle and without a way to switch "closed" off on a server (2.6).

**ADR-PP05 — One session per caller and request.** *Proposed.*

* **Decision.** 6: an immutable, shared policy; a session that holds the caller, the answers of his rules and the loaded facts, and is what every consumer asks.
* **Rejected:**
  * The caller as an argument of every question (`policy.mayRead(identity, …)`, the pilot). Nowhere to keep what the caller's rules answered or what was loaded; the mapper's SPI has no caller in its signatures on purpose (JM 11.1).
  * State in the policy, keyed by caller. A cache that grows with users and has to be invalidated.
  * A session per mapper call. Two calls of one request would load the same sharings twice.

**ADR-PP06 — Decisions never load; facts are loaded before the walk.** *Proposed;* the behaviour for a missing fact is Q-PP5.

* **Decision.** 7: facts, loaders in a synchronous and an asynchronous form, `prepare` and `prepareAsync`, three values inside a session. Since draft 0.4 a merge prepares the facts of read and write rules, and objects the mapper's resolver finds are prepared where they are found: by the bridge per resolver round, or by the glue before the call (F2).
* **Rejected:**
  * Loading inside a rule on first use, as `ManagedVisibilityContext` does. One query per owner and property (2.3), and impossible on Node.js, where the answer is a `Future` and the walk cannot wait.
  * Asynchronous decisions (`mayRead: Future[Boolean]`). The mapper's walk, its SPI and its phase 2 are synchronous by decision (JM ADR-J07; Servlet XR-S3); every consumer would become asynchronous for the sake of one kind of rule.
  * The mapper collecting the questions in a first pass of its own. The mapper would learn what a fact is; forms and endpoints that ask the policy without a mapper would have nothing.
  * Loading every sharing of every owner in the result with the query that loaded it, always. It ties the policy to one store; as an optimisation of a store it stays possible (11.3).

**ADR-PP07 — Managed visibility is a rule on a declared setting; the data is a fact behind a store SPI.** *Accepted* with Q-PP3 (2026-12-06, E-PP2).

* **Decision.** 8: `managed(setting)`, `Managed`, `Sharing`, the decision table of 8.2, the store's five duties.
* **Rejected:**
  * A holder type `ManagedProperty[T]` in the model that carries its own visibility. Access information in a property is what Prop. 23.5 excludes **[D]**; the setting belongs to an owner, not to an object; and a holder could not be asked by a query.
  * The setting's name taken from the member that carries the rule, as today. Renaming a member orphans the stored decisions, and two members with one name share a setting by accident (2.3).
  * Tables and entities of the policy's own. The policy would depend on a database layer, and the application's existing rows would have to move.
  * A model of audiences beyond "everybody" and "these users" (groups, friends, roles). Not asked for; `asks` expresses such a rule on a fact of the application's own.

**ADR-PP08 — A rule's second evaluation is a neutral condition; adapters translate it; a reference interpreter defines it.** *Proposed;* what a query does with it is Q-PP4.

* **Decision.** 9: `session.condition(path)`, the algebra of 9.2, opaque parts that never widen, the reference interpreter and the conformance kit.
* **Rejected:**
  * The rule written again by each query layer, as today (three times, 2.3). Nothing keeps the copies equal.
  * SQL or JPQL text generated by the policy. The policy would know tables, dialects and a query language; it knows types and paths.
  * Loading candidates and deciding in memory. Paging and ranking are wrong when rows fall out afterwards, and a count tells what the caller may not see.
  * Conditions only for rules that are closed under translation, with a compile error for the rest. `test` exists for rules a database cannot see; refusing to combine it would push such rules out of the policy.

**ADR-PP09 — Access is described as data; links are the glue's.** *Proposed;* Q-PP8.

* **Decision.** 10: `session.describe(target, state, owner)` with `SettingRef` for the owner.
* **Rejected:**
  * The schema with every entity, as `SchemaHateoas` sends it. The static part is the mapper's schema, fetched once (JM 13.1); what differs per object is the caller's access.
  * Links made by the policy. It would know URLs and the REST layer.
  * The policy evaluated in the browser. It would need the roles, owners and sharings of other users there (JM 11.4).

**ADR-PP10 — A module of its own in Property's repository; adapters live with what they adapt.** *Accepted* with Q-PP1 (2026-12-06, E-PP2).

* **Decision.** 4: `scala-ee-property-policy` and its test kit here; the mapper's bridge in the mapper's repository, the ORM's adapter in the ORM's.
* **Rejected:**
  * Part of Property's core or of the engine. Decided against in Prop. 23.5 **[D]** (Q-P52).
  * Part of the mapper. Forms, endpoints and queries would depend on the mapper to ask the policy (JM Q-J3, option (b)).
  * Adapters in the policy's repository. The policy's build would depend on the mapper and the ORM, and each would be released behind the other.

---

## 17. Risks, assumptions, questions and requests

### 17.1 Risks

| Id | Risk | Likelihood, impact | Mitigation |
|---|---|---|---|
| R-PP1 | One rule has two evaluations. If the condition admits a row the decision refuses, a search finds by what the caller may not see; if it refuses one the decision admits, results are missing | Medium, high | Both come from one value (5.2); a reference interpreter defines every node; a property over generated cases in the policy's tests; a conformance kit every adapter must pass against its database (9.5); an opaque part never widens (9.2). Built in PP3 (E-PP8, E-PP9): the interpreter, the property, the kit; twelve faults found (A-PP8). Open: an adapter passing the kit against its database (PP4, A-PP7), and owner paths through an unloaded reference, which the kit cannot see (5.8). PP4: the ORM's adapter passes the kit on PostgreSQL 19 (E-PP10); the rule of 5.8 stands, and the ORM's recommended owner path is the reference's own id |
| R-PP2 | The ORM is an undecided draft. The store, the array column for principals, `Ref` in owner paths and the operator for conditions are designed against it | High, medium | The policy depends on nothing of the ORM: a loader is one method, a condition eight kinds of node. The application's adapter on JPA proves both before the ORM exists (11.3); XR-PP2 goes to the ORM's architecture |
| R-PP3 | The walk that prepares and the walk that decides reach different objects, so a decision meets a fact that was not loaded | High until XR-PP1 point 2 is built, then medium; medium | The bridge computes the bounds from the bindings: view, narrowings and `@JsonAlways` (7.2, 11.2; F3). `prepare` keys its visits by object, owner and state, so an object reached under two owners is prepared for both (F3). A merge prepares the facts of read and write rules (`Mode.Input`); the objects the resolver finds are prepared per round on the JVM and before the call on Node.js (7.2; F2). Until the mapper gives the bridge that turn, a merge that reaches a resolved object with a rule on a fact fails closed, and the application has such a merge: the users of a setting, sent back with the owner's document (`ManagedProperty.users`). `OnMissing.Fail` is the default, so a gap shows in the first test and not as a missing field (7.3); a property over random graphs, views and documents (18.4), **[V]** in PP2 for output, for objects under two owners and for merges with `Mode.Input`, with four deliberate faults of `prepare` each caught (E-PP6). It does not cover the mapper's resolver, which is J5b's |
| R-PP4 | A type's `default` decides for members that are added to that type later | Low, high | A default decides a property by itself only where it states both accesses; one that states one access only completes properties decided otherwise (5.7; F5). It covers only what its own type declares (5.4); `policy.describe` as a golden file shows the new line in a review (6.3); the alternative without defaults is option (c) of Q-PP2 |
| R-PP5 | The functions of `caller`, `test` and `asks` are application code: they may load, block, throw or depend on something that changes | Medium, medium | The contract is stated (14.2); a `test` receives the caller and the object and nothing to load with; `caller` rules are evaluated once per session, so an impure one is at least consistent within a request |
| R-PP6 | `OnMissing.Deny` in production hides a missing `prepare`: fields disappear from documents and changes are dropped, silently (F21) | Medium, medium | `Fail` is the default; `session.misses` is counted and can be logged by the glue at the end of a request (7.3) |
| R-PP7 | The completeness check makes the migration heavy: every member of 136 types must be decided before the policy builds | Medium, medium | `default` per type; the build reports all undecided properties at once, with what to write (5.7); a feature migrates type by type, since a type without rules is outside the policy, and the base class gets its section only after the last feature (5.7, 11.6; F6) |
| R-PP8 | The DSL needs shapes of the capture protocol that only the pilot's simple cases have exercised: an owner path of several steps, through `Option` and later through `Ref`, with the principal's type checked by the compiler | Medium, medium | A-PP1, verified first in PP1; the fallback is the pilot's one-step path plus the owner passed down, which covers all of the application's rules except `ownedBy(c.buyer.get.id)`, where the id itself can be the member. A step through `Ref` is transparent by the `ReferenceSupport` of 5.8 and needs no new shape of the protocol (F12) |
| R-PP9 | A decision per property through the bridge costs more than the mapper's budget allows | Low, medium | Shared decisions for classes marked shareable (6.2); slots for the caller's rules; B-PP1, B-PP2 and B-PP5, measured in PP1 and J5b |
| R-PP10 | The policy's API is frozen before its consumers exist | Medium, high | No freeze before the mapper's bridge and one condition adapter have run against it (PP5); the pilot and J0's bridge stand in until then. Done: J5b's bridge and the ORM's adapter ran against it before the freeze (PP5); the one change they caused is additive (A-PP3) |
| R-PP11 | A setting's stored name collides or drifts: two features declare the same name, or a name is changed in code while rows exist | Low, high | Two settings with one name fail the build (5.7); the name is stated where the setting is declared and nowhere derived (8.1); the guide says that changing it is a data migration |
| R-PP12 | This design rests on readings and on a pilot of 193 lines; no experiment was run for it | Medium, medium | PP1 begins with the assumptions; the independent review before it is built (Q-PP11) is done and worked in (E-PP3, draft 0.4); it too read and did not compile, so A-PP1, A-PP3 and A-PP10 come first in PP1. PP1 verified A-PP1, A-PP4, A-PP5 and A-PP6 on every platform and A-PP10 by reading, and found one statement without a mechanism (5.8, report 4.1) |
| R-PP13 | A backend serves callers with the mapper's `permitAll`, the client's mode, by mistake: everything bound is readable and writable | Low, high | The mapper cannot be built without naming its access control, so the choice is written out (JM 6.2, 15.2); under CDI the deployment fails without exactly one `AccessControl` bean (JM 16.3); the shared `JsonMapper.permitAll` is one name to search a backend for, and the guide says so |
| R-PP14 | The mapper keeps asking `mayRead` before writing any key, so a property that may be written and not read can never be set; today's site secrets are such properties (F1) | Closed | **[D]** The mapper writes such a property without a comparison from J5b on (JM Q-J18, decided by the owner on 2026-12-06); J5b's conformance program shows it (11.2, 11.6) |

### 17.2 Assumptions

| Id | Assumption | Verified in |
|---|---|---|
| A-PP1 | The capture protocol gives `ownedBy` a path of several steps through holders, plain members and `Option`, and the type of its last step is checked against `K` at compile time, with the policy's own message through catch-all overloads (F21). The operators resolve as members of `PolicyDsl[C, K]`. A step through a declared reference wrapper is captured like any member and made transparent by the policy (5.8; F12). Nothing of this was compiled for the design or the review | **[V]** PP1 (E-PP4): `Commission.buyer.id`, `Gift.giver.id` through an `Option`, `Note.authorId`, `Draft.ownerId` and `Post.author.get.id` through a declared `Ref` compile, resolve and read their owners on HotSpot, in a native image and on Node.js; the wrong ends are compile errors with the policy's message; a generic helper's paths start at the section's own parameter |
| A-PP2 | The mapper's SPI as built carries everything the bridge needs: the owner passed down, the state, decisions from loaded facts. This is the mapper's A-J11 seen from here | **[V]** J5b (JM A-J11, its report 3.2; PP4 report 1) |
| A-PP3 | `PolicySession` and `ObjectDecisions`, traits of `def`s only, work behind CDI's client proxies on HotSpot, in a native image and on Node.js, as the mapper's SPI does (E-J8), although they have generic methods and default arguments, which that SPI does not have (11.4; review, section 3) | **Failed as built** (PP4 report 3): neither trait was described, so no proxy was generated. Revised in PP5, both carry `@reflect`; then **[V]** on HotSpot in the ORM's `PolicyCdiSuite` (E-PP10). The other platforms rest on the generated proxy the mapper runs on all three (JM E-J8) |
| A-PP4 | A decision allocates nothing: the table of a class is found by the property's identity, the caller's rules are slots, sharings are indexed by owner and setting | **[V]** for PP1's rules (E-PP5, B-PP1) and for sharings (E-PP7: `managed` allocates nothing, also in the interpreter) |
| A-PP5 | `ClassDescriptor.baseTypes` lists described traits in linearisation order, so that a section for a trait applies to its implementations | **[V]** PP1 (E-PP4): `rules[Stamped]` decides `User.stamp` and `Admin.stamp` on every platform |
| A-PP6 | `registry.subtypesOf` gives every described subtype of a type with rules on every platform, so that the completeness check is complete. The mapper verified the same for its subtype tables (A-J2) | **[V]** PP1 (E-PP4): `Admin` below `User`, sixteen entities below `AbstractEntity`; a policy without `rules[Admin]` fails |
| A-PP7 | `Shared` has one translation with one meaning in JPA criteria and in the ORM's SQL, whether the principals are a join table or an array column | **[V]** PP4 for the ORM's SQL, principals as an array column (E-PP10: 30 worlds, 3780 conditions, 14877 decisions on PostgreSQL 19.0). JPA criteria are the application's adapter's, if it is written (JM Q-J5), with the kit as its acceptance |
| A-PP8 | Generated graphs, callers and sharings find a disagreement between decision and condition, if every kind of node and every simplification occurs among the cases | **[V]** PP3 (E-PP9): twelve faults in the simplifier, `strict`, the translation and the interpreter, put in one at a time, each failed the property on generated worlds |
| A-PP9 | Reading the owner on entering an object triggers no load. True for holders and `Ref.id` (ORM 3.2); on today's Hibernate entities a path through a lazy reference would load, so there the owner path ends at a foreign key the entity holds | **[V]** PP4 for the ORM's `Ref` (E-PP10): no statement, the target unloaded, the condition the foreign key without a join. On the application's Hibernate model it stays a rule for its sections |
| A-PP10 | The application has no subtype with an `ownedBy` of its own below a type that has one, so that the build's refusal of such a subtype (5.7) costs it nothing (F11). Not checked by the review either | **[V]** by reading in PP1 (report 4.4): the nine classes of `anjunar-stack` (`38b80ce8`) that implement `OwnerProvider` extend `AbstractEntity` directly, and none has a subclass. Building the application's policy when it migrates is the final check |

### 17.3 Questions for the owner

None of these is decided. The first four shape the design and are written out; the others are in the table of 17.3.5. Each has options and a recommendation, on which the body was written as a working assumption, and says what depends on it.

#### 17.3.1 Q-PP1 — Where does the policy live? *Decided: (a)*

**What is known.** Property's document makes the policy a consumer in a module of its own above the engine **[D]** (Prop. 23.5, Q-P52), and the owner's answer to the mapper's Q-J3 leaves the place to this document. The pilot lives in this repository (`pilots/`). The repository already ships consumers of the engine as modules of their own: the path artifact (Q-P56) and the JavaFX bridge (Q-P63). It is prepared for the release of 1.0, and its API check covers the core, the path artifact and the engine.

**The options.**

| | Option | For | Against |
|---|---|---|---|
| (a) | **A module of this repository**: `policy/` and `policy-tests/`, artifact `scala-ee-property-policy`, the test kit beside it | One build, one CI, one version. The DSL expands the capture macros of `path/` and is compiled with them, so a change of the protocol and its user are verified together. The pilot becomes the module's first test | The repository's subject widens from observable state to access. Its 1.0 must not wait for the module: the module is built and tested but not published until its own freeze (PP5), as the Scala Native rows are |
| (b) | **A repository of its own**, `scala-ee-property-policy` | A subject of its own, a release rhythm of its own | One more repository, build and CI. It consumes Property from the local Ivy repository, so every change of the capture protocol needs a local publication with the owner's consent before the policy can be compiled against it |
| (c) | **In the mapper's repository** | The first consumer is next door | Excluded by Q-P52: a form layer or an endpoint would depend on the mapper's project to ask the policy |

**Recommendation.** (a). The names follow it: artifact `scala-ee-property-policy`, package `com.anjunar.scalaee.property.policy`.

**Decision** (the owner, 2026-12-06, E-PP2) **[D]**: (a), as recommended. ADR-PP10 is accepted. The module is not published with Property's 1.0; when it is published is Q-PP6.

**What depends on it.** The build and the first step of PP1. Where the test kit and the benchmarks live. Which `CLAUDE.md` carries the policy's rules. Q-PP6, the publication.

#### 17.3.2 Q-PP2 — What applies to a property that no rule mentions? *Decided: (a)*

**What is known.** The old mapper is a whitelist: a member its schema does not register is neither written nor read; a registered member without a rule class is readable and not writable **(src)** (F20 of the review). The pilot is closed: no rule, no access **[V]** (E-P64). The new mapper binds public state without an annotation (JM 6.2, Q-J14), so the default decides what a new member of an entity does on the server, and the mapper's document calls it "the first thing the policy's design has to settle" (JM 11.2). The application's most frequent rule by far says "everybody reads, administrators write": 459 of 717 uses **[V]** (E-PP1).

**The options.**

| | Option | A member added to `User` tomorrow | Size of the migrated rules |
|---|---|---|---|
| (a) | **Closed, complete, with a narrow default.** Nothing without a grant; a type may state `default(read, write)` for the properties it declares itself; the build fails while a property is undecided (5.4, 5.7) | Fails the start until somebody writes `readable`, `writable` or `hidden`; if `User` states a default for both accesses, it is covered by it (since draft 0.4 a default for one access does not decide it, F5) | One default line for a content type, and what differs |
| (b) | **Closed, without the completeness check**, as the pilot | Silently absent from every document; nobody is told | As (a) |
| (c) | **Closed and complete, without defaults** | Fails the start, always | A grant per member: some 700 lines for the application |
| (d) | **Open**: readable unless a rule says otherwise. Draft 0.3 called this "as today"; it is not: today a member the schema does not register is not written (F20) | Published to everybody | The smallest |

**Recommendation.** (a). It is the only option under which neither exposure nor silence happens by omission, at a cost that the default keeps small. The price is R-PP4, limited by the rule that a default covers only its own type's members. An owner who weighs R-PP4 higher than the lines takes (c).

**Decision** (the owner, 2026-12-06, E-PP2) **[D]**: (a), as recommended. ADR-PP04 is accepted. The summary he answered named the closed default and the failed start; the narrow `default` of a type was part of the recommendation it stood for and is recorded with it (E-PP2). The client is not affected: it runs without a policy (RQ12).

**After the review** (draft 0.4). Two findings concern how the decision works out, and both are settled in its sense, so that the owner's words hold as he read them ("Fehlt die Regel für ein Property, scheitert schon der Start"): a `default` that states one access only no longer decides a property by itself (F5; 5.7), and migration goes type by type with a generic helper instead of a section for `AbstractEntity` (F6; R-PP7, 11.6). Option (d) was described as today's behaviour, which it is not (F20); (a) is the option closest to today, so the decision stands.

**What the question does not cover.** The client. There the mapper runs without a policy and allows everything **[R]** (RQ12, 2.6); "closed" is the default of a policy, and the options above differ only where a policy is asked, which is the backend. The two do not meet in one mapper: a mapper has one access control, `permitAll` or the bridge.

**What depends on it.** 5.3, 5.4, 5.7, ADR-PP04. The mapper's 11.2 and its R-J6. The size of the application's rule files and R-PP7.

#### 17.3.3 Q-PP3 — Managed visibility: is today's model kept, and who stores the settings? *Decided: (a) with (i)*

**What is known.** The requirement is the application's feature **[R]** (2.3): per owner and setting, "visible for all" or a set of users; nine settings on `User`, `UserInfo` and `Address`; `nickName` and `image` visible until the owner decides otherwise. One function decides both the default and whether "all" includes anonymous visitors **(src)**. The rows are stored under the names of the members.

**The options, in three parts.**

*The model.*

| | Option | Consequence |
|---|---|---|
| (a) | **As today**: a sharing is "everyone" or chosen principals; a setting has one flag, `public`, which is the default and also the reach of "everyone" (8.1, 8.2) | Existing rows and the browser's control keep their meaning. The double meaning stays: a setting that is private until decided can never be shown to anonymous visitors |
| (b) | **Two parameters**: what applies until the owner decides, and whether "everyone" includes anonymous visitors | Today's nine settings are two of the four combinations; the other two become possible ("private until decided, but may be made fully public") |
| (c) | **More audiences**: groups, friends, roles | Not asked for. A rule on a fact of the application's own (`asks`) covers it without a change to the policy |

*The store.*

| | Option | Consequence |
|---|---|---|
| (i) | **The policy defines the SPI; stores are adapters**: the ORM's later, the application's own on today's `ManagedProperty` until then (8.3, 11.3) | The policy stays free of a database. The first store is application code |
| (ii) | **The policy ships a store** | It would depend on a database layer that is not decided (R-PP2) |

*Two behaviours that differ from today*, both proposed: a setting is not created when it is first read (8.3, rule 2); and the name of a setting is declared, not taken from the member (8.1). Administrators get no exception, as today (8.2).

**Recommendation.** (a) with (i), and both behaviours as proposed. (b) is a small change to make later, since it adds a parameter with today's meaning as its default; (c) needs nothing from the policy.

**Decision** (the owner, 2026-12-06, E-PP2) **[D]**: (a) with (i), as recommended. ADR-PP07 is accepted. The two behaviours that differ from today, no setting created on first read and declared names, were part of the recommendation and are recorded with it; the summary he answered did not name them (E-PP2).

**What depends on it.** 8, ADR-PP07; the meaning of `Shared` in 9.2 and every adapter's translation; XR-PP2; the application's store and the endpoint that shows a setting.

#### 17.3.4 Q-PP4 — What may a search do with a property the caller sees on some rows only? *Decided: (a)*

**What is known.** The application's user search matches `nickName`, `firstName` and `lastName` and wraps each in the managed predicate, also for ranking **(src)**. Sorting by a name from the request is allowed only for properties that are public for everybody (`QuerySurface.isSortable`) **(src)**. Both are written by hand.

**The options.**

| | Option | Consequence |
|---|---|---|
| (a) | **Filter with the condition; sort only where the condition is "always"** (9.3): a predicate on a property is combined with its condition by the adapter's operator; a value used for ranking is masked; a sort key from a request is refused unless its condition for this caller is `Always` | Today's behaviour, generated instead of written. An administrator may sort by what administrators see |
| (b) | **Strict**: filter and sort only by properties whose condition is `Always` | No subquery in a search. The search by `nickName` is lost for everybody but administrators, since an owner can hide it |
| (c) | **As (a), and sorting by a masked value**: rows whose value the caller may not see sort as if they had none | More is allowed and nothing leaks; where such rows land differs between databases, and a page boundary inside them is arbitrary |

A second choice lies inside (a): the condition is added by an **operator the query's author writes** (`visible(u.nickName) && …`), or by the query layer **for every predicate automatically**, as the ORM's draft adds the tenant (ORM 8.1). The first is explicit and can be forgotten in a hand-written statement; the second needs the ORM to know the session, which is the ORM's design to decide.

**Recommendation.** (a), with the explicit operator first; (c) can be added without changing (a); the automatic form is put to the ORM's architecture with XR-PP2.

**Decision** (the owner, 2026-12-06, E-PP2) **[D]**: (a), as recommended, with the explicit operator first. Whether a query layer adds conditions automatically stays the ORM's question (XR-PP2).

**What depends on it.** 9.3, ADR-PP08; the adapters; the successor of `QuerySurface`.

#### 17.3.5 Further questions

| Id | Question | Recommendation | Depends on it |
|---|---|---|---|
| Q-PP5 | What happens when a decision needs a fact that was not loaded: fail, refuse, or load on the spot (7.3)? | **[D]** As built (the owner, 2026-12-08, E-PP11). `Fail` as the default on every platform; `Deny` and `Load` as settings of a session. `Load` exists for the JVM and for today's behaviour | 7.3, 14.2; R-PP3, R-PP6 |
| Q-PP6 | The owner's rule is that nothing is published before every member of the family is at 1.0 **[R]** (JM Q-J10). Does the family's first publication wait for the policy? | **[D]** The policy may follow the family's first joint release (the owner, 2026-12-08, E-PP11). The rule is the owner's. What this document can say: the module is additive, so Property 1.0 does not change when it arrives; the mapper's bridge and the backend's move need it. The recommendation follows the mapper's for itself (JM Q-J10): publish the members that are at 1.0, add the policy when it has passed PP5 | 18; Property's release; J5b |
| Q-PP7 | Rules that depend on the route to an object (Prop. 23.5): supported in 1.0? | **[D]** As built (the owner, 2026-12-08, E-PP11). No **[U]**. The key is class and property; the application has no such rule (3.3, 5.4) | 5.4, ADR-PP03 |
| Q-PP8 | How does the owner's way to a setting reach the client: as links the application's glue writes from `describe`, in the mapper's access field, or as links the policy makes? | **[D]** As built (the owner, 2026-12-08, E-PP11). The glue's links first (10). Whether the mapper's access field carries settings is decided with its client phase J6 (XR-PP1). Never the policy's | 10, ADR-PP09; JM 13.3 |
| Q-PP9 | A CDI module of the policy's own, `scala-ee-property-policy-cdi`, as Validation and the mapper have? | **[D]** As built (the owner, 2026-12-08, E-PP11). Not in the first build: three producer methods are enough (11.4). Decided again when J5b shows what an application writes. **Built for 1.1** with the Anjunar stack plan's A-P3 (approved by the owner on 2026-12-08): `scala-ee-property-policy-cdi`, the caller and the session as beans (11.4, E-PP12) | 4.1, 11.4 |
| Q-PP10 | A Scala Native row? | **[D]** As built (the owner, 2026-12-08, E-PP11). No. Property's Native rows are built and compared but not published (Prop. Q-P14, Q-P57), and no consumer of the policy runs there | 4.3, 13 |
| Q-PP11 | An independent review of this document before PP1, as both of Property's reviews were (Claude Fable, in a session the owner can open)? | **[D]** Decided by the owner on 2026-12-06 ("Alle Punkte freigegeben", E-PP2): yes, as recommended. Requested on Fable with effort `xhigh`, after his question of the same day; the reviewer gets the document and the sources, not this document's conclusions | 18.1 |
| Q-PP12 | Names: `scala-ee-property-policy`; `PolicyDsl`, `Policy`, `PolicySession`, `ObjectDecisions`; `Managed`, `Sharing`, `SettingRef`; `Fact`, `FactLoader`; `readable`, `writable`, `hidden`, `default`, `ownedBy`, `managed`, `whileNew`? | **[D]** As built (the owner, 2026-12-08, E-PP11). Accept, or name the ones to change. `Managed` and `Sharing` were chosen so that neither collides with the application's `ManagedProperty` entity nor with `Property` | everything that is published |

### 17.4 Requests to the sibling projects

* **XR-PP1 The JSON mapper**, to its phases J5b and J6 (11.2). The bridge on the SPI as built; the check of bound classes against `policy.coverage` at startup; whether the bridge prepares itself on the JVM; whether the access field of JM 13.3 carries the owner's settings (Q-PP8). From the review, the eight points listed at the end of 11.2: a property that may be written and not read (F1), a turn after each resolver round (F2), the bounds of a call (F3), the holder's write grant (F19), resolvers and inherited owners (F10), references (F12), one resolver (F13). The first is needed before J5b. And a revision of JM 11.2, 11.3 and 13.3 against this document, which is step 2 of the owner's answer to Q-J3. The owner's sentence of 2026-12-06 on the client ("dort brauchen wir aber keine policy") decided the mapper's Q-J4, recorded in its draft 0.9. The mapper revises its section 11 now that the review is worked in (18.1).
* **XR-PP2 The ORM**, to its architecture (11.3). A store for sharings and its loaders in both forms; the operator that turns a condition into a predicate and a masked expression; owner paths through `Ref` without a load or a join, and a `ReferenceSupport` for `Ref` (5.8; F12); a resolver adapter that answers `Existing` for a type that inherits its owner only where the object is held, recommended (F10); removal of a deleted principal; optionally sharings loaded with a graph; the conformance kit passed against PostgreSQL. And the question of Q-PP4's second choice: whether its queries add conditions automatically. **Done** in PP4 (ORM `docs/pp4/report.md`, its commit `a370bb2`): everything but the optional loading with a graph and the resolver adapter of F10, which belongs with the bridge and the application's resolver; its queries add no conditions by themselves.
* **XR-PP3 CDI.** None (11.4).
* **XR-PP4 Property.** None for its API (11.1). If Q-PP1 is answered with (a): the module in its build, and a line in its documents. At its next revision, two notes in section 23: the example of 23.4 shows a policy per root where rules are per type, and rules by route are not taken up.
* **XR-PP5 The servlet layer and a REST layer.** None. What the glue does per request is listed in 11.5.
* **XR-PP6 The application**, when it moves. A caller value that authentication fills without loading the user entity (5.1); its settings declared with today's stored names (8.1); and, if the backend moves before the ORM (JM Q-J5), a store and a condition adapter on JPA (11.3). A section for `AbstractEntity` only after the last feature, a generic helper until then (11.6; F6). A resolver of its own answers `Existing` for a type that inherits its owner only where the object is held, recommended (F10). Whether the inherited members of `UserInfo` become public is its own decision; 12.2 keeps today's (F7).
* **Reflection.** None known.

---

## 18. Roadmap and acceptance criteria

All of this section is **[P]**.

### 18.1 Before anything is built

1. The owner's answers to Q-PP1 to Q-PP4: given on 2026-12-06, each as recommended (E-PP2), so the body stands as written.
2. The independent review (Q-PP11, decided): done on 2026-12-06, on draft 0.3, with 21 findings (E-PP3). Draft 0.4 works all of them in. None asks to decide Q-PP1 to Q-PP4 again; the two that touch the effect of a `default` under Q-PP2 (F5, F6) are settled in the sense of the decision, which asked that a missing rule fail the start (17.3.2). What the review could not settle by reading is A-PP1, A-PP3, A-PP10, the process layer and the budgets; PP1 begins with them.
3. The mapper's document revises its section 11 against this one, in the mapper's session, now that the review is worked in (XR-PP1; planned there so).

There is no proof of concept of its own. The pilot **[V]** (E-P64) and the bridge of the mapper's J0 **[V]** (E-J3) have shown the model of 5 as far as they reach. What they have not shown are the assumptions of 17.2, and PP1 begins with the three that could send the design back.

### 18.2 Phases

| Phase | Content | Needs | Acceptance |
|---|---|---|---|
| PP1 | The module and its build. The vocabulary object; rules of the kinds everyone, nobody, caller, owner, `whileNew` and `test`, and their combinations; grants, `hidden`, `default`, `ownedBy`; `Policy.build` with every failure of 5.7; the lookup of 5.4; sessions and decisions; `policy.describe`, `explain`, `coverage` | Q-PP1, Q-PP2; Property and Reflection as they are | First A-PP1, A-PP5 and A-PP6 as tests; a failure returns to this document before anything else is built. Then: the pilot's four scenarios (E-P64) on the module; every failure of 5.7 as a negative test with its message, the compile errors by running the compiler; the application's rule classes as grants on a test model, each with a caller it admits and one it refuses (RQ11; the managed one in PP2); conformance logs identical on HotSpot, in a native image and on Node.js after `fastLinkJS` and `fullLinkJS`, on Scala 3.9.0 and 3.10.1; the scan of the class files; B-PP1, B-PP2, B-PP6. **Done** on 2026-12-06 (`docs/policy/pp1/report.md`, E-PP4, E-PP5), all of it except the row of 5.7 that needs `managed`, which PP2 adds |
| PP2 | Facts and loaders in both forms; `prepare` and `prepareAsync` with `Mode.Input`; `OnMissing`; `managed`, settings, sharings and a store in memory; `session.describe(target, state, owner)` | PP1; Q-PP3, Q-PP5 | The table of 8.2 row by row, beside the cases of `ManagedRule.isVisible` written down from its source; B-PP3 as a test; on random graphs, bounds and documents, a walk after `prepare` within the same bounds never meets a fact that is not loaded, also for an object reached under two owners and for a merge (`Mode.Input`); a program on Node.js whose loader answers through a `Future`; a description names a setting for its owner and for nobody else; B-PP4. **Done** on 2026-12-06 (`docs/policy/pp2/report.md`, E-PP6, E-PP7), B-PP4 against the suite's stand-in for the mapper's `write`, which J5b replaces |
| PP3 | Conditions: the algebra, `condition(path)`, the simplifications, `strict`, the reference interpreter; the test kit | PP2; Q-PP4 | The property of 9.5 on generated graphs, callers and sharings; a deliberately wrong simplification fails it (A-PP8); every row of the table of 9.2; the two limits of 9.1 give an opaque condition; `strict` admits no row the decision refuses, also below one and two `Not`s; the kit passes against the interpreter; B-PP7. **Done** on 2026-12-06 (`docs/policy/pp3/report.md`, E-PP8, E-PP9); the code committed locally as `6307966`, `Policy.resolver` for the mapper's bridge as `3df3bb1` |
| PP4 | The consumers, each in its own repository: the mapper's bridge (J5b); one adapter for the store and for conditions, the ORM's or the application's on JPA | PP3; the mapper; the ORM, or the application (JM Q-J5) | The mapper's own for J5b (JM 21.2), with A-PP2 and A-PP3; the adapter passes the kit against PostgreSQL (A-PP7); A-PP9; B-PP5. **Done** on 2026-12-08 (`docs/policy/pp4/report.md`, E-PP10): J5b (the mapper's `f1b425a`), the ORM's adapter (the ORM's `a370bb2`); A-PP3 failed and was fixed in PP5; B-PP5 declared information |
| PP5 | The freeze: `apiCheck` for the module, a chapter of the guide, the budgets set | PP4. No freeze before the bridge and one adapter have run against the policy (R-PP10) | Every assumption verified or the design revised; every budget of 15.2 set or declared information; what the owner accepted marked **[D]**. **Done** on 2026-12-08 (`docs/policy/pp5/report.md`, E-PP11; the guide's chapter `docs/policy/guide.md`) |

PP1 to PP3 need neither the mapper's bridge nor the ORM. A backend can use the policy with the mapper after J5b; a search can use it after one adapter.

### 18.3 Acceptance of the whole

On the application's user feature, expressed as in 12.2:

1. For the cases of 8.2 and for the rule classes of 11.6, on the application's model, the policy gives the same answer as today's rule class, which is run beside it.
2. A page of fifty users with `info` and `address` is written through the bridge with one call of the store, on the JVM and on Node.js.
3. A search by `nickName` returns exactly the users whose `nickName` the caller may read, for an anonymous caller, a member, a selected user, the owner and an administrator.
4. The owner's descriptions of his user, his info and his address name his nine settings; another caller's descriptions of the same objects name none (F18).
5. A member added to `User` without a grant fails the start, with a message that says what to write.
6. `policy.describe` of the feature is one golden file of a few dozen lines, where today there are three schema classes and the rule classes behind them.

### 18.4 Tests and conformance

* **Conformance programs** are `main` programs whose logs, ASCII only, are compared with golden files on HotSpot, in a native image and on Node.js after both links, as in the siblings (4.3).
* **Properties over generated cases**: decision and reference interpreter agree for every exact condition (9.5); `strict` never admits more than the decision; after `prepare` no walk within the same bounds misses a fact; `describe` agrees with `mayRead` and `mayWrite` property by property; `policy.describe` is the same text on every platform.
* **Negative tests**: every row of the table in 5.7; the compile errors of the DSL, tested by running the compiler, since the capture protocol's rejections are not seen by `typeCheckErrors` (Property's `CaptureCompileSuite`).
* **Security tests**: a class without rules and a property without a grant are refused; an anonymous caller reads only what is public, and is not the owner of an object without an owner (F21); a document cannot change the owner it is judged by, and cannot attach another user's address or info to its own user to become its owner (in J5b, through the mapper; F10); a `test` on an object that does not exist yet is "no" without being called (F17); a write grant without a read grant writes, if the mapper takes XR-PP1 point 1 (F1); nothing of 14.1, row 6, appears in a description; a search cannot find by a refused property (in the adapter's kit).
* **A scan of the class files** finds no `java.lang.reflect`, no `jakarta.`, no `javax.`, no type of the mapper, the ORM, CDI, Validation or the servlet layer, and no internal package of a sibling (4.2).
* **`apiCheck`** guards the public API from the freeze on.

### 18.5 Not in the policy's 1.0

Rules by route (Q-PP7). Hiding elements or rows (3.3). Conditions for `test` and `asks` (9.2). Evaluation in a browser (RQ12; JM Q-J4, decided). A CDI module (Q-PP9; built for 1.1, 11.4). A Scala Native row (Q-PP10). Audiences beyond "everybody" and "these users" (Q-PP3). Sorting by a masked value and conditions added to queries automatically (Q-PP4).

---

## Appendix A — Evidence

| Id | Kind | What | Where |
|---|---|---|---|
| E-PP1 | code | A text count of 2026-12-06 in `anjunar-stack` (`38b80ce8`): how often each visibility rule class and the old mapper's two defaults is named in main sources, and what each rule reads, from its source. Draft 0.1 counted 21 classes from a list (710 uses); the recount after the review searched for every subclass of `VisibilityRule` and found 24 classes and 717 uses, `AdministratorRule` 459 (F4). The eleven uses of `ManagedRule`. Counts are approximate: a pattern can match a comment | `docs/policy/evidence/E-PP1-rule-usage.txt` |
| E-PP2 | decision | The owner's requirement of a mode in which everything is allowed, for the client, and his decisions on Q-PP1 to Q-PP4 and Q-PP11, each with what was put to him, his words, and what was not decided with it; a note that the summary of Q-PP2 described today's system as open where it is a whitelist (F20) | `docs/policy/evidence/E-PP2-owner-decisions.md` |
| E-PP3 | review | The independent review of draft 0.3 (Q-PP11), on 2026-12-06: 21 findings with evidence and proposals, what it checked and found correct, what reading could not settle. Draft 0.4 re-read the sources of F1, F2, F4, F7, F9, F10, F16, F19 and F20 before working them in, and found them as the review states | `docs/policy/review.md` |
| E-PP4 | test | The verification of PP1 on Scala 3.9.0 and 3.10.1: `policyCheck` (13 scenarios, identical on HotSpot, in a native image and on Node.js after both links), `policyForbiddenApiCheck` (0 violations), the MUnit suites on the JVM and on Node.js with every case named. The golden files are `policy-tests/golden/` | `docs/policy/evidence/E-PP4-pp1-verification.txt` |
| E-PP5 | measurement | B-PP1 and B-PP2 with the thread's allocation counter, also with `-Xint`; B-PP6 on a generated policy of 141 types, cold and warm; the commands | `docs/policy/evidence/E-PP5-pp1-budgets.txt` |
| E-PP6 | test | The verification of PP2 on Scala 3.9.0 and 3.10.1: `policyCheck` (19 scenarios, identical on HotSpot, in a native image and on Node.js after both links), `policyForbiddenApiCheck` (0 violations), the MUnit suites on the JVM and on Node.js with every case named, and the four faults put into `prepare` that the property of 7.2 caught | `docs/policy/evidence/E-PP6-pp2-verification.txt` |
| E-PP7 | measurement | B-PP1 for `managed` and an `asks` with the thread's allocation counter, also with `-Xint`; B-PP4 against the suite's stand-in for the mapper's `write`, five runs | `docs/policy/evidence/E-PP7-pp2-budgets.txt` |
| E-PP8 | test | The verification of PP3 on Scala 3.9.0 and 3.10.1: `policyCheck` (24 scenarios, identical on HotSpot, in a native image and on Node.js after both links), `policyForbiddenApiCheck` for the policy and its test kit (0 violations), the MUnit suites on the JVM and on Node.js with every case named | `docs/policy/evidence/E-PP8-pp3-verification.txt` |
| E-PP9 | measurement, test | B-PP7 with the thread's allocation counter; the twelve faults of A-PP8, each with the tests it failed, and how to put them in | `docs/policy/evidence/E-PP9-pp3-budgets-and-faults.txt` |
| E-PP10 | test | PP4 on the consumers: the ORM's `PolicySuite` (the kit against PostgreSQL 19.0, the store, A-PP9) and `PolicyCdiSuite` (A-PP3, before and after the fix), the ORM's full run; the policy's checks after the fix (`policyForbiddenApiCheck`, suites, `policyCheck`); pointers to J5b's evidence | `docs/policy/evidence/E-PP10-pp4-consumers.txt` |
| E-PP11 | decision, test | The owner's answer of 2026-12-08 to the points of the policy (ORM 14.2 points 4 to 6, its E-O22); `apiCheck` with the policy and its kit | `docs/policy/evidence/E-PP11-pp5-freeze.txt` |
| E-PP12 | test | 1.1, the Anjunar stack plan's A-P3: the CDI module's suite on CDI's test kit (JVM and Node.js, Scala 3.9.0 and 3.10.1), `policyForbiddenApiCheck` with the module | `docs/policy/evidence/E-PP12-cdi-module.txt` |
| E-PP13 | test | 1.1, the Anjunar stack's F-C4-15: `prepare` through a Scala collection, an array, a map and an `Option` of a collection in plain members; the new test red before the fix and green after it; the policy's suites and checks as CI runs them | `docs/policy/evidence/E-PP13-collections-in-members.txt` |

No draft up to 0.4 ran an experiment, and neither did the review; PP1's evidence is E-PP4 and E-PP5, its report `docs/policy/pp1/report.md`; PP2's is E-PP6 and E-PP7, its report `docs/policy/pp2/report.md`; PP3's is E-PP8 and E-PP9, its report `docs/policy/pp3/report.md`. PP4's is E-PP10, its report `docs/policy/pp4/report.md`; PP5's is E-PP11, its report `docs/policy/pp5/report.md`. The siblings' evidence it relies on, by id: E-P59 (the application's schema classes and their member declarations), E-P64 (the policy pilot and the final verification of Property's phase 6); E-J2 (the mapper's usage counts in the application), E-J3 (the mapper's proof of concept, with the pilot's policy behind the SPI), E-J8 (request-scoped access control and resolver behind CDI's proxies on three platforms).

## Appendix B — Sources

Read on 2026-12-06, all in the owner's working directory; none was changed.

| Source | Revision | Read |
|---|---|---|
| `scala-ee-property/docs/ARCHITECTURE.md` | draft 0.19 | 3.2, 12.4, 19.4 (Q-P52), 23.1 to 23.10 |
| `scala-ee-property`: `docs/phase6/report.md`; the pilots `policy/Policy.scala`, `policy/PolicyPilot.scala`, `jpql/Jpql.scala`, `jpql/JpqlPilot.scala`, `model/accounts/Accounts.scala`; `docs/evidence/E-P59…`, `E-P64…` | `9681131` | the report's findings on the policy pilot; the pilots whole |
| `scala-ee-json-mapper/docs/ARCHITECTURE.md` | draft 0.8; draft 0.9 | 1, 7, 11, 13.3, 16, 18, 20, 21; in draft 0.9 its Q-J4 and XR-J5 |
| `scala-ee-json-mapper`: `mapper/…/spi/AccessControl.scala`; `j0/…/policy/PolicyAccess.scala`; `docs/evidence/E-J2-usage-counts.txt` | working tree | whole |
| `scala-ee-json-mapper`: `Reader.scala`, `Writer.scala`, `JsonMapper.scala` | working tree | for draft 0.4, at the places the review cites (F1, F2, F3, F10, F13, F19) |
| `scala-ee-property/docs/policy/review.md` | working tree | whole (E-PP3) |
| `scala-ee-orm/docs/ARCHITECTURE.md` | draft 0.3, undecided | 1 to 4.3, 7, 8, 10 |
| `scala-ee-servlet/docs/ARCHITECTURE.md` | draft 0.2; draft 0.4 | the headings, 7.3, 12.7, the decision of Q-S1, 17.4; in draft 0.4 its status, 7.1 and 12.2 (F21) |
| `anjunar/anjunar-stack`, backend | `38b80ce8` | `features/user/domain`: `ManagedProperty`, `ManagedRule`, `ManagedVisibility`, `ManagedVisibilityContext`, `ManagedPropertyLinks`, `ManagedPropertyProcess`, `ManagedPropertyBootstrapService`, `SchemaHateoas`, `EntityView`, `UserRules`, `User`, `UserInfo`, `Address`, `UserSearch`, `UserImageAccessPolicy`; every visibility rule class (for draft 0.4 found again by search for subclasses of `VisibilityRule`, F4); the REST resource and the browser's control for a setting; `QuerySurface`, `AbstractEntitySchema`, `CurrentIdentity`; for draft 0.4, at the places the review cites, `OwnedReferenceAccess`, `EntityChanges`, `EMail`, `MailTemplateStoredRule` and the schemas of `UserInfo` and `Address` |
| `json-mapper` | 1.2.0 | `VisibilityRule`, `DefaultRule`, `DefaultWritableRule`, `OwnerProvider`, `EntityProvider`; for draft 0.4 `BeanSerializer`, `BeanDeserializer` (F1, F19, F20) |

## Appendix C — Change log

| Draft | Date | Change |
|---|---|---|
| 0.1 | 2026-12-06 | First draft, written at the owner's order of work of 2026-12-06 (step (b) of his answer to the mapper's Q-J3), with his requirement of managed visibility. Nothing is decided: twelve questions are open, four of them the owner's decisions on which the design turns (Q-PP1 to Q-PP4). No experiment was run; one text count (E-PP1). |
| 0.2 | 2026-12-06 | The owner's requirement after draft 0.1: a mode in which everything is allowed, so that the client can use the mapper without a policy. It is recorded as RQ12 and found met by the mapper as built (`AccessControl.permitAll`, `JsonMapper.permitAll`); the policy gets no such mode. Status, "Responds to", 1. 2.6: the request challenged, with the three reasons. 3.1: RQ10 confirmed by the owner, RQ12. 3.3: no policy or session that permits everything. 11.2, point 4: the client's and the backend's mapper side by side; grants are never in the model, so shared models link no policy. 13: the browser's row. 14.2: a mapper without a policy guards nothing. ADR-PP04: the switch rejected. 17.1: R-PP13. 17.3.2: what Q-PP2 does not cover. 17.4: the sentence answers the mapper's Q-J4. No question was added and none decided. |
| 0.3 | 2026-12-06 | The owner's decisions ("Alle Punkte freigegeben", E-PP2): Q-PP1 (a), Q-PP2 (a), Q-PP3 (a) with (i), Q-PP4 (a), Q-PP11 yes, each as recommended. Status, the project row, the markers, 1, 17.3.1 to 17.3.4 with their decisions and what the summary he answered did not name, 17.3.5 (Q-PP11), 16 (ADR-PP04, ADR-PP07, ADR-PP10 accepted), 18.1, Appendix A (E-PP2). Q-PP5 to Q-PP10 and Q-PP12 stay open. The mapper's Q-J4, decided by the same sentence as RQ12 and recorded in its draft 0.9: 2.4, 2.6, 17.4, 18.1, 18.5, Appendix B. |
| 0.4 | 2026-12-06 | The independent review of draft 0.3 (E-PP3, `docs/policy/review.md`), all 21 findings worked in; the sources of nine of them re-read first. **High:** F10, an existing object inherits its holder's owner only along containment as it is before the call (5.5, 6.2, 14.1 row 5, 14.2, 15.1, 11.6, 18.4; XR-PP1, XR-PP2, XR-PP6 recommend the same of resolvers); F1, the mapper as built cannot write a property that may not be read: a change of its refinement 2 is asked, with the policy's fallback (11.2 point 1, 11.6, R-PP14, XR-PP1); F2, a merge needs the facts of read and write rules (`Mode.Input`), and objects the resolver finds are prepared per round or before the call (7.2, 7.4, 11.2, R-PP3, ADR-PP06). **Medium:** F3, visits keyed by object, owner and state, bounds computed by the bridge from view, narrowings and `@JsonAlways` (5.5, 7.2, 11.2); F4, 24 rule classes and 717 uses, three with a `test` (1, 2.2, RQ11, 11.6, E-PP1 recount); F5, a `default` decides a property only where it states both accesses (5.7, 12.2, R-PP4, ADR-PP04, 17.3.2); F6, no section for the base class during migration (5.7, 11.6, R-PP7); F11, an `ownedBy` in a subtype of a type with one fails the build (5.7, 9.1, A-PP10); F12, reference wrappers through a `ReferenceSupport` (new 5.8, 7.2, 9.1, XR-PP1, XR-PP2). **Low:** F7 (2.3, 12.2: `UserInfo` keeps today's visibility of `id` and its inherited members; `links` and `tenant` in the example), F8 (6.2, 12.2), F9 (11.6), F13 (11.2, 11.4), F14 (6.2, 15.1, B-PP2), F15 (9.2, 9.5), F16 (5.5; the third limit of 9.1 removed), F17 (5.2), F18 (6.3, 10, 12.1, 18.3), F19 (5.3, 11.6, XR-PP1), F20 (1, 2.2, 17.3.2 option (d), ADR-PP04, E-PP2), F21 (the policy's enum `Access` renamed `Mode`; `TypeRules[C, K]`; catch-all overloads for `ownedBy`; the SQL of 9.4; two-valued nodes; the anonymous caller; `Deny` on input; the servlet citations of 7.4; described base classes and generic roots in 5.4). No decision of the owner is reopened: F5 and F6 are settled in the sense of Q-PP2 (17.3.2). |
| 0.5 | 2026-12-06 | Phase PP1 built and verified after the owner's approval of draft 0.4 ("Ist okay so...", E-PP2): `docs/policy/pp1/report.md`, E-PP4, E-PP5. Status. A-PP1, A-PP4 (for PP1's rules), A-PP5 and A-PP6 verified on HotSpot, in a native image and on Node.js, on 3.9.0 and 3.10.1; A-PP10 by reading (17.2; R-PP12). **Finding:** draft 0.4's "without a `ReferenceSupport`, a step through a wrapper fails the build" had no mechanism, since the step `get` resolves as a member; an owner path now reads stored values only, and a `def`, `lazy val` or Java bean getter fails it unless it is a declared dereference (5.5, 5.7, 5.8). The 5.7 table: the unresolvable path as it arises, two applications of one generic class, a section of another vocabulary (F21), "two settings" marked PP2; the messages for undecided properties (5.7). 12: what PP1 settled, `Rule[-C]` contravariant, the signatures of `PolicySession`, `ObjectDecisions`, `PolicyException` and `Uncovered`. 15.1: tables keyed by Reflection's member, so F13's case cannot occur. 15.2: B-PP1, B-PP2 and B-PP6 measured. 18.2: PP1 done. Appendix A: E-PP4, E-PP5. No decision of the owner is reopened. |
| 0.6 | 2026-12-06 | Phase PP2 built and verified after the owner's word to go on and to commit ("ja mach das mal weiter und committe mal alles"): `docs/policy/pp2/report.md`, E-PP6, E-PP7. PP1 and the documents were committed locally first, PP2 after it; nothing is pushed. Status. **Finding:** a rule on a fact cannot be prepared for an object the call creates, whose owner may come from the document; `managed` and `asks` are now no on every object with `State.New`, constructed or not, without reading the fact; a `test` keeps F17 (5.2, 8.2 row 0, 12.1 on `Asked.target`). 5.7: two facts with one name and a `managed` of another vocabulary fail the build. 7.1: a loader for a fact no rule reads is never called. 7.2: what `prepare` walks (pages; classes without rules are not walked). 8.2: the table **[V]** against `ManagedRule.isVisible` in 1,344 cases. 12: what PP2 settled, `loadAsync` new (`using`, `onMissing`, `prepare`, `prepareAsync`, `load`, `loadAsync`, `forget`, `describe`, `misses`, `Bounds`, `Asked`, `PropertyAccess`, `FactNotLoaded`). 15.1: `managed` allocates nothing **[V]**. 15.2: B-PP1 for `managed`, B-PP3 and B-PP4 measured; budgets proposed for the owner to set. 17.1: R-PP3's property verified in PP2, the resolver remaining J5b's. 17.2: A-PP4 **[V]** for sharings. 18.2: PP2 done. Appendix A: E-PP6, E-PP7. No decision of the owner is reopened. |
| 0.7 | 2026-12-06 | Phase PP3 built and verified after the owner's word to start it ("dann mal los"): `docs/policy/pp3/report.md`, E-PP8, E-PP9. Its code was committed locally as `6307966` on his word of the same evening ("oh ja mache das mal"), for the mapper's local publication, and `Policy.resolver`, which the mapper's bridge asked for, as `3df3bb1`; the documents after it; nothing is pushed. Status. 5.8: an unloaded reference gives no owner in memory, for the decision and the interpreter; an adapter that compares the foreign key finds one; the kit cannot see it; an owner path through the wrapper's own id avoids it **[V]**. 9.1: as built, the limits make only the leaves opaque that need the owner, another rule in a subtype is found when the policy is built, a class without rules gives `Never`, `Mode.Input` is refused, how paths render. 9.5: the interpreter is `policy.holds(condition, root, sharings)`, not `condition.holds`; the property, A-PP8 and the kit as built. 11.2 point 7: the policy gives its resolver. 12: what PP3 settled (`Condition` and its members, `Policy.holds`, `Policy.resolver`, `condition`; the kit's API). 15.2: B-PP7 measured. 17.1: R-PP1 as built, two open points. 17.2: A-PP8 **[V]**. 18.2: PP3 done. Appendix A: E-PP8, E-PP9. No decision of the owner is reopened. |
| 0.8 | 2026-12-08 | Phases PP4 and PP5 (`docs/policy/pp4/report.md`, `docs/policy/pp5/report.md`, E-PP10, E-PP11): status; 11.4 revised, the two traits described (A-PP3 failed as built, then verified); A-PP2, A-PP7 and A-PP9 verified; 15.2 the budgets set; Q-PP5 to Q-PP10 and Q-PP12 decided; R-PP1 and R-PP10; XR-PP2 done; 18.2 PP4 and PP5 done; E-PP10, E-PP11; the guide's chapter `docs/policy/guide.md` |
| 0.9 | 2026-12-08 | 1.1 on `master`, the Anjunar stack plan's A-P3 (`docs/policy/cdi-module.md`, E-PP12): status; 4 and 11.4, the module `scala-ee-property-policy-cdi` (the request's caller and session as beans); Q-PP9 built for 1.1; 18's list of what 1.0 leaves out marks it; Appendix A E-PP12. The requests XR-PP-C1 and XR-PP-C2 to the mapper and JAX-RS. The policy's API unchanged |
| 0.10 | 2026-12-09 | 1.1 on `master`, the Anjunar stack's F-C4-15 (E-PP13): status; 7.2 step 3, a plain member that holds a Scala collection, an array of objects or a map is walked as a holder is, its elements at the same node of the bounds; the roots bullet, a map's values. Found by the stack's move, where `Application.modules: Vector[ApplicationModule]` and DTOs with a `Vector[Item]` left the elements unprepared. The policy's API unchanged |
| 0.11 | 2026-12-12 | The family's security review, PP-1: status; 5.6 and the guide's section 1 say that `whileNew` is yes for a nested object which a document puts in the place of a stored one. No change of behavior |
