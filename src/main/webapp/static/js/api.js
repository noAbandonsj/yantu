async function requestJson(path, options = {}) {
  const response = await fetch(`${window.APP_CONTEXT}${path}`, {
    credentials: 'same-origin',
    headers: {
      'Content-Type': 'application/json',
      'X-CSRF-Token': window.CSRF_TOKEN,
      ...(options.headers || {})
    },
    ...options
  });

  const result = await response.json().catch(() => ({
    success: false,
    message: '服务器返回格式错误'
  }));

  if (response.status === 401) {
    location.href = `${window.APP_CONTEXT}/auth/login`;
    return null;
  }
  if (!response.ok || !result.success) {
    throw new Error(result.message || '请求失败');
  }
  return result.data;
}
