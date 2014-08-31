package se.locutus.departuredata;

import java.time.Instant;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.JSONUtils;

import com.google.common.base.Preconditions;

public class MetroDepartureData {
  private final Instant createTime;
  // Fields are named after the JSON keys.
  private final String StopAreaName;
  @Nullable
  private final String GroupOfLine;
  private final String DisplayTime;
  @Nullable
  private final String SafeDestinationName;
  private final int GroupOfLineId;
  private final int DepartureGroupId;
  @Nullable
  private final String PlatformMessage;
  private final String TransportMode;
  // Derived from TransportMode.
  private final TrafficType trafficType;
  private final String LineNumber;
  private final String Destination;
  private final int JourneyDirection;
  private final int SiteId;

  public MetroDepartureData(
      Instant createTime,
      JSONObject json) throws JSONException {
    this.createTime = createTime;
    StopAreaName = json.getString("StopAreaName");
    GroupOfLine = json.optString("GroupOfLine");
    DisplayTime = json.getString("DisplayTime");
    SafeDestinationName = json.optString("SafeDestinationName");
    GroupOfLineId = JSONUtils.getFieldAsInt(json, "GroupOfLineId", Integer.MIN_VALUE);
    DepartureGroupId = JSONUtils.getFieldAsInt(json, "DepartureGroupId", Integer.MIN_VALUE);
    PlatformMessage = json.optString("PlatformMessage");
    TransportMode = json.getString("TransportMode");
    trafficType = TrafficTypes.fromString(TransportMode);
    LineNumber = json.getString("LineNumber");
    Destination = json.getString("Destination");
    JourneyDirection = JSONUtils.getFieldAsInt(json, "JourneyDirection");
    SiteId = JSONUtils.getFieldAsInt(json, "SiteId");
    // Ensure DisplayTime is well formed.
    Preconditions.checkState(
        DisplayTime.contains(":") || DisplayTime.endsWith(" min") || DisplayTime.equals("Nu"), 
        "Malformed DisplayTime '%s'", DisplayTime);
  }
  public String getStopAreaName() {
    return StopAreaName;
  }
  @Nullable
  public String getGroupOfLine() {
    return GroupOfLine;
  }
  public String getDisplayTime() {
    return DisplayTime;
  }
  @Nullable
  public String getSafeDestinationName() {
    return SafeDestinationName;
  }
  public int getGroupOfLineId() {
    return GroupOfLineId;
  }
  public int getDepartureGroupId() {
    return DepartureGroupId;
  }
  @Nullable
  public String getPlatformMessage() {
    return PlatformMessage;
  }
  public String getTransportMode() {
    return TransportMode;
  }
  public TrafficType getTrafficType() {
    return trafficType;
  }
  public String getLineNumber() {
    return LineNumber;
  }
  public String getDestination() {
    return Destination;
  }
  public int getJourneyDirection() {
    return JourneyDirection;
  }
  public int getSiteId() {
    return SiteId;
  }
  public Instant getCreateTime() {
    return createTime;
  }
  public boolean isRealtime() {
    return false;
  }
  @Override
  public String toString() {
    return String.format("%s:%s - %s\n%s %s %s",
        getClass().getSimpleName(), getSiteId(), createTime, 
        getLineNumber(), getDestination(), getDisplayTime());
  }
}
