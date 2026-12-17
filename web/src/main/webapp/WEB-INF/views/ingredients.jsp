<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<c:set var="canCatalog" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'MANAGER'}"/>
<c:set var="canStock" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'STOREKEEPER'}"/>
<c:set var="canBake" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'BAKER'}"/>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — сырьё</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>
<h1>Сырьё</h1>

<nav class="page-nav">
    <c:if test="${canCatalog}">
        <a href="${cp}/ingredients/new">Добавить сырьё</a>
    </c:if>
    <c:if test="${canStock}">
        <a href="${cp}/ingredients/receive">Принять</a>
        <a href="${cp}/ingredients/writeoff">Списать</a>
    </c:if>
    <c:if test="${canCatalog or canStock}">
        <span class="nav-sep" aria-hidden="true"></span>
    </c:if>
    <a href="${cp}/products">Изделия</a>
    <a href="${cp}/techcards">Техкарты</a>
</nav>

<table>
    <thead>
    <tr>
        <th class="num">ID</th>
        <th>Название</th>
        <th class="num">Остаток</th>
        <th></th>
    </tr>
    </thead>
    <tbody>
    <c:forEach var="row" items="${rows}">
        <tr>
            <td class="num"><c:out value="${row.id}"/></td>
            <td><c:out value="${row.name}"/></td>
            <td class="num"><c:out value="${row.stockText}"/></td>
            <td>
                <c:if test="${canCatalog}">
                    <form class="inline" method="post" action="${cp}/ingredients/delete"
                          onsubmit="return confirm('Удалить сырьё из справочника?');">
                        <input type="hidden" name="csrf" value="${csrf}"/>
                        <input type="hidden" name="id" value="${row.id}">
                        <button type="submit">Удалить</button>
                    </form>
                </c:if>
            </td>
        </tr>
    </c:forEach>
    <c:if test="${empty rows}">
        <tr>
            <td colspan="4" class="empty">Склад пуст</td>
        </tr>
    </c:if>
    </tbody>
</table>

<p><a href="${pageContext.request.contextPath}/">На главную</a></p>
</body>
</html>
