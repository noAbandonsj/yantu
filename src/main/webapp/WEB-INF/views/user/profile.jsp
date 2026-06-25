<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="个人资料 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<h2>个人资料</h2>

<c:if test="${not empty success}">
    <div class="alert alert-success"><c:out value="${success}" /></div>
</c:if>
<c:if test="${not empty error}">
    <div class="alert alert-error"><c:out value="${error}" /></div>
</c:if>

<div class="card" style="max-width: 600px;">
    <h3>基本信息</h3>
    <form method="post" action="${ctx}/user/profile">
        <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
        <div class="form-group">
            <label>用户名</label>
            <input type="text" value="<c:out value='${user.username}' />" disabled>
            <p class="form-hint">用户名不可修改</p>
        </div>
        <div class="form-group">
            <label for="nickname">昵称</label>
            <input type="text" id="nickname" name="nickname" required
                   value="<c:out value='${user.nickname}' />"
                   maxlength="50">
        </div>
        <div class="form-group">
            <label for="email">邮箱</label>
            <input type="email" id="email" name="email"
                   value="<c:out value='${user.email}' />"
                   placeholder="选填">
        </div>
        <button type="submit" class="btn btn-primary">保存修改</button>
    </form>
</div>

<div class="card" style="max-width: 600px; margin-top: 24px;">
    <h3>修改密码</h3>
    <form method="post" action="${ctx}/user/password" id="passwordForm">
        <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
        <div class="form-group">
            <label for="oldPassword">原密码</label>
            <input type="password" id="oldPassword" name="oldPassword" required>
        </div>
        <div class="form-group">
            <label for="newPassword">新密码</label>
            <input type="password" id="newPassword" name="newPassword" required
                   placeholder="8~30位，至少包含字母和数字">
        </div>
        <div class="form-group">
            <label for="confirmPassword">确认新密码</label>
            <input type="password" id="confirmPassword" name="confirmPassword" required>
        </div>
        <button type="submit" class="btn btn-primary">修改密码</button>
    </form>
</div>

<style>
    .card {
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
        padding: 24px;
    }
    .card h3 {
        margin: 0 0 20px;
        font-size: 18px;
    }
    .form-group {
        margin-bottom: 16px;
    }
    .form-group label {
        display: block;
        margin-bottom: 6px;
        font-weight: 500;
    }
    .form-group input {
        width: 100%;
        padding: 10px 12px;
        border: 1px solid var(--line);
        border-radius: 6px;
        font-size: 14px;
    }
    .form-group input:focus {
        outline: none;
        border-color: var(--primary);
    }
    .form-group input:disabled {
        background: #f5f5f5;
        color: var(--muted);
    }
    .form-hint {
        font-size: 12px;
        color: var(--muted);
        margin-top: 4px;
    }
    .btn {
        padding: 10px 20px;
        border: none;
        border-radius: 6px;
        font-size: 14px;
        cursor: pointer;
    }
    .btn-primary {
        background: var(--primary);
        color: #fff;
    }
    .btn-primary:hover {
        opacity: 0.9;
    }
    .alert {
        padding: 12px 16px;
        border-radius: 6px;
        margin-bottom: 16px;
    }
    .alert-success {
        background: #d4edda;
        color: #155724;
        border: 1px solid #c3e6cb;
    }
    .alert-error {
        background: #f8d7da;
        color: #721c24;
        border: 1px solid #f5c6cb;
    }
</style>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
