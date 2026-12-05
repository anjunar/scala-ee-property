import com.anjunar.scalaee.property.*

// Q-P20: the same program using every public operation of the phase-1 core once; the difference of the two linked
// sizes (fullLinkJS) is the core's share. Linked with: scala-cli --power package -S 3.9.0 core/src/main/scala
// benchmarks/plain/size/WithCore.scala --js --js-version 1.23.0 --js-mode release -o target/size-core.js -f (and
// Empty.scala alone, without the core). Results: docs/evidence/E-P19-size-probe.txt.
object SizeProbe:
  def main(args: Array[String]): Unit =
    val p    = Property(args.length)
    val q    = Property(0, Equality.never)
    val r    = Property(Option.empty[Int], Equality.reference)
    val c    = computed { p() + q() }
    val c2   = computedWith(Equality.natural)(c() * 2)
    val m    = c.map(_ + 1)
    val subs = Subscriptions()
    subs += c.onChange((o, n) => println(s"$o -> $n"))
    subs += m.observe(v => println(v))
    subs += c2.onInvalidate(() => println("invalid"))
    subs += Subscription.onClose(println("closed"))
    val t = Property(0)
    subs += t.bind(c)
    val u = Property("")
    subs += u.bindBidirectional(q, _.length, _.toString)
    val w = Property(0)
    subs += w.bindBidirectional(p)
    Property.batch {
      p.set(1)
      q.modify(_ + 1)
      r.set(Some(1))
    }
    subs.skipPending()
    t.unbind()
    try p.set(2)
    catch case e: PropertyException => println(e.getMessage)
    println(s"${t.isBound} ${Subscription.empty.isClosed}")
    subs -= Subscription.empty
    subs.close()
