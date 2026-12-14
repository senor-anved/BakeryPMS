<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — результат выпечки</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>
<c:choose>
    <c:when test="${empty result}">
        <h1>Результат выпечки</h1>
        <p class="hint">Данных о последней партии нет — возможно, страница открыта повторно.</p>
    </c:when>
    <c:otherwise>
        <h1>Испечено: <c:out value="${result.productName}"/> — <c:out value="${result.count}"/> шт</h1>

        <table>
            <thead>
            <tr>
                <th>Списано</th>
                <th class="num">Количество</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="row" items="${result.used}">
                <tr>
                    <td><c:out value="${row.ingredientName}"/></td>
                    <td class="num"><c:out value="${row.quantityText}"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>

<p>
    <a href="${cp}/products">Изделия</a> ·
    <a href="${cp}/bake">Испечь ещё</a> ·
    <a href="${cp}/">На главную</a>
</p>
</body>
</html>
