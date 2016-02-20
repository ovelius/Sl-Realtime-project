package se.poochoo;

import se.locutus.RequestMessage;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.UserFeedbackRequest;

import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.servlet.RequestParameters;
import com.google.protobuf.GeneratedMessage;

public class SmartResponseProvider implements Provider<GeneratedMessage> {

  @Inject
  private SmartRequestHandler handler;
  @Inject
  private UserFeedbackHandler userFeedbackHandler;
  @Inject
  @RequestMessage
  private Provider<GeneratedMessage> requestProvider;
  
  @Inject
  SmartResponseProvider() {}

  @Override
  public GeneratedMessage get() {
    GeneratedMessage request = requestProvider.get();
    if (request instanceof SmartRequest) {
      return handler.handle((SmartRequest) request);
    } else if (request instanceof UserFeedbackRequest) {
      return userFeedbackHandler.handle((UserFeedbackRequest) request);
    }
    throw new IllegalArgumentException(request.toString());
  }
}
