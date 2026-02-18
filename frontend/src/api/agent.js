import { api } from './client.js';

export function sendMessage(message) {
  return api('/api/agent/chat', { method: 'POST', body: { message } });
}
