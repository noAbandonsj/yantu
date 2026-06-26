<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="管理后台 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>管理后台</h2>
        <p>用户与资料管理入口。</p>
    </div>
</div>

<div class="admin-cards">
    <a class="card" href="${ctx}/admin/users">
        <h3>用户管理</h3>
        <p>查看用户、启用或禁用账号。</p>
    </a>
    <a class="card" href="${ctx}/admin/resources">
        <h3>资料审核</h3>
        <p>审核、拒绝或下架学习资料。</p>
    </a>
    <a class="card" href="${ctx}/dashboard">
        <h3>返回前台</h3>
        <p>回到普通用户首页。</p>
    </a>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
