package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.text.ParseException;
import java.util.ArrayList;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.DepartureRPC;
import se.locutus.proto.Messages.RequestData;
import se.locutus.udp.UdpProtoSocket;
import se.locutus.udp.UdpTransportMain;

public class UdpTransportMainTest extends UdpProtoSocketTest {

  private UdpTransportMain udpTransportMain;

  @Before
  public void setUp() throws SocketException, UnknownHostException, ParseException {
    super.setUp();
    udpTransportMain = new UdpTransportMain(20, UdpTransportMain.LISTEN_PORT);
    udpTransportMain.registerHandlersAndStart(new DepartureRPC());
    UdpProtoSocket.resetCounters();
  }

  @After
  public void tearDown() {
    super.tearDown();
    udpTransportMain.stop();
  }

  private int sendPing() throws IOException {
    RequestData data = buildStandardRequest().build();
    sendProtoToServer(data);
    return data.getId();
  }

  @Test
  public void testPing() throws IOException {
    int id = sendPing();
    assertEquals(getResponseData().getId(), id);
  }

  @Test
  public void testSendManyPings() throws IOException, InterruptedException {
    long startTime = System.currentTimeMillis();
    ArrayList<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < 100; i++) {
      Thread t = new Thread() {
        public void run() {
          for (int k = 0; k < 1000; k++) {
            try {
              sendPing();
              getResponseData();
            } catch (IOException e) {
              e.printStackTrace();
            }
          }
        }
      };
      threads.add(t);
    }
    for (Thread t : threads) {
      t.start();
    }
    for (Thread t : threads) {
      t.join();
    }
    System.err.println("Test took " + (System.currentTimeMillis() - startTime) + " millis");
    System.err.println(String.format("Rx: %d Tx: %d Errors: %d", 
        UdpProtoSocket.getReceiveCount(), UdpProtoSocket.getSendCount(), 
        UdpProtoSocket.getErrorCount()));
    System.err.println(String.format("RxBytes: %d TxBytes: %d", 
        UdpProtoSocket.getRxBytes(), UdpProtoSocket.getTxBytes()));
    assertEquals(0, UdpProtoSocket.getErrorCount());
  }

}
