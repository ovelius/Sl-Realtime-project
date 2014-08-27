package se.locutus.util;

import java.util.Iterator;
import java.util.LinkedList;

public class TimedDataSample {
  private final java.time.Clock clock;
  private final int maxSize;
  private final long collectTimeMillis;

  private String event = null;
  private int count = 0;
  private long nextReset;
  private double avg = 0.0;

  private final LinkedList<Entry<Double>> samples = new LinkedList<Entry<Double>>();

  private void AddSample() {
    long overTime = clock.millis() - nextReset;
    int dummySamples = (int)(overTime / collectTimeMillis);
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
    while (samples.size() > maxSize) {
      samples.removeLast();
    }
    event = null;
    this.nextReset = clock.millis() + collectTimeMillis - overTime;
  }

  public TimedDataSample(java.time.Clock clock, int MaxSize, long collectTimeMillis) {
    this.clock = clock;
    this.maxSize = MaxSize;
    this.collectTimeMillis = collectTimeMillis;
    this.nextReset = clock.millis() + collectTimeMillis;
  }

  public Entry<Double> getFirstSample() {
    if (samples.size() > 0)
      return samples.getFirst();
    else
      return null;
  }

  public synchronized boolean collect(double sampleSeconds) {
    if (clock.millis() > nextReset) {
      AddSample();
      avg = sampleSeconds;
      count = 1;
      return true;
    } else {
      avg += (sampleSeconds-avg) / (++count);
      return false;
    }
  }

  public void addEvent(String event) {
    this.event = event;
  }

  public Iterator<Entry<Double>> getIterator() {
    return samples.iterator();
  }

  public double getCurrentAverage() {
    return avg;
  }

  public int getCurrentCount() {
    return count;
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

  public LinkedList<Entry<Double>> getSamples() {
    return samples;
  }
}
