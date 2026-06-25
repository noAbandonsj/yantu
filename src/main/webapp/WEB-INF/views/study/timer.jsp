<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="番茄钟 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>番茄钟</h2>
        <p>选择科目和计划，开始一次专注学习。</p>
    </div>
</div>

<div class="timer-layout">
    <section class="timer-panel">
        <div class="timer-display" id="timerDisplay">--:--</div>
        <div class="timer-meta" id="timerMeta">暂无运行中的番茄钟</div>
        <div class="timer-actions">
            <button class="btn btn-primary" id="completeTimerBtn" type="button" disabled>完成</button>
            <button class="btn" id="cancelTimerBtn" type="button" disabled>取消</button>
        </div>
        <div class="timer-message" id="timerMessage"></div>
    </section>

    <section class="form-panel">
        <h3>开始番茄钟</h3>
        <form id="timerStartForm">
            <div class="form-group">
                <label for="planId">学习计划</label>
                <select id="planId" name="planId">
                    <option value="">不关联计划</option>
                    <c:forEach items="${activePlans}" var="plan">
                        <option value="${plan.id}" data-subject="<c:out value='${plan.subject}' />">
                            <c:out value="${plan.planName}" /> / <c:out value="${plan.subject}" />
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="form-group">
                <label for="subject">科目</label>
                <input id="subject" name="subject" maxlength="30" required placeholder="数学 / 英语 / 政治 / 专业课">
            </div>
            <div class="form-group">
                <label for="plannedMinutes">番茄钟分钟</label>
                <input id="plannedMinutes" name="plannedMinutes" type="number" min="1" max="180" value="25" required>
            </div>
            <button class="btn btn-primary" id="startTimerBtn" type="submit">开始</button>
        </form>
    </section>
</div>

<style>
    .page-heading {
        margin-bottom: 20px;
    }
    .page-heading h2 {
        margin: 0 0 6px;
    }
    .page-heading p {
        margin: 0;
        color: var(--muted);
    }
    .timer-layout {
        display: grid;
        grid-template-columns: minmax(280px, 420px) minmax(320px, 520px);
        gap: 20px;
        align-items: start;
    }
    .timer-panel,
    .form-panel {
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
        padding: 24px;
    }
    .timer-display {
        font-size: 56px;
        font-weight: 700;
        color: var(--primary);
        font-variant-numeric: tabular-nums;
        line-height: 1.1;
    }
    .timer-meta {
        min-height: 24px;
        margin: 12px 0 20px;
        color: var(--muted);
    }
    .timer-actions,
    .form-actions {
        display: flex;
        gap: 12px;
        flex-wrap: wrap;
    }
    .timer-message {
        min-height: 22px;
        margin-top: 14px;
        color: var(--muted);
    }
    .form-panel h3 {
        margin: 0 0 16px;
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
    .form-group select {
        width: 100%;
        padding: 10px 12px;
        border: 1px solid var(--line);
        border-radius: 6px;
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
    .btn:disabled {
        opacity: 0.55;
        cursor: not-allowed;
    }
    .btn-primary {
        background: var(--primary);
        border-color: var(--primary);
        color: #fff;
    }
</style>

<script src="${ctx}/static/js/timer.js"></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
