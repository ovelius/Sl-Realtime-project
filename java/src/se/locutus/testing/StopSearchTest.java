package se.locutus.testing;

import static org.junit.Assert.assertEquals;

import javax.inject.Inject;

import org.junit.Rule;
import org.junit.Test;

import com.google.guiceberry.junit4.GuiceBerryRule;

import se.locutus.StopMetaDataLoader;
import se.locutus.departuredata.StopSearchData;
import se.locutus.departuredata.StopSearchData.SingleStopData;
import se.locutus.testing.util.PooChooTestModule;
import se.locutus.testing.util.TestDataLoader;

public class StopSearchTest {
  @Rule
  public final GuiceBerryRule guiceBerry =
      new GuiceBerryRule(PooChooTestModule.class);

  @Inject
  private StopMetaDataLoader metaDataLoader;
  @Inject
  private TestDataLoader loader;
  
  @Test
  public void testSearchStops() throws Exception {
    loader.addResponseFileAndClearCache("./testdata/typeahead2.json");

    StopSearchData data = metaDataLoader.load("ooga");
    assertEquals(20, data.getResponseData().size());
    
    SingleStopData single = data.getResponseData().get(0);
    assertEquals("Södersjukhuset (Stockholm)", single.getName());
    assertEquals(18057279L, single.getX());
    assertEquals(59310000L, single.getY());
  }
  
}
