# -*- coding: utf-8 -*-
from google.appengine.ext import webapp
from google.appengine.ext.webapp import util
from google.appengine.api.urlfetch import fetch
from google.appengine.api import urlfetch
from django.utils import simplejson as json
from google.appengine.api import memcache
from google.appengine.api.urlfetch import DownloadError
from google.appengine.api import mail
import os
import re
import apimsg
import dataload
from google.appengine.ext.webapp import template
from msg import Message
from google.appengine.api import urlfetch
from msg import PositionMapping
import urllib
from google.appengine.ext import db
from dataload import fetchDataNoCheck
from django.utils import simplejson as json
from travelExtractor import getPosition

import travelExtractor

from posCalc import getSmallBoxes, getLargeBoxes,findStationsFromPos


DEBUG = True
SURL = "http://sl.se/UI/Additions/GetHafasSuggestions.ashx?tpl=suggest2json&REQ0JourneyStopsS0A=7&REQ0JourneyStopsB=12&js=true&&REQ0JourneyStopsS0G="

#A=1@O=Gullmarsplan (Stockholm)@X=18081199@Y=59298412@U=74@L=300109189@B=1@p=1301062500@
def getSid(content):
	expr="@L=30010(\d\d\d\d)@"
	m = re.search(expr, content,re.UNICODE)
	if m is None:
		return None
	else:
		return m.group(1)

SEARCHCACHETIME=60*60*24*14;		
		
def returnPositionError():
	return {'min':'','line1':u'Ingen hallplats nara','line2':u'Hittade ingen hallplats i narheten. Vet du att det finns det en? Rapportera problemet!','error':u'noinfo','dataAge':'67'}

		
class MainHandler(webapp.RequestHandler):
	def setJSONResponse(self):
		del self.response.headers['Content-type'];
		self.response.headers['Content-type'] ='application/json; charset=utf-8'   
		
	def get(self):
		if self.request.get('create')!='':
			sid = self.request.get('sid')
			mapping = PositionMapping.get_by_key_name(sid)
			if mapping is None:
				point = db.GeoPt(self.request.get('lat'), self.request.get('lng'))
				mapping = PositionMapping(key_name=sid,name=self.request.get('name'),location=point,sid=sid)
				if mapping.put()!='':
					self.response.out.write("OK");
			else:
				self.response.out.write("Exists");
			return
		
		#make expremely complex query 
		if self.request.get('sid')!='':
			self.setJSONResponse()	
			lat = self.request.get('lat')
			lng = self.request.get('lng')

			stops = findStationsFromPos(lat, lng)
			if len(stops) == 0:
				self.response.out.write(  json.dumps(returnPositionError(),ensure_ascii=False))
				return 
			
			#self.response.out.write(  json.dumps(stops,ensure_ascii=False))
			
			#travel = travelExtractor.getTravelList(stops[0]['sid'],self.request.get('sid'))
			
			#fromSid = getPosition(stops[0]['sid'])
			#toSid = getPosition(self.request.get('sid'))
			
			#'line1':travel[0][1][0],
			
			
			data = { 'min':'.' ,'dataAge':'0','line1':stops[0]['name']+"("+str(stops[0]['realDistance'])+")" }
			
			stops.pop(0)
			
			line2 = ''
			for stop in stops:
				line2 += stop['name']+"("+str(stop['realDistance'])+"), "
			data['line2'] = line2
			
			#data = {'dataAge':'0', 'infoText':fromSid.getShortName()+'('+str(stops[0]['realDistance'])+'m) till '+toSid.getShortName() ,  'line1':travel[0][2].decode('latin-1'), 'line2':travel[0][1][0].decode('latin-1'), 'min':travel[0][0]}
			#travel[0][2][0].decode('latin-1')
			self.response.out.write(  json.dumps(data,ensure_ascii=False))

			return
		
		if self.request.get('lat')!='':
			zoom = 14
			if( self.request.get('small')!='' ):
				box = getSmallBoxes( self.request.get('lat'), self.request.get('lng'))
			else:
				box = getLargeBoxes( self.request.get('lat'), self.request.get('lng'))
				zoom = 14
			
			box2 = box['2']
			box3 = box['3']
			box4 = box['4']
			box = box['1']
			orig = 'markers=color:red%7Clabel:S%7C'+self.request.get('lat')+','+self.request.get('lng')+'&'
			box2src = 'markers=color:green%7Clabel:A%7C'+str(box2['lat1'])+','+str(box2['lng1'])+'&markers=color:green%7Clabel:A%7C'+str(box2['lat2'])+','+str(box2['lng2'])+'&'
			box3src = 'markers=color:yellow%7Clabel:A%7C'+str(box3['lat1'])+','+str(box3['lng1'])+'&markers=color:yellow%7Clabel:A%7C'+str(box3['lat2'])+','+str(box3['lng2'])+'&'	
			box4src = 'markers=color:cyan%7Clabel:C%7C'+str(box4['lat1'])+','+str(box4['lng1'])+'&markers=color:cyan%7Clabel:C%7C'+str(box4['lat2'])+','+str(box4['lng2'])+'&'	
			src = 'http://maps.google.com/maps/api/staticmap?zoom='+str(zoom)+'&size=512x512&maptype=roadmap&'+box4src+box2src+box3src+'markers=color:blue%7Clabel:S%7C'+str(box['lat1'])+','+str(box['lng1'])+'&'+orig+'markers=color:blue%7Clabel:S2%7C'+str(box['lat2'])+','+str(box['lng2'])+'&sensor=false'

			self.response.out.write("<html><img src='"+src+"'></html>");
			return
			
			
			
		
		if self.request.get('q')!='':			
			q =self.request.get('q').encode("utf-8")
			q= urllib.quote(q)
			results = memcache.get("search"+q)
			if results is None:
				url=SURL+q+"?"
				content =fetchDataNoCheck(url)
				content = content[8:len(content)-22];
				obj = json.loads( content)
				results =[]
				for suggest in obj["suggestions"]:
					data = {}
					data['name']=suggest["value"]
					data['sid']=getSid(suggest["id"])
					data['type']=suggest["type"]
					if data['sid'] is not None:
						results.append(data)
				memcache.add("search"+q, results, SEARCHCACHETIME)
					
			self.setJSONResponse()		
			self.response.out.write(  json.dumps(results,ensure_ascii=False))
		

	def post(self):
		return;
		
		
		


def main():
    application = webapp.WSGIApplication([('/pos/', MainHandler)],debug=DEBUG)
    util.run_wsgi_app(application)


if __name__ == '__main__':
    main()
