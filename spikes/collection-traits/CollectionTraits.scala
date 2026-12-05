//> using scala 3.9.0

// LoggingBuffer extends mutable.IndexedBuffer, the trait an indexed list property would implement (it adds
// filterInPlace, sortInPlace, mapInPlace and flatMapInPlace to Buffer).
// Evidence E-P1 of docs/ARCHITECTURE.md: which primitive operations the inherited bulk methods of Scala's mutable
// collection traits call. A collection property that extended mutable.Buffer, mutable.Set or mutable.Map would emit one
// event per primitive call, so this log is the event stream such a property would produce.
//
// Run: scala-cli run spikes/collection-traits/CollectionTraits.scala

import scala.collection.mutable

final class LoggingBuffer(init: Int*) extends mutable.IndexedBuffer[Int]:
  private val u   = mutable.ArrayBuffer[Int](init*)
  val log         = mutable.ArrayBuffer.empty[String]
  private def l(s: String) = log += s
  def prepend(elem: Int): this.type                                    = { l(s"prepend($elem)"); u.prepend(elem); this }
  def insert(idx: Int, elem: Int): Unit                                = { l(s"insert($idx,$elem)"); u.insert(idx, elem) }
  def insertAll(idx: Int, elems: IterableOnce[Int]): Unit              = { val s = elems.iterator.toSeq; l(s"insertAll($idx,${s.mkString("[", ",", "]")})"); u.insertAll(idx, s) }
  def remove(idx: Int): Int                                            = { l(s"remove($idx)"); u.remove(idx) }
  def remove(idx: Int, count: Int): Unit                               = { l(s"remove($idx,$count)"); u.remove(idx, count) }
  def addOne(elem: Int): this.type                                     = { l(s"addOne($elem)"); u.addOne(elem); this }
  def clear(): Unit                                                    = { l("clear()"); u.clear() }
  def update(idx: Int, elem: Int): Unit                                = { l(s"update($idx,$elem)"); u.update(idx, elem) }
  def apply(i: Int): Int                                               = u(i)
  def length: Int                                                      = u.length
  def state: String                                                    = u.mkString("[", ",", "]")

final class LoggingSet(init: Int*) extends mutable.Set[Int]:
  private val u   = mutable.LinkedHashSet[Int](init*)
  val log         = mutable.ArrayBuffer.empty[String]
  def addOne(elem: Int): this.type      = { log += s"addOne($elem)"; u.addOne(elem); this }
  def subtractOne(elem: Int): this.type = { log += s"subtractOne($elem)"; u.subtractOne(elem); this }
  def contains(elem: Int): Boolean      = u.contains(elem)
  def iterator: Iterator[Int]           = u.iterator
  def clear(): Unit                     = { log += "clear()"; u.clear() }

final class LoggingMap(init: (String, Int)*) extends mutable.Map[String, Int]:
  private val u   = mutable.LinkedHashMap[String, Int](init*)
  val log         = mutable.ArrayBuffer.empty[String]
  def addOne(kv: (String, Int)): this.type    = { log += s"addOne(${kv._1}->${kv._2})"; u.addOne(kv); this }
  def subtractOne(k: String): this.type       = { log += s"subtractOne($k)"; u.subtractOne(k); this }
  def get(k: String): Option[Int]             = u.get(k)
  def iterator: Iterator[(String, Int)]       = u.iterator

@main def collectionTraits(): Unit =
  def buf(name: String, init: Int*)(op: LoggingBuffer => Any): Unit =
    val b = LoggingBuffer(init*)
    val before = b.state
    op(b)
    println(f"Buffer  $name%-28s $before%-14s -> ${b.state}%-12s calls: ${b.log.mkString(" ")}")
  buf("++= Seq(4,5,6)", 1, 2, 3)(_ ++= Seq(4, 5, 6))
  buf("prependAll(Seq(8,9))", 1, 2, 3)(_.prependAll(Seq(8, 9)))
  buf("-= 2", 1, 2, 3)(_ -= 2)
  buf("--= Seq(1,3)", 1, 2, 3)(_ --= Seq(1, 3))
  buf("filterInPlace(_ % 2 == 0)", 1, 2, 3, 4, 5, 6)(_.filterInPlace(_ % 2 == 0))
  buf("dropInPlace(2)", 1, 2, 3, 4)(_.dropInPlace(2))
  buf("takeInPlace(2)", 1, 2, 3, 4)(_.takeInPlace(2))
  buf("sliceInPlace(1,3)", 1, 2, 3, 4)(_.sliceInPlace(1, 3))
  buf("dropRightInPlace(1)", 1, 2, 3, 4)(_.dropRightInPlace(1))
  buf("padToInPlace(5, 0)", 1, 2)(_.padToInPlace(5, 0))
  buf("trimStart(1)", 1, 2, 3)(_.trimStart(1))
  buf("subtractAll(self)", 1, 2, 3)(b => b.subtractAll(b))
  buf("sortInPlace()", 3, 1, 2)(_.sortInPlace())
  buf("mapInPlace(_ * 10)", 1, 2)(_.mapInPlace(_ * 10))
  buf("flatMapInPlace(x => Seq(x,x))", 1, 2)(_.flatMapInPlace(x => Seq(x, x)))
  buf("addAll(self)", 1, 2)(b => b.addAll(b))
  buf("patchInPlace(1,Seq(7,8,9),1)", 1, 2, 3)(_.patchInPlace(1, Seq(7, 8, 9), 1))

  def set(name: String, init: Int*)(op: LoggingSet => Any): Unit =
    val s = LoggingSet(init*)
    op(s)
    println(f"Set     $name%-28s calls: ${s.log.mkString(" ")}")
  set("++= Seq(3,4)", 1, 2)(_ ++= Seq(3, 4))
  set("add(1) (present)", 1, 2)(_.add(1))
  set("filterInPlace(_ > 1)", 1, 2, 3)(_.filterInPlace(_ > 1))
  set("subtractAll(self)", 1, 2, 3)(s => s.subtractAll(s))
  set("clear()", 1, 2)(_.clear())

  def map(name: String)(op: LoggingMap => Any): Unit =
    val m = LoggingMap("a" -> 1, "b" -> 2)
    op(m)
    println(f"Map     $name%-28s calls: ${m.log.mkString(" ")}")
  map("update(a, 9)")(_.update("a", 9))
  map("put(a, 1) (same value)")(_.put("a", 1))
  map("getOrElseUpdate(c, 3)")(_.getOrElseUpdate("c", 3))
  map("updateWith(a)(_.map(_+1))")(_.updateWith("a")(_.map(_ + 1)))
  map("mapValuesInPlace(_+1)")(_.mapValuesInPlace((_, v) => v + 1))
  map("filterInPlace(_._2 > 1)")(_.filterInPlace((_, v) => v > 1))
  map("clear()")(_.clear())
  map("++= Seq(c->3)")(_ ++= Seq("c" -> 3))
