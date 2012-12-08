package se.locutus.sl.realtidhem;


import java.util.HashMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;



/**
 * deprecated...
 * @author Erik
 *
 */
public class ContentExtractors {
	
	
	public static final int METRO = 1;
	//public static final int BUS = 0;
	//public static final int TRAIN = 2;
	public static final int COMBINED = 3;
	
	public static final String[] LINENAMES = {"busNames","subwayNames", "pendelNames"};
	public static final String[] LINEDIRS = {"busDirs","subwayDirs", "pendelDirs"};
	
	public final static String[] TRAFFICDEF = {"NO!","METRO","NO!" };
	
	
	
	
	public static String[] parseLineSelectJSON(String s,int type) {
		try {
		//	Log.w(UpdateService.LOGTAG, "Doing json for "+s);
			JSONObject j = new JSONObject(s);
			JSONArray ja = j.getJSONArray(LINENAMES[type]);
			String[] res = new String[ja.length()];
			for( int i = 0; i< res.length; i++)
				res[i]=ja.getString(i);
			return res;
		} catch (JSONException e) {
			e.printStackTrace();
			return null;
		}
		
	}
	
	public static int indexToType( int index ){
		if( index == 0)
			return 1;
		else if( index == 1)
			return 3;
		
		return -1;
	}
	
	public static int typeToIndex( int type) {
		if( type == 3)
			return 1;
		else if( type == 1)
			return 0;
		
		return -1;
	}
	
	public static String[] parseNameSplitJSON(String s) {
		try {
			//Log.w(UpdateService.LOGTAG, "Doing json for "+s);
			JSONObject j = new JSONObject(s);
			JSONArray ja =  j.getJSONArray("nameSplit");
			String[] n = new String[2];
			n[0] = ja.getString(0);
			n[1] = ja.getString(1);
			return n;
		} catch (JSONException e) {
			e.printStackTrace();
			return null;
		}
		
	}

	public static String buildURL(HashMap<String,String> data, String base) {
		StringBuilder b = new StringBuilder( base );
		boolean first = true;
		for(String key : data.keySet()) {
			if(first) {
				b.append("?");
				first = false;
			} else {
				b.append("&");
			}
			b.append(key);
			b.append("=");
			b.append(data.get(key));
		}
		return b.toString();
	}
	
	public static String[] parseNameLatLongJSON(String s) {
		try {
			//Log.w(UpdateService.LOGTAG, "Doing json for "+s);
			JSONObject j = new JSONObject(s);
			if( j.has("lat")) {
				String[] d = new String[2];
				d[0] = String.valueOf(j.getDouble("lat"));
				d[1] = String.valueOf(j.getDouble("lng"));
				return d;
			} else {
				return null;
			}
		} catch (JSONException e) {
			e.printStackTrace();
			return null;
		}
		
	} 

	public static String[] getArrayFromJSON(String data, String name) {
		try {
			JSONObject j = new JSONObject(data);
			JSONArray ja = j.getJSONArray(name);
			String[] res = new String[ja.length()];
			for( int i = 0; i< res.length; i++)
				res[i]=ja.getString(i);
			return res;
		}catch (JSONException e) {
					e.printStackTrace();
					return null;
		}
	}
	
	public static String parseDepsFromLegacyFormat(String deps) {
		StringBuilder newFormat = new StringBuilder();
		boolean first = true;
		String[] splits = deps.split("&");
		for(String dep : splits) {
			String[] departure = dep.split("=");
			if(departure.length >1) {
				if(!first) {
					newFormat.append(",");
				}
				newFormat.append(departure[1]);
				first = false;
			}
		}
		return newFormat.toString();
	}
	
	public static String[] parseDeptSelectJSON(String s) {
		try {
			//Log.w(UpdateService.LOGTAG, "Doing json for "+s);
			JSONObject j = new JSONObject(s);
			JSONArray ja = j.getJSONArray("allDep");
			String[] res = new String[ja.length()];
			for( int i = 0; i< res.length; i++)
				res[i]=ja.getString(i);
			return res;
		} catch (JSONException e) {
			e.printStackTrace();
			return null;
		}
		
	}
	public static String getShortName(String s){
		try {
		  s = s.replace("Stockholm", "Sthlm");
		  s = s.replaceAll("\\([^\\)]*\\)", "");
		  if( s.indexOf(",") != -1)
			  s = s.substring(s.indexOf(",")+1);
		  s = s.trim();
		  return s;
		} catch (Exception e) {
			return s;
		}
	} 
	
	/**
	 * From string format "dd sek" or "dds"
	 * @param secs
	 * @return
	 */
	public static int toSeconds(String secs) {
		if( secs.endsWith("s")) {
			return Integer.parseInt(secs.substring(0, secs.length()-1));
		} else {
			return Integer.parseInt(secs.split(" ")[0]); 
		}
	}
	

	
}
