package com.anjunar.scalaee.property.resolution

import java.util.concurrent.{CountDownLatch, CyclicBarrier}

import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.model.Person
import com.anjunar.scalaee.property.resolution.model.paths.User

/** A resolver may be shared between threads (12.4): threads resolving the same class at once all get one model. */
class ConcurrentResolutionSuite extends munit.FunSuite:

  test("threads resolving one class at once get the same model (12.4, caching and threads)") {
    for _ <- 1 to 20 do
      val resolver = PropertyResolver()
      val n        = 8
      val barrier  = new CyclicBarrier(n)
      val done     = new CountDownLatch(n)
      val results  = new Array[AnyRef](n)
      val failures = new java.util.concurrent.ConcurrentLinkedQueue[Throwable]()
      for i <- 0 until n do
        val t = new Thread(() =>
          try
            barrier.await()
            results(i) = resolver.resolve[Person]
          catch case e: Throwable => { failures.add(e); () }
          finally done.countDown()
        )
        t.start()
      done.await()
      assert(failures.isEmpty, failures)
      assert(results.forall(_ eq results(0)))
  }

  test("threads resolving the same paths at once get one resolved path per path (23.3, caching; phase 6 review, F17)") {
    val paths = Seq[PropertyPath[User, ?]](PropertyPath[User](_.name), PropertyPath[User](_.addresses.each.city),
      PropertyPath[User](_.manager.get.home.get.street), PropertyPath[User](_.quotas.eachValue.city),
      PropertyPath[User](_.billing.get.city), PropertyPath.root[User])
    for _ <- 1 to 200 do
      val resolver = PropertyResolver()
      val n        = 8
      val barrier  = new CyclicBarrier(n)
      val done     = new CountDownLatch(n)
      val results  = Array.ofDim[AnyRef](n, paths.size)
      val failures = new java.util.concurrent.ConcurrentLinkedQueue[Throwable]()
      for i <- 0 until n do
        val t = new Thread(() =>
          try
            barrier.await()
            for j <- paths.indices do results(i)(j) = resolver.resolve(paths((i + j) % paths.size))
          catch case e: Throwable => { failures.add(e); () }
          finally done.countDown()
        )
        t.start()
      done.await()
      assert(failures.isEmpty, failures)
      for j <- paths.indices do
        val first = resolver.resolve(paths(j))
        for i <- 0 until n do assert(results(i)((j - i + 2 * paths.size) % paths.size) eq first)
  }
