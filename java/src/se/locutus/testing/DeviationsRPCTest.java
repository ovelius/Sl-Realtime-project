package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;

import org.junit.Before;
import org.junit.Test;

import se.locutus.DeviationsRPC;
import se.locutus.connection.DocumentManager;
import se.locutus.proto.Messages.Deviation;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.util.Debug;

public class DeviationsRPCTest {

  private DeviationsRPC deviationsRPC= new DeviationsRPC();

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Before
  public void setUp() {
    DeviationsRPC.DROP_EXPIRED = false;
    Debug.enable();
  }

  @Test
  public void testDeviationsLoadMetro() throws InterruptedException {
    mockNextDocumentFromFile("./testdata/deviations.xml");

    RequestData request = RequestData.newBuilder()
        .setApi(99)
        .setId(11)
        .setDeviatons(true)
        .setRequestType(RequestType.METRO)
        .build();

    ResponseData.Builder response = ResponseData.newBuilder();
    deviationsRPC.respondToProtoMessage(request, response);
    Thread.sleep(1000);

    assertNotNull(deviationsRPC.getDeviationsByKey("subway"));
    assertNotNull(deviationsRPC.getDeviationsByKey("70"));
    assertNotNull(deviationsRPC.getDeviationsByKey("508"));
    assertNotNull(deviationsRPC.getDeviationsByKey("513"));
    deviationsRPC.respondToProtoMessage(request, response);
    assertEquals(2, response.getDeviationsCount());

    Deviation d1 = response.getDeviations(0);
    assertEquals(d1.getExpires(), 1365975000000L);
    Deviation d2 = response.getDeviations(1);
    assertEquals(d2.getExpires(), 1374271140000L);
  }

  @Test
  public void testDeviationsLoadDepartures() throws InterruptedException {
    mockNextDocumentFromFile("./testdata/deviations.xml");

    RequestData request = RequestData.newBuilder()
        .setApi(99)
        .setId(11)
        .setDeviatons(true)
        .setRequestType(RequestType.DEPARTURES)
        .setDepartures("508 Bla,433 Bla,311 Bla")
        .build();

    ResponseData.Builder response = ResponseData.newBuilder();
    deviationsRPC.respondToProtoMessage(request, response);
    Thread.sleep(1000);

    deviationsRPC.respondToProtoMessage(request, response);
    assertEquals(3, response.getDeviationsCount());
    Deviation d1 = response.getDeviations(0);
    assertEquals(d1.getExpires(), 1364583900000L);
    Deviation d2 = response.getDeviations(1);
    assertEquals(d2.getExpires(), 1372629540000L);
    Deviation d3 = response.getDeviations(1);
    assertEquals(d3.getExpires(), 1372629540000L);
  }
}
