package se.poochoo.testing;

import org.junit.Ignore;
import org.junit.Test;

import se.locutus.util.Debug;
import se.poochoo.PooChooModule;
import se.poochoo.SmartRequestHandler;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;

import com.google.inject.Guice;

public class ProdTest {

  private final SmartRequestHandler handler = 
      Guice.createInjector(new PooChooModule())
      .getInstance(SmartRequestHandler.class);

  @Ignore
  @Test
  public void testWithAllServers() {
    Debug.enable();
    SmartRequest request =  SmartRequest.newBuilder().setRequestHeader(
        SmartRequestHeader.newBuilder().setApi(1).setId(11)
        )
        .setDeviceData(SelectionDeviceData.newBuilder().setPosition(
            Position.newBuilder().setLat(58.2925221).setLng(17.9416341).setAccuracy(14).setTime(37608)))
            .setDebug(true)
            .setSearchQuery(SearchQuery.newBuilder().setQuery("lilla")).build();
   
    System.err.println(handler.handle(request));
  }
}
