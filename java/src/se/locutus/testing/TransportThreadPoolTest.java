package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import se.locutus.udp.TransportThreadPool;

public class TransportThreadPoolTest {

  @Test
  public void testBasicSetup() throws InterruptedException {
    int threadCount = 30;
    TransportThreadPool pool = new TransportThreadPool(threadCount, new Runnable() {
      @Override
      public void run() {
        System.err.println("My name is : " + Thread.currentThread().toString());
        try {
          Thread.sleep(3000);
        } catch (InterruptedException e) {
          // TODO Auto-generated catch block
          e.printStackTrace();
        }
      }
    });
    pool.start();
    assertEquals(pool.getRunningThreads(), threadCount);
    pool.stop();
    Thread.sleep(4000);
    assertEquals(pool.getRunningThreads(), 0);
  }

}
