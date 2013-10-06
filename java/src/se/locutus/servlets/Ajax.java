package se.locutus.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.Autocomplete;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Content;
import se.locutus.util.ViewDepartureStatistics;

/**
 * Servlet implementation class Ajax
 */
@WebServlet("/Ajax")
public class Ajax extends HttpServlet {
  private static final long serialVersionUID = 1L;
  /**
   * @see HttpServlet#HttpServlet()
   */
  public Ajax() {
      super();
      // TODO Auto-generated constructor stub
  }

  private Autocomplete searcher = new Autocomplete();
  /**
   * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    String q = request.getParameter("q");
    String d = request.getParameter("d");
    if( q != null) {
      response.setCharacterEncoding("UTF-8");
        response.setContentType("text/json");

        HashMap<String,Object> map = new HashMap<String,Object>();
        searcher.buildSuggestions(q.toLowerCase(), map, 0);

        ArrayList<String> suggestions = (ArrayList<String>)map.get("suggestions");
        String data = suggestions.toString().replace('\'', '"');
        response.getOutputStream().write( data.getBytes()); 
      return;
    }
    if(d!= null) {
      try {
        Connection connection = SQLWrapper.getConnection();
        PreparedStatement st = connection.prepareStatement("SELECT DISTINCT name FROM sl.departures WHERE name LIKE ? LIMIT 5");
        st.setString(1, "'"+d+"%");
        ResultSet rs = st.executeQuery();
        StringBuilder data = new StringBuilder();
        while(rs.next()) {
          data.append(rs.getString("name")); data.append("\n");
        }
        response.getOutputStream().write(data.toString().getBytes());
        connection.close();
      } catch (SQLException e) {
        e.printStackTrace();
      }
      return;
    }

    TreeMap<String,String> data = new TreeMap<String,String>();
    try{
      ViewDepartureStatistics.getData(request,data);
    } catch(Exception e) {
      data.put("Fel", e.toString());
      e.printStackTrace();
    }
    response.setCharacterEncoding("UTF-8");
      response.setContentType("application/json");
      String out = Content.toJSON(data);
      response.getOutputStream().write(out.getBytes());
  }

  /**
   * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
   */
  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    // TODO Auto-generated method stub
  }

}
