package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.concurrent.ExecutorService;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;

import se.locutus.DepartureRPC;
import se.locutus.MetroRPC;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.udp.UdpTransportMain;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;

public class UdpTransportDepartureTest extends UdpProtoSocketTest {

  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);
  @Inject
  private TestDataLoader loader;
  @Inject
  private DepartureRPC departureRPC;
  @Inject
  private MetroRPC metroRPC;
  @Inject
  private ExecutorService executorSerivce;

  private UdpTransportMain udpTransportMain;

  @Override
  @Before
  public void setUp() throws Exception {
    super.setUp();
    udpTransportMain = new UdpTransportMain(
        UdpTransportMain.LISTEN_PORT, executorSerivce);
    udpTransportMain.registerHandlersAndStart(departureRPC, metroRPC);
  }

  @Override
  @After
  public void tearDown() {
    super.tearDown();
    udpTransportMain.shutdown();
  }

  @Test
  @Ignore
  public void testBasic() throws IOException {
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002.json");
    startTime = System.currentTimeMillis();

    RequestData request = buildStandardRequest()
        .setRequestType(RequestType.DEPARTURES)
        .setSiteId(1002)
        .setDepartures("66 Sofia,59 Norra Hammarbyhamnen")
        .build();
    sendProtoToServer(request);
    ResponseData response = getResponseData();

    assertEquals(request.getId(), response.getId());
    assertEquals("59 Norra Hammarbyhamnen 9 min.", response.getLine1() + " " + response.getMinutes());
    assertEquals("59 Norra Hammarbyhamnen 22:47", response.getLine2());
    // Not used here.
    assertEquals(0, response.getDeparturesCount());

    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002.json");
    request = buildStandardRequest()
        .setSiteId(1002)
        .setRequestType(RequestType.DEPARTURES)
        .setDepartures("11 Akalla,59 Norra Hammarbyhamnen")
        .setShortFormat(true)
        .build();
    sendProtoToServer(request);
    response = getResponseData();

    assertEquals(request.getId(), response.getId());
    assertEquals("Akalla 8m", response.getLine1() + " " + response.getMinutes());
    assertEquals("Norra Hammarbyhamnen 9m.,Norra Hammarbyhamnen 22:47", response.getLine2()); // Expired, so no 13m.
    // Not used here.
    assertEquals(0, response.getDeparturesCount());
  }

  @Test
  @Ignore
  public void testMetro() throws IOException {
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002-ng.json");
    startTime = System.currentTimeMillis();

    RequestData request = buildStandardRequest()
        .setRequestType(RequestType.METRO)
        .setSiteId(1002)
        .setMetroIndex(3)
        .build();
    sendProtoToServer(request);
    ResponseData response = getResponseData();

    assertEquals(request.getId(), response.getId());
    assertEquals("14 Fruängen 1 min", response.getLine1() + " " + response.getMinutes());
    assertEquals("13 Norsborg 6 min,  14 Fruängen 12 min", response.getLine2()); // Expired, so no 13m.
    // Not used here.
    assertEquals(0, response.getDeparturesCount());
  }

}
