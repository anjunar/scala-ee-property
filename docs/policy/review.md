# Independent review of the Property Policy architecture, draft 0.3

| | |
|---|---|
| Date | 2026-12-06 |
| Reviewed | `docs/policy/ARCHITECTURE.md`, draft 0.3 |
| Status | **Complete as a reading of sources.** Nothing was compiled or run; every finding is a reading, cited by file and line or by section. Section 3 lists what a reading could not settle. The architecture document was not changed. |
| Read | The draft whole. Property: `pilots/…/policy/Policy.scala`, `PolicyPilot.scala`, `model/accounts/Accounts.scala`; `path/` and `resolution/` whole; `docs/ARCHITECTURE.md` 12.4, 23.3 to 23.9; E-PP1, E-PP2. Reflection: `Descriptors.scala` (`baseTypes`, `declaringClass`), `Reflection.scala` (`forClass`, `subtypesOf`). The mapper: `spi/AccessControl.scala`, `JsonMapper.scala`, `internal/Reader.scala` (150 to 770), `internal/Writer.scala` whole, `j0/…/PolicyAccess.scala`, its architecture 6.9, 7, 8, 9, 11, 13.3, 16.3, 16.4, 16.7. The ORM draft 0.3: 3, 4.3, 7, 8.1, 10.1, 10.2. The servlet draft, now 0.4: 7, 12.2 to 12.7, 17.4. In `anjunar-stack` at `38b80ce8`: all 24 rule classes, `ManagedProperty`, `ManagedRule`, `ManagedVisibility`, `ManagedVisibilityContext`, `UserSearch`, `UserImageAccessPolicy`, `SchemaHateoas`, `UserRules`, `CurrentIdentity`, `QuerySurface`, `User`, `UserInfo`, `Address`, `EMail`, `AbstractEntity`, `AbstractEntitySchema`, `OwnedReferenceAccess`, `EntityChanges`, `GroupRules`/`CommissionRules`. In `json-mapper` 1.2.0: `BeanSerializer`, `BeanDeserializer` |

## Summary

| | Severity | Finding | Touches a decision |
|---|---|---|---|
| F10 | High | An object without `ownedBy` takes the owner of wherever a document places it; guarantee 5 of 14.1 depends on the resolver | no |
| F1 | High | A write-only property cannot be written through the mapper as built; it can today | no |
| F2 | High | Input evaluates read rules, also on objects the resolver finds; `prepare(access = Write)` does not cover it | no |
| F11 | Medium | A subtype with an `ownedBy` of its own is missing from the limits of 9.1: an exact condition can admit a row the decision refuses | no |
| F12 | Medium | Reference wrappers (`Ref`): `condition` and `prepare` meet them as a class without rules | no |
| F5 | Medium | A `default` with only a write rule makes the completeness check vacuous and grants writes by omission | how Q-PP2 works out |
| F6 | Medium | A section for `AbstractEntity` puts every entity under the completeness check at once | how Q-PP2 works out |
| F3 | Medium | The walk of `prepare` and the mapper's walk differ: visited objects under two owners, `@JsonAlways` | no |
| F4 | Medium | 24 rule classes, not 21; three need a `test` | no |
| F13 | Low | Decisions found by the logical property's identity need one resolver for mapper and policy | no |
| F14 | Low | `ObjectDecisions` shared per class and state lose the owner that is passed down | no |
| F15 | Low | `strict` must go by polarity, not by "below a `Not`" | no |
| F16 | Low | An owner path that yields `null` is not covered by the third limit of 9.1; the fallback is not today's behaviour | no |
| F17 | Low | What a `test` sees on an object that does not exist yet is not defined | no |
| F18 | Low | `describe(target)` has neither owner nor state; seven of nine settings sit on nested objects | no |
| F19 | Low | 5.3 restates JM 11.1; the mapper as built needs the holder's write grant to merge below it | no |
| F20 | Low | Today's system is a whitelist, not open: option (d) of Q-PP2 misdescribes today | the options shown for Q-PP2, not the decision |
| F7 | Low | `UserInfo.id` and four inherited members are owner-only or absent today and public in 12.2 | detail of Q-PP3 |
| F8 | Low | The profile image example needs a loaded fact, and the endpoint decides for all owners | no |
| F9 | Low | One property loses its sort key | no |
| F21 | Low | Smaller corrections | no |

No finding asks to reopen Q-PP1 to Q-PP4. F5 and F6 concern the `default` of a type, which the summary the owner answered did not name (E-PP2). F20 says that one of the four options of Q-PP2 was described wrongly; the chosen option (a) is closer to today's behaviour than the document says, so the decision stands.

The focus questions of the brief, answered in one line each:

* **Decision tables against today's behaviour.** 8.2 and the `managed` row of 9.2 are correct (section 2). The tables around them are not complete: F4, F7, F9.
* **Can the condition admit what the decision refuses?** Not through the algebra and its simplifications. Yes through two gaps in the limits of 9.1 (F11, F16) and through the wording of `strict` (F15).
* **Loading before the walk.** Holds for output. Does not hold for input as described (F1, F2), for objects under two owners (F3) and for references (F12).
* **Inheritance, defaults, completeness.** The lookup of 5.4 is consistent. The check of 5.7 is not what 18.3 promises (F5, F6).
* **The rule classes.** All 24 can be expressed (F4), one with a behaviour that changes (F9), two only once F1 is settled.
* **The API.** Buildable on the capture protocol as far as a reading tells (section 2); details in F18 and F21.
* **Security.** F10 is missing from section 14; F17 and points 6 and 7 of F21 as well.

## 1. Findings

### F1 — A write-only property cannot be written through the mapper as built. *High*

* **Where.** 5.3 (`writable(u.password, owner) // write-only: never read`), 6.3, 11.6 (`AdministratorSecretRule`, `OperatorSecretRule`: no read grant, `writable(p, administrator)`), 11.2 point 1 ("No method, parameter or meaning of the SPI has to change").
* **Evidence.** The mapper asks `mayRead` before `mayWrite` for every key of a document, on existing and on new objects, and treats an unreadable property as unknown: `Reader.scala:333` (`if p == null || !acc.mayRead(p.logical) then ignored(rules.unknownProperty, …)`) and `Reader.scala:716`, the same for a new object. This is JM 9.2, refinement 2, built and verified (E-J6). The old mapper asks only `isWriteable` on input (`BeanDeserializer.scala:59` to `66`), so today a secret is written without being readable: `AdministratorSecretRule.isVisible` is `false`, `isWriteable` is the administrator (4 uses with `OperatorSecretRule`, E-PP1).
* **Consequence.** With the bridge as described a site's secret can never be set: leniently the key is ignored, strictly it is `unknown-property`. It is a regression against today. The pilot's "ann sets her password" passed only because it used the pilot's own `write`, not the mapper. The completeness check counts such a property as decided (5.7), so nothing reports it.
* **Proposal.** Decide in XR-PP1, before J5b: (a) the mapper changes refinement 2 so that an unreadable but writable property is written without the comparison with the current value, which reveals nothing about the stored value; or (b) the policy forbids a write grant without a read grant, and secrets get an operation of their own. (a) keeps today's behaviour. Either way 11.2 point 1 is not true as written.

### F2 — Input evaluates read rules, also on objects the resolver finds; `prepare(access = Write)` does not cover it. *High*

* **Where.** 7.2 (`prepare(roots, access = Access.Write)`), 11.2 point 2 ("for input the same with `Access.Write`"; "a write rule that reads a fact … The application has no such rule"), 7.4, R-PP3.
* **Evidence.** A merge asks `mayRead` for every key (`Reader.scala:333`, `:716`) and, for a refused property that holds objects, writes the current value through a `Writer` with the same access (`Reader.scala:365`), which asks `mayRead` below it. Every nested object with an identity goes to the resolver, also one the target holds (`Reader.scala:609` to `614`; JM 9.4, rule 1; ORM 4.3.1, point 1), and an object the resolver answers is merged into with `nested(…)` of the position (`Reader.scala:303`, `:656`). The application has exactly this: `ManagedProperty.users` is a set of `User` (`ManagedProperty.scala:39`); the owner's document lists users, clients send whole documents back (JM 9.2, refinement 1), so the key `nickName` of a resolved `User` is asked with `mayRead`, whose rule is `managed(Profile.nickName)` and needs a sharing of *that* user.
* **Consequence.** Under `OnMissing.Fail`, the default, such a request throws `FactNotLoaded`; under `Deny` the key is silently treated as unknown and the change is dropped. The limitation is not "a write rule that reads a fact" but "any rule that reads a fact, on an object that is not in the target graph", and read rules are the ones the application has. On Node.js the objects are known only between the resolver's rounds, where the mapper as built cannot wait (JM 9.4, rule 8); the ORM draft proposes an asynchronous `prepare` of the mapper that suspends between rounds and says to fail closed until it exists (ORM 10.1.2). 7.4 cites that section for "what needs I/O happens before the synchronous call", which is only its fallback.
* **Proposal.** State that input needs the facts of read and write rules. Give the bridge a defined way for resolved objects: on the JVM it loads per resolver round (a batch per round, not per object); on Node.js the glue prepares the pre-resolved objects, and the mapper's asynchronous `prepare` (A-J10), when it comes, gives the access control a turn between rounds. Put both into XR-PP1, the case into the property over random graphs (18.4) and into R-PP3.

### F3 — The walk of `prepare` and the mapper's walk differ in two more ways. *Medium*

* **Where.** 7.2 step 3 ("Objects already visited are skipped") and its last paragraph ("With `within` set to the view's paths they agree by construction"), 5.5, 7.4 (`within = UserRow.list.paths`), 11.2 point 2.
* **Evidence.** (1) The mapper writes an object reached on two paths at each (JM 8.5; `Writer.scala:106` to `136` keeps only the current path), so `nested` is called once per route, each with that route's owner. That one object hangs under two owners occurs in the application: `UserImageAccessPolicy.scala:28` ("A second profile referencing the same image"); `User.image` is a many-to-one to `Media`. (2) The mapper writes a property marked `@JsonAlways` and everything below it whatever the view selects (JM 6.9; 7.2, rule 6; `Writer.scala:125` to `128`); the application's `links` are of that kind. A view's `paths` do not contain them; 11.2 names the view's narrowings, not these.
* **Consequence.** (1) For an object without an owner of its own that is reached under owners A and B, `prepare` records the questions for A only; the decision under B meets an unloaded fact. (2) With `within = view.paths` the mapper reaches objects that `prepare` does not. Both fail closed, but both contradict "it never leaves out one that is needed for an object it reached" and "agree by construction".
* **Proposal.** Key the visited set by object, effective owner and state; it stays finite. Say in 5.5 that the owner of an object without `ownedBy` depends on the route, which is a rule by route in effect (3.3, Q-PP7). Let the bridge, which knows bindings, compute the bounds of the walk (view, narrowings, `@JsonAlways`), and do not offer `view.paths` as that bound in 7.2 and 7.4.

### F4 — There are 24 rule classes, not 21; three need a `test`, not one. *Medium*

* **Where.** 1, 2.2, RQ11, 11.6 ("The seven kinds of 5.2 express all 21 classes; one of them needs a `test`"), E-PP1.
* **Evidence.** Not in E-PP1's list: `AudioLibraryRule` and `VideoLibraryRule` (extend `AccountAdministratorRule`; writable only if `instance != null && instance.visibility != null`; `AudioLibraryRule.scala:12` to `13`, `VideoLibraryRule.scala:12` to `13`; 2 uses each), `GroupRecordRule` (extends `GroupBuyerRule`, writable by administrators; `GroupRecordRule.scala:13`; 3 uses). The uses are written `reference(_.name, classOf[…])`; the sum is 717, not 710.
* **Consequence.** All three are expressible (`writable(p, administrator && test[Audio]("library")(…))`; `readable(p, administrator || owner)` with `writable(p, administrator)`), so RQ11 holds, but the table of 11.6, the counts and the acceptance of PP1 are incomplete.
* **Proposal.** Add the three rows; rerun E-PP1 with all subclasses of `VisibilityRule`, found by search and not by list.

### F5 — A `default` with only a write rule makes the completeness check vacuous and grants writes by omission. *Medium, touches Q-PP2*

* **Where.** 5.7 ("decided: step 1 or step 2 of 5.4 finds something for reading or for writing"), 12.2 (`default(write = own)` in `rules[User]`, `rules[UserInfo]`, `rules[Address]`), 18.3 criterion 5, 14.1 row 3.
* **Evidence.** From the draft itself: with `default(write = whileNew || owner)` every member `User` declares is decided. A member added tomorrow builds, is not readable, and is writable by its owner and by anybody while the object is new.
* **Consequence.** Criterion 5 ("a member added to `User` without a grant fails the start") is false for the feature "expressed as in 12.2". The hole is on the write side, where it is harder to see than a missing field: a member such as a role or a balance, added later, can be set by whoever registers. R-PP4 names only a default that allows reading.
* **Proposal.** Count a property as decided only by an explicit entry or by a default that states both accesses; or let a default cover only properties that have an explicit grant for the other access. Then 12.2 needs explicit read grants or `hidden` for the rest, which is what the check is for.

### F6 — A section for `AbstractEntity` puts every entity under the completeness check at once. *Medium*

* **Where.** 5.7 ("for every type that has a section, and for every described subtype of it"), 5.3 and 12.2 (`rules[AbstractEntity]`), R-PP7 ("a feature migrates type by type, since a type without rules is outside the policy").
* **Consequence.** With the draft's own first section, all described entities must be fully decided before the policy builds; the mitigation of R-PP7 does not hold.
* **Proposal.** Check subtypes only when they have a section or are named to `build`, and report the others through `coverage`; or drop the base section in favour of the generic helper during migration, and say so.

### F7 — `UserInfo.id` and four inherited members change their visibility in 12.2. *Low*

* **Evidence.** `UserInfo.Schema` extends `EntitySchema`, not `AbstractEntitySchema`, and registers `id`, `firstName`, `lastName`, `birthDate`, all with `ManagedRule` (`UserInfo.scala:51` to `59`). `"id"` is no configurable name and its default is not public (`ManagedProperty.scala:94` to `106`), so `ManagedRule.isVisible` (`ManagedRule.scala:15` to `39`) admits the owner alone. `version`, `created`, `modified` and `links` of a `UserInfo` are not registered, and a property that a schema does not register is not written (`BeanSerializer.scala:49` to `62`). In 12.2 all of them inherit `readable` from `rules[AbstractEntity]`. Besides: `AbstractEntitySchema` declares five members, `links` among them (`AbstractEntitySchema.scala:17`), and `AbstractEntity` has `tenant` (`AbstractEntity.scala:16`); 5.3 and 12.2 list four. `$links` stays an ordinary bound property (JM 13.3), so the example would not pass its own check of 5.7.
* **Proposal.** Either `readable(i.id, owner)` and `hidden` for the other four in `rules[UserInfo]`, or a recorded decision that they become public; 18.3 criterion 1 would otherwise fail on them. Add `links` and `tenant` to the example. 2.3 should say "nine settings, eleven uses, one of them without a setting".

### F8 — The profile image example needs a loaded fact, and the endpoint does more than one decision. *Low*

* **Where.** 6.2, 8.5, 12.2 (`session.on(owner).mayRead(PropertyPath[User](_.image))`).
* **Evidence.** For any caller but the owner the rule is open until the sharing is loaded; under the default `Fail` the line throws. `UserImageAccessPolicy.scala:16` to `34` also requires *all* owners of the media to admit the caller and has a branch for restricted images without an owner.
* **Proposal.** Show `session.load(Access.sharing, keys)` or `prepare(owner, within = …)` in the example, and describe the endpoint as "for all owners".

### F9 — One property loses its sort key. *Low*

* **Evidence.** `MailTemplateStoredRule` carries `PublicVisibility` (`MailTemplateStoredRule.scala:8`), so `QuerySurface.isSortable` admits its property today; as a `test` its condition is `Opaque`, never `Always` (9.3 rule 3).
* **Proposal.** Note it in 11.6; the glue can exempt it, or the rule becomes a condition later.

### F10 — An object without `ownedBy` takes the owner of wherever a document places it. *High*

* **Where.** 5.5 ("the owner of the object it was reached from"), 14.1 row 5 ("The owner cannot be claimed by a document"), 11.6 ("`OwnerProvider` and the members that exist only to reach an owner disappear"), 3.3, 14.2.
* **Evidence.** A nested object with an identity goes to the resolver whether or not the position holds it (`Reader.scala:609` to `614`, `:632` to `669`). An answer `Existing` is merged into with the access `nested(p, v, …, Existing)` of the position *in the document* (`Reader.scala:294` to `304`, `:174` to `176`), and the bridge gives a child whose type has no owner path the owner of that parent (`PolicyAccess.scala:22` to `24`; 5.5). Today the rule reads the owner from the object itself, through its back-reference: `Address.scala:52`, `UserInfo.scala:45`, `EMail.scala:53` (`owner() = user.owner()`), so `ManagedRule.isWriteable` (`ManagedRule.scala:41` to `44`) refuses everybody but that user, wherever a document put the object. Today's reference check, whose successor JM 9.4 names as the application's resolver, admits administrators to every `OwnerProvider` and everybody to every class that is none (`OwnedReferenceAccess.scala:19` to `31`, called from `EntityChanges.scala:80` to `88`).
* **Consequence.** A caller A who may write `address` of his own user sends `{"address": {"id": "<B's address>", "street": "x"}}`. If the resolver answers `Existing`, the policy judges B's address with the owner A: `whileNew || owner` admits the write, and `managed(…)` admits the read. Once the object hangs under A's user, A also reads it as its owner. Today the rule refuses, even for an administrator, whom the reference check lets through. Once the back-reference is gone, which 11.6 plans and the ORM's model requires (ORM 3.1, rule 3), a resolver can no longer ask the object whose it is; it can only answer `held`. So for every type that inherits its owner, row 5 of 14.1 is as strong as each resolver, and 14.2 does not say so. The ORM's adapter would refuse foreign children (ORM 4.3.1); a hand-written resolver, and the backend before the ORM (JM Q-J5), do not by themselves.
* **Proposal.** (a) Inherit an owner only along containment as it is before the call: in `nested(p, value, …, Existing)` the parent's owner passes to `value` only if the parent holds `value` at `p` (one read and a comparison by identity; for a collection one identity set per collection and call). A foreign object without `ownedBy` then has no owner, and `owner` and `managed` refuse. A new object keeps inheriting, as 5.5 says. Row 5 is then true by construction. (b) In XR-PP1, XR-PP2 and XR-PP6: a resolver answers `Existing` for a type that inherits its owner only for `held`; the policy can list those types. (c) A security test in 18.4: a document cannot attach a foreign object and become its owner. (d) If (a) is not taken, 14.2 has to name the dependence on the resolver.

### F11 — A subtype with an `ownedBy` of its own is missing from the limits of 9.1. *Medium*

* **Where.** 9.1, first limit ("another rule for the property than the declared type"); 5.5 ("its own type's `ownedBy`, looked up along the linearisation").
* **Evidence.** From the draft itself. A decision takes the owner path of the object's own class; a condition takes that of the declared type on the path. The first limit makes a condition opaque when a subtype has another *rule*, not when it has another *owner path*.
* **Consequence.** With `rules[Content] { c => ownedBy(c.author.get.id); readable(c.draft, owner) }` and `rules[GhostPost] { g => ownedBy(g.writer.get.id) }`, the condition of `Content.draft` for the author of a ghost post is `OwnerIs(Content.author.id, v)` and admits the row; the decision reads the writer and refuses. That is the direction R-PP1 calls high, with a condition that `isExact` reports as exact, so `strict` does not help.
* **Proposal.** Either extend the first limit ("another rule or another owner path") or let `Policy.build` refuse an `ownedBy` in a subtype of a type that has one. The second is simpler. Whether the application needs an owner path per subtype was not checked.

### F12 — Reference wrappers: `condition` and `prepare` meet `Ref` as a class without rules. *Medium*

* **Where.** 9.1 (the example `_.author.get.get.nickName`; "for `Post.author.nickName` it is `Post.author.id`"), 7.2 step 3, 5.5, 11.3 (XR-PP2 asks only for owner paths through `Ref`), A-PP1, R-PP8.
* **Evidence.** Property does not treat a wrapper: the path has the steps `author`, `get`, `nickName`, and "every other consumer of such a path meets the step `get`" (Prop. 23.3, "Wrappers"). `Ref[T]` is a sealed trait with `id: Option[UUID]` and `get: T`, which fails with `NotLoaded` for an unloaded target (ORM 3.2); only the ORM recognises the step (ORM 7.2). The mapper is to reach a loaded target through a reference SPI that is "deliberately left open" and to write it "through the mapper with view and access control" (JM 16.4; ORM 4.3.1).
* **Consequence.** (1) By rule 1 of 9.1 the read rule of `Ref.get` is part of the conjunction. `Ref` has no section, so the access is refused and the condition of every path through a reference is `Never`, the draft's own example included. (2) In `prepare` the value of `Post.author` is a `Ref`. Its class has no rules, so the walk ends there; with rules it would call `get` and fail on an unloaded reference. The mapper goes on to the loaded `User` and asks `managed(nickName)`, which then meets an unloaded fact. An author's name on a post is the application's most visible managed property. (3) The owner path that rule 2 composes is `Post.author.get.id`, through the target, not `Post.author.id`, which is `Ref.id`; only the first follows from `PropertyPath./`, and it needs the ORM to avoid the join.
* **Proposal.** A small SPI of the policy for reference wrappers, given to `Policy.build`: which class is a reference, which member dereferences it, whether a value holds a target. A dereferencing step is transparent: no rule is asked for it and it changes no owner; `prepare` follows loaded targets only. Add it to XR-PP2, and to XR-PP1 that the mapper's reference SPI calls `nested` at the same position. Add the case to A-PP1.

### F13 — Decisions found by the logical property's identity need one resolver for mapper and policy. *Low*

* **Where.** 15.1 ("the table is found by the property's identity"), A-PP4, 5.7 (`Policy.build(resolver, …)`), 11.4.
* **Evidence.** Logical properties are identical only within one resolver (Prop. 23.9; E-P52). The mapper makes a resolver of its own unless it is given one (`JsonMapper.scala:191`), and under CDI it uses a `PropertyResolver` bean only where one resolves (JM 16.3). The bridge of J0 looked rules up by name (`PolicyAccess.scala:20`), so the proof of concept did not meet this.
* **Consequence.** A mapper and a policy with different resolvers agree on no property: every lookup misses and every access is refused. It fails closed and shows in the first test, but nothing in the document says that the two must share a resolver, and nothing checks it.
* **Proposal.** State it in 11.2 and 11.4; the bridge compares `mapper.properties` with the policy's resolver when it is built and fails the start if they differ.

### F14 — `ObjectDecisions` shared per class and state lose the owner that is passed down. *Low*

* **Where.** 6.2 ("When no rule of the class reads the owner, the object or a fact, all objects of that class and state share one `ObjectDecisions` per session"), 15.1, B-PP2; 5.5.
* **Evidence.** From the draft itself. `nested` is asked of the parent's `ObjectDecisions` and has to give the child the parent's owner. A shared object knows neither the parent nor its owner, although a class whose own rules read only the caller can have an `ownedBy`, or stand between an owner and a class whose rules read it.
* **Proposal.** Share per class, state and inherited owner, and only for classes without an owner path of their own; or decide at build time, per class, whether anything reachable below it reads an owner. B-PP2 changes accordingly. F10 (a) needs the parent object in the same place.

### F15 — `strict` must go by polarity. *Low*

* **Where.** 9.2 ("`Never`, or `Always` below a `Not`").
* **Evidence.** From the draft itself. Below two `Not`s the answer that admits fewer rows is `Never` again. The simplifications listed do not remove a double negation, so `!(!stored)` would become `Always` and admit every row.
* **Proposal.** Define it by the number of `Not`s above the opaque part (even: `Never`, odd: `Always`), or bring a condition into negation normal form first. Add the case to the property of 9.5.

### F16 — An owner path that yields `null` is not covered by the third limit of 9.1. *Low*

* **Where.** 5.5 ("when the path yields no value (`null`, `None`), the owner of the object it was reached from. This is the pilot's rule **[V]** (E-P64)"), 9.1, third limit ("an `Option` on its way").
* **Evidence.** A reference can be `null` without its type saying so; on today's entities that is the rule, not the exception. Then a decision falls back to the outer owner and an exact condition does not. Today there is no fallback: an object whose `owner()` is `null` is refused (`ManagedRule.scala:15` to `39`, first case). The pilot falls back only where a type has no owner path at all (`Policy.scala:99` to `106`); the fallback for a path without a value is new in the draft, so its **[V]** does not cover it.
* **Consequence.** Decision and condition differ on such rows. For `owner` and `managed` the condition is the stricter one; for `!owner` the reference interpreter admits a row that the decision refuses.
* **Proposal.** Drop the fallback: a type with an `ownedBy` whose path yields no value has no owner. The third limit then disappears, the two evaluations agree, and the behaviour is today's.

### F17 — What a `test` sees on an object that does not exist yet is not defined. *Low*

* **Where.** 5.2 (`test[E](name)((C, E) => Boolean)`, "reads the object"), 5.6, 7.1 (`asks`, whose question reads the object).
* **Evidence.** The mapper asks before it constructs: for a new object `nested` receives `null` (JM 11.1; `Reader.scala:691` to `692`). Today's rules guard that themselves: `instance != null && instance.visibility != null` (`AudioLibraryRule.scala:13`).
* **Consequence.** `administrator && test[Audio](…)` on a new `Audio` calls the application's function with `null`.
* **Proposal.** A `test`, and an `asks` whose question reads the object, is "no" on an object that does not exist yet, without calling the function; say so in 5.2 and test it.

### F18 — `describe(target)` has neither owner nor state. *Low*

* **Where.** 10, 12.1 (`def describe(target: AnyRef): Seq[PropertyAccess]`), 18.3 criterion 4.
* **Evidence.** From the draft itself. Seven of the nine settings are on `UserInfo` and `Address`, which take their owner from the walk (12.2). `describe(info)` starts at a root without an owner (5.5), so it names no setting and refuses every `owner` rule; `on` has both parameters (6.2).
* **Proposal.** `describe` on `ObjectDecisions`, or with the parameters of `on`. Criterion 4 should say "on the user, his info and his address".

### F19 — The mapper as built needs the holder's write grant to merge below it. *Low*

* **Where.** 5.3 ("Changing a nested object's own properties is asked of that object"), which restates JM 11.1 ("does not need `mayWrite` on the property that holds it").
* **Evidence.** For a property that may not be written the incoming subtree is compared with the current value and not decoded (`Reader.scala:350` to `356`, `:362` to `378`; JM 9.2, refinement 1): a change below it is `denied` or ignored. The old mapper does the same (`BeanDeserializer.scala:59` to `66` returns before it descends). JM 11.1 and its own refinement contradict each other.
* **Consequence.** "Edit a comment without being allowed to add or remove comments" does not work as built. 12.2 is not affected: its holders are writable by the same rule.
* **Proposal.** XR-PP1: the mapper's document decides which of the two it means; 5.3 then says the same. Until then a grant on a nested object's property needs a write grant on its holder, and 11.6 should say so.

### F20 — Today's system is a whitelist, not open. *Low, concerns how Q-PP2 was put*

* **Where.** 1 (table: "The default is visible and not writable"), 17.3.2 option (d) ("Open, as today: readable unless a rule says otherwise", under which a member added to `User` tomorrow is "published to everybody"), ADR-PP04 ("Open by default, as the old mapper").
* **Evidence.** With a schema, a property the schema does not register is neither written nor read (`BeanSerializer.scala:49` to `62`, `BeanDeserializer.scala:59` to `66`). "Visible and not writable" is `DefaultRule`, the rule of a *registered* property without a rule class. A member added to `User` today is not published until somebody adds it to `User.Schema`.
* **Consequence.** None for the decision: option (a) is the one closest to today. The document should not present the old mapper as open, and the migration should not expect today's documents to carry unregistered members.
* **Proposal.** Correct the row of section 1 and option (d); note it in E-PP2.

### F21 — Smaller corrections. *Low*

1. **Two things are called `Access`.** 5.1 makes `object Access extends PolicyDsl[…]` the vocabulary; 12.1 has `enum Access { case Read, Write }`. 7.2 uses both in adjacent lines (`access = Access.Write`, `session.load(Access.sharing, keys)`); with both in scope that does not compile. Rename one.
2. **`TypeRules` is not tied to its vocabulary.** `Policy.build[C, K](resolver, dsl)(sections: TypeRules*)` accepts sections written with another vocabulary object; a rule of another caller type then fails with a class cast at the first request. Carry the type, or check at `build`.
3. **`ownedBy` with a wrong type.** 14.3 promises "the policy's own message". Overloads for `K` and `Option[K]` alone give the compiler's "none of the overloaded alternatives"; it needs the catch-all overloads the pilot has for `writable` (`Policy.scala:64` to `67`).
4. **The SQL of 9.4 for a public setting** (`… or not exists (… s.owner = u.id and s.setting = $1)`) admits a row whose owner is `NULL`, against the meaning 9.2 fixes ("the row has an owner"). Add the test for the owner.
5. **Two-valued nodes.** Say in 9.2 that every node is two-valued, so that an adapter does not let SQL's unknown pass a `Not`. It cannot widen (section 2), but it loses rows the decision admits.
6. **An anonymous caller is not the owner of an object without an owner.** Caller and owner are both optional; state it in 5.2 and test it in 18.4.
7. **`Deny` on input** drops a caller's change with a note, not only a field from a document; R-PP6 and 14.2 name only the second.
8. **Citations.** The servlet draft is 0.4; XR-S1 was narrowed in 0.3 and concerns direct style only. Whether the request context is active when the future of `prepareAsync` continues is Servlet 7.1 and 12.2 (every turn runs inside the request's snapshot), not XR-S1. 7.4 should say that the glue continues inside such a turn when the access control is a request-scoped bean.
9. **Members flattened from an undescribed base class** have the first described subclass as `declaringClass` (`Descriptors.scala:396` to `399`). If an application's base entity is outside Reflection's scope, each entity's `default` covers `id` and `version`. Say in 5.4 that base classes with rules must be described.
10. **Generic roots.** `subtypesOf` filters by conformance when the type has arguments (`Reflection.scala:157` to `165`), while rules are keyed by the class. Call it with the class's own type. Say whether `rules[Data[User]]` and `rules[Data[Post]]` are two sections for one type.

## 2. Checked and found correct

* **8.2 against `ManagedRule.isVisible`** (`ManagedRule.scala:15` to `39`): the five rows give the same answers; the order of rows 1 and 3 differs from the source without effect.
* **`Shared` and the `managed` row of 9.2 against `ManagedVisibility.visibleTo`** (`ManagedVisibility.scala:10` to `56`): same predicate for an anonymous caller, a member, a public and a non-public setting.
* **`ownersHiddenFromPublic`** (`ManagedProperty.scala:55`) is the negation of the anonymous condition of a public setting, as 9.3 point 5 says.
* **The algebra of 9.2.** Each row of the table against the decision of 5.2 and 8.2, for a caller with and without a principal and an object with and without an owner, also under `Not`. The simplifications (`Never` ends an `And`, `Always` an `Or`) are sound with opaque parts beside them. The conjunction along a path is what the mapper's walk decides. A database's three-valued logic can only lose rows against the reference interpreter, never add one: an expression that is true with unknown parts is true however they are filled in.
* **The write sides of 11.6** for the classes it lists, each against its source, including `whileNew && administrator` for `AdministratorCreateRule` and `MailTemplateIdentityRule`, and the buyer rules as `administrator || owner` (`boughtBy`, `waitedBy` compare `buyer.id` with the caller only).
* **12.2 against `User.Schema` and `Address.Schema`**: `nickName` and `image` managed, `info` and `address` readable and written by the owner, `emails` for the owner and written by nobody, `nickNameKey`, `locked` and `membershipRoles` not exposed. `BlogPostAuthorSummary` is expressible with `ownedBy(a.id)` and `managed(Profile.nickName)`. The exceptions are F7.
* **The lookup of 5.4**: explicit entries along the linearisation before the declaring class's default, per access; `hidden` ends both; an overriding member is found through the subclass. No contradiction found apart from F5 and F6.
* **The caller as a value** (5.1): `CurrentIdentity.isAuthenticated` and `hasRole` read the principal, not the user entity.
* **The citations of Property.** 12.4 (`isWritable`, `reason`, `get` on scalar and plain properties, no position in the model), 23.3 (operators before the entry point, the exact type check, wrappers), 23.5 (rules per type and one step, `baseTypes`, `declaringClass`, startup resolution), 23.8 and 23.9 say what the draft says they say. The two notes the draft asks for in section 23 (11.1) are right.
* **Reflection.** `baseTypes` is the linearisation, starting with the class (`Descriptors.scala:72` to `73`); `subtypesOf` and `forClass` exist as used. A-PP5 and A-PP6 agree with the API's documentation; whether they hold on every platform is theirs to verify in PP1.
* **The DSL on the capture protocol**, by reading `PathMacros.walk` and the pilot. `rules` as an inline member that calls `rooted1` with a context function is the pilot's shape (`Policy.scala:48` to `51`). Overloads for holders and plain members are the pilot's. An owner path through a scalar holder, `.get` and an `Option` to a member is accepted and typed by the value reached; a path cannot end with `.get` on an `Option`, which fits "`K` or `Option[K]`". New against the pilot, and part of A-PP1: the exact type check against `K` as a type parameter of the vocabulary trait, where the pilot had `Long`.
* **Node.js for output.** `prepareAsync` before a synchronous `write` fits the servlet's contract C and the ORM's recommended `Future` facade (Servlet 7.3; ORM 10.1), and nothing in it lies inside a batch. The mapper's 13.3 and 16.3 agree with 10 and 11.4.

## 3. Not settled by reading

* Nothing was compiled: A-PP1 (also F21.3), and whether the overloads of the operators resolve as members of `PolicyDsl[C, K]`.
* A-PP3: `PolicySession` has generic methods and default arguments, which the mapper's SPI behind CDI's proxies does not have; CDI's proxy rules were not compared.
* The counts of E-PP1 beyond the list of classes (F4), and whether the application has a subtype with an owner path of its own (F11) or a class between an owner and an owner-reading class (F14).
* The process layer, the REST resource and the browser's control for a setting; `ManagedPropertyBootstrapService` (the two behaviours of Q-PP3 that differ from today).
* The budgets and performance claims of section 15.
* The mapper's architecture outside the sections named above.
