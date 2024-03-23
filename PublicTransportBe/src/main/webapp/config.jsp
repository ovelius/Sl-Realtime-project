<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html>
    <head>
        <title>Hello Page</title>
    </head>
    <body>
        <h2>Send raw request!</h2>
         <form method="post" action="./config">
           <textarea name="config" cols="300" rows="200" class="proto">
${configData}
           </textarea>
           <input type="submit" value="Send config"/>
         </form>
    </body>
</html>