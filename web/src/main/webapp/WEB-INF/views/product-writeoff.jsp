<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — списание брака</title>
    <link rel="stylesheet" href="${cp}/css/app.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/fragments/nav.jsp"/>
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
            <input type="hidden" name="csrf" value="${csrf}"/>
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
