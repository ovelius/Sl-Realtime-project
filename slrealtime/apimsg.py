# -*- coding: utf-8 -*-
import logging
import re
from google.appengine.api import memcache
from msg import Message
from google.appengine.ext import db
#from time import strftime
#strftime("%Y-%m-%d %H:%M:%S")

#jag fattar inte varför detta funkar.
pat_linenr = re.compile(r"(^|\s)\d+\w?\s+([^m])")

NEGATIVECACHETIME = 5



def getKey(sid, ttype):
	if ttype=='2':
		return sid+ttype
	else:
		return sid

def filterData(data, size, sid, ttype):
	if data.has_key('error') and data['error']=='noinfo':
		key = getKey(sid,ttype)		
		mcache = memcache.get_multi(['_time', '_data','_negative'], key_prefix=key)
		if mcache.has_key('_time') and mcache.has_key('_data') and not mcache.has_key('_negative'): 
			v = memcache.set_multi({'_time':mcache['_time'], '_data':mcache['_data'],'_negative':'1'},key_prefix=key,time=NEGATIVECACHETIME)
			

	if not data.has_key('line2'):
		data['line2']=''

	if size == 0:
		if len(data['line1']) > 22:
			data['line1'] = data['line1'][:22]
	elif size >= 1:
		line1 = data['line1']
		line2 = data['line2']
		line1=pat_linenr.sub("\g<2>",line1).strip()
		line2=pat_linenr.sub("\g<2>", line2)
		line2=re.sub("\s+"," ", line2)
		if data.has_key("min"):
			data['min'] = data['min'].replace(' min', 'm')
		line2=  line2.replace(' min', 'm')		
		data['line2'] = line2		
		data['line1'] = line1
		if len(data['line1']) > 14:
			data['line1'] = data['line1'][:14]
	return 

MSGCACHETIME = 600

def getMessage(apiv):
	key = "msg&a"+str(apiv)
	message = None	
	message = memcache.get(key)
	if message is None:
		q = db.GqlQuery("SELECT * FROM Message WHERE apiVersion = :1 ", apiv)
		msg = q.fetch(1)
		if( len(msg) > 0 ):
			message = msg[0]
			memcache.add(key,message,MSGCACHETIME)	
	return message

apiCount = {}
def getApiCount():
	global apiCount
	return apiCount

def checkApiVersion(request,data, apiv):

	akey = str(apiv)
	global apiCount

	message =  getMessage(apiv)
	
	if apiCount.has_key(akey):
		apiCount[akey] = apiCount[akey]+1
	else:
		apiCount[akey] =1


	if message is not None:
		data['msg'] = message.longMessage
		if message.msgForced:
			data['forceUpdate'] = 'yes'
		
		if message.url is not None and message.url !='':
			url = request.url
			url = url[:url.index("?")]
			data['url'] = url + "g/?key=" + str(message.key())
		
	else:
		data['msg']= 'Ny version! Se Market!'

		
	return

