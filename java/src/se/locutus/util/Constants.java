package se.locutus.util;

public class Constants {
   // "tf4MEFaQYSFRx2PR8zaEIsJZwVhWT35E";  
  public static final String REALTIME_KEY =  "8fbd90b5dbc153fbbe04a4aa1389f4e2";
  public static final String REALTIME2_KEY = "OwBrGdrL20KGSSsz537JAd377wZrYE8A";
  private static final String PLANNER_KEY = "8dd2b16fe42e672468a7e4aa869c6a78";

  public static final String DOMAIN_PREFIX = "https://api.trafiklab.se";

  public static final String URL_METRO = 
      DOMAIN_PREFIX + "/sl/realtid/GetDepartures.xml?key=" + 
      REALTIME_KEY + "&siteId=";
  public static final String URI_METRO = 
      "/sl/realtid/GetDepartures.xml?key=" + REALTIME_KEY + "&siteId=";
  public static final String URI_METTRO_JSON =
      "/sl/realtid/GetDepartures.json?key=" + REALTIME_KEY + "&siteId=";


  public static final String URL_REALTIME = 
      DOMAIN_PREFIX + "/sl/realtid/GetDpsDepartures.XML?key=" +
      REALTIME_KEY + "&siteId=";
  public static final String URI_REALTIME = 
      "/sl/realtid/GetDpsDepartures.XML?key=" + REALTIME_KEY + "&siteId=";

  public static final String SESSION_ATTR = "poosession";
}
