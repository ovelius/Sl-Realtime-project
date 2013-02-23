package se.locutus.sl.realtidhem.test.util;

import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.util.ContentLoader;

public class UpdateServiceTester extends se.locutus.sl.realtidhem.service.UpdateService {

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

}
