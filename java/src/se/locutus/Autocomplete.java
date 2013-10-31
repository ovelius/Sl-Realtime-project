package se.locutus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.ContentLoader;
import se.locutus.util.Debug;

import com.google.gson.Gson;

public class Autocomplete {

  public static final String URL = "http://sl.se/UI/Additions/GetHafasSuggestions.ashx?tpl=suggest2json&REQ0JourneyStopsS0A=7&REQ0JourneyStopsB=12&js=true&&REQ0JourneyStopsS0G=";
  private HashMap<String,ArrayList<String>> cache = new HashMap<String,ArrayList<String> >();

  public static String toSid(String s) {
    int start = s.indexOf("@L=");
    int stop = s.lastIndexOf("@B=1@");
    return s.substring(start+8,stop);
  }

  @SuppressWarnings({ "rawtypes", "unchecked" })
  public void buildSuggestions(String q, HashMap<String,Object> map, int trafficType) {

    String key = q;
    if( trafficType == 1 ) {
      key = key+"_1";
    }

    if( cache.containsKey(key)) {
      map.put("suggestions", cache.get(key));
      return;
    }

    q = q.replaceAll(" ", "%20").replaceAll("\n", "");

    ContentLoader loader = new ContentLoader();
    String data = loader.loadUrl(URL+q, true, false);

    int start =  data.indexOf("{");
    int stop =  data.lastIndexOf("}");
    data = data.substring(start,stop+1);

    Gson g = new Gson();
    HashMap<String,ArrayList>  m = g.fromJson(data, HashMap.class);
    ArrayList list = m.get("suggestions");

    ArrayList<String> suggestions = new ArrayList<String>();

    for( int i = 0; i< list.size(); i++) {
      Map values = (Map)list.get(i);
      String type = values.get("type").toString();
      String name = values.get("value").toString();
      if( !type.equals("1")) continue;
      StringBuilder b = new StringBuilder();
      b.append("{'name':'"+name+"', ");
      long sid =-1;
      try {
       sid = Long.parseLong( toSid((String)values.get("id")));
      } catch (java.lang.NumberFormatException e) {
        continue;
      }
      b.append("'sid':'"+sid+"',");
      b.append("'type':'"+type+"'}");

      PositionMapping pos = null;
      try {
        pos = PositionQuery.getAndVerifyMapping(sid, values);

      } catch(Exception e) {
        e.printStackTrace();
      }

      if( trafficType == 1 && pos != null) {
        if(pos.hasTrafficType(TrafficTypes.TrafficType.METRO) ||
            !pos.hasTrafficType(TrafficType.METRO_CHECKED)) {
          suggestions.add(b.toString());
        }
      } else {
        suggestions.add(b.toString());
      }


    }
    loader.shutdown();
    cache.put(key, suggestions);
    map.put("suggestions", suggestions);
  }

  @SuppressWarnings({ "rawtypes", "unchecked" })
  public Map<String,Object> getData(long sid) {
    ContentLoader loader = new ContentLoader();
    String data = loader.loadUrl(URL+sid, true, false);
    int start =  data.indexOf("{");
    int stop =  data.lastIndexOf("}");
    data = data.substring(start,stop+1);

    Gson g = new Gson();
    HashMap<String,ArrayList>  m = g.fromJson(data, HashMap.class);
    ArrayList list = m.get("suggestions");
    loader.shutdown();

    if( list.size() > 0)
      return (Map<String,Object>)list.get(0);
    else
      return null;
  }

  @Test
  public void test() {
    /*
    Debug.enable();
    HashMap<String, Object> m = new HashMap<String, Object>();
    buildSuggestions("Kista", m, 3);
    System.err.println(m.toString());
    PositionMapping mapping = new PositionMapping()
    */
  }

}
