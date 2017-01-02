package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.util.HashMap;

import org.junit.Rule;
import org.junit.Test;

import com.google.guiceberry.junit4.GuiceBerryRule;
import com.google.inject.Inject;

import se.locutus.DepartureRPC;
import se.locutus.testing.MockHttpServletRequest;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;
import se.locutus.util.Debug;

public class WidgetTests {
  @Rule
  public final GuiceBerryRule guiceBerry =
  new GuiceBerryRule(PooChooTestModule.class);
  @Inject
  private TestDataLoader loader;
  @Inject
  private MockHttpServletRequest request;
  @Inject
  private DepartureRPC depatureRpc;
  
  @Test
  public void testBasicWidgetLoad() throws IOException {
    Debug.enable();
    loader.addResponseFile("./testdata/realtimedepartures9162.json");
   
    // http://anka.locutus.se/F?sid=9162&t=3&a=123&d=165%20Farsta%20centrum
    request.putParameter("sid", "9162");
    request.putParameter("t", "3");
    request.putParameter("d", "165 Farsta centrum,167 Farsta centrum");
    
    HashMap<String, Object> responseData = new HashMap<>();
    depatureRpc.parseMessage(request, null, responseData);  
    
    HashMap<String, Object> expectedData = new HashMap<>();
    expectedData.put("dataAge", "0");
    expectedData.put("scale", 14L);
    expectedData.put("min", "7 min.");
    expectedData.put("line1", "165 Farsta centrum");
    expectedData.put("line2", "167 Farsta centrum 22 min,  165 Farsta centrum 15:41,  167 Farsta centrum 15:56");
    assertEquals(responseData.keySet(), expectedData.keySet());
    for (String key : responseData.keySet()) {
      assertEquals(responseData.get(key).toString(),
          expectedData.get(key).toString());
    }
  }
  
}
