<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — новое изделие</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        label { display: block; margin-bottom: 0.8rem; }
        input { padding: 0.3rem; font-size: 1rem; }
        .error { color: #b00020; }
    </style>
</head>
<body>
<h1>Новое изделие</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<form method="post" action="${cp}/products/new">
    <label>
        Название
        <br>
        <input name="name" value="<c:out value='${name}'/>" required autofocus>
    </label>
    <button type="submit">Создать</button>
</form>

<p><a href="${cp}/products">Назад к списку</a></p>
</body>
</html>
