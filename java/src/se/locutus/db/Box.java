package se.locutus.db;

public class Box {
	
		public static final float SMALL_ACROSS = 638.1294f;
		public static final float SMALL_EAST_WEST = 445.59613f;
		public static final float LARGE_ACROSS = 1448.5006f;
		public static final float LARGE_EAST_WEST = 891.19257f;
		
	
		String lng1,lng2,lat1,lat2;
		private boolean small;
		
		@Override
    public String toString() {
			StringBuilder b = new StringBuilder(lat1);
			b.append("|");
			b.append(lng1);
			b.append("|");
			b.append(lat2);
			b.append("|");
			b.append(lng2);
			 return b.toString();
		}
		
		
		@Override
    public boolean equals(Object o) {
			return ((Box)o).toKey().equals(toKey());
		}
		
		@Override
    public int hashCode() {
			return toKey().hashCode();
		}
		
		private String key = null;
		
		public String toKey() {
			
			if( key == null)
				if(small)
					key = "S:"+toString();
				else
					key = "L:"+toString();
			
			return key; 
		}
		
		public String toIMGSRC() {
			return "http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue|label:A|"+lat1+","+lng1+"&markers=color:blue|label:B|"+lat2+","+lng2+"&&sensor=false";
		}
		
		private static String addZeroes(int i ,int l){
			String v = ""+i;
			while (v.length()  < l) {
				v = "0"+v;
			}
			return v;
		}
		
		
		public Box(Double lat, Double lng) {
			this(lat.toString(), lng.toString());
		}
		public Box(Double lat, Double lng, boolean small) {
			this(lat.toString(),lng.toString(),small);
		}
		public Box(String lat, String lng) {
			this.giganticBox(lat, lng);
		}
		
		public Box(String lat, String lng, boolean small) {
			this.small = small;
			
			while (lat.length() < 8) {
			  lat += "0";
			}
			while (lng.length() < 8) {
              lng += "0";
            }
			
			if( small) {
				giganticBox(lat,lng);
			 	//smallBox(lat,lng);
			} else {
				largeBox(lat,lng);
			}

		}
	
		private void smallBox(String lat,String lng) {
			String latPre = lat.substring(0,lat.indexOf(".")+1);
			String lngPre = lng.substring(0,lng.indexOf(".")+1);
			int latIndex = lat.indexOf(".");
			int lngIndex = lng.indexOf(".");
			int latSuf = Integer.parseInt(lat.substring(latIndex+1, latIndex+4));
			int lngSuf = Integer.parseInt(lng.substring(lngIndex+1, lngIndex+4));
			
			
			
			//lat 11 -> 00 nearest 4
			//lng 111 -> 000 nearest 8  
			boolean latOverFlow = false;
			boolean lngOverFlow = false;
			int lat2 =(latSuf | 3)+1; //0b11 +1
			int lng2 =(lngSuf | 7)+1; //0b111 +1
			if (lat2 > 999) {
				latOverFlow = true;
				lat2 = 0;
			}
			if (lng2 > 999){
				lngOverFlow = true;
				lng2 = 0;
			}
			
			
			this.lat1 = latPre + addZeroes( latSuf & 0xffc, 3);
			this.lat2 = latPre + addZeroes( lat2 , 3);
			this.lng1 = lngPre + addZeroes( lngSuf & 0xff8, 3);
			this.lng2 = lngPre + addZeroes( lng2, 3);
			if (latOverFlow) 
				this.lat2=""+(Double.parseDouble(this.lat2)+1.0); 
			if (lngOverFlow)
				this.lng2=""+(Double.parseDouble(this.lng2)+1.0); 
		}

		private void giganticBox(String lat, String lng) {
			
			//59.2244641,
			//17.9367313
			
			String latPre = lat.substring(0,lat.indexOf(".")+1); //59.
			String lngPre = lng.substring(0,lng.indexOf(".")+1); //18.
			int latIndex = lat.indexOf(".");
			int lngIndex = lng.indexOf(".");
			int latSuf = Integer.parseInt(lat.substring(latIndex+1,latIndex+4)); //224
			int lngSuf = Integer.parseInt(lng.substring(lngIndex+1,lngIndex+3)); //93
			
			
			
			//lat 1111 -> 0000 nearest 16+8+4+2+1 ->
			//lng 11 -> 0 nearest 4+2
			boolean latOverFlow = false;
			boolean lngOverFlow = false;
			int lat2 =(latSuf | 15)+1; //0b1111 +1
			int lng2 =(lngSuf | 3)+1; //0b11 +1 
			if (lat2 > 999) {
				latOverFlow = true;
				lat2 = 0;
			}
			
			if (lng2 > 99) {
				lngOverFlow = true;
				lng2 = 0;
			}
			
			this.lat1 = latPre + addZeroes( latSuf & 0xfff0, 3);
			this.lat2 = latPre + addZeroes( lat2 , 3);
			this.lng1 = lngPre + addZeroes( lngSuf & 0xfffc, 2);
			this.lng2 = lngPre + addZeroes( lng2, 2);
			
			if (latOverFlow) 
				this.lat2=""+(Double.parseDouble(this.lat2)+1.0); 
			if (lngOverFlow)
				this.lng2=""+(Double.parseDouble(this.lng2)+1.0); 
	}

		
		
		private void largeBox(String lat, String lng) {
				String latPre = lat.substring(0,lat.indexOf(".")+1);
				String lngPre = lng.substring(0,lng.indexOf(".")+1);
				int latIndex = lat.indexOf(".");
				int lngIndex = lng.indexOf(".");
				int latSuf = Integer.parseInt(lat.substring(latIndex+1,latIndex+4));
				int lngSuf = Integer.parseInt(lng.substring(lngIndex+1,lngIndex+3));
				
				/*java.lang.StringIndexOutOfBoundsException: String index out of range: 5
				at java.lang.String.substring(String.java:1934)
				at se.locutus.db.Box.largeBox(Box.java:173)
				at se.locutus.db.Box.<init>(Box.java:84)
				at se.locutus.db.Box.<init>(Box.java:71)
				at se.locutus.db.PositionCache.findByBox(PositionCache */
				//lat 111 -> 000 nearest 8
				//lng 1 -> 0 nearest 2
				boolean latOverFlow = false;
				boolean lngOverFlow = false;
				int lat2 =(latSuf | 7)+1; //0b111 +1
				int lng2 =(lngSuf | 1)+1;
				if (lat2 > 999) {
					latOverFlow = true;
					lat2 = 0;
				}
				
				if (lng2 > 99) {
					lngOverFlow = true;
					lng2 = 0;
				}
				
				this.lat1 = latPre + addZeroes( latSuf & 0xfff8, 3);
				this.lat2 = latPre + addZeroes( lat2 , 3);
				this.lng1 = lngPre + addZeroes( lngSuf & 0xfffe, 2);
				this.lng2 = lngPre + addZeroes( lng2, 2);
				
				if (latOverFlow) 
					this.lat2=""+(Double.parseDouble(this.lat2)+1.0); 
				if (lngOverFlow)
					this.lng2=""+(Double.parseDouble(this.lng2)+1.0); 
		}
		
		public static String fromKeyToJavaScript(String key, double opacity) {
			key = key.substring(2);
				
			String[] values = key.split("\\|");
			
			return "{ ne : new google.maps.LatLng("+values[0]+", "+values[1]+"),\n"+
	        " sw : new google.maps.LatLng("+values[2]+", "+values[3]+")\n"+
	        ", op: "+opacity+"}";
		}
		
		
		public static void main(String[] args) {
			/*Box b = new Box(59.2244641,17.9367313, false);
			
			
			float f = Distance.getDistance(Double.parseDouble(b.lat1), Double.parseDouble(b.lng1), Double.parseDouble(b.lat2), Double.parseDouble(b.lng2));			
			System.out.println("Distance1 across:"+f);
			 f = Distance.getDistance(Double.parseDouble(b.lat1), Double.parseDouble(b.lng1), Double.parseDouble(b.lat2), Double.parseDouble(b.lng1));
			 System.out.println("Distance1:"+f);
			 
			b = new Box(59.2244641,17.9367313, true);
			
			f = Distance.getDistance(Double.parseDouble(b.lat1), Double.parseDouble(b.lng1), Double.parseDouble(b.lat2), Double.parseDouble(b.lng2));
			System.out.println("Distance2 across:"+f);
			f = Distance.getDistance(Double.parseDouble(b.lat1), Double.parseDouble(b.lng1), Double.parseDouble(b.lat2), Double.parseDouble(b.lng1));
			System.out.println("Distance2:"+f);
			
			b = new Box(59.2244641,17.9367313, false);
			System.out.println(b.toIMGSRC());
			b = new Box(59.331061,18.057773);
			System.out.println(b.toIMGSRC());
			
			PreparedStatement st = SQLWrapper.createPreparedStatement("SELECT * FROM position LIMIT 10000");
			try {
				ResultSet rs = st.executeQuery();
				while( rs.next()) {
					PositionMapping m = new PositionMapping( rs);
					
					Box b = null;
					try {
						b =  new Box( m.getLat(), m.getLng());
						m.setSmallbox(b.toString());
						m.save();
						System.out.println("Updated :"+m.toString());
						st.close();
					} catch (Exception e) {
						System.err.println("Error for "+m.toString()+" lat:"+m.getLat()+" lng:"+m.getLng());
					}
					
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			//'lng':'','nameSplit':['Centralen', 'Centralen (Stockholm)'],'lat':''*/
		}
}
