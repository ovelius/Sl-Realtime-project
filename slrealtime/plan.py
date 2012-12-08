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
import urllib


DEBUG = True
URL='http://reseplanerare.sl.se/bin/query.exe/sn?sl=1&REQ0JourneyStopsS0A=&REQ0JourneyStopsZ0A=&REQ0JourneyStopsSID=&REQ0JourneyStopsZID=&start=1'

def getFormTarget(content):
	expr="<li class=\"displayJourneyPart\">.+<div class=\"connectionContent\">([^<]+)</div>.+<div class=\"connectionContent\">([^<]+)</div>.+</li>"
	m = re.findall(expr, content,re.UNICODE|re.DOTALL)
	return m;

	#<div class=\"connectionContent\">([^<]+)</div>.*?
#<li class="displayJourneyPart">

class MainHandler(webapp.RequestHandler):
	def get(self):
		f = self.request.get('f').replace(" ","%20") #"Slussen%20(Stockholm)"#
		t = self.request.get('t').replace(" ","%20") #"Kista%20(Stockholm)"#self.request.get('t')
		url = URL + "&S="+f+"&Z="+t
		result = urlfetch.fetch(url)
		data = getFormTarget(result.content)
		if result.status_code == 200:
			for v in data:
				self.response.out.write(str(v)+"<br>")
		
	def post(self):
		data = dataload.fetchDataNoCheck("http://vasttrafik.se/External_Services/NextTrip.asmx/GetForecast?identifier=35b9ec1d-242d-4a5b-8aa9-a0e9415cf000&stopId=00004790")
		self.response.out.write("hello göteborg world!"+data);
	
		
		


def main():
    application = webapp.WSGIApplication([('/plan/', MainHandler)],debug=DEBUG)
    util.run_wsgi_app(application)


if __name__ == '__main__':
    main()
