package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.Test;

import se.locutus.departuredata.DepartureData;
import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.testing.util.TestUtil;

public class StopDepartureDataTest {
  private final Clock clock = Clock.fixed(
      Instant.now(), ZoneId.systemDefault());
  private static final int SID = 1002;

  @Test
  public void testBasicCreation() throws Exception {
    StopDepartureData data = new StopDepartureData(
        clock,
        SID,
        TestUtil.fileContents("./testdata/realtimedepartures1002.json"),
        null,
        null);
    assertEquals(SID, data.getSid());
    assertEquals(18, data.getMetroData().size());
    assertEquals(34, data.getDepartureData().size());
    assertEquals(52, data.getDeparturesByHash().values().size());
    assertEquals(6, data.getMetroByGroupId().keySet().size());
    assertEquals(33, data.getDeparturesByHash().keySet().size());
  }

  @Test
  public void testBasicCreationWithSomeFaults() throws Exception {
    StopDepartureData data = new StopDepartureData(
        clock,
        SID,
        // This file contains some real world unexpected data.
        TestUtil.fileContents("./testdata/realtimedepartures1002-2.json"),
        null,
        null);
    assertEquals(SID, data.getSid());
    assertEquals(10, data.getMetroData().size());
    assertEquals(63, data.getDepartureData().size());
    assertEquals(73, data.getDeparturesByHash().values().size());
    assertEquals(6, data.getMetroByGroupId().keySet().size());
    assertEquals(30, data.getDeparturesByHash().keySet().size());
    for (MetroDepartureData dataItem : data.getAllData()) {
      if (dataItem instanceof DepartureData) {
        assertEquals(0, ((DepartureData)dataItem).getDeviations().size());
      }
    }
  }
}
