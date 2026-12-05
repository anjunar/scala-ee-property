package com.anjunar.scalaee.property.resolution.jmodel;

import com.anjunar.scalaee.property.Property;

/** A record component holding a property: kind JavaRecordComponent, unstable (12.3). JVM only. */
public record JRecord(Property<String> value) {}
