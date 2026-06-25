<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="我的上传 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>我的上传</h2>
        <p>查看自己提交的资料审核状态。</p>
    </div>
    <a class="btn btn-primary" href="${ctx}/resources/upload">上传资料</a>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/resources/mine">
    <select name="status">
        <option value="">全部状态</option>
        <option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>待审核</option>
        <option value="APPROVED" ${status == 'APPROVED' ? 'selected' : ''}>已通过</option>
        <option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>已拒绝</option>
        <option value="OFFLINE" ${status == 'OFFLINE' ? 'selected' : ''}>已下架</option>
    </select>
    <button class="btn" type="submit">筛选</button>
</form>

<div class="resource-list">
    <c:forEach items="${pageResult.items}" var="resource">
        <article class="resource-card">
            <div>
                <div class="resource-meta">
                    <span><c:out value="${resource.status}" /></span>
                    <span><c:out value="${resource.fileType}" /></span>
                    <span><c:out value="${resource.fileSize}" /> bytes</span>
                </div>
                <h3><c:out value="${resource.title}" /></h3>
                <p><c:out value="${resource.description}" /></p>
                <p class="file-name"><c:out value="${resource.originalName}" /></p>
                <c:if test="${not empty resource.rejectReason}">
                    <p class="reject-reason">拒绝原因：<c:out value="${resource.rejectReason}" /></p>
                </c:if>
            </div>
            <div class="resource-actions">
                <c:if test="${resource.status == 'APPROVED' || sessionScope.LOGIN_USER.role == 'ADMIN'}">
                    <a class="btn" href="${ctx}/resources/download?id=${resource.id}">下载</a>
                </c:if>
                <c:if test="${resource.status == 'PENDING' || resource.status == 'REJECTED'}">
                    <form method="post" action="${ctx}/resources/delete"
                          onsubmit="return confirm('确认删除该资料？');">
                        <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
                        <input type="hidden" name="id" value="${resource.id}">
                        <button class="btn btn-danger" type="submit">删除</button>
                    </form>
                </c:if>
            </div>
        </article>
    </c:forEach>
    <c:if test="${empty pageResult.items}">
        <div class="empty-state">暂无上传资料</div>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/pagination.jspf" %>

<style>
    .page-heading {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 16px;
        margin-bottom: 20px;
    }
    .page-heading h2 {
        margin: 0 0 6px;
    }
    .page-heading p,
    .resource-card p,
    .file-name,
    .resource-meta {
        color: var(--muted);
    }
    .filter-bar {
        display: flex;
        gap: 12px;
        margin-bottom: 16px;
    }
    .filter-bar select {
        padding: 9px 10px;
        border: 1px solid var(--line);
        border-radius: 6px;
    }
    .resource-list {
        display: grid;
        gap: 12px;
    }
    .resource-card {
        display: flex;
        justify-content: space-between;
        gap: 20px;
        padding: 18px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .resource-card h3 {
        margin: 8px 0;
    }
    .resource-card p {
        margin: 6px 0;
    }
    .resource-meta,
    .resource-actions {
        display: flex;
        gap: 10px;
        flex-wrap: wrap;
    }
    .resource-meta {
        font-size: 13px;
    }
    .resource-actions {
        align-items: flex-start;
        justify-content: flex-end;
    }
    .reject-reason {
        color: #991b1b;
    }
    .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-height: 36px;
        padding: 8px 14px;
        border: 1px solid var(--line);
        border-radius: 6px;
        background: var(--panel);
        cursor: pointer;
        white-space: nowrap;
    }
    .btn-primary {
        background: var(--primary);
        border-color: var(--primary);
        color: #fff;
    }
    .btn-danger {
        color: #b42318;
    }
    .alert,
    .empty-state {
        padding: 14px 16px;
        margin-bottom: 16px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .alert-success {
        color: #166534;
        background: #dcfce7;
        border-color: #bbf7d0;
    }
</style>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
