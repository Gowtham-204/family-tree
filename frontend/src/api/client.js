function readCookie(name) {
  const match = document.cookie
    .split('; ')
    .find((row) => row.startsWith(name + '='));
  return match ? decodeURIComponent(match.split('=')[1]) : null;
}

export class ApiError extends Error {
  constructor(status, message, fieldErrors = null) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

let csrfPromise = null;
async function ensureCsrfCookie() {
  if (readCookie('XSRF-TOKEN')) {
    return;
  }
  if (!csrfPromise) {
    csrfPromise = fetch('/api/auth/csrf', { credentials: 'include' })
      .catch(() => null)
      .finally(() => {
        csrfPromise = null;
      });
  }
  await csrfPromise;
}

let refreshPromise = null;
async function tryRefreshSession() {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      await ensureCsrfCookie();
      const xsrf = readCookie('XSRF-TOKEN');
      const res = await fetch('/api/auth/refresh', {
        method: 'POST',
        credentials: 'include',
        headers: xsrf ? { 'X-XSRF-TOKEN': xsrf } : {}
      });
      return res.ok;
    })().finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

export async function apiRequest(path, options = {}, retryOnAuth = true) {
  const method = (options.method || 'GET').toUpperCase();
  const isMutation = !['GET', 'HEAD', 'OPTIONS'].includes(method);

  if (isMutation) {
    await ensureCsrfCookie();
  }

  const headers = new Headers(options.headers || {});
  if (isMutation) {
    const xsrf = readCookie('XSRF-TOKEN');
    if (xsrf) {
      headers.set('X-XSRF-TOKEN', xsrf);
    }
  }

  let body = options.body;
  if (body && !(body instanceof FormData) && typeof body === 'object') {
    if (!headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }
    body = JSON.stringify(body);
  }

  const response = await fetch(path, {
    ...options,
    method,
    headers,
    body,
    credentials: 'include'
  });

  if (response.status === 401 && retryOnAuth && !path.startsWith('/api/auth/')) {
    const refreshed = await tryRefreshSession();
    if (refreshed) {
      return apiRequest(path, options, false);
    }
  }

  const contentType = response.headers.get('content-type') || '';
  let data = null;
  if (response.status !== 204 && contentType.includes('application/json')) {
    data = await response.json().catch(() => null);
  }

  if (!response.ok) {
    const message = (data && data.message) || `Request failed (${response.status})`;
    throw new ApiError(response.status, message, data && data.fieldErrors);
  }

  return data;
}
