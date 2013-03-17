package se.locutus.testing;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import org.junit.After;
import org.junit.Before;

import com.google.protobuf.ByteString;

import se.locutus.db.SQLWrapper;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestHeader;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.udp.UdpProtoSocket;
import se.locutus.udp.UdpTransportMain;
import se.locutus.util.Debug;

public abstract class UdpProtoSocketTest {

  private static int id = 1;
  protected static final int TEST_PORT = 1195;
  protected UdpProtoSocket udpTransport;
  protected DatagramSocket socket;
  protected InetAddress localhost;
  protected long startTime;
  @Before
  public void setUp() throws SocketException, UnknownHostException {
    Debug.enable();
    SQLWrapper.disable();
    udpTransport = new UdpProtoSocket(TEST_PORT);
    socket = new DatagramSocket();
    localhost = InetAddress.getLocalHost();
    startTime = System.currentTimeMillis();
  }

  @After
  public void tearDown() {
    System.err.println("Testing took " + (System.currentTimeMillis() - startTime) + " ms");
    udpTransport.close();
    Debug.disable();
  }

  private void setTwoBytesToSize(int size, byte[] bytes) {
    bytes[0] = (byte)((size & 0xff00) >> 8);
    bytes[1] = (byte)(size & 0xff);
  }

  protected byte[] protoToByteBuffer(RequestData proto) {
    byte[] data = proto.toByteArray();
    byte[] complete = new byte[data.length + 2];

    setTwoBytesToSize(data.length, complete);
    System.arraycopy(data, 0, complete, 2, data.length);
    return complete;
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

  protected RequestData.Builder buildStandardRequest() {
    RequestData.Builder builder = RequestData.newBuilder()
        .setRequestType(RequestType.PING)
        .setApi(999)
        .setId(id++);
    return builder;
  }

  protected ResponseData getResponseData() throws IOException {
    byte buffer[] = new byte[1024];
    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
    socket.receive(packet);
    return UdpProtoSocket.byteArrayToResponseData(buffer);
  }

  protected void sendProtoToServer(RequestData data) throws IOException {
    byte[] dataBytes = protoToByteBuffer(data);
    DatagramPacket packet = new DatagramPacket(
        dataBytes, dataBytes.length, localhost, UdpTransportMain.LISTEN_PORT);
    socket.send(packet);
  }
}
