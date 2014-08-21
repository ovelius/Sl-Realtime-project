package se.locutus.util;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.text.DecimalFormat;
import java.util.Map;

@Deprecated
public class Stat {
  /**
   * Grab a piece of the server log.
   * @param map for storing the log.
   * @param offsetKB how many kB to grab.
   */
  public static void getTailLog(Map<String,String> map, int offsetKB) {
    File f1 = new File("./logs/catalina.out");
    File f2 = new File("catalina.out");
    File f3 = new File("../logs/catalina.out");
    File logfile = null;
    if(f1.exists()) {
      logfile = f1;
    } else if( f2.exists()) {
      logfile = f2;
    } else if( f3.exists()) {
      logfile = f3;
    }

    if(logfile != null && logfile.exists()) {
    RandomAccessFile logger;
    DecimalFormat df = new DecimalFormat("000");
      try {
        logger = new RandomAccessFile(logfile, "r");
        logger.seek( Math.max(0, logfile.length()-(offsetKB*1024)) );
        String line;
        int c = 999;
        while (c > 0 && (line = logger.readLine()) != null) {
          map.put( df.format(c--), line);
        }
      } catch (FileNotFoundException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      } catch (IOException e) {
        // TODO Auto-generated catch block
        e.printStackTrace();
      }
    }
  }

}
