package se.locutus.util;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;
import java.util.Scanner;

import javax.servlet.http.HttpServletRequest;

import se.locutus.Departure;
import se.locutus.connection.RPCStat;

public class Stat extends Thread implements RPCStat  {
	
	private long cacheHit =0;
	private long cacheMiss =0;	
	private long threadWait =0;
	private int exceptions = 0;
	private long lastException = 0;
	private ArrayList<Throwable> exceptionList = new ArrayList<Throwable>();
	private String fileName;
	private String since;
	
  public static final long HOUR = 60*60*1000;
  public static final long MINUTE = 60*1000;
	private TimedDataSample minuteSamples = new TimedDataSample(60, MINUTE);
	private TimedDataSample hourSamples = new TimedDataSample(48, HOUR);

  public static final SimpleDateFormat PRINTSTAMP = new SimpleDateFormat("yyyy.MM.dd");
  public static final SimpleDateFormat TIMESTAMP = new SimpleDateFormat("yyyy.MM.dd HH:mm");
	
	private static Stat inst;
	
	private Stat(String filename)  {
		this.fileName = filename;
		File f = new File(filename);
		if( f.exists() ) {
			try {
				Scanner s = new Scanner(f);
				since = s.nextLine();				
				cacheHit = s.nextLong();
				cacheMiss = s.nextLong();
				threadWait = s.nextLong();
				s.close();
			} catch (Exception e) {				
				e.printStackTrace();
				since = PRINTSTAMP.format(new Date());
				try { run(); } catch(Exception eg) {};
			}
			
		} else {
			since = PRINTSTAMP.format(new Date());
		}
		Debug.addStat( this );
		Debug.addStat( new MemStatRPC() );
		Runtime.getRuntime().addShutdownHook(this);
	}
	
	public void run() {
		
		if( since == null) return;
		try {
		File f = new File(fileName);
		f.delete();
		
		f.createNewFile();
		
		FileWriter w = new FileWriter(f);
		w.write(since+"\n");
		w.write(cacheHit+" "+cacheMiss+" "+threadWait);
		w.close();
		
		since = null;
		} catch (IOException e) {
			Debug.print(Stat.class, "Could not create stat file: "+e.toString());
			//e.printStackTrace();
		}
		
	}
	
	private static void init() {
		
		inst = new Stat("./stats.txt");
	}
	
	public static void stopStat() {
		if( inst != null) inst.start();
	}
	
	public static void hit(){
		if( inst == null ) init();
		inst.cacheHit++;
	}
	
	public static void miss() {
		if( inst == null ) init();
		inst.cacheMiss++;	
	}
	
	public static void execption(Throwable e) {
		if( inst == null ) init();
		inst.exceptions++;
		inst.lastException = System.currentTimeMillis();
		inst.exceptionList.add(e);
		if(inst.exceptionList.size() > 10) {
			inst.exceptionList.remove(0);
		}
	}
	
	public static void thread() {
		if( inst == null ) init();
		inst.threadWait++;
	}
	
	public void writeHour(int count) {
		
		try {
		File f = new File("hourstat.txt");
		if( !f.exists())		
			f.createNewFile();
		
			FileWriter w = new FileWriter(f, true);
			
			w.write(TIMESTAMP.format(new Date()));
			w.write(" ");
			w.write(""+count);
			w.write("\n");
			w.close();
		}catch(Exception e) {
			Debug.print(Stat.class, "Could not create stat file: "+e.toString());
			//e.printStackTrace();
		}
		
	}
	
	public static void responseTime(long ms) {
		if (inst == null) init();
		inst.minuteSamples.Collect(ms);
		inst.hourSamples.Collect(ms);
	}

	public static TimedDataSample getHourlyStat() {
	  if (inst == null) init();
	  return inst.hourSamples;
	}
	
	public static TimedDataSample getMinutelyStat() {
	  if (inst == null) init();
    return inst.minuteSamples;
  }
	
	public static void getTailLog(Map<String,String> map, int offsetKB) {
		File f1 = new File("./logs/catalina.out");
		File f2 = new File("catallina.out");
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
