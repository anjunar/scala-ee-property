package com.anjunar.scalaee.property.pilots.model.accounts

import com.anjunar.scalaee.property.*

// The policy pilot's entities (docs/ARCHITECTURE.md 23.5; phase 6c), modelled on the application's schemas: the members
// every entity inherits (AbstractEntitySchema[E] declares them once for 134 schema classes, review F11), a user with a
// nested entity that has rules of its own, a recursive reference, and members only their owner may read or write.
// Dates are text, so that no platform formats them.

abstract class AbstractEntity:
  val id      = Property(0L)
  val version = Property(0)
  val created = Property("")

/** Nested in a user, with rules of its own: the birth date only for its owner. */
final class UserInfo extends AbstractEntity:
  val firstName = Property("")
  val lastName  = Property("")
  val birthDate = Property("")

final class Address extends AbstractEntity:
  val street = Property("")
  val city   = Property("")

final class User extends AbstractEntity:
  val nickName  = Property("")
  val email     = Property("")
  val password  = Property("")
  val info      = Property(UserInfo())
  val manager   = Property[User](null)
  val addresses = ListProperty[Address]()
  val roles     = SetProperty[String]()
  /** Derived and read-only: `writable(u.score)` does not compile. */
  val score: ReadOnlyProperty[Int] = computed { addresses().size }
  /** Plain and read-only: `writable(u.handle)` compiles and fails when the policy is built (23.5). */
  val handle: String = "user"
