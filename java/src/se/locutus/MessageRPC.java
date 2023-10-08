package se.locutus;

import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import se.locutus.db.Message;
import se.locutus.proto.Messages.RequestData;
import se.locutus.proto.Messages.ResponseData;
import se.poochoo.Statistics;

import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.inject.Inject;
import com.google.inject.Singleton;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Singleton
public class MessageRPC implements RPCRemote {

  private final LoadingCache<Integer, Message> cache;

  @Inject
  public MessageRPC() {
    cache = CacheBuilder.newBuilder()
        .expireAfterWrite(30, TimeUnit.MINUTES)
        .build(new CacheLoader<Integer, Message>() {
            @Override
            public Message load(Integer api) {
              return new Message(api);
            }
        });
  }
  
  public Message getMessageForApi(int api) {
	  return getMessage(api);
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
        Statistics.reportLegacyApi(api);
        Message m = getMessage(api);
        if (m != null) {
          m.toJSON(map);
        }
    }
    return false;
  }

  @Override
  public void respondToProtoMessage(RequestData input, ResponseData.Builder output) {
    int api = input.getApi();
    Statistics.reportLegacyApi(api);
    Message m = getMessage(api);
    if (m != null && m.getLongMessage() != null) {
      output.setIdleMessage( m.getLongMessage());
      if (m.getUrl() != null && !"".equals(m.getUrl())) {
        output.setUrl("http://anka.locutus.se/F?msg=" + api);
      }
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
