package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.net.DatagramPacket;

import org.junit.Test;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;

public class UdpProtoSocketTestProtoParsing extends UdpProtoSocketTest {
  @Test
  public void testBasic() throws IOException {
    RequestData data = buildStandardRequest().build();
    byte[] dataBytes = protoToByteBuffer(data);
    DatagramPacket packet = new DatagramPacket(dataBytes, dataBytes.length, localhost, TEST_PORT);
    socket.send(packet);

    RequestDataWrapper receivedData = udpTransport.getNextRequest();
    assertEquals(buildRequestWrapper(packet.getAddress().getAddress(), data), receivedData);
  }

  @Test
  public void testAddFields() throws IOException {
    RequestData data = buildStandardRequest()
        .setDepartures("ooga booga dooga")
        .setSiteId(9002)
        .build();
    byte[] dataBytes = protoToByteBuffer(data);
    DatagramPacket packet = new DatagramPacket(dataBytes, dataBytes.length, localhost, TEST_PORT);
    socket.send(packet);

    RequestDataWrapper receivedData = udpTransport.getNextRequest();
    assertEquals(buildRequestWrapper(packet.getAddress().getAddress(), data), receivedData);
  }
}
