import { useState, useEffect } from 'react';
import { getWeeklySummary } from '../api/analytics';

export default function Analytics() {
  const [summary, setSummary] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    getWeeklySummary()
      .then(setSummary)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="page-header">
        <h1>Weekly productivity summary</h1>
        <p>Loading...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="page-header">
        <h1>Weekly productivity summary</h1>
        <p style={{ color: 'var(--error)' }}>{error}</p>
      </div>
    );
  }

  return (
    <div>
      <header className="page-header">
        <h1>Weekly productivity summary</h1>
        <p>Your productivity overview.</p>
      </header>
      <div className="card">
        <div className="card-title">Summary</div>
        <div style={{ whiteSpace: 'pre-wrap', color: 'var(--text)', lineHeight: 1.6 }}>
          {summary || 'No summary yet.'}
        </div>
      </div>
    </div>
  );
}
