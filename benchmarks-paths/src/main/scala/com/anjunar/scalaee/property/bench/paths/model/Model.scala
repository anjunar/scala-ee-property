package com.anjunar.scalaee.property.bench.paths.model

import com.anjunar.scalaee.property.*

// The model of the path benchmarks (docs/ARCHITECTURE.md 23.8; phase 6c, criterion 10): the only classes of the project
// that Reflection's plugin describes.

final class Address:
  val street = Property("")
  val city   = Property("")

final class User:
  val name      = Property("")
  val home      = Property(Address())
  val manager   = Property[User](null)
  val addresses = ListProperty[Address]()

final class Box[T](initial: T):
  val value: Property[T] = Property(initial)

final class Folder:
  val name = Property("")

/** A recursive class: `next` repeated gives as many distinct canonical paths as the cache needs. */
final class Node:
  val name = Property("")
  val next = Property[Node](null)
