package com.anjunar.scalaee.property

import java.lang.ref.WeakReference

/** Leak tests of 17.4 and 21 (phase 1, item 3), JVM only: what the program drops becomes unreachable while the sources
  * stay reachable. Weak references are used by this test only (L-P4).
  */
class LeakSuite extends munit.FunSuite:

  /** Collects until `ref` is cleared or the attempts run out. */
  private def collected(ref: WeakReference[?]): Boolean =
    var i = 0
    while ref.get != null && i < 50 do
      System.gc()
      val garbage = new Array[Byte](1 << 20)
      garbage(0) = 1
      Thread.sleep(10)
      i += 1
    ref.get == null

  // Each case builds its objects in a method of its own, so that no local of the test method keeps them reachable.
  private def coldComputed(p: Property[Int]): WeakReference[AnyRef] =
    val c = computed { p() + 1 }
    assertEquals(c.get, 2)
    p.set(2)
    assertEquals(c.get, 3)
    WeakReference[AnyRef](c)

  test("a cold computed value is unreachable once the program drops it (L-P2, 21.3)") {
    val p   = Property(1)
    val ref = coldComputed(p)
    assert(collected(ref), "the cold computed value is still reachable")
    p.set(3)
    assertEquals(p.node.dependentCount, 0)
  }

  private def unobservedBound(source: Property[Int]): WeakReference[AnyRef] =
    val target = Property(0)
    target.bind(source)
    assertEquals(target.get, 1)
    source.set(2)
    assertEquals(target.get, 2)
    WeakReference[AnyRef](target) // never unbound

  test("an unobserved bound property is unreachable once the program drops it, without unbind (9.1, 21.3)") {
    val source = Property(1)
    val ref    = unobservedBound(source)
    assert(collected(ref), "the bound property is still reachable")
    assertEquals(source.node.dependentCount, 0)
  }

  private def hotThenCold(p: Property[Int]): WeakReference[AnyRef] =
    val c1 = computed { p() + 1 }
    val c2 = computed { c1() * 2 }
    val s  = c2.onChange((_, _) => ())
    p.set(5)
    s.close()
    WeakReference[AnyRef](c1)

  test("a chain that was hot and became cold is unreachable once dropped (5.3, L-P2)") {
    val p   = Property(1)
    val ref = hotThenCold(p)
    assert(collected(ref), "the formerly hot computed value is still reachable")
    assertEquals(p.node.dependentCount, 0)
  }

  private def closedListener(p: Property[Int]): WeakReference[AnyRef] =
    // A capturing lambda: a non-capturing one is a constant of its call site on HotSpot and never collected.
    val captured                     = new Object
    val listener: (Int, Int) => Unit = (_, _) => captured.hashCode()
    val s                            = p.onChange(listener)
    p.set(p.get + 1)
    s.close()
    WeakReference[AnyRef](listener)

  test("a closed listener is unreachable from its property (L-P3, 8.8)") {
    val p   = Property(1)
    val ref = closedListener(p)
    assert(collected(ref), "the closed listener is still reachable")
    assertEquals(p.node.records, null)
  }

  private def closedBidirectional(a: Property[Int]): WeakReference[AnyRef] =
    val b = Property(0)
    val s = a.bindBidirectional(b)
    a.set(3)
    assertEquals(b.get, 3)
    s.close()
    WeakReference[AnyRef](b)

  test("a partner of a closed bidirectional binding is unreachable once dropped (9.2)") {
    val a   = Property(1)
    val ref = closedBidirectional(a)
    assert(collected(ref), "the former partner is still reachable")
  }

  private def removedElement(list: ListProperty[AnyRef], set: SetProperty[AnyRef], map: MapProperty[Int, AnyRef]): WeakReference[AnyRef] =
    val element = new Array[Byte](1 << 16)
    list.add(element)
    set.add(element)
    map.put(1, element)
    list.removeAt(list.size - 1)
    set.remove(element)
    map.remove(1)
    WeakReference[AnyRef](element)

  test("an element removed from observed collections is unreachable once delivered: the log is trimmed (5.9, 17.4)") {
    val list   = ListProperty[AnyRef]()
    val set    = SetProperty[AnyRef]()
    val map    = MapProperty[Int, AnyRef]()
    var events = 0
    list.onChange(_ => events += 1)
    set.onChange(_ => events += 1)
    map.onChange(_ => events += 1)
    val ref = removedElement(list, set, map)
    assertEquals(events, 6)
    assert(collected(ref), "a removed element is still reachable")
  }

  test("the propagation context holds nothing between operations (L-P1)") {
    val p = Property(0)
    p.onChange((_, _) => throw IllegalStateException("x"))
    intercept[IllegalStateException](p.set(1))
    assert(internal.Context.current.isIdle)
  }
