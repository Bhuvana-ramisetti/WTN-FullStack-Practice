import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { UserPlus, CheckCircle2, AlertCircle, ArrowLeft } from 'lucide-react';
import { departmentApi, studentApi } from '../api/apiClient';

export default function StudentRegisterPage() {
  const navigate = useNavigate();
  const [departments, setDepartments] = useState([]);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [form, setForm] = useState({
    studentCode: '',
    name: '',
    department: 'Computer Science',
    email: '',
    marks: '',
    phone: '',
    status: 'ACTIVE',
  });

  useEffect(() => {
    departmentApi.getAll()
      .then((res) => {
        setDepartments(res.data || []);
        if (res.data?.length > 0) {
          setForm((prev) => ({ ...prev, department: res.data[0].name }));
        }
      })
      .catch(() => {});
  }, []);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);
    try {
      const payload = {
        ...form,
        marks: parseFloat(form.marks),
      };
      const res = await studentApi.create(payload);
      setSuccess(`Student "${res.data.name}" (${res.data.studentCode}) registered & Kafka event published!`);
      setTimeout(() => navigate(`/students/${res.data.id}`), 1100);
    } catch (err) {
      const validation = err.response?.data?.validationErrors;
      const msg = validation
        ? Object.entries(validation).map(([k, v]) => `${k}: ${v}`).join(' | ')
        : err.response?.data?.message || 'Failed to register student.';
      setError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ maxWidth: 820, margin: '0 auto' }}>
      <div style={{ marginBottom: 18 }}>
        <button className="btn btn-secondary btn-sm" onClick={() => navigate('/students')}>
          <ArrowLeft size={15} /> Back to Student Directory
        </button>
      </div>

      <div className="card">
        <div className="card-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <UserPlus size={20} color="var(--primary)" />
            <h2 className="card-title">Student Registration Form</h2>
          </div>
          <span className="badge badge-sky">Publishes to Kafka: student-events</span>
        </div>

        <div className="card-body">
          {error && (
            <div className="alert alert-error"><AlertCircle size={18} /> <span>{error}</span></div>
          )}
          {success && (
            <div className="alert alert-success"><CheckCircle2 size={18} /> <span>{success}</span></div>
          )}

          <form onSubmit={handleSubmit} className="form-grid">
            <div className="form-group">
              <label className="form-label">Student ID (Optional - auto-generated if blank)</label>
              <input
                className="form-control"
                name="studentCode"
                value={form.studentCode}
                onChange={handleChange}
                placeholder="e.g., WTN-2026-010"
              />
            </div>

            <div className="form-group">
              <label className="form-label">Student Full Name *</label>
              <input
                className="form-control"
                name="name"
                value={form.name}
                onChange={handleChange}
                placeholder="e.g., Kavya Nair"
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">Department *</label>
              <select className="form-control" name="department" value={form.department} onChange={handleChange} required>
                {departments.length > 0 ? (
                  departments.map((d) => (
                    <option key={d.id} value={d.name}>{d.name}</option>
                  ))
                ) : (
                  <>
                    <option value="Computer Science">Computer Science</option>
                    <option value="Information Technology">Information Technology</option>
                    <option value="Electronics & Communication">Electronics &amp; Communication</option>
                    <option value="Mechanical Engineering">Mechanical Engineering</option>
                    <option value="Electrical Engineering">Electrical Engineering</option>
                  </>
                )}
              </select>
            </div>

            <div className="form-group">
              <label className="form-label">Email Address *</label>
              <input
                type="email"
                className="form-control"
                name="email"
                value={form.email}
                onChange={handleChange}
                placeholder="kavya.nair@student.edu"
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">Marks (0 - 100) *</label>
              <input
                type="number"
                step="0.1"
                min="0"
                max="100"
                className="form-control"
                name="marks"
                value={form.marks}
                onChange={handleChange}
                placeholder="87.5"
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">Phone Number</label>
              <input
                className="form-control"
                name="phone"
                value={form.phone}
                onChange={handleChange}
                placeholder="+91-9876543210"
              />
            </div>

            <div className="form-group full" style={{ marginTop: 8, flexDirection: 'row', justifyContent: 'flex-end', gap: 12 }}>
              <button type="button" className="btn btn-secondary" onClick={() => navigate('/students')}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting ? 'Registering...' : 'Register Student'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
