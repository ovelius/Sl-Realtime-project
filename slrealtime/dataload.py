### dataload.py
from google.appengine.api.urlfetch import DownloadError
from google.appengine.runtime import DeadlineExceededError
from google.appengine.api.urlfetch import fetch
from google.appengine.api import urlfetch
import contentExtractors
import logging

rpcCache = {}

def backgroundFetch(url, deadline):
	global rpcCache
	reused = False
	if rpcCache.has_key(url):
		rpc = rpcCache[url]
		reused = True
		logging.error("reusing rpc context!")
	else:
		rpc = urlfetch.create_rpc(deadline=deadline)
	if not reused:
		urlfetch.make_fetch_call(rpc, url)
		rpcCache[url]=rpc 
	content = None
	try:
		res = rpc.get_result()
		content = res.content
	except DownloadError,DeadlineExceededError: 
		logging.error("Download error uccured with url "+url)
		
	del rpcCache[url]
	return content

	
def fetchDataNoCheck(url):
	err = False
	result = backgroundFetch(url,10)
	if result is None:
		err = True
		result= backgroundFetch(url,8)
	if result is None:
		result= backgroundFetch(url,8)

	if result is not None:
		if err:
			logging.error("Download error recovered!"+url)
		return result
	else:
		return None
		

def fetchData(url):
	err = False
	result = backgroundFetch(url,10)
	if result is None or not contentExtractors.sanityCheck(result):
		err = True
		result= backgroundFetch(url,8)
	if result is None or not contentExtractors.sanityCheck(result):
		result= backgroundFetch(url,8)

	if result is not None and contentExtractors.sanityCheck(result):
		if err:
			logging.error("Download error recovered!"+url)
		return result
	else:
		return None
		
		
	
