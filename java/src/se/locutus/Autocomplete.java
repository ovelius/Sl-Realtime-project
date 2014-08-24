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
import se.poochoo.function.Functions;
import se.poochoo.net.DataLoader;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.net.UrlEscapers;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class Autocomplete {
  // TODO use proper Caches.
  private final ConcurrentHashMap<String, StopSearchData> cache =
      new ConcurrentHashMap<String, StopSearchData>();
  private final PositionQuery positionQuery;
  private final Function<URI, String> loader;

  @Inject
  public Autocomplete(
      PositionQuery positionQuery,
      @DataLoader Function<URI, String> loader) {
    this.positionQuery = positionQuery;
    this.loader = loader;
  }

  /*
   * Loads a list of suggests stops based on the search query
   * and puts them as a list on the key "suggestions".
   */
  public void buildSuggestions(String q, TrafficType trafficType, HashMap<String,Object> map) {
    q = UrlEscapers.urlFormParameterEscaper().escape(q);
    String key = q;
    if (trafficType == TrafficType.METRO) {
      key = String.format("%s_%s", q, trafficType);
    }
    // Data is in cache, use it.
    if (cache.containsKey(key)) {
      map.put("suggestions", buildSuggestionsList(cache.get(key)));
      return;
    }
    try {
      StopSearchData data = getDataForQuery(q);
      cache.put(key, data);
      map.put("suggestions", buildSuggestionsList(data));
      return;
    } catch (Exception e) {
      // In case of excpetion fallback to using the DB.
      ExceptionTracker.reportException(e);
      Statistics.report("DoingAutoCompleteFromDbFallBack");
      map.put("suggestions", loadFromDbFallBack(q, trafficType));
    }
  }

  /**
   * Ensure that information about a stop is available in DB, otherwise 
   * fetch it.
   */
  public void ensureSingleStopExists(int sid) {
    getForSingleStop(sid);
  }

  /**
   * Grab the information about the stop with id sid.
   */
  @Nullable
  public StopSearchData.SingleStopData getForSingleStop(int sid) {
    for (StopSearchData.SingleStopData data : getDataForQuery(sid).getResponseData()) {
      if (data.getSiteId() == sid) {
        return data;
      }
    }
    return null;
  }

  // TODO: Make this return StopSearchData.
  private List<String> loadFromDbFallBack(String query, TrafficType trafficType) {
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

  private String buildStringFromMapping(PositionMapping mapping, TrafficType trafficType) {
    if (mapping == null) {
      return null;
    }
    StringBuilder b = new StringBuilder();
    b.append("{'name':'"+mapping.getSpecificName()+"', ");
    b.append("'sid':'"+mapping.getSid()+"',");
    b.append("'type':'1'}");
    if (trafficType == TrafficType.METRO) {
      if(mapping.hasTrafficType(TrafficTypes.TrafficType.METRO) ||
          !mapping.hasTrafficType(TrafficType.METRO_CHECKED)) {
        return b.toString();
      }
    } else {
      return b.toString();
    }
    return null;
  }

  private ImmutableList<String> buildSuggestionsList(StopSearchData data) {
    ImmutableList.Builder<String> builder = ImmutableList.builder();
    for (StopSearchData.SingleStopData singleData : data.getResponseData()) {
      builder.add(buildStringFromSingleStopData(singleData));
    }
    return builder.build();
  }
  

  private String buildStringFromSingleStopData(SingleStopData data) {
    StringBuilder b = new StringBuilder();
    b.append("{'name':'"+data.getName()+"', ");
    b.append("'sid':'"+data.getSiteId()+"',");
    b.append("'type':'1'}");
    return b.toString();
  }

  /**
   * Creates StopSearchData from a siteId search query.
   */
  private StopSearchData getDataForQuery(Integer sid) {
    String key = String.valueOf(sid);
    if (cache.containsKey(key)) {
      return cache.get(key);
    }
    return getDataForQuery(key);
  }

  /**
   * Creates StopSearchData from a search query. Assumes query is escaped.
   */
  private StopSearchData getDataForQuery(String query) {
    String data;
    try {
      data = loader.apply(new URI(StopSearchData.buildURI(query)));
      StopSearchData stopSearchData = new StopSearchData(data);
      updateUniquePositionMappings(stopSearchData);
      return stopSearchData;
    } catch (URISyntaxException e) {
      Throwables.propagate(e);
    }
    return null;
  }

  /**
   * One sid might map to multiple names, make sure to always consider
   * they highest sorted name as the canoical name for a stop.  */
  private void updateUniquePositionMappings(
      StopSearchData data) {
    ImmutableMultimap.Builder<Integer, SingleStopData> builder =
        ImmutableMultimap.builder();
    for (SingleStopData singleData : data.getResponseData()) {
      builder.put(singleData.getSiteId(), singleData);
    }
    ImmutableMultimap<Integer, SingleStopData> sidToStop =
        builder.build();
    for (Integer sid : sidToStop.keySet()) {
      ImmutableList<SingleStopData> items = FluentIterable
          .from(sidToStop.get(sid))
          .toSortedList(Functions.NAME_SORT_COMPARATOR);
      SingleStopData singleData = items.get(0);
      PositionMapping mapping = positionQuery.getAndVerifyMapping(
          singleData.getSiteId(), singleData);
      mapping.compareAndVerifyWith(singleData);
    }
  }
}
