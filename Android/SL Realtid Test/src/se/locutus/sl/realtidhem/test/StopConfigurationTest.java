package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.activity.StopConfiguration;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import android.app.Instrumentation;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.ActivityInstrumentationTestCase2;
import com.jayway.android.robotium.solo.Solo;

public class StopConfigurationTest extends ActivityInstrumentationTestCase2<StopConfiguration> {
  private Solo solo;
  private final int DUMMY_WIDGET_ID = 99;

  @SuppressWarnings("deprecation")
  public StopConfigurationTest() {
    super("se.locutus.sl.realtidhem", StopConfiguration.class);
  }

  @Override
  protected void setUp() throws Exception {
    super.setUp();
    Instrumentation instrumentation = getInstrumentation();
    Editor editor = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext()).edit();
    editor.clear();
    editor.putString("locale", "en");
    editor.commit();
  }

  @Override
  protected void tearDown() throws Exception {

  }

  private void setUpDefault() {
    solo = new Solo(getInstrumentation(), getActivity());
  }

  private static String getStringResource(Context context, int id) {
    return context.getResources().getString(id);
  }
/*  private String getStringResource(int id) {
    return getStringResource(getActivity(), id);
  }*/

  private void putBooleanSetting(String key, boolean value) {
    Instrumentation instrumentation = getInstrumentation();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext());
    Editor editor = settings.edit();
    editor.putBoolean(key, value);
    editor.commit();
  }

  private String getStringSetting(String key) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getActivity());
    return settings.getString(key, null);
  }

  private int getIntSetting(String key) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getActivity());
    return settings.getInt(key, -1);
  }

  public void testWelcome() {
    setUpDefault();
    assertTrue(solo.searchText("The basics"));
  }

  public void testNoActivity() {
    putBooleanSetting("showIntro", false);
    setUpDefault();
    assertTrue(solo.searchText("No activity"));
    assertTrue(solo.searchText("Visit"));
    solo.clickOnButton("OK");
    assertTrue(solo.getCurrentActivity().isFinishing());
  }

  public static void configureSubway(Solo solo) {
    solo.clickOnText("Choose one");
    assertTrue(solo.searchText("Metro"));
    solo.clickOnText("Metro");

    solo.clickOnText("Choose a stop");
    solo.enterText(0, "T-Centra");
    assertTrue(solo.searchText("T-Centralen"));
    solo.clickOnText("T-Centralen");

    assertTrue(solo.searchText("Choose departures"));
    solo.clickOnText("Choose departures");

    solo.waitForText("Confirm your transport");
    solo.clickInList(3); // Click on second departure.

    solo.clickOnText("OK");
  }
  public void testBasicAddSubway() throws InterruptedException {
    Intent i = new Intent();
    i.putExtra("widgetSize", WidgetConfiguration.WIDGET_SIZE_NORMAL);
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    setActivityIntent(i);

    putBooleanSetting("showIntro", false);
    setUpDefault();

    configureSubway(solo); 

    assertTrue(solo.getCurrentActivity().isFinishing());
    assertTrue(getActivity().isSuccessFul());

    assertEquals(2 ,getIntSetting("sindex" + DUMMY_WIDGET_ID));
    assertEquals("9001", getStringSetting("sid" + DUMMY_WIDGET_ID));
    assertEquals("T-Centralen (Stockholm)", getStringSetting("stationName" + DUMMY_WIDGET_ID));
  }

  public static void addDeparture(Context context, Solo solo) {
    solo.clickOnText("Choose one");
    assertTrue(solo.searchText(getStringResource(context, R.string.type3)));
    solo.clickOnText(getStringResource(context, R.string.type3));

    solo.clickOnText("Choose a stop");
    solo.enterText(0, "Kist");
    assertTrue(solo.searchText("Kista"));
    solo.clickOnText("Kista");

    assertTrue(solo.searchText("Choose departures"));
    solo.clickOnText("Choose departures");

    solo.clickOnText("178 J");
    solo.clickOnText("178 M");
    solo.clickOnText("OK");

    solo.clickOnText("OK");
  }

  public void testBasicDepartures() throws InterruptedException {
    Intent i = new Intent();
    i.putExtra("widgetSize", WidgetConfiguration.WIDGET_SIZE_NORMAL);
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    setActivityIntent(i);

    putBooleanSetting("showIntro", false);
    setUpDefault();

    addDeparture(getActivity(), solo); 

    assertTrue(solo.getCurrentActivity().isFinishing());
    assertTrue(getActivity().isSuccessFul());
    assertEquals("178%20Jakobsbergs%20station,178%20M%C3%B6rby%20station",
                 getStringSetting("dep" + DUMMY_WIDGET_ID));
    assertEquals("9302", getStringSetting("sid" + DUMMY_WIDGET_ID));
    assertEquals("Kista (Stockholm)", getStringSetting("stationName" + DUMMY_WIDGET_ID));
  }
}
