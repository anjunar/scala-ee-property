//> using scala 3.9.0
//> using dep org.openjfx:javafx-base:25.0.5.1,classifier=win

// E-P74: does one change of JavaFX's ObservableListBase represent a sequence of steps correctly? Each case starts from
// a list, applies steps to an ObservableListBase step by step (the list changes first, then its change builder is
// told, as JavaFX requires), inside one beginChange ... endChange, and applies the fired change to a copy of the old
// list the way a ListChangeListener does (permutation first, then removals and additions in order). Needs
// javafx-base only, no toolkit. Run: scala-cli run spikes/javafx-change-builder --server=false

import java.util.ArrayList

import javafx.collections.{ListChangeListener, ObservableListBase}

enum Step:
  case Add(at: Int, es: List[String])
  case Remove(at: Int, n: Int)
  case Replace(at: Int, es: List[String])
  case Permute(from: Int, perm: List[Int]) // the element at from + i goes to from + perm(i)

final class Mirror(initial: List[String]) extends ObservableListBase[String]:
  val elements = new ArrayList[String]()
  initial.foreach(elements.add)
  def get(i: Int): String = elements.get(i)
  def size(): Int         = elements.size

  def run(steps: List[Step]): Unit =
    beginChange()
    try steps.foreach(step)
    finally endChange()

  private def step(s: Step): Unit = s match
    case Step.Add(at, es) =>
      es.zipWithIndex.foreach((e, i) => elements.add(at + i, e))
      nextAdd(at, at + es.size)
    case Step.Remove(at, n) =>
      val r       = elements.subList(at, at + n)
      val removed = new ArrayList[String](r)
      r.clear()
      nextRemove(at, removed)
    case Step.Replace(at, es) =>
      val removed = new ArrayList[String]()
      es.zipWithIndex.foreach((e, i) => removed.add(elements.set(at + i, e)))
      nextReplace(at, at + es.size, removed)
    case Step.Permute(from, perm) =>
      val old = new ArrayList[String](elements.subList(from, from + perm.size))
      val p   = perm.map(from + _).toArray
      p.zipWithIndex.foreach((to, i) => elements.set(to, old.get(i)))
      nextPermutation(from, from + perm.size, p)

def render(c: ListChangeListener.Change[? <: String]): String =
  val parts = collection.mutable.ArrayBuffer.empty[String]
  while c.next() do
    if c.wasPermutated then parts += s"permuted ${c.getFrom}..${c.getTo} to " + (c.getFrom until c.getTo).map(c.getPermutation).mkString("[", ",", "]")
    else
      val b = new StringBuilder(s"at ${c.getFrom}")
      if c.wasRemoved then b ++= s" removed ${c.getRemoved}"
      if c.wasAdded then b ++= s" added ${c.getAddedSubList}"
      parts += b.toString
  c.reset()
  parts.mkString("{", "; ", "}")

def applyTo(target: java.util.List[String], c: ListChangeListener.Change[? <: String]): Unit =
  while c.next() do
    if c.wasPermutated then
      val old = new ArrayList[String](target.subList(c.getFrom, c.getTo))
      (c.getFrom until c.getTo).foreach(i => target.set(c.getPermutation(i), old.get(i - c.getFrom)))
    else
      if c.wasRemoved then target.subList(c.getFrom, c.getFrom + c.getRemovedSize).clear()
      if c.wasAdded then target.addAll(c.getFrom, c.getAddedSubList)
  c.reset()

def check(name: String, initial: List[String], steps: List[Step]): Unit =
  val m    = Mirror(initial)
  val copy = new ArrayList[String]()
  initial.foreach(copy.add)
  var fired = 0
  m.addListener(new ListChangeListener[String]:
    def onChanged(c: ListChangeListener.Change[? <: String]): Unit =
      fired += 1
      println(s"  change ${render(c)}")
      try applyTo(copy, c)
      catch case e: Exception => println(s"  applying it to a copy of the old list throws $e")
  )
  println(s"$name: ${initial.mkString("[", ", ", "]")} with ${steps.mkString(", ")}")
  try
    m.run(steps)
    println(s"  list ${m.elements}; copy from the change $copy; ${if copy == m.elements then "EQUAL" else "DIFFERENT"}; $fired change(s)")
  catch case e: Exception => println(s"  the change builder throws $e")

/** The same steps, each in a change of its own. */
def checkOnePerStep(name: String, initial: List[String], steps: List[Step]): Unit =
  val m    = Mirror(initial)
  val copy = new ArrayList[String]()
  initial.foreach(copy.add)
  m.addListener(new ListChangeListener[String]:
    def onChanged(c: ListChangeListener.Change[? <: String]): Unit =
      try applyTo(copy, c)
      catch case e: Exception => println(s"  applying it to a copy of the old list throws $e")
  )
  println(s"$name: the steps of ${name.take(1)}, each in a change of its own")
  try
    steps.foreach(s => m.run(List(s)))
    println(s"  list ${m.elements}; copy from the changes $copy; ${if copy == m.elements then "EQUAL" else "DIFFERENT"}")
  catch case e: Exception => println(s"  the change builder throws $e")

val stepsA = List(Step.Add(3, List("x", "y")), Step.Permute(0, List(3, 1, 4, 0, 2)), Step.Remove(3, 1))
val stepsB = List(Step.Add(1, List("x")), Step.Add(3, List("y")), Step.Remove(1, 1))

@main def changeBuilder(): Unit =
  Thread.currentThread().setUncaughtExceptionHandler((_, e) => println(s"  uncaught $e"))
  // A: a permutation that follows an addition of two elements and separates them: the builder rebuilds its
  // sub-changes, and the one for the second added element has no list of removed elements (removed = null); a
  // removal right after it throws.
  check("A: an addition, a permutation that separates the added elements, then a removal", List("a", "b", "c"), stepsA)
  check("A0: one added element, a permutation, then a removal", List("a", "b", "c"),
    List(Step.Add(2, List("c")), Step.Permute(0, List(1, 0, 2)), Step.Remove(1, 1)))
  // B: a removal of an element added earlier in the same change empties that sub-change, which the builder drops
  // without shifting the sub-changes after it.
  check("B: two additions, then the removal of the first added element", List("a", "b", "c"), stepsB)
  // As the bridge's property test (javafx-tests, ListMirrorPropertySuite) found it: ListMirror's calls for the steps
  // Moved(1,2), Inserted(4,[3]), Inserted(5,[12]), Removed(0,[3,5,10]), Moved(0,2) of one delivery.
  check("B2: the delivery the property test found",
    List("3", "10", "5", "7"),
    List(Step.Remove(1, 1), Step.Add(2, List("10")), Step.Add(4, List("3")), Step.Add(5, List("12")),
      Step.Remove(0, 3), Step.Remove(0, 1), Step.Add(2, List("7"))))
  // Controls: the shapes JavaFX's builder handles, and the same steps one change per step.
  check("C: a permutation, then an addition and a removal",
    List("b", "a", "c"),
    List(Step.Permute(0, List(1, 0, 2)), Step.Add(3, List("d")), Step.Remove(0, 1)))
  check("D: an addition, then a permutation",
    List("b", "a"),
    List(Step.Add(2, List("c")), Step.Permute(0, List(1, 0, 2))))
  checkOnePerStep("A1", List("a", "b", "c"), stepsA)
  checkOnePerStep("B1", List("a", "b", "c"), stepsB)
