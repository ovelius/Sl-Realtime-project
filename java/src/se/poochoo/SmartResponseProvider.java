package se.poochoo;

import se.locutus.RequestMessage;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.UserFeedbackRequest;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.servlet.RequestScoped;
import com.google.protobuf.GeneratedMessage;

@RequestScoped
public class SmartResponseProvider implements Provider<GeneratedMessage> {

  @Inject
  private SmartRequestHandler handler;
  @Inject
  private UserFeedbackHandler userFeedbackHandler;
  @Inject
  @RequestMessage
  private GeneratedMessage request;
  @Inject
  SmartResponseProvider() {}

  @Override
  public GeneratedMessage get() {
    if (request instanceof SmartRequest) {
      return handler.handle((SmartRequest) request);
    } else if (request instanceof UserFeedbackRequest) {
      return userFeedbackHandler.handle((UserFeedbackRequest) request);
    }
    throw new IllegalArgumentException(request.toString());
  }
}
