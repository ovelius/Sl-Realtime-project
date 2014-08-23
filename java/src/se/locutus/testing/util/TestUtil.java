package se.locutus.testing.util;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.time.Clock;
import java.time.Instant;
import java.util.Scanner;

import org.json.JSONObject;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.departuredata.StopSearchData;

public class TestUtil {

  public static PositionQuery forTest(PositionMapping ... mappings) {
    PositionCache cache = new PositionCache();
    for (PositionMapping mapping : mappings) {
      cache.put(mapping.getSid(), mapping);
    }
    return new PositionQuery(cache, new SQLWrapper());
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
    return new StopDepartureData(clock, 1002, data);
  }

  public static MetroDepartureData departureDataWithDisplayTime(
      String displayTime) throws Exception {
    String jsonString = String.format(
        "{StopAreaName:'', SiteId:0,JourneyDirection:0,GroupOfLine:'',LineNumber:'%s',Destination:'%s',DisplayTime:'%s',GroupOfLineId:2, TransportMode:'METRO'}",
        "172",
        "Somewhere",
        displayTime);
    return new MetroDepartureData(Instant.now(), new JSONObject(jsonString));
  }

  public static StopSearchData.SingleStopData singleStopData(String name) throws Exception {
    String jsonString = String.format(
        "{\"Name\":\"%s\",\"SiteId\":\"%s\",\"Type\":\"Station\",\"X\":\"%s\",\"Y\":\"%s\"}",
        name, 1002, "17970290", "59283167");
    return new StopSearchData.SingleStopData(new JSONObject(jsonString));
  }
}
