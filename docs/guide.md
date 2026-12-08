# Scala EE Property: user guide

This guide shows how to use the core (`scala-ee-property`), the resolution engine
(`scala-ee-property-resolution`), paths (`scala-ee-property-path`) and the JavaFX bridge
(`scala-ee-property-javafx`). The rules behind it, and the reasons for them, are in [`ARCHITECTURE.md`](ARCHITECTURE.md);
section numbers in parentheses point there. The examples are tests, run on the JVM and on Node.js: sections 1 to 8 in
`tests/src/test/scala/com/anjunar/scalaee/property/GuideSuite.scala`, sections 9 and 10 in
`pilots/src/test/scala/com/anjunar/scalaee/property/pilots/GuideResolutionSuite.scala`, section 11 (JVM only) in
`javafx-tests/src/test/scala/com/anjunar/scalaee/property/javafx/guide/GuideBridgeSuite.scala`.

```scala
import com.anjunar.scalaee.property.*
```

## 1. Scalar properties

A `Property[T]` holds one value. `set` stores the value at once if it differs from the current value by the property's
equality. Writing an equal value is no change, so nobody is notified.

```scala
val name = Property("Ann")
val sub  = name.onChange((before, after) => println(s"$before -> $after"))
name.set("Bob")         // prints "Ann -> Bob"
name.set("Bob")         // equal: prints nothing
name.modify(_.toUpperCase)  // prints "Bob -> BOB"
sub.close()             // the listener is never called again
```

**Equality.** The default is `Equality.natural`: `==`, with `NaN` equal to `NaN` (6.2). The other choices are
`Equality.reference`, for mutable values or for large values compared by identity, and `Equality.never`, where every
write is a change: `Property(initial, Equality.reference)`.

**Read-only views.** `ReadOnlyProperty[T]` is what a component exposes when others may read and observe a value but
not write it. A `Property[T]` is a `ReadOnlyProperty[T]`. Only the core implements these types (ADR-P02).

## 2. Listening

| Method | Called |
|---|---|
| `onChange((old, new) => …)` | after each change, with the value this listener saw last and the value now |
| `observe(v => …)` | once at once with the current value, then with each new value |
| `onInvalidate(() => …)` | when the value may have changed; it does not compute a derived value |

Each returns a `Subscription`. `close()` it when the listener's owner goes away: a closed listener is never called
again, and closing twice is harmless. A `Subscriptions` group closes its members together, for example in a
component's `close` or a bean's `@PreDestroy` (10.1):

```scala
val subscriptions = Subscriptions()
subscriptions += name.observe(v => render(v))
subscriptions += age.onChange((_, _) => validate())
// later
subscriptions.close()
```

### When listeners run (section 8)

* **Outside a batch, before `set` returns.** The value is stored first and the listeners run afterwards.
* **Writes made by a listener are queued, not nested.** They take effect at once, but their listeners run after the
  current listener returns. A listener can therefore see a value that is already ahead of the `new` it was given. A
  further event follows.
* **Sources before derived values.** Every listener of a property is called with that property's state at the start
  of the delivery.
* **A failing listener does not stop the others.** The write that started the delivery throws its exception after the
  value was stored and every other listener ran (8.7).

### A component's own writes: `skipPending`

A component that writes a value it also observes sometimes needs its own listener not to see that write. A flag around
the write (`rendering = true; …; rendering = false`) does not work: inside a batch or a listener, the listener runs
after the flag is cleared. Write inside a batch and skip what is pending for this listener (10.4):

```scala
val errors = ListProperty[String]()
var external = 0
val sub = errors.onChange(_ => external += 1)   // counts writes made by others

def render(messages: Seq[String]): Unit =
  Property.batch {
    errors.setAll(messages)
    sub.skipPending()          // this listener never sees the component's own write
  }
```

Other listeners of `errors` still see the write.

## 3. Derived values

`computed { … }` derives a read-only value from other properties. Inside the body, read a property with `p()`, which
records a dependency. The value is computed when it is first read. It is cached, and a listener is notified only when
the result changes.

```scala
val first = Property("Ann")
val last  = Property("Lee")
val full  = computed { s"${first()} ${last()}" }
full.get                          // "Ann Lee"
val sub = full.onChange((_, v) => println(v))
first.set("Bo")                   // prints "Bo Lee"
```

* **`p.get` inside `computed` is untracked.** It compiles and returns the value, but the derived value is not
  recomputed when `p` changes. The same holds for every other read method: `list.size`, `map(key)`, `set.contains(x)`.
  The tracked forms are `p()`, `list().size`, `map()(key)` (5.4, R-P5).
* **`p()` outside `computed` does not compile**, and the error message names `p.get`.
* **`computedWith(Equality.reference) { … }`** compares results by identity, for large results.
* **`p.map(f)`** is `computed { f(p()) }`.
* **Hot and cold.** A derived value that something observes is hot: its sources notify it when they change. One that
  nothing observes is cold: it holds no subscription, so its sources do not reference it and it can be
  garbage-collected without them; it checks its sources when it is read (5.3).

## 4. Batches

`Property.batch { … }` defers every listener to the end of the outermost batch. Listeners then run once, with the net
change: a value written back to its old value is no change.

```scala
Property.batch {
  first.set("Cy")
  last.set("Moe")
}                // full's listener runs once, with "Cy Moe"
```

A batch is **not a transaction** (11). Nothing is rolled back. If the body throws, the changes made before the
exception are delivered, and then the exception propagates. `batch` is `inline`, so it allocates no closure.

## 5. Bindings

```scala
val source = Property(1)
val target = Property(0)
val b = target.bind(source)   // target follows source; target.set(…) throws BoundPropertyException
source.set(2)                 // target.get == 2
b.close()                     // unbinds: target keeps 2 and is writable again
```

`a.bindBidirectional(b)` keeps two properties equal. **`a` first adopts `b`'s value.** A write to either side updates
the other within the write, before any listener runs (9.2). With conversions, the two properties may have different
types:

```scala
val cents = Property(150L)
val text  = Property("")
val s = text.bindBidirectional(cents, (t: String) => t.toLong, (c: Long) => c.toString)
text.get        // "150"
text.set("99")  // cents.get == 99
```

A conversion that does not round-trip exactly (here, `"099"` becomes `99L` and then `"99"`) does not echo back and
forth: the side the user wrote keeps its value, and only the other side is converted.

## 6. Collections

The core has `ListProperty`, `SetProperty` and `MapProperty`, with the read-only types `ReadOnlyListProperty`,
`ReadOnlySetProperty` and `ReadOnlyMapProperty`. They are not Scala collections. They have their own mutation methods,
which report precise changes. For Scala's collection API, use a live read-only adapter (`asSeq`, `asSet`, `asMap`) or
an immutable copy (`snapshot`).

### Lists

```scala
val lines = ListProperty("a", "b", "c")
val sub = lines.onChange(change => println(change.steps))
lines.add("d")          // Inserted(3, [d])
lines(1) = "B"          // Replaced(1, [b], [B])
lines.removeAt(0)       // Removed(0, [a])
lines.move(0, 2)        // Moved(0, 2)
```

A listener receives a `ListChange`. Its `steps` turn the list as this listener last saw it into the list as it is now.
Each step's index refers to the list after the steps before it, so a mirror that applies the steps in order ends up
equal to the list (7.3). There are five kinds of step: `Inserted`, `Removed`, `Replaced`, `Moved` and `Permuted`, the
last one from `sortInPlace`. `netRemoved` and `netInserted` give the elements that really left or arrived. An element
that was moved, or removed and inserted again, appears in neither. This is what orphan removal needs.

**`setAll` reports few steps** (7.4, Q-P41):
* Elements that match at the start and at the end produce no step.
* For the middle it reports a minimal diff within 64 edits, so a merge that changes two elements of a long list reports
  two small steps.
* Matched elements keep their stored instances.

```scala
val ids = ListProperty(1, 2, 3, 4)
ids.setAll(Seq(1, 3, 4, 5))   // Removed(1, [2]), Inserted(3, [5])
```

### Sets and maps

`SetProperty` and `MapProperty` iterate in insertion order on every platform (7.2). A `SetChange` gives the net
`added` and `removed` elements. A `MapChange` gives the net step per key: `Added`, `Removed` or `Replaced`. Writing an
element that is already present, or a value equal to the stored one, is no change.

```scala
val tags   = SetProperty("new")
val scores = MapProperty("math" -> 90)
tags.add("new")            // no change
scores("math") = 95        // Replaced(math, 90, 95)
scores("art") = 70         // Added(art, 70)
```

### Collections in derived values

`computed { lines().size }` depends on the whole list. `computed { lines.size }` depends on nothing (see section 3).

### Collections that load on access

A persistence layer can leave a collection empty and let its first access load it (7.9). `unload(loader)` makes an
empty collection *not loaded*, typically while an entity is hydrated. Its next read or write calls the loader, which
must `fill` the collection; then the read or write proceeds on the loaded elements.

```scala
val lines = ListProperty[Line]()
lines.unload(() => lines.fill(database.linesOf(orderId)))
lines.isLoaded    // false; isLoaded, toString and registering a listener do not load
lines.size        // calls the loader once, then answers
lines.add(line)   // a write to a collection that is not loaded loads it first, then reports Inserted(...)
```

* `fill` is an ordinary write into the empty collection. While nobody observes the collection, as during hydration,
  it notifies nobody. A listener sees the load as `Inserted(0, elements)` (a set as added elements, a map as `Added`
  entries): to listeners a collection that is not loaded is empty.
* A refresh can make an observed collection not loaded again: `if lines.isLoaded then lines.clear()`, then
  `lines.unload(loader)`. Its listeners see it emptied, and the elements again when it is loaded.
* `unload` refuses a collection that has elements, and `fill` one that is loaded. A loader that throws, or that
  returns without filling, leaves the collection not loaded, and the next access tries again.
* A loader that may suspend, or must not run inside a batch, a listener or a derived value, checks
  `Property.inPropagation` and refuses there with its own exception. A derived value whose load was refused is computed
  again once the collection is loaded. Inside a derived value's body a collection that is already observed cannot be
  filled at all, since the fill is a write there: load it before.

### Containment hooks (1.1)

A holder can tell a hook, inside each of its operations, which elements left it and which entered it (7.10). A
persistence layer keeps a child's pointer to its owner with it, so that the pointer is right the moment `add` returns,
also inside a batch or a listener:

```scala
final class Line(val product: String):
  val order = Property[Option[Order]](None)          // the owner pointer, kept by the hook

final class Order:
  val lines = ListProperty[Line]()
  lines.containment(new Containment[Line]:
    def left(l: Line): Unit    = if l.order.get.contains(this) then l.order.set(None)
    def entered(l: Line): Unit = l.order.set(Some(this))
  )

order.lines.add(line)          // line.order is Some(order) when add returns
Property.batch {
  order.lines.remove(line)     // line.order is None at once; listeners run when the batch ends
}
```

* `containment(hook)` exists on `ListProperty`, `SetProperty` and `Property` (for a `Property` the hook receives the
  old and the new value). One hook per holder; a second one, or `null`, is refused. A bound `Property` takes none.
* The hook runs after the operation stored its elements, before the operation returns and before any listener runs.
  Its own writes are part of the operation: their listeners run afterwards, and a write and its undoing within one
  batch reach nobody. Within one operation every `left` comes before every `entered`.
* `move` and `sortInPlace` report nothing; a `setAll` that reorders reports an element it moves as left and entered.
  A list reports occurrences: removing one of two equal elements reports `left`, and the hook can ask `contains`. A set
  replaces nothing: adding an element equal to one present is no change.
* `fill` and loading report nothing, so a persistence layer sets the pointer itself while it hydrates.
* A holder with a hook counts as observed: writing it inside a derived value's body is refused, as for any observed
  holder (section 3). If the hook throws, the operation's change stays and is delivered, and the throwable propagates
  from the operation.

## 7. Failures

| Exception | When |
|---|---|
| `BoundPropertyException` | a write to a bound property |
| `CycleException` | a derived value that reads itself, or bindings that lead back to their start |
| `PropagationLimitException` | listeners that keep changing each other's values without end |
| `ConcurrentModificationException` | an iterator of a collection that changed, or user code (an equality, a predicate) that changed the collection during an operation: the operation then stores nothing |
| a listener's own exception | from the write, batch or `observe` that started the delivery, after every other listener ran; further failures are attached as suppressed exceptions |

## 8. Threads and platforms

* **One thread per graph.** A property and everything connected to it (listeners, derived values, bindings) belong to
  one thread at a time. Handing a graph to another thread between operations is fine. The core has no locks (16).
* **No suspension inside a batch, a listener or a derived value.** On Node.js with WebAssembly and JSPI (the direct
  style of Scala EE Servlet and of the ORM), a call can suspend its stack and let other work run on the one thread
  before it returns. The open batch and the queue of pending deliveries belong to the thread, not to the suspended
  code: whatever runs meanwhile writes into that batch, and its listeners run when the suspended code's batch ends.
  So await or load first, then write in one synchronous step; never inside `Property.batch`, a listener or
  `computed` (16.3). The core does not detect it, but `Property.inPropagation` tells code whether it runs there, so
  that a loader can refuse (section 6, "Collections that load on access").
* **Platforms.** The same code runs on the JVM, in a GraalVM native image (closed world, no reflection metadata
  needed) and on Scala.js. On Scala Native the conformance program is linked and run. The conformance suite prints
  identical logs on all of them, except the few scenarios with per-platform golden files, such as `NaN` inside
  containers below (22.2).
* **`NaN` inside containers.** `NaN` as a set element or map key, or inside a case class compared with `==`, behaves
  differently on different platforms. This is unsupported (6.2). A property whose value is a `Double` is not affected:
  `Equality.natural` handles it.
* **Primitive values.** A write of an `Int` outside -128 to 127, or of a `Double`, allocates a box in the caller, even
  when the value is equal. On a path that runs every frame, compare first: `if p.get != v then p.set(v)` (17.5).

## 9. The resolution engine

`scala-ee-property-resolution` turns the members that Scala EE Reflection describes into *logical properties*. A
member declared as `Property[String]` is a writable logical `String`; one declared as `ReadOnlyProperty[Int]` is a
read-only logical `Int`; a list, set or map property is a logical collection; anything else is plain (12). It needs
Scala EE Reflection's sbt plugin on the project that holds the model.

```scala
import com.anjunar.scalaee.property.resolution.*

val resolver = PropertyResolver()              // shareable between threads; caches models
val model    = resolver.resolve[Customer]
println(model.describe)                        // one line per member: kind, writability, reason
model.property("name") match
  case Some(p: LogicalProperty.Scalar[Customer]) if p.isWritable && !p.isBound(customer) =>
    p.set(customer, "Ann")                     // checks the value's class where the platform can
  case _ => ()
```

* **Generic classes.** `resolver.resolve[Box[Int]]` resolves the applied type: a member `value: Property[T]` is a
  scalar `Int` there, and `set` checks it as one. `resolve` of `Box`'s descriptor gives the generic model (12.3).
* **Wildcards.** A member declared `Property[?]` is read-only: its declared type admits no write.
* **Private members.** With `derives PrivateAccess`, Reflection describes private holders too. `visibility` tells
  them apart; a mapper leaves non-public members out by default (13.4).
* **Replaceable holders.** The application can assign a `var` holder another holder, which listeners registered on the
  old one do not follow. `describe` marks such members *replaceable*; re-register after replacing one.

The engine knows no JSON, persistence or UI concept. Names, inclusion rules, `null` handling and how objects are
matched are the consumer's policy (13.4, 14). `pilots/` holds a JSON mapper, an ORM persistence context and form
models built on it.

## 10. Paths

`scala-ee-property-path` names a path through a model with a typed lambda that is never called (23). It needs Scala EE
Reflection's api only, not the core; the engine resolves paths against its models.

```scala
import com.anjunar.scalaee.property.path.*

val city = PropertyPath[User](_.addresses.each.city)      // a PropertyPath[User, String]
city.render                                               // "User.addresses[*].city"
city == PropertyPath[User](_.addresses.each.city)         // true: written elsewhere, the same path
val name = PropertyPath[User](_.info.get.firstName)       // .get is notation for the holder's value, not a read
val same = PropertyPath[User](_.info) / PropertyPath[UserInfo](_.firstName)   // composition: equal to name

val resolved = resolver.resolve(city)                     // a ResolvedPath[User, String], cached per path
resolved.valueType.show                                   // "String"
resolved.steps.map(_.describe)                            // "list addresses (writable) in User -> ListProperty[Address]", …
```

* **What a selector may name.** A chain of members that Reflection describes: holders, plain members, `Option`s and
  the collections of the closed table. `each` walks into a list or set, `eachKey` and `eachValue` into a map; `.get`
  on a holder or an `Option` names its value. Anything else fails to compile with a message that names the reason: a
  method with arguments, a member of a holder or a collection itself, a non-public member without `PrivateAccess`,
  members Reflection leaves out (`@unreflected`, nested objects, inner classes, opaque types). A wildcard,
  `Property[? <: Animal]`, is taken by its upper bound (23.3).
* **The value type.** `V` is the type the engine reaches. In a helper over a bounded type parameter,
  `def titleOf[E <: Base: TypeToken] = PropertyPath[E](_.title)`, it is the bound's view of the member, an upper bound
  of what the engine reaches for the class the helper is called with (23.3, 23.9).
* **Paths at run time.** A name that arrives with a request is checked against the model, not turned into a path:
  `resolver.resolve(PropertyPath.root[User]).child(model.property("email").get)` (23.4).
* **Consumer DSLs.** A query or validation DSL takes lambdas such as `query[User] { u => select(u).where(u.email ===
  "x") }` through the capture protocol: its entry point passes the lambda to `PathCapture.rooted1`, its `inline`
  operators pass their argument to `PathCapture.path`, and the body runs without any entity (23.3). `pilots/` holds a
  JPQL adapter, a policy and an ORM over `Ref` wrappers built on it.

## 11. The JavaFX bridge

`scala-ee-property-javafx` connects view models to JavaFX's controls (24). A view model holds its state in this
framework's properties. A control sees them as JavaFX's types: an `ObservableValue` to show, a JavaFX `Property` to
edit, an `ObservableList` of items.

The bridge runs on the JVM and in a native image. It needs `javafx-base` only. It takes JavaFX as `Provided`, so the
application brings JavaFX's version and the classifier of its platform:

```scala
libraryDependencies ++= Seq(
  "com.anjunar" %% "scala-ee-property-javafx" % propertyVersion,
  "org.openjfx"  % "javafx-base"              % "25.0.5.1" classifier "win"   // and javafx-controls etc.
)
```

**Imports.** The bridge's package is `com.anjunar.scalaee.property.javafx`. As a result,
`import com.anjunar.scalaee.property.*` brings a package named `javafx` into scope, and that package hides JavaFX's own.
After that import, `import javafx.scene.control.TextField` no longer compiles (Q-P67). There are three ways around it:

* import JavaFX before the core;
* import the core's types one by one;
* write `_root_.javafx`.

`import com.anjunar.scalaee.property.javafx.*` alone hides nothing.

```scala
import javafx.beans.property.SimpleStringProperty
import javafx.collections.ObservableList

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.javafx.*
```

**The owner.** Every adapter takes an `FxScope` as a context parameter. The scope is the connection's owner (24.4):

* it ends the connection when the owner ends;
* `checkThread()` checks the thread;
* `report(error)` receives the exceptions caught where one model calls the other.

A UI library supplies one scope per component; for `scala-jfx` that takes four lines (24.4). Without a UI library, and
in tests, use `FxScope.manual`. Its thread is the one that created it:

```scala
val scope = FxScope.manual(error => errors += error)
given FxScope = scope
// … connect …
scope.close()   // ends every connection, in reverse order
```

**Values.** In the examples, `textField`, `label`, `slider` and `listView` are JavaFX controls. The tests have
`javafx-base` only, so they use a JavaFX property in place of each control's property.

```scala
val name = Property("Ann")
textField.textProperty().bindBidirectional(name.asFxProperty)   // the control adopts "Ann"
// the user types "Bob": name.get == "Bob"; name.set("Cid"): the control shows "Cid"

val greeting = computed { s"Hello, ${name()}" }
label.textProperty().bind(greeting.asObservable)               // "Hello, Cid"

val volume = Property(0.5)
slider.valueProperty().bindBidirectional(volume.asFxDoubleProperty)   // JavaFX's typed properties hold Number
```

* **The model wins at the start.** An adapter starts with the model's value. A control bound to it with
  `bindBidirectional` adopts that value.
* **No echo.** A value typed into a control is written into the model and is not carried back.
* **Typed variants.** Booleans and numbers have their own variants, because JavaFX's typed properties hold
  `java.lang.Boolean` and `Number`:
  * read-only: `asObservableBoolean`, `asObservableInteger`, `asObservableLong`, `asObservableDouble`;
  * two-way: `asFxBooleanProperty`, `asFxIntegerProperty`, `asFxLongProperty`, `asFxDoubleProperty`.

  `String` needs no variant.
* **Absence.** JavaFX uses `null` for absence; the core uses `Option`. `asNullableObservable`, `asNullableFxProperty`
  and `followNullable` convert `None` to `null` and back. Elsewhere a `null` passes unchanged.

**From JavaFX into the model.** `follow` makes a property follow a JavaFX value:

```scala
val selected = Property(Option.empty[String])
selected.followNullable(listView.getSelectionModel.selectedItemProperty)
// a selection of "b.txt": selected.get == Some("b.txt"); no selection: None
```

While the scope is open, the property is bound, and a write to it throws `BoundPropertyException`. When the scope ends,
the property is unbound and keeps its last value. A property that is already bound, or takes part in a bidirectional
binding, cannot follow: the call throws and connects nothing. The typed variants `followBoolean`, `followInteger`,
`followLong` and `followDouble` turn a `null` into `false` or 0, as JavaFX's own typed `bind` does.

**Lists.** `asObservableList` gives a control an unmodifiable mirror of a list property:

```scala
val files = ListProperty("b.txt", "a.txt")
listView.setItems(files.asObservableList)
Property.batch {
  files.add("c.txt")
  files.sortInPlace()
}   // the list view receives one change: a permutation and an addition
```

* **One change per delivery.** A batch, or a drain with several writes, reaches JavaFX as one change. The bridge
  computes that change itself, because JavaFX's change builder gets some sequences of steps wrong (24.5 rule 4, Q-P68).
* **Read-only for JavaFX.** The mirror's mutators throw `UnsupportedOperationException`. Sorting, reordering and
  editing are requests to the view model.
* **Sorting tables.** A `TableView` sorts its items in place by default. Give it a sort policy (`setSortPolicy`) that
  sorts the view model's list instead.
* **Sets and maps.** The bridge has no adapters for them yet (24.3).

**Corrections, refused writes and `bindBidirectional`.** A model listener may correct a value that a control has just
written, for example by trimming it. The correction reaches the model and the bridge's JavaFX property. It does not
reach the control, if the control is bound to that property with `bindBidirectional`. JavaFX's binding ignores changes
while it writes, and two JavaFX properties behave the same way (24.5 rule 2, Q-P69). The control keeps its text until
the model changes again. A normalisation that the control must show belongs at the control: a `TextFormatter`.

The same holds when the model refuses a write, for example because the property is bound:

```scala
val shown = Property("")
shown.bind(source)                                      // a bound property refuses writes
textField.textProperty().bindBidirectional(shown.asFxProperty)
// the user types "typed": reported to the scope as a BoundPropertyException;
// the bridge's property is set back to the model's value; the control keeps "typed" until source changes
```

To prevent such writes, make the control read-only, for example with `setEditable(false)`, or connect it with
`bind(p.asObservable)`.

**Exceptions.** An exception thrown where one model calls the other goes to the scope's `report`. JavaFX would hand it
to the thread's uncaught-exception handler; the core would rethrow it at the writer (24.5 rule 9). A failed thread
check is the exception to this rule: it is thrown, so that it reaches the writer.

**Threads.** A view model and its controls belong to JavaFX's application thread. The bridge checks the owner's thread
before every crossing between the two models. It never moves work to another thread. Code that computes elsewhere hands
its result to the application thread, for example with `Platform.runLater`, before it writes a property (24.5 rule 11,
16.2).

**Lifetimes.** A connection holds the model's observable through one listener while its scope is open, which keeps a
derived value hot. When the scope ends, the listener is gone, the derived value turns cold, and nothing leads from the
model to JavaFX. The adapter keeps the value of its last delivery. The bridge uses no weak listeners: lifetimes come
from the owner, never from the garbage collector (24.5 rule 8).

## 12. Common mistakes

| Mistake | Instead |
|---|---|
| `p.get` or `list.size` inside `computed` | `p()`, `list().size` |
| A flag around a component's own write | `Property.batch { write; subscription.skipPending() }` |
| Expecting `get == new` inside `onChange` | Use the `new` argument; a later write in the same delivery is a further event |
| Forgetting to close a subscription | Put it in a `Subscriptions` group owned by the component |
| A collection property passed where a Scala collection is expected | `asSeq`, `asSet`, `asMap` (live, read-only) or `snapshot` |
| Writing a per-frame primitive value into a property | Keep per-frame values in plain fields; for declaration state, compare first |
| Sharing a graph between threads | Confine it to one thread; hand it over between operations only |
| Reading a value with `.get` in a selector | A selector names a path and reads nothing; read through the resolved path's properties |
| `each` inside an `inline` method of your own | Take the path as a `PropertyPath` parameter, or write the selector where it is used (23.9) |
| `import com.anjunar.scalaee.property.*` before JavaFX's imports | Import JavaFX first, the core's types one by one, or write `_root_.javafx` (Q-P67) |
| A model listener that normalises what a control edits through `bindBidirectional` | Normalise at the control, with a `TextFormatter` (Q-P69) |
| A `TableView` with its default sort policy over `asObservableList` | A sort policy that sorts the view model's list |
