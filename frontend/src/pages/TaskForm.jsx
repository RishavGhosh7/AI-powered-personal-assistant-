import { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { getTask, createTask, updateTask } from '../api/tasks';

const TYPES = ['BILL', 'SUBSCRIPTION', 'ASSIGNMENT', 'STUDY', 'TODO'];
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

export default function TaskForm() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEdit = id && id !== 'new';
  const [loading, setLoading] = useState(isEdit);
  const [error, setError] = useState(null);
  const [form, setForm] = useState({
    title: '',
    type: 'TODO',
    dueDate: '',
    recurring: false,
    recurrenceRule: '',
    priority: 'MEDIUM',
    notes: '',
  });

  useEffect(() => {
    if (!isEdit) return;
    getTask(id)
      .then((t) => setForm({
        title: t.title,
        type: t.type,
        dueDate: t.dueDate || '',
        recurring: t.recurring || false,
        recurrenceRule: t.recurrenceRule || '',
        priority: t.priority,
        notes: t.notes || '',
      }))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, [id, isEdit]);

  const submit = (e) => {
    e.preventDefault();
    setError(null);
    const body = {
      ...form,
      dueDate: form.dueDate || null,
      recurrenceRule: form.recurring ? form.recurrenceRule : null,
    };
    (isEdit ? updateTask(id, body) : createTask(body))
      .then(() => navigate('/tasks'))
      .catch((e) => setError(e.message));
  };

  if (loading) {
    return (
      <div className="page-header">
        <h1>{isEdit ? 'Edit task' : 'New task'}</h1>
        <p>Loading...</p>
      </div>
    );
  }

  return (
    <div>
      <header className="page-header">
        <h1>{isEdit ? 'Edit task' : 'New task'}</h1>
        <p>{isEdit ? 'Update task details.' : 'Create a new task.'}</p>
      </header>
      {error && <p style={{ color: 'var(--error)', marginBottom: '1rem' }}>{error}</p>}

      <div className="card" style={{ maxWidth: 480 }}>
        <form onSubmit={submit}>
          <label className="form-label">
            Title *
            <input
              required
              value={form.title}
              onChange={(e) => setForm({ ...form, title: e.target.value })}
              className="form-input"
            />
          </label>
          <label className="form-label">
            Type
            <select
              value={form.type}
              onChange={(e) => setForm({ ...form, type: e.target.value })}
              className="form-input"
            >
              {TYPES.map((t) => (
                <option key={t} value={t}>{t}</option>
              ))}
            </select>
          </label>
          <label className="form-label">
            Due date
            <input
              type="date"
              value={form.dueDate}
              onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
              className="form-input"
            />
          </label>
          <label className="form-label" style={{ flexDirection: 'row', alignItems: 'center', gap: '0.5rem' }}>
            <input
              type="checkbox"
              checked={form.recurring}
              onChange={(e) => setForm({ ...form, recurring: e.target.checked })}
            />
            Recurring
          </label>
          {form.recurring && (
            <label className="form-label">
              Recurrence rule (e.g. FREQ=WEEKLY)
              <input
                value={form.recurrenceRule}
                onChange={(e) => setForm({ ...form, recurrenceRule: e.target.value })}
                className="form-input"
              />
            </label>
          )}
          <label className="form-label">
            Priority
            <select
              value={form.priority}
              onChange={(e) => setForm({ ...form, priority: e.target.value })}
              className="form-input"
            >
              {PRIORITIES.map((p) => (
                <option key={p} value={p}>{p}</option>
              ))}
            </select>
          </label>
          <label className="form-label">
            Notes
            <textarea
              value={form.notes}
              onChange={(e) => setForm({ ...form, notes: e.target.value })}
              className="form-input"
              rows={3}
            />
          </label>
          <div style={{ display: 'flex', gap: '0.5rem', marginTop: '1rem' }}>
            <button type="submit" className="primary">Save</button>
            <button type="button" onClick={() => navigate('/tasks')}>Cancel</button>
          </div>
        </form>
      </div>
    </div>
  );
}
