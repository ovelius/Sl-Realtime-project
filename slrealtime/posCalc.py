#smallbox data:
#http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue|label:C|59.3350000,18.0700000&markers=color:blue|label:D|59.3390000,18.0780000&markers=color:blue|label:A|59.3390000,18.0700000&markers=color:blue|label:B|59.3350000,18.0780000&sensor=false
#		59.3350000
#		18.0700000

#		59.3390000
#		18.0780000

#		59.3390000
#		18.0700000

#		59.3350000
#		18.0780000
#lat = dd.ddx nearest 4
#lng = dd.ddx nearest 8

def addZeroes( v , l):
	res = str(v)
	while len(res) < l:
		res = "0"+res
	return res
	
def boxToString(box):
	return str(box['lat1'])+"|"+str(box['lng1'])+"|"+str(box['lat2'])+"|"+str(box['lng2'])

def getSmallBoxes( lat, lng):
	latF = float(lat)
	lngF = float(lng)
	
	firstBox = getSmallBox( lat, lng)
	secondBox = None
	thirdBox = None
	forthBox = None
	
	fLat = None
	fLng = None
	
	if( abs(latF-firstBox['lat1']) < abs(latF-firstBox['lat2'])):
		fLat = str(latF-0.004)	
	else:
		fLat = str(latF+0.004)
		
	
	if( abs(lngF-firstBox['lng1']) < abs(lngF-firstBox['lng2'])):
		fLng = str(lngF-0.008)
	else:
		fLng = str(lngF+0.008)
	
	secondBox = getSmallBox( fLat, str(lngF))	
	thirdBox = getSmallBox( str(latF), fLng)
	forthBox = getSmallBox( fLat, fLng)
	
	return {'1':firstBox, '2':secondBox ,'3':thirdBox,'4':forthBox}
	

	
def getSmallBox( lat, lng):
	latPre = lat[: lat.index(".")+1]
	lngPre = lng[: lat.index(".")+1]
	latSuf = int(lat[lat.index(".")+1: lat.index(".")+4])
	lngSuf = int(lng[lng.index(".")+1: lng.index(".")+4])
	
	
	
	#lat 11 -> 00 nearest 4
	#lng 111 -> 000 nearest 8  
	latOverFlow = False
	lngOverFlow = False
	lat2 =(latSuf | 3)+1 #0b11 +1
	lng2 =(lngSuf | 7)+1 #0b111 +1
	if lat2 > 999:
		latOverFlow = True
		lat2 = 0
	if lng2 > 999:
		lngOverFlow = True
		lng2 = 0
	
	
	boxDef = {'lat1': float(latPre + addZeroes( latSuf & 0xffc, 3)) , 
			  'lat2': float(latPre + addZeroes( lat2 , 3)) ,
			  'lng1': float(lngPre + addZeroes( lngSuf & 0xff8, 3)),
			  'lng2': float(lngPre + addZeroes( lng2, 3))
			 }
	if latOverFlow:
		boxDef['lat2']=boxDef['lat2']+1.0 
	if lngOverFlow:
		boxDef['lng2']=boxDef['lng2']+1.0 

	#print "hej hej"
	#print "box from lng:"+lng+" "+ boxToString(boxDef)
		
		
	return boxDef

	
	
#bigBox data:	
#http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue|label:C|59.3380000,18.0600000&markers=color:blue|label:D|59.3380000,18.0800000&markers=color:blue|label:A|59.3300000,18.0600000&markers=color:blue|label:B|59.3300000,18.0800000&sensor=false
#markers=color:blue|label:C|59.3380000,
#							18.0600000
#							
#							59.3380000
#							18.0800000
							
#							59.3300000
#							18.0600000
							
#							59.3300000
#							18.0800000
#lat = dd.ddx , nearest 8
#lng = dd.dx, nearest 2

def getLargeBox( lat, lng):
	latPre = lat[: lat.index(".")+1]
	lngPre = lng[: lat.index(".")+1]
	latSuf = int(lat[lat.index(".")+1: lat.index(".")+4])
	lngSuf = int(lng[lng.index(".")+1: lng.index(".")+3])
	
	
	
	#lat 111 -> 000 nearest 8
	#lng 1 -> 0 nearest 2
	latOverFlow = False
	lngOverFlow = False
	lat2 =(latSuf | 7)+1 #0b111 +1
	lng2 =(lngSuf | 1)+1
	if lat2 > 999:
		latOverFlow = True
		lat2 = 0
	if lng2 > 99:
		lngOverFlow = True
		lng2 = 0
	
	
	boxDef = {'lat1': float(latPre + addZeroes( latSuf & 0xfff8, 3)) , #0b1111111000 
			  'lat2': float(latPre + addZeroes( lat2 , 3)) ,
			  'lng1': float(lngPre + addZeroes( lngSuf & 0xfffe, 2)), #0b11111111110
			  'lng2': float(lngPre + addZeroes( lng2, 2))
			 }
	if latOverFlow:
		boxDef['lat2']=boxDef['lat2']+1.0 
	if lngOverFlow:
		boxDef['lng2']=boxDef['lng2']+1.0 

	#print "hej hej"
	#print "box from lng:"+lng+" "+ boxToString(boxDef)
		
	return boxDef

	
def getLargeBoxes( lat, lng):
	latF = float(lat)
	lngF = float(lng)
	
	firstBox = getLargeBox( lat, lng)
	secondBox = None
	thirdBox = None
	forthBox = None
	
	fLat = None
	fLng = None
	
	if( abs(latF-firstBox['lat1']) < abs(latF-firstBox['lat2'])):
		fLat = str(latF-0.008)	
	else:
		fLat = str(latF+0.008)
		
	
	#print "lng1: "+str(firstBox['lng1'])+" vs lng2: "+str(firstBox['lng2'])+" lngF is"+str(lngF)
	if( abs(lngF-firstBox['lng1']) < abs(lngF-firstBox['lng2'])):
		fLng = str(lngF-0.02)
	else:
		fLng = str(lngF+0.02)
	
	secondBox = getLargeBox( fLat, str(lngF))	
	thirdBox = getLargeBox( str(latF), fLng)
	forthBox = getLargeBox( fLat, fLng)
	
	return {'1':firstBox, '2':secondBox ,'3':thirdBox,'4':forthBox}
	
from msg import LargeBox
from msg import SmallBox
from msg import PositionMapping
from google.appengine.api import memcache
from google.appengine.ext import db

def checkBoxesForMapping(mapping,lat,lng):
	smallBox = getSmallBox(lat,lng)
	smallBox = boxToString(smallBox)
	dbSmallBox = SmallBox.get_by_key_name(smallBox)
	if dbSmallBox is None:
		dbSmallBox = SmallBox( key_name=smallBox, box=smallBox)
		dbSmallBox.put()
	
	largeBox = getLargeBox(lat,lng)
	largeBox = boxToString(largeBox)
	dbLargeBox = LargeBox.get_by_key_name(smallBox)
	if dbLargeBox is None:
		dbLargeBox = LargeBox( key_name=largeBox, box=largeBox)
		dbLargeBox.put()
	
	mapping.smallbox = dbSmallBox
	mapping.largebox = dbLargeBox

import math

def distValue(lat,lng, mapping):
	lngDist = 2*abs(lng-mapping.location.lon)
	latDist = abs(lat-mapping.location.lat)
	
	return math.sqrt( lngDist*lngDist + latDist*latDist)

from coordinateconvert import WGS84
	
def realDistCalculation(lat,lng, mapping):
	return WGS84(lat,lng).distanceBetween(WGS84(mapping.location.lat,mapping.location.lon))

def findStationsFromPosLarge(lat,lng):
	largeBoxes = getLargeBoxes(lat,lng)
	dbLargeBoxes  =[]
	key1 = boxToString(largeBoxes['1'])
	key2 = boxToString(largeBoxes['2'])
	key3 = boxToString(largeBoxes['3'])
	key4 = boxToString(largeBoxes['4'])
	
	for v in largeBoxes:
		dbLargeBoxes.append(LargeBox.get_by_key_name(boxToString(largeBoxes[v])))
	
	stops = []
	latF = float(lat)
	lngF = float(lng)
	
	for box in dbLargeBoxes:
		if box is not None:
			for mapping in box.stopsLarge.fetch(100):
				stops.append( {'distance':distValue(latF,lngF, mapping), 'realDistance':realDistCalculation(latF,lngF, mapping),'sid':mapping.sid, 'name':mapping.name } )
	return stops
	
def findStationsFromPos(lat, lng):
	smallBoxes = getSmallBoxes(lat,lng)
	dbSmallBoxes  =[]
	key1 = boxToString(smallBoxes['1'])
	key2 = boxToString(smallBoxes['2'])
	key3 = boxToString(smallBoxes['3'])
	key4 = boxToString(smallBoxes['4'])
	
	for v in smallBoxes:
		dbSmallBoxes.append(SmallBox.get_by_key_name(boxToString(smallBoxes[v])))
	
	stops = []
	latF = float(lat)
	lngF = float(lng)
	
	for box in dbSmallBoxes:
		if box is not None:
			for mapping in box.stops.fetch(100):
				stops.append( {'distance':distValue(latF,lngF, mapping), 'realDistance':realDistCalculation(latF,lngF, mapping),'sid':mapping.sid, 'name':mapping.name } )
	
	if len(stops) <= 1:
		stops = findStationsFromPosLarge(lat,lng)
	
	stops.sort()
	return stops
	
	