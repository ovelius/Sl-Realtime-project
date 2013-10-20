package se.locutus.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

import org.junit.Test;

import se.locutus.departuredata.DeparturesJSON;

public class DeparturesJSONTest {

  @SuppressWarnings("resource")
  private String fileContents(String fileName) throws FileNotFoundException {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f).useDelimiter("\\Z").next();
  }

  private DeparturesJSON buildFrom(String fileName) throws FileNotFoundException {
    return  new DeparturesJSON(1, fileContents(fileName));
  }

  @Test
  public void testBasic() throws FileNotFoundException {
    DeparturesJSON d = buildFrom("./testdata/deps.json");
    assertEquals(25, d.getDepartures().size());

    System.err.println(d.getDepartures());
  }
}
