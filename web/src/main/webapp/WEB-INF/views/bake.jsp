<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — выпечка</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        label { display: block; margin-bottom: 0.8rem; }
        input, select { padding: 0.3rem; font-size: 1rem; }
        .error { color: #b00020; }
        .hint { color: #777; }
    </style>
</head>
<body>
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
