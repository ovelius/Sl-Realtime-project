package se.locutus.testing;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;

import org.junit.Test;

import se.locutus.db.SQLWrapper;
import se.locutus.servlets.TripSerlvet;
import se.locutus.util.Debug;


public class TripServletTest {

  @Test
  public void testSpecifcTrip() throws ServletException, IOException {
    //SQLWrapper.testModeOn();
    HttpServletRequestTest request = new HttpServletRequestTest();
    HttpServletResponseTest response = new HttpServletResponseTest();

    request.putParameter("lng", "18.057773");
    request.putParameter("lat", "59.331061");
    request.putParameter("sid", "9200");
    request.putParameter("from", "7000");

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
