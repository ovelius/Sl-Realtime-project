package se.locutus;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import se.locutus.connection.DocumentManager;
import se.locutus.proto.Messages;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.RequestType;
import se.locutus.proto.Messages.ResponseData.Builder;
import se.locutus.util.Clock;
import se.locutus.util.Debug;
import se.locutus.connection.RPCRemote;
import se.locutus.departuredata.Departure;
import se.locutus.departuredata.Deviation;

public class DeviationsRPC implements RPCRemote {

  public static boolean DROP_EXPIRED = true;
  private static String URI = "/sl/storningsinfo/GetAllDeviations?key=b52db5ccd8492ad02d646693881be0ae";
  private static final long UPDATE_INTERVAL = 60*1000*15;
  private static String[] METRO_KEY = {"subwayy d"};
  private long lastUpdate;
  private HashMap<String, ArrayList<Deviation>> deviations = 
      new HashMap<String, ArrayList<Deviation>>(); 

  public ArrayList<Deviation> getDeviationsByKey(String key) {
    return deviations.get(key);
  }

  private void checkIfRefreshNeeded() {
    long t = Clock.currentTimeMillis();
    if(t - lastUpdate > UPDATE_INTERVAL) {
      new UpdateThread().start();
      lastUpdate = t;
    }
  }

  private String[] getDeparturesFrom(HttpServletRequest request) {
    String[] departures;
    if ("1".equals(request.getParameter("t"))) {
      return METRO_KEY;
    } else {
      departures = DepartureRPC.getDeparturesFromRequest(request);
    }
    return departures;
  }

  private String[] getDeparturesFrom(RequestData input) {
    if (input.getRequestType() == RequestType.METRO) {
      return METRO_KEY;
    }
    return input.getDepartures().split(",");
  }

  private HashSet<String> getDepartureKeys(String[] departures) {
    HashSet<String> keys = new HashSet<String>();
    if (departures != null) {
      for (String dep : departures) {
        if (dep.startsWith(" ") || dep.length() < 2) continue;
        String key = dep.substring(0,dep.indexOf(" "));
        if (key.length() < 1) continue;
        if (!Character.isDigit(key.charAt(key.length()-1))) {
          key = key.substring(0,key.length()-1);
        }
        keys.add(key);
      }
    }
    return keys;
  }

  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {

    if (request.getParameter("dev") == null) {
      return false;
    }
    checkIfRefreshNeeded();

    String departures[] = getDeparturesFrom(request);
    HashSet<String> departureKeys = getDepartureKeys(departures);
    long t = Clock.currentTimeMillis();

    for (String key : departureKeys) {
      ArrayList<Deviation> list = deviations.get(key);

      if (list != null) {
        for(int i =0; i<list.size(); i++) {
          Deviation d = list.get(i);
          if(!d.valid(t) && DROP_EXPIRED) {
            Debug.print(DeviationsRPC.class, "Dropping old deviation:"+d);
            list.remove(i);
            continue;
          }
          String devkey = "d-"+d.getId();
          map.put(devkey, d.getDetails());
          map.put("expires"+d.getId(), d.expiresTimestamp());
          map.put("dev", "true");
        }
      }
    }
    return false;
  }

  private class UpdateThread extends Thread{
    @Override
    public void run() {
      try {
        Document doc = DocumentManager.getInstance().getDocumentForUri(URI);
        Node data = doc.getFirstChild().getFirstChild();
        NodeList deviations = data.getChildNodes();

        Debug.print(getClass(), "Loading "+deviations.getLength()+" deviations");
        for(int i = 0; i < deviations.getLength(); i++){
          Deviation d = new Deviation(deviations.item(i));
          d.addAll(DeviationsRPC.this.deviations);
          Debug.print(getClass(), "Loaded "+d.toString());
        }
      } catch(Exception e) {
        DeviationsRPC.this.lastUpdate = 0;
        Debug.print(getClass(), "Unable to load deviations:"+e.getMessage());
        e.printStackTrace();
      }
    }
  }

  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
    map.put(" LastUpdate", Departure.TIMESTAMP.format(this.lastUpdate));
    int max = request.getParameter("MaxDev") != null ? Integer.parseInt(request.getParameter("MaxDev")) : 4;
    HashSet<String> ids = new HashSet<String>();
    for(String key : deviations.keySet()) {
      for(Deviation d : deviations.get(key)) {
        if(ids.contains(d.getId())) continue;
        if(ids.size() < max)
          map.put(d.getId(), d.toString());
        ids.add(d.getId());
      }
    }
    map.put(" DeviationCount(sample)", ""+ids.size());
  }

  @Override
  public void respondToProtoMessage(RequestData input, Builder output) {
    if (!input.getDeviatons()) {
      return;
    }
    checkIfRefreshNeeded();

    String departures[] = getDeparturesFrom(input);
    HashSet<String> departureKeys = getDepartureKeys(departures);
    long t = Clock.currentTimeMillis();

    for (String key : departureKeys) {
      ArrayList<Deviation> list = deviations.get(key);

      if (list != null) {
        for(int i =0; i<list.size(); i++) {
          Deviation d = list.get(i);
          if(!d.valid(t) && DROP_EXPIRED) {
            Debug.print(DeviationsRPC.class, "Dropping old deviation:"+d);
            list.remove(i);
            continue;
          }
          output.addDeviations(Messages.Deviation.newBuilder()
              .setKey(d.getId())
              .setMessage(d.getDetails())
              .setExpires(d.expiresTimestamp()));
        }
      }
    }
  }
}
