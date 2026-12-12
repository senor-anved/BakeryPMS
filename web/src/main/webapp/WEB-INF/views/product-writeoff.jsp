<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — списание брака</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        label { display: block; margin-bottom: 0.8rem; }
        input, select { padding: 0.3rem; font-size: 1rem; }
        .error { color: #b00020; }
        .hint { color: #777; }
    </style>
</head>
<body>
<h1>Списание брака</h1>

<p class="hint">Остаток уменьшится, изделие и техкарта останутся.</p>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<c:choose>
    <c:when test="${empty rows}">
        <p class="hint">Сначала добавьте изделие в справочник.</p>
        <p><a href="${cp}/products/new">Добавить изделие</a></p>
    </c:when>
    <c:otherwise>
        <form method="post" action="${cp}/products/writeoff">
            <label>
                Изделие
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
                Сколько штук списать
                <br>
                <input name="count" type="number" min="1" step="1"
                       value="<c:out value='${count}'/>" required>
            </label>

            <button type="submit">Списать</button>
        </form>
    </c:otherwise>
</c:choose>

<p><a href="${cp}/products">Назад к списку</a></p>
</body>
</html>
