import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { getTasks, deleteTask } from '../api/tasks';
import TaskCard from '../components/TaskCard';

export default function TaskList() {
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [filter, setFilter] = useState({});

  const load = () => {
    setLoading(true);
    getTasks(filter)
      .then(setTasks)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [filter.status]);

  const handleDelete = (id) => {
    if (confirm('Delete this task?')) {
      deleteTask(id).then(load).catch((e) => setError(e.message));
    }
  };

  if (loading && tasks.length === 0) {
    return (
      <div className="page-header">
        <h1>Tasks</h1>
        <p>Loading...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="page-header">
        <h1>Tasks</h1>
        <p style={{ color: 'var(--error)' }}>{error}</p>
      </div>
    );
  }

  return (
    <div>
      <header className="page-header">
        <h1>Tasks</h1>
        <p>Manage and filter your tasks.</p>
      </header>

      <div className="card" style={{ marginBottom: '1rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem', flexWrap: 'wrap' }}>
          <select
            value={filter.status || ''}
            onChange={(e) => setFilter({ ...filter, status: e.target.value || undefined })}
            style={{ minWidth: '160px' }}
          >
            <option value="">All statuses</option>
            <option value="PENDING">Pending</option>
            <option value="IN_PROGRESS">In progress</option>
            <option value="COMPLETED">Completed</option>
            <option value="OVERDUE">Overdue</option>
          </select>
          <Link to="/tasks/new" className="primary" style={{ display: 'inline-flex', alignItems: 'center', gap: '0.5rem' }}>
            + New task
          </Link>
        </div>
      </div>

      <div className="task-list">
        {tasks.length === 0 ? (
          <div className="card">
            <p style={{ color: 'var(--text-muted)', margin: 0 }}>No tasks. <Link to="/tasks/new">Create one</Link>.</p>
          </div>
        ) : (
          tasks.map((t) => <TaskCard key={t.id} task={t} onDelete={handleDelete} />)
        )}
      </div>
    </div>
  );
}
