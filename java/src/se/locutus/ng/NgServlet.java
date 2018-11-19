package se.locutus.ng;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.google.common.base.Stopwatch;
import com.google.protobuf.TextFormat;
import com.googlecode.protobuf.format.JsonFormat;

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
	  Statistics.reportApi(header);
	  System.err.println("Got response " + responseData + " in " + watch.elapsed(TimeUnit.MILLISECONDS) + " millis");
	  response.setContentType(BINARY_CONTENT);
	  response.getOutputStream().write(responseData.toByteArray());	 
	}

}
