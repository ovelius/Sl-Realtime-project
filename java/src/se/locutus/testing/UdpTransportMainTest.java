package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.Executors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import se.locutus.DepartureRPC;
import se.locutus.proto.Messages.RequestData;
import se.locutus.udp.UdpTransportMain;

public class UdpTransportMainTest extends UdpProtoSocketTest {

  private UdpTransportMain udpTransportMain;

  @Override
  @Before
  public void setUp() throws Exception {
    super.setUp();
    udpTransportMain = new UdpTransportMain(20, UdpTransportMain.LISTEN_PORT, Executors.newSingleThreadExecutor());
    udpTransportMain.registerHandlersAndStart(new DepartureRPC());
  }

  @Override
  @After
  public void tearDown() {
    super.tearDown();
    udpTransportMain.shutdown();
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
        @Override
        public void run() {
          for (int k = 0; k < 100; k++) {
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
  }

}
