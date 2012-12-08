### dataload.py
from google.appengine.api.urlfetch import DownloadError
from google.appengine.api.urlfetch import fetch
from google.appengine.api import urlfetch
import contentExtractors
import logging

rpcCache = {}

def backgroundFetch(url):
	global rpcCache
	reused = False
	if rpcCache.has_key(url):
		rpc = rpcCache[url]
		reused = True
		logging.error("reusing rpc context!")
	else:
		rpc = urlfetch.create_rpc(deadline=20)
	if not reused:
		urlfetch.make_fetch_call(rpc, url)
		rpcCache[url]=rpc 
	content = None
	try:
		res = rpc.get_result()
		content = res.content
	except DownloadError:
		logging.error("Download error uccured with url "+url)
		
	del rpcCache[url]
	return content

	

def fetchData(url):
	tries = 2
	result = backgroundFetch(url)
	while result is None or not contentExtractors.sanityCheck(result):
		if tries <0:
			break
		result= backgroundFetch(url)
		tries=tries-1
	if tries < 0:
		return None
	if tries < 2:
		logging.error("Download error recovered!"+url)
	return result
		
		
	
counter = 0
def increment():
    global counter
    counter += 1
    return counter
