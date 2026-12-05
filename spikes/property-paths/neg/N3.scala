// Spike E-P51, a mistake the compiler must reject: a value of the wrong type (invariant operators)
package neg

import paths.*
import user.*

object N3:
  def f = query[User] { u => select(u).where(u.status === 5) }
