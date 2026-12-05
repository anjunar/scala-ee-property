package queries

// Plain JPA-style entities, as in the JPQL pilot (pilots/.../model/jpa/Jpa.scala).
enum CommissionStatus:
  case Open, Closed, Cancelled

final class Person:
  var id: Long        = 0L
  var name: String    = ""
  var email: String   = ""
  var manager: Person = null

final class Tag:
  var id: Long      = 0L
  var label: String = ""

final class Commission:
  var id: Long                                  = 0L
  var title: String                             = ""
  var status: CommissionStatus                  = CommissionStatus.Open
  var price: Long                               = 0L
  var buyer: Person                             = null
  var seller: Person                            = null
  var tags: java.util.Set[Tag]                  = java.util.HashSet()
  var attributes: java.util.Map[String, String] = java.util.HashMap()
