package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.util.Debug;

public class MetroRPC implements RPCRemote {

  private SyncrhonousDataFetcher metroFetcher = 
      new SyncrhonousDataFetcher(true);
  private static MetroRPC mInstance;
  public MetroRPC() {
    mInstance = this;
  }
    public static SyncrhonousDataFetcher getMetroFetcher() {
      return mInstance.metroFetcher;
    }
  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map)
      throws IOException {

    if("1".equals(request.getParameter("t")) &&
       request.getParameter("sid")!= null) {
      boolean small = request.getParameter("sm") != null;
      String sid = request.getParameter("sid");
      String tts = request.getParameter("tts");
      int index = -1;
      index = request.getParameter("i") == null ? 
          index : Integer.parseInt(request.getParameter("i"));
      metroFetcher.getMetroJSON(map, sid, index, small, tts);
    }
    return false;
  }
  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
    metroFetcher.getStatistics(map);
  }

}
