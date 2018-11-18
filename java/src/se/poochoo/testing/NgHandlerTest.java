package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import org.junit.Rule;
import org.junit.Test;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;

import se.locutus.ng.NgRequestHandler;
import se.locutus.proto.Ng.ResponseData;
import se.locutus.proto.Ng.ResponseHeader;
import se.locutus.proto.Ng.DeparturesFilter;
import se.locutus.proto.Ng.PingRequestResponse;
import se.locutus.proto.Ng.RequestData;
import se.locutus.proto.Ng.RequestHeader;
import se.locutus.proto.Ng.StopDataRequest;
import se.locutus.proto.Ng.WidgetLoadResponseData;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;

public class NgHandlerTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);
  @Inject
  private TestDataLoader loader;
  @Inject
  private MockHttpServletRequest request;
  @Inject
  private NgRequestHandler handler;
  
  @Test 
  public void testPingPong() throws Exception {
    PingRequestResponse pingRequest = PingRequestResponse.newBuilder()
        .setLocalTimestampMillis(123)
        .build();
    ResponseData data = handler.handle(
        baseRequest().setPingRequest(pingRequest)
        .build());
    assertEquals(pingRequest, data.getPingResponse());
  }
  
  @Test 
  public void testDepatureFilterLoadNoDepartures() throws Exception {
    loader.addResponseFile("./testdata/realtimedepartures9302-ng.json");
    ResponseData expectedData = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder())
        .build();
    ResponseData data = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302L)
            .setDeparturesFilter(DeparturesFilter.newBuilder()
                .addDepartures("12 anka")))
        .build());
    
    assertEquals(expectedData, data);
  }
  
  @Test 
  public void testDepatureFilterLoad() throws Exception {
    loader.addResponseFile("./testdata/realtimedepartures9302-ng.json");
    ResponseData expectedData = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder()
            .setLine1("11 Akalla")
            .setMinutes("2 min.")
            .setSeconds(140)
            .setColor(-16776961)
            .setLine2("11 Akalla 6 min.,  11 Kungsträdgården 21:15,  11 Akalla 16 min.,  11 Kungsträdgården 21:30"))
        .build();
    ResponseData data = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302L)
            .setDeparturesFilter(DeparturesFilter.newBuilder()
                .addDepartures("11 Kungsträdgården")
                .addDepartures("11 Akalla")))
        .build());
    
    assertEquals(expectedData, data);
  }
  
  private RequestData.Builder baseRequest() {
    return RequestData.newBuilder().setRequestHeader(
        RequestHeader.newBuilder().setApi(22).setId(99));
  }
}
