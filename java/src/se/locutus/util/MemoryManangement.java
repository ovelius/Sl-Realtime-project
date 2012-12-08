package se.locutus.util;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryNotificationInfo;
import java.util.ArrayList;

import javax.management.Notification;
import javax.management.NotificationEmitter;

import se.locutus.db.PositionCache;

public class MemoryManangement implements javax.management.NotificationListener {

	private static MemoryManangement instance;
	
	public static void register() {
		if( instance == null) {
		 instance = new MemoryManangement();
		
		 MemoryMXBean mbean = ManagementFactory.getMemoryMXBean();
		 NotificationEmitter emitter = (NotificationEmitter) mbean;
		 emitter.addNotificationListener(instance, null, null);
		}
	}
	@Override
	public void handleNotification(Notification arg0, Object arg1) {
		if (arg0.getType().equals(MemoryNotificationInfo.MEMORY_THRESHOLD_EXCEEDED)) {
			PositionCache.lowMemory();
		}
		System.err.println(arg0.toString()+" arg:"+arg1.toString());
	}
	
	public static void main(String[] s) {
		register();
		ArrayList<Long> l = new ArrayList<Long>();
	//	while(true) {
		//	l.add(new Long(53535));
	//	}
		
	}
}
