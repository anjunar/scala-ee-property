package probe.jmodel;

/** A record with a component named like a getter, a method that is no component, and a getter that is no component. */
public record JRec(String value, String getLabel) {
  public String shout() { return value.toUpperCase(); }
  public String getUpper() { return value.toUpperCase(); }
}
