# -*- coding: utf-8 -*-
import re
from google.appengine.api import memcache
from dataload import fetchDataNoCheck
from msg import PositionMapping

tlist = re.compile('<ul id="resultList">(.*?)</ul>',flags=re.DOTALL|re.UNICODE)
tlistitem = re.compile('<li>(.*?<ol class="hafasDetailTable">.*?)</ol>.*?</li>',flags=re.DOTALL|re.UNICODE)

connection = re.compile('<div class="connectionContent">(.*?)</div>',flags=re.DOTALL|re.UNICODE)


travel = re.compile('<a[^>]*>(.*?)<br>.*?</a>',flags=re.DOTALL|re.UNICODE)


line = re.compile('(?:linje|buss)\s(\d+)',flags=re.UNICODE)
to = re.compile('\nmot\s([\w\s]+)\.\n',flags=re.UNICODE)

getOff = re.compile('Kliv av vid\n[\w\s]+\.\n', flags=re.UNICODE)

startTime = re.compile('^\s?(\d\d:\d\d).*(\d\d:\d\d)\.?\s?',flags=re.DOTALL|re.UNICODE)

#<a[^>]*>(.*?)<br>.*?</a>

POSCACHETIME=60*60*24*14;

from customExtractors import timeToMin

def getPosition(sid):	
	mapping = memcache.get("pos"+sid)
	if mapping is None:
		mapping = PositionMapping.get_by_key_name(sid)
		if mapping is None:
			return None
		memcache.add("pos"+sid, mapping, POSCACHETIME)
	return mapping

	
def getTravelData( s ):
	toDir = to.search( s )
	lineS = line.search( s )
	getO = getOff.search(s)	
	depData = ''
	if toDir is not None:
		depData = toDir.group(1)
	if lineS is not None:
		depData = lineS.group(1)+' '+depData
	return depData

	
	
def getTravelList(fromSid, toSid):
	data = memcache.get("_travel"+fromSid+"_"+toSid)
	setCache = False
	if data is None:
		data =fetchDataNoCheck("http://reseplanerare.sl.se/bin/query.exe/sn?S="+fromSid+"&Z="+toSid+"&start=1")
		setCache = True
	
	list = tlist.findall(data)[0]
	
	connections = []
	
	#return tlistitem.findall(list)[0]
	i = 0
	
	for v in tlistitem.findall(list):
		head = travel.search(v).group(1)
		time = startTime.search(head)
		
		min = timeToMin(time.group(1), True)
		
		cn = connection.findall(v)
		toDir = to.search( cn[0] )
		lineS = line.search( cn[0] )
		
		depData = getTravelData(cn[0])
		if toDir is not None:
			depData = toDir.group(1)
		if lineS is not None:
			depData = lineS.group(1)+' '+depData
		
		if( min > 0):
			connections.append( ( min, cn, depData, time.group(2) ) )
		i = i +1

	if setCache:
		memcache.add("_travel"+fromSid+"_"+toSid, data, connections[len(connections)-1][0]*60)

		
	return connections 
		
#def preParseSubway(s):
#	m = p0.findall( s)

