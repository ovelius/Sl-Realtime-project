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
import dataload
from google.appengine.ext.webapp import template
from msg import Message


DEBUG = True




class MainHandler(webapp.RequestHandler):
	def post(self):
		self.response.out.write("hello göteborg world!");

	def get(self):
		if self.request.get('key')!='':
			msg = Message.get(self.request.get('key'))
		if msg is None:
			self.response.out.write("Bad modjo harry.");
		else:
			msg.openCount = msg.openCount +1;
			msg.save();
			self.redirect(msg.url)
			
	
		
		


def main():
    application = webapp.WSGIApplication([('/g/', MainHandler)],debug=DEBUG)
    util.run_wsgi_app(application)


if __name__ == '__main__':
    main()
