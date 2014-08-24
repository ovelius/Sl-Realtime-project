package se.locutus.departuredata;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.util.JSONUtils;

public class DepartureData extends MetroDepartureData {
  public static final SimpleDateFormat TIMESTAMP = 
      new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

  private final int StopAreaNumber;
  private final int StopPointNumber;
  @Nullable
  private final String StopPointDesignation;
  private final Instant TimeTabledDateTime;
  private final Instant ExpectedDateTime;
  //private Deviations; ??

  public DepartureData(Instant createTime, JSONObject json)
      throws JSONException, ParseException {
    super(createTime, json);
    StopAreaNumber = JSONUtils.getFieldAsInt(json, "StopAreaNumber");
    StopPointNumber = JSONUtils.getFieldAsInt(json, "StopPointNumber");
    StopPointDesignation = json.optString("StopPointDesignation");
    TimeTabledDateTime = TIMESTAMP.parse(json.getString("TimeTabledDateTime")).toInstant();
    ExpectedDateTime = TIMESTAMP.parse(json.getString("ExpectedDateTime")).toInstant();
    // Deviations = json....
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
}
