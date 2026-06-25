<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="上传资料 - 研途助手" />
<c:set var="formTitle" value="${not empty error ? title : ''}" />
<c:set var="formDescription" value="${not empty error ? description : ''}" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<h2>上传资料</h2>

<c:if test="${not empty error}">
    <div class="alert alert-error"><c:out value="${error}" /></div>
</c:if>

<form class="upload-form" method="post" enctype="multipart/form-data"
      action="${ctx}/resources/upload?_csrf=${sessionScope.CSRF_TOKEN}">
    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
    <div class="form-group">
        <label for="title">资料标题</label>
        <input id="title" name="title" maxlength="120" required
               value="<c:out value='${formTitle}' />">
    </div>
    <div class="form-group">
        <label for="description">资料描述</label>
        <textarea id="description" name="description" maxlength="500" rows="4"><c:out value="${formDescription}" /></textarea>
    </div>
    <div class="form-group">
        <label for="file">资料文件</label>
        <input id="file" name="file" type="file" required
               accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.zip">
    </div>
    <div class="form-actions">
        <button class="btn btn-primary" type="submit">提交审核</button>
        <a class="btn" href="${ctx}/resources/mine">我的上传</a>
    </div>
</form>

<style>
    .upload-form {
        max-width: 760px;
        padding: 24px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .form-group {
        margin-bottom: 16px;
    }
    .form-group label {
        display: block;
        margin-bottom: 6px;
        font-weight: 500;
    }
    .form-group input,
    .form-group textarea {
        width: 100%;
        padding: 10px 12px;
        border: 1px solid var(--line);
        border-radius: 6px;
    }
    .form-actions {
        display: flex;
        gap: 12px;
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
    }
    .btn-primary {
        background: var(--primary);
        border-color: var(--primary);
        color: #fff;
    }
    .alert {
        max-width: 760px;
        padding: 14px 16px;
        margin-bottom: 16px;
        border-radius: 8px;
    }
    .alert-error {
        color: #991b1b;
        background: #fee2e2;
        border: 1px solid #fecaca;
    }
</style>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
