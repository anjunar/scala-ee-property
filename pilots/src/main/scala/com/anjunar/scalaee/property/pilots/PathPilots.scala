package com.anjunar.scalaee.property.pilots

import com.anjunar.scalaee.property.pilots.jpql.JpqlPilot
import com.anjunar.scalaee.property.pilots.orm.RefPilot
import com.anjunar.scalaee.property.pilots.policy.PolicyPilot
import com.anjunar.scalaee.property.resolution.PropertyResolver

/** The pilots of phase 6c (docs/ARCHITECTURE.md 23.5 to 23.7, 23.10): a policy over paths, a path-to-JPQL adapter and an
  * ORM-style query and fetch plan over references, sections of the pilots' program like the others.
  */
object PathPilots:
  def run(resolver: PropertyResolver): Unit =
    PolicyPilot.run(resolver)
    JpqlPilot.run(resolver)
    RefPilot.run(resolver)
