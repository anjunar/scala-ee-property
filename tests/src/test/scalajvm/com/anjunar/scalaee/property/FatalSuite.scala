package com.anjunar.scalaee.property

import com.anjunar.scalaee.property.internal.Context

/** Fatal errors raised by the engine itself (8.7), JVM only: a `StackOverflowError` while a collection operation marks a
  * deep chain of hot derived values. The context must be reset, as for a scalar write, so that later writes on the
  * thread are delivered (5.2, L-P1). On Scala.js a stack overflow is an ordinary exception (15.3).
  */
class FatalSuite extends munit.FunSuite:

  /** Runs `body` on a thread with a small stack, so that the chain below overflows it whatever the JIT does. */
  private def onSmallStack[A](body: => A): A =
    var result: Any        = null
    var failure: Throwable = null
    val t = new Thread(null, () => try result = body catch case e: Throwable => failure = e, "fatal-suite", 256 * 1024L)
    t.start()
    t.join()
    if failure != null then throw failure
    result.asInstanceOf[A]

  /** A chain of `n` hot derived values over `head`, built one link at a time (no deep recursion while building). */
  private def chain(head: ReadOnlyProperty[Int], n: Int): Unit =
    head.onInvalidate(() => ())
    var prev = head
    var i    = 0
    while i < n do
      val p = prev
      val c = computed(p() + 0)
      c.onInvalidate(() => ())
      prev = c
      i += 1

  /** Writes once through the chain, expects the overflow, and reports the context and a later write's delivery. */
  private def overflowThenWrite(write: () => Unit): (Boolean, Boolean, Boolean) =
    val overflowed =
      try
        write()
        false
      catch case _: StackOverflowError => true
    val ctx    = Context.current
    val idle   = ctx.isIdle
    val q      = Property(0)
    var called = false
    q.onChange((_, _) => called = true)
    q.set(1)
    (overflowed, idle, called)

  for kind <- Seq("scalar", "list", "set", "map") do
    test(s"a StackOverflowError while marking from a $kind write resets the context (8.7, L-P1)") {
      val (overflowed, idle, called) = onSmallStack {
        val scalar = Property(0)
        val list   = ListProperty[Int]()
        val set    = SetProperty[Int]()
        val map    = MapProperty[Int, Int]()
        val head: ReadOnlyProperty[Int] = kind match
          case "scalar" => computed(scalar())
          case "list"   => computed(list().size)
          case "set"    => computed(set().size)
          case _        => computed(map().size)
        chain(head, 50000)
        overflowThenWrite { () =>
          kind match
            case "scalar" => scalar.set(1)
            case "list"   => list.add(1)
            case "set"    => set.add(1)
            case _        => map.put(1, 1)
        }
      }
      assert(overflowed, "the write overflowed the stack")
      assert(idle, "the context is empty after the fatal error")
      assert(called, "a later write on the thread is delivered")
    }
