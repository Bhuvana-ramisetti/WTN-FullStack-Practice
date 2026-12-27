import { useState, useEffect } from 'react';
import { CalendarPlus, CalendarDays, Trash2 } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { KpiCard, LoadingSpinner } from '../components/Common';
import { countWeekdaysBetween, formatDate, statusBadgeClass } from '../utils/format';

export default function LeaveApplicationPage() {
  const { showToast } = useToast();
  const [balance, setBalance] = useState(null);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    leaveType: 'PAID',
    startDate: '',
    endDate: '',
    reason: '',
  });

  const load = async () => {
    setLoading(true);
    const [b, h] = await Promise.allSettled([
      api.get('/leaves/balances/my'),
      api.get('/leaves/my'),
    ]);
    if (b.status === 'fulfilled') setBalance(b.value.data);
    if (h.status === 'fulfilled') setHistory(h.value.data || []);
    setLoading(false);
  };

  useEffect(() => { load(); }, []);

  const estDays = countWeekdaysBetween(form.startDate, form.endDate);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (estDays <= 0) {
      showToast('Please select a valid date range containing at least 1 working day (Mon–Fri).', 'error');
      return;
    }
    setSubmitting(true);
    try {
      await api.post('/leaves', form);
      showToast('Leave application submitted! Your manager has been notified.', 'success');
      setForm({ leaveType: 'PAID', startDate: '', endDate: '', reason: '' });
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleCancel = async (id) => {
    if (!window.confirm('Cancel this pending leave request?')) return;
    try {
      await api.put(`/leaves/${id}/cancel`);
      showToast('Leave request cancelled.', 'info');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Leave Application</h1>
          <p className="page-subtitle">Submit new leave requests and track your leave balances and approval history.</p>
        </div>
      </div>

      {balance && (
        <div className="row g-3 mb-4">
          <div className="col-sm-6 col-xl-3">
            <KpiCard label="Paid Leave" value={`${balance.paidTotal - balance.paidUsed} left`} subtitle={`Used ${balance.paidUsed} of ${balance.paidTotal}`} icon={CalendarDays} iconBg="#e8eef7" iconColor="#0f2544" />
          </div>
          <div className="col-sm-6 col-xl-3">
            <KpiCard label="Sick Leave" value={`${balance.sickTotal - balance.sickUsed} left`} subtitle={`Used ${balance.sickUsed} of ${balance.sickTotal}`} icon={CalendarDays} iconBg="#eff6ff" iconColor="#2563eb" />
          </div>
          <div className="col-sm-6 col-xl-3">
            <KpiCard label="Casual Leave" value={`${balance.casualTotal - balance.casualUsed} left`} subtitle={`Used ${balance.casualUsed} of ${balance.casualTotal}`} icon={CalendarDays} iconBg="#fffbeb" iconColor="#d97706" />
          </div>
          <div className="col-sm-6 col-xl-3">
            <KpiCard label="Unpaid Leave Taken" value={`${balance.unpaidUsed} days`} subtitle="Deducted in monthly payroll" icon={CalendarDays} iconBg="#fef2f2" iconColor="#dc2626" />
          </div>
        </div>
      )}

      <div className="row g-4">
        <div className="col-lg-5">
          <div className="ems-card p-4">
            <h5 className="ems-card-title mb-3">Apply for Leave</h5>
            <form onSubmit={handleSubmit}>
              <div className="mb-3">
                <label className="form-label">Leave Type *</label>
                <select className="form-select" value={form.leaveType} onChange={(e) => setForm({ ...form, leaveType: e.target.value })}>
                  <option value="PAID">Paid Leave (Annual)</option>
                  <option value="SICK">Sick Leave (Paid)</option>
                  <option value="CASUAL">Casual Leave (Paid)</option>
                  <option value="UNPAID">Unpaid Leave (Salary Deducted)</option>
                  <option value="MATERNITY">Maternity Leave</option>
                  <option value="PATERNITY">Paternity Leave</option>
                </select>
              </div>
              <div className="row g-3 mb-3">
                <div className="col-6">
                  <label className="form-label">Start Date *</label>
                  <input type="date" className="form-control" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} required />
                </div>
                <div className="col-6">
                  <label className="form-label">End Date *</label>
                  <input type="date" className="form-control" value={form.endDate} min={form.startDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} required />
                </div>
              </div>
              {estDays > 0 && (
                <div className="alert alert-info py-2 px-3 small mb-3">
                  Estimated working days (excl. weekends): <strong>{estDays} day{estDays === 1 ? '' : 's'}</strong>
                  {form.leaveType === 'UNPAID' && <span className="d-block text-danger mt-1">Note: Unpaid leave will be deducted from monthly payroll.</span>}
                </div>
              )}
              <div className="mb-3">
                <label className="form-label">Reason *</label>
                <textarea className="form-control" rows={3} placeholder="Provide a clear reason for your leave..." value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} required />
              </div>
              <button type="submit" className="btn btn-navy w-100 justify-content-center" disabled={submitting}>
                <CalendarPlus size={16} /> {submitting ? 'Submitting...' : 'Submit Leave Application'}
              </button>
            </form>
          </div>
        </div>

        <div className="col-lg-7">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">My Leave History</h5>
              <span className="small text-muted">{history.length} application(s)</span>
            </div>
            <div className="table-responsive">
              <table className="ems-table">
                <thead>
                  <tr>
                    <th>Type</th>
                    <th>Dates</th>
                    <th>Days</th>
                    <th>Status</th>
                    <th>Reviewer Feedback</th>
                    <th className="text-end">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {history.map((lv) => (
                    <tr key={lv.id}>
                      <td><span className="status-badge status-navy">{lv.leaveType}</span></td>
                      <td className="small">{formatDate(lv.startDate)} – {formatDate(lv.endDate)}</td>
                      <td className="fw-semibold">{lv.totalDays}</td>
                      <td><span className={`status-badge ${statusBadgeClass(lv.status)}`}>{lv.status}</span></td>
                      <td className="small text-muted">{lv.reviewComment || (lv.status === 'PENDING' ? 'Awaiting review' : '-')}</td>
                      <td className="text-end">
                        {lv.status === 'PENDING' && (
                          <button className="btn btn-sm btn-outline-danger" onClick={() => handleCancel(lv.id)} title="Cancel">
                            <Trash2 size={14} />
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {history.length === 0 && (
                    <tr><td colSpan={6} className="text-center text-muted py-5 small">No leave requests submitted yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
