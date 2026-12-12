<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — новое сырьё</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>
<h1>Новое сырьё</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${pageContext.request.contextPath}/ingredients/new">
            <input type="hidden" name="csrf" value="${csrf}"/>
    <label>
        Название
        <br>
        <input name="name" value="<c:out value='${name}'/>" required autofocus>
    </label>

    <label>
        Вид величины
        <br>
        <select name="unit">
            <option value="MASS" <c:if test="${unit == 'MASS'}">selected</c:if>>масса (мг, г, кг)</option>
            <option value="VOLUME" <c:if test="${unit == 'VOLUME'}">selected</c:if>>объём (мл, л)</option>
            <option value="PIECE" <c:if test="${unit == 'PIECE'}">selected</c:if>>штуки (шт)</option>
        </select>
    </label>

    <button type="submit">Создать</button>
</form>

<p><a href="${pageContext.request.contextPath}/ingredients">Назад к списку</a></p>
</body>
</html>
