import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { Clock, LogIn, LogOut, CalendarDays, FileText, Download, Bell, CheckCircle2, UserCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { KpiCard, LoadingSpinner } from '../components/Common';
import { formatCurrency, formatDate, formatDateTime, monthName, statusBadgeClass } from '../utils/format';

export default function EmployeeDashboard() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [loading, setLoading] = useState(true);
  const [empProfile, setEmpProfile] = useState(null);
  const [todayAtt, setTodayAtt] = useState(null);
  const [schedule, setSchedule] = useState({ requiredDailyMinutes: 480, defaultBreakMinutes: 60, breakTrackingEnabled: true });
  const [breakMins, setBreakMins] = useState(60);
  const [balances, setBalances] = useState(null);
  const [leaves, setLeaves] = useState([]);
  const [payslips, setPayslips] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    const [empRes, a, s, b, l, p, n] = await Promise.allSettled([
      api.get('/employees/me'),
      api.get('/attendance/today'),
      api.get('/attendance/schedule'),
      api.get('/leaves/balances/my'),
      api.get('/leaves/my'),
      api.get('/payroll/payslips/my'),
      api.get('/notifications/my'),
    ]);
    if (empRes.status === 'fulfilled') setEmpProfile(empRes.value.data || null);
    if (a.status === 'fulfilled') setTodayAtt(a.value.data || null);
    if (s.status === 'fulfilled' && s.value.data) {
      setSchedule(s.value.data);
      setBreakMins(s.value.data.defaultBreakMinutes ?? 60);
    }
    if (b.status === 'fulfilled') setBalances(b.value.data || null);
    if (l.status === 'fulfilled') setLeaves(l.value.data || []);
    if (p.status === 'fulfilled') setPayslips(p.value.data || []);
    if (n.status === 'fulfilled') setNotifications(n.value.data || []);
    setLoading(false);
  };

  useEffect(() => { load(); }, []);

  const handleCheckIn = async () => {
    setBusy(true);
    try {
      await api.post('/attendance/check-in', {});
      showToast('Checked in! 8-hour work shift timer started.', 'success');
      await load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleCheckOut = async () => {
    setBusy(true);
    try {
      await api.post('/attendance/check-out', { breakMinutes: Number(breakMins || 0) });
      showToast('Checked out! Working hours and overtime calculated.', 'success');
      await load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const downloadPdf = async (ps) => {
    try {
      const res = await api.get(`/payroll/payslips/${ps.id}/pdf`, { responseType: 'blob' });
      const url = URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = `${ps.payslipNumber}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
      showToast('Payslip PDF downloaded!', 'success');
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  if (loading) return <LoadingSpinner label="Loading your Wipro dashboard..." />;

  const reqMins = schedule?.requiredDailyMinutes || 480;
  const reqFmt = `${String(Math.floor(reqMins / 60)).padStart(2, '0')}:${String(reqMins % 60).padStart(2, '0')}`;
  const doneMins = todayAtt?.actualWorkingMinutes || 0;
  const progressPct = Math.min(100, Math.round((doneMins / reqMins) * 100));

  const paidRemaining = balances ? balances.paidTotal - balances.paidUsed : 0;
  const sickRemaining = balances ? balances.sickTotal - balances.sickUsed : 0;
  const latestSlip = payslips[0];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Welcome back, {empProfile?.fullName || user?.fullName}</h1>
          <p className="page-subtitle">
            {empProfile?.employeeCode ? <strong>{empProfile.employeeCode} · </strong> : null}
            Role: <strong>{user?.role}</strong> · Assigned Manager: <strong>{empProfile?.managerName || 'Manager not assigned'}</strong>
          </p>
        </div>
        <div className="d-flex gap-2 flex-wrap align-items-center">
          <Link to="/profile" className="btn btn-outline-navy"><UserCircle size={16} /> My Profile</Link>
          {!todayAtt?.checkInTime && todayAtt?.status !== 'ON_LEAVE' && (
            <button className="btn btn-navy" onClick={handleCheckIn} disabled={busy}>
              <LogIn size={16} /> Check In
            </button>
          )}
          {todayAtt?.checkInTime && !todayAtt?.checkOutTime && (
            <div className="d-flex align-items-center gap-2">
              {schedule.breakTrackingEnabled && (
                <input
                  type="number"
                  min="0"
                  max="240"
                  className="form-control form-control-sm"
                  style={{ width: 95 }}
                  title="Break minutes"
                  value={breakMins}
                  onChange={(e) => setBreakMins(e.target.value)}
                  placeholder="Break min"
                />
              )}
              <button className="btn btn-outline-navy" onClick={handleCheckOut} disabled={busy}>
                <LogOut size={16} /> Check Out
              </button>
            </div>
          )}
          <Link to="/leaves/apply" className="btn btn-outline-navy">Apply for Leave</Link>
        </div>
      </div>

      {/* Real Profile & Reporting Manager Summary */}
      <div className="ems-card p-3 mb-4">
        <div className="row g-3 align-items-center small">
          <div className="col-sm-6 col-lg-3">
            <div className="text-muted" style={{ fontSize: 11 }}>Employee ID</div>
            <div className="fw-bold font-monospace">{empProfile?.employeeCode || (user?.employeeId ? `#${user.employeeId}` : 'Not linked')}</div>
          </div>
          <div className="col-sm-6 col-lg-3">
            <div className="text-muted" style={{ fontSize: 11 }}>Email &amp; Designation</div>
            <div className="fw-semibold text-truncate">{empProfile?.designation || 'Associate'}</div>
            <div className="text-muted text-truncate">{empProfile?.email || user?.email}</div>
          </div>
          <div className="col-sm-6 col-lg-3">
            <div className="text-muted" style={{ fontSize: 11 }}>Department</div>
            <div className="fw-semibold">{empProfile?.departmentName || 'Unassigned'}</div>
          </div>
          <div className="col-sm-6 col-lg-3">
            <div className="text-muted" style={{ fontSize: 11 }}>Assigned Manager</div>
            <div className="fw-semibold">{empProfile?.managerName || 'Manager not assigned'}</div>
          </div>
        </div>
      </div>

      {/* 8-Hour Working Day Progress Banner */}
      <div className="ems-card p-4 mb-4" style={{ background: 'linear-gradient(125deg, #1e1b4b 0%, #5b21b6 60%, #2563eb 100%)', color: '#fff', border: 'none' }}>
        <div className="row g-3 align-items-center">
          <div className="col-lg-6">
            <div className="d-flex align-items-center gap-3">
              <div className="rounded-3 d-grid flex-shrink-0" style={{ width: 52, height: 52, placeItems: 'center', background: 'rgba(255,255,255,0.14)' }}>
                <Clock size={26} />
              </div>
              <div>
                <div className="small text-white-50">Today&apos;s 8-Hour Working Schedule ({todayAtt?.status?.replace('_', ' ') || 'NOT CHECKED IN'})</div>
                <div className="fs-4 fw-bold d-flex align-items-center gap-2">
                  {todayAtt?.workingHoursFormatted || '00:00'} / {reqFmt} hrs
                  {(todayAtt?.workStatus === 'COMPLETED' || todayAtt?.workStatus === 'OVERTIME') && <CheckCircle2 size={20} color="#34d399" />}
                </div>
                <div className="small text-white-50">
                  Check-in: {todayAtt?.checkInTime || '--:--'} · Check-out: {todayAtt?.checkOutTime || '--:--'} · Break: {todayAtt?.breakMinutes || 0}m
                </div>
              </div>
            </div>
          </div>
          <div className="col-lg-6">
            <div className="row g-2 text-center mb-2">
              <div className="col-3">
                <div className="p-2 rounded-3" style={{ background: 'rgba(255,255,255,0.12)' }}>
                  <div style={{ fontSize: 10.5, opacity: 0.8 }}>Required</div>
                  <div className="fw-bold font-monospace">{reqFmt}</div>
                </div>
              </div>
              <div className="col-3">
                <div className="p-2 rounded-3" style={{ background: 'rgba(255,255,255,0.12)' }}>
                  <div style={{ fontSize: 10.5, opacity: 0.8 }}>Completed</div>
                  <div className="fw-bold font-monospace">{todayAtt?.workingHoursFormatted || '00:00'}</div>
                </div>
              </div>
              <div className="col-3">
                <div className="p-2 rounded-3" style={{ background: 'rgba(255,255,255,0.12)' }}>
                  <div style={{ fontSize: 10.5, opacity: 0.8 }}>Remaining</div>
                  <div className="fw-bold font-monospace">{todayAtt?.remainingHoursFormatted || reqFmt}</div>
                </div>
              </div>
              <div className="col-3">
                <div className="p-2 rounded-3" style={{ background: 'rgba(255,255,255,0.12)' }}>
                  <div style={{ fontSize: 10.5, opacity: 0.8 }}>Overtime</div>
                  <div className="fw-bold font-monospace" style={{ color: '#6ee7b7' }}>{todayAtt?.overtimeHoursFormatted || '00:00'}</div>
                </div>
              </div>
            </div>
            <div className="progress" style={{ height: 7, background: 'rgba(255,255,255,0.2)' }}>
              <div className="progress-bar" style={{ width: `${progressPct}%`, background: progressPct >= 100 ? '#34d399' : '#38bdf8' }} />
            </div>
          </div>
        </div>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Paid Leave Balance" value={`${paidRemaining} days`} subtitle={`${balances?.paidUsed || 0} of ${balances?.paidTotal || 18} used`} icon={CalendarDays} iconBg="#ede9fe" iconColor="#5b21b6" />
        </div>
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Sick Leave Balance" value={`${sickRemaining} days`} subtitle={`${balances?.sickUsed || 0} of ${balances?.sickTotal || 10} used`} icon={CalendarDays} iconBg="#eff6ff" iconColor="#2563eb" />
        </div>
        <div className="col-sm-6 col-xl-3">
          <KpiCard label="Leave Applications" value={leaves.length} subtitle={`${leaves.filter((l) => l.status === 'PENDING').length} pending`} icon={CalendarDays} iconBg="#fffbeb" iconColor="#d97706" />
        </div>
        <div className="col-sm-6 col-xl-3">
          <KpiCard
            label="Latest Net Salary"
            value={latestSlip ? formatCurrency(latestSlip.netSalary) : '₹0.00'}
            subtitle={latestSlip ? `${monthName(latestSlip.payrollMonth)} ${latestSlip.payrollYear}` : 'No payslip yet'}
            icon={FileText}
            iconBg="#ecfdf5"
            iconColor="#059669"
          />
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-6">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">My Monthly Payslips</h5>
              <Link to="/payslips" className="small fw-semibold text-decoration-none" style={{ color: 'var(--navy-700)' }}>View all →</Link>
            </div>
            <div className="table-responsive">
              <table className="ems-table">
                <thead>
                  <tr>
                    <th>Period</th>
                    <th>Payslip #</th>
                    <th>Net Salary</th>
                    <th className="text-end">PDF</th>
                  </tr>
                </thead>
                <tbody>
                  {payslips.slice(0, 5).map((ps) => (
                    <tr key={ps.id}>
                      <td className="fw-semibold">{monthName(ps.payrollMonth)} {ps.payrollYear}</td>
                      <td className="small font-monospace text-muted">{ps.payslipNumber}</td>
                      <td className="fw-bold text-success">{formatCurrency(ps.netSalary)}</td>
                      <td className="text-end">
                        <button className="btn btn-sm btn-outline-navy" onClick={() => downloadPdf(ps)}>
                          <Download size={14} /> PDF
                        </button>
                      </td>
                    </tr>
                  ))}
                  {payslips.length === 0 && (
                    <tr><td colSpan={4} className="text-center text-muted py-4 small">No payslips generated yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div className="col-lg-6">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">My Leave Status &amp; Notifications</h5>
              <Link to="/leaves/apply" className="small fw-semibold text-decoration-none" style={{ color: 'var(--navy-700)' }}>Apply →</Link>
            </div>
            <div className="p-3">
              {leaves.slice(0, 2).map((lv) => (
                <div key={lv.id} className="d-flex justify-content-between align-items-center py-2 border-bottom small">
                  <div>
                    <div className="fw-semibold">{lv.leaveType} Leave ({lv.totalDays}d)</div>
                    <div className="text-muted">{formatDate(lv.startDate)} – {formatDate(lv.endDate)}</div>
                  </div>
                  <span className={`status-badge ${statusBadgeClass(lv.status)}`}>{lv.status}</span>
                </div>
              ))}
              {notifications.slice(0, 3).map((n) => (
                <div key={n.id} className="d-flex gap-3 py-2 border-bottom">
                  <div className="rounded-circle d-grid flex-shrink-0" style={{ width: 32, height: 32, placeItems: 'center', background: n.read ? '#f1f5f9' : '#ede9fe', color: '#5b21b6' }}>
                    <Bell size={14} />
                  </div>
                  <div className="min-w-0">
                    <div className="fw-semibold small">{n.title}</div>
                    <div className="small text-muted">{n.message}</div>
                    <div className="text-muted" style={{ fontSize: 10.5 }}>{formatDateTime(n.createdAt)}</div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
