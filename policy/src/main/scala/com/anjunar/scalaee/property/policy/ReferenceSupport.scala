package com.anjunar.scalaee.property.policy

import com.anjunar.scalaee.reflection.ClassDescriptor

/** Reference wrappers (docs/policy/ARCHITECTURE.md 5.8): a type such as the ORM's `Ref[T]`, whose step `dereference`
  * reaches a target that may not be loaded. A dereferencing step is transparent: no rule is asked for it and it changes
  * no owner. Without a `ReferenceSupport` a path through a wrapper is a path through an ordinary member.
  */
trait ReferenceSupport:
  /** Whether `cls` is a reference wrapper. */
  def isReference(cls: ClassDescriptor[?]): Boolean

  /** The member that reaches the target: `"get"`. */
  def dereference: String

  /** The loaded target of `reference`, or `null` when it is not loaded. Never loads. */
  def target(reference: AnyRef): AnyRef | Null

object ReferenceSupport:
  /** No reference wrappers. */
  val none: ReferenceSupport = new ReferenceSupport:
    def isReference(cls: ClassDescriptor[?]): Boolean = false
    def dereference: String                           = ""
    def target(reference: AnyRef): AnyRef | Null      = null
