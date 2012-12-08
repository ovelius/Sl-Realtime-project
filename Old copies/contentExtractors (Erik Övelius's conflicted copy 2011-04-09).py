# -*- coding: utf-8 -*-
import re
from datetime import datetime
	

	
def matchMin(s):
	s = s.decode('utf-8').strip(); #(\w+)$ Södertälje centrum 
	#test = re.match("(\d\d:\d\d).(\w+.?\w*)",s,re.UNICODE) #00:50 Marsta #(\d\d:\d\d)\s+?(\D+) FULHACK!!! vad fan är det för tecken??
	#if( test is not None ):
	#	return {'line1':test.group(2), 'min':test.group(1) }

	test = re.match("(\d\d:\d\d).?\s+(\w+\s?\D*)",s,re.UNICODE) #00:50 Marsta #(\d\d:\d\d)\s+?(\D+) FULHACK!!! vad fan är det för tecken??
	if( test is not None ):
		return {'line1':test.group(2), 'min':test.group(1) }

	
	test = re.match("(\d+\s\D+)\s(\d+\s\w\w\w)\.?$",s) #19 Hasselby str.  17 min
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	test = re.match("(\d+\D+).(\d+\s\w\w\w)\.?$",s) #178 Jakobsbergs station  12 min //SLs defintion av whitespace suger rumpa!
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	test = re.match("(\d+.\D+)..?(\d?\d:\d\d)$",s) #11 Kungstradg.  05:03 | 197 Sollentuna station  01:20
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	test = re.match("\d\d:\d\d\s(\D+)\s(\d\d:\d\d)$",s,re.UNICODE) #00:43 Ankommande Ny tid ca 00:47
	if( test is not None ):
		return {'line1':test.group(1), 'min':test.group(2) }

	test = re.match("(\d+.\D+)..?(Nu)$",s,re.UNICODE) #197 Ankommande Nu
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
	lmap =matchMin(items[0])
	if len(items) > 1:
		lmap['line2']=items[1].decode('utf-8')
		for i,item in enumerate(items):
			if i>1:
				lmap['line2'] = lmap['line2']+"     "+item.decode('utf-8')
	else:
		lmap['line2'] =''
	return lmap

def parseBusName(s):
	expr = "<div><div><b>([^<]*)</b></div>";
	m = re.findall(expr, s)
	return clean(m)

def preParseBus(s):
	expr='<div><div><b>[^<]*</b></div>(.+?</div>)<br /></div>' #(.+?)<br /></div>
	m = re.findall(expr, s)
	return m



def parseBusLines(s,index):
	ls = preParseBus(s)
	if len(ls) >= index+1:
		ls = ls[index]
	else:
		return returnNoInfoError()
	expr = "<div>([^<]*)</div>";
	m = re.findall(expr, ls)
	return getLineMap(clean(m))



	
def parseSubwayDirs(s,index):
	ls = preParseSubway(s)
	if len(ls) > 0:
		ls = ls[index]
	else:
		return []
	expr = "<div class=\"Row2\">([^<]*)</div>";
	m = re.findall(expr, ls)
	if len(m)==2:
		return clean( [m[0]] )
	else:
		return clean( [m[0],m[2]] ) 


def parseSubwayName(s):
	expr = "<div class=\"Row1\"><b>([^<]*)</b></div>";
	m = re.findall(expr, s)
	return clean(m)

def preParseSubway(s):
	expr='<div class="Departure"><div class="Row1">(.*?<div class="Departure">.*?)<br /></div>'
	expr2='<div class="Departure"><div class="Row1">(.*?)<br /></div>'	
	m = re.findall(expr, s)
	if len(m)==0:
		m =re.findall(expr2, s)
	return m

def returnNoInfoError():
	return {'min':'','line1':'Ingen information','line2':'Det går ingen trafik just nu.','error':'true','dataAge':'999'}

def parseSubway(s,index, direction ):
	ls = preParseSubway(s)
	if len(ls) >= index+1:
		ls = ls[index]
	else:
		return returnNoInfoError()
	expr = "<div class=\"Row2\">([^<]*)</div>";
	m = re.findall(expr, ls)
	start = direction*2;
	stop = (direction+1)*2;
	if len(m) < stop:
		return returnNoInfoError()
	return getLineMap(clean(m[start:stop]))

	
def parsePendelError(s):
	expr = "<div><span id=\"ctl00_FormRegion_MainRegion_ctl00_PPIMessage\"><b>([^<]*)</b></span></div>"
	m = re.search(expr, s, flags=re.DOTALL)
	return m.group(1)
	
	
def parsePendelStations(s,direction):
	dirs = preParsePendelStations(s)	
	if dirs is None:
		return {'min':'','line1':'','line2':parsePendelError(s),'dataAge':'0'}
	else:
		return getLineMap(parsePendelStation(dirs[direction]))

def parsePendelDirs(s):
	dirs = preParsePendelStations(s)
	
	if dirs is None:
		return []
	else:
		return clean( [parsePendelStation(dirs[0])[0],parsePendelStation(dirs[1])[0]])
		
def parsePendelStation(s):
	expr = "<div>([^<]*)</div>";
	m = re.findall(expr, s)
	return clean(m)
	

def preParsePendelStations(s):
	expr = "<div><b><span id=\"ctl00_FormRegion_MainRegion_ctl00_[PR]PIHeader\">[^<]*</span></b></div><div>(.*)<div><br /></div>(.*)</div><br /></div>"
	m = re.search(expr, s, flags=re.DOTALL)
	if m is None:
		return None
	else:
		return [m.group(1),m.group(2)]
	
	
def parsePendelName(s):
	expr = "<div><b><span id=\"ctl00_FormRegion_MainRegion_ctl00_[RP]PIHeader\">([^<]*)</span></b></div>";
	m = re.findall(expr, s)
	return clean(m)

	
def clean(a):
	n = []
	for val in a:
		n.append( val.replace('\r', '').replace('\n', '').strip() )
	return n
	
def main():
	f = open('content.html','r')
	content = ''
	for line in f:
		content+=line
	print parseBusLines(content,0)
if __name__ == "__main__":
    main()

				
