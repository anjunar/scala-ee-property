// Spike E-P51, a mistake the compiler must reject: an expression in a selector
package neg

import paths.*
import user.*

object N10:
  def f = PropertyPath[User](u => if u.active.get then u.name else u.email)
