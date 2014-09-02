<%@ page language="java"  contentType="text/html; charset=ISO-8859-1"
    pageEncoding="UTF-8"%>
<!DOCTYPE>
<html>
  <head>
    <meta http-equiv="content-type" content="text/html; charset=utf-8" />
    <title>Debug</title>
    <style type="text/css">
      #map {
        width: 60%;
        height: 100%;
        float: right;
      }
      .proto {
        width: 100%;
        display: block;
      }
      .hovershow {
        display: none;
        position: absolute;
        border: 1px solid black;
        background-color: white;
      }
      a:hover + .hovershow {
        display: block;
      }
    </style>
  </head>
  <body> 
    <h1>Send raw request</h1>
    <div style="float:left; width: 30%">
    <form method="post" action="../F">
        <textarea name="ascii" cols="300" rows="15" class="proto">
        requestHeader {
  api: 16
  id: 9
  clientId: WEB_DEBUG
}
deviceData {
  position {
    lat: 59.3574533
    lng: 18.0020866
    accuracy: 10
    time: 1407612834250
  }
  previousPosition {
    lat: 59.3574534
    lng: 18.0020855
    accuracy: 10
    time: 1407612814155
  }
}
userSelection {
  promotions {
    sid: 3442
    departureDataSelector {
      resourceHash: -1729023169
    }
    departureDataSelector {
      resourceHash: -1956711300
    }
  }
  demotions {
    sid: 9305
    departureDataSelector {
      resourceHash: 1425460266
      metro: true
    }
    departureDataSelector {
      resourceHash: 1057713688
    }
  }
  demotions {
    sid: 9508
    departureDataSelector {
      resourceHash: -555309947
    }
  }
  demotions {
    sid: 9304
    departureDataSelector {
      resourceHash: 1425460266
      metro: true
    }
  }
}
debug: false
        </textarea>
        <input type="submit" value="Send request"/>
    </form>
    </div>
  </body>
</html>