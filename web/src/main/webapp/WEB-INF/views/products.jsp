<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — изделия</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        table { border-collapse: collapse; min-width: 36rem; }
        th, td { padding: 0.4rem 0.8rem; border-bottom: 1px solid #ddd; text-align: left; }
        th { background: #f5f5f5; }
        td.num { text-align: right; font-variant-numeric: tabular-nums; }
        .empty { color: #777; font-style: italic; }
        .error { color: #b00020; }
        nav a { margin-right: 1rem; }
        form.inline { display: inline; margin: 0; }
    </style>
</head>
<body>
<h1>Изделия</h1>

<nav>
    <a href="${cp}/products/new">Добавить изделие</a>
    <a href="${cp}/products/writeoff">Списать брак</a>
    <a href="${cp}/ingredients">Сырьё</a>
    <a href="${cp}/techcards">Техкарты</a>
    <a href="${cp}/bake">Выпечка</a>
</nav>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<table>
    <thead>
    <tr>
        <th>ID</th>
        <th>Название</th>
        <th>На складе</th>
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
                <form class="inline" method="post" action="${cp}/products/delete"
                      onsubmit="return confirm('Удалить изделие и его техкарту?');">
                    <input type="hidden" name="id" value="${row.id}">
                    <button type="submit">Удалить</button>
                </form>
            </td>
        </tr>
    </c:forEach>
    <c:if test="${empty rows}">
        <tr>
            <td colspan="4" class="empty">Изделий пока нет</td>
        </tr>
    </c:if>
    </tbody>
</table>

<p><a href="${cp}/">На главную</a></p>
</body>
</html>
