package se.poochoo.testing;

import org.junit.Ignore;
import org.junit.Test;

import se.locutus.proto.Messages.RequestHeader;
import se.locutus.util.Debug;
import se.poochoo.DepartureFetcher;
import se.poochoo.DepartureSelector;
import se.poochoo.DeviationsHandler;
import se.poochoo.SmartRequestHandler;
import se.poochoo.StopSelector;
import se.poochoo.proto.Messages.SearchQuery;
import se.poochoo.proto.Messages.SelectionDeviceData;
import se.poochoo.proto.Messages.SmartRequest;
import se.poochoo.proto.Messages.SmartRequestHeader;
import se.poochoo.proto.Messages.SelectionDeviceData.Position;

public class ProdTest {

  private SmartRequestHandler handler = new SmartRequestHandler(
      new StopSelector(), new DepartureFetcher(), new DepartureSelector(), new DeviationsHandler());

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
