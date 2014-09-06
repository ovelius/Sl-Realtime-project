package se.locutus.testing;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static se.locutus.testing.util.RequestDataWrapperMatcher.requestData;

import java.io.IOException;
import java.net.DatagramPacket;

import org.junit.Test;

import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.poochoo.proto.Messages.SmartRequest;

public class UdpProtoSocketTestProtoParsing extends UdpProtoSocketTest {
  @Test
  public void testBasic() throws IOException {
    RequestData data = buildStandardRequest().build();
    byte[] dataBytes = data.toByteArray();
    DatagramPacket packet = new DatagramPacket(dataBytes, dataBytes.length, localhost, TEST_PORT);
    socket.send(packet);

    RequestDataWrapper receivedData = udpTransport.getNextRequest();

    assertThat(receivedData,
        is(requestData(buildRequestWrapper(socket.getLocalAddress().getAddress(), data))));
  }

  @Test
  public void testBasicPooChoo() throws IOException {
    SmartRequest data = SmartRequest.getDefaultInstance();
    byte[] dataBytes = data.toByteArray();
    DatagramPacket packet = new DatagramPacket(dataBytes, dataBytes.length, localhost, TEST_PORT);
    socket.send(packet);

    RequestDataWrapper receivedData = udpTransport.getNextRequest();
    assertThat(receivedData,
        is(requestData(buildRequestWrapper(socket.getLocalAddress().getAddress(), data))));
  }

  @Test
  public void testAddFields() throws IOException {
    String dep = "ooga booga dooga";
    String longDep = dep + dep + dep;
    String actualDep = longDep + longDep + longDep +longDep +longDep +longDep;
    RequestData data = buildStandardRequest()
        .setDepartures(actualDep)
        .setSiteId(9002)
        .build();
    byte[] dataBytes = data.toByteArray();
    DatagramPacket packet = new DatagramPacket(dataBytes, dataBytes.length, localhost, TEST_PORT);
    socket.send(packet);

    RequestDataWrapper receivedData = udpTransport.getNextRequest();
    assertThat(receivedData,
        is(requestData(buildRequestWrapper(socket.getLocalAddress().getAddress(), data))));
  }
}
