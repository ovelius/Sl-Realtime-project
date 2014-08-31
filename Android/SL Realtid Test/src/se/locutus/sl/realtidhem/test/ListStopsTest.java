package se.locutus.sl.realtidhem.test;

import java.io.File;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.activity.ListStops;
import se.locutus.sl.realtidhem.activity.TabSettingsHost;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.test.ActivityInstrumentationTestCase2;

import com.robotium.solo.Solo;

public class ListStopsTest extends ActivityInstrumentationTestCase2<ListStops> {
  private com.robotium.solo.Solo solo;
  private final int DUMMY_WIDGET_ID = 99;
  @SuppressWarnings("deprecation")
  public ListStopsTest() {
    super("se.locutus.sl.realtidhem", ListStops.class);
  }

  @Override
  public void setUp() throws Exception {
    Instrumentation instrumentation = getInstrumentation();
    Editor editor = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext()).edit();
    editor.clear();
    editor.putBoolean("showIntro", false);
    editor.putString("locale", "en");
    editor.commit();

    Intent i = new Intent();
    i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    setActivityIntent(i);
  }

  @Override
  public void tearDown() throws Exception {
    Instrumentation instrumentation = getInstrumentation();
    Editor editor = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext()).edit();
    editor.clear();
    editor.commit();
    TabSettingsHost.setConfig(null);
  }

  private Object getSetting(String key) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getActivity());
    Object result = settings.getAll().get(key);
    if (result == null) {
      return Boolean.FALSE;
    }
    return result;
  }
  private void putStringSetting(String key, String value) {
    Instrumentation instrumentation = getInstrumentation();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext());
    Editor editor = settings.edit();
    editor.putString(key, value);
    editor.commit();
  }

  private void disableVersionDialog() {
    Instrumentation instrumentation = getInstrumentation();
    Context context = instrumentation.getTargetContext();
    PackageInfo pInfo = null;
    try {
      pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(),
                                                         PackageManager.GET_META_DATA);
    } catch (NameNotFoundException e) {
      e.printStackTrace();
    }
    final String version = pInfo.versionName;
    putStringSetting("version", version);
  }

  private String getLocalizedString(int id) {
    return solo.getCurrentActivity().getResources().getString(id);
  }

  private void createSolo() {
    solo = new Solo(getInstrumentation(), getActivity());
  }

  public void testNewVersionDialogNoAdd() throws Exception {
    createSolo();
    assertTrue(solo.searchText(getLocalizedString(R.string.versionTitle)));
    solo.clickOnText("OK");
    solo.goBack();
    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
    Intent result = CloseConfigTest.assertFinishCalledWithResult(Activity.RESULT_CANCELED, getActivity());
    assertEquals(result, null);
    assertEquals(Boolean.FALSE, getSetting("configurationOK" + DUMMY_WIDGET_ID));
  }

  public void testBasicNoConfigAddStop() throws Exception {
    disableVersionDialog();
    createSolo();
    assertTrue(solo.searchText(getLocalizedString(R.string.addStop)));
    solo.clickOnText(getLocalizedString(R.string.addOne));
    StopConfigurationTest.configureSubway(solo);
    Thread.sleep(2000);
    solo.goBack();

    Intent result = CloseConfigTest.assertFinishCalledWithResult(Activity.RESULT_OK, getActivity());
    assertEquals(DUMMY_WIDGET_ID, result.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID));
    assertEquals(Boolean.TRUE, getSetting("configurationOK" + DUMMY_WIDGET_ID));
  }

  public void testReconfigureAddAnotherStop() throws Exception {
    testBasicNoConfigAddStop();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(
        getInstrumentation().getTargetContext());
    WidgetConfiguration config = new WidgetConfiguration(settings, DUMMY_WIDGET_ID,
                                                         getInstrumentation().getTargetContext());
    assertEquals(1, config.locationCount());

    TabSettingsHost.setConfig(config);
    Intent intent = new Intent(getActivity(), ListStops.class);
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    getActivity().startActivity(intent);

    assertTrue(solo.searchText(config.getLocationName(0)));
    solo.clickInList(0);
    solo.goBack();

    solo.clickOnText(getLocalizedString(R.string.addOne));

    assertTrue(solo.searchText(getLocalizedString(R.string.locationTitle)));
    solo.clickOnText("OK");

    StopConfigurationTest.addDeparture(getActivity(), solo);
    Thread.sleep(2000);
    solo.clickInList(2);
    solo.goBack();
    solo.goBack();

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
    assertEquals(Boolean.TRUE, getSetting("configurationOK" + DUMMY_WIDGET_ID));
  }

  public void testStopMoving() throws Exception {
    testReconfigureAddAnotherStop();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(
        getInstrumentation().getTargetContext());
    WidgetConfiguration config = new WidgetConfiguration(settings, DUMMY_WIDGET_ID,
        getInstrumentation().getTargetContext());
    assertEquals(2, config.locationCount());

    TabSettingsHost.setConfig(config);
    Intent intent = new Intent(getActivity(), ListStops.class);
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    getActivity().startActivity(intent);

    solo.clickInList(1);
    assertTrue(solo.searchText(getLocalizedString(R.string.movedown)));
    assertFalse(solo.searchText(getLocalizedString(R.string.moveup)));

    solo.clickOnText(getLocalizedString(R.string.movedown));
    Thread.sleep(2000);
    solo.clickInList(2);
    assertTrue(solo.searchText(getLocalizedString(R.string.moveup)));
    assertFalse(solo.searchText(getLocalizedString(R.string.movedown)));
    solo.clickOnText(getLocalizedString(R.string.moveup));
    Thread.sleep(2000);
    solo.goBack();
    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
    assertEquals(Boolean.TRUE, getSetting("configurationOK" + DUMMY_WIDGET_ID));
  }

  private static final String configFileName = "configTest.wcfg";
  public void testSaveToFile() throws Exception {
    File path = Environment.getExternalStorageDirectory();
    String absFile = path.getAbsolutePath() + "/realtimewidget/" + configFileName;
    if (new File(absFile).exists()) {
      new File(absFile).delete();
    }

    testReconfigureAddAnotherStop();
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(
        getInstrumentation().getTargetContext());
    WidgetConfiguration config = new WidgetConfiguration(settings, DUMMY_WIDGET_ID,
        getInstrumentation().getTargetContext());
    assertEquals(2, config.locationCount());

    TabSettingsHost.setConfig(config);
    Intent intent = new Intent(getActivity(), ListStops.class);
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    getActivity().startActivity(intent);

    solo.clickOnMenuItem(getLocalizedString(R.string.saveConfig));
    solo.enterText(0, "Test");
    Thread.sleep(8000);
    solo.clickOnText("Spara");
    Thread.sleep(2000);
    solo.goBack();
    assertTrue((new File(absFile).exists()));
    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
    assertEquals(Boolean.TRUE, getSetting("configurationOK" + DUMMY_WIDGET_ID));
  }

  public void testLoadFromFile() throws Exception {
    testSaveToFile();
    Intent intent = new Intent(getActivity(), ListStops.class);
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_WIDGET_ID);
    getActivity().startActivity(intent);

    solo.clickOnMenuItem(getLocalizedString(R.string.loadConfig));
    solo.clickOnText(configFileName);
    assertTrue(solo.searchText("Konfigurationen "));

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
    assertEquals(Boolean.TRUE, getSetting("configurationOK" + DUMMY_WIDGET_ID));
  }
}
