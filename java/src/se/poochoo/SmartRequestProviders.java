package se.poochoo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.servlet.http.HttpServletRequest;

import se.locutus.RequestMessage;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.UserFeedbackRequest;

import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.servlet.RequestScoped;
import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.InvalidProtocolBufferException;

public class SmartRequestProviders {

  private static byte[] readFully(InputStream input) throws IOException {
    byte[] buffer = new byte[8192];
    int bytesRead;
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    while ((bytesRead = input.read(buffer)) != -1) {
        output.write(buffer, 0, bytesRead);
    }
    return output.toByteArray();
  }

  private static GeneratedMessage tryParse(byte[] data) {
    try {
      return SmartRequest.parseFrom(data);
    } catch (InvalidProtocolBufferException e) {
      try {
        return UserFeedbackRequest.parseFrom(data);
      } catch (InvalidProtocolBufferException e1) {
        Throwables.propagate(e1);
      }
    }
    return null;
  }

  @RequestScoped
  public static class GenericMessageProvider implements Provider<GeneratedMessage> {
    @Inject
    private HttpServletRequest request;
    @Override
    public GeneratedMessage get() {
      String asciiData = request.getParameter("ascii");
      boolean asciiRequest = asciiData != null;
      try {
        if (asciiRequest) {
          SmartRequest.Builder builder = SmartRequest.newBuilder();
          com.google.protobuf.TextFormat.merge(asciiData, builder);
          return builder.build();
        }
        byte[] bytes = readFully(request.getInputStream());
        return tryParse(bytes);
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    }
  }

  @RequestScoped
  public static class SmartRequestProvider implements Provider<SmartRequest> {
    @Inject
    @RequestMessage
    private GeneratedMessage request;

    @Override
    public SmartRequest get() {
      return (SmartRequest) request;
    }
  }
}
