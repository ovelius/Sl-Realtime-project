package se.locutus.departuredata;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.w3c.dom.DOMException;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.util.Debug;

public class Deviation {
	
	private String details;
	private String id;
	private long from,to;
	private ArrayList<String> lineScope = new ArrayList<String>();
	
	public Deviation(Node n) throws DOMException, ParseException{
		NodeList list = n.getChildNodes();
		for(int i = 0; i < list.getLength(); i++) {
			Node item = list.item(i);
			if (item.getNodeName().equals("a:Details")){
				String details = item.getTextContent();
				details = details.replaceAll("\\n", "");
				details = details.replaceAll("\\t", "");
				details = details.replaceAll("'", "\\'");
				this.details = details;
			} else if(item.getNodeName().equals("a:FromDateTime")) {
				Date d = Departure.TIMESTAMP.parse(item.getTextContent());
				from = d.getTime();
			} else if(item.getNodeName().equals("a:UpToDateTime")) {
				Date d = Departure.TIMESTAMP.parse(item.getTextContent());
				to = d.getTime();
			} else if(item.getNodeName().equals("a:DevCaseGid")) {
				id = item.getTextContent();
			} else if(item.getNodeName().equals("a:ScopeElements")) {
				parseScope(item.getTextContent());
			}
		}
	}
	
	public void addAll(HashMap<String,ArrayList<Deviation>> map)  {
		for(String k : lineScope) {
			ArrayList<Deviation> list = map.get(k);
			if( list == null)
				list = new ArrayList<Deviation>();
			for(int i = 0; i < list.size(); i++) {
				Deviation dev = list.get(i);
				if(dev.equals(this)) {
					list.remove(dev);
				}
			}
			list.add(this);
			map.put(k, list);
		}
	}
	
	public boolean valid(long t) {
		return from < t && to > t;
	}
	
	public long expiresTimestamp() {
		return to;
	}
	
	public boolean equals(Deviation d) {
		return d.id.equals(id);
	}
	
	private static Pattern scopePattern = Pattern.compile("\\D(\\d+)\\W?");
	private void parseScope(String scopeString) {
		Debug.print(getClass(), "Scope: "+scopeString);
		Matcher m = scopePattern.matcher(scopeString);
		while(m.find()) {
			lineScope.add(m.group(1));
		}
		if(scopeString.contains("Tunnelbanans")) {
			lineScope.add("subway");
		}
	}
	
	public String getId() {
		return id;
	}

	public String getDetails() {
		return details;
	}
	
	@Override
  public String toString() {
		return "<" + lineScope.toString() + "> : ("+from+"-"+to+")" + details; 
	}
}
