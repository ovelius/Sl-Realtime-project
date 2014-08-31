package se.locutus.sl.realtidhem.test;

import java.lang.reflect.Field;

import se.locutus.sl.realtidhem.popups.CloseConfig;
import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.ActivityInstrumentationTestCase2;

import com.robotium.solo.Solo;

public class CloseConfigTest extends ActivityInstrumentationTestCase2<CloseConfig> {
  private static final int DUMMY_ID = 99;
  private com.robotium.solo.Solo solo;

  @SuppressWarnings("deprecation")
  public CloseConfigTest() {
    super("se.locutus.sl.realtidhem", CloseConfig.class);
  }

  @Override
  public void setUp() throws Exception {
    Instrumentation instrumentation = getInstrumentation();
    Editor editor = PreferenceManager.getDefaultSharedPreferences(instrumentation.getTargetContext()).edit();
    editor.clear();
    editor.putString("locale", "en");
    editor.commit();
  }

  @Override
  public void tearDown() throws Exception {
  }

  private void createSolo() {
    solo = new Solo(getInstrumentation(), getActivity());
  }

  public static Intent assertFinishCalledWithResult(int resultCode, Activity activity) {
    try {
      Field f = Activity.class.getDeclaredField("mResultCode");
      f.setAccessible(true);
      int actualResultCode = (Integer)f.get(activity);
      assertEquals(resultCode, actualResultCode);
      f = Activity.class.getDeclaredField("mResultData");
      f.setAccessible(true);
      return (Intent)f.get(activity);
    } catch (NoSuchFieldException e) {
      throw new RuntimeException("Looks like the Android Activity class has changed.", e);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public void testNoStopClose() throws InterruptedException {
    Intent intent = new Intent();
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_ID);
    intent.putExtra("lat", 52.3299); // Nowhere near.
    intent.putExtra("lng", 14.0573);
    intent.putExtra("stopOnly", true);

    setActivityIntent(intent);
    createSolo();

    assertTrue(solo.searchText("No stops near your location"));

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());

    Intent result = assertFinishCalledWithResult(Activity.RESULT_CANCELED, getActivity());
    assertEquals(result, null);
  }

  public void testStopOnlyWithMessage() throws InterruptedException {
    Intent intent = new Intent();
    intent.putExtra("title", "Testing");
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_ID);
    intent.putExtra("lat", 59.3299);
    intent.putExtra("lng", 18.0573);
    intent.putExtra("stopOnly", true);
    intent.putExtra("toastMessage", "Ooga booga");

    setActivityIntent(intent);
    createSolo();

    assertTrue(solo.searchText("Ooga booga"));
    assertTrue(solo.searchText("Testing"));
    solo.clickOnText("Rådhuset");

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());

    Intent result = assertFinishCalledWithResult(Activity.RESULT_OK, getActivity());
    assertEquals(result.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1), DUMMY_ID);
    assertEquals("9309", result.getStringExtra("sid"));
    assertEquals("Rådhuset", result.getStringExtra("stationName"));
  }

  public void testStopOnlyFreeSearch() throws InterruptedException {
    Intent intent = new Intent();
    intent.putExtra("title", "Testing");
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_ID);
    intent.putExtra("lat", 59.3299);
    intent.putExtra("lng", 18.0573);
    intent.putExtra("stopOnly", true);

    setActivityIntent(intent);
    createSolo();

    assertTrue(solo.searchText("Testing"));
    solo.typeText(0, "Kista");
    solo.clickOnText("Kista");

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());

    Intent result = assertFinishCalledWithResult(Activity.RESULT_OK, getActivity());
    assertEquals(result.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1), DUMMY_ID);
    assertEquals("9302", result.getStringExtra("sid"));
    assertEquals("Kista (Stockholm)", result.getStringExtra("stationName"));
  }

  public static void selectMetro(Solo solo) throws InterruptedException {
    solo.clickOnText("Rådhuset");
    Thread.sleep(2000);
    solo.clickInList(2);

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());
  }

  public void testMetroSelect() throws InterruptedException {
    Intent intent = new Intent();
    intent.putExtra("title", "Testing3");
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_ID);
    intent.putExtra("lat", 59.3299);
    intent.putExtra("lng", 18.0573);

    setActivityIntent(intent);
    createSolo();

    assertTrue(solo.searchText("Testing3"));
    selectMetro(solo);

    Intent result = assertFinishCalledWithResult(Activity.RESULT_OK, getActivity());
    assertEquals(result.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1), DUMMY_ID);
    assertEquals("9309", result.getStringExtra("sid"));
    assertEquals("Rådhuset", result.getStringExtra("stationName"));
    assertEquals(1, result.getIntExtra("metroIndex", -1));
  }

  public void testDepartureSelect() throws InterruptedException {
    Intent intent = new Intent();
    intent.putExtra("title", "Testing3");
    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, DUMMY_ID);
    intent.putExtra("lat", 59.3299);
    intent.putExtra("lng", 18.0573);

    setActivityIntent(intent);
    createSolo();

    assertTrue(solo.searchText("Testing3"));
    solo.clickOnText("Rådhuset");

    Thread.sleep(4000);

    solo.clickInList(1, 1);

    Thread.sleep(2000);
    assertTrue(solo.getCurrentActivity().isFinishing());

    Intent result = assertFinishCalledWithResult(Activity.RESULT_OK, getActivity());
    assertEquals(result.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1), DUMMY_ID);
    assertEquals("9309", result.getStringExtra("sid"));
    assertEquals("Rådhuset", result.getStringExtra("stationName"));
    assertNotNull(result.getStringExtra("departure"));
  }

}
