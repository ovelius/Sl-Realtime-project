package se.locutus.departuredata;

import java.util.ArrayList;
import java.util.HashMap;


import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionQuery;
import se.locutus.db.PositionMapping;
import se.locutus.db.StopDataDedup;
import se.locutus.db.TrafficTypes;
import se.locutus.util.Clock;
import se.locutus.util.Constants;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.ExceptionTracker;

public class MetroDepartures extends Departures {
  @Override
  public boolean hasExpired(String[] deps) {
    throw new RuntimeException("Dont use this!");
  }

  public MetroDepartures(String siteId) {
    super();
    try {
      sid = Long.valueOf(siteId);
      sid = maybeTranslateToOtherSid(sid);
      Document doc = DocumentManager.getDocument(buildURI(sid));
      createTime = Clock.currentTimeMillis();

      NodeList nodes = doc.getElementsByTagName("Departure"); // Root element.
      Node main = nodes.item(0); //"Metros" node

      if (main != null) {
        nodes = main.getChildNodes();
        for (int i = 0; i< nodes.getLength(); i++) {
          if (nodes.item(i).getNodeName().equals("Metros")) {
            main = nodes.item(i);
            break;
          }
        }
        nodes = main.getChildNodes(); // the "Metro" nodes

        for (int i =0; i<nodes.getLength(); i++) {  
          if (nodes.item(i).getNodeName().equals("Metro")) {
            MetroDeparture metroDeparture = new MetroDeparture(nodes.item(i), stopAreaName == null);
            if (metroDeparture.hasStopAreaName()) {
              stopAreaName = metroDeparture.getStopAreaName();
            }
            departures.add(metroDeparture);
          }
        }
      }

      PositionMapping m =
          PositionQuery.getAndVerifyMapping(Long.parseLong(siteId));
      if (m != null) {
        boolean hasMetro = departures.size() > 0;
        // This stop has metro.
        if (hasMetro && !m.hasTrafficType(TrafficTypes.TrafficType.METRO)) {
          m.setTrafficTypeWriteThrough(TrafficTypes.TrafficType.METRO.mask + 1, true);
        }
        // This stop has been checked for metro, there was none.
        if (!hasMetro && !m.isTrafficSet()) {
          m.setTrafficTypeWriteThrough(1, true);
        }
      }
    } catch (Exception e) {
      ExceptionTracker.reportException(e);
      Debug.print(getClass(),
          "Error loading metro departures:" + e.getMessage());
      e.printStackTrace();
    };
  }

  private long maybeTranslateToOtherSid(long sid) {
    if (StopDataDedup.getInstance().hasMapping(sid, true)) {
      sid = StopDataDedup.getInstance().getMapping(sid, true);
    }
    return sid;
  }

  private static String buildURI(long siteId) {
    StringBuilder b = new StringBuilder(Constants.URI_METRO);
    b.append(siteId);
    return b.toString();
  }

  public void getJSON(int index, boolean small, HashMap<String, Object> map,
      String tts) {
    MetroDeparture d = null;

    if (index == -1) {
      ArrayList<String> subwayNames = new ArrayList<String>();
      for( int i =0; i<departures.size(); i++) {
        d = (MetroDeparture)departures.get(i);
        subwayNames.add("'"+d.getLine()+"'");
      }
      map.put("subwayNames", subwayNames);
    } else {
      if( departures != null && index < departures.size())
        d = (MetroDeparture)departures.get(index);
      if( d != null) {
        d.toJSON(getCreateTime(), small, map);
        if( tts != null) {
          String data = d.getTTS(tts, map.get("min").toString());
          if( data != null)
            map.put("tts",data );
        }
      }
      else
        Content.errorMessage(map,"Försök igen. Kunde inte hämta avgång "+index+" för hållplatsen");
    }
  }

  public boolean hasExpired(int index) {
    if( departures == null || departures.size() == 0)  return true;
    if( index < 0 ) return true;
    if( departures.size()-1 < index) return true; 

    MetroDeparture d = (MetroDeparture)departures.get(index);
    return d.hasExpired(Clock.currentTimeMillis());
  }


  @Override
  public String toString() {
    return this.departures.toString();
  }

}
