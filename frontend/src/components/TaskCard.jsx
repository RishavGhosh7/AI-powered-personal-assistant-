import { Link } from 'react-router-dom';

export default function TaskCard({ task, onDelete, compact }) {
  const due = task.dueDate ? new Date(task.dueDate).toLocaleDateString() : '—';

  return (
    <div className={`card task-card ${compact ? 'task-card-compact' : ''}`}>
      <div className="task-card-main">
        <Link to={`/tasks/${task.id}`} className="task-card-title">
          {task.title}
        </Link>
        <div className="task-card-meta">
          {task.type} · Due {due} · <span className={`task-status task-status-${(task.status || '').toLowerCase()}`}>{task.status}</span> · {task.priority}
          {task.durationMinutes != null && task.durationMinutes > 0 && (
            <span style={{ marginLeft: '0.5rem', color: 'var(--text-muted)' }}> · {task.durationMinutes} min</span>
          )}
        </div>
      </div>
      <div className="task-card-actions">
        <Link to={`/tasks/${task.id}`} className="btn-link" title="Open task & use timer">⏱ Timer</Link>
        <Link to={`/tasks/${task.id}/edit`} className="btn-link">Edit</Link>
        {onDelete && (
          <button type="button" onClick={() => onDelete(task.id)} className="btn-link btn-danger">Delete</button>
        )}
      </div>
    </div>
  );
}
