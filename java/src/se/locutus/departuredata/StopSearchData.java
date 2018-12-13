package se.locutus.departuredata;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.util.JSONUtils;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;

public class StopSearchData {

  public static class SingleStopData {
    /**
     * Since we are not getting proper doubles, this method converts
     * a long such as 18002004 to a double 18.002004.
     */
    private static double formatAsDoubleCoordinate(long v) {
      String asString = String.valueOf(v);
      Preconditions.checkArgument(asString.length() > 2,
          "%s seems to be too short to be a coordinate", v);
      String first = asString.substring(0, 2);
      String second = asString.substring(2);
      return Double.parseDouble(
          String.format("%s.%s", first, second));
    }

    private final String Name;
    private final int SiteId;
    private final String Type;
    private final long X; // Lon.
    private final long Y; // Lat.

    public SingleStopData(JSONObject json) throws JSONException {
      this.Name = json.getString("Name");
      this.SiteId = JSONUtils.getFieldAsInt(json, "SiteId");
      this.Type = json.getString("Type");
      this.X = json.getLong("X");
      this.Y = json.getLong("Y");
    }

    public String getName() {
      return Name;
    }

    public int getSiteId() {
      return SiteId;
    }

    public String getType() {
      return Type;
    }

    public long getX() {
      return X;
    }

    public long getY() {
      return Y;
    }

    public double getLat() {
      return formatAsDoubleCoordinate(Y);
    }

    public double getLng() {
      return formatAsDoubleCoordinate(X);
    }

    @Override
    public String toString() {
      return String.format("%s %s %s %s %s", Name, SiteId, Type, Y, X);
    }
  }

  private final int StatusCode;
  @Nullable
  private final String Message;
  private final int ExecutionTime;
  private final ImmutableList<SingleStopData> ResponseData;

  public StopSearchData(String jsonData) {
    try {
      JSONObject json = new JSONObject(jsonData);
      this.StatusCode = json.getInt("StatusCode");
      this.Message = json.optString("Message");
      SlApiError.checkState(StatusCode == 0, "StatusCode %s, message: %s", StatusCode, Message);
      this.ExecutionTime = json.getInt("ExecutionTime");
      ImmutableList.Builder<SingleStopData> builder = ImmutableList.builder();
      for (JSONObject responseData : JSONUtils.getJSONArrayAsList(json, "ResponseData")) {
        builder.add(new SingleStopData(responseData));
      }
      this.ResponseData = builder.build();
    } catch (JSONException e) {
      throw new IllegalStateException(e);
    }
  }

  public static String buildURI(String query) {
    return "http://api.sl.se/api2/typeahead.json?key=87bae0d182d6489fa4fe05eaa576a5dc&maxresults=20&searchstring=" + query;
  }

  @Override
  public String toString() {
    return String.format("StatusCode: %s, ExecutionTime: %s ResponseData:\n%s",
        StatusCode, ExecutionTime, ResponseData);
  }

  public int getStatusCode() {
    return StatusCode;
  }

  public String getMessage() {
    return Message;
  }

  public int getExecutionTime() {
    return ExecutionTime;
  }

  public ImmutableList<SingleStopData> getResponseData() {
    return ResponseData;
  }
}
