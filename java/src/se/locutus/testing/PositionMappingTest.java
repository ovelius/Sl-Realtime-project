package se.locutus.testing;

import static org.junit.Assert.*;

import org.junit.Test;

import se.locutus.db.PositionMapping;

public class PositionMappingTest {

  @Test
  public void test() {
    PositionMapping m = new PositionMapping(1002);
    assertTrue(m.isInitialized());
  }

}
