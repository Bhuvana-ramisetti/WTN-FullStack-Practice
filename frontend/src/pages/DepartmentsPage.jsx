import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Building2, Plus, Users, Trash2, X } from 'lucide-react';
import { departmentApi } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function DepartmentsPage() {
  const { canWrite, isAdmin } = useAuth();
  const [departments, setDepartments] = useState([]);
  const [selectedDept, setSelectedDept] = useState(null);
  const [deptStudents, setDeptStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ code: '', name: '', headOfDepartment: '', description: '' });

  const loadDepartments = () => {
    setLoading(true);
    departmentApi.getAll()
      .then((res) => {
        const list = res.data || [];
        setDepartments(list);
        if (list.length > 0 && !selectedDept) {
          selectDepartment(list[0]);
        }
      })
      .catch(() => setError('Failed to load departments.'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadDepartments();
  }, []);

  const selectDepartment = (dept) => {
    setSelectedDept(dept);
    departmentApi.getStudents(dept.id)
      .then((res) => setDeptStudents(res.data || []))
      .catch(() => setDeptStudents([]));
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await departmentApi.create(form);
      setShowModal(false);
      setForm({ code: '', name: '', headOfDepartment: '', description: '' });
      loadDepartments();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to add department.');
    }
  };

  const handleDelete = async (id, name) => {
    if (!window.confirm(`Delete department "${name}"?`)) return;
    try {
      await departmentApi.delete(id);
      if (selectedDept?.id === id) {
        setSelectedDept(null);
        setDeptStudents([]);
      }
      loadDepartments();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to delete department.');
    }
  };

  return (
    <div>
      {error && <div className="alert alert-error">{error}</div>}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <div>
          <h2 style={{ fontSize: '1.35rem', fontWeight: 800 }}>Academic Departments</h2>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.88rem' }}>Click any department card to inspect enrolled students department-wise.</p>
        </div>
        {canWrite && (
          <button className="btn btn-primary" onClick={() => setShowModal(true)}>
            <Plus size={16} /> Add Department
          </button>
        )}
      </div>

      {loading ? (
        <div className="card"><div className="card-body">Loading departments...</div></div>
      ) : (
        <div className="grid-3" style={{ marginBottom: 24 }}>
          {departments.map((d) => {
            const isSelected = selectedDept?.id === d.id;
            return (
              <div
                key={d.id}
                className="card"
                onClick={() => selectDepartment(d)}
                style={{
                  marginBottom: 0,
                  cursor: 'pointer',
                  borderColor: isSelected ? 'var(--primary)' : 'var(--border-color)',
                  boxShadow: isSelected ? '0 0 0 2px rgba(79, 70, 229, 0.2)' : 'var(--shadow-sm)',
                }}
              >
                <div className="card-body">
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 10 }}>
                    <span className="badge badge-indigo">{d.code}</span>
                    {isAdmin && (
                      <button
                        className="btn btn-secondary btn-sm"
                        onClick={(e) => { e.stopPropagation(); handleDelete(d.id, d.name); }}
                        title="Delete Department"
                      >
                        <Trash2 size={13} />
                      </button>
                    )}
                  </div>
                  <h3 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: 4 }}>{d.name}</h3>
                  <div style={{ fontSize: '0.83rem', color: 'var(--text-muted)', marginBottom: 10 }}>
                    HOD: <strong>{d.headOfDepartment}</strong>
                  </div>
                  <p style={{ fontSize: '0.82rem', color: 'var(--text-secondary)', marginBottom: 14 }}>
                    {d.description || 'Academic engineering department.'}
                  </p>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.84rem', fontWeight: 700, color: 'var(--primary)' }}>
                    <Users size={16} /> {d.studentCount} Students
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {selectedDept && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Building2 size={18} color="var(--primary)" /> Students in {selectedDept.name} ({deptStudents.length})
            </h3>
            <span className="badge badge-sky">HOD: {selectedDept.headOfDepartment}</span>
          </div>
          <div className="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Student ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Marks</th>
                  <th>Result</th>
                </tr>
              </thead>
              <tbody>
                {deptStudents.length === 0 ? (
                  <tr><td colSpan="5" style={{ textAlign: 'center', padding: 24, color: 'var(--text-muted)' }}>No students enrolled in this department yet.</td></tr>
                ) : (
                  deptStudents.map((st) => (
                    <tr key={st.id}>
                      <td><span className="badge badge-indigo">{st.studentCode}</span></td>
                      <td style={{ fontWeight: 600 }}>
                        <Link to={`/students/${st.id}`} style={{ color: 'var(--primary)' }}>{st.name}</Link>
                      </td>
                      <td>{st.email}</td>
                      <td style={{ fontWeight: 700 }}>{st.marks}%</td>
                      <td>
                        <span className={`badge ${st.marks >= 40 ? 'badge-emerald' : 'badge-rose'}`}>
                          {st.marks >= 40 ? 'PASS' : 'FAIL'}
                        </span>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {showModal && (
        <div className="modal-backdrop">
          <div className="modal-box">
            <div className="card-header">
              <h3 className="card-title">Add New Department</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setShowModal(false)}><X size={16} /></button>
            </div>
            <form onSubmit={handleCreate} className="card-body">
              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label">Code *</label>
                  <input className="form-control" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} placeholder="AIDS" required />
                </div>
                <div className="form-group">
                  <label className="form-label">Department Name *</label>
                  <input className="form-control" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="AI & Data Science" required />
                </div>
                <div className="form-group full">
                  <label className="form-label">Head of Department *</label>
                  <input className="form-control" value={form.headOfDepartment} onChange={(e) => setForm({ ...form, headOfDepartment: e.target.value })} placeholder="Dr. Ramesh Iyer" required />
                </div>
                <div className="form-group full">
                  <label className="form-label">Description</label>
                  <textarea rows="2" className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
                </div>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 20 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setShowModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Create Department</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
