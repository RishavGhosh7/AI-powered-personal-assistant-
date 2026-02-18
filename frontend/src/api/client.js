const BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

import { getStoredToken, setStoredToken } from './auth.js';

export async function api(path, options = {}) {
  const url = `${BASE}${path}`;
  const headers = {
    'Content-Type': 'application/json',
    ...options.headers,
  };
  const token = getStoredToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  const config = {
    ...options,
    headers,
  };
  if (options.body && typeof options.body === 'object' && !(options.body instanceof FormData)) {
    config.body = JSON.stringify(options.body);
  }
  const res = await fetch(url, config);
  if (res.status === 401) {
    setStoredToken(null);
    window.dispatchEvent(new Event('auth:logout'));
  }
  if (!res.ok) {
    const err = await res.json().catch(() => ({ message: res.statusText }));
    throw new Error(err.message || err.error || 'Request failed');
  }
  if (res.status === 204) return null;
  return res.json();
}
