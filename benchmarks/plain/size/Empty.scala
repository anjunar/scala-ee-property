// Q-P20: the baseline of the linked-size probe, a program that prints one line and uses nothing of the core.
object SizeProbe:
  def main(args: Array[String]): Unit = println(s"empty ${args.length}")
