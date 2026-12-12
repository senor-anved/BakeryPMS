<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — техкарты</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        table { border-collapse: collapse; min-width: 28rem; margin-bottom: 1.5rem; }
        th, td { padding: 0.4rem 0.8rem; border-bottom: 1px solid #ddd; text-align: left; }
        th { background: #f5f5f5; }
        td.num { text-align: right; font-variant-numeric: tabular-nums; }
        .hint { color: #777; }
        nav a { margin-right: 1rem; }
        h2 { font-size: 1.1rem; margin-bottom: 0.4rem; }
    </style>
</head>
<body>
<h1>Техкарты</h1>

<nav>
    <a href="${cp}/techcards/new">Создать техкарту</a>
    <a href="${cp}/bake">Испечь партию</a>
    <a href="${cp}/ingredients">Сырьё</a>
    <a href="${cp}/products">Изделия</a>
</nav>

<c:forEach var="card" items="${cards}">
    <h2>Техкарта №<c:out value="${card.id}"/> — <c:out value="${card.productName}"/></h2>
    <table>
        <thead>
        <tr>
            <th>Сырьё</th>
            <th>Количество</th>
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
</c:forEach>

<c:if test="${empty cards}">
    <p class="hint">Техкарт пока нет.</p>
</c:if>

<p><a href="${cp}/">На главную</a></p>
</body>
</html>
