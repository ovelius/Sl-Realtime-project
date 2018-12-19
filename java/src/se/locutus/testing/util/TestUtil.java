package se.locutus.testing.util;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.util.Scanner;

import org.json.JSONObject;
import org.mockito.Mockito;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.db.StopByDepartureNameLoader;
import se.locutus.db.StopByNameLoader;
import se.locutus.db.StopByPositionLoader;
import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.departuredata.StopSearchData;
import se.poochoo.function.Functions.SecondsSinceLoaded;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

import com.google.common.base.Preconditions;
import com.google.inject.util.Providers;

public class TestUtil {

  public static void clearDbAndPutTestMappings() throws Exception {
    Statement st = SQLWrapper.PROVIDER.get().createStatement();
    st.executeUpdate("TRUNCATE SCHEMA public AND COMMIT;");
    new PositionMapping(singleStopData("Kista (Stockholm)", 9302, 59403469, 17942594)).save();    
    new PositionMapping(singleStopData("Högdalen (Stockholm)", 9162, 59263121, 18041171)).save();    
    new PositionMapping(singleStopData("Allmänna gränd (Djurgårdsfärjan) (Stockholm)", 312, 59324077, 1809462)).save();
    new PositionMapping(singleStopData("Centralen (Stockholm)", 1002, 59331134, 18057657)).save();
  }
  
  public static void addStopsNearCenter() throws Exception {
    for (int i = 50; i < 150; i++) {
      Preconditions.checkState(
          new PositionMapping(singleStopData("Centralen fake " + i, 2000 + i, 59331134 + i, 18057657 - i)).save(),
          "Failed to store depature with id %s", 2000+i);
      
    }
  }
  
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
    Preconditions.checkArgument(f.exists(), "File %s doesn't exist?", fileName);
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  public static StopDepartureData freshDepartureData(Clock clock)
      throws Exception {
    String data = fileContents("./testdata/realtimedepartures1002-ng.json");
    return new StopDepartureData(clock, 1002, data, 
        new SecondsUntilDepartureFunction(clock, new SecondsSinceLoaded(clock)),
    	null, null);
  }

  public static DepartureData departureDataWithDisplayTime(
      String displayTime, SecondsUntilDepartureFunction func, Clock clock) throws Exception {
    return departureDataWithDisplayTime(displayTime, Instant.now(), func, clock);
  }

  public static DepartureData departureDataWithDisplayTime(
      String displayTime, Instant createTime, SecondsUntilDepartureFunction function, Clock clock) throws Exception {
    String jsonString = String.format(
        "{StopAreaName:'', StopAreaNumber:'123', StopPointNumber:'1234', SiteId:0,JourneyDirection:0,GroupOfLine:'',LineNumber:'%s',Destination:'%s',DisplayTime:'%s',GroupOfLineId:2, TransportMode:'METRO'}",
        "172",
        "Somewhere",
        displayTime);
    return new DepartureData(createTime, new JSONObject(jsonString), function, clock);
  }

  public static StopSearchData.SingleStopData singleStopData(String name) throws Exception {
    return singleStopData(name, 1002, 17970290, 59283167);
  }
    
  public static StopSearchData.SingleStopData singleStopData(String name, int sid, int lat, int lng) throws Exception {
    String jsonString = String.format(
        "{\"Name\":\"%s\",\"SiteId\":\"%s\",\"Type\":\"Station\",\"X\":\"%s\",\"Y\":\"%s\"}",
        name, sid, lng, lat);
    return new StopSearchData.SingleStopData(new JSONObject(jsonString));
  }

  public static Instant instantFromLastUpdateTimeOf(String fileName)
      throws Exception {
    JSONObject json = new JSONObject(fileContents(fileName));
    JSONObject responseData = json.optJSONObject("ResponseData");
    if (responseData == null) {
      return Instant.now();
    }
    return StopDepartureData.TIMESTAMP.parse(
        responseData.getString("LatestUpdate")).toInstant();
  }
}
