package se.locutus.util;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class ExceptionTracker {

  private static HashMap<String, Integer> exceptionCount = new HashMap<String, Integer>();
  private static HashMap<String, Throwable> exceptionSample = new HashMap<String, Throwable>();

  private static String toKey(Throwable e) {
    StackTraceElement stackTrace =  e.getStackTrace()[0];
    return stackTrace.getFileName() + ":" + stackTrace.getLineNumber();
  }

  public static synchronized void reportException(Throwable e) {
    String key = toKey(e);
    exceptionSample.put(key, e);
    Integer count = exceptionCount.get(key);
    if (count == null) {
      exceptionCount.put(key, 1);
    } else {
      exceptionCount.put(key, count + 1);
    }
  }

  public static HashMap<String, Integer> getExceptionCount() {
    return exceptionCount;
  }

  public static HashMap<String, Throwable> getExceptionSample() {
    return exceptionSample;
  }

  public synchronized static TreeMap<String, String> getStatistics() {
    TreeMap<String, String> map = new TreeMap<String, String>();
    if (exceptionCount.size() == 0) {
      map.put("Cool!", "No excpetion yet :)");
    }
    for (Map.Entry<String, Integer> entry : exceptionCount.entrySet()) {
      String value = entry.getValue() + ": " + exceptionSample.get(entry.getKey()).getMessage();
      map.put(entry.getKey(), value);
    }
    return map;
  }
}
