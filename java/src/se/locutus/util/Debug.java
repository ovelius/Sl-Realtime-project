package se.locutus.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;

import javax.servlet.http.HttpServletRequest;

import se.locutus.connection.RPCStat;

public class Debug {

  private static ArrayList<RPCStat> stats = new ArrayList<RPCStat>();
  public static void messageRPCs(HttpServletRequest req) {
    TreeMap<String,String>stat = new TreeMap<String,String>();
    for(RPCStat rpc : stats) {
      rpc.getStatistics(stat, req, true);
    }
    if(req.getParameter("Debug") != null)
    debug = "true".equals(req.getParameter("Debug"));
  }
  public static void addStat(RPCStat st) {
    stats.add(st);
  }
  public static Map<String, TreeMap<String,String>> getAllStats(HttpServletRequest req) {
    TreeMap<String, TreeMap<String,String>> data = new TreeMap<String, TreeMap<String,String>>();
    for(RPCStat rpc : stats) {
      TreeMap<String,String>stat = new TreeMap<String,String>();
      if(rpc != null) {
        rpc.getStatistics(stat, req, false);
        data.put(rpc.getClass().getName(), stat);
      }
    }
    data.put(ExceptionTracker.class.getSimpleName(), ExceptionTracker.getStatistics());

    TreeMap<String,String>stat = new TreeMap<String,String>();
    stat.put("_cmdDebug", ""+debug);
    data.put(Debug.class.getName(), stat);
    return data;
  }

  private static boolean debug = false;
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
