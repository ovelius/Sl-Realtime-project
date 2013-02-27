package se.locutus.sl.realtidhem.service;

import se.locutus.sl.realtidhem.R;
import se.locutus.sl.realtidhem.config.WidgetConfiguration;
import se.locutus.sl.realtidhem.util.ContentLoader;
import se.locutus.sl.realtidhem.widgetproviders.RealtimeWidgetGenericProvider;

import android.appwidget.AppWidgetManager;
import android.widget.RemoteViews;

public class ServiceThreads {
  static class ScrollThread extends Thread {
    private AppWidgetManager manager;
    private WidgetConfiguration config;
    private boolean running = true;
    private UpdateService service;

    public void setRunning(boolean r) {
      running = r;
    }

    public ScrollThread(AppWidgetManager manager, WidgetConfiguration config, UpdateService service) {
      this.config = config;
      this.manager = manager;
      this.service = service;
    }

    @Override
    public void run() {
      RemoteViews v = config.getNewRemoteViews();
      int id = config.getID();
      if (config.line2 == null) {
        config.line2 = service.getIdleTextMessage(); 
      }

      String s = config.line2+"     "+config.line2;
      String[] set = new String[config.line2.length()+5];
      for (int i = 0; i< set.length; i++) {
        set[i] = s.substring(i);
      }

      int scrollSpeed = service.getScrollSpeed();
      int length = config.line2.length() + 5;
      int i = 0;

      while (i < length &&  running) {
        s = set[i];

        v.setTextViewText(R.id.widgettext, s);
        manager.updateAppWidget(id, v);
        i++;

        try {
          Thread.sleep(scrollSpeed); //sakta = 150, snabbt = 70
        } catch (InterruptedException e) {
        }
      }

      RealtimeWidgetGenericProvider.setAllWidgetViews(service, v, config, null);
      manager.updateAppWidget(id, v);
    }
  }

  public static class SecThread extends Thread {

    private final AppWidgetManager manager;
    private boolean running = true;
    private int counter;
    private final UpdateService service;
    private final WidgetConfiguration config;

    public void setRunning(boolean r) {
      running = r;
    }

    public SecThread(AppWidgetManager manager,WidgetConfiguration config, int counter , UpdateService service) {
      this.config = config;
      this.manager = manager;
      this.counter = counter;
      this.service = service;
    }
    @Override
    public void run() {
      RemoteViews v = config.getNewRemoteViews();
      int id = config.getID();
      long time = System.currentTimeMillis();

      while(counter > 0 && running && !config.isSecondStale(time)) {
        try {
          Thread.sleep(1000);
        } catch (InterruptedException e) {
          e.printStackTrace();
        }
        if( running ) {
          counter--;
          if(config.isSmallFormat())
            v.setTextViewText(R.id.widgetmin, counter+"s");
          else
            v.setTextViewText(R.id.widgetmin, counter+" sek");

          manager.updateAppWidget(id, v);
          time = System.currentTimeMillis();
        }
      }
      if (running && counter > 0) {
        config.setDataAge(UpdateService.STALE_TIMEOUT + 1);
        service.runManualUpdate();
      } else if(counter == 0) {
        v.setTextViewText(R.id.widgetmin, "Nu");
        manager.updateAppWidget(id, v);
      }
    }
  }

  static class UpdateThread extends Thread {
    private WidgetConfiguration config;
    private AppWidgetManager manager;
    private UpdateService service;

    public UpdateThread(WidgetConfiguration w, AppWidgetManager manager, UpdateService service) {
      this.config = w;
      this.manager = manager;
      this.service = service;
    }

    @Override
    public void run() {
      long start = config.runUpdate;
      if (config.isStale(start)) {
        service.setLine1(config, UpdateService.touchMsg[0]);
        manager.updateAppWidget(config.getID(), config.views);
      }
      if (service.loadData(ContentLoader.newContentLoader(), config,start)) {
        manager.updateAppWidget(config.getID(), config.getRemoteViews());
      }
      if (start >= config.runUpdate)
        config.runUpdate = 0;
    }
  }
}
