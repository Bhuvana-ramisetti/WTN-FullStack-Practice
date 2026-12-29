import { useState, useEffect } from 'react';
import { Save, Wallet, Edit3 } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { LoadingSpinner, Modal } from '../components/Common';
import { formatCurrency } from '../utils/format';

const EMPTY = {
  employeeId: '',
  basicSalary: 45000,
  hra: 18000,
  transportAllowance: 3000,
  medicalAllowance: 2500,
  specialAllowance: 5500,
  bonus: 4000,
  incentive: 0,
  providentFund: 5400,
  professionalTax: 200,
  incomeTax: 4500,
  otherDeduction: 0,
  overtimeRatePerHour: 0,
  unpaidLeaveDeductionRate: 1.0,
};

export default function SalaryStructurePage() {
  const { showToast } = useToast();
  const [structures, setStructures] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState(EMPTY);

  const load = async () => {
    setLoading(true);
    const [sR, eR] = await Promise.allSettled([api.get('/salaries'), api.get('/employees')]);
    if (sR.status === 'fulfilled') setStructures(sR.value.data || []);
    if (eR.status === 'fulfilled') setEmployees(eR.value.data || []);
    setLoading(false);
  };

  useEffect(() => { load(); }, []);

  const num = (v) => Number(v || 0);
  const previewAllowances = num(form.transportAllowance) + num(form.medicalAllowance) + num(form.specialAllowance);
  const previewBonuses = num(form.bonus) + num(form.incentive);
  const previewGross = num(form.basicSalary) + num(form.hra) + previewAllowances + previewBonuses;
  const previewDed = num(form.providentFund) + num(form.professionalTax) + num(form.incomeTax) + num(form.otherDeduction);
  const previewNet = previewGross - previewDed;

  const openEdit = (s) => {
    setForm({ ...EMPTY, ...s });
    setShowModal(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      const emp = employees.find((x) => String(x.id) === String(form.employeeId));
      await api.post('/salaries', {
        ...form,
        employeeId: Number(form.employeeId),
        employeeName: emp?.fullName || form.employeeName,
        employeeCode: emp?.employeeCode || form.employeeCode,
        departmentId: emp?.departmentId || form.departmentId,
        departmentName: emp?.departmentName || form.departmentName,
        designation: emp?.designation || form.designation,
      });
      showToast('Salary structure saved!', 'success');
      setShowModal(false);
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
          <h1 className="page-title">Salary Structure Management</h1>
          <p className="page-subtitle">Configure basic pay, HRA, allowances, bonuses, and statutory/unpaid leave deductions.</p>
        </div>
        <button className="btn btn-navy" onClick={() => { setForm(EMPTY); setShowModal(true); }}>
          <Wallet size={16} /> Configure Salary
        </button>
      </div>

      <div className="ems-card">
        <div className="table-responsive">
          <table className="ems-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Department</th>
                <th className="text-end">Basic</th>
                <th className="text-end">HRA</th>
                <th className="text-end">Allowances</th>
                <th className="text-end">Bonuses</th>
                <th className="text-end">Gross Salary</th>
                <th className="text-end">Fixed Deductions</th>
                <th className="text-end">Est. Net</th>
                <th className="text-end">Edit</th>
              </tr>
            </thead>
            <tbody>
              {structures.map((s) => (
                <tr key={s.id}>
                  <td>
                    <div className="fw-semibold">{s.employeeName}</div>
                    <div className="small text-muted">{s.employeeCode} · {s.designation}</div>
                  </td>
                  <td className="small">{s.departmentName}</td>
                  <td className="text-end">{formatCurrency(s.basicSalary)}</td>
                  <td className="text-end">{formatCurrency(s.hra)}</td>
                  <td className="text-end">{formatCurrency(s.totalAllowances)}</td>
                  <td className="text-end">{formatCurrency(s.totalBonuses)}</td>
                  <td className="text-end fw-bold" style={{ color: 'var(--navy-900)' }}>{formatCurrency(s.estimatedGross)}</td>
                  <td className="text-end text-danger">{formatCurrency(s.fixedDeductions)}</td>
                  <td className="text-end fw-bold text-success">{formatCurrency(s.estimatedNet)}</td>
                  <td className="text-end">
                    <button className="btn btn-sm btn-outline-navy" onClick={() => openEdit(s)}>
                      <Edit3 size={14} /> Edit
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <Modal show={showModal} title="Configure Employee Salary Structure" size="lg" onClose={() => setShowModal(false)}>
        <form onSubmit={handleSave}>
          <div className="mb-3">
            <label className="form-label">Employee *</label>
            <select className="form-select" value={form.employeeId} onChange={(e) => setForm({ ...form, employeeId: e.target.value })} required>
              <option value="">Select employee...</option>
              {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName} ({e.employeeCode} · {e.designation})</option>)}
            </select>
          </div>

          <div className="row g-3">
            <div className="col-md-6">
              <div className="p-3 rounded-3 border bg-light h-100">
                <h6 className="fw-bold text-success mb-3">Earnings (₹)</h6>
                {[
                  ['basicSalary', 'Basic Salary'],
                  ['hra', 'House Rent Allowance (HRA)'],
                  ['transportAllowance', 'Transport Allowance'],
                  ['medicalAllowance', 'Medical Allowance'],
                  ['specialAllowance', 'Special Allowance'],
                  ['bonus', 'Monthly Bonus'],
                  ['incentive', 'Performance Incentive'],
                ].map(([key, label]) => (
                  <div className="mb-2 row align-items-center" key={key}>
                    <label className="col-7 small fw-semibold mb-0">{label}</label>
                    <div className="col-5">
                      <input type="number" step="0.01" className="form-control form-control-sm text-end" value={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="col-md-6">
              <div className="p-3 rounded-3 border bg-light h-100">
                <h6 className="fw-bold text-danger mb-3">Deductions (₹)</h6>
                {[
                  ['providentFund', 'Provident Fund (PF)'],
                  ['professionalTax', 'Professional Tax'],
                  ['incomeTax', 'Income Tax (TDS)'],
                  ['otherDeduction', 'Other Deductions'],
                  ['unpaidLeaveDeductionRate', 'Unpaid Leave Rate Multiplier'],
                  ['overtimeRatePerHour', 'Overtime Rate (₹ / hour)'],
                ].map(([key, label]) => (
                  <div className="mb-2 row align-items-center" key={key}>
                    <label className="col-7 small fw-semibold mb-0">{label}</label>
                    <div className="col-5">
                      <input type="number" step="0.01" className="form-control form-control-sm text-end" value={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />
                    </div>
                  </div>
                ))}

                <div className="mt-4 p-3 rounded-3" style={{ background: 'linear-gradient(135deg, #1e1b4b 0%, #5b21b6 100%)', color: '#fff' }}>
                  <div className="d-flex justify-content-between small mb-1"><span>Gross Salary:</span><strong>{formatCurrency(previewGross)}</strong></div>
                  <div className="d-flex justify-content-between small mb-2"><span>Total Fixed Deductions:</span><strong>- {formatCurrency(previewDed)}</strong></div>
                  <div className="d-flex justify-content-between border-top pt-2 fw-bold"><span>Estimated Net Pay:</span><span style={{ color: '#6ee7b7' }}>{formatCurrency(previewNet)}</span></div>
                </div>
              </div>
            </div>
          </div>

          <div className="d-flex justify-content-end gap-2 mt-4">
            <button type="button" className="btn btn-outline-navy" onClick={() => setShowModal(false)}>Cancel</button>
            <button type="submit" className="btn btn-navy"><Save size={15} /> Save Salary Structure</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
