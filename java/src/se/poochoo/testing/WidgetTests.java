package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.HashMap;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.common.collect.ImmutableList;
import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Inject;

import se.locutus.DepartureRPC;
import se.locutus.db.PositionMapping;
import se.locutus.ng.NgAdapter;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.testing.util.TestUtil;
import se.locutus.util.Debug;
import se.poochoo.ColorAdapter;

public class WidgetTests {
  @Rule
  public final GuiceBerryRule guiceBerry = new GuiceBerryRule(PooChooTestModule.class);
  @Inject
  private TestDataLoader loader;
  @Inject
  private MockHttpServletRequest request;
  @Inject
  private DepartureRPC depatureRpc;
  
  @Before
  public void setup() throws Exception {
    TestUtil.clearDbAndPutTestMappings();
  }
  
  @Test
  public void testBasicWidgetLoad() throws IOException {
    loader.addResponseFileAndClearCache("./testdata/realtimedepartures9162-ng.json");
       
    // http://anka.locutus.se/F?sid=9162&t=3&a=123&d=165%20Farsta%20centrum
    request.putParameter("sid", "9162");
    request.putParameter("t", "3");
    request.putParameter("d", "165 Farsta centrum,167 Farsta centrum");
    
    HashMap<String, Object> responseData = new HashMap<>();
    depatureRpc.parseMessage(request, null, responseData);  
    
    HashMap<String, Object> expectedData = new HashMap<>();
    expectedData.put("dataAge", "0");
    expectedData.put("scale", 30L);
    expectedData.put("min", "17 min");
    expectedData.put("line1", "165 Farsta centrum");
    expectedData.put("line2", "165 Farsta centrum 21:48");
    assertEquals(responseData.keySet(), expectedData.keySet());
    for (String key : responseData.keySet()) {
      assertEquals(responseData.get(key).toString(),
          expectedData.get(key).toString());
    }
  }
  
  @Test
  public void testWidgetBoatLoad() throws IOException {
    loader.addResponseFileAndClearCache("./testdata/realtimedeparturesv312-ng-boat.json");
    
    request.putParameter("sid", "312");
    request.putParameter("t", "3");
    request.putParameter("d", "80 Nacka Strand,80 Nybroplan");
    
    HashMap<String, Object> responseData = new HashMap<>();
    depatureRpc.parseMessage(request, null, responseData);
    
    HashMap<String, Object> expectedData = new HashMap<>();
    expectedData.put("dataAge", "0");
    expectedData.put("scale", 34L);
    expectedData.put("min", "12:18");
    expectedData.put("line1", "80 Nacka Strand");
    expectedData.put("line2", "80 Nybroplan 12:52,  80 Nybroplan 13:09");
    assertEquals(responseData.keySet(), expectedData.keySet());
    for (String key : responseData.keySet()) {
      assertEquals(responseData.get(key).toString(),
          expectedData.get(key).toString());
    }
  }
  
  public static void main(String[] args) {
	  Guice.createInjector(new  AbstractModule() {

		@Override
		protected void configure() {
			bind(NgAdapter.class);
		}}).getInstance(NgAdapter.class);
  }
}
