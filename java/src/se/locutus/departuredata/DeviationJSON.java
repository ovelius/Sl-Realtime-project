package se.locutus.departuredata;

import org.json.JSONException;
import org.json.JSONObject;

public class DeviationJSON {
  //"aLink": "http://storningsinformation.sl.se/?DMVID=4050000290912773",
  /*//"aCreated": "2013-09-27T09:56:39.193",
  //"aMainNews": "false",
 // "aSortOrder": 1,
  
  "aHeader": "Buss mellan Liljevalchs/Gröna Lund och Waldemarsudde",
  "aDetails": "Spårvägstrafiken på linje 7 ersätts med buss mellan Liljevalchs/Gröna Lund och Waldemarsudde under vissa tider på vardagar från och med 2013-09-30 på grund av tillgänglighetsanpassning av hållplatser.\nDetta planeras pågå till och med 2013-11-29.\n\nMåndag kl 05:00 till och med fredag kl 17:00 kör spårvagnarna mellan Sergels torg och en tillfällig hållplats vid Liljevalchs/Gröna lund i Alkärret. Under den tiden ersätter bussar mellan Alkärret och Waldemarsudde. Från fredag kl 17:00 till måndag kl 02:15 kör spårvagnarna som vanligt mellan Sergels torg och Waldemarsudde.",
  "aScope": " Spårväg City 7",
  "aDevCaseGid": 4050000290912502,
  "aDevMessageVersionNumber": 2,
  "aScopeElements": " Spårväg City 7",
  "aMobileLink": "http://mini.sl.se/ext/mobilta.sl.se/DeviationList.aspx?MessageID=4050000290912773",
  "aFromDateTime": "2013-10-29T05:00:00",
  "aUpToDateTime": "2013-11-29T17:00:00",
  "aUpdated": "2013-09-27T09:56:39.193",
  "aInternalNote": null,
  "aPriority": 49,
  "aTransportMode": "TRAM" */
  private int aLineNumber;
  private long aSiteId;
  
  public DeviationJSON(JSONObject json) throws JSONException {
    aLineNumber = json.getInt("aLineNumber");
    json.getString("aSiteId");
    System.err.println(json.get("aSiteId"));
    aSiteId = (long)json.getInt("aSiteId");
  }
  
 
}
