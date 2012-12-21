package se.locutus.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.DepartureRPC;
import se.locutus.DeviationsRPC;
import se.locutus.MessageRPC;
import se.locutus.MetroRPC;
import se.locutus.PositionRPC;
import se.locutus.connection.DocumentManager;
import se.locutus.connection.RPCRemote;
import se.locutus.db.Message;
import se.locutus.db.MessageTemp;
import se.locutus.db.PositionCache;
import se.locutus.db.SQLWrapper;
import se.locutus.util.Content;
import se.locutus.util.Debug;
import se.locutus.util.Stat;

/**
 * Servlet implementation class Fetcher
 */
@WebServlet("/F")
public class Fetcher extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public static final int METRO = 1;
	public static final int COMBINED = 3;
	private static Fetcher mInstance;
	
	private ArrayList<RPCRemote> rpcs = new ArrayList<RPCRemote>();
	public static ArrayList<RPCRemote> getRPCs() {
		if(mInstance != null)
			return mInstance.rpcs;
		else 
			return null;
	}
	
    public Fetcher() {
    	//Message.createTable();
    	mInstance = this;
    	rpcs.add( new DeviationsRPC() );
    	rpcs.add( new PositionRPC() );
    	rpcs.add( new MessageRPC() );
    	rpcs.add( new MetroRPC() );
    	rpcs.add( new DepartureRPC() );
    	for(RPCRemote r : rpcs) {
    		Debug.addStat(r);
    	}
    }
       
    private void writeResponse(HttpServletRequest request, HttpServletResponse response, HashMap<String,Object> map, boolean small) throws IOException {
    	String json = Content.toJSON(map,small);
    	response.setCharacterEncoding("UTF-8");
    	response.setContentType("application/json");
    	response.getWriter().print(json);
    }
     
	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		
		long time = System.currentTimeMillis();
		Debug.print(Fetcher.class,"Got request, working...");
		
		HashMap<String, Object> map = new HashMap<String,Object>();
		for(RPCRemote rpc : this.rpcs) {
			if(rpc.parseMessage(request, response, map)) {
				return;
			}
		}	
		
		if(map.size() == 0) {
			Content.missing(response);
			return;
		}
		
		boolean small = request.getParameter("sm") != null;
		long ttime = (System.currentTimeMillis()-time);
		Debug.print(Fetcher.class,"request served in "+ttime+" ms ");
		Stat.responseTime(ttime);
		this.writeResponse(request, response, map, small);		
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
	}

	@Override
	public void destroy() {
		SQLWrapper.close();
	}

}
