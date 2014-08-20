package se.poochoo;

import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.servlet.RequestScoped;

@RequestScoped
public class SmartResponseProvider implements Provider<SmartResponse> {

  @Inject
  private SmartRequestHandler handler;
  @Inject

  private SmartRequest request;
  @Inject
  SmartResponseProvider() {}

  @Override
  public SmartResponse get() {
    return handler.handle(request);
  }
}
