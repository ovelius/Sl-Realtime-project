package se.poochoo.testing;

import static org.junit.Assert.assertFalse;

import java.time.Clock;

import org.junit.Test;

import se.locutus.departuredata.MetroDepartureData;
import se.locutus.departuredata.StopDepartureData;
import se.locutus.testing.util.TestUtil;
import se.poochoo.function.ExpiredPredicateWithSelectors;

import com.google.common.base.Predicates;

public class ExpiredPredicateWithSelectorsTest {

  @Test
  public void testBasic() throws Exception {
    Clock clock = Clock.systemDefaultZone();
    ExpiredPredicateWithSelectors predicate =
        ExpiredPredicateWithSelectors.any(
            Predicates.<MetroDepartureData>alwaysFalse());
    StopDepartureData data = TestUtil.freshDepartureData(clock);
    assertFalse(predicate.apply(data));
  }
}
