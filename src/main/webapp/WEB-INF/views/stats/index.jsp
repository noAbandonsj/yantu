<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="学习统计 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>学习统计</h2>
        <p>查看学习时长趋势、科目分布、打卡和计划完成情况。</p>
    </div>
</div>

<div class="alert alert-error stats-error" id="statsError" hidden></div>

<section class="overview-grid">
    <div class="stat-card">
        <div class="stat-label">今日学习</div>
        <div class="stat-value" id="todayMinutes">加载中...</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">本周学习</div>
        <div class="stat-value" id="weekMinutes">加载中...</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">本月学习</div>
        <div class="stat-value" id="monthMinutes">加载中...</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">连续打卡</div>
        <div class="stat-value" id="continuousCheckinDays">加载中...</div>
    </div>
</section>

<div class="stats-layout">
    <section class="chart-panel chart-panel-wide">
        <div class="panel-heading">
            <h3>最近 7 天学习趋势</h3>
        </div>
        <div class="chart-box" id="dailyChart"></div>
    </section>

    <section class="chart-panel">
        <div class="panel-heading">
            <h3>本月科目占比</h3>
        </div>
        <div class="chart-box" id="subjectsChart"></div>
    </section>

    <section class="chart-panel chart-panel-wide">
        <div class="panel-heading">
            <h3>最近 30 天打卡</h3>
        </div>
        <div class="chart-box chart-box-compact" id="checkinsChart"></div>
    </section>

    <section class="chart-panel chart-panel-wide">
        <div class="panel-heading">
            <h3>计划完成率</h3>
        </div>
        <div class="chart-box chart-box-compact" id="plansChart"></div>
        <div class="table-wrap">
            <table class="stats-table">
                <thead>
                <tr>
                    <th>计划</th>
                    <th>科目</th>
                    <th>状态</th>
                    <th>目标</th>
                    <th>实际</th>
                    <th>完成率</th>
                </tr>
                </thead>
                <tbody id="plansTableBody">
                <tr>
                    <td colspan="6">加载中...</td>
                </tr>
                </tbody>
            </table>
        </div>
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
    .overview-grid {
        display: grid;
        grid-template-columns: repeat(4, minmax(0, 1fr));
        gap: 16px;
        margin-bottom: 20px;
    }
    .stat-card,
    .chart-panel {
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .stat-card {
        padding: 18px;
    }
    .stat-label {
        color: var(--muted);
        font-size: 14px;
    }
    .stat-value {
        margin-top: 8px;
        color: var(--primary);
        font-size: 24px;
        font-weight: 700;
        line-height: 1.25;
    }
    .stats-layout {
        display: grid;
        grid-template-columns: minmax(0, 1.3fr) minmax(320px, 0.7fr);
        gap: 20px;
        align-items: start;
    }
    .chart-panel {
        padding: 18px;
    }
    .chart-panel-wide {
        grid-column: span 2;
    }
    .panel-heading {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 12px;
    }
    .panel-heading h3 {
        margin: 0;
        font-size: 18px;
    }
    .chart-box {
        width: 100%;
        height: 320px;
        min-height: 320px;
    }
    .chart-box-compact {
        height: 260px;
        min-height: 260px;
    }
    .chart-empty {
        height: 100%;
        display: flex;
        align-items: center;
        justify-content: center;
        color: var(--muted);
        background: #f8fafc;
        border: 1px dashed var(--line);
        border-radius: 6px;
    }
    .table-wrap {
        margin-top: 16px;
        overflow-x: auto;
    }
    .stats-table {
        width: 100%;
        border-collapse: collapse;
    }
    .stats-table th,
    .stats-table td {
        padding: 10px 8px;
        border-bottom: 1px solid var(--line);
        text-align: left;
        white-space: nowrap;
    }
    .stats-table th {
        color: var(--muted);
        font-weight: 500;
    }
    .progress-track {
        width: 120px;
        height: 8px;
        overflow: hidden;
        background: #eef2f7;
        border-radius: 999px;
    }
    .progress-bar {
        height: 100%;
        background: var(--primary);
    }
    .alert {
        padding: 14px 16px;
        margin-bottom: 16px;
        background: var(--panel);
        border: 1px solid var(--line);
        border-radius: 8px;
    }
    .alert-error {
        color: #991b1b;
        background: #fee2e2;
        border-color: #fecaca;
    }
    @media (max-width: 1100px) {
        .overview-grid,
        .stats-layout {
            grid-template-columns: repeat(2, minmax(0, 1fr));
        }
    }
    @media (max-width: 720px) {
        .overview-grid,
        .stats-layout {
            grid-template-columns: 1fr;
        }
        .chart-panel-wide {
            grid-column: span 1;
        }
        .stat-value {
            font-size: 20px;
        }
    }
</style>

<script src="${ctx}/static/vendor/echarts/echarts.min.js"></script>
<script src="${ctx}/static/js/stats.js"></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
