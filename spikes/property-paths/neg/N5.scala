// Spike E-P51, a mistake the compiler must reject: a method call instead of a member
package neg

import paths.*
import user.*

object N5:
  def f = PropertyPath[User](_.name.get.substring(1))
