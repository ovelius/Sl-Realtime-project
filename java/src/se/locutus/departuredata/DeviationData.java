package se.locutus.departuredata;

import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.util.JSONUtils;

public final class DeviationData {
  private final String Text;
  private final String Consequence;
  private final int ImportanceLevel;

  public DeviationData(JSONObject json) throws JSONException {
    this.Text = json.getString("Text");
    this.Consequence = json.getString("Consequence");
    this.ImportanceLevel = JSONUtils.getFieldAsInt(json, "ImportanceLevel");
  }

  public String getText() {
    return Text;
  }

  public String getConsequence() {
    return Consequence;
  }

  public int getImportanceLevel() {
    return ImportanceLevel;
  }
}
