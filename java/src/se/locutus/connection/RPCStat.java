package se.locutus.connection;

import java.util.Map;

import javax.servlet.http.HttpServletRequest;

public interface RPCStat {
	public void getStatistics(Map<String,String> map, HttpServletRequest request, boolean write);
}
