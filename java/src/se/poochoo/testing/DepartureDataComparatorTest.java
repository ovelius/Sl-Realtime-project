package se.poochoo.testing;

import static org.junit.Assert.assertEquals;

import java.time.Clock;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import se.locutus.departuredata.MetroDepartureData;
import se.locutus.testing.util.TestUtil;
import se.poochoo.comparators.DepartureDataComparator;
import se.poochoo.function.Functions;
import se.poochoo.function.Functions.SecondsSinceLoaded;

import com.google.common.collect.Lists;

public class DepartureDataComparatorTest {

  private final Functions.SecondsUntilDepartureFunction UNTIL_DEPARTURE_FUNCTION =
      new Functions.SecondsUntilDepartureFunction(
          Clock.systemUTC(), new SecondsSinceLoaded(Clock.systemUTC()));
	
  private final DepartureDataComparator comparator = new DepartureDataComparator(UNTIL_DEPARTURE_FUNCTION);

  @Test
  public void testSortBasic() throws Exception {
    List<MetroDepartureData> list = Lists.newArrayList(
        TestUtil.departureDataWithDisplayTime("11:10", UNTIL_DEPARTURE_FUNCTION, Clock.systemUTC()),
        TestUtil.departureDataWithDisplayTime("11:00", UNTIL_DEPARTURE_FUNCTION, Clock.systemUTC()),
        TestUtil.departureDataWithDisplayTime("11:05", UNTIL_DEPARTURE_FUNCTION, Clock.systemUTC()));
    Collections.sort(list, comparator);
    assertEquals("11:00", list.get(0).getDisplayTime());
    assertEquals("11:05", list.get(1).getDisplayTime());
    assertEquals("11:10", list.get(2).getDisplayTime());
  }

  @Test
  public void testSortWithMinutesBasic() throws Exception {
    List<MetroDepartureData> list = Lists.newArrayList(
        TestUtil.departureDataWithDisplayTime("10 min", UNTIL_DEPARTURE_FUNCTION, Clock.systemUTC()),
        TestUtil.departureDataWithDisplayTime("15 min", UNTIL_DEPARTURE_FUNCTION, Clock.systemUTC()),
        TestUtil.departureDataWithDisplayTime("8 min", UNTIL_DEPARTURE_FUNCTION, Clock.systemUTC()));
    Collections.sort(list, comparator);
    assertEquals("8 min", list.get(0).getDisplayTime());
    assertEquals("10 min", list.get(1).getDisplayTime());
    assertEquals("15 min", list.get(2).getDisplayTime());
  }
}
