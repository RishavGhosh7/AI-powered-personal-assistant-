import { useState, useEffect } from 'react';
import { getPreferences, getGoogleCalendarUrl, getVapidPublicKey, savePushSubscription } from '../api/settings';

export default function Settings() {
  const [prefs, setPrefs] = useState({ calendarConnected: false, googleOAuthConfigured: true });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [message, setMessage] = useState('');
  const [pushHint, setPushHint] = useState(null); // warning/info for push (not success green)

  useEffect(() => {
    getPreferences()
      .then((data) => setPrefs({ calendarConnected: data.calendarConnected ?? false, googleOAuthConfigured: data.googleOAuthConfigured ?? true }))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get('calendar') === 'connected') setMessage('Google Calendar connected.');
    if (params.get('calendar') === 'error') setMessage('Calendar connection failed.');
    if (params.get('calendar') === 'not_configured') setError('Google Calendar is not configured. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET on the server. See docs/GOOGLE_CALENDAR_SETUP.md in the project.');
  }, []);

  const connectCalendar = () => {
    setError(null);
    setMessage('');
    getGoogleCalendarUrl()
      .then((data) => { if (data?.url) window.location.href = data.url; })
      .catch((e) => setError(e.message || 'Failed to get calendar link'));
  };

  const enableNotifications = async () => {
    setError(null);
    setMessage('');
    setPushHint(null);
    if (!('Notification' in window) || !('serviceWorker' in navigator)) {
      setPushHint('Notifications not supported in this browser.');
      return;
    }
    const permission = await Notification.requestPermission();
    if (permission !== 'granted') {
      setPushHint('Permission denied.');
      return;
    }
    try {
      const reg = await navigator.serviceWorker.register('/sw.js').catch(() => null);
      if (!reg) {
        setPushHint('Service worker not found. Add a sw.js for push.');
        return;
      }
      const keyRes = await getVapidPublicKey();
      const key = keyRes?.publicKey?.trim();
      if (!key) {
        setPushHint('VAPID key not configured on server. Add VAPID_PUBLIC_KEY and VAPID_PRIVATE_KEY to the backend .env. See docs/PUSH_NOTIFICATIONS_SETUP.md.');
        return;
      }
      const sub = await reg.pushManager.subscribe({
        userVisibleOnly: true,
        applicationServerKey: key,
      });
      const subscription = {
        endpoint: sub.endpoint,
        keys: {
          p256dh: btoa(String.fromCharCode.apply(null, new Uint8Array(sub.getKey('p256dh')))),
          auth: btoa(String.fromCharCode.apply(null, new Uint8Array(sub.getKey('auth')))),
        },
      };
      await savePushSubscription(subscription);
      setMessage('Notifications enabled.');
    } catch (err) {
      setError(err.message || 'Failed to enable notifications');
    }
  };

  if (loading) {
    return (
      <div className="page-header">
        <h1>Settings</h1>
        <p>Loading...</p>
      </div>
    );
  }

  return (
    <div>
      <header className="page-header">
        <h1>Settings</h1>
        <p>Calendar and push notifications.</p>
      </header>
      {message && <p style={{ color: 'var(--success)', marginBottom: '1rem' }}>{message}</p>}
      {error && <p style={{ color: 'var(--error)', marginBottom: '1rem' }}>{error}</p>}
      {pushHint && <p style={{ color: 'var(--text-muted)', marginBottom: '1rem', fontSize: '0.9rem' }}>{pushHint}</p>}

      <div className="card" style={{ marginBottom: '1.5rem' }}>
        <div className="card-title">Google Calendar</div>
        <p style={{ color: 'var(--text-muted)', margin: '0 0 0.75rem' }}>Status: {prefs.calendarConnected ? 'Connected' : 'Not connected'}</p>
        {!prefs.googleOAuthConfigured && (
          <p style={{ color: 'var(--text-muted)', fontSize: '0.875rem', marginBottom: '0.75rem' }}>
            Set <code style={{ background: 'var(--bg-base)', padding: '0.1rem 0.3rem', borderRadius: 4 }}>GOOGLE_CLIENT_ID</code> and <code style={{ background: 'var(--bg-base)', padding: '0.1rem 0.3rem', borderRadius: 4 }}>GOOGLE_CLIENT_SECRET</code> in the backend <code>.env</code>. Use <code>GOOGLE_REDIRECT_URI</code> matching your backend port (e.g. <code>http://localhost:8081/api/auth/google/callback</code>). See <strong>docs/GOOGLE_CALENDAR_SETUP.md</strong>.
          </p>
        )}
        {prefs.googleOAuthConfigured && !prefs.calendarConnected && (
          <p style={{ color: 'var(--text-muted)', fontSize: '0.875rem', marginBottom: '0.75rem' }}>
            Click below to sign in with Google and link your calendar.
          </p>
        )}
        <button type="button" onClick={connectCalendar} className="primary" disabled={!prefs.googleOAuthConfigured}>
          Connect Google Calendar
        </button>
      </div>

      <div className="card">
        <div className="card-title">Browser notifications</div>
        <p style={{ color: 'var(--text-muted)', fontSize: '0.875rem', margin: '0 0 0.75rem' }}>
          To enable push, add <code style={{ background: 'var(--bg-base)', padding: '0.1rem 0.3rem', borderRadius: 4 }}>VAPID_PUBLIC_KEY</code> and <code style={{ background: 'var(--bg-base)', padding: '0.1rem 0.3rem', borderRadius: 4 }}>VAPID_PRIVATE_KEY</code> to the backend <code>.env</code>. Generate keys with: <code style={{ fontSize: '0.8rem' }}>npx web-push generate-vapid-keys</code>. See <strong>docs/PUSH_NOTIFICATIONS_SETUP.md</strong>.
        </p>
        <button type="button" onClick={enableNotifications} className="primary">Enable push notifications</button>
      </div>
    </div>
  );
}
