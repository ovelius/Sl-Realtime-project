package se.locutus.connection;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public interface RPCRemote extends RPCStat {
	public boolean parseMessage(HttpServletRequest request,HttpServletResponse response,HashMap<String,Object> messages) throws IOException;
	
}

