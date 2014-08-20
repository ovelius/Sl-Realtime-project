package se.locutus.testing;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.time.Clock;
import java.util.Scanner;

import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.departuredata.StopDepartureData;

public class TestUtil {

  public static PositionQuery forTest(PositionMapping ... mappings) {
    PositionCache cache = new PositionCache();
    for (PositionMapping mapping : mappings) {
      cache.put(mapping.getSid(), mapping);
    }
    return new PositionQuery(cache);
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
}
