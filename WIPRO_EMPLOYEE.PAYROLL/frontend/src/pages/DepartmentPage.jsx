import { useState, useEffect } from 'react';
import { Plus, Building2, Users, Edit3, Trash2, MapPin, UserCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { LoadingSpinner, Modal } from '../components/Common';
import { formatCurrency, initials, statusBadgeClass } from '../utils/format';

export default function DepartmentPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const isAdmin = user?.role === 'ADMIN';

  const [departments, setDepartments] = useState([]);
  const [managers, setManagers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ code: '', name: '', description: '', location: '', budget: '', managerId: '' });

  const [viewDept, setViewDept] = useState(null);
  const [deptMembers, setDeptMembers] = useState([]);

  const load = async () => {
    setLoading(true);
    const [dR, mR] = await Promise.allSettled([api.get('/departments'), api.get('/employees/managers')]);
    if (dR.status === 'fulfilled') setDepartments(dR.value.data || []);
    if (mR.status === 'fulfilled') setManagers(mR.value.data || []);
    setLoading(false);
  };

  useEffect(() => { load(); }, []);

  const openCreate = () => {
    setEditing(null);
    setForm({ code: '', name: '', description: '', location: '', budget: '', managerId: '' });
    setShowModal(true);
  };

  const openEdit = (d) => {
    setEditing(d);
    setForm({
      code: d.code,
      name: d.name,
      description: d.description || '',
      location: d.location || '',
      budget: d.budget || '',
      managerId: d.managerId || '',
    });
    setShowModal(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      const mgr = managers.find((x) => String(x.id) === String(form.managerId));
      const payload = {
        ...form,
        budget: form.budget ? Number(form.budget) : 0,
        managerId: form.managerId ? Number(form.managerId) : null,
        managerName: mgr?.fullName || null,
      };
      if (editing) {
        await api.put(`/departments/${editing.id}`, payload);
        showToast('Department updated!', 'success');
      } else {
        await api.post('/departments', payload);
        showToast('Department created!', 'success');
      }
      setShowModal(false);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const handleDelete = async (d) => {
    if (!window.confirm(`Delete department "${d.name}"?`)) return;
    try {
      await api.delete(`/departments/${d.id}`);
      showToast('Department deleted.', 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const openMembers = async (d) => {
    try {
      const { data } = await api.get(`/departments/${d.id}/employees`);
      setDeptMembers(data || []);
      setViewDept(d);
    } catch (err) {
      setDeptMembers([]);
      setViewDept(null);
      showToast(extractError(err, 'You are not authorized to view this department.'), 'error');
    }
  };

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Department Management</h1>
          <p className="page-subtitle">Organize company departments, budgets, managers, and team assignments.</p>
        </div>
        {isAdmin && (
          <button className="btn btn-navy" onClick={openCreate}><Plus size={16} /> Add Department</button>
        )}
      </div>

      <div className="row g-4">
        {departments.length === 0 && (
          <div className="col-12">
            <div className="ems-card p-5 text-center text-muted small">No departments found. Click &ldquo;Add Department&rdquo; to create your first department.</div>
          </div>
        )}
        {departments.map((d) => (
          <div className="col-md-6 col-xl-4" key={d.id}>
            <div className="ems-card p-4 h-100 d-flex flex-column">
              <div className="d-flex justify-content-between align-items-start mb-3">
                <div className="d-flex align-items-center gap-3">
                  <div className="kpi-icon" style={{ background: 'var(--navy-100)', color: 'var(--navy-900)' }}>
                    <Building2 size={21} />
                  </div>
                  <div>
                    <h5 className="mb-0 fw-bold" style={{ color: 'var(--navy-900)', fontSize: 16 }}>{d.name}</h5>
                    <span className="font-monospace small text-muted">{d.code}</span>
                  </div>
                </div>
                <span className={`status-badge ${statusBadgeClass(d.active ? 'ACTIVE' : 'INACTIVE')}`}>
                  {d.active ? 'Active' : 'Inactive'}
                </span>
              </div>

              <p className="small text-muted flex-grow-1 mb-3">{d.description || 'No description provided.'}</p>

              <div className="small mb-3 pb-3 border-bottom d-flex flex-column gap-1">
                <div className="d-flex justify-content-between">
                  <span className="text-muted"><UserCheck size={14} className="me-1" /> Manager</span>
                  <span className="fw-semibold">{d.managerName || 'Manager not assigned'}</span>
                </div>
                <div className="d-flex justify-content-between">
                  <span className="text-muted"><MapPin size={14} className="me-1" /> Location</span>
                  <span>{d.location || '-'}</span>
                </div>
                <div className="d-flex justify-content-between">
                  <span className="text-muted">Annual Budget</span>
                  <span className="fw-semibold">{formatCurrency(d.budget || 0)}</span>
                </div>
              </div>

              <div className="d-flex align-items-center justify-content-between">
                <button className="btn btn-sm btn-outline-navy" onClick={() => openMembers(d)}>
                  <Users size={14} /> {d.employeeCount || 0} Employees
                </button>
                {isAdmin && (
                  <div className="d-flex gap-1">
                    <button className="btn btn-sm btn-light border" onClick={() => openEdit(d)} title="Edit"><Edit3 size={14} /></button>
                    <button className="btn btn-sm btn-light border text-danger" onClick={() => handleDelete(d)} title="Delete"><Trash2 size={14} /></button>
                  </div>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>

      <Modal
        show={showModal}
        title={editing ? 'Edit Department' : 'Add New Department'}
        onClose={() => setShowModal(false)}
      >
        <form onSubmit={handleSave}>
          <div className="row g-3">
            <div className="col-md-4">
              <label className="form-label">Code *</label>
              <input className="form-control" placeholder="SE" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required />
            </div>
            <div className="col-md-8">
              <label className="form-label">Department Name *</label>
              <input className="form-control" placeholder="Software Engineering" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
            </div>
            <div className="col-12">
              <label className="form-label">Description</label>
              <textarea className="form-control" rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label">Location</label>
              <input className="form-control" placeholder="Bengaluru - Electronic City T4" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label">Annual Budget (₹)</label>
              <input type="number" className="form-control" value={form.budget} onChange={(e) => setForm({ ...form, budget: e.target.value })} />
            </div>
            <div className="col-12">
              <label className="form-label">Assign Department Manager (Active Managers Only)</label>
              <select className="form-select" value={form.managerId} onChange={(e) => setForm({ ...form, managerId: e.target.value })}>
                <option value="">Unassigned</option>
                {managers.map((m) => <option key={m.id} value={m.id}>{m.fullName} ({m.employeeCode} · {m.designation})</option>)}
              </select>
              {managers.length === 0 && <div className="form-text text-muted">No active managers available. Create a MANAGER account first.</div>}
            </div>
          </div>
          <div className="d-flex justify-content-end gap-2 mt-4">
            <button type="button" className="btn btn-outline-navy" onClick={() => setShowModal(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy">{editing ? 'Update Department' : 'Create Department'}</button>
          </div>
        </form>
      </Modal>

      <Modal show={Boolean(viewDept)} title={`${viewDept?.name} — Assigned Employees`} onClose={() => setViewDept(null)}>
        {deptMembers.length === 0 ? (
          <div className="text-center text-muted py-4 small">No employees assigned to this department yet.</div>
        ) : (
          <div className="list-group list-group-flush">
            {deptMembers.map((m) => (
              <div key={m.id} className="list-group-item d-flex align-items-center justify-content-between px-0">
                <div className="d-flex align-items-center gap-2">
                  <div className="avatar-circle" style={{ background: m.avatarColor || '#1b3a63', width: 34, height: 34, fontSize: 12 }}>
                    {initials(m.fullName)}
                  </div>
                  <div>
                    <div className="fw-semibold small">{m.fullName}</div>
                    <div className="text-muted" style={{ fontSize: 11.5 }}>{m.employeeCode} · {m.designation}</div>
                  </div>
                </div>
                <span className={`status-badge ${statusBadgeClass(m.status)}`}>{m.status}</span>
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}
