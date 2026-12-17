<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — вход</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<div class="auth-page">
<div class="auth-card">
<h1>Вход в BakeryPMS</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${cp}/login">
    <input type="hidden" name="csrf" value="${csrf}"/>
    <label>
        Логин
        <br>
        <input name="username" value="<c:out value='${username}'/>" required autofocus>
    </label>
    <label>
        Пароль
        <br>
        <input name="password" type="password" required>
    </label>
    <button type="submit">Войти</button>
</form>

<p>Нет учётной записи? <a href="${cp}/register">Зарегистрироваться</a></p>
</div>
</div>
</body>
</html>
