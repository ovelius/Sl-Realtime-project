package se.locutus.testing;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.text.ParseException;

import org.junit.After;
import org.junit.Before;

import se.locutus.db.SQLWrapper;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestHeader;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.udp.UdpProtoSocket;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.Debug;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.SmartResponse;

import com.google.protobuf.AbstractMessageLite;
import com.google.protobuf.ByteString;

public abstract class UdpProtoSocketTest {

  private static int id = 1;
  protected static final int TEST_PORT = 1195;
  protected UdpProtoSocket udpTransport;
  protected DatagramSocket socket;
  protected InetAddress localhost;
  protected long startTime;

  @Before
  public void setUp() throws Exception {
    Debug.enable();
    SQLWrapper.disable();
    udpTransport = new UdpProtoSocket(TEST_PORT);
    // May need to bind to specific address.
    // socket = new DatagramSocket(new InetSocketAddress("127.0.2.1", TEST_PORT + 1));
    socket = new DatagramSocket(TEST_PORT + 1);
    if (localhost == null) {
      localhost = InetAddress.getLocalHost();
    }
    startTime = System.currentTimeMillis();
  }

  @After
  public void tearDown() {
    System.err.println("Testing took " + (System.currentTimeMillis() - startTime) + " ms");
    udpTransport.close();
    socket.close();
    Debug.disable();
  }

  protected RequestDataWrapper buildRequestWrapper(byte[] sourceAdress, RequestData data) {
    return RequestDataWrapper.newBuilder()
        .setRequestData(data)
        .setHeader(RequestHeader.newBuilder()
            .setSourceAddress(ByteString.copyFrom(sourceAdress))
            .setSourcePort(socket.getLocalPort())
            .build())
        .build();
  }

  protected RequestDataWrapper buildRequestWrapper(byte[] sourceAdress, SmartRequest data) {
    return RequestDataWrapper.newBuilder()
        .setSmartRequestData(data)
        .setHeader(RequestHeader.newBuilder()
            .setSourceAddress(ByteString.copyFrom(sourceAdress))
            .setSourcePort(socket.getLocalPort())
            .build())
        .build();
  }

  protected RequestData.Builder buildStandardRequest() {
    RequestData.Builder builder = RequestData.newBuilder()
        .setRequestType(RequestType.PING)
        .setApi(999)
        .setId(id++);
    return builder;
  }

  protected SmartRequest.Builder buildStandardSmartRequest() {
    SmartRequest.Builder builder = SmartRequest.newBuilder()
        .setRequestHeader(SmartRequestHeader.newBuilder()
            .setApi(999)
            .setId(id++));
    return builder;
  }

  protected  SmartResponse getSmartResponseData() throws IOException {
    byte buffer[] = new byte[8096];
    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
    socket.receive(packet);
    byte[] actual = new byte[packet.getLength()];
    System.arraycopy(buffer, 0, actual, 0, actual.length);
    return SmartResponse.parseFrom(actual);
  }

  protected  ResponseData getResponseData() throws IOException {
    byte buffer[] = new byte[1024];
    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
    socket.receive(packet);
    byte[] actual = new byte[packet.getLength()];
    System.arraycopy(buffer, 0, actual, 0, actual.length);
    return ResponseData.parseFrom(actual);
  }

  protected  <T extends AbstractMessageLite> void sendProtoToServer(T data) throws IOException {
    byte[] dataBytes = data.toByteArray();
    DatagramPacket packet = new DatagramPacket(
        dataBytes, dataBytes.length, localhost, UdpTransportMain.LISTEN_PORT);
    socket.send(packet);
  }

  protected int getLastId() {
    return id - 1;
  }
}
