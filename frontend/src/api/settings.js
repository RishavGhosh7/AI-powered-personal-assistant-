import { api } from './client.js';

export function getPreferences() {
  return api('/api/settings/preferences');
}

export function updatePreferences(body) {
  return api('/api/settings/preferences', { method: 'PUT', body });
}

export function sendTestEmail() {
  return api('/api/settings/test-email', { method: 'POST' });
}

export function getAuthMe() {
  return api('/api/auth/me');
}

export function getGoogleCalendarUrl() {
  return api('/api/auth/google-url');
}

export function getVapidPublicKey() {
  return api('/api/notifications/vapid-public-key');
}

export function savePushSubscription(subscription) {
  return api('/api/notifications/push-subscription', { method: 'POST', body: subscription });
}
