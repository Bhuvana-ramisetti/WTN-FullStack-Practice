import { useState, useEffect } from 'react';
import { CheckCircle2, XCircle } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { LoadingSpinner, Modal } from '../components/Common';
import { formatDate, statusBadgeClass } from '../utils/format';

export default function LeaveApprovalPage() {
  const { showToast } = useToast();
  const [filter, setFilter] = useState('PENDING');
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [activeLeave, setActiveLeave] = useState(null);
  const [decision, setDecision] = useState('approve');
  const [comment, setComment] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const params = filter === 'ALL' ? {} : { status: filter };
      const { data } = await api.get('/leaves', { params });
      setRequests(data || []);
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, [filter]);

  const openAction = (lv, action) => {
    setActiveLeave(lv);
    setDecision(action);
    setComment('');
  };

  const confirmAction = async (e) => {
    e.preventDefault();
    try {
      await api.put(`/leaves/${activeLeave.id}/${decision}`, { comment });
      showToast(`Leave request ${decision}d and employee notified!`, 'success');
      setActiveLeave(null);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Leave Approval Queue</h1>
          <p className="page-subtitle">Approve or reject employee leave requests. Approved leaves sync automatically to Attendance &amp; Payroll.</p>
        </div>
      </div>

      <div className="ems-card">
        <div className="ems-card-header">
          <div className="d-flex gap-2 flex-wrap">
            {['PENDING', 'APPROVED', 'REJECTED', 'ALL'].map((s) => (
              <button key={s} className={`btn btn-sm ${filter === s ? 'btn-navy' : 'btn-outline-navy'}`} onClick={() => setFilter(s)}>
                {s}
              </button>
            ))}
          </div>
          <span className="small text-muted fw-semibold">{requests.length} request(s)</span>
        </div>

        {loading ? <LoadingSpinner /> : (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Type</th>
                  <th>Period</th>
                  <th>Days</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th>Reviewer</th>
                  <th className="text-end">Action</th>
                </tr>
              </thead>
              <tbody>
                {requests.map((lv) => (
                  <tr key={lv.id}>
                    <td className="fw-semibold">{lv.employeeName}</td>
                    <td><span className="status-badge status-navy">{lv.leaveType}</span></td>
                    <td className="small">{formatDate(lv.startDate)} – {formatDate(lv.endDate)}</td>
                    <td className="fw-semibold">{lv.totalDays}</td>
                    <td className="small text-muted" style={{ maxWidth: 220 }}>{lv.reason}</td>
                    <td><span className={`status-badge ${statusBadgeClass(lv.status)}`}>{lv.status}</span></td>
                    <td className="small text-muted">{lv.reviewerName || '-'}<div style={{ fontSize: 11 }}>{lv.reviewComment || ''}</div></td>
                    <td className="text-end text-nowrap">
                      {lv.status === 'PENDING' ? (
                        <>
                          <button className="btn btn-sm btn-success me-1" onClick={() => openAction(lv, 'approve')}>
                            <CheckCircle2 size={14} /> Approve
                          </button>
                          <button className="btn btn-sm btn-outline-danger" onClick={() => openAction(lv, 'reject')}>
                            <XCircle size={14} /> Reject
                          </button>
                        </>
                      ) : (
                        <span className="small text-muted">Completed</span>
                      )}
                    </td>
                  </tr>
                ))}
                {requests.length === 0 && (
                  <tr><td colSpan={8} className="text-center text-muted py-5 small">No {filter.toLowerCase()} leave requests found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <Modal
        show={Boolean(activeLeave)}
        title={decision === 'approve' ? 'Approve Leave Request' : 'Reject Leave Request'}
        size="sm"
        onClose={() => setActiveLeave(null)}
      >
        {activeLeave && (
          <form onSubmit={confirmAction}>
            <div className="p-3 bg-light rounded-3 mb-3 small">
              <div><strong>Employee:</strong> {activeLeave.employeeName}</div>
              <div><strong>Leave Type:</strong> {activeLeave.leaveType} ({activeLeave.totalDays} day(s))</div>
              <div><strong>Dates:</strong> {formatDate(activeLeave.startDate)} to {formatDate(activeLeave.endDate)}</div>
              <div><strong>Reason:</strong> {activeLeave.reason}</div>
            </div>
            <div className="mb-3">
              <label className="form-label">Comment / Feedback</label>
              <textarea
                className="form-control"
                rows={3}
                placeholder={decision === 'approve' ? 'Optional approval note...' : 'Provide reason for rejection...'}
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                required={decision === 'reject'}
              />
            </div>
            <div className="d-flex justify-content-end gap-2">
              <button type="button" className="btn btn-outline-navy" onClick={() => setActiveLeave(null)}>Cancel</button>
              <button type="submit" className={`btn ${decision === 'approve' ? 'btn-success' : 'btn-danger'}`}>
                Confirm {decision === 'approve' ? 'Approval' : 'Rejection'}
              </button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
}
