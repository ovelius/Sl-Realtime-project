package se.locutus.sl.realtidhem;


import android.content.Context;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;


public class SLLocationListener implements LocationListener {

		
	  private long lastLocationUpdate;
	  private double lat = 0.0;
	  private double lng = 0.0;
	  private float accuracy;
	   
	  public static final int MIN_LOCATION_TIME = 3600*12;
	  public static final float STALEMIN =1.5f;
	  public static final int STALETIME = (int)(STALEMIN*60*1000); //3600000/4;
	  public static final int SHOWTIME = (10*60*1000); //3600000/4;
	  public static final int MIN_DISTANCE = 2000;
	  
	  private boolean registered;
	  
	  public boolean isStale() {
		  return System.currentTimeMillis()-lastLocationUpdate > STALETIME;
	  }
	
	 @Override
	   public void onLocationChanged(Location loc)
	   { 	     
		 if (loc != null)
	      {
		   lat = loc.getLatitude();
		   lng = loc.getLongitude();
		   accuracy = loc.getAccuracy();
		   
		   this.lastLocationUpdate = loc.getTime();
		//   Log.w("Sl widget", "location updated to"+lat+":"+lng+" time:"+new java.util.Date(loc.getTime()));
		  
	      } //else
	 	  //Toast.makeText(c,"SL widget: "+ "No location available", Toast.LENGTH_LONG).show();
	   }

	  
	 public float getAccuracy() {
		return accuracy;
	}

	public boolean newLocationAvailable(long time) {
		 return time < lastLocationUpdate;
	 }
	 
	   @Override
	   public void onProviderDisabled(String arg0)
	   {
	     //  Toast.makeText(c,"SL widget: "+ "Provider disabled", Toast.LENGTH_LONG).show();   
	   }

	   @Override
	   public void onProviderEnabled(String arg0)
	   {
	     //  Toast.makeText(c,"SL widget: "+ "Provider enabled", Toast.LENGTH_LONG).show();   
	   }

	   @Override
	   public void onStatusChanged(String arg0, int arg1, Bundle arg2)
	   {
		   
	   }
 
 
	private Context c;
	private LocationManager locationManager; 
	   
	public void manualRefresh() {
		 //LocationManager locationManager = (LocationManager)c.getSystemService(Context.LOCATION_SERVICE);

		if( locationManager != null) {
		 Criteria criteria = getCriteria();
		            
		 String provider = locationManager.getBestProvider(criteria, true);
		 if( provider != null) {
			 Location location = locationManager.getLastKnownLocation(provider);
			 onLocationChanged(location);
		 }
		}
	}
	
	
	private  static Criteria getCriteria() {
		 Criteria criteria = new Criteria();
		 criteria.setAccuracy(Criteria.ACCURACY_COARSE);
		 criteria.setAltitudeRequired(false);
		 criteria.setBearingRequired(false);
		 criteria.setSpeedRequired(false);
		 criteria.setCostAllowed(false);
		 criteria.setPowerRequirement(Criteria.POWER_LOW);
		 return criteria;
	}
	
	public boolean isLocationEnabled() {
		if(  c != null) {
		    Criteria criteria = getCriteria();       
		    LocationManager locationManager = (LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
		    String provider = locationManager.getBestProvider(criteria, true);
		    return provider != null;
		} else {
			return false;
		}
	}
	
	public static boolean isLocationEnabled(Context c) {
	    Criteria criteria = getCriteria();       
	    LocationManager locationManager = (LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
	    String provider = locationManager.getBestProvider(criteria, true);
	    return provider != null;		
	}
	
	
    public void start(Context c) {
    	this.c = c;
        locationManager = (LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
        Criteria criteria = getCriteria();
       
        String provider = locationManager.getBestProvider(criteria, true);
        
        if( provider != null) {
	        Location location = locationManager.getLastKnownLocation(provider);
	        onLocationChanged(location);
	        locationManager.requestLocationUpdates(provider, 0, MIN_DISTANCE, this);
	        registered = true;
	     }
        
    }
    
    public void stop() {
    	if( registered) {
	    	LocationManager locationManager = (LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
	    	locationManager.removeUpdates(this);
	    	registered = false;
	    }
    }

	public double getLat() {
		return lat;
	}

	public double getLng() {
		return lng;
	}

	public long getLastLocationUpdate() {
		return this.lastLocationUpdate;
	}
   
	public boolean isRegistered() {
		return this.registered;
	}
   

}





