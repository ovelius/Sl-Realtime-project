package se.locutus.sl.realtidhem.util;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;


public class BallGraphics {
  public static final int WIDTH_HEIGHT = 72;
  private static final int DEFAULTBGCOLOR = Color.argb(200, 2, 40, 150);  
  private static final int BGCOLORRED = Color.argb(200, 200, 50, 50);
  private static final int TEXTCOLOR = Color.argb(255, 255, 255, 255);

  private static RectF rect;
  private static Bitmap image;
  private static Canvas canvas;
  private static Paint paint;

  public static void init() {
    paint = new Paint();
    paint.setStyle(Paint.Style.FILL);
    image = Bitmap.createBitmap(WIDTH_HEIGHT, WIDTH_HEIGHT,
        Bitmap.Config.ARGB_8888);
    canvas = new Canvas(image);
    rect = new RectF(0, 0, WIDTH_HEIGHT, WIDTH_HEIGHT);
  }

  public static void initDraw() {
    if (paint == null) {
      init();
    }
    paint.setColor(Color.TRANSPARENT);
    canvas.drawRect(rect, paint);
  }

  public synchronized static Bitmap getErrorGraphics(String msg){
    initDraw();
    paint.setColor(BGCOLORRED);
    paint.setAntiAlias(true);
    canvas.drawArc(rect, -90, 360, true, paint);

    paint.setTextSize(40);
    float w = paint.measureText("!");
    paint.setColor(TEXTCOLOR);
    paint.setAntiAlias(true);
    canvas.drawText("!",WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2, paint);

    if( msg.length() > 12)
      msg = msg.substring(0, 12);

    paint.setTextSize(10);
    w = paint.measureText(msg);
    paint.setAntiAlias(true);
    canvas.drawText(msg,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2+20, paint);
    return image;
  }

  public synchronized static Bitmap getStaleGraphics(String msg, int textColor){
    initDraw();

    paint.setColor(DEFAULTBGCOLOR);

    paint.setAntiAlias(true);
    canvas.drawArc(rect, -90, 360, true, paint);

    paint.setTextSize(40);
    float w = paint.measureText("?");
    paint.setColor(textColor);
    paint.setAntiAlias(true);
    canvas.drawText("?",WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2, paint);

    if (msg != null) {
      if (msg.length() > 12)
        msg = msg.substring(0, 12);
      paint.setTextSize(10);
      w = paint.measureText(msg);
      paint.setAntiAlias(true);
      canvas.drawText(msg,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2+20, paint);
    }
    return image;
  }

  public synchronized static Bitmap drawGraphics(String m, String line1,int minScale, int textColor){
    int min =0;
    if (m.contains("m")) {
      m = m.substring(0,m.indexOf("m"));
      if(m.endsWith(" "))
        m = m.substring(0,m.length()-1);
      min = Integer.parseInt(m);
      m = m+"m";
    }
    Paint p = new Paint();
    image = Bitmap.createBitmap(WIDTH_HEIGHT, WIDTH_HEIGHT, Bitmap.Config.ARGB_8888);
    canvas = new Canvas(image);

    double scale = 360.0/minScale;
    int deg = (int)(min*scale);

    p.setColor(DEFAULTBGCOLOR);

    p.setAntiAlias(true);
    canvas.drawArc(rect, -90, 360, true, p);

    p.setStyle(Paint.Style.FILL);

    double n = 200/360.0f;
    int r = (200-(int)(deg*n));
    if (r < 0) r = 0; 
    if (r > 200) r = 200;

    p.setColor(Color.argb(255, r, 200-r, 0));
    p.setAntiAlias(true);
    canvas.drawArc(rect, -90, -deg, true, p);
    p.setStrokeWidth(0);  
    p.setColor(textColor);
    p.setTextSize(20);
    float w = p.measureText(m);
    p.setAntiAlias(true);
    canvas.drawText(m,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2, p);
    p.setTextSize(10);
    w = p.measureText(line1);
    p.setAntiAlias(true);
    canvas.drawText(line1,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2+20, p);

    return image;
  }
}
