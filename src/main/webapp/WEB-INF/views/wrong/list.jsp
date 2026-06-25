<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="错题本 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>错题本</h2>
        <p>按科目、掌握状态和关键词整理复盘内容。</p>
    </div>
    <a class="btn btn-primary" href="${ctx}/wrong-questions/create">新增错题</a>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/wrong-questions">
    <input type="text" name="subject" value="<c:out value='${subject}' />" placeholder="科目">
    <select name="masteryStatus">
        <option value="">全部掌握状态</option>
        <option value="UNREVIEWED" ${masteryStatus == 'UNREVIEWED' ? 'selected' : ''}>未复习</option>
        <option value="REVIEWING" ${masteryStatus == 'REVIEWING' ? 'selected' : ''}>复习中</option>
        <option value="MASTERED" ${masteryStatus == 'MASTERED' ? 'selected' : ''}>已掌握</option>
    </select>
    <input type="text" name="keyword" value="<c:out value='${keyword}' />" placeholder="关键词">
    <button class="btn" type="submit">筛选</button>
</form>

<div class="wrong-list">
    <c:forEach items="${pageResult.items}" var="question">
        <article class="wrong-card">
            <div class="wrong-content">
                <div class="wrong-meta">
                    <span><c:out value="${question.subject}" /></span>
                    <span><c:out value="${question.difficulty}" /></span>
                    <span><c:out value="${question.masteryStatus}" /></span>
                </div>
                <h3><c:out value="${question.questionText}" /></h3>
                <c:if test="${not empty question.answerText}">
                    <p>答案：<c:out value="${question.answerText}" /></p>
                </c:if>
                <c:if test="${not empty question.analysisText}">
                    <p>解析：<c:out value="${question.analysisText}" /></p>
                </c:if>
                <c:if test="${not empty question.imagePath}">
                    <img class="wrong-thumb" src="${ctx}/wrong-questions/image?id=${question.id}" alt="错题图片">
                </c:if>
            </div>
            <div class="wrong-actions">
                <a class="btn" href="${ctx}/wrong-questions/edit?id=${question.id}">编辑</a>
                <form method="post" action="${ctx}/wrong-questions/mastery">
                    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
                    <input type="hidden" name="id" value="${question.id}">
                    <select name="masteryStatus">
                        <option value="UNREVIEWED" ${question.masteryStatus == 'UNREVIEWED' ? 'selected' : ''}>未复习</option>
                        <option value="REVIEWING" ${question.masteryStatus == 'REVIEWING' ? 'selected' : ''}>复习中</option>
                        <option value="MASTERED" ${question.masteryStatus == 'MASTERED' ? 'selected' : ''}>已掌握</option>
                    </select>
                    <button class="btn" type="submit">更新</button>
                </form>
                <form method="post" action="${ctx}/wrong-questions/delete" onsubmit="return confirm('确认删除该错题？');">
                    <input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">
                    <input type="hidden" name="id" value="${question.id}">
                    <button class="btn btn-danger" type="submit">删除</button>
                </form>
            </div>
        </article>
    </c:forEach>
    <c:if test="${empty pageResult.items}">
        <div class="empty-state">暂无错题</div>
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
        flex-wrap: wrap;
    }
    .filter-bar input,
    .filter-bar select,
    .wrong-actions select {
        padding: 9px 10px;
        border: 1px solid var(--line);
        border-radius: 6px;
    }
    .wrong-list {
        display: grid;
        gap: 12px;
    }
    .wrong-card {
        display: grid;
        grid-template-columns: minmax(0, 1fr) auto;
        gap: 20px;
        padding: 18px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .wrong-meta {
        display: flex;
        gap: 8px;
        color: var(--muted);
        font-size: 13px;
    }
    .wrong-card h3 {
        margin: 8px 0;
        font-size: 18px;
    }
    .wrong-card p {
        margin: 6px 0;
        color: var(--muted);
    }
    .wrong-thumb {
        max-width: 220px;
        max-height: 160px;
        margin-top: 10px;
        border: 1px solid var(--line);
        border-radius: 6px;
        object-fit: contain;
        background: #fff;
    }
    .wrong-actions {
        display: flex;
        align-items: flex-start;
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
