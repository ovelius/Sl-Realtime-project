package se.locutus.db;

import java.util.ArrayList;
import java.util.Collections;

import se.locutus.db.TrafficTypes.TrafficType;

public class PosCalc {
  
  /*smallbox data:
    http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue|label:C|59.3350000,18.0700000&markers=color:blue|label:D|59.3390000,18.0780000&markers=color:blue|label:A|59.3390000,18.0700000&markers=color:blue|label:B|59.3350000,18.0780000&sensor=false
        59.3350000
        18.0700000

        59.3390000
        18.0780000

        59.3390000
        18.0700000

        59.3350000
        18.0780000
    lat = dd.ddx nearest 4
    lng = dd.ddx nearest 8
*/
  
    public static final float SUBWAY_BONUS = 400;
    public static final float PENDEL_BONUS = 500;
  
    
    public static Box[] getSmallBoxes( String lat, String lng) {
      Box[] res = new Box[4];
      double latF = Double.parseDouble(lat);
      double lngF = Double.parseDouble(lng);
      
      res[0] = new Box( lat, lng, true);
      
      String fLat = null;
      String fLng = null;
      
      if( Math.abs(latF- Double.parseDouble(res[0].lat1)) < Math.abs(latF-Double.parseDouble(res[0].lat2)))
        fLat = ""+(latF-0.004);  
      else
        fLat = ""+(latF+0.004);
        
      
      if( Math.abs(lngF- Double.parseDouble(res[0].lng1)) < Math.abs(lngF-Double.parseDouble(res[0].lng2)))
        fLng = ""+(lngF-0.008);
      else
        fLng = ""+(lngF+0.008);
      
      res[1]= new Box(fLat, ""+lngF, true);  
      res[2] = new Box( ""+latF, fLng, true);
      res[3] = new Box( fLat, fLng, true);
      
      return res;
    }

  
  
      
      
    /*bigBox data:  
    http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue|label:C|59.3380000,18.0600000&markers=color:blue|label:D|59.3380000,18.0800000&markers=color:blue|label:A|59.3300000,18.0600000&markers=color:blue|label:B|59.3300000,18.0800000&sensor=false
    markers=color:blue|label:C|59.3380000,
                  18.0600000
                  
                  59.3380000
                  18.0800000
                  
                  59.3300000
                  18.0600000
                
                  59.3300000
                  18.0800000
    lat = dd.ddx , nearest 8
    lng = dd.dx, nearest 2*/

    

      
    public static Box[] getLargeBoxes(String lat,String lng){
      
      Box[] res = new Box[4];
      double latF = Double.parseDouble(lat);
      double lngF = Double.parseDouble(lng);
      
      res[0] = new Box(  lat, lng, false);
      
      String fLat = null;
      String fLng = null;
      
      if( Math.abs(latF- Double.parseDouble( res[0].lat1)) < Math.abs(latF-Double.parseDouble(res[0].lat2)))
        fLat = ""+(latF-0.008);  
      else
        fLat = ""+(latF+0.008);
        
      
      //print "lng1: "+str(firstBox['lng1'])+" vs lng2: "+str(firstBox['lng2'])+" lngF is"+str(lngF)
      if( Math.abs(lngF-Double.parseDouble( res[0].lng1)) < Math.abs(lngF-Double.parseDouble( res[0].lng2)))
        fLng = ""+(lngF-0.02);
      else
        fLng = ""+(lngF+0.02);
      
      res[1] = new Box(fLat, ""+lngF, false);  
      res[2] = new Box( ""+latF, fLng, false);
      res[3] = new Box( fLat, fLng, false);
      
      return res;
    }
  
    
    static class PositionP implements Comparable<PositionP> {

      double dist;
      PositionMapping pos;
      boolean trafficPriority;
      
      public PositionP(double dist, PositionMapping p, float subwayPendelPenalty, boolean trafficPriority) {
        this.dist = dist;
        this.pos = p;
        this.trafficPriority = trafficPriority;
        
        if( subwayPendelPenalty > 0.0f) {
          boolean pendel = p.confirmedHasTrafficType(TrafficTypes.TrafficType.TRAIN);
          boolean metro = p.confirmedHasTrafficType(TrafficTypes.TrafficType.METRO);
          
          if( metro ) { 
            if( dist > subwayPendelPenalty)
              dist -= subwayPendelPenalty;
            else
              dist =0;
          } else if( pendel ) {
            if( dist > subwayPendelPenalty  )
              dist -= subwayPendelPenalty;
            else
              dist = 0;  
          }
          
        }
      }
      @Override
      public int compareTo(PositionP arg0) {
        if(this.trafficPriority && this.pos.getTrafficTypes() != arg0.pos.getTrafficTypes()) {
          Integer ti = this.pos.getTrafficTypes();
          Integer i = arg0.pos.getTrafficTypes();
          return i.compareTo(ti);
        } else
          return (int) (dist-arg0.dist);
      }
    }

    public static ArrayList<PositionMapping> sortToNearest(double lat, double lng, ArrayList<PositionMapping> list, float subwayPendelPenalty, boolean trafficPriority) {
      if( list.size()< 2) return list;
      ArrayList<PositionP> newList = new ArrayList<PositionP>();
      for( PositionMapping m : list) {
        newList.add(new PositionP(
            m.getRealDistance(lat, lng), m, subwayPendelPenalty, trafficPriority ));
      }
      Collections.sort(newList);
      ArrayList<PositionMapping> res = new ArrayList<PositionMapping>();
      for( PositionP p : newList) {
        res.add(p.pos);
      }
      return res;
    }
}
