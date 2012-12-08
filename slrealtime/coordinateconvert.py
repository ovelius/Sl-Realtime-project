# -*- coding: utf-8 -*-
import math
import array

def isnan(num):
	return str(num) == "nan"

def atanh(v):
  return math.log(math.sqrt((1+v)/(1-v)));
  
def asinh(v):
  return math.log(v + math.sqrt(math.pow(v, 2) + 1))

def acosh(v):
  return math.log(v + (1 + v)*math.sqrt((v-1)/(v+1)))

class IndexFactor:
  def __init__ (self, index, factor):
    self.index, self.factor = index, factor

class CoordinatePoint(object):
  class RT90Type:
    (r7_5_gon_v, r5_0_gon_v, r2_5_gon_v, r0_0_gon_v, r2_5_gon_o, r5_0_gon_o) = range(6);

  class Projection:
    def __init__(self, central_meridian, scale, false_northing, false_easting):
      self._central_meridian, self._scale, self._false_northing, self._false_easting = central_meridian, scale, false_northing, false_easting
      self._axis, self._flattening, self._lat_of_origin = 6378137.0,  1.0 / 298.257222101, 0.0

  class Point:
    def __init__(self, latitude, longitude):
      self._latitude, self._longitude = latitude, longitude
    def __str__(self):
      return "{0},{1}".format(str(self._latitude), str(self._longitude));
    def getlatitude(self):
      return self._latitude;
    def getlongitude(self):
      return self._longitude;
    latitude = property(getlatitude)
    longitude = property(getlongitude)
  
  def __init__(self, latitude, longitude):
    super(CoordinatePoint, self).__init__()
    self._latitude, self._longitude = latitude, longitude
    self._projection = self.swedish_params(CoordinatePoint.RT90Type.r2_5_gon_v)

  def Convert(self, projectionType):
    return Convert(self.swedish_params(projectionType))
  
  def Convert(self, projection):
    raise NotImplemented();
    
  def Convertt(self): 
    return self.Convert(self._projection)
  # Conversion from grid coordinates to geodetic coordinates.
    
  # Parameters for RT90 and SWEREF99TM.
  # Note: Parameters for RT90 are choosen to eliminate the 
  # differences between Bessel and GRS80-ellipsoides.
  # Bessel-variants should only be used if lat/long are given as
  # RT90-lat/long based on the Bessel ellipsoide (from old maps).
  # Parameter: projection (string). Must match if-statement.
  def swedish_params(self, proj):
    result = {
      CoordinatePoint.RT90Type.r7_5_gon_v: CoordinatePoint.Projection(11.0 + 18.375/60.0, 1.000006000000, -667.282, 1500025.141),
      CoordinatePoint.RT90Type.r5_0_gon_v: CoordinatePoint.Projection(13.0 + 33.376/60.0, 1.000005800000, -667.130, 1500044.695),
      CoordinatePoint.RT90Type.r2_5_gon_v: CoordinatePoint.Projection(15.0 + 48.0/60.0 + 22.624306/3600.0, 1.00000561024, -667.711, 1500064.274),
      CoordinatePoint.RT90Type.r0_0_gon_v: CoordinatePoint.Projection(18.0 + 3.378/60.0, 1.000005400000, -668.844, 1500083.521),
      CoordinatePoint.RT90Type.r2_5_gon_o: CoordinatePoint.Projection(20.0 + 18.379/60.0,  1.000005200000, -670.706, 1500102.765),
      CoordinatePoint.RT90Type.r5_0_gon_o: CoordinatePoint.Projection(22.0 + 33.380/60.0,  1.000004900000, -672.557, 1500121.846)
      }[proj]
    return result;    



class RT90(CoordinatePoint):
  def __init__(self, latitude, longitude):
    super(RT90, self).__init__(latitude, longitude);

  def Convert(self, projection):
    return self.grid_to_geodetic(projection)
    
  def grid_to_geodetic(self, projection):
    # Prepare ellipsoid-based stuff.
    e2 =     projection._flattening * (2.0 - projection._flattening);
    n =      projection._flattening / (2.0 - projection._flattening);
    a_roof = projection._axis / (1.0 + n) * (1.0 + math.pow(n,2)/4.0 + math.pow(n,4)/64.0);
    
    delta = array.array('f', [
      n/2.0 - 2.0*math.pow(n,2)/3.0 + 37.0*math.pow(n,3)/96.0 - math.pow(n,4)/360.0,
      math.pow(n,2)/48.0 + math.pow(n,3)/15.0 - 437.0*math.pow(n,4)/1440.0,
      17.0*math.pow(n,3)/480.0 - 37*math.pow(n,4)/840.0,
      4397.0*math.pow(n,4)/161280.0]);
  
    star = array.array('f', [
      e2 + math.pow(e2, 2) + math.pow(e2, 3) + math.pow(e2, 4),
      -(7.0*math.pow(e2, 2) + 17.0*math.pow(e2, 3) + 30.0*math.pow(e2, 4)) / 6.0,
      (224.0*math.pow(e2, 3) + 889.0*math.pow(e2, 4)) / 120.0,
      -(4279.0*math.pow(e2, 4)) / 1260.0]);

    # Convert.
    lambda_zero = math.radians(projection._central_meridian)
    xi =  (self._latitude -   projection._false_northing) / (projection._scale * a_roof);
    eta = (self._longitude  - projection._false_easting) /  (projection._scale * a_roof);
    
    indices = map(lambda index : IndexFactor(index, 2.0 * (index+1)), range(4))
    xi_prim = xi - sum(map(lambda index :  delta[index.index]*math.sin(index.factor*xi) * math.cosh(index.factor*eta), indices));
    eta_prim = eta - sum(map(lambda index: delta[index.index]*math.cos(index.factor*xi) * math.sinh(index.factor*eta), indices));

    phi_star = math.asin(math.sin(xi_prim) / math.cosh(eta_prim));
    delta_lambda = math.atan(math.sinh(eta_prim) / math.cos(xi_prim));
    lon_radian = lambda_zero + delta_lambda;
    
    indices = map(lambda index : IndexFactor(2 * index, star[index]), range(4))
    lat_radian = phi_star + math.sin(phi_star) * math.cos(phi_star) * sum(
      map(lambda index: index.factor * math.pow(math.sin(phi_star), index.index), indices))

    return CoordinatePoint.Point(math.degrees(lat_radian), math.degrees(lon_radian))
    
  def distanceBetween(self, other):
    first, second = self.Convertt(), other.Convertt();
    firstWGS, secondWGS = WGS84(first.latitude, first.longitude), WGS84(second.latitude, second.longitude);
    return firstWGS.distanceBetween(secondWGS);
  
  def distanceBetweenWGS(self, other):
    first = self.Convertt();
    firstWGS = WGS84(first.latitude, first.longitude)
    return firstWGS.distanceBetween(other);

class WGS84(CoordinatePoint):
  def __init__(self, latitude, longitude):
    super(WGS84, self).__init__(latitude, longitude); 
    if not ((latitude >= -90) and (latitude <= 90) and (longitude >= -180) and (longitude < 180)):
      raise ValueError("Invalid longitude/latitude")
    
  def Convert(self, projection):
    return self.geodetic_to_grid(projection)    
    
  #Conversion from geodetic coordinates to grid coordinates.
  def geodetic_to_grid(self, projection):
    # Prepare ellipsoid-based stuff.
    e2 = projection._flattening * (2.0 - projection._flattening);
    n =  projection._flattening / (2.0 - projection._flattening);
    a_roof = projection._axis / (1.0 + n) * (1.0 + n*n/4.0 + n*n*n*n/64.0);
    delta = array.array('f', [
      e2,
      (5.0*e2*e2 - e2*e2*e2) / 6.0,
      (104.0*e2*e2*e2 - 45.0*e2*e2*e2*e2) / 120.0,
      (1237.0*e2*e2*e2*e2) / 1260.0])
      
    beta = array.array('f', [
      n/2.0 - 2.0*n*n/3.0 + 5.0*n*n*n/16.0 + 41.0*n*n*n*n/180.0,
      13.0*n*n/48.0 - 3.0*n*n*n/5.0 + 557.0*n*n*n*n/1440.0,
      61.0*n*n*n/240.0 - 103.0*n*n*n*n/140.0,
      49561.0*n*n*n*n/161280.0]);

    # Convert.
    phi = 	  math.radians(self._latitude)
    lambdaa = 	  math.radians(self._longitude)
    lambda_zero = math.radians(projection._central_meridian)

    phi_star = phi - math.sin(phi) * math.cos(phi) * (
      sum(map(lambda index : delta[index] * math.pow(math.sin(phi), index * 2), range(4))))
      
    delta_lambda = lambdaa - lambda_zero;
    xi_prim = math.atan(math.tan(phi_star) / math.cos(delta_lambda));
    eta_prim = atanh(math.cos(phi_star) * math.sin(delta_lambda));
    
    indices = map(lambda index : IndexFactor(index, 2.0 * (index + 1)), range(4));
    x = projection._scale * a_roof * (xi_prim + sum(map(lambda index: beta[index.index] * math.sin(index.factor*xi_prim) * math.cosh(index.factor*eta_prim), indices))) + projection._false_northing
    y = projection._scale * a_roof * (eta_prim + sum(map(lambda index: beta[index.index] * math.cos(index.factor*xi_prim) * math.sinh(index.factor*eta_prim), indices))) + projection._false_easting
    return CoordinatePoint.Point(math.ceil(x),math.ceil(y))
    #return Point(math.round(x * 1000.0) / 1000.0, math.round(y * 1000.0) / 1000.0)

  #/* - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -  */
  #/* Vincenty Inverse Solution of Geodesics on the Ellipsoid (c) Chris Veness 2002-2010             */
  #/*                                                                                                */
  #/* from: Vincenty inverse formula - T Vincenty, "Direct and Inverse Solutions of Geodesics on the */
  #/*       Ellipsoid with application of nested equations", Survey Review, vol XXII no 176, 1975    */
  #/*       http://www.ngs.noaa.gov/PUBS_LIB/inverse.pdf                                             */
  #/* - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -  */

  #/**
  #* Calculates geodetic distance between two points specified by latitude/longitude using 
  #* Vincenty inverse formula for ellipsoids
  #*
  #* @param   {Number} lat1, lon1: first point in decimal degrees
  #* @param   {Number} lat2, lon2: second point in decimal degrees
  #* @returns (Number} distance in metres between points
  #*/
  
  def distanceBetweenRT90(self, other):
    second = other.Convertt()
    return self.distanceBetween(WGS84(second.latitude, second.longitude))
  
  def distanceBetween(self, other):
    a = 6378137; 
    b = 6356752.314245;  
    f = 1/298.257223563;  # WGS-84 ellipsoid params
    
    L = math.radians(other._longitude-self._longitude);
    U1 = math.atan((1-f) * math.tan(math.radians(self._latitude)));
    U2 = math.atan((1-f) * math.tan(math.radians(other._latitude)));
    sinU1, cosU1 = math.sin(U1), math.cos(U1);
    sinU2, cosU2 = math.sin(U2), math.cos(U2);
    
    lambda0, lambdaP = L, 0
    iterLimit = 100;
    
    while True:
      sinLambda, cosLambda = math.sin(lambda0), math.cos(lambda0);
      sinSigma = math.sqrt((cosU2*sinLambda) * (cosU2*sinLambda) + 
	(cosU1*sinU2-sinU1*cosU2*cosLambda) * (cosU1*sinU2-sinU1*cosU2*cosLambda));
      if (sinSigma==0): 
	return 0;  # co-incident points
      cosSigma = sinU1*sinU2 + cosU1*cosU2*cosLambda;
      sigma = math.atan2(sinSigma, cosSigma);
      sinAlpha = cosU1 * cosU2 * sinLambda / sinSigma;
      cosSqAlpha = 1 - sinAlpha*sinAlpha;
      cos2SigmaM = cosSigma - 2*sinU1*sinU2/cosSqAlpha;
      if (isnan(cos2SigmaM)):
	cos2SigmaM = 0;  # equatorial line: cosSqAlpha=0 (§6)
      C = f/16*cosSqAlpha*(4+f*(4-3*cosSqAlpha));
      lambdaP = lambda0;
      lambda0 = L + (1-C) * f * sinAlpha * (sigma + C*sinSigma*(cos2SigmaM+C*cosSigma*(-1+2*cos2SigmaM*cos2SigmaM)));
      if(math.fabs(lambda0-lambdaP) > 1e-12 and --iterLimit > 0):
	break;

    if (iterLimit==0):
      return NaN  # formula failed to converge

    uSq = cosSqAlpha * (a*a - b*b) / (b*b);
    A = 1 + uSq/16384*(4096+uSq*(-768+uSq*(320-175*uSq)));
    B = uSq/1024 * (256+uSq*(-128+uSq*(74-47*uSq)));
    deltaSigma = B*sinSigma*(cos2SigmaM+B/4*(cosSigma*(-1+2*cos2SigmaM*cos2SigmaM)-
      B/6*cos2SigmaM*(-3+4*sinSigma*sinSigma)*(-3+4*cos2SigmaM*cos2SigmaM)));
    s = b*A*(sigma-deltaSigma);
    return round(s, 3);
    
    # note: to return initial/final bearings in addition to distance, use something like:
    #var fwdAz = math.atan2(cosU2*sinLambda,  cosU1*sinU2-sinU1*cosU2*cosLambda);
    #var revAz = math.atan2(cosU1*sinLambda, -sinU1*cosU2+cosU1*sinU2*cosLambda);
    #return { distance: s, initialBearing: fwdAz.toDeg(), finalBearing: revAz.toDeg() };


if(__name__ == '__main__'):
  #alingskola = keyup_rt90(6427770, 1306550)
  coordinatesrt90 = WGS84(57.6935719175,11.9425043025).Convertt()
  coordinateswgs84 = RT90(6403091, 1269713).Convertt()
  
  #print "WGS->WGS: {0} meter mellan punkterna".format(str(WGS84(57.6935719175,11.9425043025).distanceBetween(WGS84(57.6835719175,11.9325043025))))
  #print "RT90->RT90: {0} meter mellan punkterna".format(str(RT90(6403091, 1269713).distanceBetween(RT90(6401091, 1262713))))
  #print "WGS->RT90: {0} meter mellan punkterna".format(str(WGS84(57.6935719175,11.9425043025).distanceBetweenRT90(RT90(6401091, 1262713))))
  #print "RT90->WGS: {0} meter mellan punkterna".format(str(RT90(6401091, 1262713).distanceBetweenWGS(WGS84(57.6935719175,11.9425043025))))
  
  
  print str(coordinatesrt90) 
  print str(coordinateswgs84)


  #coordinates = keyup_rt90(6403091, 1269713); #y 2769713.000
  #returncoor = keyup_wgs84(57.6935719175,11.9425043025)
  #print str(returncoor)
  #print str(coordinates)
  
