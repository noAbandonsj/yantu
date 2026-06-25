<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="isEdit" value="${mode == 'edit'}" />
<c:set var="pageTitle" value="${isEdit ? '编辑计划 - 研途助手' : '新增计划 - 研途助手'}" />
<c:set var="formPlanName" value="${not empty error ? param.planName : plan.planName}" />
<c:set var="formSubject" value="${not empty error ? param.subject : plan.subject}" />
<c:set var="formTargetMinutesPerDay" value="${not empty error ? param.targetMinutesPerDay : plan.targetMinutesPerDay}" />
<c:set var="formStartDate" value="${not empty error ? param.startDate : plan.startDate}" />
<c:set var="formTargetDate" value="${not empty error ? param.targetDate : plan.targetDate}" />
<c:set var="formRemark" value="${not empty error ? param.remark : plan.remark}" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<h2>${isEdit ? '编辑计划' : '新增计划'}</h2>

<c:if test="${not empty error}">
    <div class="alert alert-error"><c:out value="${error}" /></div>
</c:if>

<form class="plan-form" method="post" action="${ctx}${isEdit ? '/plans/edit' : '/plans/create'}">
    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
    <c:if test="${isEdit}">
        <input type="hidden" name="id" value="${plan.id}">
    </c:if>
    <div class="form-group">
        <label for="planName">计划名称</label>
        <input id="planName" name="planName" required maxlength="100"
               value="<c:out value='${formPlanName}' />"
               placeholder="例如：数学强化复习">
    </div>
    <div class="form-group">
        <label for="subject">科目</label>
        <input id="subject" name="subject" required maxlength="30"
               value="<c:out value='${formSubject}' />"
               placeholder="数学 / 英语 / 政治 / 专业课">
    </div>
    <div class="form-group">
        <label for="targetMinutesPerDay">每日目标分钟</label>
        <input id="targetMinutesPerDay" name="targetMinutesPerDay" type="number" min="1" max="1440" required
               value="<c:out value='${formTargetMinutesPerDay}' />">
    </div>
    <div class="form-row">
        <div class="form-group">
            <label for="startDate">开始日期</label>
            <input id="startDate" name="startDate" type="date" required
                   value="<c:out value='${formStartDate}' />">
        </div>
        <div class="form-group">
            <label for="targetDate">目标日期</label>
            <input id="targetDate" name="targetDate" type="date" required
                   value="<c:out value='${formTargetDate}' />">
        </div>
    </div>
    <div class="form-group">
        <label for="remark">备注</label>
        <textarea id="remark" name="remark" maxlength="500" rows="4"><c:out value="${formRemark}" /></textarea>
    </div>
    <div class="form-actions">
        <button class="btn btn-primary" type="submit">${isEdit ? '保存修改' : '创建计划'}</button>
        <a class="btn" href="${ctx}/plans">返回列表</a>
    </div>
</form>

<style>
    .plan-form {
        max-width: 720px;
        padding: 24px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .form-row {
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
        gap: 16px;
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
        max-width: 720px;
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
