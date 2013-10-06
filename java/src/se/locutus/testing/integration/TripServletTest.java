package se.locutus.testing.integration;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.HashMap;

import javax.servlet.ServletException;

import org.junit.Before;
import org.junit.Test;

import se.locutus.db.PositionQuery;
import se.locutus.db.SQLWrapper;
import se.locutus.servlets.TripSerlvet;
import se.locutus.testing.HttpServletRequestTest;
import se.locutus.testing.HttpServletResponseTest;
import se.locutus.util.Debug;


public class TripServletTest {

  @Before
  public void setUp() {
    Debug.enable();
    PositionQuery.enable();
    SQLWrapper.enable();
  }

  @Test
  public void testSpecifcTrip() throws ServletException, IOException {
    HttpServletRequestTest request = new HttpServletRequestTest();
    HttpServletResponseTest response = new HttpServletResponseTest();

    request.putParameter("lng", "18.057773");
    request.putParameter("lat", "59.331061");
    request.putParameter("sid", "9200");
    request.putParameter("from", "1007");

    TripSerlvet tp = new TripSerlvet();
    Debug.enable();
    tp.doGet(request, response);
    assertEquals("application/json", response.getContentType());

    HashMap<String, Object> jsonData = response.getDataAsJSON();
    for (String key : jsonData.keySet()) {
      System.out.println(key+" : "+jsonData.get(key));
    }
  }

}
