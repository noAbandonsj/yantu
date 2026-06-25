<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="isEdit" value="${mode == 'edit'}" />
<c:set var="pageTitle" value="${isEdit ? '编辑错题 - 研途助手' : '新增错题 - 研途助手'}" />
<c:set var="formSubject" value="${not empty error ? param.subject : question.subject}" />
<c:set var="formQuestionText" value="${not empty error ? param.questionText : question.questionText}" />
<c:set var="formAnswerText" value="${not empty error ? param.answerText : question.answerText}" />
<c:set var="formAnalysisText" value="${not empty error ? param.analysisText : question.analysisText}" />
<c:set var="formDifficulty" value="${not empty error ? param.difficulty : question.difficulty}" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<h2>${isEdit ? '编辑错题' : '新增错题'}</h2>

<c:if test="${not empty error}">
    <div class="alert alert-error"><c:out value="${error}" /></div>
</c:if>

<form class="wrong-form" method="post" enctype="multipart/form-data"
      action="${ctx}${isEdit ? '/wrong-questions/edit' : '/wrong-questions/create'}?_csrf=${sessionScope.CSRF_TOKEN}">
    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
    <c:if test="${isEdit}">
        <input type="hidden" name="id" value="${question.id}">
    </c:if>

    <div class="form-row">
        <div class="form-group">
            <label for="subject">科目</label>
            <input id="subject" name="subject" maxlength="30" required
                   value="<c:out value='${formSubject}' />">
        </div>
        <div class="form-group">
            <label for="difficulty">难度</label>
            <select id="difficulty" name="difficulty">
                <option value="EASY" ${formDifficulty == 'EASY' ? 'selected' : ''}>简单</option>
                <option value="MEDIUM" ${empty formDifficulty || formDifficulty == 'MEDIUM' ? 'selected' : ''}>中等</option>
                <option value="HARD" ${formDifficulty == 'HARD' ? 'selected' : ''}>困难</option>
            </select>
        </div>
    </div>

    <div class="form-group">
        <label for="questionText">题干</label>
        <textarea id="questionText" name="questionText" rows="5"><c:out value="${formQuestionText}" /></textarea>
    </div>
    <div class="form-group">
        <label for="answerText">答案</label>
        <textarea id="answerText" name="answerText" rows="4"><c:out value="${formAnswerText}" /></textarea>
    </div>
    <div class="form-group">
        <label for="analysisText">解析</label>
        <textarea id="analysisText" name="analysisText" rows="4"><c:out value="${formAnalysisText}" /></textarea>
    </div>
    <div class="form-group">
        <label for="image">图片</label>
        <input id="image" name="image" type="file" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp">
    </div>
    <c:if test="${isEdit && not empty question.imagePath}">
        <div class="current-image">
            <img src="${ctx}/wrong-questions/image?id=${question.id}" alt="当前错题图片">
            <label>
                <input type="checkbox" name="removeImage">
                删除当前图片
            </label>
        </div>
    </c:if>

    <div class="form-actions">
        <button class="btn btn-primary" type="submit">${isEdit ? '保存修改' : '保存错题'}</button>
        <a class="btn" href="${ctx}/wrong-questions">返回列表</a>
    </div>
</form>

<style>
    .wrong-form {
        max-width: 860px;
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
    .form-group select,
    .form-group textarea {
        width: 100%;
        padding: 10px 12px;
        border: 1px solid var(--line);
        border-radius: 6px;
    }
    .current-image {
        display: grid;
        gap: 10px;
        margin-bottom: 16px;
    }
    .current-image img {
        max-width: 320px;
        max-height: 220px;
        border: 1px solid var(--line);
        border-radius: 6px;
        object-fit: contain;
        background: #fff;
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
        max-width: 860px;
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
