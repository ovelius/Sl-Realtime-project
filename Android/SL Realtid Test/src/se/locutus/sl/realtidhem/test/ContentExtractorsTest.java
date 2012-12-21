package se.locutus.sl.realtidhem.test;

import java.util.HashSet;
import java.util.TreeSet;

import android.test.AndroidTestCase;

import se.locutus.sl.realtidhem.util.ContentExtractors;


public class ContentExtractorsTest extends AndroidTestCase {

  public void testSuggestDepartures() {
    TreeSet<String> ad = new TreeSet<String>();
    ad.add("178 Kista");
    ad.add("179 Kista");

    HashSet<String> sd = new HashSet<String>();
    sd.add("178 Kista");

    HashSet<String> suggested = 
        ContentExtractors.suggestDepartures(ad, sd);
    assertEquals(1, suggested.size());
    assertEquals(suggested.iterator().next(), "179 Kista");
 
    HashSet<String> ignored = new HashSet<String>();
    ignored.add("Kista");

    suggested = ContentExtractors.suggestDepartures(ad, sd, ignored);
    assertNull(suggested);
  }

  public void testBadSuggestions() {
    TreeSet<String> ad = new TreeSet<String>();
    ad.add("178 Kista");
    ad.add("179 Kista");
    ad.add(" ");

    HashSet<String> sd = new HashSet<String>();
    sd.add("178 Kista");
    sd.add(" ");

    HashSet<String> suggested = 
        ContentExtractors.suggestDepartures(ad, sd);
    assertEquals(1, suggested.size());
    assertEquals(suggested.iterator().next(), "179 Kista");
 
    HashSet<String> ignored = new HashSet<String>();
    ignored.add("Kista");

    suggested = ContentExtractors.suggestDepartures(ad, sd, ignored);
    assertNull(suggested);
  }
}
