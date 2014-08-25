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
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;
import se.poochoo.Statistics;
import se.poochoo.proto.Messages.SmartRequest;

import com.google.protobuf.AbstractMessageLite;
import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;

public class UdpProtoSocket {
  private static final int BUFFER_SIZE = 8192;
  private DatagramPacket packet;
  private byte[] packetBuffer;
  private final DatagramSocket socket;
  public UdpProtoSocket(int port) throws SocketException {
    try {
      socket = new DatagramSocket(port);
      packetBuffer = new byte[BUFFER_SIZE];
      packet = new DatagramPacket(packetBuffer, packetBuffer.length);
      Debug.printFormat(getClass(), "Created DatagramSocket at %s:%s",
          socket.getLocalAddress(), socket.getLocalPort());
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
      Statistics.report(getClass(), "TxBytes", data.length);
      Statistics.report(getClass(), "Tx");
    } catch (IOException e) {
      ExceptionTracker.reportException(e);
      Statistics.report(getClass(), "error");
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
      Statistics.report(getClass(), "RxBytes", packet.getLength());
      Statistics.report(getClass(), "Rx");
      RequestDataWrapper requestData = request.build();
      Debug.printFormat(getClass(), "Got request:\\n %s", requestData);
      return requestData;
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
