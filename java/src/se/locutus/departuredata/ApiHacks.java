package se.locutus.departuredata;

import java.util.regex.Pattern;

import org.json.JSONException;

import se.poochoo.Statistics;

import com.google.common.base.Throwables;
import com.google.common.collect.ImmutableMap;

/**
 * Things we do not expect but that happens anyway.
 */
public class ApiHacks {

  private static final ImmutableMap<Class<? extends Throwable>, Pattern>
      expectedExcpetions = ImmutableMap.<Class<? extends Throwable>, Pattern>of(
          JSONException.class, Pattern.compile(".*JSONObject\\[\"(ExpectedDateTime)\"\\] not a string.*"),
          IllegalStateException.class, Pattern.compile(".*Malformed DisplayTime '-'.*"));

  /**
   * Called to figure out if exception should be thrown or the departureData should be dropped.
   * @return true if exception should propagate, false if we should drop the data.
   */
  public static boolean isExpectedException(Exception e) {
    Throwable root = Throwables.getRootCause(e);
    Pattern pattern = expectedExcpetions.get(root.getClass());
    if (pattern != null && pattern.matcher(root.getMessage()).find()) {
      Statistics.report(ApiHacks.class, "ApiHackAcceptedException");
      return true;
    }
    return false;
  }

  /**
   * Check if this departure is blacklisted from being stored with the stop.
   */
  public static boolean isBlackListedDeparture(String departure) {
    if (departure.contains("*")) {
      return true;
    }
    if (departure.contains("Kort ")) {
      return true;
    }
    return false;
  }
}
