<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — техкарты</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>
<h1>Техкарты</h1>

<nav class="page-nav">
    <a href="${cp}/techcards/new">Создать техкарту</a>
    <a href="${cp}/bake">Испечь партию</a>
    <span class="nav-sep" aria-hidden="true"></span>
    <a href="${cp}/ingredients">Сырьё</a>
    <a href="${cp}/products">Изделия</a>
</nav>

<c:forEach var="card" items="${cards}">
    <h2>Техкарта №<c:out value="${card.id}"/> — <c:out value="${card.productName}"/></h2>
    <table>
        <thead>
        <tr>
            <th>Сырьё</th>
            <th class="num">Количество</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="row" items="${card.rows}">
            <tr>
                <td><c:out value="${row.ingredientName}"/></td>
                <td class="num"><c:out value="${row.quantityText}"/></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    <form class="inline" method="post" action="${cp}/techcards/delete"
          onsubmit="return confirm('Удалить техкарту?');">
            <input type="hidden" name="csrf" value="${csrf}"/>
        <input type="hidden" name="id" value="${card.id}">
        <button type="submit">Удалить техкарту</button>
    </form>
</c:forEach>

<c:if test="${empty cards}">
    <p class="hint">Техкарт пока нет.</p>
</c:if>

<p><a href="${cp}/">На главную</a></p>
</body>
</html>
