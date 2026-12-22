import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { authApi } from '../api/apiClient';
import KLUniversityLogo from '../components/KLUniversityLogo';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    setLoading(true);
    try {
      const response = await authApi.forgotPassword({ email });
      setMessage(response.data?.message || 'If this email is registered, a reset link will be sent.');
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to process request. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-form-panel" style={{ width: '100%', justifyContent: 'center' }}>
        <div className="auth-card">
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
            <KLUniversityLogo size={42} light={false} />
            <strong style={{ color: '#800029' }}>KL University</strong>
          </div>
          <h2>Forgot Password?</h2>
          <p style={{ color: 'var(--text-muted)', margin: '12px 0 22px' }}>
            Enter your registered email address to receive a password reset link.
          </p>
          {message && <div className="alert alert-success">{message}</div>}
          {error && <div className="alert alert-error">{error}</div>}
          <form onSubmit={handleSubmit} style={{ display: 'grid', gap: 14 }}>
            <div className="form-group">
              <label className="form-label">Registered Email *</label>
              <input
                type="email"
                className="form-control"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="Enter your registered email"
                required
              />
            </div>
            <button className="btn btn-primary" type="submit" disabled={loading}>
              {loading ? 'Sending...' : 'Send Reset Link'}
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
