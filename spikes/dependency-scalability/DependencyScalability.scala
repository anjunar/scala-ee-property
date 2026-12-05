
package com.anjunar.scalaee.property

@main def phase1ScalabilityProbe(): Unit =
  val count = 10000
  val source = Property(0)
  val chain = new Array[ReadOnlyProperty[Int]](count)
  chain(0) = computed { source() }
  var i = 1
  while i < count do
    val previous = chain(i - 1)
    chain(i) = computed { previous() + 1 }
    i += 1
  val all = computed {
    var total = 0
    var index = 0
    while index < count do
      total += chain(index)()
      index += 1
    total
  }

  val main = all.onChange((_, _) => ())
  assert(all.get == count * (count - 1) / 2)
  val tail = chain.last.onChange((_, _) => ())
  val beforeClose = System.nanoTime()
  main.close()
  val closeMillis = (System.nanoTime() - beforeClose) / 1000000.0
  assert(chain.forall(_.node.hot))
  tail.close()
  assert(!chain.exists(_.node.hot))
  assert(source.node.dependentCount == 0)
  println(f"shared close over $count nodes: $closeMillis%.2f ms; retained chain and final teardown correct")

  val items = Array.fill(count)(Property(1))
  val reverse = Property(false)
  val aggregate = computed {
    val backwards = reverse()
    var total = 0
    var index = 0
    while index < count do
      total += items(if backwards then count - index - 1 else index)()
      index += 1
    total
  }
  val beforeFirst = System.nanoTime()
  val first = aggregate.onChange((_, _) => ())
  val firstMillis = (System.nanoTime() - beforeFirst) / 1000000.0
  val beforeReverse = System.nanoTime()
  reverse.set(true)
  val reverseMillis = (System.nanoTime() - beforeReverse) / 1000000.0
  assert(aggregate.get == count)
  first.close()
  assert(items.forall(_.node.dependentCount == 0))
  println(f"fan-in with $count dependencies: first $firstMillis%.2f ms, reordered $reverseMillis%.2f ms")
