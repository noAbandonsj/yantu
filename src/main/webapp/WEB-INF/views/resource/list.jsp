<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="资料中心 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>资料中心</h2>
        <p>浏览已经审核通过的学习资料。</p>
    </div>
    <a class="btn btn-primary" href="${ctx}/resources/upload">上传资料</a>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/resources">
    <input type="text" name="keyword" value="<c:out value='${keyword}' />" placeholder="标题、描述或文件名">
    <select name="fileType">
        <option value="">全部类型</option>
        <option value="pdf" ${fileType == 'pdf' ? 'selected' : ''}>PDF</option>
        <option value="doc" ${fileType == 'doc' ? 'selected' : ''}>DOC</option>
        <option value="docx" ${fileType == 'docx' ? 'selected' : ''}>DOCX</option>
        <option value="ppt" ${fileType == 'ppt' ? 'selected' : ''}>PPT</option>
        <option value="pptx" ${fileType == 'pptx' ? 'selected' : ''}>PPTX</option>
        <option value="xls" ${fileType == 'xls' ? 'selected' : ''}>XLS</option>
        <option value="xlsx" ${fileType == 'xlsx' ? 'selected' : ''}>XLSX</option>
        <option value="zip" ${fileType == 'zip' ? 'selected' : ''}>ZIP</option>
    </select>
    <button class="btn" type="submit">筛选</button>
</form>

<div class="resource-list">
    <c:forEach items="${pageResult.items}" var="resource">
        <article class="resource-card">
            <div>
                <div class="resource-meta">
                    <span><c:out value="${resource.fileType}" /></span>
                    <span><c:out value="${resource.fileSize}" /> bytes</span>
                    <span>下载 <c:out value="${resource.downloadCount}" /></span>
                </div>
                <h3><c:out value="${resource.title}" /></h3>
                <p><c:out value="${resource.description}" /></p>
                <p class="file-name"><c:out value="${resource.originalName}" /></p>
            </div>
            <a class="btn btn-primary" href="${ctx}/resources/download?id=${resource.id}">下载</a>
        </article>
    </c:forEach>
    <c:if test="${empty pageResult.items}">
        <div class="empty-state">暂无可下载资料</div>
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
        flex-wrap: wrap;
    }
    .filter-bar input,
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
    .resource-meta {
        display: flex;
        gap: 10px;
        font-size: 13px;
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
