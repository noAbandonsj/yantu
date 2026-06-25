<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="学习计划 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>学习计划</h2>
        <p>按科目安排每日目标，并跟踪完成进度。</p>
    </div>
    <a class="btn btn-primary" href="${ctx}/plans/create">新增计划</a>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/plans">
    <select name="status">
        <option value="">全部状态</option>
        <option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>进行中</option>
        <option value="PAUSED" ${status == 'PAUSED' ? 'selected' : ''}>已暂停</option>
        <option value="COMPLETED" ${status == 'COMPLETED' ? 'selected' : ''}>已完成</option>
    </select>
    <input type="text" name="subject" value="<c:out value='${subject}' />" placeholder="科目">
    <button class="btn" type="submit">筛选</button>
</form>

<div class="plan-list">
    <c:forEach items="${pageResult.items}" var="plan">
        <article class="plan-card">
            <div class="plan-main">
                <h3><c:out value="${plan.planName}" /></h3>
                <p><c:out value="${plan.subject}" /> · 每日 <c:out value="${plan.targetMinutesPerDay}" /> 分钟</p>
                <p><c:out value="${plan.startDate}" /> 至 <c:out value="${plan.targetDate}" /></p>
                <p>状态：<c:out value="${plan.status}" /> · 完成率：<c:out value="${plan.progressPercent}" />%</p>
            </div>
            <div class="plan-actions">
                <a class="btn" href="${ctx}/plans/edit?id=${plan.id}">编辑</a>
                <form method="post" action="${ctx}/plans/status">
                    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
                    <input type="hidden" name="id" value="${plan.id}">
                    <select name="status">
                        <option value="ACTIVE" ${plan.status == 'ACTIVE' ? 'selected' : ''}>进行中</option>
                        <option value="PAUSED" ${plan.status == 'PAUSED' ? 'selected' : ''}>暂停</option>
                        <option value="COMPLETED" ${plan.status == 'COMPLETED' ? 'selected' : ''}>完成</option>
                    </select>
                    <button class="btn" type="submit">更新</button>
                </form>
                <form method="post" action="${ctx}/plans/delete" onsubmit="return confirm('确认删除该计划？');">
                    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
                    <input type="hidden" name="id" value="${plan.id}">
                    <button class="btn btn-danger" type="submit">删除</button>
                </form>
            </div>
        </article>
    </c:forEach>
    <c:if test="${empty pageResult.items}">
        <div class="empty-state">暂无学习计划</div>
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
    .page-heading p {
        margin: 0;
        color: var(--muted);
    }
    .filter-bar {
        display: flex;
        gap: 12px;
        margin-bottom: 16px;
    }
    .filter-bar input,
    .filter-bar select,
    .plan-actions select {
        padding: 9px 10px;
        border: 1px solid var(--line);
        border-radius: 6px;
    }
    .plan-list {
        display: grid;
        gap: 12px;
    }
    .plan-card {
        display: flex;
        justify-content: space-between;
        gap: 20px;
        padding: 18px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .plan-card h3 {
        margin: 0 0 8px;
    }
    .plan-card p {
        margin: 4px 0;
        color: var(--muted);
    }
    .plan-actions {
        display: flex;
        align-items: center;
        gap: 8px;
        flex-wrap: wrap;
        justify-content: flex-end;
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
