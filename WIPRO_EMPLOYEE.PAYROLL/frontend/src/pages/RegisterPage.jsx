import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { UserPlus, ArrowLeft } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { extractError } from '../api/client';
import WiproLogo from '../components/WiproLogo';

export default function RegisterPage() {
  const { register } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    designation: 'Software Associate',
    password: '',
    confirmPassword: '',
  });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const strength = (() => {
    const p = form.password;
    if (!p) return 0;
    let s = 0;
    if (p.length >= 6) s++;
    if (/[A-Z]/.test(p)) s++;
    if (/[0-9]/.test(p)) s++;
    if (/[^A-Za-z0-9]/.test(p)) s++;
    return s;
  })();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setSubmitting(true);
    try {
      await register({
        fullName: form.fullName,
        email: form.email,
        phone: form.phone,
        designation: form.designation,
        password: form.password,
      });
      showToast('Account created successfully! Welcome to Wipro Limited EMS.', 'success');
      navigate('/employee/dashboard');
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const strengthColors = ['#e2e8f0', '#ef4444', '#f59e0b', '#3b82f6', '#059669'];
  const strengthLabels = ['', 'Weak', 'Fair', 'Good', 'Strong'];

  return (
    <div className="auth-page">
      <div className="auth-hero">
        <div className="position-relative" style={{ zIndex: 1 }}>
          <WiproLogo variant="light" subtitle="Employee Self-Service Onboarding" size="lg" />
        </div>
        <div className="position-relative my-auto" style={{ zIndex: 1 }}>
          <h1 className="fw-bold mb-3" style={{ fontSize: 36, lineHeight: 1.2 }}>
            Join Wipro Limited&apos;s Unified HR Workspace.
          </h1>
          <p style={{ color: 'rgba(226,232,240,0.8)', fontSize: 15, maxWidth: 480 }}>
            Register to access daily attendance tracking, leave applications, real-time notifications, performance reviews, and downloadable monthly PDF payslips.
          </p>
        </div>
        <div className="position-relative small" style={{ color: 'rgba(203,213,225,0.6)', zIndex: 1 }}>
          Passwords are encrypted using BCrypt before storage.
        </div>
      </div>

      <div className="auth-form-side">
        <div className="auth-card" style={{ maxWidth: 500 }}>
          <div className="mb-4">
            <h2 className="fw-bold mb-1" style={{ color: 'var(--navy-900)', fontSize: 24 }}>Employee Registration</h2>
            <p className="text-muted small mb-0">New self-registered accounts are created with the <strong>EMPLOYEE</strong> role.</p>
          </div>

          {error && <div className="alert alert-danger py-2 px-3 small rounded-3">{error}</div>}

          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label className="form-label">Full Name *</label>
              <input name="fullName" className="form-control" placeholder="Enter your full name" value={form.fullName} onChange={handleChange} required />
            </div>
            <div className="mb-3">
              <label className="form-label">Email Address *</label>
              <input name="email" type="email" className="form-control" placeholder="you@example.com" value={form.email} onChange={handleChange} required />
            </div>
            <div className="row g-3 mb-3">
              <div className="col-sm-6">
                <label className="form-label">Phone</label>
                <input name="phone" className="form-control" placeholder="+91-80-4001-0199" value={form.phone} onChange={handleChange} />
              </div>
              <div className="col-sm-6">
                <label className="form-label">Designation</label>
                <input name="designation" className="form-control" value={form.designation} onChange={handleChange} />
              </div>
            </div>
            <div className="mb-3">
              <label className="form-label">Password *</label>
              <input name="password" type="password" className="form-control" placeholder="At least 6 characters" value={form.password} onChange={handleChange} required />
              {form.password && (
                <div className="d-flex align-items-center gap-2 mt-2">
                  <div className="d-flex gap-1 flex-grow-1">
                    {[1, 2, 3, 4].map((i) => (
                      <div key={i} style={{ height: 4, flex: 1, borderRadius: 2, background: i <= strength ? strengthColors[strength] : '#e2e8f0' }} />
                    ))}
                  </div>
                  <span className="small fw-semibold" style={{ color: strengthColors[strength], fontSize: 11 }}>{strengthLabels[strength]}</span>
                </div>
              )}
            </div>
            <div className="mb-3">
              <label className="form-label">Confirm Password *</label>
              <input name="confirmPassword" type="password" className="form-control" placeholder="Re-enter password" value={form.confirmPassword} onChange={handleChange} required />
            </div>

            <button type="submit" className="btn btn-navy w-100 justify-content-center py-2 mt-2" disabled={submitting}>
              <UserPlus size={16} />
              {submitting ? 'Creating Account...' : 'Create Account'}
            </button>
          </form>

          <div className="text-center mt-4 small">
            <Link to="/login" className="text-decoration-none fw-semibold d-inline-flex align-items-center gap-1" style={{ color: 'var(--navy-800)' }}>
              <ArrowLeft size={14} /> Back to Sign In
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
