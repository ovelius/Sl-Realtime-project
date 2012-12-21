package se.locutus.departuredata;

import java.util.ArrayList;
import java.util.Collections;

import java.util.HashMap;



import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.SyncrhonousTripFetcher;
import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.util.Debug;

public class Trips {
		
	//https://api.trafiklab.se/sl/reseplanerare.xml?key=8dd2b16fe42e672468a7e4aa869c6a78&S=9295&Z=202
	public static final String URL = "https://api.trafiklab.se/sl/reseplanerare.xml?key=8dd2b16fe42e672468a7e4aa869c6a78&S=";
	public static final String URI = "/sl/reseplanerare.xml?key=8dd2b16fe42e672468a7e4aa869c6a78&S=";
	
	private ArrayList<Trip> trips = new ArrayList<Trip>();
	private HashMap<String,Trip> timeTrip = new HashMap<String,Trip>();
	private long to,from;
	private boolean valid = false;
	
	public Trips(long from, long to, double lat, double lng) {
	    
	    	String uri = buildURI(from,to);
	    	Document doc = DocumentManager.getDocument(uri);
	    	Node main = doc.getElementsByTagName("HafasResponse").item(0); // get element
	    	
	    	NodeList nodes = main.getChildNodes();
	    	for( int i = 0; i< nodes.getLength(); i++)
	    		if( nodes.item(i).getNodeName().equals("Trip")) {
	    			Trip t = new Trip(nodes.item(i), from ,to, lat, lng);
	    			trips.add(t);
	    			timeTrip.put(t.getKey(), t);
	    		}
	    	this.from = from;
	    	this.to = to;
	    	valid = true;
	}
	
	public boolean isValid() {
		return valid;
	}
	
	public Trip getByTime(String time) {
		Debug.print(Trips.class,"Get by in "+timeTrip.toString()+" time:"+time);
		Trip t = timeTrip.get(time);
		if( t != null)
		t.preserve();
		return t;
	}
	
	public boolean hasExpired() {
		long time = System.currentTimeMillis();
		
		if( trips != null && trips.size() > 0) {
			
			return !trips.get(trips.size()-1).valid(time);
			
			
		} else return true;

	}
	

	
	
	public void addPreserved(Trips t) {
		long time = System.currentTimeMillis();
		for( Trip i : t.trips) {
				if( i.isPreserved(time)) {
				String key = i.getKey();
				this.timeTrip.put(key, i);
			}
		}
	}
	
	public static Trip getByTime(PositionMapping to,long fromSid, SyncrhonousTripFetcher fetcher,HashMap<String,Object> map, String time, double lat, double lng) {
		Trips t = fetcher.get(fromSid,to.getSid(), lat,lng);
		return t.getByTime(time);
		
	}
	
	public static Trip weighPositions(PositionMapping to,ArrayList<PositionMapping> positions, SyncrhonousTripFetcher fetcher,HashMap<String,Object> map, double lat, double lng) {
		ArrayList<Trips> trips = new ArrayList<Trips>();
		for( int i =0; i<3 && positions.size() > i; i++){
			long fromSid = positions.get(i).getSid();
			
			if( fromSid==to.getSid()) continue;
			
			Trips t = fetcher.get(fromSid,to.getSid(), lat,lng);
			trips.add(t);
		}
		Trip t = weighTrips(trips);
		if( t != null) {
			PositionMapping m = PositionCache.getAndVerifyMapping(t.getFrom());
			m.putTitle(map, to, lat, lng);
		 }
		return t;
	}
	
	public static Trip weighTrips(ArrayList<Trips> trips) {
		long ttime = System.currentTimeMillis();
		
			ArrayList<Trip> ts = new ArrayList<Trip>();
			for( Trips i : trips) {
				int c =0;
				
				while( c < i.trips.size() && !i.trips.get(c).valid(ttime) ) c++;
				
				if( c < i.trips.size())
					ts.add(i.trips.get(c));
			}
			Collections.sort(ts);
			if( ts.size() > 0)
				return ts.get(0);
			else
				return null;
		
	}
	
	private static String buildURL(long from, long to) {
		StringBuilder b = new StringBuilder(URL);
		b.append(from);
		b.append("&Z=");
		b.append(to);
		return b.toString();
	}
	
	private static String buildURI(long from, long to) {
		StringBuilder b = new StringBuilder(URI);
		b.append(from);
		b.append("&Z=");
		b.append(to);
		return b.toString();
	}
	
	public String toString() {
		return  trips.size()+":"+trips.toString();
	}
	
}
