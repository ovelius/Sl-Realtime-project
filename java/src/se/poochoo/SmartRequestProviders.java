package se.poochoo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import se.locutus.RequestMessage;
import se.locutus.servlets.Fetcher;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.UserFeedbackRequest;

import com.google.common.base.Throwables;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.servlet.RequestParameters;
import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.InvalidProtocolBufferException;
import com.googlecode.protobuf.format.JsonFormat;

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
      throw Throwables.propagate(e);
    }
  }

  private static SmartRequest manuallyCreate(
      double lat, double lng) {
    SmartRequest.Builder builder = SmartRequest.newBuilder()
	  .setRequestHeader(SmartRequestHeader.newBuilder()
	      .setApi(24)
	      .setId(10)
	      .setClientId(SmartRequestHeader.ClientId.WEB_DEBUG))
	  .setDeviceData(SelectionDeviceData.newBuilder()
	      .setPosition(SelectionDeviceData.Position.newBuilder()
	          .setLat(lat)
	          .setLng(lng)
	        	.setAccuracy(5)));
    return builder.build();
  }

  public static class GenericMessageProvider implements Provider<GeneratedMessage> {
    @Inject
    private HttpServletRequest request;
    @Inject @RequestParameters
    private Provider<Map<String, String[]>> reqParamsProvider;
    
    @Override
    public GeneratedMessage get() {
      Map<String, String[]> params = reqParamsProvider.get();
      if (params.containsKey("lat") && params.containsKey("lng")) {
        return manuallyCreate(
            Double.parseDouble(params.get("lat")[0]),
            Double.parseDouble(params.get("lng")[0]));
      }
    	
      String asciiData = null;
      if (params.containsKey("ascii")) {
        asciiData = params.get("ascii")[0];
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
          JsonFormat.merge(new String(bytes, request.getCharacterEncoding()), builder);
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
    private GeneratedMessage request;

    @Override
    public SmartRequest get() {
      return (SmartRequest) request;
    }
  }
}
