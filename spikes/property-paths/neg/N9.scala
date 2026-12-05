// Spike E-P51, a mistake the compiler must reject: a selector whose path does not start at its parameter
package neg

import paths.*
import user.*

object N9:
  val other = User()
  def f = PropertyPath[User](_ => other.name)
