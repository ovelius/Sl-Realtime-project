package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.db.Message;
import se.locutus.db.MessageTemp;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;

import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class MessageRPC implements RPCRemote {

  private final LoadingCache<Integer, Message> cache;

  @Inject
  public MessageRPC() {
    cache = CacheBuilder.newBuilder()
        .expireAfterWrite(30, TimeUnit.MINUTES)
        .build(new MessageLoader());
  }

  private static class MessageLoader extends CacheLoader<Integer, Message> {
    @Override
    public Message load(Integer api) throws Exception {
      return new Message(api);
    }
  }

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
        int api = Integer.parseInt(request.getParameter("a"));
        MessageTemp t = MessageTemp.getCurrentMessage();  
        Message m = getMessage(api);
        if( t == null  || !t.isInitialized() || m.isForceUpdate()) {
          m.toJSON(map);
        } else if( t != null ) {
          t.toJSON(map);
        }
    }
    return false;
  }

  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    int api = input.getApi();
    MessageTemp t = MessageTemp.getCurrentMessage();  
    Message m = getMessage(api);
    if( t == null  || !t.isInitialized() || m.isForceUpdate()) {
      if (m != null && m.getLongMessage() != null) {
        output.setIdleMessage( m.getLongMessage());
        if (m.getUrl() != null && !"".equals(m.getUrl())) {
          output.setUrl("http://anka.locutus.se/F?msg=" + api);
        }
      }
    } else if (t != null) {
      output.setIdleMessage(t.getText());
    }
  }

  private Message getMessage(int api) {
    try {
      return cache.get(api);
    } catch (ExecutionException e) {
      Throwables.propagate(e);
    }
    return null;
  }
}
