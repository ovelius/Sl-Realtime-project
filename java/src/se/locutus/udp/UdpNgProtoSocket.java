package se.locutus.udp;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;

import se.locutus.proto.Messages;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestDataWrapper;
import se.locutus.proto.Messages.RequestHeader;
import se.locutus.proto.Ng;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.protobuf.AbstractMessageLite;
import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;

public class UdpNgProtoSocket {
  private static final int BUFFER_SIZE = 8192;
  private final DatagramSocket socket;
  
  public UdpNgProtoSocket(int port) throws SocketException {
    try {
      socket = new DatagramSocket(port);
      Debug.printFormat(getClass(), "Created NgDatagramSocket at %s:%s",
          socket.getLocalAddress(), socket.getLocalPort());
    } catch (SocketException e) {
      throw e;
    }
  }

  public void sendResponse(
      RequestHeader destination,
      Ng.ResponseData response) {
    try {
      byte[] data = response.toByteArray();
      socket.send(new DatagramPacket(
          data, data.length, 
          InetAddress.getByAddress(destination.getSourceAddress().toByteArray()), 
          destination.getSourcePort()));
      Statistics.report(getClass(), "NgTxBytes", data.length);
      Statistics.report(getClass(), "NgTx");
    } catch (IOException e) {
      ExceptionTracker.reportException(e);
      Statistics.report(getClass(), "NgTxError");
    }
  }

  public RequestDataWrapper getNextRequest() {
    try {
      byte[] packetBuffer = new byte[BUFFER_SIZE];
      DatagramPacket packet = new DatagramPacket(packetBuffer, packetBuffer.length);
      socket.receive(packet);
      RequestDataWrapper request = RequestDataWrapper.newBuilder()
          .setHeader(RequestHeader.newBuilder()
              .setSourcePort(packet.getPort())
              .setSourceAddress(ByteString.copyFrom(packet.getAddress().getAddress())))
          .setCustomPayload(ByteString.copyFrom(packet.getData(), 0, packet.getLength()))
          .build();
      Statistics.report(getClass(), "NgRxBytes", packet.getLength());
      Statistics.report(getClass(), "NgRx");
      Debug.printFormat(getClass(), "Got request:\\n %s", request);
      return request;
    } catch (java.net.SocketException e) {
      Statistics.report(getClass(), "error");
      return null;
    } catch (Exception e) {
      ExceptionTracker.reportException(e);
      e.printStackTrace();
      Statistics.report(getClass(), "error");
      return null;
    }
  }

  public void close() {
    socket.close();
  }
}
