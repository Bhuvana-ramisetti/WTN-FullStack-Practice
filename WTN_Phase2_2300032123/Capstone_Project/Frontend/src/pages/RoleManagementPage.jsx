import { useState, useEffect } from 'react';
import { ShieldCheck, UserPlus, Users, Check, RefreshCw, Link2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { LoadingSpinner, Modal } from '../components/Common';
import { statusBadgeClass } from '../utils/format';

export default function RoleManagementPage() {
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();
  const [users, setUsers] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [managers, setManagers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);

  const [newUser, setNewUser] = useState({
    fullName: '',
    email: '',
    password: '',
    role: 'MANAGER',
    departmentId: '',
    designation: 'Department Manager',
    phone: '',
  });

  const [assigning, setAssigning] = useState(null);
  const [assignForm, setAssignForm] = useState({ departmentId: '', managerId: '', role: 'EMPLOYEE' });

  const load = async () => {
    setLoading(true);
    const [uR, eR, dR, mR] = await Promise.allSettled([
      api.get('/auth/users'),
      api.get('/employees'),
      api.get('/departments'),
      api.get('/employees/managers'),
    ]);
    if (uR.status === 'fulfilled') setUsers(uR.value.data || []);
    if (eR.status === 'fulfilled') setEmployees(eR.value.data || []);
    if (dR.status === 'fulfilled') setDepartments(dR.value.data || []);
    if (mR.status === 'fulfilled') setManagers(mR.value.data || []);
    setLoading(false);
  };

  useEffect(() => { load(); }, []);

  const handleCreateUser = async (e) => {
    e.preventDefault();
    try {
      await api.post('/auth/admin/create-user', {
        ...newUser,
        departmentId: newUser.departmentId ? Number(newUser.departmentId) : null,
      });
      showToast(`${newUser.role} account created for ${newUser.fullName}!`, 'success');
      setShowCreate(false);
      setNewUser({ fullName: '', email: '', password: '', role: 'MANAGER', departmentId: '', designation: 'Department Manager', phone: '' });
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const handleRoleChange = async (userId, nextRole) => {
    try {
      await api.put(`/auth/users/${userId}`, { role: nextRole });
      showToast(`Role updated to ${nextRole} and synced to employee profile.`, 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const handleToggleActive = async (u) => {
    try {
      await api.put(`/auth/users/${u.id}`, { active: !u.active });
      showToast(`${u.fullName} account ${!u.active ? 'activated' : 'deactivated'}.`, 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const handleSyncProfile = async (u) => {
    try {
      await api.post(`/auth/users/${u.id}/sync-employee`);
      showToast(`Employee profile synchronized for ${u.fullName}.`, 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const openAssign = (emp) => {
    setAssigning(emp);
    setAssignForm({
      departmentId: emp.departmentId || '',
      managerId: emp.managerId || '',
      role: emp.role || 'EMPLOYEE',
    });
  };

  const handleSaveAssign = async (e) => {
    e.preventDefault();
    try {
      const dept = departments.find((d) => String(d.id) === String(assignForm.departmentId));
      await api.put(`/employees/${assigning.id}`, {
        firstName: assigning.firstName,
        lastName: assigning.lastName,
        email: assigning.email,
        phone: assigning.phone,
        designation: assigning.designation,
        departmentId: assignForm.departmentId ? Number(assignForm.departmentId) : null,
        departmentName: dept?.name || null,
        managerId: assignForm.managerId ? Number(assignForm.managerId) : null,
        role: assignForm.role,
      });
      const linkedUser = users.find((u) => String(u.employeeId) === String(assigning.id));
      if (linkedUser) {
        await api.put(`/auth/users/${linkedUser.id}`, {
          role: assignForm.role,
          departmentId: assignForm.departmentId ? Number(assignForm.departmentId) : null,
        });
      }
      showToast(`Updated manager & department assignment for ${assigning.fullName}!`, 'success');
      setAssigning(null);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  if (loading) return <LoadingSpinner label="Loading roles & assignments..." />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Roles &amp; Manager Assignment</h1>
          <p className="page-subtitle">Secure Admin control to create MANAGER/ADMIN accounts, assign roles, and map employees to managers.</p>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-outline-navy" onClick={load}><RefreshCw size={15} /> Refresh</button>
          <button className="btn btn-navy" onClick={() => setShowCreate(true)}><UserPlus size={16} /> Create User / Manager</button>
        </div>
      </div>

      {/* User Accounts & Role Control */}
      <div className="ems-card mb-4">
        <div className="ems-card-header">
          <h5 className="ems-card-title d-flex align-items-center gap-2"><ShieldCheck size={18} /> User Accounts &amp; Role Management</h5>
          <span className="status-badge status-navy">{users.length} accounts</span>
        </div>
        <div className="table-responsive">
          <table className="ems-table">
            <thead>
              <tr>
                <th>Name / Email</th>
                <th>Employee ID</th>
                <th>Current Role</th>
                <th>Change Role</th>
                <th>Status</th>
                <th className="text-end">Access</th>
              </tr>
            </thead>
            <tbody>
              {users.length === 0 && (
                <tr><td colSpan={6} className="text-center text-muted py-4 small">No user accounts found.</td></tr>
              )}
              {users.map((u) => {
                const linkedEmp = employees.find((e) => (u.employeeId && String(e.id) === String(u.employeeId)) || e.email?.toLowerCase() === u.email?.toLowerCase());
                const isSelf = currentUser?.email && u.email?.toLowerCase() === currentUser.email.toLowerCase();
                return (
                <tr key={u.id}>
                  <td>
                    <div className="fw-semibold">{u.fullName}{isSelf ? <span className="ms-1 badge bg-light text-dark border" style={{ fontSize: 10 }}>You</span> : null}</div>
                    <div className="small text-muted">{u.email}</div>
                  </td>
                  <td className="font-monospace small">
                    {linkedEmp?.employeeCode || (u.employeeId ? `#${u.employeeId}` : (u.role === 'ADMIN' ? 'ADMIN' : <span className="text-warning">Not linked</span>))}
                  </td>
                  <td><span className={`status-badge ${u.role === 'ADMIN' ? 'status-navy' : u.role === 'MANAGER' ? 'status-info' : 'status-muted'}`}>{u.role}</span></td>
                  <td style={{ width: 170 }}>
                    <select className="form-select form-select-sm" value={u.role} disabled={isSelf} onChange={(e) => handleRoleChange(u.id, e.target.value)}>
                      <option value="ADMIN">ADMIN</option>
                      <option value="MANAGER">MANAGER</option>
                      <option value="EMPLOYEE">EMPLOYEE</option>
                    </select>
                  </td>
                  <td><span className={`status-badge ${statusBadgeClass(u.active ? 'ACTIVE' : 'INACTIVE')}`}>{u.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                  <td className="text-end text-nowrap">
                    {!u.employeeId && u.role !== 'ADMIN' && (
                      <button className="btn btn-sm btn-outline-navy me-1" onClick={() => handleSyncProfile(u)} title="Sync Employee Profile">
                        <Link2 size={13} /> Sync Profile
                      </button>
                    )}
                    <button
                      className={`btn btn-sm ${u.active ? 'btn-outline-danger' : 'btn-outline-success'}`}
                      onClick={() => handleToggleActive(u)}
                      disabled={isSelf}
                    >
                      {u.active ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      {/* Employee to Manager & Department Mapping */}
      <div className="ems-card">
        <div className="ems-card-header">
          <h5 className="ems-card-title d-flex align-items-center gap-2"><Users size={18} /> Employee-to-Manager Assignments</h5>
          <span className="small text-muted">{managers.length} active manager(s)</span>
        </div>
        <div className="table-responsive">
          <table className="ems-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Role</th>
                <th>Department</th>
                <th>Assigned Manager</th>
                <th className="text-end">Assign</th>
              </tr>
            </thead>
            <tbody>
              {employees.length === 0 && (
                <tr><td colSpan={5} className="text-center text-muted py-4 small">No employees found. Register an employee or create a manager account to get started.</td></tr>
              )}
              {employees.map((e) => (
                <tr key={e.id}>
                  <td>
                    <div className="fw-semibold">{e.fullName}</div>
                    <div className="small text-muted">{e.employeeCode} · {e.designation} · {e.email}</div>
                  </td>
                  <td><span className="status-badge status-navy">{e.role || 'EMPLOYEE'}</span></td>
                  <td>{e.departmentName || 'Unassigned'}</td>
                  <td className="fw-semibold">{e.managerName || 'Manager not assigned'}</td>
                  <td className="text-end">
                    <button className="btn btn-sm btn-outline-navy" onClick={() => openAssign(e)}>Edit Assignment</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create User Modal */}
      <Modal show={showCreate} title="Create User Account (Admin Only)" onClose={() => setShowCreate(false)}>
        <form onSubmit={handleCreateUser}>
          <div className="row g-3">
            <div className="col-md-6">
              <label className="form-label">Full Name *</label>
              <input className="form-control" value={newUser.fullName} onChange={(e) => setNewUser({ ...newUser, fullName: e.target.value })} required />
            </div>
            <div className="col-md-6">
              <label className="form-label">Email Address *</label>
              <input type="email" className="form-control" placeholder="name@example.com" value={newUser.email} onChange={(e) => setNewUser({ ...newUser, email: e.target.value })} required />
            </div>
            <div className="col-md-4">
              <label className="form-label">Role *</label>
              <select className="form-select" value={newUser.role} onChange={(e) => setNewUser({ ...newUser, role: e.target.value })}>
                <option value="MANAGER">MANAGER</option>
                <option value="EMPLOYEE">EMPLOYEE</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Department</label>
              <select className="form-select" value={newUser.departmentId} onChange={(e) => setNewUser({ ...newUser, departmentId: e.target.value })}>
                <option value="">Select department...</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Initial Password *</label>
              <input type="password" className="form-control" minLength={6} placeholder="Min 6 characters" value={newUser.password} onChange={(e) => setNewUser({ ...newUser, password: e.target.value })} required />
            </div>
            <div className="col-md-6">
              <label className="form-label">Designation</label>
              <input className="form-control" value={newUser.designation} onChange={(e) => setNewUser({ ...newUser, designation: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label">Phone</label>
              <input className="form-control" value={newUser.phone} onChange={(e) => setNewUser({ ...newUser, phone: e.target.value })} />
            </div>
          </div>
          <div className="d-flex justify-content-end gap-2 mt-4">
            <button type="button" className="btn btn-outline-navy" onClick={() => setShowCreate(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy"><Check size={15} /> Create Account</button>
          </div>
        </form>
      </Modal>

      {/* Assign Manager Modal */}
      <Modal show={Boolean(assigning)} title={`Assign Manager — ${assigning?.fullName || ''}`} size="sm" onClose={() => setAssigning(null)}>
        {assigning && (
          <form onSubmit={handleSaveAssign}>
            <div className="mb-3">
              <label className="form-label">Role</label>
              <select className="form-select" value={assignForm.role} onChange={(e) => setAssignForm({ ...assignForm, role: e.target.value })}>
                <option value="EMPLOYEE">EMPLOYEE</option>
                <option value="MANAGER">MANAGER</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
            <div className="mb-3">
              <label className="form-label">Department</label>
              <select className="form-select" value={assignForm.departmentId} onChange={(e) => setAssignForm({ ...assignForm, departmentId: e.target.value })}>
                <option value="">Unassigned</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div className="mb-3">
              <label className="form-label">Assigned Manager</label>
              <select className="form-select" value={assignForm.managerId} onChange={(e) => setAssignForm({ ...assignForm, managerId: e.target.value })}>
                <option value="">None</option>
                {managers.filter((m) => m.id !== assigning.id).map((m) => (
                  <option key={m.id} value={m.id}>{m.fullName} ({m.employeeCode}{m.departmentName ? ` · ${m.departmentName}` : ''})</option>
                ))}
              </select>
              {managers.filter((m) => m.id !== assigning.id).length === 0 && (
                <div className="form-text text-muted">No active managers available. Create a MANAGER account first.</div>
              )}
            </div>
            <div className="d-flex justify-content-end gap-2">
              <button type="button" className="btn btn-outline-navy" onClick={() => setAssigning(null)}>Cancel</button>
              <button type="submit" className="btn btn-navy">Save Assignment</button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
}
