package com.anjunar.scalaee.property.path

import scala.annotation.compileTimeOnly

// The path markers (docs/ARCHITECTURE.md 23.3, 23.4). They are extensions on every type, since the path artifact may
// not name the core's collection properties (Q-P56): each one expands to a call of a method of `PathMarker`, typed as
// the element, key or value type, which a selector or a captured path consumes. Anywhere else the call stays and fails
// to compile (`@compileTimeOnly`, checked after macro expansion).
extension [C](inline c: C)
  /** In a path: each element of a list or set property, or of a collection of the closed table (23.3). */
  transparent inline def each: Any = ${ PathMacros.each[C]('c) }

  /** In a path: each key of a map property, or of a map of the closed table. */
  transparent inline def eachKey: Any = ${ PathMacros.entries[C]('c, true) }

  /** In a path: each value of a map property, or of a map of the closed table. */
  transparent inline def eachValue: Any = ${ PathMacros.entries[C]('c, false) }

/** What the markers expand to. A receiver without elements or entries expands to a marker of its own instead of a
  * failing expansion: the type checker reports a failing transparent extension as "value each is not a member of …",
  * which hides the cause (E-P58); the selector reports it instead.
  */
private[property] object PathMarker:
  @compileTimeOnly("each may only be used inside a property path")
  def element[A](collection: Any): A = throw UnsupportedOperationException("each may only be used inside a property path")

  @compileTimeOnly("eachKey may only be used inside a property path")
  def key[A](map: Any): A = throw UnsupportedOperationException("eachKey may only be used inside a property path")

  @compileTimeOnly("eachValue may only be used inside a property path")
  def value[A](map: Any): A = throw UnsupportedOperationException("eachValue may only be used inside a property path")

  @compileTimeOnly("each applies to list and set properties and to the collections of the closed table (23.3) only")
  def noElements(receiver: Any): Nothing = throw UnsupportedOperationException("each")

  @compileTimeOnly("eachKey and eachValue apply to map properties and to the maps of the closed table (23.3) only")
  def noEntries(receiver: Any): Nothing = throw UnsupportedOperationException("eachKey, eachValue")
