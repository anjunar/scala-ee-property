package probe.jmodel;

/** A Java bean used as a base class of a Scala entity, and on its own. */
public class JBase {
  private String name = "";
  public String title = "t";

  public String getName() { return name; }
  public String getname() { return name; }
  public String get() { return name; }
  public boolean isActive() { return true; }
  /** A field and a getter of the same property name. */
  public String getTitle() { return title; }
  /** Two accessors of one property name with different types. */
  public boolean isFlag() { return true; }
  public String getFlag() { return "f"; }
}
