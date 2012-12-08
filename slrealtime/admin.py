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
import apimsg
from google.appengine.ext.webapp import template
from msg import Message
from msg import PositionMapping
from msg import SmallBox, LargeBox
from google.appengine.api import memcache
from google.appengine.ext import db


DEBUG = True


class MsgHandler(webapp.RequestHandler):
	def post(self):
		if self.request.get('key')!='':
			msg = Message.get(self.request.get('key'))
		else:
			msg = Message()
		msg.longMessage=self.request.get("longMessage")
		msg.shortMessage=self.request.get("shortMessage")
		msg.url=self.request.get("url")
		msg.apiVersion=int(self.request.get("apiVersion"))
		msg.put()
		self.redirect("./")

	def get(self):
		if self.request.get('setForced')!='':
			msg = Message.get(self.request.get('key'))
			msg.msgForced = bool(self.request.get('setForced')=='True')
			self.response.out.write(str(msg.save()))
			return
			
		if self.request.get('key')!='':
			msg = Message.get(self.request.get('key'))
			path = os.path.join(os.path.dirname(__file__), './admin/message/edit.html')
			self.response.out.write(template.render(path, {'msg':msg}))			
		else:
			mstats = memcache.get_stats()
			mdata = mstats['byte_hits'] /1024;
			hitrate = mstats['hits']*100 / (mstats['hits'] + mstats['misses']+0.1)
			msgs = Message.all()
			apiCount = apimsg.getApiCount()
			path = os.path.join(os.path.dirname(__file__), './admin/message/create.html')
			self.response.out.write(template.render(path, {'messages':msgs,'apistats':apiCount,'hitrate':hitrate, 'mdata':mdata}))
			self.response.out.write("hello message world");
	
	

class MainHandler(webapp.RequestHandler):
	def post(self):
		self.response.out.write("hello admin POST world");

	def get(self):
		result = 'no operation'
		if self.request.get('clearCache')!='':
			result = memcache.flush_all()
		self.response.out.write("hello admin world, resultcode: "+str(result));
	
class PositionHandler(webapp.RequestHandler):
	def setJSONResponse(self):
		del self.response.headers['Content-type'];
		self.response.headers['Content-type'] ='application/json; charset=utf-8'   


	def get(self):
		
	
		if self.request.get('create')!='':
			sid = self.request.get('sid')
			point = db.GeoPt(self.request.get('lat'), self.request.get('lng'))
			mapping = PositionMapping(key_name=sid,name=self.request.get('name'),location=point,sid=sid)
			if mapping.put()!='':
				self.response.out.write("OK");
			return
			
		if self.request.get('fetchDep')!='':
			sid = self.request.get('fetchDep')
			mapping = PositionMapping.get_by_key_name(sid)
			self.setJSONResponse()		
			self.response.out.write(  json.dumps(mapping.departures,ensure_ascii=False))
			return
		
		if self.request.get('smallBoxKey') != '':
			box = SmallBox.get(self.request.get('smallBoxKey'))
			pos = box.box.split("|")
			src = 'http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue%7Clabel:S%7C'+pos[0]+','+pos[1]+'&markers=color:blue%7Clabel:S2%7C'+pos[2]+','+pos[3]+'&sensor=false'
			self.response.out.write( "<img src='"+src+"'>")
			return
		if self.request.get('largeBoxKey') != '':
			box = LargeBox.get(self.request.get('largeBoxKey'))
			pos = box.box.split("|")
			src = 'http://maps.google.com/maps/api/staticmap?zoom=14&size=512x512&maptype=roadmap&markers=color:blue%7Clabel:S%7C'+pos[0]+','+pos[1]+'&markers=color:blue%7Clabel:S2%7C'+pos[2]+','+pos[3]+'&sensor=false'
			self.response.out.write( "<img src='"+src+"'>")
			return
				
				
		
		
		offs = 0
		if self.request.get('offset')!='':
			offs = int(self.request.get('offset'))
		
		
		msgs = PositionMapping.all().fetch(limit=100,offset=offs)
		offs = offs + 100
		
		path = os.path.join(os.path.dirname(__file__), './admin/position/list.html')
		self.response.out.write(template.render(path, {'offset':offs,'positions':msgs,'count':len(msgs)}))	
	
		
				
		


def main():
    application = webapp.WSGIApplication([('/admin/', MainHandler),('/admin/message/', MsgHandler),('/admin/position/', PositionHandler)],debug=DEBUG)
    util.run_wsgi_app(application)


if __name__ == '__main__':
    main()
