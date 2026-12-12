<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — склад</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        label { display: block; margin-bottom: 0.8rem; }
        input, select { padding: 0.3rem; font-size: 1rem; }
        .error { color: #b00020; }
        .hint { color: #777; }
    </style>
</head>
<body>
<h1><c:out value="${title}"/></h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<c:choose>
    <c:when test="${empty rows}">
        <p class="hint">Сначала добавьте сырьё в справочник.</p>
        <p><a href="${pageContext.request.contextPath}/ingredients/new">Добавить сырьё</a></p>
    </c:when>
    <c:otherwise>
        <form method="post"
              action="${pageContext.request.contextPath}/ingredients/${op}">
            <label>
                Сырьё
                <br>
                <select name="id">
                    <c:forEach var="row" items="${rows}">
                        <option value="${row.id}"
                                <c:if test="${selectedId == row.id}">selected</c:if>>
                            <c:out value="${row.name}"/> — <c:out value="${row.stockText}"/>
                        </option>
                    </c:forEach>
                </select>
            </label>

            <label>
                Количество
                <br>
                <input name="amount" value="<c:out value='${amount}'/>"
                       placeholder="например 2 кг, 500 г, 300 мл">
            </label>

            <button type="submit">Выполнить</button>
        </form>
    </c:otherwise>
</c:choose>

<p><a href="${pageContext.request.contextPath}/ingredients">Назад к списку</a></p>
</body>
</html>
