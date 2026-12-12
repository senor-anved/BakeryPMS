<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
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
<h1>Сырьё</h1>

<nav>
    <a href="${pageContext.request.contextPath}/ingredients/new">Добавить сырьё</a>
    <a href="${pageContext.request.contextPath}/ingredients/receive">Принять</a>
    <a href="${pageContext.request.contextPath}/ingredients/writeoff">Списать</a>
    <a href="${pageContext.request.contextPath}/products">Изделия</a>
    <a href="${pageContext.request.contextPath}/techcards">Техкарты</a>
</nav>

<table>
    <thead>
    <tr>
        <th>ID</th>
        <th>Название</th>
        <th>Остаток</th>
    </tr>
    </thead>
    <tbody>
    <c:forEach var="row" items="${rows}">
        <tr>
            <td class="num"><c:out value="${row.id}"/></td>
            <td><c:out value="${row.name}"/></td>
            <td class="num"><c:out value="${row.stockText}"/></td>
        </tr>
    </c:forEach>
    <c:if test="${empty rows}">
        <tr>
            <td colspan="3" class="empty">Склад пуст</td>
        </tr>
    </c:if>
    </tbody>
</table>

<p><a href="${pageContext.request.contextPath}/">На главную</a></p>
</body>
</html>
