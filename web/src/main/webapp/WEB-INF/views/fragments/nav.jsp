<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cp" value="${pageContext.request.contextPath}"/>
<nav>
    <a href="${cp}/">Главная</a>
    <a href="${cp}/ingredients">Сырьё</a>
    <a href="${cp}/products">Изделия</a>
    <a href="${cp}/techcards">Техкарты</a>
    <a href="${cp}/bake">Выпечка</a>
</nav>
<c:if test="${not empty flash}">
    <p class="flash"><c:out value="${flash}"/></p>
</c:if>
