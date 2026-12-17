<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<c:set var="canCatalog" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'MANAGER'}"/>
<c:set var="canStock" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'STOREKEEPER'}"/>
<c:set var="canBake" value="${sessionScope.currentUser.role == 'ADMIN' or sessionScope.currentUser.role == 'BAKER'}"/>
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
    <c:if test="${canCatalog}">
        <a href="${cp}/techcards/new">Создать техкарту</a>
    </c:if>
    <c:if test="${canBake}">
        <a href="${cp}/bake">Испечь партию</a>
    </c:if>
    <c:if test="${canCatalog or canBake}">
        <span class="nav-sep" aria-hidden="true"></span>
    </c:if>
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
    <c:if test="${canCatalog}">
        <form class="inline" method="post" action="${cp}/techcards/delete"
              onsubmit="return confirm('Удалить техкарту?');">
            <input type="hidden" name="csrf" value="${csrf}"/>
            <input type="hidden" name="id" value="${card.id}">
            <button type="submit">Удалить техкарту</button>
        </form>
    </c:if>
</c:forEach>

<c:if test="${empty cards}">
    <p class="hint">Техкарт пока нет.</p>
</c:if>

<p><a href="${cp}/">На главную</a></p>
</body>
</html>
