import { useState, useEffect, useRef } from 'react';
import { useParams, Link } from 'react-router-dom';
import { getTask, addTaskDuration } from '../api/tasks';

const STORAGE_KEY_CUSTOM_SOUND = 'taskTimerCustomSound';
const STORAGE_KEY_NOTIFY_AFTER = 'taskTimerNotifyAfter'; // "minutes:seconds"

function formatTime(totalSeconds) {
  const m = Math.floor(totalSeconds / 60);
  const s = totalSeconds % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

function playDefaultAlarm() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    const gain = ctx.createGain();
    gain.connect(ctx.destination);
    gain.gain.value = 0.35;
    const beep = (startTime, frequency, duration) => {
      const osc = ctx.createOscillator();
      osc.connect(gain);
      osc.frequency.value = frequency;
      osc.type = 'sine';
      osc.start(startTime);
      osc.stop(startTime + duration);
    };
    const t = ctx.currentTime;
    beep(t, 880, 0.15);
    beep(t + 0.2, 880, 0.15);
    beep(t + 0.4, 880, 0.15);
    beep(t + 0.6, 660, 0.25);
  } catch (e) {
    console.warn('Could not play alarm', e);
  }
}

function playCustomSound(dataUrl) {
  if (!dataUrl) return;
  try {
    const audio = new Audio(dataUrl);
    audio.volume = 0.7;
    audio.play().catch((e) => console.warn('Could not play custom sound', e));
  } catch (e) {
    console.warn('Could not play custom sound', e);
  }
}

export default function TaskDetail() {
  const { id } = useParams();
  const [task, setTask] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [timerRunning, setTimerRunning] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [notifyAfterMinutes, setNotifyAfterMinutes] = useState(0);
  const [notifyAfterSeconds, setNotifyAfterSeconds] = useState(30);
  const [customSoundUrl, setCustomSoundUrl] = useState('');
  const [customSoundLabel, setCustomSoundLabel] = useState('');
  const timerStartRef = useRef(null);
  const intervalRef = useRef(null);
  const hasPlayedAlarmRef = useRef(false);

  useEffect(() => {
    const saved = localStorage.getItem(STORAGE_KEY_NOTIFY_AFTER);
    if (saved) {
      const [m, s] = saved.split(':').map(Number);
      if (!isNaN(m)) setNotifyAfterMinutes(m);
      if (!isNaN(s)) setNotifyAfterSeconds(s);
    }
    const sound = localStorage.getItem(STORAGE_KEY_CUSTOM_SOUND);
    if (sound) {
      setCustomSoundUrl(sound);
      setCustomSoundLabel('Custom sound');
    }
  }, []);

  useEffect(() => {
    getTask(id)
      .then(setTask)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, [id]);

  useEffect(() => {
    if (!timerRunning) return;
    hasPlayedAlarmRef.current = false;
    timerStartRef.current = timerStartRef.current ?? Date.now();
    intervalRef.current = setInterval(() => {
      setElapsedSeconds(Math.floor((Date.now() - timerStartRef.current) / 1000));
    }, 1000);
    return () => clearInterval(intervalRef.current);
  }, [timerRunning]);

  const notifyAfterTotal = notifyAfterMinutes * 60 + notifyAfterSeconds;
  useEffect(() => {
    if (!timerRunning || notifyAfterTotal <= 0 || elapsedSeconds < notifyAfterTotal || hasPlayedAlarmRef.current) return;
    hasPlayedAlarmRef.current = true;
    if (customSoundUrl) {
      playCustomSound(customSoundUrl);
    } else {
      playDefaultAlarm();
    }
  }, [timerRunning, elapsedSeconds, notifyAfterTotal, customSoundUrl]);

  const startTimer = () => {
    timerStartRef.current = Date.now();
    setElapsedSeconds(0);
    setTimerRunning(true);
  };

  const saveNotifyAfter = () => {
    localStorage.setItem(STORAGE_KEY_NOTIFY_AFTER, `${notifyAfterMinutes}:${notifyAfterSeconds}`);
  };

  const handleCustomSoundFile = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = reader.result;
      try {
        localStorage.setItem(STORAGE_KEY_CUSTOM_SOUND, dataUrl);
        setCustomSoundUrl(dataUrl);
        setCustomSoundLabel(file.name);
      } catch (err) {
        if (err.name === 'QuotaExceededError') {
          setError('Custom sound file too large for storage. Use a shorter/smaller file.');
        }
      }
    };
    reader.readAsDataURL(file);
  };

  const clearCustomSound = () => {
    localStorage.removeItem(STORAGE_KEY_CUSTOM_SOUND);
    setCustomSoundUrl('');
    setCustomSoundLabel('');
  };

  const stopTimer = () => {
    const start = timerStartRef.current;
    setTimerRunning(false);
    if (intervalRef.current) clearInterval(intervalRef.current);
    timerStartRef.current = null;
    if (start) {
      const minutes = Math.floor((Date.now() - start) / 60000);
      if (minutes > 0) {
        addTaskDuration(id, minutes)
          .then(setTask)
          .catch((e) => setError(e.message));
      }
    }
  };

  if (loading) {
    return (
      <div className="page-header">
        <h1>Task</h1>
        <p>Loading...</p>
      </div>
    );
  }
  if (error) {
    return (
      <div className="page-header">
        <h1>Task</h1>
        <p style={{ color: 'var(--error)' }}>{error}</p>
      </div>
    );
  }
  if (!task) {
    return (
      <div className="page-header">
        <h1>Task</h1>
        <p>Task not found.</p>
      </div>
    );
  }

  const due = task.dueDate ? new Date(task.dueDate).toLocaleDateString() : '—';
  return (
    <div>
      <header className="page-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1>{task.title}</h1>
          <p style={{ color: 'var(--text-muted)', margin: 0 }}>Type: {task.type} · Status: {task.status} · Priority: {task.priority}</p>
        </div>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <Link to={`/tasks/${id}/edit`} className="primary">Edit</Link>
        </div>
      </header>

      {/* Activity timer - prominent at top */}
      <div className="card" style={{ marginBottom: '1.5rem', borderLeft: '4px solid var(--accent)' }}>
        <div className="card-title" style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <span role="img" aria-label="timer">⏱</span> Activity timer
        </div>
        <p style={{ color: 'var(--text-muted)', margin: '0 0 0.75rem', fontSize: '0.9rem' }}>
          Track time spent on this task. Start when you begin, stop when you finish.
        </p>
        {(task.durationMinutes != null && task.durationMinutes > 0) && (
          <p style={{ margin: '0 0 0.75rem' }}>
            <strong>Total time logged:</strong> {task.durationMinutes} min
          </p>
        )}
        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem', flexWrap: 'wrap' }}>
          <span style={{ fontFamily: 'monospace', fontSize: '1.75rem', fontWeight: 600 }}>
            {formatTime(elapsedSeconds)}
          </span>
          <span style={{ fontSize: '0.95rem', color: 'var(--text-muted)' }}>
            ({Math.floor(elapsedSeconds / 60)} min {elapsedSeconds % 60} sec)
          </span>
          {!timerRunning ? (
            <button type="button" onClick={startTimer} className="primary">Start timer</button>
          ) : (
            <button type="button" onClick={stopTimer} className="primary" style={{ background: 'var(--error)' }}>Stop & save</button>
          )}
        </div>

        <div style={{ marginTop: '1.25rem', paddingTop: '1rem', borderTop: '1px solid var(--border)' }}>
          <div className="card-title" style={{ fontSize: '0.9rem', marginBottom: '0.5rem' }}>Sound when timer reaches duration</div>
          <p style={{ color: 'var(--text-muted)', margin: '0 0 0.75rem', fontSize: '0.85rem' }}>
            Play a sound after a set duration (e.g. 30 sec). Set both to 0 to disable.
          </p>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem', alignItems: 'center', marginBottom: '0.75rem' }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
              <input
                type="number"
                min={0}
                max={99}
                value={notifyAfterMinutes}
                onChange={(e) => setNotifyAfterMinutes(Number(e.target.value) || 0)}
                onBlur={saveNotifyAfter}
                className="form-input"
                style={{ width: '3.5rem' }}
              />
              <span>min</span>
            </label>
            <label style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
              <input
                type="number"
                min={0}
                max={59}
                value={notifyAfterSeconds}
                onChange={(e) => setNotifyAfterSeconds(Number(e.target.value) || 0)}
                onBlur={saveNotifyAfter}
                className="form-input"
                style={{ width: '3.5rem' }}
              />
              <span>sec</span>
            </label>
            <button type="button" onClick={saveNotifyAfter} className="btn-link">Save</button>
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.5rem', alignItems: 'center' }}>
            <span style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>Notification sound:</span>
            {customSoundUrl ? (
              <>
                <span style={{ fontSize: '0.85rem' }}>{customSoundLabel || 'Custom'}</span>
                <button type="button" onClick={clearCustomSound} className="btn-link">Remove custom</button>
              </>
            ) : (
              <span style={{ fontSize: '0.85rem' }}>Default alarm beep</span>
            )}
            <label className="btn-link" style={{ margin: 0, cursor: 'pointer' }}>
              {customSoundUrl ? 'Change sound' : 'Choose sound from your device'}
              <input type="file" accept="audio/*" onChange={handleCustomSoundFile} style={{ display: 'none' }} />
            </label>
          </div>
          <p style={{ color: 'var(--text-muted)', margin: '0.5rem 0 0', fontSize: '0.8rem' }}>
            Use the default alarm beep, or pick an audio file from your device (e.g. MP3, WAV).
          </p>
        </div>
      </div>

      <div className="card">
        <p style={{ margin: '0 0 0.5rem' }}><strong>Due:</strong> {due}</p>
        {task.recurring && <p style={{ margin: '0 0 0.5rem' }}><strong>Recurring:</strong> {task.recurrenceRule}</p>}
        {task.notes && <p style={{ margin: 0, color: 'var(--text)', lineHeight: 1.5 }}>{task.notes}</p>}
      </div>
    </div>
  );
}
