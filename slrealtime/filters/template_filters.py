from google.appengine.ext import webapp
 
register = webapp.template.create_template_register()

@register.filter
def countDepartures(pos):
	return len(pos.departures)
 
register.filter(countDepartures)
	
