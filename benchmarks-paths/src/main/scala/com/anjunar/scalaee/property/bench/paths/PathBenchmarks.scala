package com.anjunar.scalaee.property.bench.paths

import java.util.concurrent.TimeUnit

import scala.compiletime.uninitialized

import org.openjdk.jmh.annotations.*

import com.anjunar.scalaee.property.bench.paths.model.*
import com.anjunar.scalaee.property.path.*
import com.anjunar.scalaee.property.resolution.PropertyResolver
import com.anjunar.scalaee.reflection.TypeToken

// JMH for the budgets of 23.8 (phase 6c, criterion 10), on HotSpot with the conventions of 17.4 (docs/phase1/report.md):
// B-P14, `resolve` of a path equal to one the resolver has resolved, roots `User` and `Box[Int]`, with 3 and 1,000
// paths cached; the deeper root `Box[Map[String, List[Folder]]]`, reported, not budgeted; and a `HashMap.get` with a
// precomputed String key as the baseline. B-P15, building a path of three steps from a selector, and of six, so that
// the allocation per step shows (phase 6 review, F11); for information, a
// path with an element step and a capture evaluation of three paths with its scope.

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class PathResolve:
  /** Paths in the resolver's cache: the three probed ones, and as many `Node.next…name` paths as make up the rest. */
  @Param(Array("3", "1000"))
  var cachedPaths: Int = 0

  var resolver: PropertyResolver                      = uninitialized
  var user: PropertyPath[User, String]                = uninitialized
  var boxInt: PropertyPath[Box[Int], Int]             = uninitialized
  var deep: PropertyPath[Box[Map[String, List[Folder]]], Map[String, List[Folder]]] = uninitialized
  var map: java.util.HashMap[String, String]          = uninitialized
  var key: String                                     = uninitialized

  @Setup def setup(): Unit =
    resolver = PropertyResolver()
    val node = summon[TypeToken[Node]]
    var k    = 0
    while k < cachedPaths - 3 do
      resolver.resolve(PropertyPath.fromSteps(node, (Seq.fill(k)(PathStep.Member("next")) :+ PathStep.Member("name"))*))
      k += 1
    // resolved once; the benchmarks resolve equal paths built separately, so that the cache's equality is measured
    resolver.resolve(PropertyPath[User](_.manager.get.home.get.city))
    resolver.resolve(PropertyPath[Box[Int]](_.value))
    resolver.resolve(PropertyPath[Box[Map[String, List[Folder]]]](_.value))
    user = PropertyPath[User](_.manager.get.home.get.city)
    boxInt = PropertyPath[Box[Int]](_.value)
    deep = PropertyPath[Box[Map[String, List[Folder]]]](_.value)
    map = java.util.HashMap()
    var i = 0
    while i < cachedPaths do { map.put("key" + i, "value"); i += 1 }
    key = new String("key1".toCharArray) // equal to a key in the map, not the same instance; its hash cached once

  @Benchmark def baselineHashMapGet: AnyRef = map.get(key)
  @Benchmark def bp14ResolveUser: AnyRef     = resolver.resolve(user)
  @Benchmark def bp14ResolveBoxInt: AnyRef   = resolver.resolve(boxInt)
  @Benchmark def resolveDeepRoot: AnyRef     = resolver.resolve(deep)

@State(Scope.Thread)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
class PathBuild:
  @Benchmark def bp15BuildThreeSteps: AnyRef        = PropertyPath[User](_.manager.get.home.get.city)
  @Benchmark def bp15BuildSixSteps: AnyRef          = PropertyPath[User](_.manager.get.manager.get.manager.get.manager.get.home.get.city)
  @Benchmark def buildThreeStepsWithElement: AnyRef = PropertyPath[User](_.addresses.each.city)
  /** A DSL evaluation of three paths: one scope, three captured paths, the list that holds them. */
  @Benchmark def captureThreePaths: AnyRef =
    PathCapture.rooted1[User, List[Captured[?]]](u =>
      List(PathCapture.path[String](u.name), PathCapture.path[String](u.home.get.city), PathCapture.path[String](u.addresses.each.city))
    )
