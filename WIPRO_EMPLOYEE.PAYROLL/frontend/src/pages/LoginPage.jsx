import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ShieldCheck, Users, FileText, BarChart3, Lock, Mail, Eye, EyeOff, ArrowRight, UserCog } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { Modal } from '../components/Common';
import WiproLogo from '../components/WiproLogo';
import { getDashboardPath, normalizeRole } from '../utils/auth';

const ROLE_OPTIONS = [
  { value: 'ADMIN', label: 'Admin' },
  { value: 'MANAGER', label: 'Manager' },
  { value: 'EMPLOYEE', label: 'Employee' },
];

export default function LoginPage() {
  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [selectedRole, setSelectedRole] = useState('EMPLOYEE');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPass, setShowPass] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  // Forgot password modal state
  const [showForgot, setShowForgot] = useState(false);
  const [forgotStep, setForgotStep] = useState(1);
  const [forgotEmail, setForgotEmail] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [forgotLoading, setForgotLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!email || !password) {
      setError('Please enter both email and password.');
      return;
    }
    setSubmitting(true);
    try {
      // Backend validates selectedRole against the account's actual database role.
      // Redirect ALWAYS uses the authenticated backend role as the source of truth.
      const user = await login(email, password, selectedRole);
      const actualRole = normalizeRole(user?.role);
      const targetPath = getDashboardPath(actualRole);
      if (!actualRole || targetPath === '/login') {
        setError('Unable to verify your account role. Please contact HR administrator.');
        return;
      }
      showToast(`Welcome back, ${user.fullName}! Signed in as ${actualRole}.`, 'success');
      navigate(targetPath, { replace: true });
    } catch (err) {
      setError(extractError(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleRequestReset = async (e) => {
    e.preventDefault();
    setForgotLoading(true);
    try {
      const { data } = await api.post('/auth/forgot-password', { email: forgotEmail });
      setResetToken(data.resetToken || '');
      setForgotStep(2);
      showToast('Reset token generated! Enter your new password.', 'info');
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setForgotLoading(false);
    }
  };

  const handleConfirmReset = async (e) => {
    e.preventDefault();
    setForgotLoading(true);
    try {
      await api.post('/auth/reset-password', { token: resetToken, newPassword });
      showToast('Password reset successfully! Please sign in.', 'success');
      setShowForgot(false);
      setForgotStep(1);
      setEmail(forgotEmail);
      setPassword('');
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setForgotLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-hero">
        <div className="position-relative" style={{ zIndex: 1 }}>
          <WiproLogo variant="light" subtitle="Enterprise Workforce & Payroll Portal" size="lg" />
        </div>

        <div className="position-relative my-auto" style={{ zIndex: 1 }}>
          <h1 className="fw-bold mb-3" style={{ fontSize: 38, lineHeight: 1.18, letterSpacing: '-0.02em' }}>
            Powering Wipro&apos;s Workforce, Attendance &amp; Payroll Operations.
          </h1>
          <p style={{ color: 'rgba(224,231,255,0.85)', fontSize: 15.5, maxWidth: 500 }}>
            A unified IT enterprise portal built with Spring Boot Microservices, JWT Security, automated leave-to-payroll calculations in INR (₹), and instant PDF payslip generation.
          </p>

          <div className="row g-3 mt-4" style={{ maxWidth: 520 }}>
            {[
              { icon: Users, title: 'Employee Directory', desc: 'Profiles & departments' },
              { icon: ShieldCheck, title: 'Role-Based JWT Auth', desc: 'Admin, Manager, Employee' },
              { icon: FileText, title: 'PDF Payslips', desc: 'Automated calculations' },
              { icon: BarChart3, title: 'Performance Analytics', desc: 'Monthly & yearly KPIs' },
            ].map((f) => (
              <div className="col-6" key={f.title}>
                <div className="p-3 rounded-3" style={{ background: 'rgba(255,255,255,0.08)', border: '1px solid rgba(255,255,255,0.1)' }}>
                  <f.icon size={19} className="mb-2 text-info" />
                  <div className="fw-semibold" style={{ fontSize: 13.5 }}>{f.title}</div>
                  <div style={{ fontSize: 11.5, color: 'rgba(203,213,225,0.75)' }}>{f.desc}</div>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="position-relative small" style={{ color: 'rgba(224,231,255,0.68)', zIndex: 1 }}>
          © {new Date().getFullYear()} Wipro Limited. Secured by Spring Security &amp; JWT.
        </div>
      </div>

      <div className="auth-form-side">
        <div className="auth-card">
          <div className="d-lg-none mb-3">
            <WiproLogo variant="dark" subtitle="Employee Management & Payroll" size="md" />
          </div>
          <div className="mb-4">
            <h2 className="fw-bold mb-1" style={{ color: 'var(--navy-900)', fontSize: 25 }}>Sign In to Wipro EMS</h2>
            <p className="text-muted small mb-0">Select your role and enter your corporate credentials.</p>
          </div>

          {error && (
            <div className="alert alert-danger py-2 px-3 small rounded-3 mb-3">{error}</div>
          )}

          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label htmlFor="login-role" className="form-label d-flex align-items-center gap-1">
                <UserCog size={14} /> Login As (Role)
              </label>
              <select
                id="login-role"
                name="role"
                className="form-select"
                value={selectedRole}
                onChange={(e) => { setSelectedRole(e.target.value); setError(''); }}
              >
                {ROLE_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>{opt.label} ({opt.value})</option>
                ))}
              </select>
              <div className="form-text" style={{ fontSize: 11.5 }}>
                Verified against your authenticated account role on the server.
              </div>
            </div>

            <div className="mb-3">
              <label className="form-label">Email Address</label>
              <div className="input-group">
                <span className="input-group-text bg-light border-end-0"><Mail size={16} color="#64748b" /></span>
                <input
                  type="email"
                  className="form-control border-start-0"
                  placeholder="name@company.com"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </div>
            </div>

            <div className="mb-3">
              <div className="d-flex justify-content-between align-items-center mb-1">
                <label className="form-label mb-0">Password</label>
                <button
                  type="button"
                  className="btn btn-link btn-sm p-0 text-decoration-none fw-semibold"
                  style={{ fontSize: 12, color: 'var(--navy-700)' }}
                  onClick={() => { setShowForgot(true); setForgotStep(1); setForgotEmail(email); }}
                >
                  Forgot Password?
                </button>
              </div>
              <div className="input-group">
                <span className="input-group-text bg-light border-end-0"><Lock size={16} color="#64748b" /></span>
                <input
                  type={showPass ? 'text' : 'password'}
                  className="form-control border-start-0 border-end-0"
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className="input-group-text bg-light border-start-0"
                  onClick={() => setShowPass(!showPass)}
                >
                  {showPass ? <EyeOff size={16} color="#64748b" /> : <Eye size={16} color="#64748b" />}
                </button>
              </div>
            </div>

            <button type="submit" className="btn btn-navy w-100 justify-content-center py-2 mt-2" disabled={submitting}>
              {submitting ? 'Signing in...' : <>Sign In as {ROLE_OPTIONS.find((r) => r.value === selectedRole)?.label} <ArrowRight size={16} /></>}
            </button>
          </form>

          <div className="text-center mt-3 small text-muted">
            New employee?{' '}
            <Link to="/register" className="fw-semibold text-decoration-none" style={{ color: 'var(--navy-800)' }}>
              Create an account
            </Link>
          </div>

          <div className="mt-4 pt-3 border-top small text-muted text-center">
            Public registration creates <strong>EMPLOYEE</strong> accounts only. Managers are provisioned by an authorized Administrator.
          </div>
        </div>
      </div>

      <Modal
        show={showForgot}
        title={forgotStep === 1 ? 'Reset Password' : 'Create New Password'}
        size="sm"
        onClose={() => setShowForgot(false)}
      >
        {forgotStep === 1 ? (
          <form onSubmit={handleRequestReset}>
            <p className="small text-muted">Enter your registered email to generate a secure 30-minute password reset token.</p>
            <div className="mb-3">
              <label className="form-label">Email Address</label>
              <input type="email" className="form-control" value={forgotEmail} onChange={(e) => setForgotEmail(e.target.value)} required />
            </div>
            <button type="submit" className="btn btn-navy w-100 justify-content-center" disabled={forgotLoading}>
              {forgotLoading ? 'Generating...' : 'Generate Reset Token'}
            </button>
          </form>
        ) : (
          <form onSubmit={handleConfirmReset}>
            <div className="alert alert-info py-2 px-3 small">
              <strong>Reset Token Generated:</strong> Use the token below to complete your password reset.
            </div>
            <div className="mb-3">
              <label className="form-label">Reset Token</label>
              <input type="text" className="form-control font-monospace small" value={resetToken} onChange={(e) => setResetToken(e.target.value)} required />
            </div>
            <div className="mb-3">
              <label className="form-label">New Password</label>
              <input type="password" className="form-control" minLength={6} placeholder="Minimum 6 characters" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
            </div>
            <button type="submit" className="btn btn-navy w-100 justify-content-center" disabled={forgotLoading}>
              {forgotLoading ? 'Resetting...' : 'Reset Password'}
            </button>
          </form>
        )}
      </Modal>
    </div>
  );
}
