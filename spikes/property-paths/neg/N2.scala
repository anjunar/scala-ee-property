// Spike E-P51, a mistake the compiler must reject: a path held in a local value
package neg

import paths.*
import user.*

object N2:
  def f = policy[User] { u => val n = u.name; readable(n) }
