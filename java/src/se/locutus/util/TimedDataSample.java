package se.locutus.util;

import java.util.Iterator;
import java.util.LinkedList;

public class TimedDataSample {
  private final int MaxSize;
  private final long CollectTime;

  private String event = null;
  private int count = 0;
  private long nextReset;
  private double avg = 0.0;

  private LinkedList<Entry<Double>> samples = new LinkedList<Entry<Double>>();

  private void AddSample() {
    long overTime = System.currentTimeMillis() - nextReset;
    int dummySamples = (int)(overTime / CollectTime);
    Entry<Double> e;
    while (dummySamples-- > 0) {
      e = new Entry<Double>(0, 0.0);
      if (event != null) {
        e.event = event;
        event = null;
      }
      samples.addFirst(e);
    }
    e = new Entry<Double>(count, avg);
    if (event != null)
      e.event = event;

    samples.addFirst(e);
    while (samples.size() > MaxSize) {
      samples.removeLast();
    }
    event = null;
    this.nextReset = System.currentTimeMillis() + CollectTime - overTime;
  }

  public TimedDataSample(int MaxSize, long CollectTime) {
    this.MaxSize = MaxSize;
    this.CollectTime = CollectTime;
    this.nextReset = System.currentTimeMillis() + CollectTime;
  }

  public Entry<Double> getFirstSample() {
    if (samples.size() > 0)
      return samples.getFirst();
    else
      return null;
  }

  public synchronized boolean Collect(double sample) {
    if (System.currentTimeMillis() > nextReset) {
      AddSample();
      avg = sample;
      count = 1;
      return true;
    } else {
      avg += (sample-avg) / (++count);
      return false;
    }
  }
  
  public void addEvent(String event) {
    this.event = event;
  }

  public Iterator<Entry<Double>> getIterator() {
    return samples.iterator();
  }
  
  @Override
  public String toString() {
    Entry<Double> e = samples.size() > 0 ? samples.getFirst() : null;
    if (e != null) {
      return e.count+":"+e.value;
    } else {
      return "No sample available";
    }
  }
}
