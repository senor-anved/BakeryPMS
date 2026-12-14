<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — регистрация</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<div class="auth-page">
<div class="auth-card">
<h1>Регистрация</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${cp}/register">
    <input type="hidden" name="csrf" value="${csrf}"/>
    <label>
        Логин
        <br>
        <input name="username" value="<c:out value='${username}'/>" required autofocus>
    </label>
    <label>
        Пароль
        <br>
        <input name="password" type="password" minlength="8" required>
    </label>
    <label>
        Повторите пароль
        <br>
        <input name="confirm" type="password" minlength="8" required>
    </label>
    <button type="submit">Зарегистрироваться</button>
</form>

<p class="hint">Регистрация создаёт учётную запись пекаря: можно печь партии.
Другие роли назначает администратор на странице «Пользователи».</p>

<p>Уже есть учётная запись? <a href="${cp}/login">Войти</a></p>
</div>
</div>
</body>
</html>
