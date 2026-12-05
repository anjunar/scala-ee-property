package probe.jmodel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Java members with wildcard and raw types, as JPA-style Java entities have them. */
public class JWild {
  private final List<JBase> items = new ArrayList<>();

  public List<? extends JBase> getItems() { return items; }
  @SuppressWarnings("rawtypes")
  public List getRaw() { return items; }
  public Map<String, ? extends JBase> getByName() { return new HashMap<String, JBase>(); }
  public JBase getOne() { return new JBase(); }
}
