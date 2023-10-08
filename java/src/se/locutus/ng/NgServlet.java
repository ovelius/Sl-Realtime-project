package se.locutus.ng;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.google.common.base.Stopwatch;
import com.google.inject.Inject;
import com.google.inject.Singleton;

import se.locutus.proto.Ng.ResponseData;
import se.poochoo.SmartRequestProviders;
import se.poochoo.Statistics;
import se.locutus.proto.Ng.RequestData;

/**
 * Servlet implementation class NgServlet
 */
@Singleton
public class NgServlet extends HttpServlet {
    private static final String BINARY_CONTENT = "application/octet-stream";
	private static final long serialVersionUID = 1L;

	@Inject
	private NgRequestHandler handler;

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.getWriter().append("Wrong request type :)");
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
	  RequestData data = null;
	  Stopwatch watch = Stopwatch.createStarted();
	  byte[] bytes = SmartRequestProviders.readFully(request.getInputStream());
	  if (request.getContentType().equals(BINARY_CONTENT)) {
	    data = RequestData.parseFrom(bytes);
	  } else {
	    doGet(request, response);
	    return;
	  }
	  ResponseData responseData = handler.handle(data);
	  watch.stop();
	  System.err.println("Got response " + responseData + " in " + watch.elapsed(TimeUnit.MILLISECONDS) + " millis");
	  response.setContentType(BINARY_CONTENT);
	  response.getOutputStream().write(responseData.toByteArray());	 
	  Statistics.report(getClass(), "request_handled");
	}

}
