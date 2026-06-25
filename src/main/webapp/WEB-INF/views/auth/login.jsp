<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 - 研途助手</title>
    <link rel="stylesheet" href="${ctx}/static/css/common.css">
    <style>
        .login-container {
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            background: var(--bg);
        }
        .login-box {
            width: 380px;
            padding: 40px;
            background: var(--panel);
            border: 1px solid var(--line);
            border-radius: 8px;
        }
        .login-box h1 {
            margin: 0 0 8px;
            font-size: 24px;
            text-align: center;
        }
        .login-box .subtitle {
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
        .btn-login {
            width: 100%;
            padding: 12px;
            background: var(--primary);
            color: #fff;
            border: none;
            border-radius: 6px;
            font-size: 16px;
            cursor: pointer;
        }
        .btn-login:hover {
            opacity: 0.9;
        }
        .btn-login:disabled {
            opacity: 0.6;
            cursor: not-allowed;
        }
        .error-msg {
            color: #e74c3c;
            margin-bottom: 16px;
            text-align: center;
        }
        .register-link {
            text-align: center;
            margin-top: 16px;
            color: var(--muted);
        }
        .register-link a {
            color: var(--primary);
        }
    </style>
    <script>
        window.APP_CONTEXT = '${ctx}';
        window.CSRF_TOKEN = '<c:out value="${sessionScope.CSRF_TOKEN}" />';
    </script>
</head>
<body>
<div class="login-container">
    <div class="login-box">
        <h1>研途助手</h1>
        <p class="subtitle">大学生考研学习管理平台</p>

        <c:if test="${not empty error}">
            <p class="error-msg"><c:out value="${error}" /></p>
        </c:if>

        <form method="post" action="${ctx}/auth/login" id="loginForm">
            <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
            <div class="form-group">
                <label for="username">用户名</label>
                <input type="text" id="username" name="username" required
                       value="<c:out value='${username}' />"
                       placeholder="请输入用户名">
            </div>
            <div class="form-group">
                <label for="password">密码</label>
                <input type="password" id="password" name="password" required
                       placeholder="请输入密码">
            </div>
            <button type="submit" class="btn-login" id="btnLogin">登 录</button>
        </form>

        <p class="register-link">
            还没有账号？<a href="${ctx}/auth/register">立即注册</a>
        </p>
    </div>
</div>
<script>
document.getElementById('loginForm').addEventListener('submit', function() {
    var btn = document.getElementById('btnLogin');
    btn.disabled = true;
    btn.textContent = '登录中...';
});
</script>
</body>
</html>
