# -*- coding: utf-8 -*-
from google.appengine.ext import webapp
from google.appengine.ext.webapp import util
from google.appengine.api.urlfetch import fetch
from google.appengine.api import urlfetch
from django.utils import simplejson as json
from google.appengine.api import memcache
from google.appengine.api.urlfetch import DownloadError
from google.appengine.api import mail
import contentExtractors
import customExtractors
import time
import sys, traceback
from wsgiref.headers import Headers
import re
import logging
import dataload
import apimsg

DEBUG = False
CACHETIME = 25
SOONSTALETIME = 15
BUS = 0;
METRO = 1;
TRAIN = 2;

URL = 'http://mobilrt.sl.se/?tt=BUS|METRO&ls=&SiteId='
URL_TRAIN = 'http://mobilrt.sl.se/?tt=TRAIN|TRAM&ls=&SiteId='


current_rpc = None
current_sid = None

lastEmail = 0




def fetchData(url):
	try:
		result = fetch(url,deadline=20)
	except DownloadError: 
		result= fetch(url,deadline=20)
	dataOK = contentExtractors.sanityCheck(result.content)
	if not dataOK:
		logging.error("data not ok, retry!")
		try:
			result = fetch(url,deadline=20)
		except DownloadError: 
			result= fetch(url,deadline=20)
		dataOK = contentExtractors.sanityCheck(result.content)
	if not dataOK:
		return None
	return result
		
		





def getURL(sid,ttype):
	if ttype=='2':
		return URL_TRAIN+sid
	else:
		return URL+sid
	
def getKey(sid, ttype):
	if ttype=='2':
		return sid+ttype
	else:
		return sid

def getContent(sid, ttype):
	content = None
	cacheKey = getKey(sid, ttype)
	mcache = memcache.get_multi(['_time', '_data'], key_prefix=cacheKey)
	if not mcache.has_key('_data'):
		url = getURL(sid,ttype)
		content = dataload.fetchData(url)
		if content is not None:
			dataAge = time.time()	
			memcache.set_multi({'_time':dataAge, '_data':content},key_prefix=cacheKey,  time=CACHETIME)
	else:
		dataAge = mcache['_time']
		content = mcache['_data']
	return [content, dataAge ]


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

	sid= self.request.get('sid')
	dep = []
	p = 1
	hasDep = False
	while self.request.get('d'+str(p)) != '':
		hasDep = True
		dep.append(self.request.get('d'+str(p)))
		p=p+1;
	content = getContent(sid, None);
	content2 = getContent(sid, '2');
	items = customExtractors.matchLines(content[0],dep)
	items2 = customExtractors.matchLines(content2[0],dep)
	items = items+items2
	
	
	if content[1] < content2[1]:
		dataAge = time.time()-content[1]
	else:
		dataAge = time.time()-content2[1]
	
	if hasDep:
		items.sort()
		map = customExtractors.buildLineMapFromTuple(items)
		map['dataAge'] = dataAge
		apimsg.checkApiVersion(map, apiv)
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
			data['busNames'] = ['Kunde inte hämta data från SL']
			data['pendelNames'] = ['Kunde inte hämta data från SL']
			data['subwayNames'] = ['Kunde inte hämta data från SL']
			self.setJSONResponse()
			self.response.out.write( json.dumps(data,ensure_ascii=False) )
			return
	else:
		content = mcache['_data']
	data = {}
	data['busNames'] = contentExtractors.parseBusName(content) 
	data['pendelNames'] = contentExtractors.parsePendelName(content) 
	data['subwayNames'] = contentExtractors.parseSubwayName(content) 

	data['subwayDirs'] = []
	for i in range(len(data['subwayNames'])):
		data['subwayDirs'].append(contentExtractors.parseSubwayDirs(content,i))
	
	data['pendelDirs'] = [contentExtractors.parsePendelDirs(content)] 
	self.setJSONResponse()
	self.response.out.write( json.dumps(data,ensure_ascii=False) )
		

    def sendDebugData(self):
		global lastEmail
		content = self.request.get('content')
		if content != '' and (time.time()-lastEmail > 360):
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
				mcache = memcache.get_multi(['_time', '_data'], key_prefix=cacheKey)
				if not mcache.has_key('_data'):
					url = getURL(sid,ttype)
					content = dataload.fetchData(url)
					if content is not None:
						dataAge = time.time()	
						memcache.set_multi({'_time':dataAge, '_data':content},key_prefix=cacheKey,  time=CACHETIME)
						dataAge = 0
					else:
						data = {'dataAge':'999','min':'','line1':'Ingen information','line2':'SL returnernade ett fel när realtidsdata skulle hämtas. Försök igen senare.'}
						self.setJSONResponse()
						self.response.out.write( json.dumps(data,ensure_ascii=False) )
						return
				else:
					dataAge = time.time()	
					content = mcache['_data']
					dataAge = dataAge- mcache['_time']
				
				data = {}			
				if ttype=='0':
					data = contentExtractors.parseBusLines(content,tindex) 
				elif ttype=='2':
					data = contentExtractors.parsePendelStations(content,dindex)
				else:
					data = contentExtractors.parseSubway(content,tindex,dindex) 			
				data['dataAge'] = dataAge
				apimsg.checkApiVersion(data, apiv)
				self.setJSONResponse()
				self.response.out.write( json.dumps(data,ensure_ascii=False) )
		except Exception,e:
			global lastEmail
			if  not DEBUG:
				if (time.time()-lastEmail > 360):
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
    application = webapp.WSGIApplication([('/', MainHandler)],
                                         debug=DEBUG)
    util.run_wsgi_app(application)


if __name__ == '__main__':
    main()
