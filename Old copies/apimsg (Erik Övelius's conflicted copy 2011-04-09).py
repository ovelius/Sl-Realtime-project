# -*- coding: utf-8 -*-
import logging

#from time import strftime
#strftime("%Y-%m-%d %H:%M:%S")

def checkApiVersion(data, apiv):

	if not data.has_key('line2'):
		data['line2']=''

	if len(data['line1']) > 23:
		data['line1'] = data['line1'][:23]

	if apiv > 1:
		data['msg']= 'Konfigurera dagtid!'		
	elif apiv == 1:
		data['msg']= 'NU! bit.ly/slrealtime'
	else:
		#logging.error("No api version, sending error!")
		data['line2']= 'Uppdatera! Se bit.ly/slrealtime'
	return

