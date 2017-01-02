package se.locutus.departuredata;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;

import org.eclipse.jdt.annotation.Nullable;
import org.json.JSONException;
import org.json.JSONObject;

import se.locutus.db.TrafficTypes.TrafficType;
import se.locutus.util.JSONUtils;
import se.poochoo.function.Functions;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSetMultimap;

public class StopDepartureData {
  public static final SimpleDateFormat TIMESTAMP = 
      new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
  
  static {
    TIMESTAMP.setTimeZone(TimeZone.getTimeZone("CET"));
  }

  private final int sid;
  private final Instant createTime;

  // From JSON data.
  private final int StatusCode;
  @Nullable
  private final String Message;
  private final long ExecutionTime; // Milliseconds.
  // Part of ResponseData object.
  private final Instant LatestUpdate;
  private final int DataAge;

  // DepartureData.
  private final ImmutableList<MetroDepartureData> metroData;
  // By DepartureGroupId
  private final ImmutableSetMultimap<Integer, MetroDepartureData> metroByGroupId;
  private final ImmutableList<DepartureData> departureData;
  private final ImmutableSetMultimap<Integer, ? extends MetroDepartureData>
      departuresByHash;

  public StopDepartureData(Clock clock, int sid, String jsonData,
      // Hack 
      @Nullable MetroDepartureRecycleHack metroDepartureRecycleHack,
      @Nullable StopDepartureData previousData) {
    try {
      JSONObject json = new JSONObject(jsonData);
      this.sid = sid;
      this.createTime = clock.instant();
      StatusCode = json.getInt("StatusCode");
      Message = json.optString("Message");
      Preconditions.checkState(StatusCode == 0,
          "%s StatusCode %s SiteId %s, output: %s", Message, StatusCode, sid, jsonData);
      ExecutionTime = json.getInt("ExecutionTime");

      JSONObject responseData = json.getJSONObject("ResponseData");
      LatestUpdate = TIMESTAMP.parse(responseData.getString("LatestUpdate")).toInstant();
      DataAge = JSONUtils.getFieldAsInt(responseData, "DataAge");
      metroData = extractMetro(responseData, metroDepartureRecycleHack, previousData);
      departureData = extractDepartureData(responseData);
      metroByGroupId = toGroupedMetroMap(metroData);
      departuresByHash = buildDepartureHashMap();
    } catch (JSONException | ParseException  e) {
      throw new IllegalStateException(e);
    }
  }

  public static String buildUri(int sid) {
    return "http://api.sl.se/api2/realtimedepartures.json?key=020c654d26244199848ac92df4539ac7&timewindow=60&siteid=" + sid;
  }

  private ImmutableSetMultimap<Integer,  MetroDepartureData> buildDepartureHashMap() {
    ImmutableSetMultimap.Builder<Integer, MetroDepartureData> builder =
        ImmutableSetMultimap.builder();
    for (MetroDepartureData data : metroData) {
      builder.put(Functions.DEPARTURE_DATA_HASH.apply(data), data);
    }
    for (DepartureData data : departureData) {
      builder.put(Functions.DEPARTURE_DATA_HASH.apply(data), data);
    }
    return builder.build();
  }

  private ImmutableList<MetroDepartureData> extractMetro(
      JSONObject json,
      // For MetroRecycling hack.
      @Nullable MetroDepartureRecycleHack metroDepartureRecycleHack,
      @Nullable StopDepartureData previousData) throws JSONException {
    ImmutableList<JSONObject> metros = JSONUtils.getJSONArrayAsList(json, "Metros");
    ImmutableList.Builder<MetroDepartureData> builder = ImmutableList.builder();
    for (JSONObject metroJson : metros) {
      MetroDepartureData metroData = new MetroDepartureData(createTime, metroJson);
      Preconditions.checkState(metroData.getSiteId() == sid,
          "Unexpected SiteId for metrodata, was %s expected %s",
          metroData.getSiteId(), sid);
      builder.add(metroData);
    }
    if (metroDepartureRecycleHack != null && previousData != null) {
      // Attempt to recycle MetroDepartures from previous data.
      metroDepartureRecycleHack.recycleMetroDepartures(
          builder,
          builder.build(),
          previousData.getMetroData());
    }
    return builder.build();
  }

  private ImmutableSetMultimap<Integer, MetroDepartureData> toGroupedMetroMap(
      ImmutableList<MetroDepartureData> dataList) {
    ImmutableSetMultimap.Builder<Integer, MetroDepartureData> builder = ImmutableSetMultimap.builder();
    // Find the min metro GroupOfLine from this stop.
    int minGroupOfLineId = Integer.MAX_VALUE;
    for (MetroDepartureData data : dataList) {
      minGroupOfLineId = Math.min(
          minGroupOfLineId, data.getGroupOfLineId());
    }
    for (MetroDepartureData data : dataList) {
      Preconditions.checkState(data.getJourneyDirection() != Integer.MIN_VALUE,
          "JourneyDirection not present on MetroDepartureData %s",
          data);
      Preconditions.checkState(data.getGroupOfLineId() != Integer.MIN_VALUE,
          "GroupOfLineId not present on MetroDepartureData %s",
          data);
      int zeroIndexGroupOfLine = data.getGroupOfLineId() - minGroupOfLineId;
      int zeroIndexJounreyDirection = data.getJourneyDirection() - 1;
      // Each GroupOfLine has two buckets; one for each direction.
      int key = zeroIndexGroupOfLine * 2 + zeroIndexJounreyDirection;
      builder.put(key, data);
    }
    return builder.build();
  }

  private ImmutableList<DepartureData> extractDepartureData(JSONObject json)
      throws JSONException, ParseException {
    ImmutableList<JSONObject> buses = JSONUtils.getJSONArrayAsList(json, "Buses");
    ImmutableList<JSONObject> trains = JSONUtils.getJSONArrayAsList(json, "Trains");
    ImmutableList<JSONObject> trams = JSONUtils.getJSONArrayAsList(json, "Trams");
    ImmutableList.Builder<DepartureData> builder = ImmutableList.builder();
    extractAndAssertType(TrafficType.BUS, buses, builder);
    extractAndAssertType(TrafficType.TRAIN, trains, builder);
    extractAndAssertType(TrafficType.TRAM, trams, builder);
    return builder.build();
  }

  private void extractAndAssertType(
      TrafficType trafficType,
      Iterable<JSONObject> jsons,
      ImmutableList.Builder<DepartureData> builder) throws JSONException, ParseException {
    for (JSONObject json : jsons) {
      try {
        DepartureData data = new DepartureData(createTime, json);
        Preconditions.checkState(data.getSiteId() == sid,
            "Unexpected SiteId for data, was %s expected %s",
            data.getSiteId(), sid);
        Preconditions.checkState(data.getTrafficType() == trafficType,
            "Unexpected TrafficType, was %s expected %s",
            data.getTrafficType(), trafficType);
        builder.add(data);
      } catch (Exception e) {
        if (!ApiHacks.isExpectedException(e)) {
          throw e;
        }
      }
    }
  }

  public int getSid() {
    return sid;
  }

  public Instant getCreateTime() {
    return createTime;
  }

  public int getStatusCode() {
    return StatusCode;
  }

  public String getMessage() {
    return Message;
  }

  public long getExecutionTime() {
    return ExecutionTime;
  }

  public Instant getLatestUpdate() {
    return LatestUpdate;
  }

  public int getDataAge() {
    return DataAge;
  }

  public ImmutableList<MetroDepartureData> getMetroData() {
    return metroData;
  }

  public ImmutableList<DepartureData> getDepartureData() {
    return departureData;
  }

  public ImmutableList<MetroDepartureData> getAllData() {
    return ImmutableList.<MetroDepartureData>builder()
        .addAll(metroData)
        .addAll(departureData)
        .build();
  }

  public ImmutableSetMultimap<Integer, MetroDepartureData> getMetroByGroupId() {
    return metroByGroupId;
  }

  public ImmutableSetMultimap<Integer, ? extends MetroDepartureData> getDeparturesByHash() {
    return departuresByHash;
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder(getClass().getName());
    sb.append("\nSid: ");
    sb.append(sid);
    sb.append("\nCreateTime: ");
    sb.append(LocalDateTime.ofInstant(createTime, ZoneId.systemDefault()));
    sb.append("\nStatusCode: ");
    sb.append(StatusCode);
    sb.append("\nLastUpdate: ");
    sb.append(LocalDateTime.ofInstant(LatestUpdate, ZoneId.systemDefault()));
    sb.append("\nMetroData: ");
    sb.append(metroData.size());
    sb.append("\nDepartureData: ");
    sb.append(departureData.size());
    return sb.toString();
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof StopDepartureData
        && ((StopDepartureData) other).sid == sid;
  }

  @Override
  public int hashCode() {
    return sid;
  }
}
