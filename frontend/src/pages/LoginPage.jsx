
import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Award,
  FlaskConical,
  Sparkles,
  AlertCircle,
  CheckCircle2,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import KLUniversityLogo from '../components/KLUniversityLogo';
import { getDashboardPathByRole } from '../components/Layout';

function extractErrorMessage(err) {
  const data = err?.response?.data;

  if (data?.validationErrors) {
    const first = Object.values(data.validationErrors)[0];
    if (first) return first;
  }

  if (data?.message) return data.message;

  if (err?.response?.status === 401) {
    return 'Invalid username/email or password.';
  }

  if (err?.response?.status === 503) {
    return 'Authentication service is starting up. Please retry in a moment.';
  }

  if (err?.code === 'ECONNABORTED' || !err?.response) {
    return 'Unable to reach KL University server. Please verify backend services are running.';
  }

  return 'Authentication failed. Please check your credentials.';
}

export default function LoginPage() {
  const { login, register, loading } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login');
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const [form, setForm] = useState({
    usernameOrEmail: '',
    password: '',
    username: '',
    email: '',
    fullName: '',
    role: 'STUDENT',
    department: 'Computer Science',
  });

  const handleChange = (e) => {
    setForm((prev) => ({
      ...prev,
      [e.target.name]: e.target.value,
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    setError('');
    setSuccessMsg('');

    try {
      if (mode === 'login') {
        const authData = await login({
          usernameOrEmail: form.usernameOrEmail.trim(),
          password: form.password,
        });

        navigate(getDashboardPathByRole(authData?.role), {
          replace: true,
        });
      } else {
        if (
          !form.fullName.trim() ||
          !form.username.trim() ||
          !form.email.trim() ||
          form.password.length < 6
        ) {
          setError(
            'Please fill all required fields (password minimum 6 characters).'
          );
          return;
        }

        // Debug: check selected role before sending registration request
        console.log('Selected registration role:', form.role);

        const registered = await register({
          username: form.username.trim(),
          email: form.email.trim(),
          password: form.password,
          fullName: form.fullName.trim(),
          role: form.role,
          department: form.department.trim() || 'Computer Science',
        });

        console.log('Registration response:', registered);

        setMode('login');

        setSuccessMsg(
          `Account created for ${registered.email} (${registered.role}). Please sign in with your email and password.`
        );

        setForm((prev) => ({
          ...prev,
          usernameOrEmail: '',
          password: '',
          username: '',
          email: '',
          fullName: '',
        }));
      }
    } catch (err) {
      console.error('Authentication error:', err);
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="auth-page">
      <div
        className="auth-hero"
        style={{
          backgroundImage: "url('/images/kl-campus.jpg')",
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
          <KLUniversityLogo size={50} light />

          <div>
            <div
              style={{
                fontSize: '1.35rem',
                fontWeight: 800,
                letterSpacing: '-0.01em',
              }}
            >
              KL University
            </div>

            <div
              style={{
                fontSize: '0.84rem',
                color: '#fce7f3',
                fontWeight: 500,
              }}
            >
              Deemed to be University &bull; Student Management Portal
            </div>
          </div>
        </div>

        <div style={{ maxWidth: 500, margin: '28px 0' }}>
          <span className="kl-pill" style={{ marginBottom: 18 }}>
            KL University Academic Portal
          </span>

          <h1
            style={{
              fontSize: '2.55rem',
              fontWeight: 800,
              lineHeight: 1.15,
              marginBottom: 12,
              color: '#ffffff',
            }}
          >
            Welcome to KL University
          </h1>

          <p
            style={{
              color: '#fce7f3',
              fontSize: '1.12rem',
              fontWeight: 600,
              marginBottom: 14,
            }}
          >
            Your Learning Journey Begins Here
          </p>

          <p
            style={{
              color: 'rgba(255, 255, 255, 0.88)',
              fontSize: '0.96rem',
              marginBottom: 28,
              lineHeight: 1.6,
            }}
          >
            Access courses, examination grades, department cohorts, and student
            academic records in one unified KL University platform.
          </p>

          <div style={{ display: 'grid', gap: 12 }}>
            <div className="kl-highlight-card">
              <div className="kl-highlight-icon">
                <Award size={20} />
              </div>

              <div>
                <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>
                  Academic Excellence
                </div>
                <div style={{ fontSize: '0.8rem', color: '#fce7f3' }}>
                  NAAC A++ accredited curriculum &amp; outcome-based education
                </div>
              </div>
            </div>

            <div className="kl-highlight-card">
              <div className="kl-highlight-icon">
                <FlaskConical size={20} />
              </div>

              <div>
                <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>
                  Innovation &amp; Research
                </div>
                <div style={{ fontSize: '0.8rem', color: '#fce7f3' }}>
                  Centers of excellence driving patents, labs, and industry
                  projects
                </div>
              </div>
            </div>

            <div className="kl-highlight-card">
              <div className="kl-highlight-icon">
                <Sparkles size={20} />
              </div>

              <div>
                <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>
                  A Vibrant Campus Life
                </div>
                <div style={{ fontSize: '0.8rem', color: '#fce7f3' }}>
                  Clubs, leadership, cultural fests, and holistic student growth
                </div>
              </div>
            </div>
          </div>
        </div>

        <div
          style={{
            fontSize: '0.8rem',
            color: 'rgba(252, 231, 243, 0.85)',
            display: 'flex',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: 8,
          }}
        >
          <span>&copy; 2026 KL University &bull; Student Management System</span>
          <span>Green Fields, Vaddeswaram</span>
        </div>
      </div>

      <div className="auth-form-panel">
        <div className="auth-card">
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 12,
              marginBottom: 20,
            }}
          >
            <KLUniversityLogo size={38} light={false} />

            <div>
              <div
                style={{
                  fontWeight: 800,
                  fontSize: '1.02rem',
                  color: '#800029',
                }}
              >
                KL University
              </div>

              <div
                style={{
                  fontSize: '0.76rem',
                  color: 'var(--text-muted)',
                }}
              >
                Unified Campus Access
              </div>
            </div>
          </div>

          <div
            style={{
              display: 'flex',
              gap: 8,
              marginBottom: 22,
              background: '#fdf2f6',
              padding: 5,
              borderRadius: 11,
              border: '1px solid #f5d0de',
            }}
          >
            <button
              type="button"
              onClick={() => {
                setMode('login');
                setError('');
              }}
              className="btn"
              style={{
                flex: 1,
                background: mode === 'login' ? '#800029' : 'transparent',
                color: mode === 'login' ? '#ffffff' : '#800029',
                boxShadow:
                  mode === 'login'
                    ? '0 2px 8px rgba(128, 0, 41, 0.25)'
                    : 'none',
              }}
            >
              Sign In
            </button>

            <button
              type="button"
              onClick={() => {
                setMode('register');
                setError('');
                setSuccessMsg('');
              }}
              className="btn"
              style={{
                flex: 1,
                background: mode === 'register' ? '#800029' : 'transparent',
                color: mode === 'register' ? '#ffffff' : '#800029',
                boxShadow:
                  mode === 'register'
                    ? '0 2px 8px rgba(128, 0, 41, 0.25)'
                    : 'none',
              }}
            >
              Create Account
            </button>
          </div>

          <h2
            style={{
              fontSize: '1.35rem',
              fontWeight: 800,
              marginBottom: 4,
              color: '#1f1218',
            }}
          >
            {mode === 'login'
              ? 'Portal Sign In'
              : 'KL University Registration'}
          </h2>

          <p
            style={{
              fontSize: '0.86rem',
              color: 'var(--text-muted)',
              marginBottom: 18,
            }}
          >
            {mode === 'login'
              ? 'Sign in with your registered email or username.'
              : 'Create a Faculty or Student account, then sign in.'}
          </p>

          {error && (
            <div className="alert alert-error" role="alert">
              <AlertCircle size={18} />
              <span>{error}</span>
            </div>
          )}

          {successMsg && (
            <div className="alert alert-success" role="status">
              <CheckCircle2 size={18} />
              <span>{successMsg}</span>
            </div>
          )}

          <form
            onSubmit={handleSubmit}
            style={{ display: 'grid', gap: 13 }}
          >
            {mode === 'login' ? (
              <div className="form-group">
                <label className="form-label">Email or Username *</label>

                <input
                  className="form-control"
                  name="usernameOrEmail"
                  value={form.usernameOrEmail}
                  onChange={handleChange}
                  placeholder="Enter your registered email or username"
                  required
                />
              </div>
            ) : (
              <>
                <div className="form-group">
                  <label className="form-label">Full Name *</label>

                  <input
                    className="form-control"
                    name="fullName"
                    value={form.fullName}
                    onChange={handleChange}
                    placeholder="Enter full name"
                    required
                  />
                </div>

                <div className="form-grid">
                  <div className="form-group">
                    <label className="form-label">Username *</label>

                    <input
                      className="form-control"
                      name="username"
                      value={form.username}
                      onChange={handleChange}
                      placeholder="Enter username"
                      minLength={3}
                      required
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label">Role *</label>

                    <select
                      className="form-control"
                      name="role"
                      value={form.role}
                      onChange={handleChange}
                      required
                    >
                      <option value="STUDENT">STUDENT</option>
                      <option value="FACULTY">FACULTY</option>
                    </select>
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label">Email Address *</label>

                  <input
                    type="email"
                    className="form-control"
                    name="email"
                    value={form.email}
                    onChange={handleChange}
                    placeholder="Enter email address"
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Department</label>

                  <input
                    className="form-control"
                    name="department"
                    value={form.department}
                    onChange={handleChange}
                    placeholder="Computer Science"
                  />
                </div>
              </>
            )}

            <div className="form-group">
              <label className="form-label">Password *</label>

              <input
                type="password"
                className="form-control"
                name="password"
                value={form.password}
                onChange={handleChange}
                placeholder="Enter password"
                minLength={mode === 'register' ? 6 : 1}
                required
              />
            </div>

            <button
              type="submit"
              className="btn btn-primary"
              disabled={loading}
              style={{
                width: '100%',
                padding: '12px',
                fontSize: '0.94rem',
                marginTop: 4,
              }}
            >
              {loading
                ? 'Please wait...'
                : mode === 'login'
                  ? 'Sign In to KL University'
                  : 'Create Account'}
            </button>
            {mode === 'login' && (
              <div style={{ textAlign: 'right', marginTop: 4 }}>
                <a href="/forgot-password" style={{ color: '#800029', fontWeight: 600, textDecoration: 'none' }}>
                  Forgot Password?
                </a>
              </div>
            )}
          </form>
        </div>
      </div>
    </div>
  );
}
