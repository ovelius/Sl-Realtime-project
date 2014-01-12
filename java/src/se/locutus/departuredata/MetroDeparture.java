package se.locutus.departuredata;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.util.Clock;
import se.poochoo.ColorAdapter;

public class MetroDeparture extends Departure {

  protected String DisplayRow1 = "";
  protected String DisplayRow2 = "";
  protected String line1 = "";
  protected Long line2CreateTime;

  public static final Pattern MINMATCH = Pattern.compile("\\s\\d+?\\smin\\.?");
  public static final Pattern TIMEMATCH = Pattern.compile("\\s(\\d?\\d:\\d\\d)");

  private HashMap<String, Integer> minReplace = new HashMap<String,Integer>();

  public MetroDeparture(Node node, boolean extractStationName) {
    super();
    NodeList nodes = node.getChildNodes();

    for( int i = 0; i<nodes.getLength(); i++) {
      Node n = nodes.item(i);
      if (n.getNodeName().equals("SiteId")) {
        SiteId = Integer.parseInt(n.getTextContent());
      } else if (n.getNodeName().equals("GroupOfLine")) {
        color = ColorAdapter.getColorForMetro(n.getTextContent());
      } else if (n.getNodeName().equals("DisplayRow1")) {
        DisplayRow1 = n.getTextContent();
      } else if( n.getNodeName().equals("DisplayRow2")) {
        DisplayRow2 = n.getTextContent();
      } else if (extractStationName && n.getNodeName().equals("StationName")) {
        StopAreaName = n.getTextContent();
      }
    }
    setProperties();
  }

  protected void setProperties() {
    realTime = true;
    minutes = Integer.MAX_VALUE;
    feedMatch(DisplayRow1 , true);
    feedMatch(DisplayRow2 , false);

    // Sanitize line1.
    line1 = DisplayRow1.replaceAll("Kort\\s?tåg", "")
        .replaceAll("\\d+ min\\.?", "")
        .replaceAll("\\d\\d:\\d\\d", "")
        .replaceAll(" +", " ")
        .trim();

    if (minutes < Integer.MAX_VALUE) {
      expireTime = Clock.currentTimeMillis() +  (minutes > 3 ? (minutes*60*1000)/2 : 30000); 
    } else {
      // Default to thirty seconds
      expireTime = Clock.currentTimeMillis() + (30*1000);
    }
  }

  public MetroDeparture() {
    super();
  }

  public boolean minutesAvailable() {
    return minutes != Integer.MAX_VALUE;
  }
 
  public String timeMatch() {
    Matcher m = TIMEMATCH.matcher(DisplayRow1);
    if (m.find()) {
      return m.group(1);
    } else {
      return "";
    }
  }

  @Override
  public String getMinutes(long createdTime, boolean small) {
    if (minutesAvailable()) {
      int min = getTickedMinutes(createdTime);
      if (min == 0)
        return "Nu";

      StringBuilder sb = new StringBuilder();
      sb.append(min);
      if (small)
        sb.append("m");
      else
        sb.append(" min");
      if (!realTime) {
        sb.append(".");
      }
      return sb.toString();
    } else {
      return timeMatch();
    }
  }

  @Override
  public int getTickedMinutes(long createTime) {
    if (minutes == Integer.MAX_VALUE) {
      return 0;
    }
    long secs = (Clock.currentTimeMillis() - createTime)/1000;
    int min = minutes;
    min -= secs/60;
    secs -= min*60; 
    if( secs > 40 && min > 0)
      min--;
    return min;
  }

  public String getLine()  {
    return this.DisplayRow1+" "+this.DisplayRow2;
  }

  private String replaceLine2Minutes(long createdTime, boolean small) {
    String line = DisplayRow2;
    if (hasLine2CreateTime()) {
      createdTime = line2CreateTime;
    }
    for(String smin : this.minReplace.keySet()) {
      long secs = (Clock.currentTimeMillis() - createdTime)/1000;
      int min = minReplace.get(smin);
      min -= secs/60;
      secs -= min*60; 

      if( secs > 40 && min > 0)
        min--;

      String rmin = min+" min";

      line =  line.replaceAll(smin, rmin);
    }

    if (small) {
      line = line.replaceAll("\\smin", "m");
      line = line.replaceAll("[^\\s]\\d+\\s", "");
    }

    return line;
  }

  @Override
  public String getTTS(String lang, String min){
    try {
      int i = this.DisplayRow1.indexOf(" ");
      int s = this.DisplayRow1.lastIndexOf(" ");
      String line = this.DisplayRow1.substring(0,i);
      String dest = this.DisplayRow1.substring(i+1,s-1);
  
      if( lang.equals("sv"))
        return this.getSweTTS(line,dest,min);
      else if( lang.equals("en"))
        return this.getEngTTS(line,dest,min);
      else
        return this.getEngTTS(line,dest,min);

    } catch(Exception e) {
      return null;
    }
  }

  public String getEngTTS(String line, String dest, String min) {
    if( this.minutes < 0) {
      return "line "+line+" departs at "+DisplayTime.replace(":",  " ");
    } else {
      if( min.endsWith("m"))
        min = min.substring(0,min.length()-1)+" minutes";
      else
        min = min.replace("min", "minutes").replace("Nu","now");

      if (min.equals("now"))
        return "line "+line+" departs "+min;
      else
        return "line "+line+" departs in "+min;
    }
  }

  public String getSweTTS(String line,String  dst,String min) {
    if( this.minutes < 0) {
      return "linje "+line+" mot "+dst+" avgår klockan "+DisplayTime.replace(":",  " och ");
    } else {
      if( min.endsWith("m"))
        min = min.substring(0,min.length()-1)+" minuter";
      else
        min = min.replace("min", "minuter");

      if( min.equals("Nu"))
        return "linje "+line+" mot "+dst+" avgår "+min;
      else
        return "linje "+line+" mot "+dst+" avgår om "+min;
    }
  }

  @Override
  public void putLine1(HashMap<String, Object> map, long createTime,
      long currentTime, boolean small, int minsec, String tts) {
    map.put("min", this.getMinutes(createTime, small));
    map.put("line1", line1);
  }

  public void toJSON(long createdTime, boolean small,
                     Map<String, Object> map) {
    map.put("min", getMinutes(createdTime, small));
    if (small) {
      map.put("line1", line1.replaceAll("^\\d+\\s*", ""));
    } else {
      map.put("line1", line1);
    }
    map.put("line2", replaceLine2Minutes(createdTime, small));
    map.put("dataAge", "0");
  }

  public boolean hasLine2Minutes() {
    return !minReplace.isEmpty();
  }

  public int minLine2Minutes() {
    int v = Integer.MAX_VALUE;
    for (Integer i : minReplace.values()) {
      v = Math.min(i, v);
    }
    return v;
  }

  private void feedMatch(String data, boolean set) {
    Matcher m = MINMATCH.matcher(data);
    while (m.find()) {
      String s = data.substring(m.start() + 1, m.end());
      String[] ss = s.split(" ");

      int min = Integer.parseInt(ss[0]);
      if (min < minutes && set) {
        minutes = min;
        expectedTime = Clock.currentTimeMillis() + (minutes*60*1000);
        realTime = !s.endsWith(".");
      } else {
        minReplace.put(s, min);   
      }
    }
  }

  public boolean hasLine2CreateTime() {
    return this.line2CreateTime != null;
  }

  public Long getLine2CreateTime() {
    return this.line2CreateTime;
  }

  public void setLine2CreateTime(Long createTime) {
    this.line2CreateTime = createTime;
  }
  
  public void copyLine2From(MetroDeparture departure) {
    this.DisplayRow2 = departure.DisplayRow2;
    this.minReplace = departure.minReplace;
  }

  public String getLine1() {
    return line1;
  }

  public String getDisplayRow1() {
    return DisplayRow1;
  }

  public String getDisplayRow2() {
    return DisplayRow2;
  }

  @Override
  public String toString() {
    return this.DisplayRow1+"\n"+this.DisplayRow2;
  }
}

