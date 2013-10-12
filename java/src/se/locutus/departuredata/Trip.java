package se.locutus.departuredata;

import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.DepartureRPC;
import se.locutus.MetroRPC;
import se.locutus.SynchronousDataFetcher;
import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.util.Clock;
import se.locutus.util.Debug;


import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class Trip implements Comparable<Trip> {

  class Transport {

    String line;
    String destination;
    String name;

    private String departureTime;
    private String departureDate;

    long departure;

    boolean first = false;

    boolean metro;
    String origin;
    double lat, lng;

    public Transport(Node item) {
      NodeList children = item.getChildNodes();
      for( int i =0; i<children.getLength();i++) {
        Node n = children.item(i);
        if( n.getNodeName().equals("Line")) {
          line = n.getTextContent();
        } else if( n.getNodeName().equals("Towards")) {
          destination = n.getTextContent();
        } else if( n.getNodeName().equals("Name")) {
          name = n.getTextContent();
        } else if( n.getNodeName().equals("Type")) {
          metro = n.getTextContent().equals("MET");
        }
      }
    }

    public boolean valid(long time) {
      Debug.print(Trip.class,"valid transport:"+this.departure+" vs "+time);

      return (this.departure+10*1000) > time;
    }

    public void setDeparture(String time, String date) {
      String timestamp = date+" "+time;



      Date start = new Date();
      try {
        start = TIMESTAMP.parse(timestamp);
      } catch (ParseException e) {
        e.printStackTrace();
      }
      this.departure = start.getTime();
    }

    @Override
    public String toString() {
      return origin;
    }
    public String toShort() {
      return line+" "+destination;
    }

    public Departure toRealTime(PositionMapping from, String tts,HashMap<String,Object> map) {
      String[] dep = new String[1];
      dep[0] = this.line+" "+this.destination;
      if( from != null) {
        if( this.metro) {
          //FIXME test this
          MetroDeparture d = SynchronousDataFetcher.getMetroInstance().getMatchingMetro(""+from.getSid(), this.destination, map,tts);
          return d;
        } else {
          Departure d = SynchronousDataFetcher.getDepartureInstance().getFirst(""+from.getSid(), dep, false, 0, tts,map);
          return d;
        }
      } else {
        return null;
      }
    }
  }

  /*
  <Transport>
  <Type>MET</Type>
  <Name>tunnelbanans röda linje 14</Name>
  <Line>14</Line>
  <Towards>Mörby centrum</Towards>
  </Transport>
  */

  private static final SimpleDateFormat TIMESTAMP = new SimpleDateFormat("dd.MM.yy HH:mm");
  private static final SimpleDateFormat PRINTSTAMP = new SimpleDateFormat("yyyy.MM.dd HH:mm");
  private static final SimpleDateFormat SHOWSTAMP = new SimpleDateFormat("HH:mm");

  //"yyyy.MM.dd G 'at' HH:mm:ss z
  private Long startTime;
  private Long stopTime;

  private boolean preserve;

  private ArrayList<Transport> allTransports = new ArrayList<Transport>();

  private long from,to;
  private double lat, lng;

  public void preserve() {
    this.preserve = true;
  }

  public boolean isPreserved(long time) {
    return this.preserve && this.stopTime > time;
  }

  public Trip(Node item, long from, long to, double la, double ln) {
    this.from = from;
    this.to = to;
    this.lat = la;
    this.lng = ln;
    NodeList nodes = item.getChildNodes();

    for( int i = 0; i<nodes.getLength(); i++) {

      Node n = nodes.item(i);
      //System.out.println("parsing node"+n);
      if( n.getNodeName().equals("Summary")) {
        NodeList children = n.getChildNodes();

        String DepartureDate = ""; //11.12.11
        String DepartureTime = ""; // 09:05 

        String ArrivalDate = ""; //11.12.11
        String ArrivalTime = ""; // 09:05 

        for( int j = 0; j<children.getLength(); j++) {

          Node child = children.item(j);
          //System.out.println("Child:"+child);
          if( child.getNodeName().equals("DepartureDate"))
            DepartureDate = child.getTextContent();
          else if( child.getNodeName().equals("DepartureTime"))
            DepartureTime = child.getTextContent();
          else if( child.getNodeName().equals("ArrivalDate"))
            ArrivalDate = child.getTextContent();
          else if( child.getNodeName().equals("ArrivalTime"))
            ArrivalTime = child.getTextContent();
        }

        String time = DepartureDate+" "+DepartureTime;
        String atime = ArrivalDate+" "+ArrivalTime;
        try {
          Date start = TIMESTAMP.parse(time);
          startTime = start.getTime();
          start = TIMESTAMP.parse(atime);
          stopTime = start.getTime();
        } catch (ParseException e) {
          e.printStackTrace();
        }

      } else if( n.getNodeName().equals("SubTrip")) {

      //  System.out.println("parsing subtrip"+n.toString());

        NodeList subTripInfo = n.getChildNodes();
        String origin = null;
        String departureTime = null, departureDate = null;
        double lat=0, lng =0;

        for( int j = 0; j<subTripInfo.getLength(); j++) {
          //System.out.println("subtrip node:"+subTripInfo.item(j));
          if(subTripInfo.item(j).getNodeName().equals("Transport")) {
            Transport t = new Transport(subTripInfo.item(j));
            t.origin = origin;
            if( allTransports.size() == 0)
              t.first = true;
            allTransports.add(t);
            t.lat = lat;
            t.lng = lng;
            t.setDeparture(departureTime, departureDate);
            t.departureTime = departureTime;
          } else if( subTripInfo.item(j).getNodeName().equals("Origin")){
            Node ns = subTripInfo.item(j);
            String slat = ns.getAttributes().getNamedItem("y").getTextContent();
            String slng = ns.getAttributes().getNamedItem("x").getTextContent();
            lat = Double.parseDouble(slat.substring(0,2)+"."+slat.substring(2));
            lng = Double.parseDouble(slng.substring(0,2)+"."+slng.substring(2));
            //System.out.println("trip coord:"+slat+" to "+lat);
            origin = ns.getTextContent();

          } else if( subTripInfo.item(j).getNodeName().equals("DepartureTime")) {
            departureTime = subTripInfo.item(j).getTextContent();
          }else if( subTripInfo.item(j).getNodeName().equals("DepartureDate")) {
            departureDate = subTripInfo.item(j).getTextContent();
          }

        }


      }
    }

    //System.out.println("Finished parsing trip.");
    //System.out.println("Starting at:"+PRINTSTAMP.format(this.startTime));
    //System.out.println("Stop at:"+PRINTSTAMP.format(this.stopTime));


  }

  /*<Summary>
    <Origin x="18035543" y="59315959">Hornstull</Origin>
    <Destination x="18061342" y="59331268">T-Centralen</Destination>
    <DepartureDate>11.12.11</DepartureDate>
    <DepartureTime>03:30</DepartureTime>
    <ArrivalDate>11.12.11</ArrivalDate>
    <ArrivalTime>03:38</ArrivalTime>
    <SubTrips>0</SubTrips>
    <Changes>0</Changes>
    <Duration>0:08</Duration>
    <PriceInfo>...</PriceInfo>
    <CO2>0,0</CO2>
    <MT6MessagesExist>0</MT6MessagesExist>
    <RTUMessagesExist>0</RTUMessagesExist>
    <RemarksExist>0</RemarksExist>
  </Summary>
<SubTrip>
  <Origin x="18035543" y="59315959">Hornstull</Origin>
  <Destination x="18061342" y="59331268">T-Centralen</Destination>
  <DepartureDate>11.12.11</DepartureDate>
  <DepartureTime>03:30</DepartureTime>
  <ArrivalDate>11.12.11</ArrivalDate>
  <ArrivalTime>03:38</ArrivalTime>
  <Transport>
  <Type>MET</Type>
  <Name>tunnelbanans röda linje 14</Name>
  <Line>14</Line>
  <Towards>Mörby centrum</Towards>
  </Transport>
  <IntermediateStopsQuery>
  http://reseplanerare.sl.se/bin/query.exe/sv?ident=8a.02949952.1323569994&seqnr=1&L=vs_xml&getIntermediateStops=C0-0:0
  </IntermediateStopsQuery>
</SubTrip>*/

  public long getFrom() {
    return from;
  }

  public long getTo() {
    return to;
  }

  public String getKey() {
    return SHOWSTAMP.format(startTime);
  }


  public Transport getNearestTransport(double lat, double lng) {


    int index = -1;

    long time = Clock.currentTimeMillis();

    for( int i =0; i<this.allTransports.size(); i++) {
      Transport t = this.allTransports.get(i);
      index = i;
      if( t.valid(time) ) break;
    }

    if( index == -1)
      return this.allTransports.get(this.allTransports.size()-1);
    else
      return this.allTransports.get(index);
     
  }

  public void toMap(Map<String,Object> map, boolean lock, double lat, double lng, String tts) {


    PositionMapping toPos = PositionQuery.getAndVerifyMapping(to);
    Transport t =  this.getNearestTransport(lat, lng);  ;

    PositionMapping.putTitle(t.origin, map, toPos, t.lat, t.lng, lat, lng);

    PositionMapping from = PositionQuery.getByName(t.origin);

    boolean rtSet = false;
    if( lock ) {
      map.put("expires", this.stopTime);


      if( from != null) {

        HashMap<String,Object> rtMap = new HashMap<String,Object>();
        Departure d = t.toRealTime(from, tts, rtMap);

        if( d != null ) {
          if( Math.abs(t.departure-d.getExpectedTime()) <= 180000) {
            t.departure = d.getExpectedTime();
            if( t.first )
              this.startTime = d.getExpectedTime();
          }

          //Debug.print("Realtime available"+d);

          if( Math.abs(t.departure-d.getExpectedTime()) < (5*60*1000) && !rtMap.containsKey("notraffic") && rtMap.containsKey("line1")) {
            map.put("min",rtMap.get("min"));
            map.put("line1",rtMap.get("line1"));
            rtSet = true;
          }
        }
        Debug.print(Trip.class,"Realtime available"+d+" from null:"+(from == null)+" departure null:"+(d==null));
      }
    } else {
      map.put("lng", t.lng);
      map.put("lat", t.lat);
      ArrayList<String> names = new ArrayList<String>();
      names.add("'"+t.origin+"'");
      names.add("'"+t.origin+"'");
      map.put("nameSplit", names);
    }
    if( !rtSet) {
      map.put("line1",t.toShort());
      map.put("min", t.departureTime);
    }



    map.put("dataAge", "0");

    map.put("from", this.from);


    //PositionMapping toPos= PositionCache.getAndVerifyMapping(to);

    StringBuilder b = new StringBuilder("Ankomst:");
    b.append(SHOWSTAMP.format(stopTime));
    b.append(" Resväg:");

    long time = Clock.currentTimeMillis();

    for( int i =0; i<this.allTransports.size(); i++) {

      if( !this.allTransports.get(i).valid(time)) continue;

      b.append(this.allTransports.get(i));
      b.append(" ");
      b.append(this.allTransports.get(i).departureTime);

      if( i != this.allTransports.size()-1)
      b.append(" - ");
    }


    map.put("line2",b.toString());
  }

  public boolean valid(long time) {
    return (startTime+(3*60*1000)) > time;
  }

  @Override
  public int compareTo(Trip arg0) {
    //FIXME something else?
    int i = this.stopTime.compareTo(arg0.stopTime);

    if( i == 0) {
      Double d =  (double)PositionQuery.getAndVerifyMapping(from).getRealDistance(this.lat, this.lng);
      Double d2 = (double)PositionQuery.getAndVerifyMapping(arg0.from).getRealDistance(this.lat, this.lng);
      return d.compareTo(d2);
    } else
    return i; 
  }

  @Override
  public String toString() {
    return PRINTSTAMP.format( this.startTime )+" "+this.allTransports;
  }

}
