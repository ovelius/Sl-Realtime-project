package se.locutus.connection;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import se.locutus.util.Debug;

public class ConnectionManager implements RPCStat {

  private ArrayList<HTTPSConnection> connections = new ArrayList<HTTPSConnection>();
  private int created = 0;
  private int reused = 0;
  private boolean connectionpooling = true;

  public ConnectionManager() {
    Debug.addStat(this);
  }

  public int createdConnections() {
    return this.created;
  }

  private HTTPSConnection getNewConnection(long expectedResponseTime) {
    HTTPSConnection con = null;
    // Make two attempts to establish the HTTPS connection.
    for (int attempt = 0; attempt < 2; attempt++) {
      con = new HTTPSConnection("api.trafiklab.se", 443,
          expectedResponseTime);
      if (con.isValid()) {
        break;
      }
    }
    if (con != null && con.isValid()) {
      con.start();
    }
    return con;
  }

  public HTTPSConnection getConnection(long expectedResponseTime) {
    if(!connectionpooling) {
      return getNewConnection(expectedResponseTime);
    }
    synchronized (connections) {
      if( connections.size() > 0) {
        for( int i = connections.size()-1; i>0; --i) {
          HTTPSConnection con = connections.get(i);
          if(!con.isValid()) {
            Debug.print(ConnectionManager.class, "Dropping invalid connection: "+con);
            connections.remove(i); continue;
          }
          if(!con.isBusy()) {
            Debug.print(ConnectionManager.class, "Reusing connection: "+con);
            reused++;
            return con;
          }
        }
      }
      HTTPSConnection connection = getNewConnection(expectedResponseTime);
      Debug.print(ConnectionManager.class, "Creating new connection");
      created++;
      connections.add(connection);
      return connection;
    }
  }
  
  @Override
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {
    
    DecimalFormat df = new DecimalFormat("##.#");
    double hitRate = 100.0*(reused)/ (1.0*(created+reused));
  
    if(write) {
      connectionpooling ="true".equals(request.getParameter("UseSecondaryMethod"));
    }
    map.put("_cmdConnectionPooling", ""+connectionpooling);
    map.put("ActiveConnections", ""+this.connections.size());
    map.put("CreatedConnections", ""+created);
    map.put("ReusedConnections", ""+reused);
    map.put("ConnectionPooling", ""+df.format(hitRate)+"%");
    map.put("TotalRequests", ""+(created+reused));
  }
}
