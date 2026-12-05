package com.anjunar.scalaee.property.pilots

/** The section and expectation lines of the pilots' program, shared by the pilots of phase 6. */
object Sections:
  def section(name: String)(body: => Unit): Unit =
    println(s"=== $name")
    try body
    catch case t: Throwable => println(s"FAIL unexpected ${t.getClass.getName}: ${t.getMessage}")

  def expect(label: String, ok: Boolean): Unit = println(s"${if ok then "ok  " else "FAIL"} $label")

  /** What `body` returns, or the exception it throws, by its simple class name and message. */
  def attempt(label: String)(body: => Any): Unit =
    try println(s"$label -> ${body}")
    catch case t: Throwable => println(s"$label threw ${t.getClass.getSimpleName}: ${t.getMessage}")
