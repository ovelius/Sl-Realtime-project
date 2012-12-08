import re
import contentExtractors

def parseSubwayDirs(s,index):
	ls = preParseSubway(s)
	if len(ls) > index:
		ls = ls[index]
	else:
		return [ "Ingen info just nu", "Ingen info just nu"]
	expr = "<div class=\"Row2\">([^<]*)</div>";
	m = re.findall(expr, ls)
	if len(m)==2:
		return contentExtractors.clean( [m[0]] )
	else:
		return contentExtractors.clean( [m[0],m[2]] ) 

			
p0 = re.compile('<div class="Departure"><div class="Row1">(.*?<div class="Departure">.*?<div class="Departure">.*?)<br /></div>')		
p1 = re.compile('<div class="Departure"><div class="Row1">(.*?<div class="Departure">.*?)<br /></div>')
p2 = re.compile('<div class="Departure"><div class="Row1">(.*?)<br /></div>')
		
def preParseSubway(s):
	m = p0.findall( s)
	if len(m)==0:
		m = p1.findall(s)	
	if len(m)==0:
		m =p2.findall(s)
	return m

def parseSubway(s,index, direction ):
	ls = preParseSubway(s)
	if len(ls) > index:
		ls = ls[index]
	else:
		return contentExtractors.returnNoInfoError()
	expr = "<div class=\"Row2\">([^<]*)</div>";
	m = re.findall(expr, ls)
	start = direction*2;
	stop = (direction+1)*2;
	if start>0 and len(m)==6:
		start=start+2
		stop=stop+2
	
	if len(m) < stop:
		return contentExtractors.returnNoInfoError()
		
	return contentExtractors.getLineMap(contentExtractors.clean(m[start:stop]))
