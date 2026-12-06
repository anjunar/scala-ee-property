package com.anjunar.scalaee.property.policy.tests

import com.anjunar.scalaee.property.policy.testkit.*

/** The conformance kit of docs/policy/ARCHITECTURE.md 9.5 on the JVM and on Node.js: it passes against the reference
  * interpreter, and it finds adapters that are wrong on purpose, in their translation and in their store.
  */
class KitSuite extends munit.FunSuite:
  test("9.5: the kit passes against the reference interpreter, with exact and strict conditions among its cases") {
    val r = PolicyKit.check(InterpreterAdapter())
    assert(r.passed, r.summary(10))
    assertEquals(r.seeds, 30)
    assert(r.exact > 0 && r.strict > 0 && r.rows > 10000, r.summary())
  }

  test("9.5: the kit finds an adapter whose translation of Shared is wrong, and one whose store loses sharings") {
    for (name, adapter) <- Seq("ignores everyone" -> WrongAdapters.ignoresEveryone, "ignores public" -> WrongAdapters.ignoresPublic,
                               "loses empty sharings" -> WrongAdapters.losesEmpty) do
      val r = PolicyKit.check(adapter)
      assert(!r.passed, s"$name: ${r.summary()}")
  }

  test("9.5: the kit's worlds are the same for a seed") {
    assertEquals(KitWorlds.generate(3).members.map(_.id.get), KitWorlds.generate(3).members.map(_.id.get))
    assertEquals(KitWorlds.generate(3).sharings, KitWorlds.generate(3).sharings)
  }
