package se.locutus;

import java.util.HashMap;

import se.locutus.departuredata.Trips;
import se.locutus.util.Debug;
import se.locutus.util.Stat;

public class SyncrhonousTripFetcher {
	private HashMap<String, Object> locks = new HashMap<String,Object>();
	private HashMap<String, Trips> cache = new HashMap<String, Trips>();
	
	

	private String getKey(long from, long to) {
		return from+"_"+to;
	}
	
	public String stats() {
		return "Cached data:"+cache.size()+"\nLocked stops:"+locks.size();
	}
	
	
	public void lowMemory() {
		cache.clear();
	}
	
	public Trips get(long from,long to, double lat, double lng) {
		Trips deps = cache.get( getKey(from,to) );
		if( deps == null) {
			Stat.miss();
			return fetch(from, to, lat,lng);
		} else if( deps.hasExpired() ) {
			Stat.miss();
			return fetch(from, to, lat,lng);
		} else  {
			Stat.hit();
			return deps;
		}
	}
	
	
	private Trips fetch(long from,long to, double lat, double lng) {
	
		String key = getKey(from,to);
		Object o = locks.get(key);
		if( o == null) {
			o = new Object();
			locks.put(key, o);
		
			Trips trips = new Trips(from,to, lat ,lng);
			if(trips.isValid()) {
				if( cache.get(key) != null) {
					trips.addPreserved(cache.get(key));
				}
				cache.put(key, trips);
				synchronized(o) {
					o.notifyAll();
				}
				locks.remove(key);
				return trips;
			} else {
				Debug.print(getClass(), "Failed to load trips.");
				return null;
			}
		} else {
			Stat.thread();
			synchronized(o) {
				try {
					o.wait(5000);
				} catch (InterruptedException e) {
					//return error
					return null;
				}
			}
			return cache.get(key);
		}
		
	}

	
	
	
	
	
}
