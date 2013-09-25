package se.poochoo;

import java.util.ArrayList;

public class BucketSaver<T, E> {
  private final int maxSize;
  private ArrayList<T> first = new ArrayList<T>();
  private ArrayList<E> second = new ArrayList<E>();

  public BucketSaver(int maxSize) {
    this.maxSize = maxSize;
  }

  public synchronized void addSample(T t, E e) {
    if (first.size() >= maxSize) {
      first.remove(0);
      second.remove(0);
    }
    first.add(t);
    second.add(e);
  }

  public T getFirst(int index) {
    return first.get(index);
  }

  public E getSecond(int index) {
    return second.get(index);
  }

  public int getSize() {
    return second.size();
  }
}
