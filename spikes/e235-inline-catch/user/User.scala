package user

object User:
  def a(): Int = lib.B.v1 { 1 }
  def b(): Int = lib.B.v2 { 2 }
  def c(): Int = lib.B.v3 { 3 }
  def d(): Int = lib.B.v4 { 4 }
  def e(): Int = lib.B.v5 { 5 }
  def main(args: Array[String]): Unit = println(a() + b() + c() + d() + e())
