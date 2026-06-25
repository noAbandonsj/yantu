<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="无权限" />
<%@ include file="../common/header.jspf" %>
<%@ include file="../common/sidebar.jspf" %>
<section class="error-page">
    <h1>403</h1>
    <p><c:out value="${errorMessage == null ? '无权限访问' : errorMessage}" /></p>
</section>
<%@ include file="../common/footer.jspf" %>
