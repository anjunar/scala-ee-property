package com.anjunar.scalaee.property.policy

/** Whether an object exists before the call or is created by it (docs/policy/ARCHITECTURE.md 5.6). The mapper's bridge
  * passes the mapper's `ObjectState` through; any other user says which it is. `whileNew` reads it.
  */
enum State:
  case Existing, New

/** Which rules a walk collects the facts of (7.2): `Read` the read rules, as for output; `Write` the write rules;
  * `Input` both, since a merge asks `mayRead` for every key of a document before `mayWrite`, and compares the subtree of
  * a property it may not write by reading it (F2).
  */
enum Mode:
  case Read, Write, Input

/** What a decision does that needs a fact nobody loaded (7.3, Q-PP5). No setting ever allows: an unknown answer is never
  * a yes (14.1, row 2).
  */
enum OnMissing:
  /** `FactNotLoaded`, naming the fact, the question and the property. The default. */
  case Fail

  /** The access is refused and the miss counted (`session.misses`). */
  case Deny

  /** The one question is loaded on the spot through a `FactLoader`; with an asynchronous loader or none it is `Fail`. */
  case Load
