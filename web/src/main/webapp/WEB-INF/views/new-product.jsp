<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — новое изделие</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>
<h1>Новое изделие</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${cp}/products/new">
            <input type="hidden" name="csrf" value="${csrf}"/>
    <label>
        Название
        <br>
        <input name="name" value="<c:out value='${name}'/>" required autofocus>
    </label>
    <button type="submit">Создать</button>
</form>

<p><a href="${cp}/products">Назад к списку</a></p>
</body>
</html>
