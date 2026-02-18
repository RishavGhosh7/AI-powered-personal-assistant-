import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { login, register, requestOtp, verifyOtp, setStoredToken } from '../api/auth';

const TAB_PASSWORD = 'password';
const TAB_OTP = 'otp';

export default function Login() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [tab, setTab] = useState(TAB_PASSWORD);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [otpSent, setOtpSent] = useState(false);

  const calendarError = searchParams.get('calendar') === 'error';
  if (calendarError && !error) setError('Calendar connection failed.');

  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!email.trim()) { setError('Email required'); return; }
    if (!password) { setError('Password required'); return; }
    setLoading(true);
    try {
      let res;
      try {
        res = await login(email.trim(), password);
      } catch (loginErr) {
        const loginMsg = loginErr.message || '';
        if (loginMsg.includes('OTP') || loginMsg.includes('set a password')) {
          setError(loginMsg);
          return;
        }
        // Login failed: try to create account (new user) or show wrong password (existing user)
        try {
          res = await register(email.trim(), password);
        } catch (registerErr) {
          const regMsg = registerErr.message || '';
          if (regMsg.includes('already registered')) {
            setError('Invalid email or password');
            return;
          }
          throw registerErr;
        }
      }
      setStoredToken(res.token);
      navigate('/', { replace: true });
      window.dispatchEvent(new Event('auth:login'));
    } catch (err) {
      setError(err.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const handleSendOtp = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!email.trim()) { setError('Email required'); return; }
    setLoading(true);
    try {
      const res = await requestOtp(email.trim());
      setOtpSent(true);
      setMessage(res?.message || 'Check your email for the code.');
    } catch (err) {
      setError(err.message || 'Failed to send code');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    if (!email.trim() || !code.trim()) { setError('Email and code required'); return; }
    setLoading(true);
    try {
      const res = await verifyOtp(email.trim(), code.trim());
      setStoredToken(res.token);
      navigate('/', { replace: true });
      window.dispatchEvent(new Event('auth:login'));
    } catch (err) {
      setError(err.message || 'Invalid or expired code');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-card card">
        <h1 style={{ marginBottom: '0.25rem' }}>Welcome</h1>
        <p style={{ color: 'var(--text-muted)', marginBottom: '1.5rem' }}>Sign in or create an account</p>

        <div className="login-tabs">
          <button
            type="button"
            className={tab === TAB_PASSWORD ? 'active' : ''}
            onClick={() => { setTab(TAB_PASSWORD); setError(''); setMessage(''); setOtpSent(false); }}
          >
            Password
          </button>
          <button
            type="button"
            className={tab === TAB_OTP ? 'active' : ''}
            onClick={() => { setTab(TAB_OTP); setError(''); setMessage(''); setOtpSent(false); }}
          >
            Email OTP
          </button>
        </div>

        {error && <p className="login-error">{error}</p>}
        {message && <p className="login-message">{message}</p>}

        {tab === TAB_PASSWORD && (
          <form onSubmit={handlePasswordSubmit}>
            <label className="form-label">
              Email
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="form-input"
                autoComplete="email"
              />
            </label>
            <label className="form-label">
              Password
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Min 6 characters"
                className="form-input"
                autoComplete="current-password"
                minLength={6}
              />
            </label>
            <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginBottom: '1rem' }}>
              New user? Use your email and a password (min 6 characters). We’ll create your account on first use.
            </p>
            <button type="submit" disabled={loading} className="primary" style={{ width: '100%' }}>
              {loading ? 'Signing in…' : 'Sign in or create account'}
            </button>
          </form>
        )}

        {tab === TAB_OTP && (
          <>
            {!otpSent ? (
              <form onSubmit={handleSendOtp}>
                <label className="form-label">
                  Email
                  <input
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="you@example.com"
                    className="form-input"
                    autoComplete="email"
                  />
                </label>
                <button type="submit" disabled={loading} className="primary" style={{ width: '100%' }}>
                  {loading ? 'Sending…' : 'Send code'}
                </button>
              </form>
            ) : (
              <form onSubmit={handleVerifyOtp}>
                <label className="form-label">
                  Code
                  <input
                    type="text"
                    value={code}
                    onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                    placeholder="000000"
                    className="form-input"
                    maxLength={6}
                    autoComplete="one-time-code"
                  />
                </label>
                <button type="submit" disabled={loading} className="primary" style={{ width: '100%' }}>
                  {loading ? 'Verifying…' : 'Verify'}
                </button>
                <button
                  type="button"
                  className="btn-link"
                  style={{ marginTop: '0.5rem', width: '100%' }}
                  onClick={() => { setOtpSent(false); setCode(''); setMessage(''); }}
                >
                  Use a different email
                </button>
              </form>
            )}
          </>
        )}
      </div>
    </div>
  );
}
