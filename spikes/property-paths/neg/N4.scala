// Spike E-P51, a mistake the compiler must reject: a misspelt member
package neg

import paths.*
import user.*

object N4:
  def f = PropertyPath[User](_.nmae)
