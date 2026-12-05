package com.anjunar.scalaee.property.resolution

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.path.HolderNames

/** The path artifact names the core's holder types without depending on the core (Q-P56); the engine, which sees both,
  * checks the names against the core's classes, and its closed table of collections against the selector's (R-P17).
  */
class HolderNamesSuite extends munit.FunSuite:
  test("the path artifact's names of the core's holders are the core's classes") {
    assertEquals(HolderNames.scalars, Set(classOf[ReadOnlyProperty[?]].getName, classOf[Property[?]].getName))
    assertEquals(HolderNames.seqHolders, Set(classOf[ReadOnlyListProperty[?]].getName, classOf[ListProperty[?]].getName,
      classOf[ReadOnlySetProperty[?]].getName, classOf[SetProperty[?]].getName))
    assertEquals(HolderNames.mapHolders, Set(classOf[ReadOnlyMapProperty[?, ?]].getName, classOf[MapProperty[?, ?]].getName))
  }

  test("the selector and the resolver have the same closed table of collections (23.3)") {
    def symbols(names: Set[String]) = names.map(_.replace('.', '/') + "#")
    assertEquals(symbols(HolderNames.seqs), PathResolution.collections)
    assertEquals(symbols(HolderNames.maps), PathResolution.maps)
  }
