package com.anjunar.scalaee.property.policy

import com.anjunar.scalaee.property.resolution.LogicalProperty

/** A managed setting (docs/policy/ARCHITECTURE.md 8.1): the name under which an owner's decision is stored, and what
  * applies until he decides. `public` says two things, as the application's `defaultVisibleForAll` does: it is the
  * default, and it is how far "everyone" reaches; for a public setting everyone includes anonymous callers, for the
  * others it means every caller with a principal (8.2). A setting is declared once, as a value, and named in the grants
  * that use it; its name is stored data, and two settings with one name fail the build (5.7).
  */
final class Managed(val name: String, val public: Boolean = false):
  require(name.nonEmpty, "[scala-ee-property-policy] a managed setting needs a name")

  override def toString: String = if public then s"Managed($name, public)" else s"Managed($name)"

/** An owner's decision for one setting (8.1): everyone, or the principals listed. The browser's three choices are
  * `Sharing(false, Set())` (only me), `Sharing(true, …)` (everyone) and `Sharing(false, users)` (selected users). No
  * stored sharing means the owner has not decided.
  */
final case class Sharing[K](everyone: Boolean, principals: Set[K])

/** The question of the fact `sharing`: an owner and the name of a setting (8.1). */
final case class SharingKey[K](owner: K, setting: String)

/** A way to a setting, present in a description where the caller may change it: he is the object's owner and the
  * property's read rule names the setting (8.4, 10).
  */
final case class SettingRef(owner: Any, setting: Managed)

/** One property of a description (10): the caller's decisions for the object's state, and the setting he may change. */
final case class PropertyAccess(property: LogicalProperty[?], read: Boolean, write: Boolean, setting: Option[SettingRef])
