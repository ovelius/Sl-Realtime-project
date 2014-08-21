package se.locutus.departuredata;

import java.util.ArrayList;
import java.util.HashMap;

import se.locutus.db.PositionMapping;
import se.locutus.db.PositionQuery;
import se.locutus.db.TrafficTypes;
import se.locutus.util.Clock;
import se.locutus.util.Content;

@Deprecated
public class MetroDepartures extends Departures {
  public MetroDepartures(long sid, PositionQuery positionQuery) {
    super(sid, positionQuery);
  }

  @Override
  public boolean hasExpired(String[] deps) {
    throw new RuntimeException("Dont use this!");
  }

  protected void verifyStopHasMetro() {
    PositionMapping m =
        positionQuery.getAndVerifyMapping(sid);
    if (m != null) {
      boolean hasMetro = departures.size() > 0;
      // This stop has metro.
      if (hasMetro && !m.hasTrafficType(TrafficTypes.TrafficType.METRO)) {
        m.setTrafficTypeWriteThrough(TrafficTypes.TrafficType.METRO);
        m.setTrafficTypeWriteThrough(TrafficTypes.TrafficType.METRO_CHECKED);
      }
      // This stop has been checked for metro, there was none.
      if (!hasMetro && !m.hasTrafficType(TrafficTypes.TrafficType.METRO_CHECKED)) {
        m.setTrafficTypeWriteThrough(TrafficTypes.TrafficType.METRO_CHECKED);
      }
    }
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
