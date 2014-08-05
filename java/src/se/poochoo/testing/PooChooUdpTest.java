package se.poochoo.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.text.ParseException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

import se.locutus.connection.DocumentManager;
import se.locutus.db.SQLWrapper;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Departures;
import se.locutus.testing.UdpProtoSocketTest;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.util.DepartureStatistics;
import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.ListItem.TrafficType;
import se.poochoo.proto.Messages.ListItem;
import se.poochoo.proto.Messages.SelectionUserData;
import se.poochoo.proto.Messages.SmartListData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;
import se.poochoo.proto.Messages.SmartResponseHeader;
import se.poochoo.proto.Messages.StopDataSelector;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;

public class PooChooUdpTest extends UdpProtoSocketTest {

  private UdpTransportMain udpTransportMain;
  @Before
  public void setUp() throws Exception {
    // Test against the real server ?
    // localhost = java.net.InetAddress.getByName("anka.locutus.se");
    super.setUp();
    String mockTime = "2011-12-10T23:50:00";
    long currentTime = Departure.TIMESTAMP.parse(mockTime).getTime();
    Clock.setTimeForTest(currentTime);
    Departures.FILTER_EXPIRED_DEPARTURES = false;
    SQLWrapper.setTestMode(true);
    //PositionCache.di
    DepartureStatistics.setEnabled(false);
    udpTransportMain = new UdpTransportMain(20, UdpTransportMain.LISTEN_PORT);
    udpTransportMain.registerHandlersAndStart();
    Thread.sleep(200);
  }

  @After
  public void tearDown() {
    super.tearDown();
    udpTransportMain.stop();
    SQLWrapper.setTestMode(false);
    Clock.reset();
  }

  private void mockNextDocumentFromFile(String fileName) {
    File sourceData = new File(fileName);
    assertTrue(sourceData.exists());
    DocumentManager.mockNextDocumentWith(sourceData);
  }

  @Test
  public void testEmptyRequest() throws IOException {
    SmartRequest.Builder request = buildStandardSmartRequest();
    sendProtoToServer(request.build());
    SmartResponse response = getSmartResponseData();
    assertNotNull(response);
    System.err.println(response.toString());
    assertEquals(
        SmartResponse.newBuilder()
            .setResponseHeader(SmartResponseHeader.newBuilder()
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

  @Test
  @Ignore // Test is meant to run against the server.
  public void testAgainstServerErrorRequest() throws IOException {
    SmartRequest.Builder request = buildStandardSmartRequest();
    request.setDeviceData(SelectionDeviceData.newBuilder()
        .setPosition(Position.newBuilder()
            .setLat(59.327585)
            .setLng(18.064957)));
    sendProtoToServer(request.build());
    SmartResponse response = getSmartResponseData();
    assertNotNull(response);
    System.err.println(response.toString());
    assertTrue(response.getListDataCount() > 0);
  }

  @Test
  public void testDataSelectioNoPosition() throws IOException {
    Debug.enable();
    mockNextDocumentFromFile("./testdata/deps.XML");

    SmartRequest.Builder request = buildStandardSmartRequest();
       request.setDeviceData(SelectionDeviceData.getDefaultInstance())
       .setUserSelection(SelectionUserData.newBuilder()
           .addPromotions(StopDataSelector.newBuilder().setSid(1000)));

    sendProtoToServer(request.build());

    SmartResponse response = getSmartResponseData();
    assertNotNull(response);
    System.err.println(response.toString());

    List<SmartListData> responseItems = response.getListDataList();
    assertTrue(responseItems.size() > 0);
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("1 min")
            .setDepartureName("66 Sofia")
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setStopName("Medborgarplatsen")
            .setTrafficType(TrafficType.BUS)
            .setRealtime(false)
            .setSecondsLeft(108)
            .build(),
        responseItems.get(0).getDisplayItem());
    assertEquals(
        ListItem.newBuilder()
            .setDepartureTime("15 min")
            .setDepartureName("59 Norra Hammarbyhamnen")
            .setStopName("Medborgarplatsen")
            .setRealtime(false)
            .setDepartureColor(VariableValues.getCurrentScoreFor(Variable.BUS_COLOR_RED))
            .setTrafficType(TrafficType.BUS)
            .setSecondsLeft(15 * 60)
            .build(),
        responseItems.get(1).getDisplayItem());
  }
}
