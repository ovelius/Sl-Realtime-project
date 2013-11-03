package se.locutus.departuredata;

import java.text.ParseException;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.connection.DocumentManager;
import se.locutus.util.Clock;
import se.poochoo.Statistics;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;

public class DeviationJSONData {

  private static String URI = "/sl/storningsinfo/GetAllDeviationsRawData.json?key=b52db5ccd8492ad02d646693881be0ae";
  private Map<Long, Map<Integer, DeviationJSON>> deviationsMap = Maps.newHashMap();
  private List<DeviationJSON> deviations = Lists.newArrayList();
  private long created;

  public DeviationJSONData() throws JSONException, ParseException {
    this(DocumentManager.getInstance().getDataForUri(URI));
  }

  public DeviationJSONData(String data) throws JSONException, ParseException {
    JSONObject root = new JSONObject(data);
    root = root.getJSONObject("GetAllDeviationsRawDataResponse");
    JSONObject getAllDeviationsRawDataResult = root.getJSONObject("GetAllDeviationsRawDataResult");
    JSONArray list = getAllDeviationsRawDataResult.getJSONArray("aWCFDeviationRaw");
    for (int i = 0; i < list.length(); i++) {
      DeviationJSON deviation = new DeviationJSON(list.getJSONObject(i));
      if (deviation.isInitialized()) {
        deviations.add(deviation);
        putInMap(deviation);
      }
    }
    created = Clock.currentTimeMillis();
    Statistics.report("deviation_data_loaded");
  }

  private void putInMap(DeviationJSON deviation) {
    Map<Integer, DeviationJSON> stopMap = deviationsMap.get(deviation.getaSiteId());
    if (stopMap == null) {
      stopMap = Maps.newHashMap();
      deviationsMap.put(deviation.getaSiteId(), stopMap);
    }
    stopMap.put(deviation.getaLineNumber(), deviation);
  }

  public List<DeviationJSON> getDeviationsList() {
    return deviations;
  }

  public Map<Integer, DeviationJSON> getDeviations(long siteId) {
    Map<Integer, DeviationJSON> stopMap = deviationsMap.get(siteId);
    if (stopMap == null) {
      return ImmutableMap.of();
    }
    return stopMap;
  }

  public long getCreated() {
    return created;
  }

}
