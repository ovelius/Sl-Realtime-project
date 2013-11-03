package se.locutus.departuredata;

import java.text.ParseException;
import java.util.Date;

import org.json.JSONException;
import org.json.JSONObject;

public class DeviationJSON {
  //"aLink": "http://storningsinformation.sl.se/?DMVID=4050000290912773",
  /*//"aCreated": "2013-09-27T09:56:39.193",
  //"aMainNews": "false",
 // "aSortOrder": 1,
  
  "aHeader": "Buss mellan Liljevalchs/Gr�na Lund och Waldemarsudde",
  "aDetails": "Sp�rv�gstrafiken p� linje 7 ers�tts med buss mellan Liljevalchs/Gr�na Lund och Waldemarsudde under vissa tider p� vardagar fr�n och med 2013-09-30 p� grund av tillg�nglighetsanpassning av h�llplatser.\nDetta planeras p�g� till och med 2013-11-29.\n\nM�ndag kl 05:00 till och med fredag kl 17:00 k�r sp�rvagnarna mellan Sergels torg och en tillf�llig h�llplats vid Liljevalchs/Gr�na lund i Alk�rret. Under den tiden ers�tter bussar mellan Alk�rret och Waldemarsudde. Fr�n fredag kl 17:00 till m�ndag kl 02:15 k�r sp�rvagnarna som vanligt mellan Sergels torg och Waldemarsudde.",
  "aScope": " Sp�rv�g City 7",
  "aDevCaseGid": 4050000290912502,
  "aDevMessageVersionNumber": 2,
  "aScopeElements": " Sp�rv�g City 7",
  "aMobileLink": "http://mini.sl.se/ext/mobilta.sl.se/DeviationList.aspx?MessageID=4050000290912773",
  "aFromDateTime": "2013-10-29T05:00:00",
  "aUpToDateTime": "2013-11-29T17:00:00",
  "aUpdated": "2013-09-27T09:56:39.193",
  "aInternalNote": null,
  "aPriority": 49,
  "aTransportMode": "TRAM" */
  private long aDevCaseGid;
  private int aLineNumber;
  private long aSiteId = -1;
  private String aHeader;
  private String aDetails;
  private Date aFromDateTime;
  private Date aUpToDateTime;

  public DeviationJSON(JSONObject json) throws JSONException, ParseException {
    if (0 != json.optInt("aSiteId")) {
      aDevCaseGid = json.getLong("aDevCaseGid");
      aSiteId = json.getInt("aSiteId");
      aLineNumber = json.getInt("aLineNumber");
      aHeader = json.getString("aHeader");
      if (json.has("eDetails") && json.optString("aDetails") != null) {
        aDetails = json.getString("aDetails");
      }
      aFromDateTime = Departure.TIMESTAMP.parse(json.getString("aFromDateTime"));
      aUpToDateTime = Departure.TIMESTAMP.parse(json.getString("aUpToDateTime"));
    }
  }

  public boolean equals(Object o) {
    if (o instanceof DeviationJSON) {
      return ((DeviationJSON) o).aDevCaseGid == aDevCaseGid;
    }
    return false;
  }

  public boolean isInitialized() {
    return aSiteId != -1;
  }

  public long getaDevCaseGid() {
    return aDevCaseGid;
  }

  public int getaLineNumber() {
    return aLineNumber;
  }

  public long getaSiteId() {
    return aSiteId;
  }

  public String getaHeader() {
    return aHeader;
  }

  public String getaDetails() {
    return aDetails;
  }

  public Date getaFromDateTime() {
    return aFromDateTime;
  }

  public Date getaUpToDateTime() {
    return aUpToDateTime;
  }
}
