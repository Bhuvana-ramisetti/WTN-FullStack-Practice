import { useState, useEffect } from 'react';
import { Download, Eye, FileText } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { EmptyState, LoadingSpinner, Modal } from '../components/Common';
import { formatCurrency, formatDateTime, monthName, MONTHS } from '../utils/format';

export default function PayslipHistoryPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const isAdmin = user?.role === 'ADMIN';

  const [payslips, setPayslips] = useState([]);
  const [month, setMonth] = useState('');
  const [year, setYear] = useState('');
  const [loading, setLoading] = useState(true);
  const [preview, setPreview] = useState(null);

  const load = async () => {
    setLoading(true);
    try {
      const endpoint = isAdmin ? '/payroll/payslips' : '/payroll/payslips/my';
      const params = {};
      if (isAdmin && month && year) { params.month = month; params.year = year; }
      const { data } = await api.get(endpoint, { params });
      setPayslips(data || []);
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, [month, year, isAdmin]);

  const viewDetails = async (ps) => {
    try {
      const { data } = await api.get(`/payroll/payslips/${ps.id}`);
      setPreview(data);
    } catch (err) {
      showToast(extractError(err), 'error');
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
      showToast(`Downloaded ${ps.payslipNumber}.pdf`, 'success');
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Payslip History</h1>
          <p className="page-subtitle">View detailed salary breakdowns and download official PDF payslips.</p>
        </div>
        {isAdmin && (
          <div className="d-flex gap-2">
            <select className="form-select form-select-sm" style={{ width: 135 }} value={month} onChange={(e) => setMonth(e.target.value)}>
              <option value="">All Months</option>
              {MONTHS.map((m) => <option key={m.value} value={m.value}>{m.label}</option>)}
            </select>
            <select className="form-select form-select-sm" style={{ width: 105 }} value={year} onChange={(e) => setYear(e.target.value)}>
              <option value="">All Years</option>
              {[2024, 2025, 2026, 2027].map((y) => <option key={y} value={y}>{y}</option>)}
            </select>
          </div>
        )}
      </div>

      <div className="ems-card">
        {loading ? <LoadingSpinner /> : payslips.length === 0 ? (
          <EmptyState icon={FileText} title="No payslips available" description="Payslips appear automatically once monthly payroll is processed." />
        ) : (
          <div className="table-responsive">
            <table className="ems-table">
              <thead>
                <tr>
                  <th>Payslip #</th>
                  {isAdmin && <th>Employee</th>}
                  <th>Pay Period</th>
                  <th className="text-end">Gross Salary</th>
                  <th className="text-end">Deductions</th>
                  <th className="text-end">Net Salary</th>
                  <th>Generated</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {payslips.map((ps) => (
                  <tr key={ps.id}>
                    <td className="font-monospace small fw-bold">{ps.payslipNumber}</td>
                    {isAdmin && (
                      <td>
                        <div className="fw-semibold">{ps.employeeName}</div>
                        <div className="small text-muted">{ps.employeeCode} · {ps.departmentName}</div>
                      </td>
                    )}
                    <td className="fw-semibold">{monthName(ps.payrollMonth)} {ps.payrollYear}</td>
                    <td className="text-end">{formatCurrency(ps.grossSalary)}</td>
                    <td className="text-end text-danger">- {formatCurrency(ps.totalDeductions)}</td>
                    <td className="text-end fw-bold text-success">{formatCurrency(ps.netSalary)}</td>
                    <td className="small text-muted">{formatDateTime(ps.generatedAt)}</td>
                    <td className="text-end text-nowrap">
                      <button className="btn btn-sm btn-outline-navy me-1" onClick={() => viewDetails(ps)}>
                        <Eye size={14} /> Preview
                      </button>
                      <button className="btn btn-sm btn-navy" onClick={() => downloadPdf(ps)}>
                        <Download size={14} /> PDF
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <Modal show={Boolean(preview)} title={`Payslip Preview — ${preview?.payslip?.payslipNumber || ''}`} size="lg" onClose={() => setPreview(null)}>
        {preview && (() => {
          const ps = preview.payslip;
          const r = preview.payrollRecord;
          return (
            <div>
              <div className="p-4 rounded-3 mb-3 text-white d-flex justify-content-between align-items-center flex-wrap gap-2" style={{ background: 'linear-gradient(125deg, #1e1b4b 0%, #5b21b6 65%, #2563eb 100%)' }}>
                <div>
                  <h5 className="fw-bold mb-1">WIPRO LIMITED</h5>
                  <div className="small text-white-50">Official Monthly Salary Statement · Sarjapur Road, Bengaluru</div>
                </div>
                <div className="text-md-end">
                  <div className="fw-bold">{monthName(r.payrollMonth)} {r.payrollYear}</div>
                  <div className="small font-monospace text-white-50">{ps.payslipNumber}</div>
                </div>
              </div>

              <div className="row g-2 small mb-3 bg-light p-3 rounded-3 border">
                <div className="col-6 col-md-3"><span className="text-muted d-block">Employee</span><strong>{r.employeeName}</strong></div>
                <div className="col-6 col-md-3"><span className="text-muted d-block">Code</span><strong>{r.employeeCode}</strong></div>
                <div className="col-6 col-md-3"><span className="text-muted d-block">Department</span><strong>{r.departmentName}</strong></div>
                <div className="col-6 col-md-3"><span className="text-muted d-block">Payable Days</span><strong>{r.payableDays} / {r.totalWorkingDays}</strong></div>
              </div>

              <div className="row g-3 mb-3">
                <div className="col-md-6">
                  <table className="table table-sm small border mb-0">
                    <thead className="table-light"><tr><th>Earnings</th><th className="text-end">Amount</th></tr></thead>
                    <tbody>
                      <tr><td>Basic Salary</td><td className="text-end">{formatCurrency(r.basicSalary)}</td></tr>
                      <tr><td>HRA</td><td className="text-end">{formatCurrency(r.hra)}</td></tr>
                      <tr><td>Transport Allowance</td><td className="text-end">{formatCurrency(r.transportAllowance)}</td></tr>
                      <tr><td>Medical Allowance</td><td className="text-end">{formatCurrency(r.medicalAllowance)}</td></tr>
                      <tr><td>Special Allowance</td><td className="text-end">{formatCurrency(r.specialAllowance)}</td></tr>
                      <tr><td>Bonuses &amp; Incentives</td><td className="text-end">{formatCurrency(r.bonuses)}</td></tr>
                      <tr className="fw-bold table-light"><td>Gross Salary</td><td className="text-end">{formatCurrency(r.grossSalary)}</td></tr>
                    </tbody>
                  </table>
                </div>
                <div className="col-md-6">
                  <table className="table table-sm small border mb-0">
                    <thead className="table-light"><tr><th>Deductions</th><th className="text-end">Amount</th></tr></thead>
                    <tbody>
                      <tr><td>Provident Fund</td><td className="text-end">{formatCurrency(r.providentFund)}</td></tr>
                      <tr><td>Professional Tax</td><td className="text-end">{formatCurrency(r.professionalTax)}</td></tr>
                      <tr><td>Income Tax</td><td className="text-end">{formatCurrency(r.incomeTax)}</td></tr>
                      <tr><td>Unpaid Leave Deduction ({r.unpaidLeaveDays}d)</td><td className="text-end">{formatCurrency(r.unpaidLeaveDeduction)}</td></tr>
                      <tr><td>Absent / Half-Day Deduction</td><td className="text-end">{formatCurrency(r.absentDeduction)}</td></tr>
                      <tr><td>Other Deductions</td><td className="text-end">{formatCurrency(r.otherDeductions)}</td></tr>
                      <tr className="fw-bold table-light"><td>Total Deductions</td><td className="text-end text-danger">{formatCurrency(r.totalDeductions)}</td></tr>
                    </tbody>
                  </table>
                </div>
              </div>

              <div className="d-flex justify-content-between align-items-center p-3 rounded-3 mb-3" style={{ background: '#ecfdf5', border: '1px solid #a7f3d0', color: '#065f46' }}>
                <span className="fw-bold">NET SALARY PAYABLE</span>
                <span className="fs-4 fw-bold">{formatCurrency(r.netSalary)}</span>
              </div>

              <div className="text-end">
                <button className="btn btn-navy" onClick={() => downloadPdf(ps)}>
                  <Download size={16} /> Download Official PDF
                </button>
              </div>
            </div>
          );
        })()}
      </Modal>
    </div>
  );
}
