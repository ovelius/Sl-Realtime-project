package se.locutus.util;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import se.poochoo.VariableValues;
import se.poochoo.VariableValues.Variable;

public class Content {
	
  
  public static void setToUTF8JSON(HttpServletResponse response) {
    response.setCharacterEncoding("UTF-8");
    response.setContentType("application/json");
  }
	
	public static void noTraffic(Map<String,Object> map) {
		map.put("min", "");
		map.put("line1", "Ingen trafik");
		map.put("line2", "Det går ingen trafik närmaste timmen.");
		map.put("dataAge", "45");
		map.put("notraffic", "true");
	}
	
	public static void noTrafficHint(Map<String,Object> map) {
    map.put("min", "");
    map.put("line1", "Ingen trafik");
    map.put("line2", "Pga uppgradering kan du behöva konfigurera om denna widget :/");
    map.put("dataAge", "45");
    map.put("notraffic", "true");
  }
	
	public static void noTrafficMisconfigued(Map<String,Object> map) {
    map.put("min", "");
    map.put("line1", "Ingen trafik just nu");
    map.put("line2", "Eller så kan din widget behöva konfigureras");
    map.put("dataAge", "45");
    map.put("notraffic", "true");
  }
  
	 public static void deprecated(Map<String,Object> map) {
	    map.put("min", "");
	    map.put("line1", "Function borttagen");
	    map.put("line2", "Den här funktionen är borttagen tills vidare");
	    map.put("dataAge", "45");
	    map.put("notraffic", "true");
	  }
	 
	 public static void slApiError(Map<String,Object> map) {
       map.put("min", "");
       map.put("line1", "SL server fel");
       map.put("line2", "Kunde inte hämta avgångar från SL");
       map.put("dataAge", "45");
       map.put("notraffic", "true");
     }
	
	public static void missing(HttpServletResponse response) throws IOException {
		response.getWriter().println("Gee, must've taken a wrong turn at Albuquerque!");
	}
	
	public static void atHome(HashMap<String,Object> map) {
		map.put("min","");
		map.put("line1","Redan hemma!");
		map.put("line2","Du verkar redan vara där eller inom gångavstånd. Hoppas du har det mysigt =)");
		map.put("dataAge", "45");
	}
	
	public static void noPosition(HashMap<String,Object> map) {
		map.put("min","");
		map.put("line1","Ingen position");
		map.put("line2","Ibland kan det ta en stund för din position att registreras av din telefon. Är positionering avstängd i inställningarna?");
		map.put("dataAge", "45");
	}
	
	
	public static void noTrips(HashMap<String,Object> map) {
		map.put("min","");
		map.put("line1","Inga resor till destionation");
		map.put("line2","Du är nära hållplatser, men det fanns inga resor till vald destination");
		map.put("resetTrip", "true");
		map.put("dataAge", "35");
	}
	
	public static int getInt(HttpServletRequest request, String name,int defaultValue) {
		if(request.getParameter(name) != null) {
			return Integer.parseInt(request.getParameter(name));
		} else {
			return defaultValue;
		}
	}
	
	public static void errorMessage(HashMap<String,Object> map,String msg) {
		map.put("min","");
		map.put("line1","Fel");
		map.put("line2",msg);
		map.put("dataAge", "67");
	}
	
	public static void noStopClose(HashMap<String,Object> map) {
		map.put("min","");
		map.put("line1","Ingen hållplats nära nog");
		map.put("line2","Det finns ingen spara hållplats nära nog. Ska det finnas än? Konfigurera den i en widget så läggs den till automatiskt");
		map.put("dataAge", "45");
	}
	
	public static String shortStations(String s) {
		s = s.replaceAll("gatan", "gtn.");
		s = s.replaceAll("Stockholm", "Sthml");
		s = s.replaceAll("Centralen", "Centr.");
		s = s.replaceAll("centrum", "centr.");
		s = s.replaceAll("vägen", "vgn.");
		
		return s;
	}

	public static String toJSON(Map<String,String> map) {
		StringBuilder b = new StringBuilder("{");
		int length = map.size();
		int count = 0; 
		for( String key : map.keySet()) {
			b.append("\""); b.append(key); 
			String o = map.get(key);
			b.append("\":\"");
			String str = o.replaceAll("\"", "'");
			b.append(str);
			b.append("\"");
			count++;
			if( count < length) {
				b.append(",");
			}
		}
		b.append("}");
		return b.toString();
	}
	
	public static String toJSON(HashMap<String,Object> map, boolean small) {
		StringBuilder b = new StringBuilder("{");
		int length = map.size();
		int count = 0; 
		for( String key : map.keySet()) {
			b.append("'"); b.append(key); 
			
			Object o = map.get(key);
			
			if( o instanceof List) {
				b.append("':");
				b.append(o);	
				//System.out.println("Object: "+o+" to:"+o.toString()+" v:"+new String(o.toString().getBytes()));
			} else {
				b.append("':'");
				String str = o.toString();
				int lineLength = small ? 15 : VariableValues.getCurrentScoreFor(Variable.LEGACY_MAX_LINE1_LENGTH);
				if( key.equals("line1") && str.length() > lineLength) {
					str = str.substring(0,lineLength);
				} else if( key.equals("infoText")) {
					str = shortStations(str);
				}
				
				b.append(str);
				b.append("'");
			}
			count++;
			if( count < length) {
				b.append(",");
			}
		}
		
		b.append("}");
		return b.toString();
	}
}
