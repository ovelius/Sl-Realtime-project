package se.locutus.sl.realtidhem.test.util;

import android.util.SparseArray;

import se.locutus.sl.realtidhem.config.WidgetConfiguration;

public class UpdateServiceTester extends se.locutus.sl.realtidhem.service.UpdateService {

  private SparseArray<WidgetConfiguration> configurations = 
      new SparseArray<WidgetConfiguration>();

  public void putConfiguration(int id, WidgetConfiguration config) {
    configurations.put(id, config);
  }

  @Override
  public WidgetConfiguration getWidgetConfiguration(int id) {
    return configurations.get(id);
  }

}
