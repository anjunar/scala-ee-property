import scala.collection.mutable.ArrayBuffer

/** Model for Q-P38. An unbind after failure publishes the retained value with a new version. */
@main def unbindRecovery(): Unit =
  var current = 0
  var version = 0
  var failed = false
  val events = Vector.fill(2)(ArrayBuffer.empty[(Int, Int)])
  val baselines = Array.fill(2)(0)
  var deliveredVersion = 0

  def publish(value: Int): Unit =
    current = value
    version += 1

  publish(1) // the bound target validates a new good value in a batch
  version += 1 // a later source read fails, leaving the last good value intact
  failed = true
  val cachedFailureVersion = version

  def unbind(): Unit =
    if failed then
      failed = false
      publish(current)

  unbind()
  assert(!failed && version > cachedFailureVersion)

  val deliveries = ArrayBuffer.empty[Int]
  while deliveredVersion < version do
    val endVersion = version
    val endValue = current
    deliveries += endVersion
    for i <- events.indices do
      if baselines(i) != endValue then
        events(i) += ((baselines(i), endValue))
        baselines(i) = endValue
        if i == 0 && endValue == 1 then publish(2)
    deliveredVersion = endVersion

  assert(events.forall(_.toVector == Vector((0, 1), (1, 2))), "G1: contiguous events")
  assert(baselines.forall(_ == current), "G2: current at the end")
  assert(deliveries.toVector == Vector(3, 4), "G3: repeats require a new version")
  println("Q-P38: clearing a cached failure advances the version; G1, G2, G3 pass")
