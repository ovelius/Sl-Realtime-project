# -*- coding: utf-8 -*-
import re
import logging
from datetime import datetime
	

	
def matchMin(s):
	s = s.strip(); #(\w+)$ Södertälje centrum 
	#test = re.match("(\d\d:\d\d).(\w+.?\w*)",s,re.UNICODE) #00:50 Marsta #(\d\d:\d\d)\s+?(\D+) FULHACK!!! vad fan är det för tecken??
	#if( test is not None ):
	#	return {'line1':test.group(2), 'min':test.group(1) }

	test = re.match("\d\d:\d\d\s(\D+)\s(\d\d:\d\d)$",s,re.UNICODE) #00:43 Ankommande Ny tid ca 00:47
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	test = re.match("(\d\d:\d\d).?\s+(\w+\s?\D*)",s,re.UNICODE) #00:50 Marsta #(\d\d:\d\d)\s+?(\D+) FULHACK!!! vad fan är det för tecken??
	if( test is not None ):
		return {'line1':test.group(2), 'min':test.group(1) }

	
	test = re.match("(\d+\s\D+)\s(\d+\s\w\w\w)\.?$",s) #19 Hasselby str.  17 min
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	test = re.match("(\d+\D+)(\d+\s\w\w\w)\.?$",s) #178 Jakobsbergs station  12 min //SLs defintion av whitespace suger rumpa!
	if( test is not None ):
		#logging.error("adding:"+s+" min:"+str(test.group(2)))
		return {'line1':test.group(1), 'min':test.group(2) }


	test = re.match("(\d+.\D+)..?(\d\d:\d\d)$",s) #11 Kungstradg.  05:03 | 197 Sollentuna station  01:20
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	

	test = re.match("(\d+.\D+)..?(\d?\d:\d\d)$",s) #11 Kungstradg.  5:03 | 197 Sollentuna station  1:20
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	

	test = re.match("(\d+.\D+)..?(Nu)$",s,re.UNICODE) #197 Ankommande Nu
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

		
	test = re.match("(\d+\s\D+)\s(Kort t.g)$",s,re.UNICODE) #19 Hasselby str.  17 min
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

		
	return {'line1':s, 'min':'' , 'error':'nomatch'}


def sanityCheck(s):
	if "Sidan kunde inte laddas" in s:
		return False
	if "/sl_images/pil_bla_vit.gif" in s:
		return True
	if "Uppdatera sidan" in s:
		return True
	return False
	


def getLineMap(items):

	if len(items) == 0:
		return	returnNoInfoError()

	lmap =matchMin(items[0])
	if len(items) > 1:
		lmap['line2']=items[1]
		for i,item in enumerate(items):
			if i>1:
				lmap['line2'] = lmap['line2']+"     "+item
	else:
		lmap['line2'] =''
	return lmap

def parseBusName(s):
	expr = "Busses --><p><b>([^<]*)</b><br />"; #<p><b>Buss, Gullmarsplan</b><br /> #"<div><div><b>([^<]*)</b></div>"
	m = re.findall(expr, s)
	return clean(m)

def preParseBus(s):
	
	#expr='<div><div><b>[^<]*</b></div>(.+?</div>)<br /></div>' #(.+?)<br /></div>
	expr ="<p><b>[^<]*</b><br /></p><table[^>]*?>(.*?width: 40px;.*?)</table>"
	#expr ="<p><b>[^<]*</b><br /></p><table[^>]*?>(.*?)</table>"
	
	m = re.findall(expr, s)
	
#	//<p><b>Buss, Centralen</b><br /></p>
#	<table class="result" cellpadding="0" cellspacing="0" border="0">
	
	#print "hej hej buses" + str( len(m ))
	#for v in m:
	#	print "dep:" +v 
	
	return m

def parseGenericDep(s):

	#print s
	#print "hej hej"
	#print s
	
	
	#<tr class="item"><td style="width: 40px;">469</td><td>Finnberget</td><td style="width: 70px;">Ej realtid</td><td style="width: 50px;" align="right">10:40</td></tr>
	#print "hej"

	#expr = "<tr class=[^>]*?><td[^>]*>([^<]*?)</td><td[^>]*?>([^<]*?)</td><td[^>]*?>[^<]*?</td><td style=\"width: 50px;\" align=\"right\">(.*?)</td></tr>";
	expr = "<tr class=[^>]*?><td[^>]*>([^<]*?)</td><td[^>]*?>([^<]*?)</td><td[^>]*?>(.*?)</td></tr>";
	#[^<]*?</td><td[^>]*?>
	m = re.findall(expr, s, flags=re.DOTALL)
	#print str(m)
	
	sl = []
	for v in m:
		sl.append( v[0]+v[1]+v[2] )
		
	return sl	

def parseBusLines(s,index):
	ls = preParseBus(s)
	if len(ls) >= index+1:
		ls = ls[index]
	else:
		return returnNoInfoError()
	return getLineMap(clean(parseGenericDep(ls)))



	
def parseSubwayDirs(s,index):
	ls = preParseSubway(s)
	
#	print str(ls)
	#print "hej"
#	print "hej"
	#return ["2","2"]
	if len(ls) > index:
		ls = ls[index]
	else:
		return [ "Ingen info just nu", "Ingen info just nu"]
		
	#print str(ls)
	#print "hej"	
	#print str(ls)
		
	expr = "<div class=\"Row2[^<]*?>([^<]*)</div>";
	m = re.findall(expr, ls)
	if len(m)==2:
		return clean( [m[0]] )
	elif len(m)==6:
		return clean( [m[0],m[2],m[4]] ) 
	else:
		return clean( [m[0],m[2]] ) 


def parseSubwayName(s):
	expr = "<div id=\"ctl00_FormRegion_MainRegion_ctl00_TPIRenderer_ctl\d\d_Div1\" class=\"Row1\"><b>([^<]*)</b></div>";
	m = re.findall(expr, s)
	return clean(m)

	
p0 = re.compile('<div class="Departure"><div class="Row1">(.*?<div class="Departure">.*?<div class="Departure">.*?)<br /></div>')		
p1 = re.compile('<div class="Departure"><div class="Row1">(.*?<div class="Departure">.*?)<br /></div>')
p2 = re.compile('<div class="Departure"><div class="Row1">(.*?)<br /></div>')
		
#def preParseSubway(s):
#	m = p0.findall( s)
#	if len(m)==0:
#		m = p1.findall(s)	
#	if len(m)==0:
#		m =p2.findall(s)
#	return m
	
	#<div class="Departure result" style="display: block; width: 100%;"><div id="ctl00_FormRegion_MainRegion_ctl00_TPIRenderer_ctl00_Div1" class="Row1"><b>  Blabla </b></div>
	
def preParseSubway(s):
	expr='<div class="Departure[^<]*?><div id="ctl00_FormRegion_MainRegion_ctl00_TPIRenderer_ctl\d\d_Div1" class="Row1">(.*?<div class="Departure[^<]*?>.*?)<br /></div>'
	expr2='<div class="Departure[^<]*?><div id="ctl00_FormRegion_MainRegion_ctl00_TPIRenderer_ctl\d\d_Div1" class="Row1">(.*?)<br /></div>'	
	m = re.findall(expr, s)
	if len(m)==0:
		m =re.findall(expr2, s)
	return m


def returnNoInfoError():
	return {'min':'','line1':u'Ingen information','line2':u'Det går ingen trafik just nu.','error':u'noinfo','dataAge':'67'}

def returnWidgetError():
	return {'min':'','line1':u'Skapa om widget','line2':u'Du måste skapa om widgeten för att den skall fungera','error':u'noinfo','dataAge':'67'}

	
def parseSubway(s,index, direction ):
	ls = preParseSubway(s)
	if len(ls) > index:
		ls = ls[index]
	else:
		return returnNoInfoError()
	expr = "<div class=\"Row2[^<]*?>([^<]*)</div>";
	
	m = re.findall(expr, ls)
	start = direction*2;
	stop = (direction+1)*2;
	if len(m) < stop:
		return returnNoInfoError()
	return getLineMap(clean(m[start:stop]))

	
def parsePendelError(s):
	expr = "<div><span id=\"ctl00_FormRegion_MainRegion_ctl00_PPIMessage\"><b>([^<]*)</b></span></div>"
	m = re.search(expr, s, flags=re.UNICODE)
	if m is None:
		return None
	return m.group(1)
	
	
def parsePendelStations(s,direction):
	dirs = preParsePendelStations(s)	
	if dirs is None:
		return returnNoInfoError()
#		err = parsePendelError(s)	
#		if err is None:
#			return	returnNoInfoError()
#		else:
#			mmap ={'min':u'','line1':u'','line2':err,'dataAge':u'0'}
#			logging.error("l:"+str(mmap))
#			return mmap
	else:
		if direction >= len(dirs):
			return returnWidgetError()
		return getLineMap(clean(parsePendelStation(dirs[direction])))

def parsePendelDirs(s):
	dirs = preParsePendelStations(s)
	if dirs is None:
		return []
	
	d1 = parsePendelStation(dirs[0])
	
	if len(dirs) == 1:
		return clean( [d1[0]])
		
	d2 = parsePendelStation(dirs[1])
	if len(d1)==0:
		d1=[""]
	if len(d2)==0:
		d2=[""]
	return clean( [d1[0],d2[0]])
		
def parsePendelStation(s):
	expr = "<tr class=[^>]*?><td[^>]*>([^<]*?)</td><td[^>]*?>([^<]*?)</td><td align=\"right\">(.*?)</td></tr>";
	m = re.findall(expr, s, flags=re.DOTALL)
	sl = []
	for v in m:
		sl.append( v[0]+v[1]+v[2] )
		
	#print "hej"
	#print str(s)
	#print "hej igen"
		
	return sl
	

def preParsePendelStations(s):
	#expr = "<div><b><span id=\"ctl00_FormRegion_MainRegion_ctl00_[PR]PIHeader\">[^<]*</span></b></div><div>(.*)<div><br /></div>(.*)</div><br /></div>"
	expr2 = "(?:Train|Tram) --><p>.*?<table(.*?)</table>"
	expr = "(?:Train|Tram) --><p>.*?<table(.*?)</table>.*?<table(.*?)</table>"
	m = re.search(expr, s, flags=re.DOTALL)
	
	if m is None:
		m = re.search(expr2, s, flags=re.DOTALL)
		if m is None:
			return None
		else:
			return [m.group(1)]
	

	
	return [m.group(1),m.group(2)]
	
	
def parsePendelName(s):
	#expr = "<div><b><span id=\"ctl00_FormRegion_MainRegion_ctl00_[RP]PIHeader\">([^<]*)</span></b></div>";
	expr = "(?:Train|Tram) --><p><b>([^<]*)</b>"
	m = re.findall(expr, s)
	return clean(m)

	
def clean(a):
	n = []
	for val in a: 
		n.append( re.sub("\s\s+", " ", val).strip().decode('utf8','ignore') )
		#n.append( val.replace('\r', '').replace('\n', '').strip() )
	return n
	
def main():
	t = ["118 Hallonbergen 10 min",
		"12:38 Södertälje Centrum Ny tid 08:36",
		"12:21  Ankommande  Ny tid ca 12:24",
		"12:38  Märsta  Ny tid ca 12:40",
		"17 Åkeshov 8 min",
		"65 Skeppsholmen  12:54",
		"12:42  Södertälje centrum"]
	for v in t:
		print str(matchMin(v))

if __name__ == "__main__":
    main()

				
