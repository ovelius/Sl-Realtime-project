package se.locutus.sl.realtidhem.config;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import se.locutus.sl.realtidhem.R;

import android.content.SharedPreferences;

public class FileSettings implements SharedPreferences {

  private HashMap<String,String> data = new HashMap<String,String>();
  private String filename;

  public FileSettings(String filename) {
    this.filename = filename;
     File file = new File(filename);
     try {
     if( file.exists()) {
       BufferedReader fr = new BufferedReader(new FileReader(file));
       String line;
       while( (line = fr.readLine()) != null) {
         int i = line.indexOf(':');
         String key =line.substring(0,i);
         String d = line.substring(i+1, line.length());
         data.put(key, d);
       }
       fr.close();
     }
    } catch (IOException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }
  }

  public void setId(int id) {
    String r = ""+id;
    HashMap<String, String> tData = new HashMap<String,String>();
    for( String key : data.keySet()) {
      String nkey = key.replaceAll("<id>", r);
      tData.put(nkey, data.get(key));  
    }
    data.putAll(tData);
  }

  @Override
  public boolean contains(String arg0) {
    return data.containsKey(arg0);
  }

  class Editor implements SharedPreferences.Editor {
    @Override
    public android.content.SharedPreferences.Editor clear() {
      data.clear(); return this;
    }

    @Override
    public boolean commit() {
       File file = new File(filename);
       try {
        file.createNewFile();
      PrintWriter pw = new PrintWriter( file );
        for( String key : data.keySet()) {
          pw.println(key+":"+data.get(key));
        }
        pw.close();
        return true;
       } catch (IOException e) {
          return false;
      }
    }

    @Override
    public android.content.SharedPreferences.Editor putBoolean(String key,
        boolean value) {
      data.put(key, ""+value); return this;
    }

    @Override
    public android.content.SharedPreferences.Editor putFloat(String key,
        float value) {
      data.put(key, ""+value); return this;
    }

    @Override
    public android.content.SharedPreferences.Editor putInt(String key,
        int value) {
      data.put(key, ""+value); return this;
    }

    @Override
    public android.content.SharedPreferences.Editor putLong(String key,
        long value) {
      data.put(key, ""+value); return this;
    }

    @Override
    public android.content.SharedPreferences.Editor putString(String key,
        String value) {
      data.put(key, ""+value); return this;
    }

    @Override
    public android.content.SharedPreferences.Editor remove(String key) {
      data.remove(key); return this;
    }

    @Override
    public void apply() {

    }

    @Override
    public android.content.SharedPreferences.Editor putStringSet(
        String arg0, Set<String> arg1) {
      return null;
    }
  }

  @Override
  public Editor edit() {
    return new Editor();
  }

  @Override
  public Map<String, ?> getAll() {
    return data;
  }

  @Override
  public boolean getBoolean(String arg0, boolean arg1) {
    return Boolean.parseBoolean(data.get(arg0));
  }

  @Override
  public float getFloat(String arg0, float arg1) {
    return this.contains(arg0) ? Float.parseFloat(data.get(arg0)) : arg1;
  }

  @Override
  public int getInt(String arg0, int arg1) {
    return this.contains(arg0) ? Integer.parseInt(data.get(arg0)) : arg1;
  }

  @Override
  public long getLong(String arg0, long arg1) {
    return this.contains(arg0) ? Long.parseLong(data.get(arg0)) : arg1;
  }

  @Override
  public String getString(String arg0, String arg1) {
    return this.contains(arg0) ? data.get(arg0) : arg1;
  }

  @Override
  public void registerOnSharedPreferenceChangeListener(
      OnSharedPreferenceChangeListener arg0) {
  }

  @Override
  public void unregisterOnSharedPreferenceChangeListener(
      OnSharedPreferenceChangeListener arg0) {
  }


  @Override
  public Set<String> getStringSet(String arg0, Set<String> arg1) {
    return null;
  }

}
