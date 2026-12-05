package com.anjunar.scalaee.property.resolution.jmodel;

import com.anjunar.scalaee.property.Property;
import com.anjunar.scalaee.property.Property$;
import com.anjunar.scalaee.property.ReadOnlyProperty;

/** Java members holding properties (docs/ARCHITECTURE.md 12.3; phase 3 review, F3, F5, F6, F8). JVM only. */
public class JHolder {
  /** A final field: kind JavaField, stable. */
  public final Property<String> field = Property$.MODULE$.apply("f");

  /** A non-final field: kind JavaField, stable and replaceable (Q-P44). */
  public Property<String> mutableField = Property$.MODULE$.apply("m");

  /** A raw type: Reflection reports Property[?], so the logical property is read-only (Q-P42). */
  @SuppressWarnings("rawtypes")
  public final Property raw = Property$.MODULE$.apply("r");

  private final Property<Integer> count = Property$.MODULE$.apply(Integer.valueOf(0));

  /** A bean getter: kind JavaBean, unstable; the value type is the box Integer, checked (F5). */
  public Property<Integer> getCount() { return count; }

  /** A bean getter that returns a new holder on every read. */
  public ReadOnlyProperty<String> getFresh() { return Property$.MODULE$.apply("fresh"); }
}
