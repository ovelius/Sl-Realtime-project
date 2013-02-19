package se.locutus.sl.realtidhem.test;

import se.locutus.sl.realtidhem.config.ConfigurationManager;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.preference.PreferenceManager;
import android.test.AndroidTestCase;

public class ConfigurationManagerTest extends AndroidTestCase {

  @Override
  protected void setUp() throws Exception {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    Editor editor = settings.edit();
    editor.clear();
    editor.commit();
  }

  private String getKeyPrefix(int index, int id) {
    return ConfigurationManager.getKeyPrefix(index, id);
  }

  private void assertSettingValue(String key, Object value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    Object object = settings.getAll().get(key);
    assertEquals(value, object);
  }
  private void putStringSetting(String key, String value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    Editor editor = settings.edit();
    editor.putString(key, value);
    editor.commit();
  }

  private void putIntSetting(String key, int value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    Editor editor = settings.edit();
    editor.putInt(key, value);
    editor.commit();
  }

  private void putBooleanSetting(String key, boolean value) {
    SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(getContext());
    Editor editor = settings.edit();
    editor.putBoolean(key, value);
    editor.commit();
  }

  private void addDummyConfiguration(int dummyId) {
    addDummyConfiguration(dummyId, 2);
  }
  private void addDummyConfiguration(int dummyId, int stops) {
    putIntSetting("stopCount" + dummyId, stops);
    for (int i = 0; i < stops; ++i) {
      putStringSetting("sid" + getKeyPrefix(i, dummyId), "100" + i);
      putStringSetting("stationName" + getKeyPrefix(i, dummyId), "Station" + i);
      assertSettingValue("sid" + getKeyPrefix(i, dummyId), "100" + i);
    }
  }

  public void testDeletion() {
    int dummyId = 99;

    addDummyConfiguration(dummyId);
    ConfigurationManager.deleteWidget(dummyId, getContext());

    assertSettingValue("sid" + getKeyPrefix(0, dummyId), null);
    assertSettingValue("sid" + getKeyPrefix(1, dummyId), null);
  }

  public void testStopDeletion() {
    int dummyId = 99;

    addDummyConfiguration(dummyId);
    addDummyConfiguration(dummyId + 1);

    ConfigurationManager.removeLocationConfiguration(getContext(), 0, dummyId, true);

    // Replaced by higher index.
    assertSettingValue("sid" + getKeyPrefix(0, dummyId), "1001");
    assertSettingValue("sid" + getKeyPrefix(1, dummyId), null);

    // Actually removed.
    ConfigurationManager.removeLocationConfiguration(getContext(), 1, dummyId + 1, true);
    assertSettingValue("sid" + getKeyPrefix(0, dummyId + 1), "1000");
    assertSettingValue("sid" + getKeyPrefix(1, dummyId + 1), null);
  }

  public void testInternalMove() {
    int dummyId = 99;

    addDummyConfiguration(dummyId, 4);
    assertSettingValue("stopCount" + dummyId, 4);
    assertSettingValue("sid" + getKeyPrefix(0, dummyId), "1000");
    assertSettingValue("sid" + getKeyPrefix(3, dummyId), "1003");
    ConfigurationManager.moveConfiguration(dummyId, getContext(), 0, 3);
    assertSettingValue("sid" + getKeyPrefix(0, dummyId), "1003");
    assertSettingValue("sid" + getKeyPrefix(3, dummyId), "1000");
    assertSettingValue("stationName" + getKeyPrefix(0, dummyId), "Station3");
    assertSettingValue("stationName" + getKeyPrefix(3, dummyId), "Station0");
    assertSettingValue("stopCount" + dummyId, 4);
    ConfigurationManager.moveConfiguration(dummyId, getContext(), 3, 0);
    assertSettingValue("sid" + getKeyPrefix(0, dummyId), "1000");
    assertSettingValue("sid" + getKeyPrefix(3, dummyId), "1003");
    assertSettingValue("stationName" + getKeyPrefix(0, dummyId), "Station0");
    assertSettingValue("stationName" + getKeyPrefix(3, dummyId), "Station3");
    assertSettingValue("stopCount" + dummyId, 4);
  }

  public void testExternalMove() {
    int dummyId = 99;
    addDummyConfiguration(dummyId, 4);
    addDummyConfiguration(dummyId + 1, 4);

    assertSettingValue("sid" + getKeyPrefix(0, dummyId), "1000");
    assertSettingValue("sid" + getKeyPrefix(0, dummyId + 1), "1000");
    ConfigurationManager.moveConfiguration(getContext(), 0, dummyId, dummyId + 1);
    assertSettingValue("sid" + getKeyPrefix(0, dummyId + 1), "1000");
    assertSettingValue("sid" + getKeyPrefix(4, dummyId + 1), "1000");

    assertSettingValue("stopCount" + (dummyId + 1), 5);
    assertSettingValue("stopCount" + (dummyId), 3);
  }
}
