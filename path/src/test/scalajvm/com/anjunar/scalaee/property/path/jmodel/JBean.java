package com.anjunar.scalaee.property.path.jmodel;

/** Java members as Reflection names them (12.3): bean getters, a field; and methods that are not getters. JVM only. */
public class JBean {
  /** A public field: the property is named as the field. */
  public String field = "";

  private String name = "";
  private boolean active;
  private String url = "";
  private final JAddress home = new JAddress();

  /** getName gives name. */
  public String getName() { return name; }

  /** isActive gives active, for a boolean result only. */
  public boolean isActive() { return active; }

  /** getURL gives URL, as java.beans.Introspector.decapitalize. */
  public String getURL() { return url; }

  public JAddress getHome() { return home; }

  /** Not a getter: no get or is prefix. */
  public int size() { return 0; }

  /** Not a getter: no result. */
  public void getNothing() {}

  /** Not a getter: is with a boxed Boolean result. */
  public Boolean isBoxed() { return Boolean.TRUE; }

  /** isFlag and getFlag: Reflection reads the property flag through isFlag (phase 6 review, F5). */
  public boolean isFlag() { return true; }

  public String getFlag() { return "flag"; }
}
