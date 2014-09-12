package se.locutus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.Nullable;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.departuredata.StopSearchData;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.net.UrlEscapers;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class Autocomplete implements Function<Integer, StopSearchData.SingleStopData>, PositionMappingProvider {
  private final LoadingCache<String, StopSearchData> cache;
  private final PositionQuery positionQuery;

  @Inject
  public Autocomplete(
      PositionQuery positionQuery,
      StopMetaDataLoader loadFunction) {
    this.positionQuery = positionQuery;
    cache = CacheBuilder.newBuilder()
        .expireAfterWrite(7, TimeUnit.DAYS)
        .build(loadFunction);
  }

  /*
   * Loads a list of suggests stops based on the search query
   * and puts them as a list on the key "suggestions".
   */
  public void buildSuggestions(String q, TrafficType trafficType, HashMap<String,Object> map) {
    q = UrlEscapers.urlFormParameterEscaper().escape(q);
    try {
      StopSearchData data = cache.get(q);
      map.put("suggestions", buildSuggestionsList(data));
      return;
    } catch (Exception e) {
      // In case of excpetion fallback to using the DB.
      ExceptionTracker.reportException(e);
      Statistics.report(getClass(), "DoingAutoCompleteFromDbFallBack");
      map.put("suggestions", loadFromDbFallBack(q, trafficType));
    }
  }

  /**
   * Ensure that information about a stop is available in DB, otherwise 
   * fetches it.
   */
  @Override
  public PositionMapping getForSid(int sid) {
    if (!positionQuery.stopIsLoaded(sid)) {
      apply(sid);
    }
    return positionQuery.getAndVerifyMapping(sid);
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
   * Get data for a single stop.
   */
  @Override
  @Nullable
  public SingleStopData apply(Integer sid) {
    try {
      for (StopSearchData.SingleStopData data : cache.get(String.valueOf(sid)).getResponseData()) {
        if (data.getSiteId() == sid) {
          return data;
        }
      }
    } catch (ExecutionException e) {
      Throwables.propagate(e);
    }
    return null;
  }
}
