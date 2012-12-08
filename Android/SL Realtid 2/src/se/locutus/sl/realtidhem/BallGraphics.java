package se.locutus.sl.realtidhem;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;


public class BallGraphics {
	private static Bitmap img;
	private static Canvas g;
	private static Paint p;
	
	public static final int WIDTH_HEIGHT = 72;
	private static RectF re = new RectF(0,0,WIDTH_HEIGHT,WIDTH_HEIGHT);
	
	
	private static final int DEFAULTBGCOLOR = Color.argb(200, 2, 40, 150);	
	private static final int BGCOLORRED = Color.argb(200, 200, 50, 50);
	private static final int TEXTCOLOR = Color.argb(255, 255, 255, 255);
	
	public static void init() {
		p= new Paint();
		p.setStyle(Paint.Style.FILL);
		
	}
	
	public static void initDraw() {		
		img = Bitmap.createBitmap(WIDTH_HEIGHT, WIDTH_HEIGHT, Bitmap.Config.ARGB_8888);
		g = new Canvas(img);
		
	}

	
	public static Bitmap getErrorGraphics(String msg){
		initDraw();		
		p.setColor(BGCOLORRED);
		p.setAntiAlias(true);
		g.drawArc(re, -90, 360, true, p);
		
		
		p.setTextSize(40);
		float w = p.measureText("!");
		p.setColor(TEXTCOLOR);
		p.setAntiAlias(true);
		g.drawText("!",WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2, p);
		

		if( msg.length() > 12)
			msg = msg.substring(0, 12);
		p.setTextSize(10);
		w = p.measureText(msg);
		p.setAntiAlias(true);
		g.drawText(msg,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2+20, p);
		
		return img;
	}
	
	public static Bitmap getStaleGraphics(String msg, int bgcolor){

		initDraw();	
		
		if( bgcolor == -1)
			p.setColor(DEFAULTBGCOLOR);
		else
			p.setColor(bgcolor);
		
		p.setAntiAlias(true);
		g.drawArc(re, -90, 360, true, p);

		
		
		p.setTextSize(40);
		float w = p.measureText("?");
		p.setColor(TEXTCOLOR);
		p.setAntiAlias(true);
		g.drawText("?",WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2, p);
		
		if( msg != null) {
			if( msg.length() > 12)
				msg = msg.substring(0, 12);
			p.setTextSize(10);
			w = p.measureText(msg);
			p.setAntiAlias(true);
			g.drawText(msg,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2+20, p);
		}
		
		return img;
	}
	
	public static Bitmap drawGraphics(String m, String line1,int minScale, int bgcolor){
		int min =0;
		
		if(!"Nu".equals(m) && !"".equals(m)) {
			m = m.substring(0,m.indexOf("m"));
			if(m.endsWith(" "))
				m = m.substring(0,m.length()-1);
			min = Integer.parseInt(m);
			m = m+"m";
		}
		Paint p = new Paint();
		img = Bitmap.createBitmap(WIDTH_HEIGHT, WIDTH_HEIGHT, Bitmap.Config.ARGB_8888);
		g = new Canvas(img);
	
		double scale = 360.0/minScale;
		int deg = (int)(min*scale);
		
		
		if( bgcolor == -1)
			p.setColor(DEFAULTBGCOLOR);
		else
			p.setColor(bgcolor);
		
		p.setAntiAlias(true);
		g.drawArc(re, -90, 360, true, p);
		
		
		p.setStyle(Paint.Style.FILL);
		
		double n = 200/360.0f;
		int r = (200-(int)(deg*n));
		if( r < 0) r = 0; 
		if( r > 200) r = 200;
		
		p.setColor(Color.argb(255, r, 200-r, 0));
		p.setAntiAlias(true);
		g.drawArc(re, -90, -deg, true, p);
		
		
		p.setStrokeWidth(0);
		p.setColor(TEXTCOLOR);
		p.setTextSize(20);
		float w = p.measureText(m);
		p.setAntiAlias(true);
		g.drawText(m,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2, p);
		p.setTextSize(10);
		w = p.measureText(line1);
		p.setAntiAlias(true);
		g.drawText(line1,WIDTH_HEIGHT/2-(w/2),WIDTH_HEIGHT/2+20, p);

		return img;
		
	}
	
}
