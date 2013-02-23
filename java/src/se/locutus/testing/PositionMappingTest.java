package se.locutus.testing;

import static org.junit.Assert.*;

import org.junit.Test;

import se.locutus.db.PositionMapping;
import se.locutus.db.SQLWrapper;

public class PositionMappingTest {

  @Test
  public void test() {
    SQLWrapper.testModeOn();
    PositionMapping m = new PositionMapping(1002);
    assertTrue(m.isInitialized());
  }

}
