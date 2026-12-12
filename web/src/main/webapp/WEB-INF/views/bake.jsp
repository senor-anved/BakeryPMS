<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — выпечка</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>
<h1>Выпечка партии</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<c:choose>
    <c:when test="${empty products}">
        <p class="hint">Нет изделий. Добавьте изделие и техкарту.</p>
    </c:when>
    <c:otherwise>
        <form method="post" action="${cp}/bake">
            <input type="hidden" name="csrf" value="${csrf}"/>
            <label>
                Изделие
                <br>
                <select name="productId">
                    <c:forEach var="product" items="${products}">
                        <option value="${product.id}"
                                <c:if test="${selectedProduct == product.id}">selected</c:if>>
                            <c:out value="${product.name}"/>
                        </option>
                    </c:forEach>
                </select>
            </label>

            <label>
                Сколько штук испечь
                <br>
                <input name="count" type="number" min="1" step="1"
                       value="<c:out value='${count}'/>" required>
            </label>

            <button type="submit">Испечь</button>
        </form>
    </c:otherwise>
</c:choose>

<p><a href="${cp}/techcards">Техкарты</a> · <a href="${cp}/">На главную</a></p>
</body>
</html>
