package se.locutus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.TreeSet;



import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.connection.DocumentManager;
import se.locutus.db.PositionCache;
import se.locutus.db.PositionMapping;
import se.locutus.util.Content;
import se.locutus.util.Debug;

public class Departures {
	
	
	public static final String URL = "https://api.trafiklab.se/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&siteId=";
	public static final String DOMAIN_PREFIX = "https://api.trafiklab.se";
	public static final String URI = "/sl/realtid/GetDpsDepartures.XML?key=8fbd90b5dbc153fbbe04a4aa1389f4e2&siteId=";
	public static final String APIKEY="8fbd90b5dbc153fbbe04a4aa1389f4e2";
	
	public static final String PLANNERKEY="8dd2b16fe42e672468a7e4aa869c6a78";

	
	protected ArrayList<Departure> departures = new ArrayList<Departure>();
	long createTime;
	protected long sid;
	
	public Departures(String siteId) {
	    	String uri = buildURI(siteId);
	    	Document doc = DocumentManager.getDocument(uri);
	    	
	    	createTime = System.currentTimeMillis();
	    	NodeList nodes = doc.getElementsByTagName("DPS");
	    	Node main = nodes.item(0);
	    	
	    	
	    	nodes = main.getChildNodes();
	    	
	    	
	    	sid = Long.parseLong(siteId);
	    	
	        for( int i =0; i<nodes.getLength(); i++) {
	        	
	        	if( nodes.item(i).getNodeName().equals("LatestUpdate")) {
	        		//FIXME save update time
	        	} else {	        	
	        		parseDep( nodes.item(i).getChildNodes() );
	        	}
	        }
	        Collections.sort(departures);
	}
	
	
	public Departures() {
		// TODO Auto-generated constructor stub
	}


	private void parseDep(NodeList list) {
		int c = list.getLength();
		for( int i = 0; i<c; i++ ) {
			Node n = list.item(i);
			if( !n.getNodeName().startsWith("#"))  {
			
				if( n.getNodeName().equals("fromErrorMessage")) {
					throw new RuntimeException(  n.getTextContent()); 
				}
				
				Departure d = new Departure(n,sid);
				//System.out.println("Adding dep:"+d.toString());
				departures.add(d);
			}
		}
	}
 
	/**
	 * Return JSON data for the widget. 
	 * @param departures an array of string on the format "94 Frihamnen"
	 * @return
	 */
	public Departure getJSON(String[] deps,boolean small, HashMap<String, Object> map, int minsec, String tts, boolean rtonly) {
		
		int scale = 0;
		long cTime = System.currentTimeMillis();
		if( departures == null) {
			Content.errorMessage(map,"Inga avgångar laddade "+Departures.class.getSimpleName());
			return null;
		}
		
		ArrayList<Departure> dep = new ArrayList<Departure>();
		if( deps == null || deps.length== 0) {
			dep = departures; 
			PositionMapping p = PositionCache.getAndVerifyMapping(sid);
			TreeSet<String> toMap = new TreeSet<String>();
			ArrayList<String> cachedDeps  = null;
			if( rtonly )
				cachedDeps  =new ArrayList<String>();
			else 
				cachedDeps  = p.getDepartures(); 
			
			toMap.addAll(cachedDeps);
			
			boolean update = false;
			
			for( int i = 0; i<dep.size(); i++) {
				Departure d = dep.get(i);
				String str = null;
				str ="'"+d.getLineNumber()+" "+d.getDestination()+"'";
				
				if( !"' '".equals(str) && !toMap.contains(str) && !rtonly) {
					update = true;
					toMap.add(str);
				} else {
					toMap.add(str);
				}
			}
			Debug.print(Departures.class,"found "+toMap.size()+" deps. update:"+update);
			if( update) {
				p.storeDepartures(toMap);
			}
			
			
			ArrayList<String> ls = new ArrayList<String>();
			ls.addAll(toMap);
			
			map.put("allDep", ls);
			return null;
		} else {
			PositionMapping m = PositionCache.getAndVerifyMapping(sid);			
			int l = this.departures.size();
			for( int i = 0; i<l; i++) {
				
				Departure departure = this.departures.get(i);
				
				if( departure.LineNumber != null && departure.LineNumber.startsWith("3")) {
					m.checkTrains("'"+departure.LineNumber+" ");
				}
				for( int j = 0; j<deps.length; j++) {
					if( this.departures.get(i).matchesString(deps[j])) {
						dep.add(this.departures.get(i));
					}
				}
			}
		}
		
		if( dep.size() > 1) {
			scale = dep.get(1).getMinute()-dep.get(0).getMinute();
			scale = scale <=6 ? 6 : scale;
		}
		
		if( dep.size() > 0) {
			Departure dep1 = dep.get(0);
			dep1.putLine1(map, this.createTime,cTime,small, minsec , tts);
			
			StringBuilder line2 = new StringBuilder();
			
			for( int i = 1; i<dep.size(); i++) {
				
				if( i > 4) break;
				
				line2.append( dep.get(i).toDisplayText(createTime, small));
				if( i != dep.size()-1 && i != 4)
					if( small)
						line2.append(",");
					else
						line2.append(",  ");
			}
			
			map.put("line2", line2);
			if( scale != 0) {
				map.put("scale", scale);
			}
			
			map.put("dataAge", "0");
	
			return dep1;
		} else {
			Content.noTraffic(map);
			return null;
		}	
	}
	/*{'min':u'','line1':u'','line2':err,'dataAge':u'0'}*/
	
	
	private static String buildURL(String siteId) {
		StringBuilder b = new StringBuilder(URL);
		b.append(siteId);
		b.append("&timeWindow=60");
		return b.toString();
	}
	
	private static String buildURI(String siteId) {
		StringBuilder b = new StringBuilder(URI);
		b.append(siteId);
		b.append("&timeWindow=60");
		return b.toString();
	}

	public boolean hasExpired(String[] deps) {
		
		long time = System.currentTimeMillis();
		
		if( departures == null || departures.size() == 0) {
			return time > this.createTime + (3*60*1000);
		}
		boolean found = false;
		
		for( int i = 0; i<this.departures.size(); i++) {
			Departure d = this.departures.get(i);
			
			if( deps == null || deps.length == 0) {
				if( d.hasExpired(time) ) return true; 
			}
			
			for( int j = 0; j<deps.length; j++) {	
				if(d.matchesString( deps[j]) ) {
					found = true;		
					if(  d.hasExpired(time) )
						return true;
				}
			}
		}
		if( found == false){
			return time > this.createTime + (3*60*1000);
		}		
		return false;
	}
	
	public String toString() {
		return this.departures.toString();
	}

}
