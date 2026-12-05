//> using scala 3.9.0
//> using dep org.openjfx:javafx-base:25.0.5.1,classifier=win
// E-P73: a sub-package named `javafx` of a package that application code imports with a wildcard shadows the root
// package `javafx` in that file. Here the library's bridge package is lib.property.javafx, as 24.2 decided.
package lib.property.javafx

object Bridge:
  def hello: String = "bridge"
