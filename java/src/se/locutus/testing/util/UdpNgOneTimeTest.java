package se.locutus.testing.util;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import com.google.common.primitives.Bytes;

import se.locutus.proto.Ng;
import se.locutus.proto.Ng.RequestHeader;

public class UdpNgOneTimeTest {

  private static InetAddress anka() throws UnknownHostException{ 
    return InetAddress.getByName("anka.locutus.se"); 
  }
  
  private static Ng.RequestData createRequest() {
    return Ng.RequestData.newBuilder()
        .setRequestHeader(RequestHeader.newBuilder()
            .setApi(123)
            .setId(992))
        .setPingRequest(Ng.PingRequestResponse.newBuilder()
            .setLocalTimestampMillis(123))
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
        self,
        1199);
    
    for (int i = 0; i < 5; i ++) {
      System.err.println("Sending to " + self);
      socket.send(packet);
    }
    
    socket.close();
  }

}
