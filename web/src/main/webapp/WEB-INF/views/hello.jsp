<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — проверка</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<h1>Сервлет и JSP работают</h1>
<p>Серверное время: <strong>${now}</strong></p>
<p><a href="index.jsp">На главную</a></p>
</body>
</html>
