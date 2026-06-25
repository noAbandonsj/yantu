<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="系统异常" />
<%@ include file="../common/header.jspf" %>
<%@ include file="../common/sidebar.jspf" %>
<section class="error-page">
    <h1>500</h1>
    <p><c:out value="${errorMessage == null ? '系统异常' : errorMessage}" /></p>
    <c:if test="${traceId != null}">
        <p>traceId: <c:out value="${traceId}" /></p>
    </c:if>
</section>
<%@ include file="../common/footer.jspf" %>
