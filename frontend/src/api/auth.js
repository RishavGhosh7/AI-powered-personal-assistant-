const BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';
const TOKEN_KEY = 'productivity_token';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

async function authFetch(path, options = {}) {
  const url = `${BASE}${path}`;
  const headers = { 'Content-Type': 'application/json', ...options.headers };
  const token = getStoredToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  const config = { ...options, headers };
  if (options.body && typeof options.body === 'object') {
    config.body = JSON.stringify(options.body);
  }
  const res = await fetch(url, config);
  if (!res.ok) {
    const err = await res.json().catch(() => ({ message: res.statusText }));
    throw new Error(err.message || err.error || 'Request failed');
  }
  if (res.status === 204) return null;
  return res.json();
}

export function register(email, password) {
  return authFetch('/api/auth/register', { method: 'POST', body: { email, password } });
}

export function login(email, password) {
  return authFetch('/api/auth/login', { method: 'POST', body: { email, password } });
}

export function requestOtp(email) {
  return authFetch('/api/auth/otp/request', { method: 'POST', body: { email } });
}

export function verifyOtp(email, code) {
  return authFetch('/api/auth/otp/verify', { method: 'POST', body: { email, code } });
}

export function getMe() {
  return authFetch('/api/auth/me');
}
