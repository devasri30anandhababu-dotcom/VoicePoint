(function () {
  const BASE = window.VOICEPOINT_API_BASE || '/api';

  function getCookie(name) {
    const match = document.cookie.match(new RegExp('(^|;\\s*)' + name + '=([^;]+)'));
    return match ? decodeURIComponent(match[2]) : null;
  }

  async function ensureCsrfToken() {
    let token = getCookie('XSRF-TOKEN');
    if (token) return token;
    try {
      const res = await fetch(BASE + '/auth/csrf', { credentials: 'include' });
      if (res.ok) {
        const data = await res.json();
        return data.token || getCookie('XSRF-TOKEN');
      }
    } catch (_) {
      return null;
    }
    return null;
  }

  async function request(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = Object.assign({}, options.headers || {});
    if (options.body && !(options.body instanceof FormData)) {
      headers['Content-Type'] = 'application/json';
    }
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method) && !path.startsWith('/auth/login') && !path.startsWith('/auth/register') && !path.startsWith('/feedback/anonymous')) {
      const csrf = await ensureCsrfToken();
      if (csrf) headers['X-XSRF-TOKEN'] = csrf;
    }

    const res = await fetch(BASE + path, {
      method,
      headers,
      credentials: 'include',
      body: options.body && typeof options.body !== 'string' ? JSON.stringify(options.body) : options.body,
    });

    if (res.status === 204) return null;
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch (_) { data = { message: text }; }

    if (!res.ok) {
      const err = new Error((data && data.message) || ('Request failed with status ' + res.status));
      err.status = res.status;
      err.payload = data;
      throw err;
    }
    return data;
  }

  window.vpApi = {
    get: (path) => request(path),
    post: (path, body) => request(path, { method: 'POST', body }),
    put: (path, body) => request(path, { method: 'PUT', body }),
    del: (path) => request(path, { method: 'DELETE' }),
  };
})();
