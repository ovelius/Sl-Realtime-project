package se.locutus.util;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import se.locutus.connection.RPCStat;
import se.locutus.departuredata.Departure;

public class Stat implements RPCStat  {

  private long started = 0;
  private long cacheHit =0;
  private long cacheMiss =0;
  private long threadWait =0;
  private int exceptions = 0;
  private long lastException = 0;
  private ArrayList<Throwable> exceptionList = new ArrayList<Throwable>();
  private String since;

  public static final long HOUR = 60*60*1000;
  public static final long MINUTE = 60*1000;
  private TimedDataSample minuteSamples = new TimedDataSample(60, MINUTE);
  private TimedDataSample pooChooMinuteSamples = new TimedDataSample(60, MINUTE);
  private TimedDataSample hourSamples = new TimedDataSample(48, HOUR);

  public static final SimpleDateFormat PRINTSTAMP = new SimpleDateFormat("yyyy.MM.dd");
  public static final SimpleDateFormat TIMESTAMP = new SimpleDateFormat("yyyy.MM.dd HH:mm");

  private static Stat inst;

  private Stat(String filename)  {
    Debug.addStat( this );
    Debug.addStat( new MemStatRPC() );
    started = Clock.currentTimeMillis();
  }

  private static void init() {
    inst = new Stat("./stats.txt");
  }

  @Deprecated
  public static void hit(){
    if( inst == null ) init();
    inst.cacheHit++;
  }

  @Deprecated
  public static void miss() {
    if( inst == null ) init();
    inst.cacheMiss++;
  }

  public static void execption(Throwable e) {
    if( inst == null ) init();
    inst.exceptions++;
    inst.lastException = Clock.currentTimeMillis();
    inst.exceptionList.add(e);
    if(inst.exceptionList.size() > 10) {
      inst.exceptionList.remove(0);
    }
  }

  public static void thread() {
    if( inst == null ) init();
    inst.threadWait++;
  }

  public static void responseTime(long ms) {
    if (inst == null) init();
    inst.minuteSamples.Collect(ms);
    inst.hourSamples.Collect(ms);
  }

  public static void pooChooResponseTime(long ms) {
    if (inst == null) init();
    inst.pooChooMinuteSamples.Collect(ms);
  }

  public static TimedDataSample getHourlyStat() {
    if (inst == null) init();
    return inst.hourSamples;
  }

  public static TimedDataSample getMinutelyStat() {
    if (inst == null) init();
    return inst.minuteSamples;
  }

  public static TimedDataSample getPooChooStats() {
    if (inst == null) init();
    return inst.pooChooMinuteSamples;
  }

  /**
   * Grab a piece of the server log.
   * @param map for storing the log.
   * @param offsetKB how many kB to grab.
   */
  public static void getTailLog(Map<String,String> map, int offsetKB) {
    File f1 = new File("./logs/catalina.out");
    File f2 = new File("catalina.out");
    File f3 = new File("../logs/catalina.out");
    File logfile = null;
    if(f1.exists()) {
      logfile = f1;
    } else if( f2.exists()) {
      logfile = f2;
    } else if( f3.exists()) {
      logfile = f3;
    }

    if(logfile != null && logfile.exists()) {
    RandomAccessFile logger;
    DecimalFormat df = new DecimalFormat("000");
      try {
        logger = new RandomAccessFile(logfile, "r");
        logger.seek( Math.max(0, logfile.length()-(offsetKB*1024)) );
        String line;
        int c = 999;
        while (c > 0 && (line = logger.readLine()) != null) {
          map.put( df.format(c--), line);
        }
      } catch (FileNotFoundException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      } catch (IOException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
    }
  }

  @Override
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {

    DecimalFormat df = new DecimalFormat("##.#");
    double hitRate = 100.0*(inst.cacheHit+inst.threadWait)/ (1.0*(inst.cacheMiss+inst.cacheHit+inst.threadWait));

    map.put("Since", inst.since);
    map.put("CacheHit", ""+inst.cacheHit);
    map.put("CacheMiss",""+inst.cacheMiss);
    map.put("ThreadWait", ""+inst.threadWait);
    map.put("HitRate", df.format(hitRate)+"%");
     map.put("UserExceptions",""+inst.exceptions);
    map.put("LastUserException",""+Departure.TIMESTAMP.format(inst.lastException));
    map.put("StartTime", Departure.TIMESTAMP.format(inst.started));
    map.put("RequestPerMin", inst.minuteSamples.toString());
    map.put("RequestPerHour", inst.hourSamples.toString());
    map.put("_cmdShowExceptions", "1");

    int showExceptions = Content.getInt(request, "ShowExceptions", 1);
    for(int i = 0; i<showExceptions && i<exceptionList.size(); i++) {
      Throwable t = exceptionList.get(i);
      for(int k = 0; k<t.getStackTrace().length && k<4; k++) {
        map.put("Ex"+i+"_"+k, t.getStackTrace()[k].toString());
      }

    }
  }



}
