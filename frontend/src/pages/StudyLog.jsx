import { useState, useEffect } from 'react';
import { logStudy, getStudyLogs } from '../api/analytics';

export default function StudyLog() {
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [hours, setHours] = useState('1');
  const [subject, setSubject] = useState('');
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const loadLogs = () => {
    const to = new Date();
    const from = new Date();
    from.setDate(from.getDate() - 14);
    getStudyLogs(from.toISOString().slice(0, 10), to.toISOString().slice(0, 10))
      .then(setLogs)
      .catch((e) => setError(e.message));
  };

  useEffect(loadLogs, []);

  const submit = (e) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    logStudy({ date, hours: parseFloat(hours), subject: subject || null })
      .then(() => {
        setHours('1');
        setSubject('');
        loadLogs();
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  };

  return (
    <div>
      <header className="page-header">
        <h1>Study log</h1>
        <p>Log your study hours and view recent activity.</p>
      </header>
      {error && <p style={{ color: 'var(--error)', marginBottom: '1rem' }}>{error}</p>}

      <div className="card" style={{ marginBottom: '1.5rem' }}>
        <div className="card-title">Log entry</div>
        <form onSubmit={submit} style={{ display: 'flex', flexWrap: 'wrap', gap: '1rem', alignItems: 'flex-end' }}>
          <label style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Date</span>
            <input type="date" value={date} onChange={(e) => setDate(e.target.value)} required />
          </label>
          <label style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Hours</span>
            <input type="number" min="0" max="24" step="0.5" value={hours} onChange={(e) => setHours(e.target.value)} required style={{ width: '80px' }} />
          </label>
          <label style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Subject</span>
            <input value={subject} onChange={(e) => setSubject(e.target.value)} placeholder="Optional" style={{ minWidth: '140px' }} />
          </label>
          <button type="submit" disabled={loading} className="primary">Log</button>
        </form>
      </div>

      <div className="card">
        <div className="card-title">Recent logs</div>
        {logs.length === 0 ? (
          <p style={{ color: 'var(--text-muted)', margin: 0 }}>No logs yet.</p>
        ) : (
          <ul style={{ margin: 0, paddingLeft: '1.25rem', color: 'var(--text)' }}>
            {logs.map((l) => (
              <li key={l.id} style={{ marginBottom: '0.35rem' }}>{l.date} — {l.hours}h{l.subject ? ` (${l.subject})` : ''}</li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
