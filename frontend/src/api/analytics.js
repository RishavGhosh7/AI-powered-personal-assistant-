import { api } from './client.js';

const BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export function logStudy(body) {
  return api('/api/analytics/study', { method: 'POST', body });
}

export function getStudyLogs(from, to) {
  return api(`/api/analytics/study?from=${from}&to=${to}`);
}

export async function getWeeklySummary(week) {
  const q = week ? `?week=${week}` : '';
  const res = await fetch(`${BASE}/api/analytics/summary${q}`);
  if (!res.ok) throw new Error('Failed to load summary');
  return res.text();
}
