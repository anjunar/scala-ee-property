//> using scala 3.9.0
//> using dep org.openjfx:javafx-base:25.0.5.1,classifier=win
// E-P73: the same with the bridge package named `fx`: nothing is shadowed.
package lib.property.fx

object Bridge:
  def hello: String = "bridge"
