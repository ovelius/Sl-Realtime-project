package se.poochoo;

import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartResponse;

public class SmartRequestHandler {

  public SmartResponse handle(SmartRequest request) {
    return SmartResponse.getDefaultInstance();
  }
}
