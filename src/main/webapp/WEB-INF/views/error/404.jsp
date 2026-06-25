<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="页面不存在" />
<%@ include file="../common/header.jspf" %>
<%@ include file="../common/sidebar.jspf" %>
<section class="error-page">
    <h1>404</h1>
    <p><c:out value="${errorMessage == null ? '页面不存在' : errorMessage}" /></p>
</section>
<%@ include file="../common/footer.jspf" %>
