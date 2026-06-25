<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="每日打卡 - 研途助手" />
<c:set var="formSubject" value="${not empty error ? param.subject : ''}" />
<c:set var="formStudyDate" value="${not empty error ? param.studyDate : today}" />
<c:set var="formDurationMinutes" value="${not empty error ? param.durationMinutes : ''}" />
<c:set var="formNote" value="${not empty error ? param.note : ''}" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>每日打卡</h2>
        <p>今天是 <c:out value="${today}" />，已连续打卡 <c:out value="${checkinDays}" /> 天。</p>
    </div>
</div>

<c:if test="${success == 'record'}">
    <div class="alert alert-success">学习记录已保存</div>
</c:if>
<c:if test="${success == 'checkin'}">
    <div class="alert alert-success">打卡成功</div>
</c:if>
<c:if test="${not empty error}">
    <div class="alert alert-error"><c:out value="${error}" /></div>
</c:if>

<div class="checkin-layout">
    <section class="form-panel">
        <h3>今日打卡</h3>
        <form id="checkinForm">
            <div class="form-group">
                <label for="checkinNote">打卡备注</label>
                <textarea id="checkinNote" name="note" maxlength="200" rows="3"></textarea>
            </div>
            <button class="btn btn-primary" type="submit">打卡</button>
            <span class="inline-message" id="checkinMessage"></span>
        </form>
    </section>

    <section class="form-panel">
        <h3>手工学习记录</h3>
        <form method="post" action="${ctx}/study-record/manual">
            <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
            <div class="form-group">
                <label for="planId">学习计划</label>
                <select id="planId" name="planId">
                    <option value="">不关联计划</option>
                    <c:forEach items="${activePlans}" var="plan">
                        <option value="${plan.id}" ${param.planId == plan.id ? 'selected' : ''}>
                            <c:out value="${plan.planName}" /> / <c:out value="${plan.subject}" />
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label for="subject">科目</label>
                    <input id="subject" name="subject" maxlength="30" required
                           value="<c:out value='${formSubject}' />">
                </div>
                <div class="form-group">
                    <label for="studyDate">学习日期</label>
                    <input id="studyDate" name="studyDate" type="date" required
                           value="<c:out value='${formStudyDate}' />">
                </div>
            </div>
            <div class="form-group">
                <label for="durationMinutes">学习分钟</label>
                <input id="durationMinutes" name="durationMinutes" type="number" min="1" max="720" required
                       value="<c:out value='${formDurationMinutes}' />">
            </div>
            <div class="form-group">
                <label for="note">学习备注</label>
                <textarea id="note" name="note" maxlength="500" rows="3"><c:out value="${formNote}" /></textarea>
            </div>
            <button class="btn btn-primary" type="submit">保存记录</button>
        </form>
    </section>
</div>

<section class="history-panel">
    <h3>最近学习记录</h3>
    <c:if test="${empty recentRecords}">
        <div class="empty-state">暂无学习记录</div>
    </c:if>
    <c:if test="${not empty recentRecords}">
        <table class="record-table">
            <thead>
            <tr>
                <th>时间</th>
                <th>科目</th>
                <th>类型</th>
                <th>状态</th>
                <th>分钟</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${recentRecords}" var="record">
                <tr>
                    <td><c:out value="${record.startTime}" /></td>
                    <td><c:out value="${record.subject}" /></td>
                    <td><c:out value="${record.recordType}" /></td>
                    <td><c:out value="${record.status}" /></td>
                    <td><c:out value="${record.durationMinutes}" /></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:if>
</section>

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
    .checkin-layout {
        display: grid;
        grid-template-columns: minmax(280px, 420px) minmax(360px, 640px);
        gap: 20px;
        align-items: start;
    }
    .form-panel,
    .history-panel {
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
        padding: 20px;
    }
    .form-panel h3,
    .history-panel h3 {
        margin: 0 0 16px;
    }
    .form-row {
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
        gap: 12px;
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
    .form-group select,
    .form-group textarea {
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
    .btn-primary {
        background: var(--primary);
        border-color: var(--primary);
        color: #fff;
    }
    .inline-message {
        margin-left: 12px;
        color: var(--muted);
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
    .alert-error {
        color: #991b1b;
        background: #fee2e2;
        border-color: #fecaca;
    }
    .history-panel {
        margin-top: 20px;
    }
    .record-table {
        width: 100%;
        border-collapse: collapse;
    }
    .record-table th,
    .record-table td {
        padding: 10px 8px;
        border-bottom: 1px solid var(--line);
        text-align: left;
    }
    .record-table th {
        color: var(--muted);
        font-weight: 500;
    }
</style>

<script>
    const checkinForm = document.getElementById('checkinForm');
    const checkinMessage = document.getElementById('checkinMessage');

    checkinForm.addEventListener('submit', async (event) => {
        event.preventDefault();
        checkinMessage.textContent = '提交中...';
        try {
            const response = await fetch(`${window.APP_CONTEXT}/api/checkin`, {
                method: 'POST',
                headers: {
                    'X-CSRF-Token': window.CSRF_TOKEN,
                    'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
                },
                body: new URLSearchParams(new FormData(checkinForm))
            });
            const body = await response.json();
            if (!response.ok || !body.success) {
                throw new Error(body.message || '打卡失败');
            }
            window.location.href = `${window.APP_CONTEXT}/checkin?success=checkin`;
        } catch (error) {
            checkinMessage.textContent = error.message;
        }
    });
</script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
