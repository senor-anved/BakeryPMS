<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — новый пользователь</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>

<h1>Новый пользователь</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${cp}/users/new">
            <input type="hidden" name="csrf" value="${csrf}"/>
    <label>
        Логин
        <br>
        <input name="username" value="<c:out value='${username}'/>" required autofocus>
    </label>

    <label>
        Роль
        <br>
        <select name="role">
            <c:forEach var="role" items="${roles}">
                <option value="${role}"
                        <c:if test="${role == selectedRole}">selected</c:if>>
                    <c:out value="${role.title}"/> — <c:out value="${role.description}"/>
                </option>
            </c:forEach>
        </select>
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

    <button type="submit">Создать</button>
</form>

<p><a href="${cp}/users">К списку пользователей</a></p>
</body>
</html>
