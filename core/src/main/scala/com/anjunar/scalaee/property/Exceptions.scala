package com.anjunar.scalaee.property

/** The core's own failures (4.1). Messages name observables by their `toString` (5.9). */
class PropertyException(message: String) extends IllegalStateException(message)

/** A write to a property that is bound (9.1). */
final class BoundPropertyException(message: String) extends PropertyException(message)

/** A derived value that reads itself, or a chain of bound properties that leads back to its start (9.5). */
final class CycleException(message: String) extends PropertyException(message)

/** Listeners that kept changing each other's values met a propagation limit (8.6). */
final class PropagationLimitException(message: String) extends PropertyException(message)
