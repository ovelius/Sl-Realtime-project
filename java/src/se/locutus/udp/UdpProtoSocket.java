package se.locutus.udp;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import javax.servlet.http.HttpServletRequest;

import com.google.protobuf.AbstractMessageLite;
import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;

import se.locutus.connection.RPCStat;
import se.locutus.proto.Messages;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestHeader;
import se.locutus.util.Debug;
import se.poochoo.proto.Messages.SmartRequest;

public class UdpProtoSocket implements RPCStat {

  private static AtomicInteger rx = new AtomicInteger();
  private static AtomicInteger tx = new AtomicInteger();
  private static AtomicInteger errors = new AtomicInteger();

  private static AtomicLong rxBytes = new AtomicLong();
  private static AtomicLong txBytes = new AtomicLong();

  public static void resetCounters() {
    rx = new AtomicInteger();
    tx = new AtomicInteger();
    errors = new AtomicInteger();
    rxBytes = new AtomicLong();
    txBytes = new AtomicLong();
  }

  public static int getReceiveCount() {
    return rx.get();
  }

  public static int getSendCount() {
    return tx.get();
  }

  public static int getErrorCount() {
    return errors.get();
  }

  public static long getTxBytes() {
    return txBytes.get();
  }

  public static long getRxBytes() {
    return rxBytes.get();
  }

  private static final int BUFFER_SIZE = 8192;
  private DatagramPacket packet;
  private byte[] packetBuffer;
  private final DatagramSocket socket;
  public UdpProtoSocket(int port) throws SocketException {
    try {
      socket = new DatagramSocket(port);
      packetBuffer = new byte[BUFFER_SIZE];
      packet = new DatagramPacket(packetBuffer, packetBuffer.length);
      Debug.print(getClass(), "Created DatagramSocket at " + socket.getLocalAddress() + ":" + socket.getLocalPort());
    } catch (SocketException e) {
      throw e;
    }
  }

  public <T extends AbstractMessageLite> void sendResponse(RequestHeader destination, T response) {
    try {
      byte[] data = response.toByteArray();
      socket.send(new DatagramPacket(
          data, data.length, 
          InetAddress.getByAddress(destination.getSourceAddress().toByteArray()), 
          destination.getSourcePort()));
      txBytes.addAndGet(data.length);
      tx.incrementAndGet();
    } catch (java.net.SocketException e) {

    } catch (UnknownHostException e) {
      errors.incrementAndGet();
      e.printStackTrace();
    } catch (IOException e) {
      errors.incrementAndGet();
      e.printStackTrace();
    }
  }

  private void trySetRequestTypeFromData(RequestDataWrapper.Builder builder, byte[] data) {
    try {
      RequestData requestData =  Messages.RequestData.parseFrom(data);
      builder.setRequestData(requestData);
    } catch (InvalidProtocolBufferException e) {
      SmartRequest smartRequest;
      try {
        smartRequest = SmartRequest.parseFrom(data);
        builder.setSmartRequestData(smartRequest);
      } catch (InvalidProtocolBufferException e1) {
      }
    }
  }

  public synchronized RequestDataWrapper getNextRequest() {
    try {
      socket.receive(packet);
      byte[] actual = new byte[packet.getLength()];
      System.arraycopy(packetBuffer, 0, actual, 0, actual.length);
      RequestDataWrapper.Builder request = RequestDataWrapper.newBuilder()
          .setHeader(RequestHeader.newBuilder()
              .setSourcePort(packet.getPort())
              .setSourceAddress(ByteString.copyFrom(packet.getAddress().getAddress())));
      trySetRequestTypeFromData(request, actual);
      rxBytes.addAndGet(packet.getLength());
      rx.getAndIncrement();
      RequestDataWrapper requestData = request.build();
      Debug.printFormat(getClass(), "Got request:\\n %s", requestData);
      return requestData;
    } catch (java.net.SocketException e) {
      errors.getAndIncrement();
      return null;
    } catch (Exception e) {
      e.printStackTrace();
      errors.getAndIncrement();
      return null;
    }
  }

  public void close() {
    socket.close();
  }

  @Override
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {
    map.put("rx", rx.toString());
    map.put("tx", tx.toString());
    map.put("rxBytes", rxBytes.toString());
    map.put("txBytes", txBytes.toString());
    map.put("errors", errors.toString());
  }
}
