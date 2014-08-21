package se.locutus.departuredata;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;

import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.Clock;
import se.locutus.util.DepartureStatistics;
import se.locutus.util.ExceptionTracker;
import se.poochoo.ColorAdapter;
import se.poochoo.Statistics;

@Deprecated
public class Departure implements Comparable<Departure>{

  protected boolean realTime;
  protected long expireTime;
  protected int minutes = -1; 
  protected long expectedTime = 0;
  protected long timeTableTime = 0;

  public static final SimpleDateFormat TIMESTAMP = 
      new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

  protected String Destination = "";
  protected String LineNumber = "";
  protected String DisplayTime = "";
  protected String StopAreaName = null;
  protected TrafficType trafficType;
  protected int color = ColorAdapter.UNKNOWN_COLOR;
  protected Integer SiteId = null;

  public Departure() {};
  public Departure(Node node, long sid, boolean extractStopArea, TrafficType trafficType) {
    NodeList nodes = node.getChildNodes();
    this.trafficType = trafficType;
    String TimeTabledDateTime = "";
    String ExpectedDateTime = "";

    for (int i = 0; i < nodes.getLength(); i++) {
      Node n = nodes.item(i);
      String name = n.getNodeName();
      if (name.equals("StopAreaName") && extractStopArea) {
        StopAreaName = n.getTextContent();
      } else if (name.equals("SiteId")) {
        SiteId = Integer.parseInt(n.getTextContent());
      } else if (name.equals("TransportMode")) {
        // color = ColorAdapter.getColorFromDepartureProperties(trafficType, n.getTextContent());
      } else if (name.equals("Destination")) {
        Destination = n.getTextContent();
      } else if (name.equals("LineNumber")) {
        LineNumber = n.getTextContent();
      } else if (name.equals("TimeTabledDateTime")) {
        TimeTabledDateTime = n.getTextContent();
        Date d;
        try {
          d = TIMESTAMP.parse(TimeTabledDateTime);
          timeTableTime = d.getTime();
        } catch (ParseException e) {
          ExceptionTracker.reportException(e);
          e.printStackTrace();
          System.err.println("Xml elment:\n '" + n + "'");
        }
      } else if(name.equals("ExpectedDateTime")) {
        ExpectedDateTime = n.getTextContent();
        Date d;
        try {
          d = TIMESTAMP.parse(ExpectedDateTime);
          expectedTime = d.getTime();
        } catch (ParseException e) {
          ExceptionTracker.reportException(e);
          e.printStackTrace();
          System.err.println("Xml elment:\n '" + n + "'");
        }
      } else if (name.equals("DisplayTime")) {
        DisplayTime = n.getTextContent();
      }
    }
    realTime = !ExpectedDateTime.equals(TimeTabledDateTime);
    setProperties(sid);
  }

  protected void setProperties(long sid) {
    if (expectedTime != 0 || DisplayTime.contains("min")) {
      if (expectedTime != 0) {
        long diff = (expectedTime - Clock.currentTimeMillis())/1000; 
        minutes = (int)(diff/60);
      } else if (DisplayTime.contains(" ")) {
        String[] s = DisplayTime.split(" ");
        minutes = Integer.parseInt(s[0]);
      }
      //if we have minutes, expire after half the minute-time or if less than 3 minutes, in 35 seconds.
      if (minutes >= 0) {
        expireTime = Clock.currentTimeMillis() +  (minutes >=3 ? (minutes*60*1000)/2 : 35000);
      } else {
        expireTime = this.expectedTime + 35000;
      }
    } else {
      minutes = -1;
      //default to five minutes. 
      expireTime = Clock.currentTimeMillis() + (5*60*1000);
    }

    if(realTime && this.expectedTime != 0 && this.timeTableTime != 0)  {
      DepartureStatistics.registerDeparture(sid,
          LineNumber+" "+Destination, timeTableTime, expectedTime);
    }
  }

  public boolean isValid(Integer expectedSiteId) {
    if (expectedSiteId.equals(SiteId)) {
      return true;
    } else {
      Statistics.report("departureSiteIdMisMatch");
      return false;
    }
  }

  public String showText(boolean small) {
    StringBuilder b = new StringBuilder();
    if( small ) {
      b.append(Destination); b.append(" "); b.append(DisplayTime);
    } else {
      b.append(LineNumber); b.append(" "); b.append(Destination); b.append(" "); b.append(DisplayTime);
    }
    return b.toString();
  } 

  public boolean hasExpired(long currentTime) {
    return currentTime >= expireTime ;
  }

  public boolean matchesString(String s) {
    if( s.startsWith(LineNumber)) {
      return s.equals(LineNumber+" "+Destination);
    } else {
      return false;
    }
  }

  public String getDestination() {
    return Destination;
  }

  public String getLineNumber() {
    return LineNumber;
  }

  public String getDisplayTime() {
    return DisplayTime;
  }

  public int getMinute() {
    if( minutes < 0){
      return 0;
    }
    else return minutes;
  }

  public String getTTS(String lang, String min){
    if( lang.equals("sv"))
      return this.getSweTTS(min);
    else if( lang.equals("en"))
      return this.getEngTTS(min);
    else
      return this.getEngTTS(min);
  }

  public String getEngTTS(String min) {
    if( this.minutes < 0) {
      return "line "+this.LineNumber+" departs at "+this.DisplayTime.replace(":",  " ");
    } else {
      if( min.endsWith("m"))
        min = min.substring(0,min.length()-1)+" minutes";
      else
        min = min.replace("min", "minutes").replace("Nu","now");

      if( min.equals("now"))
            return "line "+this.LineNumber+" departs "+min;
          else
            return "line "+this.LineNumber+" departs in "+min;
    }
  }

  public String getSweTTS(String min) {
    if( this.minutes < 0) {
      return "linje "+this.LineNumber+" mot "+this.Destination+" avgår klockan "+this.DisplayTime.replace(":",  " och ");
    } else {
      if( min.endsWith("m"))
        min = min.substring(0,min.length()-1)+" minuter";
      else
        min = min.replace("min", "minuter");

      if( min.equals("Nu"))
        return "linje "+this.LineNumber+" mot "+this.Destination+" avgår "+min;
      else
        return "linje "+this.LineNumber+" mot "+this.Destination+" avgår om "+min;
    }
  }

  public String getMinutes(long createdTime, boolean small) {
    if( minutes < 0){
      if (small) {
        return getDisplayTime().replace(" min","m");
      } else {
        return getDisplayTime();
      }
    }
    int min = getTickedMinutes(createdTime);

    if(min < -5)
      expireTime = 0;

    if( min == 0)
      return "Nu";
    StringBuilder sb = new StringBuilder();
    sb.append(min);
    if( small )
      sb.append("m");
    else
      sb.append(" min");
    if(!realTime)
      sb.append(".");
    return sb.toString();
  }

  public int getTickedSeconds(long createTime) {
    long secs = (expectedTime - createTime)/1000;
    return (int)secs;
  }

  public int getTickedMinutes(long createTime) {
    long secs = (Clock.currentTimeMillis() - createTime)/1000;
    int min = minutes;
    min -= secs/60;
    secs -= min*60; 
    if( secs > 40 && min > 0)
      min--;
    return min;
  }

  public String toDisplayText(long createdTime, boolean small) {
    if( minutes < 0 ) {
      return showText(small);
    } else {
      StringBuilder s = new StringBuilder();

      if( small ) {
        s.append(Destination); s.append(" "); s.append(getMinutes(createdTime,small));
      } else { 
        s.append(LineNumber); s.append(" "); s.append(Destination); s.append(" "); s.append(getMinutes(createdTime,small));
      }
      return s.toString();
    }
  }

  public void putLine1(HashMap<String,Object> map, long createTime,
      long currentTime, boolean small, int minsec, String tts) {

    map.put("min", getMinutes(createTime,small));

    if (tts != null)
      map.put("tts", this.getTTS(tts, map.get("min").toString()));

    String linenr = getLineNumber();
    String dest = getDestination();
    String all = "";

    if( !small ){
      all = linenr + " " + dest;
    } else {
      all = dest;
    }

    map.put("line1", all);

    if (realTime && expectedTime != 0) {
      int secs = (int)((expectedTime - currentTime)/1000);
      if (secs <= minsec && secs >= 0) {
        if (small)
          map.put("secs", secs+"s");
        else
          map.put("secs", secs+" sek");
        map.put("s", secs);
      }
    }
  }

  @Override
  public String toString() {
      return showText(false);
  }

  @Override
  public int compareTo(Departure d1) {
    if( minutes == -1 && d1.minutes == -1)
      return DisplayTime.compareTo(d1.DisplayTime);
    if( minutes == -1 && d1.minutes != -1)
      return 1;
    if( minutes != -1 && d1.minutes == -1)
      return -1;

    return minutes-d1.minutes;
  }
  public boolean isRealTime() {
    return realTime;
  }
  public long getExpireTime() {
    return expireTime;
  }
  public int getMinutes() {
    return minutes;
  }
  public long getExpectedTime() {
    return expectedTime;
  }
  public long getTimeTableTime() {
    return timeTableTime;
  }
  public String getStopAreaName() {
    return StopAreaName;
  }
  public boolean hasStopAreaName() {
    return StopAreaName != null;
  }
  public TrafficType getTrafficType() {
    return trafficType;
  }
  public int getColor() {
    return color;
  }
}
