import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { getTasks } from '../api/tasks';
import TaskCard from '../components/TaskCard';

export default function Dashboard() {
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    const from = new Date();
    const to = new Date();
    to.setDate(to.getDate() + 7);
    getTasks({
      from: from.toISOString().slice(0, 10),
      to: to.toISOString().slice(0, 10),
    })
      .then(setTasks)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  const pending = tasks.filter((t) => t.status === 'PENDING' || t.status === 'IN_PROGRESS').length;
  const completed = tasks.filter((t) => t.status === 'COMPLETED').length;
  const total = tasks.length;
  const pctPending = total ? Math.round((pending / total) * 100) : 0;
  const pctCompleted = total ? Math.round((completed / total) * 100) : 0;
  const pctOther = 100 - pctPending - pctCompleted;

  if (loading && tasks.length === 0) {
    return (
      <div className="page-header">
        <h1>Welcome</h1>
        <p>Loading...</p>
        <div style={{ padding: '2rem', color: 'var(--text-muted)' }}>Loading your tasks...</div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="page-header">
        <h1>Welcome</h1>
        <p style={{ color: 'var(--error)' }}>{error}</p>
      </div>
    );
  }

  return (
    <div>
      <header className="page-header" style={{ marginBottom: '1.5rem' }}>
        <h1>Welcome</h1>
        <p>Here’s your productivity overview.</p>
      </header>

      <div className="dashboard-grid">
        <div className="card dashboard-card dashboard-actions">
          <div className="card-title">Quick actions</div>
          <div className="quick-actions">
            <Link to="/chat" className="quick-action-item">
              <span className="quick-action-icon">✨</span>
              <div>
                <strong>AI Chat</strong>
                <span>Create tasks & get a plan</span>
              </div>
            </Link>
            <Link to="/tasks/new" className="quick-action-item">
              <span className="quick-action-icon">➕</span>
              <div>
                <strong>Add task</strong>
                <span>Create a new task</span>
              </div>
            </Link>
            <Link to="/study" className="quick-action-item">
              <span className="quick-action-icon">📚</span>
              <div>
                <strong>Study log</strong>
                <span>Log study hours</span>
              </div>
            </Link>
          </div>
        </div>

        <div className="card dashboard-card dashboard-stats">
          <div className="card-title">Task overview</div>
          <div className="stats-donut-wrap">
            <div
              className="stats-donut"
              style={{
                background: total
                  ? `conic-gradient(var(--accent) 0deg, #22c55e ${pctPending * 3.6}deg, var(--text-dim) ${(pctPending + pctCompleted) * 3.6}deg, var(--bg-base) ${(pctPending + pctCompleted + pctOther) * 3.6}deg)`
                  : 'var(--border)',
              }}
            >
              <div className="stats-donut-hole" />
            </div>
            <div className="stats-legend">
              <span><i style={{ background: 'var(--accent)' }} /></span> {pctPending}% Pending
              <span><i style={{ background: '#22c55e' }} /></span> {pctCompleted}% Done
              <span><i style={{ background: 'var(--text-dim)' }} /></span> {pctOther}% Other
            </div>
          </div>
        </div>

        <div className="card dashboard-card dashboard-tasks">
          <div className="card-title">
            Upcoming tasks
            <Link to="/tasks" style={{ fontSize: '0.8rem', fontWeight: 500 }}>View all</Link>
          </div>
          {tasks.length === 0 ? (
            <p style={{ color: 'var(--text-muted)', margin: 0 }}>
              No upcoming tasks. <Link to="/tasks/new">Add a task</Link> or <Link to="/chat">chat with the agent</Link>.
            </p>
          ) : (
            <div className="upcoming-list">
              {tasks.slice(0, 5).map((t) => (
                <TaskCard key={t.id} task={t} />
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
