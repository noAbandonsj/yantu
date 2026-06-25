<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="首页 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<h2>欢迎回来，<c:out value="${loginUser.nickname}" /></h2>

<div class="dashboard-grid">
    <div class="stat-card">
        <div class="stat-icon">📚</div>
        <div class="stat-info">
            <div class="stat-value" id="todayMinutes"><c:out value="${todayMinutes}" /> 分钟</div>
            <div class="stat-label">今日学习</div>
        </div>
    </div>
    <div class="stat-card">
        <div class="stat-icon">📅</div>
        <div class="stat-info">
            <div class="stat-value" id="weekMinutes"><c:out value="${weekMinutes}" /> 分钟</div>
            <div class="stat-label">本周学习</div>
        </div>
    </div>
    <div class="stat-card">
        <div class="stat-icon">🔥</div>
        <div class="stat-info">
            <div class="stat-value" id="checkinDays"><c:out value="${checkinDays}" /> 天</div>
            <div class="stat-label">连续打卡</div>
        </div>
    </div>
</div>

<div class="quick-links">
    <h3>快捷入口</h3>
    <div class="links-grid">
        <a href="${ctx}/plans" class="quick-link">
            <span class="link-icon">📝</span>
            <span>学习计划</span>
        </a>
        <a href="${ctx}/study/timer" class="quick-link">
            <span class="link-icon">⏱️</span>
            <span>番茄钟</span>
        </a>
        <a href="${ctx}/checkin" class="quick-link">
            <span class="link-icon">✅</span>
            <span>每日打卡</span>
        </a>
        <a href="${ctx}/wrong-questions" class="quick-link">
            <span class="link-icon">❌</span>
            <span>错题本</span>
        </a>
        <a href="${ctx}/resources" class="quick-link">
            <span class="link-icon">📁</span>
            <span>资料中心</span>
        </a>
        <a href="${ctx}/stats" class="quick-link">
            <span class="link-icon">📊</span>
            <span>学习统计</span>
        </a>
    </div>
</div>

<style>
    .dashboard-grid {
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: 20px;
        margin: 24px 0;
    }
    .stat-card {
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
        padding: 24px;
        display: flex;
        align-items: center;
        gap: 16px;
    }
    .stat-icon {
        font-size: 32px;
    }
    .stat-value {
        font-size: 28px;
        font-weight: 700;
        color: var(--primary);
    }
    .stat-label {
        color: var(--muted);
        font-size: 14px;
    }
    .quick-links {
        margin-top: 32px;
    }
    .quick-links h3 {
        margin: 0 0 16px;
        font-size: 18px;
    }
    .links-grid {
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: 16px;
    }
    .quick-link {
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
        padding: 20px;
        display: flex;
        align-items: center;
        gap: 12px;
        transition: all 0.2s;
    }
    .quick-link:hover {
        border-color: var(--primary);
        box-shadow: 0 2px 8px rgba(36, 107, 254, 0.1);
    }
    .link-icon {
        font-size: 24px;
    }
</style>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
