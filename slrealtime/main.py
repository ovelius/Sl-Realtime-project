# -*- coding: utf-8 -*-
from google.appengine.ext import webapp
from google.appengine.ext.webapp import util
from google.appengine.api.urlfetch import fetch
from google.appengine.api import urlfetch
from django.utils import simplejson as json
from google.appengine.api import memcache
from google.appengine.api.urlfetch import DownloadError
from google.appengine.api import mail
from google.appengine.ext.webapp import template

import contentExtractors
import customExtractors
import vallingBy
import time
import sys, traceback
from wsgiref.headers import Headers
import re
import logging
import dataload
import apimsg

DEBUG =  False
CACHETIME = 30
SOONSTALETIME = 15
BUS = 0;
METRO = 1;
TRAIN = 2;

URL = 'http://mobilrt.sl.se/?tt=BUS|METRO|TRAIN|TRAM&ls=&SiteId='
URL_TRAIN = 'http://mobilrt.sl.se/?tt=TRAIN|TRAM&ls=&SiteId='


SUBWAYS={'10 ':True, '11 ':True, 
	 '13 ':True, '14 ':True, 
	 '17 ':True, '18 ':True, '19 ':True}
	 
TRAMS={'22 ':True, '27 ':True, '28 ':True, '29 ':True}

current_rpc = None
current_sid = None

lastEmail = 0
EMAILTIME = 1024



def getURL(sid,ttype,extra=''):
	return URL+sid+extra
	#if ttype=='2':
	#	return URL_TRAIN+sid+extra
	#else:
	#	return URL+sid+extra
	
def getKey(sid, ttype,urlextra=''):
	return sid+urlextra
	#if ttype=='2':
	#	return sid+ttype+urlextra
	#else:
	#	return sid+urlextra

def setCache(sid, ttype, urlextra,content):
	dataAge = time.time()	
	cacheKey = getKey(sid, ttype, urlextra)
	cacheKeyNoExtra = getKey(sid, ttype, '')
	#always set the cache
	memcache.set_multi({'_time':dataAge, '_data':content},key_prefix=cacheKey,  time=CACHETIME)
	
	if urlextra != '':
		mcache = memcache.get_multi(['_time', '_data'], key_prefix=cacheKeyNoExtra)
		if not mcache.has_key('_data'):
			#set additional cache
			memcache.set_multi({'_time':dataAge, '_data':content,'_extra':urlextra},key_prefix=cacheKeyNoExtra,  time=CACHETIME)
			
		
def getContent(sid, ttype,urlextra=''):
	content = None
	dataAge = time.time()
	cacheKey = getKey(sid, ttype, urlextra)
	mcache = memcache.get_multi(['_time', '_data','_extra'], key_prefix=cacheKey)
	if not mcache.has_key('_data') or (mcache.has_key('_extra') and ttype=='0' and urlextra ==''):
		url = getURL(sid,ttype,urlextra)
		content = dataload.fetchData(url)
		
	
		if content is not None:
			setCache(sid, ttype, urlextra,content)
	else:
		dataAge = mcache['_time']
		content = mcache['_data']
	if content is None:
		return None
	else:
	
		
		return [content, dataAge ]

def slError():
	return {'dataAge':'67','min':'','line1':'Kan inte ladda från SL','line2':'SL returnernade ett fel när realtidsdata skulle hämtas. Försöker igen senare.'}
		
		
class MainHandler(webapp.RequestHandler):
    def setJSONResponse(self):
		del self.response.headers['Content-type'];
		self.response.headers['Content-type'] ='application/json; charset=utf-8'   

    def customMatch(self):
	apiv = self.request.get('a')
	if apiv == '':
		apiv = 0
	else:
		apiv = int(apiv)

	size = self.request.get('sm')

	if size == '':			
		size = 0
	else:
		size = int(size)

	sid= self.request.get('sid')
	customExtractors.checkPosition(sid)
	dep = []
	busDep = []
	p = 1
	hasDep = False

	
	while self.request.get('d'+str(p)) != '':
		hasDep = True
		dp = self.request.get('d'+str(p))
		dep.append(dp)
		hasTrains = True
		hasOther = True
		if not SUBWAYS.has_key(dp[0:3]) and not TRAMS.has_key(dp[0:3]) and dp[0].isdigit():
			lline = dp.find(' ')
			busDep.append( dp[0:lline].encode('utf8'))
		p=p+1;

	

	urlextra = ''
	if len(busDep)  > 0:
		urlextra = ",".join([str(x) for x in busDep]) 
		urlextra = '&ls='+urlextra

	urlextra=urlextra.decode('utf8');

	content = getContent(sid, None,urlextra);

	if content is None:
		data = slError()
		self.setJSONResponse()		
		self.response.out.write(  json.dumps(data,ensure_ascii=False))
		return
	
	items = customExtractors.matchLines(content[0],dep)
	
	
	dataAge = time.time()-content[1]
	
	
	if hasDep:
		items.sort()
		map = customExtractors.buildLineMapFromTuple(items)
		map['dataAge'] = dataAge
		apimsg.filterData(map, size,sid,-1)
		apimsg.checkApiVersion(self.request,map, apiv)
		self.setJSONResponse()		
		self.response.out.write(  json.dumps(map,ensure_ascii=False))
	else:
		a = []
		for item in items:
			if item[0]!='nomatch':
					a.append(item[1])
		a = list(set(a))
		data ={'allDep':a}
		data['name']= customExtractors.getStationName(content[0])
		data['nameSplit'] = customExtractors.splitStationName(data['name'])
		customExtractors.getStationPosition(data,sid)
		data = customExtractors.compareToCache(data,sid)
		
		data['allDep'].sort()
		
		self.setJSONResponse()
		self.response.out.write(  json.dumps(data,ensure_ascii=False))
	return
	
	
    def getLines(self):
	sid= self.request.get('sid')
	ttype = self.request.get('t')
	

	cacheKey = getKey(sid, ttype)
	mcache = memcache.get_multi(['_time', '_data'], key_prefix=cacheKey)
	if not mcache.has_key('_data'):
		url = getURL(sid,ttype)
		content = dataload.fetchData(url)
		if content is not None:
			dataAge = time.time()	
			memcache.set_multi({'_time':dataAge, '_data':content},key_prefix=cacheKey,  time=CACHETIME)
		else:
			data = {}
			data['busNames'] = ['Kunde inte hämta data från SL']
			data['pendelNames'] = ['Kunde inte hämta data från SL']
			data['subwayNames'] = ['Kunde inte hämta data från SL']
			self.setJSONResponse()
			self.response.out.write( json.dumps(data,ensure_ascii=False) )
			return
	else:
		content = mcache['_data']
	data = {}
	
	data['name'] = customExtractors.getStationName(content)
	data['nameSplit'] = customExtractors.splitStationName(data['name'])
	data['busNames'] = contentExtractors.parseBusName(content) 
	data['pendelNames'] = contentExtractors.parsePendelName(content) 
	data['subwayNames'] = contentExtractors.parseSubwayName(content) 


	data['subwayDirs'] = []
	for i in range(len(data['subwayNames'])):
		data['subwayDirs'].append(contentExtractors.parseSubwayDirs(content,i))
	
	data['pendelDirs'] = [contentExtractors.parsePendelDirs(content)] 
	customExtractors.getStationPosition(data,sid)
		
	#logging.error("data:"+str(data))
	self.setJSONResponse()
	self.response.out.write( json.dumps(data,ensure_ascii=False) )
		

    def sendDebugData(self):
		global lastEmail
		content = self.request.get('content')
		if content != '' and (time.time()-lastEmail > EMAILTIME):
			attach = [('content.txt',content)]	
			mail.send_mail(sender="erik.ovelius@gmail.com",
			to="erik.ovelius@gmail.com",
			subject="Client error",
			body="Attached is a client stackterace", attachments= attach)
			self.response.out.write( "OK" )
			lastEmail = time.time()

		
		
    def get(self):
		content =''
		if self.request.get('debug'):
			self.sendDebugData()
			return
			
		data = {"min": "", "url": "http://slrealtime.appspot.com/g/?key=agpzbHJlYWx0aW1lcg4LEgdNZXNzYWdlGOFdDA", "line2": "Sök efter sl realtid widget på market för ny bättre version!", "line1": "Ny cool version", "dataAge": 0.296945095062, "msg": "Du måste uppgradera!"}
		self.setJSONResponse()
		self.response.out.write(json.dumps(data,ensure_ascii=False) )
		return
		
		if self.request.get('c'):
			self.customMatch()
			return
		if self.request.get('stats'):
			self.response.out.write(str(memcache.get_stats()))
			return
		try:
			if self.request.get('names'):
				self.getLines()
				return

		
			
			sid= self.request.get('sid')
			ttype = self.request.get('t')
			tindex = self.request.get('i')
			dindex = self.request.get('d')
			apiv = self.request.get('a')

			size = self.request.get('sm')

			if size == '':			
				size = 0
			else:
				size = int(size)


			if apiv == '':
				apiv = 0
			else:
				apiv = int(apiv)
	
			if tindex == '':
				tindex = 0
			else:
				tindex = int(tindex)
			if dindex == '':
				dindex = 0
			else:
				dindex = int(dindex)
			cacheKey = getKey(sid, ttype)

		
			if sid != '':
				contentAll = getContent(sid, ttype)
				customExtractors.checkPosition(sid)
				
				data = {}	
				
				if contentAll is None:
					data = slError()
					self.setJSONResponse()
					self.response.out.write( json.dumps(data,ensure_ascii=False) )
					return
					
				content = contentAll[0]
			
				dataAge = time.time()	
				dataAge = dataAge- contentAll[1]
				 
				if ttype=='0':
					data = contentExtractors.parseBusLines(content,tindex) 
				elif ttype=='2':
					data = contentExtractors.parsePendelStations(content,dindex)
				else:
					if sid == '9103':
						data = vallingBy.parseSubway(content,tindex,dindex) 			
					else:
						data = contentExtractors.parseSubway(content,tindex,dindex) 			
						
				if not data.has_key('dataAge'):
					data['dataAge'] = dataAge

				
				apimsg.filterData(data,size,sid,ttype)				
				apimsg.checkApiVersion(self.request,data, apiv)	
				

				self.setJSONResponse()
				self.response.out.write(json.dumps(data,ensure_ascii=False) )
		except Exception,e:
			global lastEmail
			if  not DEBUG:
				if (time.time()-lastEmail > EMAILTIME):
					trace = traceback.format_exc()
					body = trace +"\n\n Params:"+str(self.request)
					attach = []
					if content is not None:
						attach = [('content.html',content)]	
					mail.send_mail(sender="erik.ovelius@gmail.com",
					to="erik.ovelius@gmail.com",
					subject="Internal server error",
					body=body, attachments= attach)
					lastEmail = time.time()
				self.setJSONResponse()
				data = 	{'min':'','line1':'Oops!','line2':'Något gick knas, men jag försöker snart igen! Jag har skickat ett mail till ett gäng intelligenta apor som kommer titta på problemet.','dataAge':'999.0'}
				self.response.out.write( json.dumps(data,ensure_ascii=False) )
			else:
				raise e
			
		
		


def main():
	
	template.register_template_library('filters.template_filters')
	application = webapp.WSGIApplication([('/', MainHandler)],debug=DEBUG)
	util.run_wsgi_app(application)


if __name__ == '__main__':
    main()
