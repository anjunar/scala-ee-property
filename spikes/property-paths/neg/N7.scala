// Spike E-P51, a mistake the compiler must reject: a value of the entity inside an operator argument
package neg

import paths.*
import user.*

object N7:
  def f = query[User] { u => select(u).where(u.name.like("%" + u.nick)) }
