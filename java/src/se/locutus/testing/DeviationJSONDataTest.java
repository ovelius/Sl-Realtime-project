package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

import org.junit.Test;

import se.locutus.departuredata.DeviationJSON;
import se.locutus.departuredata.DeviationJSONData;

public class DeviationJSONDataTest {

  @SuppressWarnings("resource")
  private static String fileContents(String fileName) throws FileNotFoundException {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }

  @Test
  public void testBasicExtraction() throws Exception {
    DeviationJSONData data = new DeviationJSONData(fileContents("./testdata/deviations.json"));
    assertEquals(91, data.getDeviationsList().size());

    DeviationJSON d = data.getDeviationsList().get(0);
    assertEquals(4050000290912502L, d.getaDevCaseGid());
    assertEquals(7, d.getaLineNumber());
    assertEquals(1400L, d.getaSiteId());
    assertEquals("Buss mellan Liljevalchs/Gröna Lund och Waldemarsudde", d.getaHeader());
    assertEquals(null, d.getaDetails());
    assertEquals(1383019200000L, d.getaFromDateTime().getTime());
    assertEquals(1385740800000L, d.getaUpToDateTime().getTime());

    assertEquals(d, data.getDeviations(d.getaSiteId()).get(d.getaLineNumber()));
  }
}
