package se.locutus.testing.util;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.sql.Connection;
import java.time.Clock;
import java.time.Instant;
import java.util.Scanner;

import org.json.JSONObject;
import org.mockito.Mockito;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.StopByDepartureNameLoader;
import se.locutus.db.StopByNameLoader;
import se.locutus.db.StopByPositionLoader;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.departuredata.StopSearchData;

import com.google.inject.util.Providers;

public class TestUtil {

  public static PositionQuery forTest(PositionMapping ... mappings) {
    PositionCache cache = new PositionCache(
        Mockito.mock(StopByNameLoader.class),
        Mockito.mock(StopByDepartureNameLoader.class), 
        Mockito.mock(StopByPositionLoader.class));
    for (PositionMapping mapping : mappings) {
      cache.put(mapping.getSid(), mapping);
    }
    return new PositionQuery(cache, Providers.<Connection>of(null));
  }

  @SuppressWarnings("resource")
  public static String fileContents(String fileName)
      throws Exception {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  public static StopDepartureData freshDepartureData(Clock clock)
      throws Exception {
    String data = fileContents("./testdata/realtimedepartures1002.json");
    return new StopDepartureData(clock, 1002, data, null, null);
  }

  public static MetroDepartureData departureDataWithDisplayTime(
      String displayTime) throws Exception {
    return departureDataWithDisplayTime(displayTime, Instant.now());
  }

  public static MetroDepartureData departureDataWithDisplayTime(
      String displayTime, Instant createTime) throws Exception {
    String jsonString = String.format(
        "{StopAreaName:'', SiteId:0,JourneyDirection:0,GroupOfLine:'',LineNumber:'%s',Destination:'%s',DisplayTime:'%s',GroupOfLineId:2, TransportMode:'METRO'}",
        "172",
        "Somewhere",
        displayTime);
    return new MetroDepartureData(createTime, new JSONObject(jsonString));
  }

  public static StopSearchData.SingleStopData singleStopData(String name) throws Exception {
    String jsonString = String.format(
        "{\"Name\":\"%s\",\"SiteId\":\"%s\",\"Type\":\"Station\",\"X\":\"%s\",\"Y\":\"%s\"}",
        name, 1002, "17970290", "59283167");
    return new StopSearchData.SingleStopData(new JSONObject(jsonString));
  }

  public static Instant instantFromLastUpdateTimeOf(String fileName)
      throws Exception {
    JSONObject json = new JSONObject(fileContents(fileName));
    JSONObject responseData = json.getJSONObject("ResponseData");
    return StopDepartureData.TIMESTAMP.parse(
        responseData.getString("LatestUpdate")).toInstant();
  }
}
