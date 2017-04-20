package se.locutus.departuredata;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.JSONUtils;
import se.poochoo.Statistics;
import se.poochoo.function.Functions.SecondsUntilDepartureFunction;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;

public class DepartureData extends MetroDepartureData {
  private static final ThreadLocal<SimpleDateFormat> TIMESTAMP = new ThreadLocal<SimpleDateFormat>() {
    @Override protected SimpleDateFormat initialValue() {
      return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss"); 
    }
  };

  private final int StopAreaNumber;
  private final int StopPointNumber;
  @Nullable
  private final String StopPointDesignation;
  private final Instant TimeTabledDateTime;
  private final Instant ExpectedDateTime;
  private final ImmutableList<DeviationData> deviations;

  public DepartureData(Instant createTime, JSONObject json, SecondsUntilDepartureFunction departureFunction, java.time.Clock clock)
      throws JSONException, ParseException {
    super(createTime, json);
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
