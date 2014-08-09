package se.locutus.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Date;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import se.locutus.db.MessageTemp;

import com.google.inject.Singleton;

/**
 * Servlet implementation class SMSServlet
 */
@Singleton
public class SMSServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	@Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setCharacterEncoding("ISO-8859-1");
		PrintWriter out = response.getWriter();
 
		try {
			// Plocka ut avs�ndarnumret
			String nr = request.getParameter("nr");
			// Plocka ut operat�ren SMS:et skickades in via (f�r egen vinststatistik)
			//String operator = request.getParameter("operator");
			// Plocka ut priset slutanv�ndaren blev debiterad (f�r egen vinststatistik)
			//int tariff = Integer.parseInt(request.getParameter("tariff"));	
			// Plocka ut SMS-meddelandet
			String sms = request.getParameter("sms");
			
			
			if( nr == null || sms == null || sms.toLowerCase().indexOf("realtidsms ") == -1  ){
				out.println("This is not where I parked my car.");				
			} else {
				sms = sms.substring(11).trim();
				boolean url = sms.startsWith("http://");
				if( sms.length() > 65 && !url)
					sms = sms.substring(0,65);
				if( sms.length() > 150 && url)
					sms = sms.substring(0,150);				
				
				else if( sms.length() < 2) {
					out.println("Tack f�r ditt st�d! http://bit.ly/A6Pz3F ");
					return;
				}
				
				
				MessageTemp t = new MessageTemp(nr, sms);
				if( MessageTemp.scheduleMessage(t) ) {
					out.println("Tack f�r ditt st�d! Ditt meddelande '"+t.getText()+"' kommer visas inom n�gra minuter.");
				} else {
					String time = MessageTemp.PRINTSTAMP.format( new Date(t.getStart()) );
					out.println("Tack f�r ditt st�d! Ditt meddelande '"+t.getText()+"' �r i k� och visas fr�n och med ca "+time);
				}
			}
		} catch (Exception e) {
			out.println("Systemfel rapportera till ovelius@kth.se");
			e.printStackTrace();
		}
	}

	

}
