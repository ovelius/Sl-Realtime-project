package se.locutus.util;

import java.io.IOException;
import java.util.Map;
import java.util.Scanner;

import com.google.common.collect.ImmutableMap;
import com.google.inject.Singleton;

@Singleton
public class MemStatRPC {
  public static Map<String, String> getMemStatistics() {
    ImmutableMap.Builder<String, String> data = ImmutableMap.builder();
    String os = System.getProperty("os.name"); 
    data.put("OS", os);
    if(os.startsWith("Windows")) {
      data.put("Message", "No memory statistics on windows");
    } else {
      String[] free = {"free","-m"};
      Process p;
      try {
        p = Runtime.getRuntime().exec(free);
        Scanner s = new Scanner(p.getInputStream());
        while(s.hasNext()) {
          if("Mem:".equals(s.next())) {  
            data.put("Total RAM", s.next());
            data.put("Used RAM", s.next());
            data.put("Free RAM", s.next());
          } else
          if("Swap:".equals(s.next())) {  
            data.put("Total SWAP", s.next());
            data.put("Used SWAP", s.next());
            data.put("Free SWAP", s.next());
          }
        }
        s.close();
      } catch (IOException e) {
        e.printStackTrace();
      }
    }
    return data.build();
  }

}
