package se.locutus.util;

import java.util.HashSet;

public class Debug {

  private static boolean debug = true;
  public static final HashSet<String> debugOnly = new HashSet<String>();

  static {
    debugOnly.add(Debug.class.getSimpleName());
  }

  public static void enableDebug(Class<?> c) {
    debugOnly.add(c.getSimpleName());
  }

  public static void disableDebug(Class<?> c) {
    debugOnly.remove(c.getSimpleName());
  }

  public static void enable() {
    debug = true;
    Debug.print(Debug.class, "Verbose debug ON");
  }

  public static void disable() {
    Debug.print(Debug.class, "Verbose debug OFF");
    debug = false;
  }

  public static boolean isOn() {
    return debug;
  }

  private static boolean logged(Class<?> log) {
    return debug || debugOnly.contains(log.getSimpleName());
  }

  public static void printFormat(Class<?> logClass, String format, Object ... objects) {
    if (logged(logClass)) {
      System.err.println(logClass.getSimpleName()+": "+String.format(format, objects));
    }
  }

  @Deprecated
  public static void print(Class<?> logClass, String s) {
    if (logged(logClass)) {
      System.err.println(logClass.getSimpleName()+": "+s);
    }
  }

  public static HashSet<String> getDebugOnly() {
    return debugOnly;
  }
}
