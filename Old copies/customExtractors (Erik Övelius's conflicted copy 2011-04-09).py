# -*- coding: utf-8 -*-
import re
from datetime import datetime
from contentExtractors import matchMin
from contentExtractors import returnNoInfoError

	
def getStationName(content):
	expr="<div id=\"ctl00_FormRegion_MainRegion_ctl00_ResultHolder\"><div><b>([^<]+?)</b><br />"
	m = re.findall(expr, content,re.UNICODE)
	return m[0].decode('utf-8').strip();
	

def timeToMin(time):
	v = time.split(":")
	h = int(v[0])
	m = int(v[1])
	now = datetime.now()
	hn = now.hour+1 #GMT+1
	mn = now.minute
	if hn>h: #now > future, strange?  now= 23:45 future = 00:01
		h=h+24
	minDiff = (h*60+m)-(hn*60+mn)
	if minDiff > 99:
		minDiff = 99;
	return str(minDiff)+" min"
	
	

def cleanMeta(ina, deps):
	n = []
	a = []
	for v in ina:
		v = v.strip()
		if v.endswith('.'):
			v = v[:len(v)-1]
			
		if v.find(',')!= -1:
			la = v.split(',')
			for va in la:
				a.append(va.strip())
		elif v.find(' min. ')!=-1:
			la = v.split(' min. ')
			for va in la:
				if va.find(":") == -1:
					a.append(va.strip()+" min")
				else:
					a.append(va.strip())
		else:
			a.append(v)
	
	for val in a:
		val = val.replace("Ny tid","")
		val = val.replace(" ca ","")
		val = re.sub("\s\s+", " ", val)
		#print "parsing:("+val+")<br>"
		match = matchMin(val)
		if match.has_key('error'):
				min = 'nomatch'
		else:
			min = match['min']
		if min.find(':') != -1:
			min = timeToMin(min)
		st = match['line1']
		#while st[0].isdigit():
		#	st = st[1:]
		if min[0].isdigit() and not min[1].isdigit():
			min = "0"+min
		st = st.strip()
		if len(deps)>0:
			if st in deps:
				n.append(tuple([min,st]))
		else:
			n.append(tuple([min,st]))
	return n

def matchLines(s,deps):
	expr = "<div[^>]*>([^<]+?)</div>";
	m = re.findall(expr, s)
	return cleanMeta(m,deps)
	
	


def buildLineMapFromTuple(tuples):
	res ={}
	if len(tuples)==0:
		return returnNoInfoError()
	min = tuples[0][0];
	if min=='nomatch':
		return returnNoInfoError()
	if min.startswith('0'):
		min = min[1:]
	res ={'line1':tuples[0][1], 'min':min}
	line2 =''
	c= 0
	if len(tuples) > 1:
		for tuple in tuples[1:]:
			min = tuple[0]
			if min=='nomatch':
				continue
			if min.startswith('0'):
				min = min[1:]
			line2 = line2+"     "+tuple[1]+" "+min
			c=c+1
			if c>5:
				break
		res['line2']=line2.strip()
	return res


	
