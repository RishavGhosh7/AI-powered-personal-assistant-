import { api } from './client.js';

export function getTasks(params = {}) {
  const sp = new URLSearchParams();
  if (params.status) sp.set('status', params.status);
  if (params.type) sp.set('type', params.type);
  if (params.from) sp.set('from', params.from);
  if (params.to) sp.set('to', params.to);
  const q = sp.toString();
  return api('/api/tasks' + (q ? '?' + q : ''));
}

export function getTask(id) {
  return api(`/api/tasks/${id}`);
}

export function createTask(body) {
  return api('/api/tasks', { method: 'POST', body });
}

export function updateTask(id, body) {
  return api(`/api/tasks/${id}`, { method: 'PUT', body });
}

export function deleteTask(id) {
  return api(`/api/tasks/${id}`, { method: 'DELETE' });
}

export function addTaskDuration(id, addMinutes) {
  return api(`/api/tasks/${id}/duration`, { method: 'PATCH', body: { addMinutes } });
}
