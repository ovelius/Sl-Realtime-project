package se.locutus;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.StopSearchData;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.net.DataLoader;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class Autocomplete {
  private final ConcurrentHashMap<String, List<String>> cache = new ConcurrentHashMap<String, List<String> >();
  private final PositionQuery positionQuery;
  private final Function<URI, String> loader;

  @Inject
  public Autocomplete(
      PositionQuery positionQuery,
      @DataLoader Function<URI, String> loader) {
    this.positionQuery = positionQuery;
    this.loader = loader;
  }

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

    List<String> suggestions = loadFromGetSiteFallBack(q);
    if (suggestions.isEmpty()) {
      suggestions = loadFromDbFallBack(q, trafficType);
    }
    if (!suggestions.isEmpty()) {
      Statistics.report("emptySuggestionsFromSlLoadedFromFallback");
    }
    cache.put(key, suggestions);
    map.put("suggestions", suggestions);
  }

  private List<String> loadFromGetSiteFallBack(String query) {
    // TODO(ovelius): Filter by trafficType.
    ArrayList<String> suggestions = new ArrayList<String>();
    try {
      StopSearchData siteJson = getDataForQuery(query);
      for (StopSearchData.SingleStopData data : siteJson.getResponseData()) {
        positionQuery.getAndVerifyMapping(data.getSiteId(), data);
        suggestions.add(buildStringFromSingleStopData(data));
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

  private String buildStringFromSingleStopData(SingleStopData data) {
    StringBuilder b = new StringBuilder();
    b.append("{'name':'"+data.getName()+"', ");
    b.append("'sid':'"+data.getSiteId()+"',");
    b.append("'type':'1'}");
    return b.toString();
  }

  public StopSearchData getDataForQuery(String query) {
    String data;
    try {
      data = loader.apply(new URI(StopSearchData.buildURI(query)));
      return new StopSearchData(data);
    } catch (URISyntaxException e) {
      Throwables.propagate(e);
    }
    return null;
  }

  @Nullable
  public StopSearchData.SingleStopData getForSingleStop(int sid) {
    StopSearchData data = getDataForQuery(String.valueOf(sid));
    for (SingleStopData singleData : data.getResponseData()) {
      if (singleData.getSiteId() == sid) {
        return singleData;
      }
    }
    return null;
  }
}
