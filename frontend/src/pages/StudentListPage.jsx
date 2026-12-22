import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, UserPlus, Eye, Edit3, Trash2, ChevronLeft, ChevronRight, X } from 'lucide-react';
import { departmentApi, studentApi } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function StudentListPage() {
  const { canWrite, isAdmin } = useAuth();
  const [students, setStudents] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [search, setSearch] = useState('');
  const [departmentFilter, setDepartmentFilter] = useState('');
  const [sortBy, setSortBy] = useState('id');
  const [sortDir, setSortDir] = useState('desc');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [editing, setEditing] = useState(null);
  const [editError, setEditError] = useState('');

  const fetchStudents = () => {
    setLoading(true);
    studentApi
      .getAll({
        search: search || undefined,
        department: departmentFilter || undefined,
        page,
        size: 8,
        sortBy,
        sortDir,
      })
      .then((res) => {
        setStudents(res.data.content || []);
        setTotalPages(res.data.totalPages || 0);
        setTotalElements(res.data.totalElements || 0);
      })
      .catch((err) => setError(err.response?.data?.message || 'Failed to load students.'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    departmentApi.getAll().then((res) => setDepartments(res.data || [])).catch(() => {});
  }, []);

  useEffect(() => {
    fetchStudents();
  }, [page, sortBy, sortDir, departmentFilter]);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    setPage(0);
    fetchStudents();
  };

  const handleDelete = async (id, name) => {
    if (!window.confirm(`Are you sure you want to delete student "${name}"?`)) return;
    try {
      await studentApi.delete(id);
      fetchStudents();
    } catch (err) {
      alert(err.response?.data?.message || 'Delete failed (Admin role required).');
    }
  };

  const handleEditSave = async (e) => {
    e.preventDefault();
    setEditError('');
    try {
      await studentApi.update(editing.id, {
        studentCode: editing.studentCode,
        name: editing.name,
        department: editing.department,
        email: editing.email,
        marks: parseFloat(editing.marks),
        phone: editing.phone,
        status: editing.status,
      });
      setEditing(null);
      fetchStudents();
    } catch (err) {
      setEditError(err.response?.data?.message || 'Failed to update student.');
    }
  };

  return (
    <div>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Registered Students ({totalElements})</h2>
          </div>
          {canWrite && (
            <Link to="/students/register" className="btn btn-primary btn-sm">
              <UserPlus size={16} /> Add Student
            </Link>
          )}
        </div>

        <div className="card-body" style={{ borderBottom: '1px solid var(--border-color)', padding: '16px 22px' }}>
          <form onSubmit={handleSearchSubmit} className="search-toolbar">
            <div className="search-input-wrap">
              <Search size={16} />
              <input
                className="form-control"
                placeholder="Search by name, email, student ID, or department..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>

            <select
              className="form-control"
              style={{ width: 210 }}
              value={departmentFilter}
              onChange={(e) => { setDepartmentFilter(e.target.value); setPage(0); }}
            >
              <option value="">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.name}>{d.name}</option>
              ))}
            </select>

            <select
              className="form-control"
              style={{ width: 165 }}
              value={`${sortBy}:${sortDir}`}
              onChange={(e) => {
                const [sb, sd] = e.target.value.split(':');
                setSortBy(sb);
                setSortDir(sd);
              }}
            >
              <option value="id:desc">Newest First</option>
              <option value="name:asc">Name (A-Z)</option>
              <option value="marks:desc">Highest Marks</option>
              <option value="marks:asc">Lowest Marks</option>
            </select>

            <button type="submit" className="btn btn-primary">Search</button>
          </form>
        </div>

        {error && <div className="alert alert-error" style={{ margin: 16 }}>{error}</div>}

        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Student ID</th>
                <th>Name</th>
                <th>Department</th>
                <th>Email</th>
                <th>Marks</th>
                <th>Result</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr><td colSpan="7" style={{ textAlign: 'center', padding: 28 }}>Loading students...</td></tr>
              ) : students.length === 0 ? (
                <tr><td colSpan="7" style={{ textAlign: 'center', padding: 28, color: 'var(--text-muted)' }}>No students match your criteria.</td></tr>
              ) : (
                students.map((s) => (
                  <tr key={s.id}>
                    <td><span className="badge badge-indigo">{s.studentCode}</span></td>
                    <td style={{ fontWeight: 600 }}>{s.name}</td>
                    <td>{s.department}</td>
                    <td>{s.email}</td>
                    <td style={{ fontWeight: 700 }}>{s.marks}%</td>
                    <td>
                      <span className={`badge ${s.marks >= 40 ? 'badge-emerald' : 'badge-rose'}`}>
                        {s.marks >= 40 ? 'PASS' : 'FAIL'}
                      </span>
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Link to={`/students/${s.id}`} className="btn btn-secondary btn-sm" title="View Details">
                          <Eye size={14} /> View
                        </Link>
                        {canWrite && (
                          <button className="btn btn-secondary btn-sm" onClick={() => { setEditError(''); setEditing({ ...s }); }} title="Edit">
                            <Edit3 size={14} />
                          </button>
                        )}
                        {isAdmin && (
                          <button className="btn btn-danger btn-sm" onClick={() => handleDelete(s.id, s.name)} title="Delete">
                            <Trash2 size={14} />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div className="pagination-bar">
          <span>Page {totalPages === 0 ? 0 : page + 1} of {totalPages}</span>
          <div style={{ display: 'flex', gap: 8 }}>
            <button className="btn btn-secondary btn-sm" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>
              <ChevronLeft size={15} /> Prev
            </button>
            <button className="btn btn-secondary btn-sm" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>
              Next <ChevronRight size={15} />
            </button>
          </div>
        </div>
      </div>

      {editing && (
        <div className="modal-backdrop">
          <div className="modal-box">
            <div className="card-header">
              <h3 className="card-title">Edit Student: {editing.studentCode}</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setEditing(null)}><X size={16} /></button>
            </div>
            <form onSubmit={handleEditSave} className="card-body">
              {editError && <div className="alert alert-error">{editError}</div>}
              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label">Name</label>
                  <input className="form-control" value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Department</label>
                  <input className="form-control" value={editing.department} onChange={(e) => setEditing({ ...editing, department: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Email</label>
                  <input type="email" className="form-control" value={editing.email} onChange={(e) => setEditing({ ...editing, email: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Marks</label>
                  <input type="number" step="0.1" min="0" max="100" className="form-control" value={editing.marks} onChange={(e) => setEditing({ ...editing, marks: e.target.value })} required />
                </div>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 20 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setEditing(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Save Changes</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
