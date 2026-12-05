// Spike E-P51, a mistake the compiler must reject: the parameter passed on to a function
package neg

import paths.*
import user.*

object N8:
  def f = query[User] { u => println(u); select(u) }
