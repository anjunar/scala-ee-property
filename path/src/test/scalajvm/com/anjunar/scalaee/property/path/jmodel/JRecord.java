package com.anjunar.scalaee.property.path.jmodel;

/** A record: its accessors name its components (12.3), a component named like a getter included; its other methods
  * are no properties, getter-like names included (phase 6 review, F5). JVM only.
  */
public record JRecord(String value, JAddress address, String getLabel) {
  /** Not a property: a method of the record that is no component. */
  public String shout() { return value.toUpperCase(); }

  /** Not a property: a getter-like method of the record that is no component. */
  public String getUpper() { return value.toUpperCase(); }
}
