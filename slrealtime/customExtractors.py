# -*- coding: utf-8 -*-
import re
import logging
from datetime import datetime
from contentExtractors import matchMin
from contentExtractors import returnNoInfoError
from google.appengine.api import memcache
from google.appengine.ext import db
from msg import PositionMapping
from dataload import fetchDataNoCheck
from django.utils import simplejson as json
from posCalc import checkBoxesForMapping


def splitStationName(name):
	pos =	name.find("(")
	ett = name[:pos].strip()
	tva = name[pos:].replace("(","").replace(")","");
	return [ett,tva]
	#expr="([^\\(]+)\\(([^\\)]+)\\)"
#	m = re.search(expr, name,re.UNICODE)
#	if m is None:
#		return []
#	else:
#		return [m.group(1).strip(),m.group(2).strip()] 
	
def getStationName(content):
	expr="<div id=\"ctl00_FormRegion_MainRegion_ctl00_ResultHolder\"><div><b>([^<]+?)</b><br />"
	m = re.findall(expr, content,re.UNICODE)
	return m[0].strip().decode('utf8');

PURL = "http://sl.se/UI/Additions/GetHafasSuggestions.ashx?tpl=suggest2json&REQ0JourneyStopsS0A=7&REQ0JourneyStopsB=12&js=true&&REQ0JourneyStopsS0G="
POSCACHETIME=60*60*24*14;
	
def checkPosition(sid):	
	mapping = memcache.get("pos"+sid)
	if mapping is None:
		mapping = PositionMapping.get_by_key_name(sid)
		if mapping is None:
			url = PURL+sid;
			content =fetchDataNoCheck(url)
			if content is not None:
				content = content[8:len(content)-22];
				obj = json.loads( content)
				lat = obj["suggestions"][0]["ycoord"]
				lng = obj["suggestions"][0]["xcoord"]
				lat = lat[0:2]+"."+lat[2:len(lat)]
				lng = lng[0:2]+"."+lng[2:len(lng)]
				name = obj["suggestions"][0]["value"]
				point = db.GeoPt(lat, lng)
				mapping = PositionMapping(key_name=sid,name=name,location=point,sid=sid)
				
				checkBoxesForMapping(mapping,lat,lng)
				
				if mapping.put()=='':
					mapping = None;
		if mapping is not None:
			if mapping.smallbox is None:
				checkBoxesForMapping(mapping,str(mapping.location.lat),str(mapping.location.lon))
				mapping.save()
				
			memcache.add("pos"+sid, mapping, POSCACHETIME)
	return mapping
	
def getStationPosition(data,sid):
	mapping =checkPosition(sid)
	if mapping is not None:
		data['lat']=mapping.location.lat;
		data['lng']=mapping.location.lon;
	

def timeToMin(time, useInt):
	v = time.split(":")
	h = int(v[0])
	m = int(v[1])
	now = datetime.now()
	hn = now.hour+1 #GMT+2 sommartid! ändra till +1 för vintertid
	mn = now.minute
	if hn>h: #now > future, strange?  now= 23:45 future = 00:01
		h=h+24
	minDiff = (h*60+m)-(hn*60+mn)
	if minDiff > 99:
		minDiff = 99;
	
	if useInt:
		return minDiff
	else:
		return str(minDiff)+" min"
	

#specialname = re.compile('^(\d+\s+[\w\s]+,[\w\s]+.).+',flags=re.UNICODE)
specialname = re.compile('^(\d+\s+[\w\s]+,[\w\s]+\d+\smin)', flags=re.UNICODE)



def cleanMeta(ina, deps):
	n = []
	a = []
	for v in ina:
		v = v.strip()
		#print "tets"
		test = specialname.search(unicode(v,"utf-8"))
		if test != None:
			#print "specialmatch!"+str([v])
			#print "matches:"+test.group(1).encode("utf-8")+")"
			a.append(test.group(1).encode("utf-8"))
			#print "hej hej"
			continue
		if v.endswith('.'):
			v = v[:len(v)-1]
			
		if v.find(',')!= -1:
			la = v.split(',')
			for va in la:
				a.append(va.strip())
		elif v.find(' min. ')!=-1:
			la = v.split(' min. ')
			for va in la:
				if va.find(":") == -1:
					va = va.strip()
					if va.endswith('min'):
						a.append(va.strip())
					else:
						a.append(va.strip()+" min")
				else:
					a.append(va.strip())
		else:
			a.append(v)
	
	for val in a:
		val = val.replace("Ny tid","")
		val = val.replace(" ca ","")
		val = re.sub("\s\s+", " ", val)
		#print "parsing:("+val+")<br>"
		match = matchMin(val)
		if match.has_key('error'):
				min = 'nomatch'
		else:
			min = match['min']
		if min.find(':') != -1:
			min = timeToMin(min, False)
		st = match['line1']
		#while st[0].isdigit():
		#	st = st[1:]
		if min[0].isdigit() and not min[1].isdigit():
			min = "0"+min
		#logging.error("datad:"+str([st.]))
		st = st.decode('utf8','ignore').strip()
		if len(deps)>0:
			if st in deps:
				n.append(tuple([min,st]))
		else:
			n.append(tuple([min,st]))
	return n

def parseGenericDep(s):
	expr = "<tr class=[^>]*?><td[^>]*>([^<]*?)</td><td[^>]*?>([^<]*?)</td><td[^>]*?>[^<]*?</td><td style=\"width: 50px;\" align=\"right\">(.*?)</td></tr>";
	#expr = "<tr class=[^>]*?><td[^>]*>([^<]*?)</td><td[^>]*?>([^<]*?)</td><td align=\"right\">(.*?)</td></tr>";
	expr2 = "<tr class=[^>]*?><td[^>]*>([^<]*?)</td><td[^>]*?>([^<]*?)</td><td[^>]*?>(.*?)</td></tr>";
	m = re.findall(expr, s, flags=re.DOTALL)
	m2 = re.findall(expr2, s, flags=re.DOTALL)
	
	m = m + m2;
	
	sl = []
	for v in m:
		sl.append( v[0]+v[1]+v[2] )
		
	return sl	
	
def matchLines(s,deps):
	expr = "<div[^>]*>([^<]+?)</div>";
	m = re.findall(expr, s) + parseGenericDep(s)
	
	
	return cleanMeta(m,deps)

DEPCACHETIME = 60 #3600*24;
	
	
#add database storing av departures,

def compareToCache(map,sid):	
	
	#save departures in datastorage
	save = False
	mapping = PositionMapping.get_by_key_name(sid)
	if mapping is not None:
		for dep in map['allDep']:
			if not dep in mapping.departures:
				mapping.departures.append(dep)
				save = True
	if save:
		mapping.save()
				
	
	
	key = sid+"dep"
	data = memcache.get(key)
	if data is not None:
		for val in data['allDep']:
			if not val in map['allDep']:
				map['allDep'].append(val)
		memcache.set(key, map, DEPCACHETIME)
		return map
	else:
		#do it here
		if mapping is not None:				
			for dep in mapping.departures:
				if not dep in map['allDep']:
					map['allDep'].append(dep)
			
		
		memcache.add(key, map, DEPCACHETIME)
		return map



def getTrafficScale(tuples):
	if tuples[1][0]!='nomatch':
		m1 = tuples[0][0].split(" ")[0]	
		m2 = tuples[1][0].split(" ")[0]
		if m1 =='Nu':
			m1 =0;
		if m2 =='Nu':
			m2 =0;
		m1 = int(m1)
		m2 = int(m2)
		scale =abs(m1-m2)
		if( scale < 3):
			scale = 3;
		return scale;
	else:
		return None

def buildLineMapFromTuple(tuples):
	res ={}
	if len(tuples)==0:
		return returnNoInfoError()
	min = tuples[0][0];
	if min=='nomatch':
		return returnNoInfoError()
	if min.startswith('0'):
		min = min[1:]
	res ={'line1':tuples[0][1], 'min':min}
	line2 =''
	c= 0
	if len(tuples) > 1:
		scale = getTrafficScale(tuples)
		if scale is not None:
			res['scale'] = scale
		for tuple in tuples[1:]:
			min = tuple[0]
			if min=='nomatch':
				continue
			if min.startswith('0'):
				min = min[1:]
			line2 = line2+"     "+tuple[1]+" "+min
			c=c+1
			if c>5:
				break
		res['line2']=line2.strip()
	return res

