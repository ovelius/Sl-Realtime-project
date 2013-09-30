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

  private static String builderStackTrace(Throwable t) {
    StringBuilder sb = new StringBuilder();
    int count = 0;
    for (StackTraceElement el : t.getStackTrace()) {
      sb.append(el.getClassName());
      sb.append(".");
      sb.append(el.getMethodName());
      sb.append(":");
      sb.append(el.getLineNumber());
      sb.append("\n");
      if (count++ > 4) {
        break;
      }
    }
    return sb.toString();
  }

  public synchronized static TreeMap<String, String> getStatistics() {
    TreeMap<String, String> map = new TreeMap<String, String>();
    if (exceptionCount.size() == 0) {
      map.put("Cool!", "No excpetion yet :)");
    }
    for (Map.Entry<String, Integer> entry : exceptionCount.entrySet()) {
      Throwable t =  exceptionSample.get(entry.getKey());
      String value = entry.getValue() + ": " +t.getMessage()
          + "\n" + builderStackTrace(t);
      map.put(entry.getKey(), value);
    }
    return map;
  }
}
