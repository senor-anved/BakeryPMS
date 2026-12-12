<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — база недоступна</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<h1>База данных не подключена</h1>
<p><c:out value="${message}"/></p>
<p>Проверьте, что Docker Desktop запущен и контейнер работает:</p>
<pre>docker ps</pre>
<p>После запуска базы перезапустите приложение.</p>
<p><a href="index.jsp">На главную</a></p>
</body>
</html>
