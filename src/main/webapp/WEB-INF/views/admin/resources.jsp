<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="资料审核 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>资料审核</h2>
        <p>审核、拒绝或下架用户上传的资料。</p>
    </div>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/admin/resources">
    <select class="form-control" name="status">
        <option value="">全部状态</option>
        <option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>待审核</option>
        <option value="APPROVED" ${status == 'APPROVED' ? 'selected' : ''}>已通过</option>
        <option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>已拒绝</option>
        <option value="OFFLINE" ${status == 'OFFLINE' ? 'selected' : ''}>已下架</option>
    </select>
    <button class="btn" type="submit">筛选</button>
</form>

<table class="table">
    <thead>
        <tr>
            <th>ID</th>
            <th>标题</th>
            <th>类型</th>
            <th>上传者</th>
            <th>状态</th>
            <th>拒绝原因</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <c:forEach items="${pageResult.items}" var="resource">
            <tr>
                <td><c:out value="${resource.id}" /></td>
                <td><c:out value="${resource.title}" /></td>
                <td><c:out value="${resource.fileType}" /></td>
                <td><c:out value="${resource.uploadUserId}" /></td>
                <td><c:out value="${resource.status}" /></td>
                <td><c:out value="${resource.rejectReason}" /></td>
                <td>
                    <c:if test="${resource.status == 'PENDING'}">
                        <button class="btn btn-sm btn-primary" data-action="APPROVED" data-id="${resource.id}">通过</button>
                        <button class="btn btn-sm btn-danger" data-action="REJECTED" data-id="${resource.id}">拒绝</button>
                    </c:if>
                    <c:if test="${resource.status == 'APPROVED'}">
                        <button class="btn btn-sm btn-danger" data-action="OFFLINE" data-id="${resource.id}">下架</button>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
    </tbody>
</table>
<c:if test="${empty pageResult.items}">
    <div class="empty-state">暂无资料</div>
</c:if>

<%@ include file="/WEB-INF/views/common/pagination.jspf" %>
<script src="${ctx}/static/js/admin.js"></script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
