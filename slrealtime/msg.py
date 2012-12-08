import datetime
import sys
from google.appengine.ext import db
from google.appengine.api import users

class Message(db.Model):
	longMessage = db.StringProperty(required=True,default=' ')
	shortMessage = db.StringProperty(required=True,default=' ')
	apiVersion = db.IntegerProperty(required=True,default=0)
	
	openCount = db.IntegerProperty(required=True,default=0)
	
	location = db.GeoPtProperty(required=False)
	url = db.StringProperty(required=False)

	startShow= db.TimeProperty(required=False)
	stopShow= db.TimeProperty(required=False)

	msgForced = db.BooleanProperty(required=True,default=False)
	msgEnabled = db.BooleanProperty(required=False,default=True)

	
class SmallBox(db.Model):
	box = db.StringProperty(required=True)
	def __str__(self):
		return self.box
		

class LargeBox(db.Model):
	box = db.StringProperty(required=True)
	def __str__(self):
		return self.box

	



class PositionMapping(db.Model):
	name = db.StringProperty(required=True)
	sid = db.StringProperty(required=True)
	location = db.GeoPtProperty(required=True)
	departures = db.StringListProperty(default=None)

	hasTrains = db.BooleanProperty(default=False)
	hasSubway = db.BooleanProperty(default=False)
	hasBusses = db.BooleanProperty(default=False)
	
	
	smallbox = db.ReferenceProperty(SmallBox,collection_name='stops')
	largebox = db.ReferenceProperty(LargeBox,collection_name='stopsLarge')
	
	def __str__(self):
		return self.name
		
	def getShortName(self):
		i = self.name.index('(')
		return self.name[:i]

	
	

