package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.text.ParseException;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.DepartureRPC;
import se.locutus.MetroRPC;
import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departures;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.DepartureStatistics;

public class UdpTransportDepartureTest extends UdpProtoSocketTest {

  private UdpTransportMain udpTransportMain;
  @Before
  public void setUp() throws Exception {
    super.setUp();
    Departures.FILTER_EXPIRED_DEPARTURES = false;
    SQLWrapper.disable();
    PositionQuery.disable();
    PositionMapping.injectMappingForTest(0, "Test", 11.0, 11.0, 0);
    DepartureStatistics.setEnabled(false);
    udpTransportMain = new UdpTransportMain(20, UdpTransportMain.LISTEN_PORT);
    udpTransportMain.registerHandlersAndStart(new DepartureRPC(), new MetroRPC());
  }

  @After
  public void tearDown() {
    super.tearDown();
    udpTransportMain.stop();
  }

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Test
  public void testBasic() throws IOException {
    mockNextDocumentFromFile("./testdata/deps.XML");
    startTime = System.currentTimeMillis();

    RequestData request = buildStandardRequest()
        .setRequestType(RequestType.DEPARTURES)
        .setDepartures("66 Sofia,59 Norra Hammarbyhamnen")
        .build();
    sendProtoToServer(request);
    ResponseData response = getResponseData();

    assertEquals(request.getId(), response.getId());
    assertEquals("66 Sofia 0 min", response.getLine1() + " " + response.getMinutes());
    assertEquals("59 Norra Hammarbyhamnen 13 min", response.getLine2());
    // Not used here.
    assertEquals(0, response.getDeparturesCount());


    mockNextDocumentFromFile("./testdata/deps.XML");
    request = buildStandardRequest()
        .setRequestType(RequestType.DEPARTURES)
        .setDepartures("66 Sofia,59 Norra Hammarbyhamnen")
        .setShortFormat(true)
        .build();
    sendProtoToServer(request);
    response = getResponseData();

    assertEquals(request.getId(), response.getId());
    assertEquals("Sofia 0m", response.getLine1() + " " + response.getMinutes());
    assertEquals("Norra Hammarbyhamnen 13 min", response.getLine2()); // Expired, so no 13m.
    // Not used here.
    assertEquals(0, response.getDeparturesCount());
  }

  @Test
  public void testMetro() throws IOException {
    mockNextDocumentFromFile("./testdata/metro.XML");
    startTime = System.currentTimeMillis();

    RequestData request = buildStandardRequest()
        .setRequestType(RequestType.METRO)
        .setMetroIndex(3)
        .build();
    sendProtoToServer(request);
    ResponseData response = getResponseData();

    assertEquals(request.getId(), response.getId());
    assertEquals("14 Mörby centrum 12 min", response.getLine1() + " " + response.getMinutes());
    assertEquals("13 Ropsten  29 min      14 Mörby centrum  03:34", response.getLine2()); // Expired, so no 13m.
    // Not used here.
    assertEquals(0, response.getDeparturesCount());
  }

}
