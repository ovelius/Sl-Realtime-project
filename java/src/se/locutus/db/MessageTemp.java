package se.locutus.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;

import se.locutus.util.Clock;
import se.locutus.util.Debug;

public class MessageTemp implements Comparable<MessageTemp> {
  private String nr;
  private String text;
  private String url;
  private long start,stop;
  
  private boolean initialized = false;
  
  public static final SimpleDateFormat PRINTSTAMP = new SimpleDateFormat("yyyy.MM.dd HH:mm");
  public static HashMap<String,String> badWordsReplace = new HashMap<String,String>();
  
  
  public long getStart() {
    return start;
  }


  public String getText() {
    return text;
  }


  private static LinkedList<MessageTemp> queue;
  
  private static synchronized void fillQueue() {
    if( queue == null) {
      queue = new LinkedList<MessageTemp>();
      try {
        Connection connection =  SQLWrapper.PROVIDER.get();
        PreparedStatement p = connection.prepareStatement("SELECT * from messagetemp WHERE stop > ?");
        p.setLong(1, Clock.currentTimeMillis());
        ResultSet rs = p.executeQuery();
        while(rs.next()) {
          queue.add(new MessageTemp(rs));
        }
        connection.close();
      }  catch (SQLException e) {
      // TODO Auto-generated catch block
        e.printStackTrace();
      }
      Collections.sort(queue);
      
      badWordsReplace.put("bajs", "blomma");
      badWordsReplace.put("skit", "blomma");
      badWordsReplace.put("kuk", "anka");
      badWordsReplace.put("penis", "anka");
      badWordsReplace.put("balle", "anka");
      badWordsReplace.put("fitta", "anka");
      badWordsReplace.put("hora", "kram");
      badWordsReplace.put("slyna", "hund");
      badWordsReplace.put("satans", "ankans");
      badWordsReplace.put("luder", "kram");
      badWordsReplace.put("j�vla", "k�ra");
      badWordsReplace.put("helvete", "himmel");
      badWordsReplace.put("piss", "saft");
      badWordsReplace.put("fuck", "fint");
      badWordsReplace.put("knulla", "kramas");
      badWordsReplace.put("bajsa", "kramas");
      badWordsReplace.put("neger", "s�tnos");
      badWordsReplace.put("negrer", "ankor");
      badWordsReplace.put("fuckoff", "kramkalas");
      
      
      
    }
  }
  /*private static synchronized void storeQueue() {
    if( queue != null) {
      for( MessageTemp t : queue) {
        t.save();
      }
      queue = null;
    }
  }*/
  
  
  public void toJSON( HashMap<String,Object> map) {
    if( this.initialized) {
      map.put("msg", text);
      if( this.url != null && this.url.startsWith("http://"))
        map.put("url", url);
    }
  }
  
  
  public static void deleteCurrent() {
    if( queue != null)
      queue.removeFirst();
  }
  
  /**
   * Schedule a message to be displayed. Return true if scheduled now
   * @param t
   * @return
   */
  public static synchronized boolean scheduleMessage(MessageTemp t){
    if( queue == null )
      fillQueue();
    boolean now = t.setStartStopTime();
    t.save();
    queue.add(t);
    Collections.sort(queue);
    
    time = 0;
    
    return now;
  }
  
  public static void getStatistics(HashMap<String, String> map) {
    if( queue == null )
      fillQueue();
    for( MessageTemp t : queue ) {
      map.put(t.nr, t.toString());
    }    
  }
  
  private static MessageTemp current;
  private static long time;
  
  /**
   * return the message that should be displayed currently
   * @return
   */
  public static MessageTemp getCurrentMessage() {
    
    if( time > Clock.currentTimeMillis())
      return current;
    if( queue == null )
      fillQueue();
    
    if( queue.size() == 0) return null;
    
    Debug.printFormat(MessageTemp.class,"queue of size: %s", queue.size()); 
    
    synchronized( queue ) {    
      
      if( queue.size() > 0) {
      
        while( !queue.getFirst().valid() ) {
          queue.removeFirst();
        }
      
        if( queue.size() > 0) {
          long t = Clock.currentTimeMillis();
          time = t+120000;
          current = queue.getFirst();
          if( current.start > t ) {            
            current = null;
          }  
            
          return current;
        }else
          return null;
      
      } else {
        return null;
      }
    }
  }
  
  
  
  public MessageTemp(ResultSet rs) {
    try {
        text = rs.getString("message");
        start = rs.getLong("start");
        stop = rs.getLong("stop");
        nr = rs.getString("nr");
        url = rs.getString("url");
        initialized = true;
    } catch (SQLException e) {      
      e.printStackTrace();
    }
  }

  private static final SimpleDateFormat SHOWSTAMP = new SimpleDateFormat("HH:mm");
  private static final SimpleDateFormat HOURSTAMP = new SimpleDateFormat("HH");
  
  
  @Override
  public int compareTo(MessageTemp arg0) {
    Long s = start;
    Long st = arg0.start;
    return s.compareTo(st);
  }
  
  public static long DEFAULT_VALID_TIME = 8*60*60000;
  public static long MIN_DISPLAY_TIME = 5*60*60*1000;
  //public static long MIN_DISPLAY_TIME = 2*60*60*1000;
  
  public boolean valid(){
    return this.stop > Clock.currentTimeMillis();
  }
  
  public static long nextTime(long t){
    String d = MessageTemp.HOURSTAMP.format(new Date(t));
    int h = Integer.parseInt(d);
    
    if( h > 21 ){
      int hp = 24-h;
      return t+((6+hp)*60*60000);
    } else if( h < 7) {
      int hp = 7-h;
      return t+((hp)*60*60000);
    } else
      return t;
  }
  
  public boolean setStartStopTime() {
  
    
    this.initialized = true;
    
    if(queue.size() == 0) {
      this.start = Clock.currentTimeMillis();
      this.stop = this.start + DEFAULT_VALID_TIME;
      return true;
    } else {
      MessageTemp t = queue.getLast();
      if( t.stop - t.start > MIN_DISPLAY_TIME) {
        t.stop = t.start + MIN_DISPLAY_TIME;
        t.save();
      }
      
      this.start = nextTime( t.stop );
      this.stop = start + DEFAULT_VALID_TIME;
      
      if( !t.valid()) return true;
    }
    
    
    
    return false;
  
  }
  
  public MessageTemp(String nr, String text) {
    this.nr = nr;
    
    
    if( queue == null)
      MessageTemp.fillQueue();
    
    int start = 0;
    
    String[] t = text.split(" ");
    if(t[0].startsWith("http://")) {
      this.url = t[0];
      start++;
    }
    
    
    this.text = "";
    while(start< t.length) {
      String s = t[start];
      if( MessageTemp.badWordsReplace.containsKey(s.toLowerCase())) {
        this.text= this.text+" "+badWordsReplace.get(s.toLowerCase());
      } else {
        this.text = this.text+" "+s;
      }
      start++;
    }
    
    this.text = this.text.trim();
    
    
  }

  public boolean isInitialized() {
    return this.initialized;
  }
  
  public boolean save() {
    String sql = "INSERT INTO `messagetemp` (message,start,stop,nr) VALUES (?,?,?,?, ?) ON DUPLICATE KEY UPDATE "+
     "message = VALUES(message), start = VALUES(start), stop= VALUES(stop), nr= VALUES(nr), url=VALUES(url);";
    try {
      Connection connection =  SQLWrapper.PROVIDER.get();
      PreparedStatement p = connection.prepareStatement(sql);
      p.setString(1, text);    
      p.setLong(2, start);
      p.setLong(3, stop);
      p.setString(4, nr);
      p.setString(5, url);
      boolean success = p.executeUpdate() == 1;
      connection.close();
      return success;
    } catch (SQLException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
      return false;
    }
  }

  @Override
  public String toString() {
    String s = PRINTSTAMP.format(new Date(this.start));
    String st = PRINTSTAMP.format(new Date(this.stop));
    return nr+":"+text+" ("+s+" - "+st+") valid:"+initialized;
  }
}
