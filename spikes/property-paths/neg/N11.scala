// Spike E-P51, a mistake the compiler must reject: a predicate built outside a query
package neg

import paths.*
import user.*

object N11:
  val p = (u: User) => u.name.like("x")
