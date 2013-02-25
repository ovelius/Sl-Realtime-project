package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.test.util.ContentLoaderTester;
import se.locutus.sl.realtidhem.test.util.UpdateServiceTester;
import se.locutus.sl.realtidhem.test.util.WidgetConfigurationTester;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidget;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidgetSmall;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.ServiceTestCase;

public class UpdateServiceTest extends ServiceTestCase<UpdateServiceTester> {

  private static final int DUMMY_ID = 99;
  private UpdateServiceTester updateService;

  public UpdateServiceTest() {
    super(UpdateServiceTester.class);
  }

  @Override
  protected void setUp() throws Exception {
    super.setUp();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    WidgetConfigurationTester config = new WidgetConfigurationTester(settings, DUMMY_ID, getContext());
    config.addDepartureStop().addSubWayStop();
    config.saveTo(settings, false);
  }


  private void putStringSetting(String key, String value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    Editor editor = settings.edit();
    editor.putString(key, value);
    editor.commit();
  }

  private void createService() {
    startService(null);
    updateService = this.getService();
  }

  public void testBasic() throws Exception {
    putStringSetting("updateMethod", "0");
    createService();
    assertTrue(updateService.isAutomatic());
    assertEquals(42, UpdateService.getAPIVersion());
  }

  public void testAutomaticUpdate() {
    putStringSetting("updateMethod", "0");
    UpdateServiceTester.addMockedIds(SLRealtidWidget.class, new int[]{DUMMY_ID});
    createService();
    ContentLoaderTester.mockNextResponse("duck");
    updateService.runAutomaticUpdate();
    assertNotNull(updateService.getWidgetConfiguration(DUMMY_ID));
  }
}
