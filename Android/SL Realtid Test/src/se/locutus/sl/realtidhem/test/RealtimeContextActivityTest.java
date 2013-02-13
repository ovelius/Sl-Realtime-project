package se.locutus.sl.realtidhem.test;

import com.jayway.android.robotium.solo.Solo;

import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.popups.RealtimeContextActivity;
import se.locutus.sl.realtidhem.service.UpdateService;
import se.locutus.sl.realtidhem.test.util.UpdateServiceTester;
import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.ActivityInstrumentationTestCase2;

public class RealtimeContextActivityTest extends ActivityInstrumentationTestCase2<RealtimeContextActivity> {

  private static final int DUMMY_ID = 99;
  private UpdateServiceTester mockService = new UpdateServiceTester();
  private WidgetConfiguration config;
  private Solo solo;

  @SuppressWarnings("deprecation")
  public RealtimeContextActivityTest() {
    super("se.locutus.sl.realtidhem", RealtimeContextActivity.class);
  }

  @Override
  public void setUp() throws Exception {
    Instrumentation instrumentation = getInstrumentation();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext());
    Editor editor = settings.edit();
    editor.clear();
    editor.putString("locale", "en");
    editor.commit();

    UpdateService.setInstance(mockService);
    assertNotNull(UpdateService.getInstance());
  }

  private String getStringSetting(String key) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getActivity());
    return settings.getString(key, null);
  }
  private int getIntSetting(String key) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getActivity());
    return settings.getInt(key, -1);
  }

  private void createSolo() {
    Activity a = getActivity();
    solo = new Solo(getInstrumentation(), a);
    SharedPreferences settings = 
        PreferenceManager.getDefaultSharedPreferences(
            getInstrumentation().getTargetContext());
    config = new WidgetConfiguration(settings, DUMMY_ID, getActivity());
    mockService.putConfiguration(DUMMY_ID, config);
  }

  private Intent buildBasicIntent() {
    Intent intent = new Intent();
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_ID);
    intent.putExtra("locationIndex", 0);
    intent.putExtra("locationName", "TestStop");
    intent.putExtra("title", "TestTitle2");
    return intent;
  }

  public void testError() throws InterruptedException {
    Intent intent = buildBasicIntent();
    intent.removeExtra("locationIndex"); // Required, missing.
    setActivityIntent(intent);
    createSolo();
    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
  }

  public void testBasic() throws InterruptedException {
    setActivityIntent(buildBasicIntent());
    createSolo();

    assertTrue(solo.searchText("TestTitle2"));

    assertTrue(solo.searchText("Show stop"));
    assertTrue(solo.searchText("Widget settings"));
    assertTrue(solo.searchText("Donate"));
    assertTrue(solo.searchText("Report a problem"));

    solo.goBack();
    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
  }

  public void testSelectTempStopBasic() throws InterruptedException {
    Intent intent = buildBasicIntent();
    intent.putExtra("lat", 59.3299);
    intent.putExtra("lng", 18.0573);

    setActivityIntent(intent);
    createSolo();

    assertTrue(solo.searchText("TestTitle2"));

    assertTrue(solo.searchText("Show stop"));
    assertTrue(solo.searchText("Widget settings"));
    assertTrue(solo.searchText("Donate"));
    assertTrue(solo.searchText("Temporary"));
    assertTrue(solo.searchText("Report a problem"));

    solo.clickOnText("Temporary");
    CloseConfigTest.selectMetro(solo);

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
    Thread.sleep(2000);

    // FIXME: Maybe do this per widget instead.
    assertEquals("Rådhuset", getStringSetting("tempName"));
    assertEquals("9309", getStringSetting("tempSid"));
    assertEquals(1, getIntSetting("tempSubIndex"));
  }

}
