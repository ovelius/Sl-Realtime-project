package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;

import se.locutus.db.Message;
import se.locutus.ng.NgRequestHandler;
import se.locutus.proto.Ng.ResponseData;
import se.locutus.proto.Ng.ResponseHeader;
import se.locutus.proto.Ng.StopData;
import se.locutus.proto.Ng;
import se.locutus.proto.Ng.DeparturesFilter;
import se.locutus.proto.Ng.LineFilter;
import se.locutus.proto.Ng.NgTrafficType;
import se.locutus.proto.Ng.PingRequestResponse;
import se.locutus.proto.Ng.RequestData;
import se.locutus.proto.Ng.RequestHeader;
import se.locutus.proto.Ng.StopDataRequest;
import se.locutus.proto.Ng.WidgetLoadResponseData;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.testing.util.TestUtil;
import se.locutus.util.Debug;

public class NgHandlerTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);
  @Inject
  private TestDataLoader loader;
  @Inject
  private NgRequestHandler handler;
  
  @Before
  public void before() throws Exception {
    TestUtil.clearDbAndPutTestMappings();
    Message.createTable();
  }
  
  @After
  public void after() {
    Debug.disable();
  }
  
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
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures9302-ng.json");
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
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures9302-ng.json");
    ResponseData expectedData = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder()
            .setLine1("11 Akalla")
            .setMinutes("2 min.")
            .setSeconds(140)
            .setColor(-16776961)
            .setLine2("11 Akalla 6 min.,  11 Kungsträdgården 14 min,  11 Akalla 16 min.,  11 Kungsträdgården 21:30"))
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
  
  @Test 
  public void testLineFilterLoadBusLine() throws Exception {
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002-ng.json");
    ResponseData expectedData = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder()
            .setLine1("53 Cityterminalen")
            .setMinutes("24 min.")
            .setSeconds(1475)
            .setColor(16711680)
            .setLine2("53 Cityterminalen 21:51"))
        .build();
    ResponseData data = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302L)
            .addLineFilter(LineFilter.newBuilder()
                .setGroupOfLineId(1694)
                .setDirectionId(2)))
        .build());
    
    assertEquals(expectedData, data);
  }
  

  @Test 
  public void testAllDeps() throws Exception {
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures9302-ng.json");
    ResponseData data = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302))
        .build());
    
    //assertEquals(10, data.getAllDepaturesResponse().getDepatureDataCount());
    assertEquals(StopData.newBuilder()
        .setCanonicalName("Kista (Stockholm)")
        .setDisplayName("Kista")
        .setSiteId(9302L)
        .setLat(59.403469)
        .setLng(17.942594).build(), data.getAllDepaturesResponse().getStopData());
    assertEquals(Ng.DepartureData.newBuilder()
        .setGroupOfLineId(87517774)
        .setColor(-16776961)
        .setTrafficType(NgTrafficType.BUS)
        .setCanonicalName("179 Sollentuna station")
        .setDirectionId(1).build(), data.getAllDepaturesResponse().getDepatureData(0));
  }
  
  @Test 
  public void testLoadSubwayBothWays() throws Exception {
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002-ng.json");
    
    ResponseData expectedData1 = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder()
            .setLine1("14 Fruängen")
            .setMinutes("1 min")
            .setSeconds(60)
            .setColor(-65536)
            .setLine2("13 Norsborg 6 min,  14 Fruängen 12 min"))
        .build();
    ResponseData data1 = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302L)
            .addLineFilter(LineFilter.newBuilder()
                .setGroupOfLineId(220272046)
                .setDirectionId(2)))
        .build());
    
    assertEquals(expectedData1, data1);
    

    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002-ng.json");
    ResponseData expectedData2 = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder()
            .setLine1("14 Mörby centrum")
            .setMinutes("4 min")
            .setSeconds(240)
            .setColor(-65536)
            .setLine2("13 Ropsten 7 min,  14 Mörby centrum 12 min"))
        .build();
    ResponseData data2 = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302L)
            .addLineFilter(LineFilter.newBuilder()
                .setGroupOfLineId(220272046)
                .setDirectionId(1)))
        .build());
    
    assertEquals(expectedData2, data2);
    
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures1002-ng.json");
    ResponseData expectedData3 = ResponseData.newBuilder()
        .setResponseHeader(ResponseHeader.newBuilder().setId(99))
        .setLoadResponse(WidgetLoadResponseData.newBuilder()
            .setLine1("14 Fruängen")
            .setMinutes("1 min")
            .setSeconds(60)
            .setColor(-65536)
            .setLine2("14 Mörby centrum 4 min,  13 Norsborg 6 min,  13 Ropsten 7 min,  14 Fruängen 12 min"))
        .build();
    ResponseData data3 = handler.handle(baseRequest()
        .setStopDataRequest(StopDataRequest.newBuilder()
            .setSiteId(9302L)
            .addLineFilter(LineFilter.newBuilder()
                    .setGroupOfLineId(220272046)
                    .setDirectionId(2))
            .addLineFilter(LineFilter.newBuilder()
                .setGroupOfLineId(220272046)
                .setDirectionId(1)))
        .build());
    assertEquals(expectedData3, data3);
  }
  
  
  
  private RequestData.Builder baseRequest() {
    return RequestData.newBuilder().setRequestHeader(
        RequestHeader.newBuilder().setApi(22).setId(99));
  }
}
