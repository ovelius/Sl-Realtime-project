package se.locutus.sl.realtidhem.test.util;

import java.util.HashMap;
import java.util.Map;

import android.content.Intent;

import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.service.UpdatePolicy;
import se.locutus.sl.realtidhem.util.ContentLoader;

public class UpdateServiceTester extends se.locutus.sl.realtidhem.service.UpdateService {

  private static Map<Class<?>, int[]> mockIds = new HashMap<Class<?>, int[]>();
  public void putConfiguration(int id, WidgetConfiguration config) {
    widgetConfigurations.put(id, config);
  }

  @Override
  public WidgetConfiguration getWidgetConfiguration(int id) {
    return widgetConfigurations.get(id);
  }

  @Override
  protected ContentLoader getNewContentLoader() {
    return new ContentLoaderTester();
  }

  public void runAutomaticUpdate() {
    super.runAutomaticUpdate();
  }

  public static void addMockedIds(Class<?> key, int[] ids) {
    mockIds.put(key, ids);
  }
  protected int[] getWidgets(Class<?> widgetType) {
    return mockIds.get(widgetType) == null ? new int[0] : mockIds.get(widgetType);
  }
  public UpdatePolicy getUpdatePolicy() {
    return updatePolicy;
  }
  public boolean loadData(ContentLoader c, WidgetConfiguration config, long start) {
    return super.loadData(c, config, start);
  }
  public void sendUpdatePolicyIntent(Intent intent) {
    updatePolicy.onReceive(this, intent);
  }
}
