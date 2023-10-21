<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html>
    <head>
        <title>Hello Page</title>
    </head>
    <body>
        <h2>Send raw request!</h2>
         <form method="post" action="/">
           <textarea name="protoJson" cols="300" rows="15" class="proto">
{
  stop_data_request: {
   site: {
     str_site_id: "740000050"
   }
  }
}
           </textarea>
           <input type="submit" value="Send request"/>
         </form>
    </body>
</html>