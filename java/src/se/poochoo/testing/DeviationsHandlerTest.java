package se.poochoo.testing;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.poochoo.DeviationsHandler;
import se.poochoo.proto.Messages.DataSelector;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SmartListData;

public class DeviationsHandlerTest {

  private static final String EMPTY_DEPARTURE_JSON =
      "{'GetAllDeviationsRawDataResponse':{'GetAllDeviationsRawDataResult':{'aWCFDeviationRaw':[]}}}";
  private DeviationsHandler handler;

  @Before
  public void setup() throws FileNotFoundException {
    Debug.enable();
    SQLWrapper.disable();
    handler = new DeviationsHandler();
    Clock.setTimeForTest(0L);
    DocumentManager.mockDataFetchWith(fileContents("./testdata/deviations.json"));
  }

  @After
  public void tearDown() {
    Clock.reset();
  }

  @SuppressWarnings("resource")
  private static String fileContents(String fileName) throws FileNotFoundException {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  private DataSelector.Builder dataSelectorBuilder(long siteId) {
    return DataSelector.newBuilder().setSid(siteId);
  }

  private ListItem.Builder listItemBuilder(String departure) {
    return ListItem.newBuilder().setDepartureName(departure);
  }

  private SmartListData.Builder listDataBuilder(long siteId, String departure) {
    return SmartListData.newBuilder()
        .setDisplayItem(listItemBuilder(departure))
        .setSelector(dataSelectorBuilder(siteId));
  }

  @Test
  public void testFirstPopulate() throws Exception {
    // Nothing will actually be loaded the first time around.
    handler.addDeviationMessage(SmartListData.newBuilder());

    Thread.sleep(1000);

    SmartListData.Builder builder = listDataBuilder(6115L, "631 ooga");
    handler.addDeviationMessage(builder);
    assertEquals("Indragna hållplatser",
        builder.getDisplayItem().getDepartureMessage());

    // x at the end should be removed.
    builder = listDataBuilder(1002L, "813x ooga");
    handler.addDeviationMessage(builder);
    assertEquals("Indragen hållplats",
        builder.getDisplayItem().getDepartureMessage());

    // This should not parse.
    builder = listDataBuilder(1002L, "ooga booga");
    handler.addDeviationMessage(builder);
    assertFalse(builder.getDisplayItem().hasDepartureMessage());

    builder = listDataBuilder(1002L, "196 ooga");
    handler.addDeviationMessage(builder);
    assertEquals("Hållplats Centralen läge E är flyttad",
        builder.getDisplayItem().getDepartureMessage());
  }

  @Test
  public void testCacheExpire() throws InterruptedException {
    // Nothing will actually be loaded the first time around.
    handler.addDeviationMessage(SmartListData.newBuilder());
    Thread.sleep(500);

    DocumentManager.mockDataFetchWith(EMPTY_DEPARTURE_JSON);
    Clock.setTimeForTest(120 * 60 * 1000L);
    // Will not reload yet.
    SmartListData.Builder builder = listDataBuilder(6115L, "631 ooga");
    handler.addDeviationMessage(builder);
    assertEquals("Indragna hållplatser",
        builder.getDisplayItem().getDepartureMessage());

    builder = listDataBuilder(6115L, "631 ooga");
    Thread.sleep(500);
    handler.addDeviationMessage(builder);
    assertFalse(builder.getDisplayItem().hasDepartureMessage());
  }
}
