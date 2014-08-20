package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.connection.RPCRemote;
import se.locutus.db.Message;
import se.locutus.db.MessageTemp;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;

import com.google.inject.Inject;

public class MessageRPC implements RPCRemote {

  @Inject
  public MessageRPC() {}

  private Message getMessage(int api) {
    Message m = msgCache.get(api);  
    if( m == null || m.expired()) {
      m = new Message(api);
      msgCache.put(api, m);
    }
    return m;
  }
  private final Hashtable<Integer, Message> msgCache = new Hashtable<Integer,Message>();
  @Override
  public boolean parseMessage(HttpServletRequest request,
      HttpServletResponse response, HashMap<String, Object> map) throws IOException {
    if( request.getParameter("msg") != null) {
      int mid = Integer.parseInt(request.getParameter("msg"));
      Message m = getMessage(mid);
      m.read();
      m.save();
      response.sendRedirect(m.getURL());
      return true;
    } else if(request.getParameter("a") != null){
      if (SynchronousDataFetcher.getFailureRate() > 80.0d)  {
        map.put("msg", "Problem med SL just nu");
      } else {
        int api = Integer.parseInt(request.getParameter("a"));
        MessageTemp t = MessageTemp.getCurrentMessage();  
        Message m = getMessage(api);
        if( t == null  || !t.isInitialized() || m.isForceUpdate()) {
          m.toJSON(map);
        } else if( t != null ) {
          t.toJSON(map);
        }
      }
    }
    return false;
  }
  @Override
  public void getStatistics(Map<String, String> map,HttpServletRequest request, boolean write) {
    for(int key : msgCache.keySet()) {
      String kkey = "_cmdMessage"+key;
      Message m = this.msgCache.get(key);
      if(write && request.getParameter("Message"+key) != null) {
        m.setLongMessage(request.getParameter("Message"+key));
        m.save();
      }
      map.put(kkey,  m.getLongMessage() );
      map.put("URL"+key, m.getUrl());
    }
    map.put("_cmdNewMessageText", "99:text");
    if (write && request.getParameter("NewMessageText") != null) {
      String[] values = request.getParameter("NewMessageText").split(":");
      String text = values[1];
      int api = Integer.parseInt(values[0]);
      Message m = new Message(api);
      if (m.getApi() == -1) {
        m = new Message();
      }
      m.setLongMessage(text);
      m.setApi(api);
      m.setForceUpdate(false);
      m.save();
    }
  }
  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    int api = input.getApi();
    MessageTemp t = MessageTemp.getCurrentMessage();  
    Message m = getMessage(api);
    if( t == null  || !t.isInitialized() || m.isForceUpdate()) {
      if (m != null) {
        output.setIdleMessage(m.getLongMessage());
        if (m.getUrl() != null && !"".equals(m.getUrl())) {
          output.setUrl("http://anka.locutus.se/F?msg=" + api);
        }
      }
    } else if (t != null) {
      output.setIdleMessage(t.getText());
    }
  }
}
