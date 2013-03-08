package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.test.util.ContentLoaderTester;
import se.locutus.sl.realtidhem.test.util.UpdateServiceTester;
import se.locutus.sl.realtidhem.test.util.WidgetConfigurationTester;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidget;
import android.content.Intent;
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
    Editor editor = settings.edit();
    editor.clear();
    editor.commit();
    WidgetConfigurationTester config = new WidgetConfigurationTester(settings, DUMMY_ID, getContext());
    config.addDepartureStop().addSubWayStop();
    config.saveTo(settings, false);
    UpdateServiceTester.addMockedIds(SLRealtidWidget.class, new int[]{DUMMY_ID});
  }

  private String getLocalizedString(int id) {
    return updateService.getResources().getString(id);
  }

  private String getLocalizedString(int id, Object ... params) {
    return updateService.getResources().getString(id, params);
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
    assertEquals(45, UpdateService.getAPIVersion());
  }

  public void testLoadGoodData() {
    createService();
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, "Test1");
    assertEquals(config.line2, "Test2");
    assertEquals(config.minLine, "");
    assertEquals("http://anka.locutus.se/F?sid=9999&d=178 Kista,176 Hammarby Sjöstad&t=3&dev=y&a=" +
        UpdateService.getAPIVersion(), ContentLoaderTester.getLastUrl());
  }
  public void testLoadBadData() {
    createService();
    ContentLoaderTester.mockNextResponse("{'bad':'json'}");
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, this.getLocalizedString(R.string.offline));
    assertEquals(config.line2, this.getLocalizedString(R.string.offlineMsg));
    assertEquals(config.minLine, "");
  }

  public void testAutomaticUpdate() {
    putStringSetting("updateMethod", "0");
    createService();
    ContentLoaderTester.mockNextResponse("duck");
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, this.getLocalizedString(R.string.offline));
    assertEquals(config.line2, this.getLocalizedString(R.string.offlineMsg));
    assertEquals(config.minLine, "");
  }

  public void testBlockAutomaticUpdateScreenOff() {
    putStringSetting("updateMethod", "0");
    putStringSetting("unlockUpdateDelay", "4.1");
    createService();
    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_OFF));
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, this.getLocalizedString(R.string.updateVerySoon, 4));
    assertEquals(config.line2, this.getLocalizedString(R.string.clickToUpdate));
    assertEquals(config.minLine, "");
  }

  public void testBlockAutomaticUpdateBatteryLow() {
    putStringSetting("updateMethod", "0");
    createService();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);

    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_BATTERY_LOW));
    updateService.runAutomaticUpdate();
    assertEquals(config.line1, this.getLocalizedString(R.string.batteryLow));
    assertEquals(config.line2, this.getLocalizedString(R.string.clickToUpdate));
    assertEquals(config.minLine, "");

    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_BATTERY_OKAY));
    ContentLoaderTester.mockNextResponse("duck");
    updateService.runAutomaticUpdate();
    assertEquals(config.line1, this.getLocalizedString(R.string.offline));
    assertEquals(config.line2, this.getLocalizedString(R.string.offlineMsg));
    assertEquals(config.minLine, "");
  }

  public void testUpdatePolicyStaleMessageOnAutomaticScreenTurnOn() throws InterruptedException {
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    putStringSetting("updateMethod", "0");
    putStringSetting("unlockUpdateDelay", "4.1");
    createService();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);

    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_OFF));
    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_ON));
    assertEquals(config.line1, this.getLocalizedString(R.string.updateVerySoon, 4));
    assertEquals(config.line2, this.getLocalizedString(R.string.clickToUpdate));
    assertEquals(config.minLine, "");

    Thread.sleep(5000);

    updateService.runAutomaticUpdate();
    assertEquals(config.line1, "Test1");
    assertEquals(config.line2, "Test2");
    assertEquals(config.minLine, "");
    assertEquals("http://anka.locutus.se/F?sid=9999&d=178 Kista,176 Hammarby Sjöstad&t=3&dev=y&a=" +
        UpdateService.getAPIVersion(), ContentLoaderTester.getLastUrl());
  }

  public void testUpdatePolicyStaleMessageOnManualScreenTurnOn() throws InterruptedException {
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    putStringSetting("updateMethod", "1");
    createService();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);

    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_ON));
    assertEquals(config.line1, this.getLocalizedString(R.string.manually));
    assertEquals(config.line2, this.getLocalizedString(R.string.clickToUpdate));
    assertEquals(config.minLine, "");
  }

}
