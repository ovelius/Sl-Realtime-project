package se.locutus.util;

public class Entry<K> {
  public int count;
  public K value;
  public String event = null;

  public Entry(int id, K value) {
    this.count = id;
    this.value = value;
  }
}
