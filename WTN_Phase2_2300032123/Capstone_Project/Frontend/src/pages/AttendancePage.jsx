import { useState, useEffect } from 'react';
import { Clock, LogIn, LogOut, Download, Plus, Calendar, Settings } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { KpiCard, LoadingSpinner, Modal } from '../components/Common';
import { MONTHS, formatDate, statusBadgeClass } from '../utils/format';

export default function AttendancePage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const isAdmin = user?.role === 'ADMIN';
  const isPrivileged = isAdmin || user?.role === 'MANAGER';

  const now = new Date();
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [year, setYear] = useState(now.getFullYear());
  const [todayAtt, setTodayAtt] = useState(null);
  const [schedule, setSchedule] = useState({
    requiredDailyMinutes: 480,
    defaultBreakMinutes: 60,
    breakTrackingEnabled: true,
    shiftStartTime: '09:00:00',
    shiftEndTime: '18:00:00',
    lateThresholdMinutes: 30,
  });
  const [breakMins, setBreakMins] = useState(60);
  const [records, setRecords] = useState([]);
  const [summary, setSummary] = useState(null);
  const [employees, setEmployees] = useState([]);
  const [viewMode, setViewMode] = useState('my');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const [showManual, setShowManual] = useState(false);
  const [manual, setManual] = useState({
    employeeId: '',
    attendanceDate: now.toISOString().split('T')[0],
    checkInTime: '09:00',
    checkOutTime: '18:00',
    breakMinutes: 60,
    status: 'PRESENT',
    notes: '',
  });

  const [showSchedule, setShowSchedule] = useState(false);
  const [schedForm, setSchedForm] = useState(schedule);

  const load = async () => {
    setLoading(true);
    try {
      const calls = [
        api.get('/attendance/today'),
        api.get('/attendance/schedule'),
        viewMode === 'all' && isPrivileged
          ? api.get('/attendance/report', { params: { month, year } })
          : api.get('/attendance/my', { params: { month, year } }),
      ];
      if (user?.employeeId) {
        calls.push(api.get(`/attendance/employee/${user.employeeId}/summary`, { params: { month, year } }));
      }
      const res = await Promise.allSettled(calls);
      if (res[0].status === 'fulfilled') setTodayAtt(res[0].value.data || null);
      if (res[1].status === 'fulfilled' && res[1].value.data) {
        setSchedule(res[1].value.data);
        setSchedForm(res[1].value.data);
        setBreakMins(res[1].value.data.defaultBreakMinutes ?? 60);
      }
      if (res[2].status === 'fulfilled') setRecords(res[2].value.data || []);
      if (res[3]?.status === 'fulfilled') setSummary(res[3].value.data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (isPrivileged) {
      api.get('/employees').then((r) => setEmployees(r.data || [])).catch(() => {});
    }
  }, [isPrivileged]);

  useEffect(() => { load(); }, [month, year, viewMode]);

  const checkIn = async () => {
    setBusy(true);
    try {
      await api.post('/attendance/check-in', {});
      showToast('Checked in! 8-hour work day started.', 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally { setBusy(false); }
  };

  const checkOut = async () => {
    setBusy(true);
    try {
      await api.post('/attendance/check-out', { breakMinutes: Number(breakMins || 0) });
      showToast('Checked out! Completed, remaining & overtime hours calculated.', 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally { setBusy(false); }
  };

  const handleManualSave = async (e) => {
    e.preventDefault();
    try {
      const emp = employees.find((x) => String(x.id) === String(manual.employeeId));
      await api.post('/attendance/manual', {
        ...manual,
        employeeId: Number(manual.employeeId),
        employeeName: emp?.fullName,
        employeeCode: emp?.employeeCode,
        departmentId: emp?.departmentId,
        breakMinutes: Number(manual.breakMinutes || 0),
      });
      showToast('Attendance record saved!', 'success');
      setShowManual(false);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const handleScheduleSave = async (e) => {
    e.preventDefault();
    try {
      await api.put('/attendance/schedule', {
        requiredDailyMinutes: Number(schedForm.requiredDailyMinutes),
        defaultBreakMinutes: Number(schedForm.defaultBreakMinutes),
        breakTrackingEnabled: Boolean(schedForm.breakTrackingEnabled),
        shiftStartTime: String(schedForm.shiftStartTime).slice(0, 5),
        shiftEndTime: String(schedForm.shiftEndTime).slice(0, 5),
        lateThresholdMinutes: Number(schedForm.lateThresholdMinutes),
      });
      showToast('Daily work schedule updated!', 'success');
      setShowSchedule(false);
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const exportCsv = () => {
    const header = 'Employee,Date,Check-In,Check-Out,Break(m),Working(HH:MM),Remaining(HH:MM),Overtime(HH:MM),WorkStatus,Status,Notes\n';
    const rows = records.map((r) => `"${r.employeeName || ''}",${r.attendanceDate},${r.checkInTime || ''},${r.checkOutTime || ''},${r.breakMinutes || 0},${r.workingHoursFormatted || '00:00'},${r.remainingHoursFormatted || '00:00'},${r.overtimeHoursFormatted || '00:00'},${r.workStatus || ''},${r.status},"${(r.notes || '').replace(/"/g, '""')}"`).join('\n');
    const blob = new Blob([header + rows], { type: 'text/csv' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `attendance-${year}-${month}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const reqFmt = `${String(Math.floor((schedule.requiredDailyMinutes || 480) / 60)).padStart(2, '0')}:${String((schedule.requiredDailyMinutes || 480) % 60).padStart(2, '0')}`;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Attendance &amp; 8-Hour Shift Tracking</h1>
          <p className="page-subtitle">Standard daily schedule: <strong>{reqFmt} hrs</strong> (Break: {schedule.breakTrackingEnabled ? `${schedule.defaultBreakMinutes}m excluded` : 'disabled'}).</p>
        </div>
        <div className="d-flex gap-2 flex-wrap align-items-center">
          {!todayAtt?.checkInTime && todayAtt?.status !== 'ON_LEAVE' && (
            <button className="btn btn-navy" onClick={checkIn} disabled={busy}><LogIn size={16} /> Check In</button>
          )}
          {todayAtt?.checkInTime && !todayAtt?.checkOutTime && (
            <>
              {schedule.breakTrackingEnabled && (
                <input type="number" min="0" max="240" className="form-control form-control-sm" style={{ width: 95 }} value={breakMins} onChange={(e) => setBreakMins(e.target.value)} title="Break minutes" />
              )}
              <button className="btn btn-outline-navy" onClick={checkOut} disabled={busy}><LogOut size={16} /> Check Out</button>
            </>
          )}
          {isAdmin && (
            <button className="btn btn-outline-navy" onClick={() => setShowSchedule(true)}><Settings size={16} /> Schedule</button>
          )}
          {isPrivileged && (
            <button className="btn btn-outline-navy" onClick={() => setShowManual(true)}><Plus size={16} /> Mark Manual</button>
          )}
          <button className="btn btn-outline-navy" onClick={exportCsv}><Download size={16} /> Export CSV</button>
        </div>
      </div>

      {summary && (
        <div className="row g-3 mb-4">
          <div className="col-6 col-md-3">
            <KpiCard label="Present Days" value={summary.presentDays} subtitle={`${summary.lateDays || 0} late arrivals`} icon={Clock} iconBg="#ecfdf5" iconColor="#059669" />
          </div>
          <div className="col-6 col-md-3">
            <KpiCard label="Half Days" value={summary.halfDays} subtitle="< 4.5 hours logged" icon={Calendar} iconBg="#fffbeb" iconColor="#d97706" />
          </div>
          <div className="col-6 col-md-3">
            <KpiCard label="Total Overtime" value={`${summary.totalOvertimeFormatted || '00:00'}h`} subtitle={`Shortfall: ${summary.totalShortfallFormatted || '00:00'}h`} icon={Clock} iconBg="#ede9fe" iconColor="#5b21b6" />
          </div>
          <div className="col-6 col-md-3">
            <KpiCard label="Total Hours" value={`${summary.totalHours}h`} subtitle={`Avg ${summary.averageHoursPerDay}h/day · ${summary.attendanceRate}% rate`} icon={Clock} iconBg="#eff6ff" iconColor="#2563eb" />
          </div>
        </div>
      )}

      <div className="ems-card">
        <div className="ems-card-header">
          <div className="d-flex align-items-center gap-2 flex-wrap">
            {isPrivileged && (
              <div className="btn-group btn-group-sm">
                <button className={`btn ${viewMode === 'my' ? 'btn-navy' : 'btn-outline-navy'}`} onClick={() => setViewMode('my')}>My Attendance</button>
                <button className={`btn ${viewMode === 'all' ? 'btn-navy' : 'btn-outline-navy'}`} onClick={() => setViewMode('all')}>
                  {isAdmin ? 'All Employees' : 'My Department'}
                </button>
              </div>
            )}
            <select className="form-select form-select-sm" style={{ width: 140 }} value={month} onChange={(e) => setMonth(Number(e.target.value))}>
              {MONTHS.map((m) => <option key={m.value} value={m.value}>{m.label}</option>)}
            </select>
            <select className="form-select form-select-sm" style={{ width: 100 }} value={year} onChange={(e) => setYear(Number(e.target.value))}>
              {[2024, 2025, 2026, 2027].map((y) => <option key={y} value={y}>{y}</option>)}
            </select>
          </div>
          <span className="small text-muted fw-semibold">{records.length} records</span>
        </div>

        {loading ? <LoadingSpinner /> : (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Date</th>
                  {viewMode === 'all' && <th>Employee</th>}
                  <th>Check In</th>
                  <th>Check Out</th>
                  <th>Break</th>
                  <th>Worked (HH:MM)</th>
                  <th>Remaining</th>
                  <th>Overtime</th>
                  <th>Shift Status</th>
                  <th>Attendance</th>
                </tr>
              </thead>
              <tbody>
                {records.map((r) => (
                  <tr key={r.id}>
                    <td className="fw-semibold">{formatDate(r.attendanceDate)}</td>
                    {viewMode === 'all' && <td>{r.employeeName || `EMP #${r.employeeId}`}</td>}
                    <td className="font-monospace small">{r.checkInTime || '--:--'}</td>
                    <td className="font-monospace small">{r.checkOutTime || '--:--'}</td>
                    <td className="small text-muted">{r.breakMinutes || 0}m</td>
                    <td className="font-monospace fw-bold">{r.workingHoursFormatted || '00:00'}</td>
                    <td className="font-monospace small text-muted">{r.remainingHoursFormatted || '00:00'}</td>
                    <td className="font-monospace small text-success fw-semibold">{r.overtimeHoursFormatted || '00:00'}</td>
                    <td><span className={`status-badge ${r.workStatus === 'COMPLETED' || r.workStatus === 'OVERTIME' ? 'status-success' : r.workStatus === 'SHORTFALL' ? 'status-warning' : 'status-muted'}`}>{r.workStatus || '-'}</span></td>
                    <td><span className={`status-badge ${statusBadgeClass(r.status)}`}>{r.status.replace('_', ' ')}</span></td>
                  </tr>
                ))}
                {records.length === 0 && (
                  <tr><td colSpan={10} className="text-center text-muted py-5 small">No attendance records for selected period.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Manual Attendance Modal */}
      <Modal show={showManual} title="Record / Update Attendance" onClose={() => setShowManual(false)}>
        <form onSubmit={handleManualSave}>
          <div className="row g-3">
            <div className="col-12">
              <label className="form-label">Employee *</label>
              <select className="form-select" value={manual.employeeId} onChange={(e) => setManual({ ...manual, employeeId: e.target.value })} required>
                <option value="">Select employee...</option>
                {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName} ({e.employeeCode})</option>)}
              </select>
            </div>
            <div className="col-md-6">
              <label className="form-label">Date *</label>
              <input type="date" className="form-control" value={manual.attendanceDate} onChange={(e) => setManual({ ...manual, attendanceDate: e.target.value })} required />
            </div>
            <div className="col-md-6">
              <label className="form-label">Status *</label>
              <select className="form-select" value={manual.status} onChange={(e) => setManual({ ...manual, status: e.target.value })}>
                <option value="PRESENT">PRESENT</option>
                <option value="LATE">LATE</option>
                <option value="HALF_DAY">HALF_DAY</option>
                <option value="ABSENT">ABSENT</option>
                <option value="ON_LEAVE">ON_LEAVE</option>
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label">Check-In</label>
              <input type="time" className="form-control" value={manual.checkInTime} onChange={(e) => setManual({ ...manual, checkInTime: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label">Check-Out</label>
              <input type="time" className="form-control" value={manual.checkOutTime} onChange={(e) => setManual({ ...manual, checkOutTime: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label">Break (min)</label>
              <input type="number" min="0" max="240" className="form-control" value={manual.breakMinutes} onChange={(e) => setManual({ ...manual, breakMinutes: e.target.value })} />
            </div>
            <div className="col-12">
              <label className="form-label">Notes</label>
              <input className="form-control" value={manual.notes} onChange={(e) => setManual({ ...manual, notes: e.target.value })} placeholder="Optional remarks" />
            </div>
          </div>
          <div className="d-flex justify-content-end gap-2 mt-4">
            <button type="button" className="btn btn-outline-navy" onClick={() => setShowManual(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy">Save Attendance</button>
          </div>
        </form>
      </Modal>

      {/* Admin Work Schedule Configuration Modal */}
      <Modal show={showSchedule} title="Configure Daily Work Schedule (Admin)" size="sm" onClose={() => setShowSchedule(false)}>
        <form onSubmit={handleScheduleSave}>
          <div className="mb-3">
            <label className="form-label">Required Daily Working Minutes (480 = 8h)</label>
            <input type="number" min="60" max="960" className="form-control" value={schedForm.requiredDailyMinutes} onChange={(e) => setSchedForm({ ...schedForm, requiredDailyMinutes: e.target.value })} required />
          </div>
          <div className="mb-3">
            <label className="form-label">Default Break Minutes (excluded)</label>
            <input type="number" min="0" max="240" className="form-control" value={schedForm.defaultBreakMinutes} onChange={(e) => setSchedForm({ ...schedForm, defaultBreakMinutes: e.target.value })} required />
          </div>
          <div className="form-check mb-3">
            <input id="brkToggle" type="checkbox" className="form-check-input" checked={Boolean(schedForm.breakTrackingEnabled)} onChange={(e) => setSchedForm({ ...schedForm, breakTrackingEnabled: e.target.checked })} />
            <label htmlFor="brkToggle" className="form-check-label small fw-semibold">Enable break time exclusion</label>
          </div>
          <div className="row g-2 mb-3">
            <div className="col-6">
              <label className="form-label">Shift Start</label>
              <input type="time" className="form-control" value={String(schedForm.shiftStartTime || '09:00').slice(0, 5)} onChange={(e) => setSchedForm({ ...schedForm, shiftStartTime: e.target.value })} />
            </div>
            <div className="col-6">
              <label className="form-label">Shift End</label>
              <input type="time" className="form-control" value={String(schedForm.shiftEndTime || '18:00').slice(0, 5)} onChange={(e) => setSchedForm({ ...schedForm, shiftEndTime: e.target.value })} />
            </div>
          </div>
          <div className="mb-3">
            <label className="form-label">Late Threshold (min after shift start)</label>
            <input type="number" min="0" max="180" className="form-control" value={schedForm.lateThresholdMinutes} onChange={(e) => setSchedForm({ ...schedForm, lateThresholdMinutes: e.target.value })} />
          </div>
          <div className="d-flex justify-content-end gap-2">
            <button type="button" className="btn btn-outline-navy" onClick={() => setShowSchedule(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy">Save Schedule</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
