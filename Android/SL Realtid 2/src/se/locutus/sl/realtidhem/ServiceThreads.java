package se.locutus.sl.realtidhem;

import android.appwidget.AppWidgetManager;
import android.widget.RemoteViews;

public class ServiceThreads {
	static  class ScrollThread extends Thread {
		
/*		01-22 01:28:11.703 E/AndroidRuntime(11527): FATAL EXCEPTION: Thread-44133
		01-22 01:28:11.703 E/AndroidRuntime(11527): java.lang.StringIndexOutOfBoundsException: length=61; index=62
		01-22 01:28:11.703 E/AndroidRuntime(11527): at java.lang.String.indexAndLength(String.java:589)
		01-22 01:28:11.703 E/AndroidRuntime(11527): at java.lang.String.substring(String.java:1448)
		01-22 01:28:11.703 E/AndroidRuntime(11527): at se.locutus.sl.realtidhem.ServiceThreads$ScrollThread.run(ServiceThreads.java:37)*/
		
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
		
		public void run() {
			
			
			RemoteViews v = config.getRemoteViews(true);
			int id = config.getID();
			if( config.line2 == null ) {
				config.line2= service.getIdleTextMessage(); 
			}
			if( config.line2 == null ) {
				config.line2 = "We got a bug in the electrical system!";
			}
			
			String s = config.line2+"     "+config.line2;
			String[] set = new String[config.line2.length()+5];
			for(int i = 0; i< set.length; i++) {
				set[i] = s.substring(i);
			}
			
			int scrollSpeed = service.getScrollSpeed();
			int length = config.line2.length()+5;
			int i = 0;
			
			while(i<length &&  running) {
				s = set[i];
				if( i%20 == 0 && !service.isAtHomeScreen()) {
					running = false;
					break;
				}	
				
				service.setLine(R.id.widgettext,v,config,s);			
				manager.updateAppWidget(id, v);
				i++;
				
				try {
					Thread.sleep(scrollSpeed); //sakta = 150, snabbt = 70
				} catch (InterruptedException e) {
				}
			}

			service.setLine(R.id.widgettext,config, config.line2);
			if( config.line1 != null && !config.isStale(System.currentTimeMillis())) {
				service.setLine(R.id.widgetline1,config, config.line1);
			}
			manager.updateAppWidget(id, v);
					
		}
	}
	
	static class SecThread extends Thread {
		
		private final AppWidgetManager manager;
		private boolean running = true;
		private final boolean small;
		private int counter;
		private final UpdateService service;
		private final WidgetConfiguration config;
		
		public void setRunning(boolean r) {
			running = r;
		}
		
		public SecThread(AppWidgetManager manager,WidgetConfiguration config,boolean small, int counter , UpdateService service) {
			this.config = config;
			this.manager = manager;
			this.counter = counter;
			this.small = small;
			this.service = service;
		}
		public void run() {
			RemoteViews v = config.views;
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
					if( small )
						service.setLine(R.id.widgetmin,v,config,counter+"s");
					else
						service.setLine(R.id.widgetmin,v,config,counter+" sek");
					
					manager.updateAppWidget(id, v);
					time = System.currentTimeMillis();
				}
			}		
			if( running && counter > 0) {
				config.setDataAge(UpdateService.STALE_TIMEOUT);
				service.runUpdate();
			} else if(counter == 0) {
				service.setLine(R.id.widgetmin,v,config,"Nu");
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
		
		public void run() {
			long start = config.runUpdate;
			config.line1 = UpdateService.touchMsg[0];
			RemoteViews v = config.views;
			service.setLine(R.id.widgetline1, config, config.line1);			
			manager.updateAppWidget(config.getID(), v);
			service.performJSONUpdate(new ContentLoader(false),config,manager , false, start);
			if( start >= config.runUpdate)
				config.runUpdate = 0;
		}
	}

	
}
