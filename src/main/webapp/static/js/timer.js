(function () {
    const form = document.getElementById('timerStartForm');
    const planSelect = document.getElementById('planId');
    const subjectInput = document.getElementById('subject');
    const display = document.getElementById('timerDisplay');
    const meta = document.getElementById('timerMeta');
    const message = document.getElementById('timerMessage');
    const startButton = document.getElementById('startTimerBtn');
    const completeButton = document.getElementById('completeTimerBtn');
    const cancelButton = document.getElementById('cancelTimerBtn');

    let runningRecord = null;
    let receivedAt = Date.now();
    let ticker = null;

    function setMessage(text) {
        message.textContent = text || '';
    }

    function formatSeconds(totalSeconds) {
        const safeSeconds = Math.max(0, Math.floor(totalSeconds));
        const minutes = String(Math.floor(safeSeconds / 60)).padStart(2, '0');
        const seconds = String(safeSeconds % 60).padStart(2, '0');
        return `${minutes}:${seconds}`;
    }

    function currentRemainingSeconds() {
        if (!runningRecord) {
            return 0;
        }
        const startTime = Date.parse(runningRecord.startTime);
        const serverTime = Date.parse(runningRecord.serverTime);
        const plannedSeconds = Number(runningRecord.plannedMinutes || 0) * 60;
        const serverElapsedSeconds = Math.max(0, (serverTime - startTime) / 1000);
        const localElapsedSeconds = Math.max(0, (Date.now() - receivedAt) / 1000);
        return Math.max(0, plannedSeconds - serverElapsedSeconds - localElapsedSeconds);
    }

    function render() {
        if (!runningRecord) {
            display.textContent = '--:--';
            meta.textContent = '暂无运行中的番茄钟';
            startButton.disabled = false;
            completeButton.disabled = true;
            cancelButton.disabled = true;
            return;
        }
        const remainingSeconds = currentRemainingSeconds();
        display.textContent = formatSeconds(remainingSeconds);
        meta.textContent = `${runningRecord.subject} / ${runningRecord.plannedMinutes} 分钟`;
        startButton.disabled = true;
        completeButton.disabled = remainingSeconds > 0;
        cancelButton.disabled = false;
    }

    function setRunningRecord(record) {
        runningRecord = record;
        receivedAt = Date.now();
        if (ticker) {
            window.clearInterval(ticker);
        }
        if (runningRecord) {
            ticker = window.setInterval(render, 1000);
        }
        render();
    }

    async function requestJson(url, options) {
        const response = await fetch(url, options);
        const body = await response.json();
        if (!response.ok || !body.success) {
            throw new Error(body.message || '操作失败');
        }
        return body.data;
    }

    async function postForm(url, formData) {
        return requestJson(url, {
            method: 'POST',
            headers: {
                'X-CSRF-Token': window.CSRF_TOKEN,
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
            },
            body: new URLSearchParams(formData || new FormData())
        });
    }

    async function loadRunningRecord() {
        setMessage('');
        const data = await requestJson(`${window.APP_CONTEXT}/api/study-record/running`, { method: 'GET' });
        setRunningRecord(data);
    }

    planSelect.addEventListener('change', () => {
        const selected = planSelect.options[planSelect.selectedIndex];
        const subject = selected ? selected.dataset.subject : '';
        if (subject) {
            subjectInput.value = subject;
        }
    });

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        setMessage('启动中...');
        try {
            const data = await postForm(`${window.APP_CONTEXT}/api/study-record/start`, new FormData(form));
            setRunningRecord(data);
            setMessage('番茄钟已开始');
        } catch (error) {
            setMessage(error.message);
        }
    });

    completeButton.addEventListener('click', async () => {
        setMessage('提交中...');
        try {
            await postForm(`${window.APP_CONTEXT}/api/study-record/complete`);
            setRunningRecord(null);
            setMessage('番茄钟已完成');
        } catch (error) {
            setMessage(error.message);
        }
    });

    cancelButton.addEventListener('click', async () => {
        setMessage('取消中...');
        try {
            await postForm(`${window.APP_CONTEXT}/api/study-record/cancel`);
            setRunningRecord(null);
            setMessage('番茄钟已取消');
        } catch (error) {
            setMessage(error.message);
        }
    });

    loadRunningRecord().catch((error) => setMessage(error.message));
}());
