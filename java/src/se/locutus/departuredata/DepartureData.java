package se.locutus.departuredata;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.util.JSONUtils;

import com.google.common.collect.ImmutableList;

public class DepartureData extends MetroDepartureData {
  public static final SimpleDateFormat TIMESTAMP = 
      new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

  private final int StopAreaNumber;
  private final int StopPointNumber;
  @Nullable
  private final String StopPointDesignation;
  private final Instant TimeTabledDateTime;
  private final Instant ExpectedDateTime;
  private final ImmutableList<DeviationData> deviations;

  public DepartureData(Instant createTime, JSONObject json)
      throws JSONException, ParseException {
    super(createTime, json);
    StopAreaNumber = JSONUtils.getFieldAsInt(json, "StopAreaNumber");
    StopPointNumber = JSONUtils.getFieldAsInt(json, "StopPointNumber");
    StopPointDesignation = json.optString("StopPointDesignation");
    TimeTabledDateTime = TIMESTAMP.parse(json.getString("TimeTabledDateTime")).toInstant();
    ExpectedDateTime = TIMESTAMP.parse(json.getString("ExpectedDateTime")).toInstant();
    ImmutableList.Builder<DeviationData> deviationsBuilder = ImmutableList.builder();
    for (JSONObject JSONDeviation : JSONUtils.getJSONArrayAsList(json, "Deviations")) {
      deviationsBuilder.add(new DeviationData(JSONDeviation));
    }
    deviations = deviationsBuilder.build();
  }
  public static SimpleDateFormat getTimestamp() {
    return TIMESTAMP;
  }

  public int getStopAreaNumber() {
    return StopAreaNumber;
  }

  public int getStopPointNumber() {
    return StopPointNumber;
  }

  @Nullable
  public String getStopPointDesignation() {
    return StopPointDesignation;
  }

  public Instant getTimeTabledDateTime() {
    return TimeTabledDateTime;
  }

  public Instant getExpectedDateTime() {
    return ExpectedDateTime;
  }

  @Override
  public boolean isRealtime() {
    return !TimeTabledDateTime.equals(ExpectedDateTime);
  }
  public ImmutableList<DeviationData> getDeviations() {
    return deviations;
  }
}
