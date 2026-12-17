<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — пользователи</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>

<h1>Пользователи</h1>

<nav class="page-nav"><a href="${cp}/users/new">Создать пользователя</a></nav>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<table>
    <thead>
    <tr>
        <th class="num">ID</th>
        <th>Логин</th>
        <th>Роль</th>
        <th>Сброс пароля</th>
    </tr>
    </thead>
    <tbody>
    <c:forEach var="row" items="${rows}">
        <tr>
            <td class="num"><c:out value="${row.id}"/></td>
            <td><c:out value="${row.username}"/></td>
            <td><c:out value="${row.role}"/></td>
            <td>
                <form class="inline" method="post" action="${cp}/users/reset">
            <input type="hidden" name="csrf" value="${csrf}"/>
                    <input type="hidden" name="id" value="${row.id}">
                    <input name="newPassword" type="password" minlength="8"
                           placeholder="новый пароль" required>
                    <button type="submit">Сбросить</button>
                </form>
            </td>
        </tr>
    </c:forEach>
    </tbody>
</table>

<p class="hint">Свой пароль лучше менять на странице «Пароль»: там спрашивается текущий.</p>
</body>
</html>
