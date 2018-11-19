package se.locutus.testing.util;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;

import com.google.common.primitives.Bytes;

import se.locutus.proto.Ng;
import se.locutus.proto.Ng.LineFilter;
import se.locutus.proto.Ng.RequestHeader;
import se.locutus.proto.Ng.StopDataRequest;

public class UdpNgOneTimeTest {

  private static InetAddress anka() throws UnknownHostException{ 
    return InetAddress.getByName("anka.locutus.se"); 
  }
  
  private static Ng.RequestData createRequest() {
    return Ng.RequestData.newBuilder()
        .setRequestHeader(RequestHeader.newBuilder()
            .setApi(123)
            .setId(992))
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(1002L)
            .setLineFilter(LineFilter.newBuilder()
                .setGroupOfLineId(-1131567644)
                .setDirectionId(2)))
        .build();
  }
  
  public static void main(String[] args) throws IOException {
    DatagramSocket socket = new DatagramSocket();
    socket.setSoTimeout(4000);
    Ng.RequestData request = createRequest();
    byte[] bytes = request.toByteArray();
    InetAddress self = InetAddress.getByName("10.0.0.133"); 
    DatagramPacket packet = new DatagramPacket(
        request.toByteArray(), bytes.length,
        anka(),
        1199);
    
    System.err.println("Sending " + request);
    long time = System.currentTimeMillis();
    socket.send(packet);
    
    byte[] rbyte = new byte[8096];
    DatagramPacket receivePacket = new DatagramPacket(rbyte, rbyte.length);
    socket.receive(receivePacket);
    Ng.ResponseData response = Ng.ResponseData.parseFrom(
        ByteBuffer.wrap(rbyte, 0, receivePacket.getLength()));
    
    long taken = System.currentTimeMillis() - time;
    System.err.println("Afer " + taken + " millis. Got reply " + response);
    
    socket.close();
  }

}
