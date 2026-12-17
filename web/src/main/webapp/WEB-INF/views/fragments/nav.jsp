<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<nav class="site-nav">
    <a href="${cp}/">Главная</a>
    <a href="${cp}/ingredients">Сырьё</a>
    <a href="${cp}/products">Изделия</a>
    <a href="${cp}/techcards">Техкарты</a>
    <a href="${cp}/bake">Выпечка</a>
    <a href="${cp}/password">Пароль</a>
    <c:if test="${sessionScope.currentUser.role == 'ADMIN'}">
        <a href="${cp}/users">Пользователи</a>
    </c:if>
    <c:if test="${not empty sessionScope.currentUser}">
        <span class="user">
            <c:out value="${sessionScope.currentUser.username}"/>
            · <c:out value="${sessionScope.currentUser.role}"/>
            <form class="inline" method="post" action="${cp}/logout">
            <input type="hidden" name="csrf" value="${csrf}"/>
                <button type="submit">Выйти</button>
            </form>
        </span>
    </c:if>
</nav>
<c:if test="${not empty flash}">
    <p class="flash"><c:out value="${flash}"/></p>
</c:if>
