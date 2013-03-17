package se.locutus.udp;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;

import se.locutus.proto.Messages;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestHeader;
import se.locutus.proto.Messages.ResponseData;
import se.locutus.util.Debug;

public class UdpProtoSocket {

  private static AtomicInteger rx = new AtomicInteger();
  private static AtomicInteger tx = new AtomicInteger();
  private static AtomicInteger errors = new AtomicInteger();

  private static AtomicLong rxBytes = new AtomicLong();
  private static AtomicLong txBytes = new AtomicLong();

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

  private DatagramPacket packet;
  private byte[] packetBuffer;
  private final DatagramSocket socket;
  public UdpProtoSocket(int port) throws SocketException {
    try {
      socket = new DatagramSocket(port);
      packetBuffer = new byte[4096];
      packet = new DatagramPacket(packetBuffer, packetBuffer.length);
      Debug.print(getClass(), "Created DatagramSocket at " + socket.getLocalAddress() + ":" + socket.getLocalPort());
    } catch (SocketException e) {
      throw e;
    }
  }

  public void sendResponse(RequestHeader destination, ResponseData response) {
    try {
      byte[] data = response.toByteArray();
      byte[] dataWithSize = new byte[data.length + 2];
      dataWithSize[0] = (byte)((data.length & 0xff00) >> 8);
      dataWithSize[1] = (byte)(data.length & 0xff);
      System.arraycopy(data, 0, dataWithSize, 2, data.length);
      socket.send(new DatagramPacket(
          dataWithSize, dataWithSize.length, 
          InetAddress.getByAddress(destination.getSourceAddress().toByteArray()), 
          destination.getSourcePort()));
      txBytes.addAndGet(dataWithSize.length);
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

  public static RequestData byteArrayToRequestData(byte[] array) throws InvalidProtocolBufferException {
    int size = (array[0] << 8) + array[1];
    byte[] buffer = new byte[size];
    System.arraycopy(array, 2, buffer, 0, size);
    return Messages.RequestData.parseFrom(buffer);
  }

  public static ResponseData byteArrayToResponseData(byte[] array) throws InvalidProtocolBufferException {
    int size = (array[0] << 8) + array[1];
    byte[] buffer = new byte[size];
    System.arraycopy(array, 2, buffer, 0, size);
    return Messages.ResponseData.parseFrom(buffer);
  }

  public synchronized RequestDataWrapper getNextRequest() {
    try {
      socket.receive(packet);
      byte[] packetBuffer = packet.getData();
      RequestDataWrapper request = RequestDataWrapper.newBuilder()
          .setHeader(RequestHeader.newBuilder()
              .setSourcePort(packet.getPort())
              .setSourceAddress(ByteString.copyFrom(packet.getAddress().getAddress()))
              .build())
          .setRequestData(byteArrayToRequestData(packetBuffer))
          .build();
      rxBytes.addAndGet(packet.getLength());
      rx.getAndIncrement();
      return request;
    } catch (java.net.SocketException e) {
      return null;
    } catch (Exception e) {
      errors.getAndIncrement();
      return null;
    }
  }

  public void close() {
    socket.close();
  }
}
