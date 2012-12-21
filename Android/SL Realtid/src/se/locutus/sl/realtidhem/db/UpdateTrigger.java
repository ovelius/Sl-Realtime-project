package se.locutus.sl.realtidhem.db;

import java.util.Collections;
import java.util.HashMap;

public class UpdateTrigger {

  //public static final HashMap<String, Integer> actionNames;
   /*static {
      HashMap<Integer, String> aMap = ....;
      aMap.put(1, "one");
      aMap.put(2, "two");
      actionNames = Collections.unmodifiableMap(aMap);
  }*/

  public int id;
  public String actionName;
  public float delay;
  public float updated;
}
