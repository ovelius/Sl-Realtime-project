package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UdpProtoSocket;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.test.util.ContentLoaderTester;
import se.locutus.sl.realtidhem.test.util.UpdateServiceTester;
import se.locutus.sl.realtidhem.test.util.WidgetConfigurationTester;
import se.locutus.sl.realtidhem.widgetproviders.RealtimeWidgetGenericProvider;
import se.locutus.sl.realtidhem.widgetproviders.SLRealtidWidget;
import android.content.Intent;
import java.lang.annotation.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.ServiceTestCase;

public class UpdateServiceTest extends ServiceTestCase<UpdateServiceTester> {

  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.METHOD)
  public @interface AlsoRunAsUdpProtoTest { };

  private static final int DUMMY_ID = 99;
  private UpdateServiceTester updateService;
  private Context context;

  public UpdateServiceTest() {
    super(UpdateServiceTester.class);
  }

  @Override
  protected void setUp() throws Exception {
    internalSetUp(getContext());
  }

  protected void internalSetUp(Context context) throws Exception {
    this.context = context;
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(context);
    Editor editor = settings.edit();
    editor.clear();
    editor.putBoolean("debugMode", true);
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

  protected void putStringSetting(String key, String value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(context);
    Editor editor = settings.edit();
    editor.putString(key, value);
    editor.commit();
  }

  protected void putBooleanSetting(String key, Boolean value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(context);
    Editor editor = settings.edit();
    editor.putBoolean(key, value);
    editor.commit();
  }

  protected void clearAllSettings() {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(context);
    Editor editor = settings.edit();
    editor.clear();
    editor.commit();
  }

  private void createService() {
    createService(this);
  }

  private void createService(ServiceTestCase<UpdateServiceTester> testCase) {
    UpdateServiceTest self = (UpdateServiceTest)testCase;
    self.startService(null);
    updateService = self.getService();
  }

  public void testBasic() throws Exception {
    putStringSetting("updateMethod", "0");
    createService();
    assertTrue(updateService.isAutomaticUpdate());
    assertEquals(48, UpdateService.getAPIVersion());
  }

  @AlsoRunAsUdpProtoTest
  public void testWidgetTouch() throws InterruptedException {
    putStringSetting("updateMethod", "1");
    createService();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);

    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    updateService.sendStartServiceIntent(RealtimeWidgetGenericProvider.ACTION_WIDGET_TOUCH,
        DUMMY_ID);
    Thread.sleep(2000);
    assertEquals(config.line1, "Test1");
    assertEquals(config.line2, "Test2");
    assertEquals(config.minLine, "");
  }

  @AlsoRunAsUdpProtoTest
  public void testLoadGoodData() {
    putBooleanSetting("udpMode", false);
    createService();
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, "Test1");
    assertEquals(config.line2, "Test2");
    assertEquals(config.minLine, "");
    String expectedURL = "http://anka.locutus.se/F?sid=9999&d=" +
        android.net.Uri.encode("178 Kista,176 Hammarby Sjöstad") +
        "&t=3&dev=y&a=" +
        UpdateService.getAPIVersion();
    assertEquals(expectedURL, ContentLoaderTester.getLastUrl());
  }

 // @AlsoRunAsUdpProtoTest
  public void testLoadBadData() {
    createService();
    ContentLoaderTester.mockNextResponse("{'bad':'json'}");
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, this.getLocalizedString(R.string.offline));
    assertEquals(config.line2, this.getLocalizedString(R.string.offlineMsg));
    assertEquals(config.minLine, "");
  }

  // @AlsoRunAsUdpProtoTest Why doesn't this work?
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

  @AlsoRunAsUdpProtoTest
  public void testAutomaticUpdateSwitchToManualAndBack() throws InterruptedException {
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    putStringSetting("updateMethod", "0");
    putStringSetting("unlockUpdateDelay", "4.1");
    putStringSetting("automaticUpdateTimeout", "0.1");
    createService();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);

    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_OFF));
    Thread.sleep(7000);
    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_ON));
    assertEquals(config.line1, getLocalizedString(R.string.manually));
    assertEquals(config.line2, getLocalizedString(R.string.clickToUpdate));
    assertEquals(config.minLine, "");

    updateService.sendStartServiceIntent(RealtimeWidgetGenericProvider.ACTION_WIDGET_TOUCH,
        DUMMY_ID);
    Thread.sleep(1000);
    assertEquals(config.line1, "Test1");
    assertEquals(config.line2, "Test2");
    assertEquals(config.minLine, "");
  }

  @AlsoRunAsUdpProtoTest
  public void testBlockAutomaticUpdateScreenOff() {
    putStringSetting("updateMethod", "0");
    putStringSetting("unlockUpdateDelay", "4.1");
    createService();
    updateService.sendUpdatePolicyIntent(new Intent(Intent.ACTION_SCREEN_OFF));
    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, getLocalizedString(R.string.updateVerySoon, 4));
    assertEquals(config.line2, getLocalizedString(R.string.clickToUpdate));
    assertEquals(config.minLine, "");
  }

  //@AlsoRunAsUdpProtoTest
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

  @AlsoRunAsUdpProtoTest
  public void testUpdatePolicyStaleMessageOnAutomaticScreenTurnOn() throws InterruptedException {
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    putStringSetting("updateMethod", "0");
    putStringSetting("unlockUpdateDelay", "4.1");
    putBooleanSetting("udpMode", false);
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
    String expectedURL = "http://anka.locutus.se/F?sid=9999&d=" +
        android.net.Uri.encode("178 Kista,176 Hammarby Sjöstad") +
        "&t=3&dev=y&a=" +
        UpdateService.getAPIVersion();
    assertEquals(expectedURL, ContentLoaderTester.getLastUrl());
  }

  @AlsoRunAsUdpProtoTest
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

  public void testUdpFailover() {
    putBooleanSetting("udpMode", true);
    createService();
    ContentLoaderTester.mockNextResponse("{'line1':'Test1','line2':'Test2','min':'','dataAge':1}");
    UdpProtoSocket.failNextRequestForTest();

    updateService.runAutomaticUpdate();
    WidgetConfiguration config = updateService.getWidgetConfiguration(DUMMY_ID);
    assertEquals(config.line1, "Test1");
    assertEquals(config.line2, "Test2");
    assertEquals(config.minLine, "");
    String expectedURL = "http://anka.locutus.se/F?sid=9999&d=" +
        android.net.Uri.encode("178 Kista,176 Hammarby Sjöstad") +
        "&a=" + UpdateService.getAPIVersion()+ "&t=3";
    assertEquals(expectedURL, ContentLoaderTester.getLastUrl());
  }
}
