<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — ошибка</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<h1>Что-то пошло не так</h1>

<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<p>Код ответа: <c:out value="${empty status ? '—' : status}"/></p>

<c:choose>
    <c:when test="${status == 404}">
        <p>Такой страницы нет. Проверьте адрес.</p>
    </c:when>
    <c:otherwise>
        <p>Сервер не смог обработать запрос. Попробуйте вернуться на главную.</p>
    </c:otherwise>
</c:choose>

<p><a href="${cp}/">На главную</a></p>
</body>
</html>
