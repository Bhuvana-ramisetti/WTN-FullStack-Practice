import { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { Search, UserPlus, Eye, Power, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { EmptyState, LoadingSpinner } from '../components/Common';
import { formatDate, initials, statusBadgeClass } from '../utils/format';

export default function EmployeeListPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const isAdmin = user?.role === 'ADMIN';

  const [employees, setEmployees] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [deptFilter, setDeptFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const fetchEmployees = useCallback(async () => {
    setLoading(true);
    try {
      const params = {};
      if (search.trim()) params.q = search.trim();
      if (deptFilter) params.departmentId = deptFilter;
      if (statusFilter) params.status = statusFilter;
      const { data } = await api.get('/employees', { params });
      setEmployees(data || []);
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setLoading(false);
    }
  }, [search, deptFilter, statusFilter, showToast]);

  useEffect(() => {
    api.get('/departments').then((r) => setDepartments(r.data || [])).catch(() => {});
  }, []);

  useEffect(() => {
    const t = setTimeout(fetchEmployees, 250);
    return () => clearTimeout(t);
  }, [fetchEmployees]);

  const toggleStatus = async (emp) => {
    const next = emp.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await api.patch(`/employees/${emp.id}/status`, null, { params: { status: next } });
      showToast(`${emp.fullName} marked as ${next}`, 'success');
      fetchEmployees();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Employee Directory</h1>
          <p className="page-subtitle">Search, filter, and manage organization employee profiles.</p>
        </div>
        {isAdmin && (
          <Link to="/employees/add" className="btn btn-navy"><UserPlus size={16} /> Add Employee</Link>
        )}
      </div>

      <div className="ems-card">
        <div className="ems-card-header">
          <div className="row g-2 w-100 align-items-center">
            <div className="col-md-5">
              <div className="input-group">
                <span className="input-group-text bg-light border-end-0"><Search size={16} color="#64748b" /></span>
                <input
                  className="form-control border-start-0"
                  placeholder="Search by name, code, email, or designation..."
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                />
              </div>
            </div>
            <div className="col-md-3">
              <select className="form-select" value={deptFilter} onChange={(e) => setDeptFilter(e.target.value)}>
                <option value="">All Departments</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div className="col-md-2">
              <select className="form-select" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                <option value="">All Statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>
            <div className="col-md-2 text-md-end small text-muted fw-semibold">
              {employees.length} result{employees.length === 1 ? '' : 's'}
            </div>
          </div>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : employees.length === 0 ? (
          <EmptyState icon={Users} title="No employees found" description="Try adjusting your search or filter criteria." />
        ) : (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Employee ID</th>
                  <th>Department</th>
                  <th>Designation</th>
                  <th>Joining Date</th>
                  <th>Status</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {employees.map((emp) => (
                  <tr key={emp.id}>
                    <td>
                      <div className="d-flex align-items-center gap-2">
                        <div className="avatar-circle" style={{ background: emp.avatarColor || '#1b3a63' }}>
                          {initials(emp.fullName)}
                        </div>
                        <div>
                          <div className="fw-semibold">{emp.fullName}</div>
                          <div className="text-muted small">{emp.email}</div>
                        </div>
                      </div>
                    </td>
                    <td><span className="font-monospace small fw-semibold">{emp.employeeCode}</span></td>
                    <td>{emp.departmentName || '-'}</td>
                    <td className="small">{emp.designation || '-'}</td>
                    <td className="small text-muted">{formatDate(emp.joiningDate)}</td>
                    <td><span className={`status-badge ${statusBadgeClass(emp.status)}`}>{emp.status}</span></td>
                    <td className="text-end text-nowrap">
                      <Link to={`/employees/${emp.id}`} className="btn btn-sm btn-outline-navy me-1">
                        <Eye size={14} /> View
                      </Link>
                      {isAdmin && (
                        <button
                          className={`btn btn-sm ${emp.status === 'ACTIVE' ? 'btn-outline-danger' : 'btn-outline-success'}`}
                          onClick={() => toggleStatus(emp)}
                          title={emp.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                        >
                          <Power size={14} />
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
