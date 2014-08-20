package se.poochoo.net;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.Charset;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.common.io.CharStreams;
import com.google.common.io.InputSupplier;

public class SimpleHttpDataLoader implements Function<URI, String> {

  @Override
  public String apply(URI URL){
    final HttpURLConnection connection;
    try {
      URL requestUrl = URL.toURL();
      connection = (HttpURLConnection) requestUrl.openConnection();
      String response = readResponse(connection);
      connection.disconnect();
      return response;
    } catch (IOException e) {
      throw Throwables.propagate(e);
    }
  }

  private String readResponse(final HttpURLConnection connection) throws IOException {
    InputSupplier<InputStreamReader> supplier = CharStreams.newReaderSupplier(new InputSupplier<InputStream>() {
        @Override
        public InputStream getInput() throws IOException {
            return connection.getInputStream();
        }
    }, Charset.defaultCharset());
    return CharStreams.toString(supplier);
  }
}
