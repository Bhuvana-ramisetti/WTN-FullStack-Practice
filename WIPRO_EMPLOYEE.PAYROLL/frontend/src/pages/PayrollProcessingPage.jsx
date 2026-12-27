import { useState, useEffect } from 'react';
import { Calculator, PlayCircle, CheckCircle2, Eye, DollarSign } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { KpiCard, LoadingSpinner, Modal } from '../components/Common';
import { MONTHS, formatCurrency, monthName, statusBadgeClass } from '../utils/format';

export default function PayrollProcessingPage() {
  const { showToast } = useToast();
  const now = new Date();
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [year, setYear] = useState(now.getFullYear());
  const [useAttendanceDeduction, setUseAttendanceDeduction] = useState(true);
  const [records, setRecords] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [processing, setProcessing] = useState(false);

  const [singleEmpId, setSingleEmpId] = useState('');
  const [extraBonus, setExtraBonus] = useState('0');
  const [selectedRecord, setSelectedRecord] = useState(null);

  const load = async () => {
    setLoading(true);
    const [rRes, eRes] = await Promise.allSettled([
      api.get('/payroll/records', { params: { month, year } }),
      api.get('/employees'),
    ]);
    if (rRes.status === 'fulfilled') setRecords(rRes.value.data || []);
    if (eRes.status === 'fulfilled') setEmployees(eRes.value.data || []);
    setLoading(false);
  };

  useEffect(() => { load(); }, [month, year]);

  const handleProcessAll = async () => {
    if (!window.confirm(`Process monthly payroll for all employees for ${monthName(month)} ${year}?`)) return;
    setProcessing(true);
    try {
      const { data } = await api.post('/payroll/process-all', { month, year, useAttendanceDeduction });
      showToast(`Processed ${data.processedCount} employee(s). Skipped: ${data.skippedCount} (already processed).`, 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setProcessing(false);
    }
  };

  const handleProcessSingle = async (e) => {
    e.preventDefault();
    if (!singleEmpId) return;
    setProcessing(true);
    try {
      await api.post('/payroll/process', {
        employeeId: Number(singleEmpId),
        month,
        year,
        extraBonus: Number(extraBonus || 0),
        useAttendanceDeduction,
      });
      showToast('Employee payroll processed and PDF payslip generated!', 'success');
      setSingleEmpId('');
      setExtraBonus('0');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setProcessing(false);
    }
  };

  const handleMarkPaid = async (id) => {
    try {
      await api.put(`/payroll/records/${id}/mark-paid`);
      showToast('Payroll record marked as PAID!', 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const totalGross = records.reduce((s, r) => s + Number(r.grossSalary || 0), 0);
  const totalDed = records.reduce((s, r) => s + Number(r.totalDeductions || 0), 0);
  const totalNet = records.reduce((s, r) => s + Number(r.netSalary || 0), 0);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Monthly Payroll Processing</h1>
          <p className="page-subtitle">Attendance- and leave-aware salary calculation with duplicate-run protection &amp; automatic payslips.</p>
        </div>
        <button className="btn btn-navy" onClick={handleProcessAll} disabled={processing}>
          <PlayCircle size={16} /> {processing ? 'Processing...' : `Process All (${monthName(month)} ${year})`}
        </button>
      </div>

      {/* Formula & Controls */}
      <div className="ems-card p-4 mb-4">
        <div className="row g-3 align-items-end">
          <div className="col-sm-6 col-md-2">
            <label className="form-label">Month</label>
            <select className="form-select" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
              {MONTHS.map((m) => <option key={m.value} value={m.value}>{m.label}</option>)}
            </select>
          </div>
          <div className="col-sm-6 col-md-2">
            <label className="form-label">Year</label>
            <select className="form-select" value={year} onChange={(e) => setYear(Number(e.target.value))}>
              {[2024, 2025, 2026, 2027].map((y) => <option key={y} value={y}>{y}</option>)}
            </select>
          </div>
          <div className="col-md-4">
            <div className="form-check mt-2">
              <input id="attDed" type="checkbox" className="form-check-input" checked={useAttendanceDeduction} onChange={(e) => setUseAttendanceDeduction(e.target.checked)} />
              <label htmlFor="attDed" className="form-check-label small fw-semibold">
                Apply attendance &amp; half-day deductions
              </label>
            </div>
            <div className="small text-muted mt-1">
              <code>Net = (Basic + HRA + Allowances + Bonuses) - Total Deductions</code>
            </div>
          </div>
          <div className="col-md-4">
            <form onSubmit={handleProcessSingle} className="d-flex gap-2 align-items-end">
              <div className="flex-grow-1">
                <label className="form-label">Single Employee Run</label>
                <select className="form-select form-select-sm" value={singleEmpId} onChange={(e) => setSingleEmpId(e.target.value)} required>
                  <option value="">Select employee...</option>
                  {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName}</option>)}
                </select>
              </div>
              <div style={{ width: 90 }}>
                <label className="form-label">Bonus ₹</label>
                <input type="number" className="form-control form-control-sm" value={extraBonus} onChange={(e) => setExtraBonus(e.target.value)} />
              </div>
              <button type="submit" className="btn btn-sm btn-outline-navy" disabled={processing}>Run</button>
            </form>
          </div>
        </div>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-md-4">
          <KpiCard label="Total Gross Payroll" value={formatCurrency(totalGross)} subtitle={`${records.length} employee(s) processed`} icon={DollarSign} iconBg="#e8eef7" iconColor="#0f2544" />
        </div>
        <div className="col-md-4">
          <KpiCard label="Total Deductions" value={formatCurrency(totalDed)} subtitle="Taxes, PF & unpaid leave" icon={Calculator} iconBg="#fef2f2" iconColor="#dc2626" />
        </div>
        <div className="col-md-4">
          <KpiCard label="Total Net Payable" value={formatCurrency(totalNet)} subtitle={`${records.filter((r) => r.status === 'PAID').length} paid`} icon={CheckCircle2} iconBg="#ecfdf5" iconColor="#059669" />
        </div>
      </div>

      <div className="ems-card">
        <div className="ems-card-header">
          <h5 className="ems-card-title">Payroll History — {monthName(month)} {year}</h5>
        </div>
        {loading ? <LoadingSpinner /> : (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th className="text-center">Payable / Working</th>
                  <th className="text-center">Unpaid Lv</th>
                  <th className="text-end">Gross Salary</th>
                  <th className="text-end">Deductions</th>
                  <th className="text-end">Net Salary</th>
                  <th>Status</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {records.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <div className="fw-semibold">{r.employeeName}</div>
                      <div className="small text-muted">{r.employeeCode} · {r.departmentName}</div>
                    </td>
                    <td className="text-center small fw-semibold">{r.payableDays} / {r.totalWorkingDays}</td>
                    <td className="text-center small">{r.unpaidLeaveDays > 0 ? <span className="status-badge status-danger">{r.unpaidLeaveDays}d</span> : '0'}</td>
                    <td className="text-end">{formatCurrency(r.grossSalary)}</td>
                    <td className="text-end text-danger">- {formatCurrency(r.totalDeductions)}</td>
                    <td className="text-end fw-bold text-success">{formatCurrency(r.netSalary)}</td>
                    <td><span className={`status-badge ${statusBadgeClass(r.status)}`}>{r.status}</span></td>
                    <td className="text-end text-nowrap">
                      <button className="btn btn-sm btn-outline-navy me-1" onClick={() => setSelectedRecord(r)}>
                        <Eye size={14} /> Details
                      </button>
                      {r.status !== 'PAID' && (
                        <button className="btn btn-sm btn-success" onClick={() => handleMarkPaid(r.id)}>Mark Paid</button>
                      )}
                    </td>
                  </tr>
                ))}
                {records.length === 0 && (
                  <tr><td colSpan={8} className="text-center text-muted py-5 small">No payroll processed for {monthName(month)} {year} yet. Click &ldquo;Process All&rdquo; above to generate payroll and payslips!</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <Modal show={Boolean(selectedRecord)} title="Payroll Breakdown" size="lg" onClose={() => setSelectedRecord(null)}>
        {selectedRecord && (
          <div>
            <div className="d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom">
              <div>
                <h6 className="fw-bold mb-0">{selectedRecord.employeeName} ({selectedRecord.employeeCode})</h6>
                <div className="small text-muted">{selectedRecord.designation} · {monthName(selectedRecord.payrollMonth)} {selectedRecord.payrollYear}</div>
              </div>
              <span className={`status-badge ${statusBadgeClass(selectedRecord.status)}`}>{selectedRecord.status}</span>
            </div>

            <div className="row g-2 mb-3 text-center small">
              {[
                ['Working Days', selectedRecord.totalWorkingDays],
                ['Present', selectedRecord.presentDays],
                ['Half Days', selectedRecord.halfDays],
                ['Paid Leave', selectedRecord.paidLeaveDays],
                ['Unpaid Leave', selectedRecord.unpaidLeaveDays],
                ['Payable Days', selectedRecord.payableDays],
              ].map(([k, v]) => (
                <div className="col-4 col-md-2" key={k}>
                  <div className="p-2 bg-light rounded border">
                    <div className="text-muted" style={{ fontSize: 10.5 }}>{k}</div>
                    <div className="fw-bold">{v}</div>
                  </div>
                </div>
              ))}
            </div>

            <div className="row g-3">
              <div className="col-md-6">
                <table className="table table-sm small border">
                  <thead className="table-light"><tr><th colSpan={2}>Earnings</th></tr></thead>
                  <tbody>
                    <tr><td>Basic Salary</td><td className="text-end">{formatCurrency(selectedRecord.basicSalary)}</td></tr>
                    <tr><td>HRA</td><td className="text-end">{formatCurrency(selectedRecord.hra)}</td></tr>
                    <tr><td>Total Allowances</td><td className="text-end">{formatCurrency(selectedRecord.totalAllowances)}</td></tr>
                    <tr><td>Bonuses &amp; Incentives</td><td className="text-end">{formatCurrency(selectedRecord.bonuses)}</td></tr>
                    <tr><td>Overtime Pay ({selectedRecord.overtimeHours || 0}h)</td><td className="text-end text-success">{formatCurrency(selectedRecord.overtimePay)}</td></tr>
                    <tr className="fw-bold table-light"><td>Gross Salary</td><td className="text-end">{formatCurrency(selectedRecord.grossSalary)}</td></tr>
                  </tbody>
                </table>
              </div>
              <div className="col-md-6">
                <table className="table table-sm small border">
                  <thead className="table-light"><tr><th colSpan={2}>Deductions</th></tr></thead>
                  <tbody>
                    <tr><td>Provident Fund</td><td className="text-end">{formatCurrency(selectedRecord.providentFund)}</td></tr>
                    <tr><td>Professional Tax</td><td className="text-end">{formatCurrency(selectedRecord.professionalTax)}</td></tr>
                    <tr><td>Income Tax</td><td className="text-end">{formatCurrency(selectedRecord.incomeTax)}</td></tr>
                    <tr><td>Unpaid Leave Deduction</td><td className="text-end">{formatCurrency(selectedRecord.unpaidLeaveDeduction)}</td></tr>
                    <tr><td>Absent / Half-Day Deduction</td><td className="text-end">{formatCurrency(selectedRecord.absentDeduction)}</td></tr>
                    <tr className="fw-bold table-light"><td>Total Deductions</td><td className="text-end text-danger">{formatCurrency(selectedRecord.totalDeductions)}</td></tr>
                  </tbody>
                </table>
              </div>
            </div>

            <div className="p-3 rounded-3 d-flex justify-content-between align-items-center" style={{ background: '#ecfdf5', color: '#065f46' }}>
              <span className="fw-bold">Net Salary Payable</span>
              <span className="fs-4 fw-bold">{formatCurrency(selectedRecord.netSalary)}</span>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
