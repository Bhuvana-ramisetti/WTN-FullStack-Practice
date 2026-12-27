import { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, Mail, Phone, MapPin, Building2, Calendar, Edit3, Save, Star } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { LoadingSpinner } from '../components/Common';
import { formatCurrency, formatDate, initials, statusBadgeClass } from '../utils/format';

export default function EmployeeProfilePage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();
  const isAdmin = user?.role === 'ADMIN';

  const [emp, setEmp] = useState(null);
  const [departments, setDepartments] = useState([]);
  const [salary, setSalary] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [attSummary, setAttSummary] = useState(null);
  const [tab, setTab] = useState('overview');
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({});
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    const now = new Date();
    const [eR, dR, sR, rR, aR] = await Promise.allSettled([
      api.get(`/employees/${id}`),
      api.get('/departments'),
      api.get(`/salaries/employee/${id}`),
      api.get(`/performance/employee/${id}`),
      api.get(`/attendance/employee/${id}/summary`, { params: { month: now.getMonth() + 1, year: now.getFullYear() } }),
    ]);
    if (eR.status === 'fulfilled') {
      setEmp(eR.value.data);
      setForm(eR.value.data);
    } else {
      showToast(extractError(eR.reason), 'error');
    }
    if (dR.status === 'fulfilled') setDepartments(dR.value.data || []);
    if (sR.status === 'fulfilled') setSalary(sR.value.data);
    if (rR.status === 'fulfilled') setReviews(rR.value.data || []);
    if (aR.status === 'fulfilled') setAttSummary(aR.value.data);
    setLoading(false);
  };

  useEffect(() => { load(); }, [id]);

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      const selectedDept = departments.find((d) => String(d.id) === String(form.departmentId));
      await api.put(`/employees/${id}`, {
        ...form,
        departmentId: form.departmentId ? Number(form.departmentId) : null,
        departmentName: selectedDept?.name || form.departmentName,
      });
      showToast('Profile updated successfully!', 'success');
      setEditing(false);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  if (loading) return <LoadingSpinner />;
  if (!emp) return <div className="alert alert-warning">Employee not found.</div>;

  return (
    <div>
      <div className="page-header">
        <div className="d-flex align-items-center gap-3">
          <Link to={isAdmin || user?.role === 'MANAGER' ? '/employees' : '/employee/dashboard'} className="btn btn-outline-navy btn-sm">
            <ArrowLeft size={16} />
          </Link>
          <div>
            <h1 className="page-title">{emp.fullName}</h1>
            <p className="page-subtitle">{emp.employeeCode} · {emp.designation} · {emp.departmentName || 'Unassigned'}</p>
          </div>
        </div>
        {(isAdmin || String(user?.employeeId) === String(emp.id)) && (
          <button className="btn btn-navy" onClick={() => setEditing(!editing)}>
            <Edit3 size={15} /> {editing ? 'Cancel Edit' : 'Edit Profile'}
          </button>
        )}
      </div>

      {/* Header Card */}
      <div className="ems-card p-4 mb-4">
        <div className="d-flex align-items-center flex-wrap gap-4">
          <div className="avatar-circle" style={{ width: 76, height: 76, fontSize: 26, background: emp.avatarColor || '#0f2544' }}>
            {initials(emp.fullName)}
          </div>
          <div className="flex-grow-1">
            <div className="d-flex align-items-center gap-2 mb-2 flex-wrap">
              <h4 className="mb-0 fw-bold" style={{ color: 'var(--navy-900)' }}>{emp.fullName}</h4>
              <span className={`status-badge ${statusBadgeClass(emp.status)}`}>{emp.status}</span>
              <span className="status-badge status-info">{emp.role || 'EMPLOYEE'}</span>
              <span className="status-badge status-navy">{emp.employmentType}</span>
            </div>
            <div className="d-flex flex-wrap gap-4 small text-muted">
              <span className="d-flex align-items-center gap-1"><Mail size={14} /> {emp.email}</span>
              <span className="d-flex align-items-center gap-1"><Phone size={14} /> {emp.phone || '-'}</span>
              <span className="d-flex align-items-center gap-1"><Building2 size={14} /> {emp.departmentName || '-'}</span>
              <span><strong>Manager:</strong> {emp.managerName || 'Manager not assigned'}</span>
              <span className="d-flex align-items-center gap-1"><Calendar size={14} /> Joined {formatDate(emp.joiningDate)}</span>
              <span className="d-flex align-items-center gap-1"><MapPin size={14} /> {emp.address || '-'}</span>
            </div>
          </div>
        </div>
      </div>

      {editing ? (
        <form onSubmit={handleSave} className="ems-card p-4">
          <h6 className="fw-bold mb-3" style={{ color: 'var(--navy-900)' }}>Update Profile Details</h6>
          <div className="row g-3">
            {isAdmin && (
              <>
                <div className="col-md-4"><label className="form-label">First Name</label><input className="form-control" value={form.firstName || ''} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">Last Name</label><input className="form-control" value={form.lastName || ''} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">Department</label>
                  <select className="form-select" value={form.departmentId || ''} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
                    <option value="">Unassigned</option>
                    {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
                  </select>
                </div>
                <div className="col-md-4"><label className="form-label">Designation</label><input className="form-control" value={form.designation || ''} onChange={(e) => setForm({ ...form, designation: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">Bank Name</label><input className="form-control" value={form.bankName || ''} onChange={(e) => setForm({ ...form, bankName: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">Bank Account #</label><input className="form-control" value={form.bankAccountNumber || ''} onChange={(e) => setForm({ ...form, bankAccountNumber: e.target.value })} /></div>
              </>
            )}
            <div className="col-md-4"><label className="form-label">Phone</label><input className="form-control" value={form.phone || ''} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
            <div className="col-md-4"><label className="form-label">Emergency Contact</label><input className="form-control" value={form.emergencyContact || ''} onChange={(e) => setForm({ ...form, emergencyContact: e.target.value })} /></div>
            <div className="col-md-4"><label className="form-label">Address</label><input className="form-control" value={form.address || ''} onChange={(e) => setForm({ ...form, address: e.target.value })} /></div>
          </div>
          <div className="mt-4 d-flex justify-content-end gap-2">
            <button type="button" className="btn btn-outline-navy" onClick={() => setEditing(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy"><Save size={15} /> Save Changes</button>
          </div>
        </form>
      ) : (
        <div className="ems-card">
          <div className="ems-card-header border-bottom">
            <div className="d-flex gap-2 flex-wrap">
              {[
                { key: 'overview', label: 'Overview & Attendance' },
                { key: 'salary', label: 'Salary Structure' },
                { key: 'performance', label: `Performance (${reviews.length})` },
              ].map((t) => (
                <button
                  key={t.key}
                  className={`btn btn-sm ${tab === t.key ? 'btn-navy' : 'btn-outline-navy'}`}
                  onClick={() => setTab(t.key)}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </div>

          <div className="p-4">
            {tab === 'overview' && (
              <div className="row g-4">
                <div className="col-md-6">
                  <h6 className="fw-bold mb-3" style={{ color: 'var(--navy-900)' }}>Personal &amp; Banking Information</h6>
                  <dl className="row small mb-0">
                    <dt className="col-5 text-muted">Employee Code</dt><dd className="col-7 fw-semibold">{emp.employeeCode}</dd>
                    <dt className="col-5 text-muted">Gender</dt><dd className="col-7">{emp.gender || '-'}</dd>
                    <dt className="col-5 text-muted">Emergency Contact</dt><dd className="col-7">{emp.emergencyContact || '-'}</dd>
                    <dt className="col-5 text-muted">Bank Name</dt><dd className="col-7">{emp.bankName || '-'}</dd>
                    <dt className="col-5 text-muted">Account Number</dt><dd className="col-7 font-monospace">{emp.bankAccountNumber || '-'}</dd>
                  </dl>
                </div>
                <div className="col-md-6">
                  <h6 className="fw-bold mb-3" style={{ color: 'var(--navy-900)' }}>Current Month Attendance</h6>
                  {attSummary ? (
                    <div className="row g-2">
                      {[
                        ['Present Days', attSummary.presentDays],
                        ['Half Days', attSummary.halfDays],
                        ['On Leave', attSummary.onLeaveDays],
                        ['Absent', attSummary.absentDays],
                        ['Total Hours', `${attSummary.totalHours}h`],
                        ['Attendance Rate', `${attSummary.attendanceRate}%`],
                      ].map(([k, v]) => (
                        <div className="col-4" key={k}>
                          <div className="p-3 rounded-3 bg-light border text-center">
                            <div className="text-muted" style={{ fontSize: 11 }}>{k}</div>
                            <div className="fw-bold fs-5" style={{ color: 'var(--navy-900)' }}>{v}</div>
                          </div>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <div className="text-muted small">Attendance summary unavailable.</div>
                  )}
                </div>
              </div>
            )}

            {tab === 'salary' && (
              salary ? (
                <div className="row g-4">
                  <div className="col-md-6">
                    <h6 className="fw-bold text-success mb-2">Earnings Breakdown</h6>
                    <table className="table table-sm small">
                      <tbody>
                        <tr><td>Basic Salary</td><td className="text-end fw-semibold">{formatCurrency(salary.basicSalary)}</td></tr>
                        <tr><td>HRA</td><td className="text-end">{formatCurrency(salary.hra)}</td></tr>
                        <tr><td>Allowances (Transport + Medical + Special)</td><td className="text-end">{formatCurrency(salary.totalAllowances)}</td></tr>
                        <tr><td>Bonuses &amp; Incentives</td><td className="text-end">{formatCurrency(salary.totalBonuses)}</td></tr>
                        <tr className="table-light fw-bold"><td>Estimated Gross</td><td className="text-end">{formatCurrency(salary.estimatedGross)}</td></tr>
                      </tbody>
                    </table>
                  </div>
                  <div className="col-md-6">
                    <h6 className="fw-bold text-danger mb-2">Fixed Deductions</h6>
                    <table className="table table-sm small">
                      <tbody>
                        <tr><td>Provident Fund (PF)</td><td className="text-end">{formatCurrency(salary.providentFund)}</td></tr>
                        <tr><td>Professional Tax</td><td className="text-end">{formatCurrency(salary.professionalTax)}</td></tr>
                        <tr><td>Income Tax (TDS)</td><td className="text-end">{formatCurrency(salary.incomeTax)}</td></tr>
                        <tr><td>Other Deductions</td><td className="text-end">{formatCurrency(salary.otherDeduction)}</td></tr>
                        <tr className="table-light fw-bold"><td>Estimated Net Salary</td><td className="text-end text-success">{formatCurrency(salary.estimatedNet)}</td></tr>
                      </tbody>
                    </table>
                  </div>
                </div>
              ) : (
                <div className="text-muted small">No salary structure configured yet.</div>
              )
            )}

            {tab === 'performance' && (
              reviews.length === 0 ? (
                <div className="text-muted small">No performance reviews recorded yet.</div>
              ) : (
                <div className="row g-3">
                  {reviews.map((r) => (
                    <div className="col-md-6" key={r.id}>
                      <div className="p-3 rounded-3 border bg-light h-100">
                        <div className="d-flex justify-content-between align-items-center mb-2">
                          <span className="status-badge status-navy">{r.periodType} · {r.reviewMonth}/{r.reviewYear}</span>
                          <span className="fw-bold d-flex align-items-center gap-1" style={{ color: '#d97706' }}>
                            <Star size={14} fill="#f59e0b" color="#f59e0b" /> {r.rating} / 5
                          </span>
                        </div>
                        <p className="small mb-2">{r.feedback}</p>
                        <div className="small text-muted">Reviewer: <strong>{r.reviewerName}</strong></div>
                      </div>
                    </div>
                  ))}
                </div>
              )
            )}
          </div>
        </div>
      )}
    </div>
  );
}
