// Spike E-P51, a mistake the compiler must reject: a path-only step outside a path
package neg

import paths.*
import user.*

object N12:
  def f(u: User): Address = u.addresses.each
