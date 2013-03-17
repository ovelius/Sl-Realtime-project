package se.locutus.sl.realtidhem.test;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.sl.realtidhem.service.UdpProtoSocket;
import se.locutus.sl.realtidhem.service.UpdateService;
import android.test.AndroidTestCase;

public class UdpProtoSocketTest extends AndroidTestCase {
  private UdpProtoSocket udpProtoSocket;

  @Override
  protected void setUp() throws Exception {
    udpProtoSocket = new UdpProtoSocket(UpdateService.REMOTE_HOST, UpdateService.REMOTE_UDP_PORT);
    // UdpProtoSocket.DEBUG_TO_STDERR = true;
  }

  @Override
  protected void tearDown() throws Exception {
    udpProtoSocket.close();
  }

  public void testPingWithUdp() {
    RequestData request = RequestData.newBuilder()
        .setApi(30)
        .setId(99)
        .setRequestType(RequestType.PING)
        .build();
    ResponseData data = null;
    for (int i = 0; i < 6 && data == null; i++) {
      System.err.println("Sending request...");
      data = udpProtoSocket.sendRequest(request, 2000);
    }
    assertNotNull(data);
  }
}
