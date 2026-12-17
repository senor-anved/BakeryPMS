<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — смена пароля</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>

<div class="auth-page">
<div class="auth-card">

<h1>Смена пароля</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${cp}/password">
    <input type="hidden" name="csrf" value="${csrf}"/>
    <label>
        Текущий пароль
        <br>
        <input name="current" type="password" required autofocus>
    </label>
    <label>
        Новый пароль
        <br>
        <input name="newPassword" type="password" minlength="8" required>
    </label>
    <label>
        Повторите новый пароль
        <br>
        <input name="confirm" type="password" minlength="8" required>
    </label>
    <button type="submit">Сменить пароль</button>
</form>

<p class="hint">Минимум 8 символов. Новый пароль не должен совпадать с текущим.</p>
</div>
</div>
</body>
</html>
