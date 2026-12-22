import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { authApi } from '../api/apiClient';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    if (!token) return setError('Invalid reset link. Please request a new link.');
    if (password.length < 8) return setError('Password must contain at least 8 characters.');
    if (password !== confirmPassword) return setError('Passwords do not match.');

    setLoading(true);
    try {
      const response = await authApi.resetPassword({ token, newPassword: password });
      setMessage(response.data?.message || 'Password reset successful. Please sign in.');
    } catch (err) {
      setError(err.response?.data?.message || 'Reset link is invalid or expired. Please request a new one.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-form-panel" style={{ width: '100%', justifyContent: 'center' }}>
        <div className="auth-card">
          <h2 style={{ marginBottom: 10 }}>Reset Password</h2>
          <p style={{ color: 'var(--text-muted)', marginBottom: 20 }}>
            Enter and confirm your new password.
          </p>
          {message && <div className="alert alert-success">{message}</div>}
          {error && <div className="alert alert-error">{error}</div>}
          <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 14 }}>
            <div className="form-group">
              <label className="form-label">New Password *</label>
              <input className="form-control" type="password" minLength={8} value={password}
                onChange={(e) => setPassword(e.target.value)} required />
            </div>
            <div className="form-group">
              <label className="form-label">Confirm New Password *</label>
              <input className="form-control" type="password" minLength={8} value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)} required />
            </div>
            <button className="btn btn-primary" type="submit" disabled={loading || !!message}>
              {loading ? 'Updating...' : 'Reset Password'}
            </button>
          </form>
          <p style={{ marginTop: 20, textAlign: 'center' }}>
            <Link to="/login" style={{ color: '#800029', fontWeight: 600 }}>Back to Sign In</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
