import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import {
  Users,
  Building2,
  UserCheck,
  UserX,
  CalendarClock,
  DollarSign,
  ArrowRight,
  UserPlus,
  Calculator,
} from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
  AreaChart,
  Area,
} from 'recharts';
import api from '../api/client';
import { KpiCard, LoadingSpinner } from '../components/Common';
import { formatCurrency, formatCompactINR, formatDate, initials, monthName, statusBadgeClass } from '../utils/format';

export default function AdminDashboard() {
  const [loading, setLoading] = useState(true);
  const [empStats, setEmpStats] = useState({ totalEmployees: 0, totalManagers: 0, activeEmployees: 0, byDepartment: {}, recentEmployees: [] });
  const [deptCount, setDeptCount] = useState({ total: 0 });
  const [attToday, setAttToday] = useState({ present: 0, absent: 0, onLeave: 0, halfDay: 0 });
  const [leaveStats, setLeaveStats] = useState({ pending: 0, approved: 0, rejected: 0, recentLeaves: [] });
  const [payrollStats, setPayrollStats] = useState({ totalNet: 0, totalGross: 0, processedEmployees: 0, month: 0, year: 0, monthlyTrend: [] });

  useEffect(() => {
    const load = async () => {
      const results = await Promise.allSettled([
        api.get('/employees/stats/dashboard'),
        api.get('/departments/stats/count'),
        api.get('/attendance/stats/today'),
        api.get('/leaves/stats/dashboard'),
        api.get('/payroll/stats/dashboard'),
      ]);
      if (results[0].status === 'fulfilled') setEmpStats(results[0].value.data);
      if (results[1].status === 'fulfilled') setDeptCount(results[1].value.data);
      if (results[2].status === 'fulfilled') setAttToday(results[2].value.data);
      if (results[3].status === 'fulfilled') setLeaveStats(results[3].value.data);
      if (results[4].status === 'fulfilled') setPayrollStats(results[4].value.data);
      setLoading(false);
    };
    load();
  }, []);

  if (loading) return <LoadingSpinner label="Loading organization dashboard..." />;

  const deptChartData = Object.entries(empStats.byDepartment || {}).map(([name, count]) => ({
    name: name.length > 14 ? name.slice(0, 14) + '…' : name,
    employees: count,
  }));

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Wipro Employee Management Dashboard</h1>
          <p className="page-subtitle">Wipro Limited — real-time overview of workforce, attendance, leaves, and monthly payroll.</p>
        </div>
        <div className="d-flex gap-2 flex-wrap">
          <Link to="/roles" className="btn btn-outline-navy">Roles &amp; Managers</Link>
          <Link to="/employees/add" className="btn btn-outline-navy"><UserPlus size={16} /> Add Employee</Link>
          <Link to="/payroll/process" className="btn btn-navy"><Calculator size={16} /> Run Payroll</Link>
        </div>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Total Employees" value={empStats.totalEmployees} subtitle={`${empStats.totalManagers || 0} manager(s) · ${empStats.activeEmployees} active`} icon={Users} iconBg="#ede9fe" iconColor="#5b21b6" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Departments" value={deptCount.total} subtitle="IT business units" icon={Building2} iconBg="#eff6ff" iconColor="#2563eb" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Present Today" value={attToday.present} subtitle={`${attToday.halfDay || 0} half-day`} icon={UserCheck} iconBg="#ecfdf5" iconColor="#059669" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Absent / On Leave" value={(attToday.absent || 0) + (attToday.onLeave || 0)} subtitle={`${attToday.absent || 0} absent · ${attToday.onLeave || 0} leave`} icon={UserX} iconBg="#fef2f2" iconColor="#dc2626" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard label="Pending Leaves" value={leaveStats.pending} subtitle={`${leaveStats.approved || 0} approved · ${leaveStats.rejected || 0} rejected`} icon={CalendarClock} iconBg="#fffbeb" iconColor="#d97706" />
        </div>
        <div className="col-sm-6 col-xl-4 col-xxl-2">
          <KpiCard
            label="Monthly Payroll"
            value={formatCompactINR(payrollStats.totalNet)}
            subtitle={payrollStats.month ? `${monthName(payrollStats.month)} ${payrollStats.year}` : 'Latest cycle'}
            icon={DollarSign}
            iconBg="#ecfdf5"
            iconColor="#065f46"
          />
        </div>
      </div>

      <div className="row g-4 mb-4">
        <div className="col-lg-7">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">Monthly Net Payroll Trend</h5>
              <span className="status-badge status-navy">{payrollStats.processedEmployees} employees processed</span>
            </div>
            <div className="p-3" style={{ height: 280 }}>
              {(payrollStats.monthlyTrend || []).length === 0 ? (
                <div className="h-100 d-flex align-items-center justify-content-center text-muted small">No payroll records processed yet.</div>
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={payrollStats.monthlyTrend || []}>
                    <defs>
                      <linearGradient id="navyGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#6d28d9" stopOpacity={0.32} />
                        <stop offset="95%" stopColor="#2563eb" stopOpacity={0.04} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="period" tick={{ fontSize: 12, fill: '#64748b' }} />
                    <YAxis tick={{ fontSize: 12, fill: '#64748b' }} tickFormatter={(v) => formatCompactINR(v)} />
                    <Tooltip formatter={(val) => formatCurrency(val)} />
                    <Area type="monotone" dataKey="totalNetPayroll" name="Net Payroll" stroke="#5b21b6" strokeWidth={2.5} fill="url(#navyGrad)" />
                  </AreaChart>
                </ResponsiveContainer>
              )}
            </div>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">Department-wise Employee Statistics</h5>
              <Link to="/departments" className="small fw-semibold text-decoration-none" style={{ color: 'var(--navy-700)' }}>Manage →</Link>
            </div>
            <div className="p-3" style={{ height: 280 }}>
              {deptChartData.length === 0 ? (
                <div className="h-100 d-flex align-items-center justify-content-center text-muted small">No department statistics available yet.</div>
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={deptChartData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="name" tick={{ fontSize: 11.5, fill: '#64748b' }} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#64748b' }} />
                    <Tooltip />
                    <Bar dataKey="employees" name="Employees" fill="#4f46e5" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </div>
          </div>
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-6">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">Recent Employee Activities</h5>
              <Link to="/employees" className="small fw-semibold text-decoration-none d-flex align-items-center gap-1" style={{ color: 'var(--navy-700)' }}>
                View all <ArrowRight size={14} />
              </Link>
            </div>
            <div className="table-responsive">
              <table className="ems-table">
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Department</th>
                    <th>Joined</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {(empStats.recentEmployees || []).map((emp) => (
                    <tr key={emp.id}>
                      <td>
                        <Link to={`/employees/${emp.id}`} className="d-flex align-items-center gap-2 text-decoration-none text-dark">
                          <div className="avatar-circle" style={{ background: emp.avatarColor || '#4f46e5', width: 32, height: 32, fontSize: 11.5 }}>
                            {initials(emp.fullName)}
                          </div>
                          <div>
                            <div className="fw-semibold">{emp.fullName}</div>
                            <div className="text-muted" style={{ fontSize: 11.5 }}>{emp.employeeCode} · {emp.designation}</div>
                          </div>
                        </Link>
                      </td>
                      <td>{emp.departmentName || '-'}</td>
                      <td className="text-muted small">{formatDate(emp.joiningDate)}</td>
                      <td><span className={`status-badge ${statusBadgeClass(emp.status)}`}>{emp.status}</span></td>
                    </tr>
                  ))}
                  {(!empStats.recentEmployees || empStats.recentEmployees.length === 0) && (
                    <tr><td colSpan={4} className="text-center text-muted py-4 small">No employees found. Register or add employees to get started.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div className="col-lg-6">
          <div className="ems-card h-100">
            <div className="ems-card-header">
              <h5 className="ems-card-title">Recent Leave Applications</h5>
              <Link to="/leaves/approvals" className="small fw-semibold text-decoration-none d-flex align-items-center gap-1" style={{ color: 'var(--navy-700)' }}>
                Review queue <ArrowRight size={14} />
              </Link>
            </div>
            <div className="table-responsive">
              <table className="ems-table">
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Type</th>
                    <th>Dates</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {(leaveStats.recentLeaves || []).map((lv) => (
                    <tr key={lv.id}>
                      <td>
                        <div className="fw-semibold">{lv.employeeName}</div>
                        <div className="text-muted" style={{ fontSize: 11.5 }}>{lv.totalDays} working day(s)</div>
                      </td>
                      <td><span className="status-badge status-navy">{lv.leaveType}</span></td>
                      <td className="small text-muted">{formatDate(lv.startDate)} – {formatDate(lv.endDate)}</td>
                      <td><span className={`status-badge ${statusBadgeClass(lv.status)}`}>{lv.status}</span></td>
                    </tr>
                  ))}
                  {(!leaveStats.recentLeaves || leaveStats.recentLeaves.length === 0) && (
                    <tr><td colSpan={4} className="text-center text-muted py-4 small">No leave applications available yet.</td></tr>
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
