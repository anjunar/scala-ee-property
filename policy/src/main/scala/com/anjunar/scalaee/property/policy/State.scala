package com.anjunar.scalaee.property.policy

/** Whether an object exists before the call or is created by it (docs/policy/ARCHITECTURE.md 5.6). The mapper's bridge
  * passes the mapper's `ObjectState` through; any other user says which it is. `whileNew` reads it.
  */
enum State:
  case Existing, New
