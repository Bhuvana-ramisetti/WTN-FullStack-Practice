import { X } from 'lucide-react';

export const LoadingSpinner = ({ label = 'Loading data...' }) => (
  <div className="d-flex flex-column align-items-center justify-content-center py-5 text-muted">
    <div className="spinner-border mb-2" style={{ color: 'var(--navy-900)', width: '2rem', height: '2rem' }} role="status" />
    <span className="small fw-medium">{label}</span>
  </div>
);

export const EmptyState = ({ icon: Icon, title, description, action }) => (
  <div className="text-center py-5 px-3">
    {Icon && (
      <div className="mx-auto mb-3 rounded-circle d-grid" style={{ width: 56, height: 56, placeItems: 'center', background: 'var(--navy-50)', color: 'var(--navy-700)' }}>
        <Icon size={26} />
      </div>
    )}
    <h6 className="fw-bold mb-1" style={{ color: 'var(--navy-900)' }}>{title}</h6>
    <p className="text-muted small mb-3">{description}</p>
    {action}
  </div>
);

export const Modal = ({ show, title, onClose, size = '', children, footer }) => {
  if (!show) return null;
  return (
    <div className="modal-backdrop-custom" onClick={onClose}>
      <div className={`modal-dialog-custom ${size}`} onClick={(e) => e.stopPropagation()}>
        <div className="d-flex align-items-center justify-content-between px-4 py-3 border-bottom">
          <h5 className="mb-0 fw-bold" style={{ color: 'var(--navy-900)', fontSize: 17 }}>{title}</h5>
          <button type="button" className="btn btn-sm btn-light rounded-circle p-1" onClick={onClose}>
            <X size={18} />
          </button>
        </div>
        <div className="p-4">{children}</div>
        {footer && <div className="px-4 py-3 border-top bg-light d-flex justify-content-end gap-2 rounded-bottom">{footer}</div>}
      </div>
    </div>
  );
};

export const KpiCard = ({ label, value, subtitle, icon: Icon, iconBg = '#e8eef7', iconColor = '#0f2544' }) => (
  <div className="kpi-card">
    <div className="min-w-0">
      <div className="kpi-label">{label}</div>
      <div className="kpi-value">{value}</div>
      {subtitle && <div className="kpi-sub">{subtitle}</div>}
    </div>
    {Icon && (
      <div className="kpi-icon" style={{ background: iconBg, color: iconColor }}>
        <Icon size={22} />
      </div>
    )}
  </div>
);
