// Spike E-P51, a mistake the compiler must reject: a path of another entity in a policy
package neg

import paths.*
import user.*

object N6:
  def f = policy[User] { u => List(Address()).foreach(a => readable(a.street)) }
