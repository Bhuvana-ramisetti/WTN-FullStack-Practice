import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import {
  Users,
  Activity,
  UserCheck,
  UserX,
  CalendarClock,
  CheckCircle2,
  XCircle,
  Star,
  ArrowRight,
  Clock,
  Wallet,
  RefreshCw,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { KpiCard, LoadingSpinner } from '../components/Common';
import { formatCurrency, formatDate, formatDateTime, initials, monthName, statusBadgeClass } from '../utils/format';

export default function ManagerDashboard() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState('monitoring');
  const [monitoring, setMonitoring] = useState({ totalAssigned: 0, workingNow: 0, presentToday: 0, absentToday: 0, onLeaveToday: 0, employees: [] });
  const [activities, setActivities] = useState([]);
  const [pendingLeaves, setPendingLeaves] = useState([]);
  const [payrollRecords, setPayrollRecords] = useState([]);
  const [reviews, setReviews] = useState([]);

  const loadData = async () => {
    setLoading(true);
    const [mRes, aRes, lRes, pRes, rRes] = await Promise.allSettled([
      api.get('/attendance/monitoring'),
      api.get('/activities/team', { params: { limit: 30 } }),
      api.get('/leaves', { params: { status: 'PENDING' } }),
      api.get('/payroll/records'),
      api.get('/performance', { params: user?.departmentId ? { departmentId: user.departmentId } : {} }),
    ]);
    if (mRes.status === 'fulfilled') setMonitoring(mRes.value.data || { employees: [] });
    if (aRes.status === 'fulfilled') setActivities(aRes.value.data || []);
    if (lRes.status === 'fulfilled') setPendingLeaves(lRes.value.data || []);
    if (pRes.status === 'fulfilled') setPayrollRecords(pRes.value.data || []);
    if (rRes.status === 'fulfilled') setReviews(rRes.value.data || []);
    setLoading(false);
  };

  useEffect(() => { loadData(); }, []);

  const handleDecision = async (id, action) => {
    try {
      await api.put(`/leaves/${id}/${action}`, {
        comment: action === 'approve' ? 'Approved from Manager Dashboard' : 'Rejected from Manager Dashboard',
      });
      showToast(`Leave request ${action}d and employee notified!`, 'success');
      loadData();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  if (loading) return <LoadingSpinner label="Loading Wipro Manager Monitoring Center..." />;

  const avgRating = reviews.length
    ? (reviews.reduce((a, b) => a + Number(b.rating || 0), 0) / reviews.length).toFixed(1)
    : '0.0';

  const liveBadge = (state) => {
    if (state === 'WORKING') return 'status-info';
    if (state === 'COMPLETED' || state === 'OVERTIME') return 'status-success';
    if (state === 'ON_LEAVE') return 'status-warning';
    return 'status-danger';
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Manager Dashboard — Employee Monitoring</h1>
          <p className="page-subtitle">Welcome, {user?.fullName}. Live visibility into assigned employees, 8-hour shifts, activities, leaves, and team reports.</p>
        </div>
        <div className="d-flex gap-2 flex-wrap">
          <button className="btn btn-outline-navy" onClick={loadData}><RefreshCw size={15} /> Refresh Live</button>
          <Link to="/payslips" className="btn btn-outline-navy">My Payslips</Link>
          <Link to="/leaves/approvals" className="btn btn-navy">Leave Queue <ArrowRight size={15} /></Link>
        </div>
      </div>

      {/* Live Monitoring KPIs */}
      <div className="row g-3 mb-4">
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Assigned Employees" value={monitoring.totalAssigned || 0} subtitle="Direct & dept team" icon={Users} iconBg="#ede9fe" iconColor="#5b21b6" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Working Now" value={monitoring.workingNow || 0} subtitle="Checked in, active" icon={Clock} iconBg="#eff6ff" iconColor="#2563eb" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Present Today" value={monitoring.presentToday || 0} subtitle={`${monitoring.completedToday || 0} completed 8h`} icon={UserCheck} iconBg="#ecfdf5" iconColor="#059669" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Absent / On Leave" value={(monitoring.absentToday || 0) + (monitoring.onLeaveToday || 0)} subtitle={`${monitoring.absentToday || 0} absent · ${monitoring.onLeaveToday || 0} leave`} icon={UserX} iconBg="#fef2f2" iconColor="#dc2626" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Pending Leaves" value={pendingLeaves.length} subtitle="Awaiting review" icon={CalendarClock} iconBg="#fffbeb" iconColor="#d97706" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Avg Team Rating" value={`${avgRating} / 5`} subtitle={`${reviews.length} reviews`} icon={Star} iconBg="#ede9fe" iconColor="#6d28d9" />
        </div>
      </div>

      {/* Monitoring Tabs */}
      <div className="ems-card mb-4">
        <div className="ems-card-header">
          <div className="d-flex gap-2 flex-wrap">
            {[
              { key: 'monitoring', label: `Live Attendance (${monitoring.employees?.length || 0})` },
              { key: 'activities', label: `Employee Activities (${activities.length})` },
              { key: 'leaves', label: `Pending Leaves (${pendingLeaves.length})` },
              { key: 'payroll', label: `Dept Payroll (${payrollRecords.length})` },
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
          <Link to="/performance" className="small fw-semibold text-decoration-none" style={{ color: 'var(--navy-700)' }}>
            Performance Reports →
          </Link>
        </div>

        {tab === 'monitoring' && (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Status</th>
                  <th>Check-In</th>
                  <th>Check-Out</th>
                  <th>Break</th>
                  <th>Completed</th>
                  <th>Remaining</th>
                  <th>Overtime</th>
                  <th className="text-end">Profile</th>
                </tr>
              </thead>
              <tbody>
                {(monitoring.employees || []).map((emp) => (
                  <tr key={emp.employeeId}>
                    <td>
                      <div className="d-flex align-items-center gap-2">
                        <div className="avatar-circle" style={{ background: 'linear-gradient(135deg,#2563eb,#7c3aed)', width: 32, height: 32, fontSize: 11.5 }}>
                          {initials(emp.employeeName)}
                        </div>
                        <div>
                          <div className="fw-semibold small">{emp.employeeName}</div>
                          <div className="text-muted" style={{ fontSize: 11 }}>{emp.employeeCode} · {emp.designation}{emp.email ? ` · ${emp.email}` : ''}</div>
                        </div>
                      </div>
                    </td>
                    <td><span className={`status-badge ${liveBadge(emp.liveStatus)}`}>{String(emp.liveStatus).replace(/_/g, ' ')}</span></td>
                    <td className="font-monospace small">{emp.checkInTime || '--:--'}</td>
                    <td className="font-monospace small">{emp.checkOutTime || '--:--'}</td>
                    <td className="small text-muted">{emp.breakMinutes || 0}m</td>
                    <td className="font-monospace small fw-bold">{emp.workingHoursFormatted || '00:00'}</td>
                    <td className="font-monospace small text-muted">{emp.remainingHoursFormatted || '08:00'}</td>
                    <td className="font-monospace small text-success fw-semibold">{emp.overtimeHoursFormatted || '00:00'}</td>
                    <td className="text-end">
                      <Link to={`/employees/${emp.employeeId}`} className="btn btn-sm btn-outline-navy">View</Link>
                    </td>
                  </tr>
                ))}
                {(!monitoring.employees || monitoring.employees.length === 0) && (
                  <tr><td colSpan={9} className="text-center text-muted py-5 small">No assigned employees found yet.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}

        {tab === 'activities' && (
          <div className="p-3">
            {activities.length === 0 ? (
              <div className="text-center text-muted py-4 small">No recent activities logged yet. Logins, check-ins, check-outs, leave actions, and payroll updates appear here automatically.</div>
            ) : (
              <div className="list-group list-group-flush">
                {activities.map((a) => (
                  <div key={a.id} className="list-group-item d-flex align-items-start gap-3 px-2 py-3">
                    <div className="rounded-circle d-grid flex-shrink-0" style={{ width: 34, height: 34, placeItems: 'center', background: '#ede9fe', color: '#5b21b6' }}>
                      <Activity size={16} />
                    </div>
                    <div className="flex-grow-1 min-w-0">
                      <div className="d-flex align-items-center gap-2 flex-wrap">
                        <span className="fw-semibold small">{a.summary}</span>
                        <span className="status-badge status-navy" style={{ fontSize: 9.5 }}>{String(a.actionType).replace(/_/g, ' ')}</span>
                      </div>
                      {a.details && <div className="small text-muted">{a.details}</div>}
                    </div>
                    <div className="small text-muted text-nowrap">{formatDateTime(a.createdAt)}</div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {tab === 'leaves' && (
          pendingLeaves.length === 0 ? (
            <div className="text-center py-5 text-muted small">All caught up! No pending leave requests for your team.</div>
          ) : (
            <div className="table-responsive">
              <table className="ems-table">
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Type</th>
                    <th>Period</th>
                    <th>Reason</th>
                    <th className="text-end">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingLeaves.map((lv) => (
                    <tr key={lv.id}>
                      <td className="fw-semibold">{lv.employeeName}</td>
                      <td><span className="status-badge status-navy">{lv.leaveType}</span></td>
                      <td className="small">{formatDate(lv.startDate)} – {formatDate(lv.endDate)}<div className="text-muted">{lv.totalDays} day(s)</div></td>
                      <td className="small text-muted" style={{ maxWidth: 220 }}>{lv.reason}</td>
                      <td className="text-end text-nowrap">
                        <button className="btn btn-sm btn-success me-1" onClick={() => handleDecision(lv.id, 'approve')}>
                          <CheckCircle2 size={14} /> Approve
                        </button>
                        <button className="btn btn-sm btn-outline-danger" onClick={() => handleDecision(lv.id, 'reject')}>
                          <XCircle size={14} /> Reject
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        )}

        {tab === 'payroll' && (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Period</th>
                  <th className="text-end">Gross (₹)</th>
                  <th className="text-end">Deductions (₹)</th>
                  <th className="text-end">Net Pay (₹)</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {payrollRecords.slice(0, 15).map((r) => (
                  <tr key={r.id}>
                    <td>
                      <div className="fw-semibold small">{r.employeeName}</div>
                      <div className="text-muted" style={{ fontSize: 11 }}>{r.employeeCode}</div>
                    </td>
                    <td className="small">{monthName(r.payrollMonth)} {r.payrollYear}</td>
                    <td className="text-end small">{formatCurrency(r.grossSalary)}</td>
                    <td className="text-end small text-danger">- {formatCurrency(r.totalDeductions)}</td>
                    <td className="text-end small fw-bold text-success">{formatCurrency(r.netSalary)}</td>
                    <td><span className={`status-badge ${statusBadgeClass(r.status)}`}>{r.status}</span></td>
                  </tr>
                ))}
                {payrollRecords.length === 0 && (
                  <tr><td colSpan={6} className="text-center text-muted py-4 small"><Wallet size={18} className="me-1" /> No authorized department payroll records yet.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
