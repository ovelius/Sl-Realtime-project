package se.locutus.departuredata;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;
import java.util.Scanner;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.collect.Lists;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class DeviationJSONData {

  private List<DeviationJSON> deviations = Lists.newArrayList(); 

  public DeviationJSONData(String data) throws JSONException {
    JSONObject root = new JSONObject(data);
    root = root.getJSONObject("GetAllDeviationsRawDataResponse");
    JSONObject getAllDeviationsRawDataResult = root.getJSONObject("GetAllDeviationsRawDataResult");
    JSONArray list = getAllDeviationsRawDataResult.getJSONArray("aWCFDeviationRaw");
    for (int i = 0; i < list.length(); i++) {
      deviations.add(new DeviationJSON(list.getJSONObject(i)));
    }
    System.err.println(list.length());
  }
  @SuppressWarnings("resource")
  private static String fileContents(String fileName) throws FileNotFoundException {
    File f = new File(fileName);
    assertTrue(f.exists());
    return new Scanner(f, "UTF-8").useDelimiter("\\Z").next();
  }
  /**
   * @param args
   * @throws FileNotFoundException 
   * @throws JsonSyntaxException 
   * @throws JSONException 
   */
  public static void main(String[] args) throws JsonSyntaxException, FileNotFoundException, JSONException {
    DeviationJSONData d = new DeviationJSONData(fileContents("./testdata/deviations.json"));
    System.err.println(d);
  }


}
