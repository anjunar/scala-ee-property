package com.anjunar.scalaee.property.policy.tests

import com.anjunar.scalaee.property.policy.ReferenceSupport
import com.anjunar.scalaee.property.policy.tests.model.Ref
import com.anjunar.scalaee.reflection.ClassDescriptor

/** The model's reference wrapper declared to the policy (5.8), as the ORM's adapter would declare `Ref`. */
object TestReferences extends ReferenceSupport:
  def isReference(cls: ClassDescriptor[?]): Boolean = cls.runtimeClass eq classOf[Ref[?]]
  def dereference: String                           = "get"
  def target(reference: AnyRef): AnyRef | Null      = Ref.target(reference.asInstanceOf[Ref[?]])
