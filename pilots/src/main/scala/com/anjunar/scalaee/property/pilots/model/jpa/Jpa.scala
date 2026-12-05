package com.anjunar.scalaee.property.pilots.model.jpa

// The JPQL pilot's entities (docs/ARCHITECTURE.md 23.6; phase 6c): plain JPA-style classes, as the application's are,
// with `var` members and java.util collections, no properties and no wrappers. Reflection describes them; the engine
// resolves their members as plain (E-P52).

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
  var note: String                              = ""
  var buyer: Person                             = null
  var seller: Person                            = null
  var tags: java.util.Set[Tag]                  = java.util.HashSet()
  var attributes: java.util.Map[String, String] = java.util.HashMap()
  var bids: java.util.List[Bid]                 = java.util.ArrayList()

final class Bid:
  var id: Long               = 0L
  var amount: Long           = 0L
  var bidder: Person         = null
  var commission: Commission = null
