(function () {
  function showError(message) {
    alert(message || '操作失败');
  }

  async function postStatus(path, payload, redirectPath) {
    try {
      await requestJson(path, {
        method: 'POST',
        body: JSON.stringify(payload)
      });
      location.href = `${window.APP_CONTEXT}${redirectPath}?success=1`;
    } catch (error) {
      showError(error.message);
    }
  }

  document.addEventListener('click', function (event) {
    const button = event.target.closest('[data-action][data-id]');
    if (!button) {
      return;
    }
    const id = button.getAttribute('data-id');
    const action = button.getAttribute('data-action');

    if (button.closest('table').classList.contains('user-table')) {
      postStatus('/api/admin/users/status', { id: Number(id), status: action }, '/admin/users');
      return;
    }

    let rejectReason = null;
    if (action === 'REJECTED') {
      rejectReason = prompt('请输入拒绝原因');
      if (!rejectReason || !rejectReason.trim()) {
        return;
      }
    }
    postStatus('/api/admin/resources/status',
      { id: Number(id), status: action, rejectReason: rejectReason },
      '/admin/resources');
  });
})();
