package se.locutus;

import java.net.URI;
import java.net.URISyntaxException;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.departuredata.StopSearchData;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.poochoo.function.Functions;
import se.poochoo.net.DataLoader;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.common.cache.CacheLoader;
import com.google.common.collect.FluentIterable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMultimap;
import com.google.inject.Inject;

public class StopMetaDataLoader extends CacheLoader<String, StopSearchData> {
  @Inject
  @DataLoader 
  private Function<URI, String> loader;
  @Inject
  private PositionQuery positionQuery;

  @Override
  public StopSearchData load(String key) throws Exception {
    String data;
    try {
      data = loader.apply(new URI(StopSearchData.buildURI(key)));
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
      PositionMapping mapping = positionQuery.getCacheInstance().getMapping(
          (long) singleData.getSiteId(), singleData);
      mapping.compareAndVerifyWith(singleData);
    }
  }
}
