<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>注册 - 研途助手</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <style>
        .register-container {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            background: var(--bg);
        }
        .register-box {
            width: 420px;
            padding: 40px;
            background: var(--panel);
            border: 1px solid var(--line);
            border-radius: 8px;
        }
        .register-box h1 {
            margin: 0 0 8px;
            font-size: 24px;
            text-align: center;
        }
        .register-box .subtitle {
            text-align: center;
            color: var(--muted);
            margin-bottom: 24px;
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
        .form-hint {
            font-size: 12px;
            color: var(--muted);
            margin-top: 4px;
        }
        .btn-register {
            width: 100%;
            padding: 12px;
            background: var(--primary);
            color: #fff;
            border: none;
            border-radius: 6px;
            font-size: 16px;
            cursor: pointer;
        }
        .btn-register:hover {
            opacity: 0.9;
        }
        .btn-register:disabled {
            opacity: 0.6;
            cursor: not-allowed;
        }
        .error-msg {
            color: #e74c3c;
            margin-bottom: 16px;
            text-align: center;
        }
        .login-link {
            text-align: center;
            margin-top: 16px;
            color: var(--muted);
        }
        .login-link a {
            color: var(--primary);
        }
    </style>
    <script>
        window.APP_CONTEXT = '${ctx}';
        window.CSRF_TOKEN = '<c:out value="${sessionScope.CSRF_TOKEN}" />';
    </script>
</head>
<body>
<div class="register-container">
    <div class="register-box">
        <h1>研途助手</h1>
        <p class="subtitle">创建新账号</p>

        <c:if test="${not empty error}">
            <p class="error-msg"><c:out value="${error}" /></p>
        </c:if>

        <form method="post" action="${ctx}/auth/register" id="registerForm">
            <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
            <div class="form-group">
                <label for="username">用户名</label>
                <input type="text" id="username" name="username" required
                       value="<c:out value='${username}' />"
                       placeholder="4~30位，字母、数字或下划线">
                <p class="form-hint">4~30位，只能包含字母、数字和下划线</p>
            </div>
            <div class="form-group">
                <label for="password">密码</label>
                <input type="password" id="password" name="password" required
                       placeholder="8~30位，至少包含字母和数字">
                <p class="form-hint">8~30位，必须包含字母和数字</p>
            </div>
            <div class="form-group">
                <label for="confirmPassword">确认密码</label>
                <input type="password" id="confirmPassword" name="confirmPassword" required
                       placeholder="再次输入密码">
            </div>
            <div class="form-group">
                <label for="nickname">昵称</label>
                <input type="text" id="nickname" name="nickname" required
                       value="<c:out value='${nickname}' />"
                       placeholder="1~50位">
            </div>
            <div class="form-group">
                <label for="email">邮箱（选填）</label>
                <input type="email" id="email" name="email"
                       value="<c:out value='${email}' />"
                       placeholder="请输入邮箱">
            </div>
            <button type="submit" class="btn-register" id="btnRegister">注 册</button>
        </form>

        <p class="login-link">
            已有账号？<a href="${ctx}/auth/login">立即登录</a>
        </p>
    </div>
</div>
<script>
document.getElementById('registerForm').addEventListener('submit', function() {
    var btn = document.getElementById('btnRegister');
    btn.disabled = true;
    btn.textContent = '注册中...';
});
</script>
</body>
</html>
