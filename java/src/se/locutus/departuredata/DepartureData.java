package se.locutus.departuredata;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.db.TrafficTypes;
import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.JSONUtils;
import se.poochoo.Statistics;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;

public class DepartureData {
  private static final ThreadLocal<SimpleDateFormat> TIMESTAMP = new ThreadLocal<SimpleDateFormat>() {
    @Override protected SimpleDateFormat initialValue() {
      return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss"); 
    }
  };

  private final Instant createTime;
  // Fields are named after the JSON keys.
  private final String StopAreaName;
  @Nullable
  private final String GroupOfLine;
  private final String DisplayTime;
  @Nullable
  private final String SafeDestinationName;
  @Nullable
  private final String PlatformMessage;
  private final String TransportMode;
  // Derived from TransportMode.
  private final TrafficType trafficType;
  private final String LineNumber;
  private final String Destination;
  private final int JourneyDirection;

  private final int StopAreaNumber;
  private final int StopPointNumber;
  @Nullable
  private final String StopPointDesignation;
  private final Instant TimeTabledDateTime;
  private final Instant ExpectedDateTime;
  private final ImmutableList<DeviationData> deviations;

  public DepartureData(Instant createTime, JSONObject json, SecondsUntilDepartureFunction departureFunction, java.time.Clock clock)
      throws JSONException, ParseException {
	this.createTime = createTime;
    StopAreaName = json.getString("StopAreaName");
    GroupOfLine = json.optString("GroupOfLine");
    DisplayTime = json.getString("DisplayTime");
    SafeDestinationName = json.optString("SafeDestinationName");
    PlatformMessage = json.optString("PlatformMessage");
    TransportMode = json.getString("TransportMode");
    trafficType = TrafficTypes.fromString(TransportMode);
    LineNumber = json.getString("LineNumber");
    Destination = json.getString("Destination");
    JourneyDirection = JSONUtils.getFieldAsInt(json, "JourneyDirection");
    // Ensure DisplayTime is well formed.
    Preconditions.checkState(
        DisplayTime.contains(":") || DisplayTime.endsWith(" min") || DisplayTime.equals("Nu"), 
        "Malformed DisplayTime '%s'", DisplayTime);
    
    StopAreaNumber = JSONUtils.getFieldAsInt(json, "StopAreaNumber");
    StopPointNumber = JSONUtils.getFieldAsInt(json, "StopPointNumber");
    StopPointDesignation = json.optString("StopPointDesignation");
    if (json.isNull("TimeTabledDateTime") && json.isNull("ExpectedDateTime")) {
      Preconditions.checkArgument(departureFunction != null, "SecondsUntilDepartureFunction required to handle %s", json);
      long seconds = departureFunction.apply(this);
      TimeTabledDateTime = clock.instant().plusSeconds(seconds);
      ExpectedDateTime = clock.instant().plusSeconds(seconds);
      Statistics.report(DepartureData.class, "missing_times_using_display_time");
    } else {
      TimeTabledDateTime = TIMESTAMP.get().parse(json.getString("TimeTabledDateTime")).toInstant();
      ExpectedDateTime = TIMESTAMP.get().parse(json.getString("ExpectedDateTime")).toInstant();
    }
    ImmutableList.Builder<DeviationData> deviationsBuilder = ImmutableList.builder();
    for (JSONObject JSONDeviation : JSONUtils.getJSONArrayAsList(json, "Deviations")) {
      deviationsBuilder.add(new DeviationData(JSONDeviation));
    }
    deviations = deviationsBuilder.build();
    Statistics.report(getClass(), "CreatedDeviationData", deviations.size());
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
  
  public int getMetroLineDesignation() {
	Preconditions.checkArgument(getTrafficType() == TrafficType.METRO, 
	    "Must be metro!");
	if (getGroupOfLine().toLowerCase().equals("tunnelbanans gröna linje")) {
	  return 1;
	}
	if (getGroupOfLine().toLowerCase().equals("tunnelbanans röda linje")) {
	  return 2;
	}
	if (getGroupOfLine().toLowerCase().equals("tunnelbanans blå linje")) {
	  return 3;
	}
	throw new IllegalStateException("Metro with invalid group of line " + getGroupOfLine()); 
  }
  
  public int getGroupOfLineId() {
    if (GroupOfLine != null && !GroupOfLine.equals("")) {
      return GroupOfLine.hashCode();
    }
    if (LineNumber != null && !LineNumber.equals("")) {
      return LineNumber.hashCode();
    }
    throw new IllegalStateException("Unable to determine GroupOfLineId of " + this);
  }

  public Instant getTimeTabledDateTime() {
    return TimeTabledDateTime;
  }

  public Instant getExpectedDateTime() {
    return ExpectedDateTime;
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
  public Instant getCreateTime() {
    return createTime;
  }
  public boolean isRealtime() {
    return !TimeTabledDateTime.equals(ExpectedDateTime);
  }
  public ImmutableList<DeviationData> getDeviations() {
    return deviations;
  }
}
