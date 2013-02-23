package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.test.util.UpdateServiceTester;
import android.test.AndroidTestCase;

public class UpdateServiceTest extends AndroidTestCase {

  private UpdateServiceTester updateService;

  @Override
  protected void setUp() throws Exception {
    updateService = new UpdateServiceTester();
  }

  public void testShouldUpdate() throws Exception {
    //updateService.
  }

}
