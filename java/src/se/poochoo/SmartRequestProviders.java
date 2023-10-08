package se.poochoo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;


import se.locutus.RequestMessage;
import se.locutus.servlets.Fetcher;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.UserFeedbackRequest;

import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.GeneratedMessageV3;
import com.google.protobuf.InvalidProtocolBufferException;
import com.googlecode.protobuf.format.JsonFormat;

import jakarta.servlet.http.HttpServletRequest;

public class SmartRequestProviders {
  public static byte[] readFully(InputStream input) throws IOException {
    byte[] buffer = new byte[8192];
    int bytesRead;
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    while ((bytesRead = input.read(buffer)) != -1) {
        output.write(buffer, 0, bytesRead);
    }
    return output.toByteArray();
  }

  private static GeneratedMessageV3 tryParse(byte[] data) {
    try {
      return SmartRequest.parseFrom(data);
    } catch (InvalidProtocolBufferException e) {
      try {
        return UserFeedbackRequest.parseFrom(data);
      } catch (InvalidProtocolBufferException e1) {
        Throwables.propagate(e1);
      }
      throw Throwables.propagate(e);
    }
  }

  public static class GenericMessageProvider implements Provider<GeneratedMessageV3> {
    @Inject
    private HttpServletRequest request;
    
    @Override
    public GeneratedMessageV3 get() {
      SmartRequest smartRequest = QueryParametersToRequestMessage.manuallyCreate(request);
      if (smartRequest != null) {
        return smartRequest;
      }
    	
      String asciiData = null;
      if (!Strings.isNullOrEmpty(request.getParameter("ascii"))) {
        asciiData = request.getParameter("ascii");
      }
      try {
        if (asciiData != null) {
          SmartRequest.Builder builder = SmartRequest.newBuilder();
          com.google.protobuf.TextFormat.merge(asciiData, builder);
          return builder.build();
        }
        byte[] bytes = readFully(request.getInputStream());
        // Check if request is JSON.
        if (Fetcher.CONTENT_TYPE_JSON.equals(request.getContentType())) {
          SmartRequest.Builder builder = SmartRequest.newBuilder();
         // JsonFormat format = new JsonFormat();
         // format.merge(asciiData, null, builder);
        //  format.merge(new String(bytes, request.getCharacterEncoding()), builder);
          return builder.build();
        }
        return tryParse(bytes);
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    }
  }

  public static class SmartRequestProvider implements Provider<SmartRequest> {
    @Inject
    @RequestMessage
    private GeneratedMessageV3 request;

    @Override
    public SmartRequest get() {
      return (SmartRequest) request;
    }
  }
}
