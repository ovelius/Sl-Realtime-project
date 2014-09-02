package se.locutus.udp;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;

import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

public class TransportThreadPool {

  private final List<InternalThread> threads;
  private final Callable<Boolean> callable;
  private AtomicInteger runningThreads;

  public TransportThreadPool(int count, Callable<Boolean> callable) {
    this.callable = callable;
    threads = new ArrayList<InternalThread>();
    for (int i = 0; i <count; ++i) {
      threads.add(new InternalThread(i));
    }
    Debug.printFormat(getClass(), "Created ThreadPool with %s threads.", count);
  }

  public synchronized void start() {
    for (InternalThread t : threads) {
      t.start();
    }
    runningThreads = new AtomicInteger(threads.size());
  }

  public synchronized void stop() {
    for (InternalThread t : threads) {
      t.stopThread();
    }
  }

  public int getRunningThreads() {
    return this.runningThreads.get();
  }

  private class InternalThread extends Thread {
    private boolean running = true;

    public InternalThread(int id) {
      super("TransportThreadPool" + id);
    }
    public void stopThread() {
      running = false;
    }

    @Override
    public void run() {
      while (running) {
        try {
          if (callable.call()) {
            stopThread();
          }
        } catch (Exception e) {
          ExceptionTracker.reportException(e);
          e.printStackTrace();
        }
      }
      TransportThreadPool.this.runningThreads.decrementAndGet();
    }
  }
}
