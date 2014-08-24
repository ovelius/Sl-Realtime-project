package se.poochoo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.servlet.http.HttpServletRequest;

import org.eclipse.jdt.annotation.Nullable;

import se.poochoo.proto.Messages.SmartRequest;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.servlet.RequestScoped;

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

  @RequestScoped
  public static class SmartRequestProvider implements Provider<SmartRequest> {
    private final HttpServletRequest request;
    @Inject
    public SmartRequestProvider(@Nullable HttpServletRequest request) {
      this.request = request;
    }
    @Override
    public SmartRequest get() {
      String asciiData = request.getParameter("ascii");
      boolean asciiRequest = asciiData != null;
      try {
        if (asciiRequest) {
          SmartRequest.Builder builder = SmartRequest.newBuilder();
          com.google.protobuf.TextFormat.merge(asciiData, builder);
          return builder.build();
        }
        byte[] bytes = readFully(request.getInputStream());
        return SmartRequest.parseFrom(bytes);
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    }
  }
}
