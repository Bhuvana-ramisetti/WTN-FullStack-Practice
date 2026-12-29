import { useState, useEffect } from 'react';
import { Lock, Save, UserCircle, Shield } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { initials, formatDateTime } from '../utils/format';

export default function UserProfilePage() {
  const { user, refreshMe } = useAuth();
  const { showToast } = useToast();

  const [emp, setEmp] = useState(null);
  const [contact, setContact] = useState({ phone: '', address: '', emergencyContact: '' });
  const [pwForm, setPwForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [savingContact, setSavingContact] = useState(false);
  const [savingPw, setSavingPw] = useState(false);

  useEffect(() => {
    api.get('/employees/me')
      .then((r) => {
        setEmp(r.data);
        setContact({ phone: r.data.phone || '', address: r.data.address || '', emergencyContact: r.data.emergencyContact || '' });
      })
      .catch(() => {});
  }, []);

  const handleSaveContact = async (e) => {
    e.preventDefault();
    if (!emp) return;
    setSavingContact(true);
    try {
      const { data } = await api.put(`/employees/${emp.id}`, contact);
      setEmp(data);
      showToast('Contact information updated!', 'success');
      refreshMe();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setSavingContact(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    if (pwForm.newPassword !== pwForm.confirmPassword) {
      showToast('New passwords do not match.', 'error');
      return;
    }
    setSavingPw(true);
    try {
      await api.post('/auth/change-password', {
        currentPassword: pwForm.currentPassword,
        newPassword: pwForm.newPassword,
      });
      showToast('Password updated successfully!', 'success');
      setPwForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setSavingPw(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">User Profile &amp; Security</h1>
          <p className="page-subtitle">Manage your account details, contact information, and password.</p>
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-5">
          <div className="ems-card p-4 text-center">
            <div className="avatar-circle mx-auto mb-3" style={{ width: 84, height: 84, fontSize: 30, background: 'var(--navy-900)' }}>
              {initials(user?.fullName)}
            </div>
            <h4 className="fw-bold mb-1" style={{ color: 'var(--navy-900)' }}>{user?.fullName}</h4>
            <div className="text-muted small mb-2">{user?.email}</div>
            <span className="status-badge status-navy"><Shield size={12} /> {user?.role}</span>
            <hr className="my-4" />
            <dl className="row small text-start mb-0">
              <dt className="col-5 text-muted">Employee ID</dt><dd className="col-7 fw-semibold">{emp?.employeeCode || (user?.employeeId ? `#${user.employeeId}` : 'Not linked')}</dd>
              <dt className="col-5 text-muted">Department</dt><dd className="col-7">{emp?.departmentName || 'Unassigned'}</dd>
              <dt className="col-5 text-muted">Assigned Manager</dt><dd className="col-7 fw-semibold">{emp?.managerName || 'Manager not assigned'}</dd>
              <dt className="col-5 text-muted">Designation</dt><dd className="col-7">{emp?.designation || '-'}</dd>
              <dt className="col-5 text-muted">Last Login</dt><dd className="col-7">{formatDateTime(user?.lastLoginAt)}</dd>
            </dl>
          </div>
        </div>

        <div className="col-lg-7">
          <div className="ems-card p-4 mb-4">
            <h5 className="ems-card-title mb-3 d-flex align-items-center gap-2"><UserCircle size={18} /> Contact Information</h5>
            <form onSubmit={handleSaveContact}>
              <div className="row g-3">
                <div className="col-md-6">
                  <label className="form-label">Phone Number</label>
                  <input className="form-control" value={contact.phone} onChange={(e) => setContact({ ...contact, phone: e.target.value })} />
                </div>
                <div className="col-md-6">
                  <label className="form-label">Emergency Contact</label>
                  <input className="form-control" value={contact.emergencyContact} onChange={(e) => setContact({ ...contact, emergencyContact: e.target.value })} />
                </div>
                <div className="col-12">
                  <label className="form-label">Residential Address</label>
                  <input className="form-control" value={contact.address} onChange={(e) => setContact({ ...contact, address: e.target.value })} />
                </div>
              </div>
              <div className="text-end mt-3">
                <button type="submit" className="btn btn-navy" disabled={savingContact || !emp}>
                  <Save size={15} /> {savingContact ? 'Saving...' : 'Save Contact Info'}
                </button>
              </div>
            </form>
          </div>

          <div className="ems-card p-4">
            <h5 className="ems-card-title mb-3 d-flex align-items-center gap-2"><Lock size={18} /> Change Password</h5>
            <form onSubmit={handleChangePassword}>
              <div className="mb-3">
                <label className="form-label">Current Password</label>
                <input type="password" className="form-control" value={pwForm.currentPassword} onChange={(e) => setPwForm({ ...pwForm, currentPassword: e.target.value })} required />
              </div>
              <div className="row g-3">
                <div className="col-md-6">
                  <label className="form-label">New Password</label>
                  <input type="password" minLength={6} className="form-control" value={pwForm.newPassword} onChange={(e) => setPwForm({ ...pwForm, newPassword: e.target.value })} required />
                </div>
                <div className="col-md-6">
                  <label className="form-label">Confirm New Password</label>
                  <input type="password" minLength={6} className="form-control" value={pwForm.confirmPassword} onChange={(e) => setPwForm({ ...pwForm, confirmPassword: e.target.value })} required />
                </div>
              </div>
              <div className="text-end mt-3">
                <button type="submit" className="btn btn-navy" disabled={savingPw}>
                  <Lock size={15} /> {savingPw ? 'Updating...' : 'Update Password'}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
