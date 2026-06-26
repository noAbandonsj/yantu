<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="用户管理 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>用户管理</h2>
        <p>按关键词和状态筛选用户。</p>
    </div>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/admin/users">
    <input class="form-control" type="text" name="keyword" value="<c:out value='${keyword}' />" placeholder="用户名、昵称或邮箱">
    <select class="form-control" name="status">
        <option value="">全部状态</option>
        <option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>正常</option>
        <option value="DISABLED" ${status == 'DISABLED' ? 'selected' : ''}>禁用</option>
    </select>
    <button class="btn" type="submit">筛选</button>
</form>

<table class="table user-table">
    <thead>
        <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>昵称</th>
            <th>邮箱</th>
            <th>角色</th>
            <th>状态</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <c:forEach items="${pageResult.items}" var="user">
            <tr>
                <td><c:out value="${user.id}" /></td>
                <td><c:out value="${user.username}" /></td>
                <td><c:out value="${user.nickname}" /></td>
                <td><c:out value="${user.email}" /></td>
                <td><c:out value="${user.role}" /></td>
                <td><c:out value="${user.status}" /></td>
                <td>
                    <c:choose>
                        <c:when test="${user.id == loginUser.id}">
                            <button class="btn btn-sm" disabled title="不能禁用自己的账号">当前账号</button>
                        </c:when>
                        <c:when test="${user.status == 'ACTIVE'}">
                            <button class="btn btn-sm btn-danger" data-action="DISABLED" data-id="${user.id}">禁用</button>
                        </c:when>
                        <c:otherwise>
                            <button class="btn btn-sm btn-primary" data-action="ACTIVE" data-id="${user.id}">启用</button>
                        </c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
    </tbody>
</table>
<c:if test="${empty pageResult.items}">
    <div class="empty-state">暂无用户</div>
</c:if>

<%@ include file="/WEB-INF/views/common/pagination.jspf" %>
<script src="${ctx}/static/js/admin.js"></script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
