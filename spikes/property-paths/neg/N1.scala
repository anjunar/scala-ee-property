// Spike E-P51, a mistake the compiler must reject: reading a value through the entity parameter
package neg

import paths.*
import user.*

object N1:
  def f = policy[User] { u => println(u.name.get) }
