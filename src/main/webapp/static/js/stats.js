(function () {
  const charts = [];

  document.addEventListener('DOMContentLoaded', () => {
    loadStats();
    window.addEventListener('resize', () => {
      charts.forEach((chart) => chart.resize());
    });
  });

  async function loadStats() {
    const tasks = [
      loadOverview(),
      loadDailyChart(),
      loadSubjectsChart(),
      loadCheckinsChart(),
      loadPlans()
    ];
    const results = await Promise.allSettled(tasks);
    const failed = results.find((result) => result.status === 'rejected');
    if (failed) {
      showError(failed.reason.message || '统计数据加载失败');
    }
  }

  async function loadOverview() {
    const overview = await getJson('/api/stats/overview');
    setText('todayMinutes', formatMinutes(overview.todayMinutes));
    setText('weekMinutes', formatMinutes(overview.weekMinutes));
    setText('monthMinutes', formatMinutes(overview.monthMinutes));
    setText('continuousCheckinDays', `${overview.continuousCheckinDays} 天`);
  }

  async function loadDailyChart() {
    const daily = await getJson('/api/stats/daily?days=7');
    const dates = daily.map((item) => item.date.slice(5));
    const minutes = daily.map((item) => item.minutes);
    renderChart('dailyChart', {
      tooltip: {
        trigger: 'axis',
        formatter(params) {
          const item = params[0];
          return `${escapeHtml(item.axisValue)}<br>学习时长：${formatMinutes(item.value)}`;
        }
      },
      grid: { left: 48, right: 24, top: 28, bottom: 36 },
      xAxis: { type: 'category', boundaryGap: false, data: dates },
      yAxis: { type: 'value', minInterval: 1, axisLabel: { formatter: '{value} 分钟' } },
      series: [{
        name: '学习时长',
        type: 'line',
        smooth: true,
        areaStyle: {},
        data: minutes
      }]
    }, daily.length === 0 ? '暂无学习记录' : null);
  }

  async function loadSubjectsChart() {
    const subjects = await getJson('/api/stats/subjects?range=month');
    renderChart('subjectsChart', {
      tooltip: {
        trigger: 'item',
        formatter(params) {
          return `${escapeHtml(params.name)}：${formatMinutes(params.value)}`;
        }
      },
      legend: { bottom: 0, type: 'scroll' },
      series: [{
        name: '科目占比',
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        data: subjects.map((item) => ({
          name: item.subject,
          value: item.minutes
        }))
      }]
    }, subjects.length === 0 ? '本月暂无已完成学习记录' : null);
  }

  async function loadCheckinsChart() {
    const checkins = await getJson('/api/stats/checkins?days=30');
    renderChart('checkinsChart', {
      tooltip: {
        trigger: 'axis',
        formatter(params) {
          const item = params[0];
          return `${escapeHtml(item.axisValue)}<br>${item.value === 1 ? '已打卡' : '未打卡'}`;
        }
      },
      grid: { left: 36, right: 20, top: 24, bottom: 44 },
      xAxis: {
        type: 'category',
        data: checkins.map((item) => item.date.slice(5)),
        axisLabel: { interval: 4 }
      },
      yAxis: {
        type: 'value',
        min: 0,
        max: 1,
        interval: 1,
        axisLabel: {
          formatter(value) {
            return value === 1 ? '已打卡' : '';
          }
        }
      },
      series: [{
        name: '打卡',
        type: 'bar',
        barMaxWidth: 14,
        data: checkins.map((item) => item.checked ? 1 : 0)
      }]
    }, checkins.length === 0 ? '暂无打卡数据' : null);
  }

  async function loadPlans() {
    const plans = await getJson('/api/stats/plans');
    renderPlansChart(plans);
    renderPlansTable(plans);
  }

  function renderPlansChart(plans) {
    renderChart('plansChart', {
      tooltip: {
        trigger: 'axis',
        formatter(params) {
          const item = params[0];
          return `${escapeHtml(item.axisValue)}<br>完成率：${item.value}%`;
        }
      },
      grid: { left: 48, right: 24, top: 24, bottom: 48 },
      xAxis: {
        type: 'category',
        data: plans.map((item) => item.planName),
        axisLabel: { interval: 0, rotate: plans.length > 4 ? 25 : 0 }
      },
      yAxis: { type: 'value', min: 0, max: 100, axisLabel: { formatter: '{value}%' } },
      series: [{
        name: '完成率',
        type: 'bar',
        barMaxWidth: 32,
        data: plans.map((item) => item.progressPercent)
      }]
    }, plans.length === 0 ? '暂无学习计划' : null);
  }

  function renderPlansTable(plans) {
    const body = document.getElementById('plansTableBody');
    if (!body) {
      return;
    }
    body.textContent = '';
    if (plans.length === 0) {
      const row = document.createElement('tr');
      const cell = document.createElement('td');
      cell.colSpan = 6;
      cell.textContent = '暂无学习计划';
      row.appendChild(cell);
      body.appendChild(row);
      return;
    }
    plans.forEach((plan) => {
      const row = document.createElement('tr');
      appendCell(row, plan.planName);
      appendCell(row, plan.subject);
      appendCell(row, plan.status);
      appendCell(row, formatMinutes(plan.targetMinutes));
      appendCell(row, formatMinutes(plan.actualMinutes));
      const progressCell = document.createElement('td');
      const label = document.createElement('div');
      label.textContent = `${plan.progressPercent}%`;
      const track = document.createElement('div');
      track.className = 'progress-track';
      const bar = document.createElement('div');
      bar.className = 'progress-bar';
      bar.style.width = `${Math.min(plan.progressPercent, 100)}%`;
      track.appendChild(bar);
      progressCell.appendChild(label);
      progressCell.appendChild(track);
      row.appendChild(progressCell);
      body.appendChild(row);
    });
  }

  function renderChart(elementId, option, emptyMessage) {
    const element = document.getElementById(elementId);
    if (!element) {
      return;
    }
    if (emptyMessage) {
      renderEmpty(element, emptyMessage);
      return;
    }
    if (!window.echarts) {
      renderEmpty(element, 'ECharts 静态资源未加载');
      return;
    }
    const chart = window.echarts.init(element);
    chart.setOption(option);
    charts.push(chart);
  }

  async function getJson(path) {
    const response = await fetch(`${window.APP_CONTEXT}${path}`, {
      credentials: 'same-origin',
      headers: { Accept: 'application/json' }
    });
    const body = await response.json().catch(() => ({
      success: false,
      message: '服务器返回格式错误'
    }));
    if (response.status === 401) {
      window.location.href = `${window.APP_CONTEXT}/auth/login`;
      return null;
    }
    if (!response.ok || !body.success) {
      throw new Error(body.message || '请求失败');
    }
    return body.data;
  }

  function appendCell(row, text) {
    const cell = document.createElement('td');
    cell.textContent = text == null ? '' : String(text);
    row.appendChild(cell);
  }

  function renderEmpty(element, message) {
    element.innerHTML = '';
    const empty = document.createElement('div');
    empty.className = 'chart-empty';
    empty.textContent = message;
    element.appendChild(empty);
  }

  function setText(id, text) {
    const element = document.getElementById(id);
    if (element) {
      element.textContent = text;
    }
  }

  function formatMinutes(minutes) {
    const total = Number(minutes) || 0;
    const hours = Math.floor(total / 60);
    const rest = total % 60;
    return `${hours} 小时 ${rest} 分钟`;
  }

  function showError(message) {
    const error = document.getElementById('statsError');
    if (!error) {
      return;
    }
    error.textContent = message;
    error.hidden = false;
  }

  function escapeHtml(value) {
    return String(value)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#039;');
  }
})();
