<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>BakeryPMS — новая техкарта</title>
    <style>
        body { font-family: -apple-system, "Segoe UI", sans-serif; margin: 2rem; color: #222; }
        label { display: block; margin-bottom: 0.8rem; }
        input, select { padding: 0.3rem; font-size: 1rem; }
        .error { color: #b00020; }
        .hint { color: #777; }
        table { border-collapse: collapse; }
        td { padding: 0.2rem 0.4rem; }
        button { margin-top: 0.6rem; }
    </style>
</head>
<body>
<h1>Новая техкарта</h1>

<c:if test="${not empty error}">
    <p class="error"><c:out value="${error}"/></p>
</c:if>

<c:choose>
    <c:when test="${empty products}">
        <p class="hint">Нет изделий без техкарты. Добавьте изделие в справочнике.</p>
        <p><a href="${cp}/products/new">Добавить изделие</a></p>
    </c:when>
    <c:when test="${empty ingredients}">
        <p class="hint">Нет сырья. Сначала добавьте сырьё.</p>
        <p><a href="${cp}/ingredients/new">Добавить сырьё</a></p>
    </c:when>
    <c:otherwise>
        <form method="post" action="${cp}/techcards/new">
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

            <table id="rows">
                <tr>
                    <td>
                        <select name="ingredient">
                            <c:forEach var="ingredient" items="${ingredients}">
                                <option value="${ingredient.id}">
                                    <c:out value="${ingredient.name}"/>
                                </option>
                            </c:forEach>
                        </select>
                    </td>
                    <td>
                        <input name="quantity" placeholder="например 500 г">
                    </td>
                </tr>
            </table>

            <button type="button" onclick="addRow()">+ строка</button>
            <button type="submit">Сохранить</button>
        </form>

        <p class="hint">Пустые строки пропускаются. Количество — в единицах сырья: «500 г», «300 мл».</p>

        <script>
            function addRow() {
                var table = document.getElementById('rows');
                var row = table.rows[0].cloneNode(true);
                row.querySelector('input').value = '';
                var select = row.querySelector('select');
                if (select) {
                    select.selectedIndex = 0;
                }
                table.appendChild(row);
            }
        </script>
    </c:otherwise>
</c:choose>

<p><a href="${cp}/techcards">Назад к техкартам</a></p>
</body>
</html>
