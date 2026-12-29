import { useState, useEffect } from 'react';
import { Plus, Star, TrendingUp, Award } from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from 'recharts';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { KpiCard, LoadingSpinner, Modal } from '../components/Common';
import { MONTHS, monthName } from '../utils/format';

const PIE_COLORS = ['#1e1b4b', '#6d28d9', '#2563eb', '#0ea5e9'];

export default function PerformanceReportsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const canCreate = user?.role === 'ADMIN' || user?.role === 'MANAGER';

  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [reviews, setReviews] = useState([]);
  const [summary, setSummary] = useState(null);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);

  const [form, setForm] = useState({
    employeeId: '',
    reviewMonth: now.getMonth() + 1,
    reviewYear: now.getFullYear(),
    periodType: 'MONTHLY',
    rating: 4.5,
    productivityScore: 90,
    qualityScore: 88,
    teamworkScore: 92,
    strengths: '',
    improvements: '',
    feedback: '',
  });

  const load = async () => {
    setLoading(true);
    const [rR, sR] = await Promise.allSettled([
      api.get('/performance', { params: { year } }),
      api.get('/performance/reports/summary', { params: { year } }),
    ]);
    if (rR.status === 'fulfilled') setReviews(rR.value.data || []);
    if (sR.status === 'fulfilled') setSummary(sR.value.data);
    setLoading(false);
  };

  useEffect(() => {
    if (canCreate) api.get('/employees').then((r) => setEmployees(r.data || [])).catch(() => {});
  }, [canCreate]);

  useEffect(() => { load(); }, [year]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/performance', {
        ...form,
        employeeId: Number(form.employeeId),
        rating: Number(form.rating),
        productivityScore: Number(form.productivityScore),
        qualityScore: Number(form.qualityScore),
        teamworkScore: Number(form.teamworkScore),
      });
      showToast('Performance review published!', 'success');
      setShowModal(false);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  if (loading) return <LoadingSpinner />;

  const pieData = Object.entries(summary?.ratingDistribution || {})
    .filter(([, v]) => v > 0)
    .map(([name, value]) => ({ name, value }));

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Performance Reports</h1>
          <p className="page-subtitle">Monthly and yearly employee evaluations, manager feedback, and department productivity analytics.</p>
        </div>
        <div className="d-flex gap-2">
          <select className="form-select form-select-sm" style={{ width: 110 }} value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {[2024, 2025, 2026, 2027].map((y) => <option key={y} value={y}>{y}</option>)}
          </select>
          {canCreate && (
            <button className="btn btn-navy" onClick={() => setShowModal(true)}><Plus size={16} /> Add Review</button>
          )}
        </div>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Total Reviews" value={summary?.totalReviews || 0} subtitle={`Year ${year}`} icon={Award} iconBg="#e8eef7" iconColor="#0f2544" />
        </div>
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Average Rating" value={`${summary?.avgRating || 0} / 5`} subtitle="Across all departments" icon={Star} iconBg="#fffbeb" iconColor="#d97706" />
        </div>
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Avg Productivity" value={`${summary?.avgProductivity || 0}%`} subtitle="Goal completion index" icon={TrendingUp} iconBg="#ecfdf5" iconColor="#059669" />
        </div>
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Avg Attendance Score" value={`${summary?.avgAttendance || 0}%`} subtitle="Attendance correlation" icon={TrendingUp} iconBg="#eff6ff" iconColor="#2563eb" />
        </div>
      </div>

      <div className="row g-4 mb-4">
        <div className="col-lg-7">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">Department-wise Productivity vs Attendance (%)</h5>
            </div>
            <div className="p-3" style={{ height: 280 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={summary?.departmentReports || []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="department" tick={{ fontSize: 12 }} />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="avgProductivity" name="Productivity %" fill="#5b21b6" radius={[5, 5, 0, 0]} />
                  <Bar dataKey="avgAttendance" name="Attendance %" fill="#2563eb" radius={[5, 5, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
        <div className="col-lg-5">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">Rating Distribution</h5>
            </div>
            <div className="p-3" style={{ height: 280 }}>
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={pieData} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={85} label>
                    {pieData.map((_, i) => <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />)}
                  </Pie>
                  <Tooltip />
                  <Legend wrapperStyle={{ fontSize: 11.5 }} />
                </PieChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      </div>

      <div className="ems-card">
        <div className="ems-card-header">
          <h5 className="ems-card-title">Employee Performance Reviews</h5>
        </div>
        <div className="table-responsive">
          <table className="ems-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Period</th>
                <th className="text-center">Rating</th>
                <th className="text-center">Productivity</th>
                <th className="text-center">Attendance</th>
                <th>Feedback</th>
                <th>Reviewer</th>
              </tr>
            </thead>
            <tbody>
              {reviews.map((r) => (
                <tr key={r.id}>
                  <td>
                    <div className="fw-semibold">{r.employeeName}</div>
                    <div className="small text-muted">{r.departmentName}</div>
                  </td>
                  <td className="small"><span className="status-badge status-navy">{r.periodType} · {monthName(r.reviewMonth)} {r.reviewYear}</span></td>
                  <td className="text-center fw-bold" style={{ color: '#d97706' }}>★ {r.rating}</td>
                  <td className="text-center small fw-semibold">{r.productivityScore}%</td>
                  <td className="text-center small fw-semibold">{r.attendanceScore}%</td>
                  <td className="small text-muted" style={{ maxWidth: 260 }}>{r.feedback}</td>
                  <td className="small">{r.reviewerName}</td>
                </tr>
              ))}
              {reviews.length === 0 && (
                <tr><td colSpan={7} className="text-center text-muted py-4 small">No performance reviews recorded for {year}.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Modal show={showModal} title="Add Performance Review" onClose={() => setShowModal(false)}>
        <form onSubmit={handleCreate}>
          <div className="row g-3">
            <div className="col-12">
              <label className="form-label">Employee *</label>
              <select className="form-select" value={form.employeeId} onChange={(e) => setForm({ ...form, employeeId: e.target.value })} required>
                <option value="">Select employee...</option>
                {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName} ({e.departmentName})</option>)}
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Period Type</label>
              <select className="form-select" value={form.periodType} onChange={(e) => setForm({ ...form, periodType: e.target.value })}>
                <option value="MONTHLY">MONTHLY</option>
                <option value="YEARLY">YEARLY</option>
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Month</label>
              <select className="form-select" value={form.reviewMonth} onChange={(e) => setForm({ ...form, reviewMonth: Number(e.target.value) })}>
                {MONTHS.map((m) => <option key={m.value} value={m.value}>{m.label}</option>)}
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Overall Rating (1–5) *</label>
              <input type="number" step="0.1" min="1" max="5" className="form-control" value={form.rating} onChange={(e) => setForm({ ...form, rating: e.target.value })} required />
            </div>
            <div className="col-md-4">
              <label className="form-label">Productivity (%)</label>
              <input type="number" min="0" max="100" className="form-control" value={form.productivityScore} onChange={(e) => setForm({ ...form, productivityScore: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label">Quality (%)</label>
              <input type="number" min="0" max="100" className="form-control" value={form.qualityScore} onChange={(e) => setForm({ ...form, qualityScore: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label">Teamwork (%)</label>
              <input type="number" min="0" max="100" className="form-control" value={form.teamworkScore} onChange={(e) => setForm({ ...form, teamworkScore: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label">Key Strengths</label>
              <input className="form-control" value={form.strengths} onChange={(e) => setForm({ ...form, strengths: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label">Areas for Improvement</label>
              <input className="form-control" value={form.improvements} onChange={(e) => setForm({ ...form, improvements: e.target.value })} />
            </div>
            <div className="col-12">
              <label className="form-label">Manager Feedback *</label>
              <textarea className="form-control" rows={3} value={form.feedback} onChange={(e) => setForm({ ...form, feedback: e.target.value })} required />
            </div>
          </div>
          <div className="d-flex justify-content-end gap-2 mt-4">
            <button type="button" className="btn btn-outline-navy" onClick={() => setShowModal(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy">Publish Review</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
