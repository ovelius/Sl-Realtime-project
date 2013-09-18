package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.net.SocketException;
import java.net.UnknownHostException;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.db.PositionCache;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departures;
import se.locutus.testing.UdpProtoSocketTest;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.DepartureStatistics;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartResponseHeader;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;

public class PooChooUdpTest extends UdpProtoSocketTest {

  private UdpTransportMain udpTransportMain;
  @Before
  public void setUp() throws SocketException, UnknownHostException {
    super.setUp();
    Departures.FILTER_EXPIRED_DEPARTURES = false;
    SQLWrapper.disable();
    PositionCache.disable();
    DepartureStatistics.setEnabled(false);
    udpTransportMain = new UdpTransportMain(20, UdpTransportMain.LISTEN_PORT);
    udpTransportMain.registerHandlersAndStart();
  }

  @After
  public void tearDown() {
    super.tearDown();
    udpTransportMain.stop();
  }


  /*
  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }*/

  @Test
  public void testEmptyRequest() throws IOException {
    SmartRequest.Builder request = buildStandardSmartRequest();
    sendProtoToServer(request.build());
    SmartResponse response = getSmartResponseData();
    assertNotNull(response);
    System.err.println(response.toString());
    assertEquals(
        SmartResponse.newBuilder()
            .setRequestHeader(SmartResponseHeader.newBuilder()
                .setId(getLastId()))
            .build(),
        response);
  }

  @Test
  public void testErrorRequest() throws IOException {
    SmartRequest.Builder request = buildStandardSmartRequest();
    request.setDeviceData(SelectionDeviceData.newBuilder()
        .setPosition(Position.newBuilder()
            .setLat(0.0)
            .setLng(0.0)));
    sendProtoToServer(request.build());
    SmartResponse response = getSmartResponseData();
    assertNotNull(response);
    System.err.println(response.toString());
    assertTrue(response.getListDataCount() > 0);
  }
}
