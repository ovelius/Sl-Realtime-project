package se.locutus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.ContentLoader;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;

import com.google.gson.Gson;
import com.google.inject.Inject;

public class Autocomplete {

  public static final String URL = "http://sl.se/api/TypeAhead/Find/";
  private final HashMap<String, List<String>> cache = new HashMap<String, List<String> >();

  @Inject 
  private PositionQuery positionQuery;

  @Inject
  public Autocomplete() {}

  public static String toSid(String s) {
    int start = s.indexOf("@S=");
    int stop = s.lastIndexOf("@");
    return s.substring(start+3,stop);
  }

  private List<String> extractFromData(String data, int trafficType) {
    List<String> suggestions = new ArrayList<String>();
    try {
      Gson g = new Gson();
      HashMap<String,ArrayList> m = g.fromJson(data, HashMap.class);
      ArrayList list = m.get("data");

      for( int i = 0; i< list.size(); i++) {
        Map values = (Map)list.get(i);
        String type = values.get("Type").toString();
        String name = values.get("Name").toString();
        if( !type.equals("station")) continue;
        StringBuilder b = new StringBuilder();
        b.append("{'name':'"+name+"', ");
        long sid =-1;
        try {
         sid = Long.parseLong( toSid((String)values.get("id")));
        } catch (java.lang.NumberFormatException e) {
          Statistics.report("errorExtractingSidFromSl");
          continue;
        }
        b.append("'sid':'"+sid+"',");
        b.append("'type':'"+type+"'}");

        PositionMapping pos = null;
        try {
          pos = positionQuery.getAndVerifyMapping(sid, values);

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

    } catch (Exception e) {
      e.printStackTrace();
    }
    return suggestions;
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

    List<String> suggestions = extractFromData(data, trafficType);
    loader.shutdown();

    if (suggestions.isEmpty()) {
      suggestions = loadFromGetSiteFallBack(q, trafficType);
    }
    if (suggestions.isEmpty()) {
      Statistics.report("emptySuggestionsFromSl");
      suggestions = loadFromDbFallBack(q, trafficType);
    }
    if (!suggestions.isEmpty()) {
      Statistics.report("emptySuggestionsFromSlLoadedFromFallback");
    }
    cache.put(key, suggestions);
    map.put("suggestions", suggestions);
  }

  private List<String> loadFromGetSiteFallBack(String query, int trafficType) {
    ArrayList<String> suggestions = new ArrayList<String>();
    try {
      GetSiteJSON siteJson = new GetSiteJSON(query);
      for (Map.Entry<Integer, String> searchResult : siteJson.getValues().entrySet()) {
        PositionMapping mapping = positionQuery.getAndVerifyMapping(searchResult.getKey());
        String json = buildStringFromMapping(mapping, trafficType);
        if (json != null) {
          suggestions.add(json);
        }
      }
    } catch (Exception e) {
      ExceptionTracker.reportException(e);
    }
    return suggestions;
  }
  
  private List<String> loadFromDbFallBack(String query, int trafficType) {
    ArrayList<PositionMapping> positions = positionQuery.searchStopsByName(query, 10);
    ArrayList<String> suggestions = new ArrayList<String>();
    for (PositionMapping mapping : positions) {
      String json = buildStringFromMapping(mapping, trafficType);
      if (json != null) {
        suggestions.add(json);
      }
    }
    return suggestions;
  }

  private String buildStringFromMapping(PositionMapping mapping, int trafficType) {
    if (mapping == null) {
      return null;
    }
    StringBuilder b = new StringBuilder();
    b.append("{'name':'"+mapping.getSpecificName()+"', ");
    b.append("'sid':'"+mapping.getSid()+"',");
    b.append("'type':'1'}");
    if (trafficType == 1) {
      if(mapping.hasTrafficType(TrafficTypes.TrafficType.METRO) ||
          !mapping.hasTrafficType(TrafficType.METRO_CHECKED)) {
        return b.toString();
      }
    } else {
      return b.toString();
    }
    return null;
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

  public static void main(String[] s) {
    Debug.enable();
    HashMap<String, Object> m = new HashMap<String, Object>();
    new Autocomplete().buildSuggestions("solna", m, 3);
    System.err.println(m.toString());
  }

}
