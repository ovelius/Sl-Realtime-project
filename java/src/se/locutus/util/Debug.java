package se.locutus.util;

import java.util.HashSet;

import com.google.common.collect.ImmutableSet;
import com.google.inject.Singleton;

@Singleton
public class Debug {

  private static boolean debug = true;
  public static final HashSet<String> debugOnly = new HashSet<String>();

  static {
    debugOnly.add(Debug.class.getName());
  }

  public void enableDebug(Class<?> c) {
    debugOnly.add(c.getName());
  }

  public void disableDebug(Class<?> c) {
    debugOnly.remove(c.getName());
  }

  public boolean isLogging(String klass) {
    return debugOnly.contains(debugOnly);
  }

  public ImmutableSet<String> debugSet() {
    return ImmutableSet.copyOf(debugOnly);
  }

  public void enableDebug(String className) throws ClassNotFoundException {
    Class.forName(className);
    debugOnly.add(className);
  }

  public void disableDebug(String className) throws ClassNotFoundException {
    Class.forName(className);
    debugOnly.remove(className);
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
    return debug || debugOnly.contains(log.getName());
  }

  public static void printFormat(Class<?> logClass, String format, Object ... objects) {
    if (logged(logClass)) {
      System.err.println(String.format("%s: %s", logClass.getSimpleName(), String.format(format, objects)));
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
