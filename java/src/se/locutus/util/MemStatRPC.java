package se.locutus.util;

import java.io.IOException;
import java.util.Map;
import java.util.Scanner;

import javax.servlet.http.HttpServletRequest;

import com.google.inject.Singleton;

@Singleton
public class MemStatRPC {
  public void getStatistics(Map<String, String> map,
      HttpServletRequest request, boolean write) {
    String os = System.getProperty("os.name"); 
    map.put("OS", os);
    if(os.startsWith("Windows")) {
      map.put("Message", "No memory statistics on windows");
      return;
    }
    String[] free = {"free","-m"};
    if(!write) {
      Process p;
      try {
        p = Runtime.getRuntime().exec(free);
        Scanner s = new Scanner(p.getInputStream());
        while(s.hasNext()) {
          if("Mem:".equals(s.next())) {  
            map.put("Total RAM", s.next());
            map.put("Used RAM", s.next());
            map.put("Free RAM", s.next());
          } else
          if("Swap:".equals(s.next())) {  
            map.put("Total SWAP", s.next());
            map.put("Used SWAP", s.next());
            map.put("Free SWAP", s.next());
          }
        }
        s.close();
      } catch (IOException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
    }
  }

}
