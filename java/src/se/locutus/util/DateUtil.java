package se.locutus.util;


import java.util.Date;
import java.util.TimeZone;

public class DateUtil {

	
	public static final TimeZone SV = TimeZone.getTimeZone("CET");
	public static final TimeZone THISZONE = TimeZone.getDefault();
	
	public static long getTimeMillis() {
		
		return System.currentTimeMillis();
	}
	
	/*public int minDif(Date d,Date d2) {
		Calendar calendar = new Calendar();
		
	}*/
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		System.out.println( SV.getOffset(new Date().getTime()));
		System.out.println( THISZONE.getOffset(new Date().getTime()));

	}

}
