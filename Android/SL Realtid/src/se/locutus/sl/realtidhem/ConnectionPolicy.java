package se.locutus.sl.realtidhem;

import java.util.List;
import android.app.ActivityManager;
import android.app.ActivityManager.RunningTaskInfo;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;



public class ConnectionPolicy {
	
	private static ActivityManager am;
	
	public static void init(Context context) {
		am = (ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);	
	}
	
	public static long restartTime = 0;
	
	public static void restartLauncher(UpdateService ctx, String launcher) {
		if( restartTime < System.currentTimeMillis()) {
			Intent i = new Intent(ctx,TabSettingsHost.class); // Configuration.class
			i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
			i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK );
			ctx.startActivity(i);
		
			try {
				Thread.sleep(3000);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			am.restartPackage(launcher);
			restartTime = System.currentTimeMillis()+5000;
			//Toast.makeText(c,"Restarting non-responsive launcher", Toast.LENGTH_LONG).show();
			
			
			try {
				Thread.sleep(2000);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			
			ctx.resetText(AppWidgetManager.getInstance(ctx));
			Log.e("Sl widget", "Restarting non-responsive launcher:"+launcher);
		} 
	}
	
	public static boolean isActive(Context context,String launcher) {
    List<RunningTaskInfo> runningTasks = am.getRunningTasks(1);

    if( runningTasks.size() > 0 && runningTasks.get(0).baseActivity.getPackageName().startsWith(launcher)) {
    	return true;
    } else {
    	return false;
    }	
	}

	
	public static String findLauncher(Context context,String thisPkg) {
		ActivityManager am = (ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);

	    List<RunningTaskInfo> runningTasks = am.getRunningTasks(2);
	    for (RunningTaskInfo t : runningTasks) {
	        if (t != null && t.numRunning > 0) {
	            ComponentName cn = t.baseActivity;
	            if (cn == null) continue;

	           // String clz = cn.getClassName();
	            String pkg = cn.getPackageName();

	           Log.w("TTOP PACKAGE", pkg);
	   //         Log.w("TTOP CLASS", clz);
	            if( !pkg.equals(thisPkg))
	            	return pkg;
	            
	        }
	    }
	    return null;
	}
	
	
	public static NetworkInfo determineActiveNetworkInfo(NetworkInfo[] networkinfo ) {
		
		
		if( networkinfo == null) return null;
		NetworkInfo connected = null;
		NetworkInfo connecting = null;
		
		
		for( int i = 0; i< networkinfo.length; i++) {
			if( networkinfo[i].isConnected()) {
				connected = networkinfo[i]; 
			} else  if(networkinfo[i].isConnectedOrConnecting()) {
				connecting = networkinfo[i];
			}
		}
		
		return connected != null ? connected : connecting;
	}
	
	
	public static final int GO_AHEAD = 0;
	public static final int NO_BACKGROUND_DATA = 1;
	public static final int NO_NETWORK_INFO = 2;
	public static final int ACTIVIY_ERROR = 3;
	
	
	
	public static int shouldConnectNow(Context context,String launcher) {
		ConnectivityManager con = (ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
		//WifiManager wifemanager = (WifiManager)context.getSystemService(Context.WIFI_SERVICE);
		
		/* user wants to do stuff in background */
		boolean backgroundDataEnabled = con.getBackgroundDataSetting();
		  
		NetworkInfo activeNetworkInfo = determineActiveNetworkInfo(con.getAllNetworkInfo()); 
		
		/* no active network, dont do it! */
		if( activeNetworkInfo == null) {
			return NO_NETWORK_INFO;
		}
		
		if( (activeNetworkInfo.getType() != ConnectivityManager.TYPE_WIFI && !backgroundDataEnabled)) {
			return NO_BACKGROUND_DATA;
		}

		
		return isActive(context,launcher) ? GO_AHEAD :ACTIVIY_ERROR ;
	}

}
