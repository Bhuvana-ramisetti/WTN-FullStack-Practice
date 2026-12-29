import { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { UserPlus, ArrowLeft } from 'lucide-react';
import api, { extractError } from '../api/client';
import { useToast } from '../context/ToastContext';

export default function AddEmployeePage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [departments, setDepartments] = useState([]);
  const [managers, setManagers] = useState([]);
  const [saving, setSaving] = useState(false);

  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    address: '',
    dateOfBirth: '',
    gender: 'Male',
    designation: '',
    joiningDate: new Date().toISOString().split('T')[0],
    employmentType: 'FULL_TIME',
    departmentId: '',
    managerId: '',
    emergencyContact: '',
    bankName: '',
    bankAccountNumber: '',
    createLoginAccount: true,
    password: '',
    role: 'EMPLOYEE',
  });

  useEffect(() => {
    api.get('/departments').then((r) => setDepartments(r.data || [])).catch(() => {});
    api.get('/employees/managers').then((r) => setManagers(r.data || [])).catch(() => {});
  }, []);

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target;
    setForm((prev) => ({ ...prev, [name]: type === 'checkbox' ? checked : value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const selectedDept = departments.find((d) => String(d.id) === String(form.departmentId));
      const payload = {
        ...form,
        departmentId: form.departmentId ? Number(form.departmentId) : null,
        departmentName: selectedDept?.name || null,
        managerId: form.managerId ? Number(form.managerId) : null,
        dateOfBirth: form.dateOfBirth || null,
      };
      const { data } = await api.post('/employees', payload);
      showToast(`Employee ${data.employeeCode} (${data.fullName}) created!`, 'success');
      navigate(`/employees/${data.id}`);
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Add New Employee</h1>
          <p className="page-subtitle">Create an employee record with an auto-generated Employee ID and optional portal login.</p>
        </div>
        <Link to="/employees" className="btn btn-outline-navy"><ArrowLeft size={16} /> Back to List</Link>
      </div>

      <form onSubmit={handleSubmit} className="ems-card p-4">
        <h6 className="fw-bold mb-3 pb-2 border-bottom" style={{ color: 'var(--navy-900)' }}>Personal Information</h6>
        <div className="row g-3 mb-4">
          <div className="col-md-4">
            <label className="form-label">First Name *</label>
            <input name="firstName" className="form-control" value={form.firstName} onChange={handleChange} required />
          </div>
          <div className="col-md-4">
            <label className="form-label">Last Name *</label>
            <input name="lastName" className="form-control" value={form.lastName} onChange={handleChange} required />
          </div>
          <div className="col-md-4">
            <label className="form-label">Email Address *</label>
            <input name="email" type="email" className="form-control" placeholder="name@example.com" value={form.email} onChange={handleChange} required />
          </div>
          <div className="col-md-4">
            <label className="form-label">Phone</label>
            <input name="phone" className="form-control" placeholder="+91-80-4001-0190" value={form.phone} onChange={handleChange} />
          </div>
          <div className="col-md-4">
            <label className="form-label">Date of Birth</label>
            <input name="dateOfBirth" type="date" className="form-control" value={form.dateOfBirth} onChange={handleChange} />
          </div>
          <div className="col-md-4">
            <label className="form-label">Gender</label>
            <select name="gender" className="form-select" value={form.gender} onChange={handleChange}>
              <option>Male</option><option>Female</option><option>Other</option>
            </select>
          </div>
          <div className="col-md-8">
            <label className="form-label">Residential Address</label>
            <input name="address" className="form-control" value={form.address} onChange={handleChange} />
          </div>
          <div className="col-md-4">
            <label className="form-label">Emergency Contact</label>
            <input name="emergencyContact" className="form-control" value={form.emergencyContact} onChange={handleChange} />
          </div>
        </div>

        <h6 className="fw-bold mb-3 pb-2 border-bottom" style={{ color: 'var(--navy-900)' }}>Employment &amp; Bank Details</h6>
        <div className="row g-3 mb-4">
          <div className="col-md-4">
            <label className="form-label">Department *</label>
            <select name="departmentId" className="form-select" value={form.departmentId} onChange={handleChange} required>
              <option value="">Select department...</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
            </select>
          </div>
          <div className="col-md-4">
            <label className="form-label">Assign Manager</label>
            <select name="managerId" className="form-select" value={form.managerId} onChange={handleChange}>
              <option value="">None / Unassigned</option>
              {managers.map((m) => <option key={m.id} value={m.id}>{m.fullName} ({m.employeeCode}{m.departmentName ? ` · ${m.departmentName}` : ''})</option>)}
            </select>
            {managers.length === 0 && <div className="form-text text-muted">No active managers available yet.</div>}
          </div>
          <div className="col-md-4">
            <label className="form-label">Designation *</label>
            <input name="designation" className="form-control" placeholder="e.g. Software Engineer" value={form.designation} onChange={handleChange} required />
          </div>
          <div className="col-md-4">
            <label className="form-label">Joining Date *</label>
            <input name="joiningDate" type="date" className="form-control" value={form.joiningDate} onChange={handleChange} required />
          </div>
          <div className="col-md-4">
            <label className="form-label">Employment Type</label>
            <select name="employmentType" className="form-select" value={form.employmentType} onChange={handleChange}>
              <option value="FULL_TIME">Full Time</option>
              <option value="PART_TIME">Part Time</option>
              <option value="CONTRACT">Contract</option>
              <option value="INTERN">Intern</option>
            </select>
          </div>
          <div className="col-md-4">
            <label className="form-label">Bank Name</label>
            <input name="bankName" className="form-control" value={form.bankName} onChange={handleChange} />
          </div>
          <div className="col-md-4">
            <label className="form-label">Bank Account Number</label>
            <input name="bankAccountNumber" className="form-control" value={form.bankAccountNumber} onChange={handleChange} />
          </div>
        </div>

        <h6 className="fw-bold mb-3 pb-2 border-bottom" style={{ color: 'var(--navy-900)' }}>Portal Login Account</h6>
        <div className="form-check mb-3">
          <input id="createLogin" name="createLoginAccount" type="checkbox" className="form-check-input" checked={form.createLoginAccount} onChange={handleChange} />
          <label htmlFor="createLogin" className="form-check-label small fw-semibold">
            Automatically create login credentials in AuthService
          </label>
        </div>
        {form.createLoginAccount && (
          <div className="row g-3 mb-4">
            <div className="col-md-4">
              <label className="form-label">Assigned Role</label>
              <select name="role" className="form-select" value={form.role} onChange={handleChange}>
                <option value="EMPLOYEE">EMPLOYEE</option>
                <option value="MANAGER">MANAGER</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Initial Password</label>
              <input name="password" type="password" className="form-control" minLength={6} placeholder="Min 6 characters" value={form.password} onChange={handleChange} required={form.createLoginAccount} />
            </div>
          </div>
        )}

        <div className="d-flex justify-content-end gap-2 pt-3 border-top">
          <Link to="/employees" className="btn btn-outline-navy">Cancel</Link>
          <button type="submit" className="btn btn-navy" disabled={saving}>
            <UserPlus size={16} /> {saving ? 'Creating...' : 'Create Employee'}
          </button>
        </div>
      </form>
    </div>
  );
}
