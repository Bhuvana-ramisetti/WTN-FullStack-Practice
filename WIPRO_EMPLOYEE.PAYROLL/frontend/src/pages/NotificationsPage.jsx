import { useState, useEffect } from 'react';
import { Bell, CheckCheck, Megaphone, Trash2, Check } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import api, { extractError } from '../api/client';
import { EmptyState, LoadingSpinner, Modal } from '../components/Common';
import { formatDateTime, statusBadgeClass } from '../utils/format';

export default function NotificationsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const isAdmin = user?.role === 'ADMIN';

  const [items, setItems] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [showBroadcast, setShowBroadcast] = useState(false);
  const [announcement, setAnnouncement] = useState({ title: '', message: '' });

  const load = async () => {
    setLoading(true);
    try {
      const { data } = await api.get('/notifications/my');
      setItems(data || []);
    } catch (err) {
      showToast(extractError(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const markRead = async (id) => {
    await api.put(`/notifications/${id}/read`);
    load();
  };

  const markAllRead = async () => {
    await api.put('/notifications/mark-all-read');
    showToast('All notifications marked as read.', 'success');
    load();
  };

  const remove = async (id) => {
    await api.delete(`/notifications/${id}`);
    load();
  };

  const sendBroadcast = async (e) => {
    e.preventDefault();
    try {
      await api.post('/notifications/broadcast', announcement);
      showToast('Announcement sent to all employees!', 'success');
      setShowBroadcast(false);
      setAnnouncement({ title: '', message: '' });
      load();
    } catch (err) {
      showToast(extractError(err), 'error');
    }
  };

  const filtered = filter === 'UNREAD' ? items.filter((n) => !n.read) : items;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Notifications</h1>
          <p className="page-subtitle">Stay updated on leave decisions, payroll runs, payslip availability, and announcements.</p>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-outline-navy" onClick={markAllRead}><CheckCheck size={16} /> Mark All Read</button>
          {isAdmin && (
            <button className="btn btn-navy" onClick={() => setShowBroadcast(true)}><Megaphone size={16} /> Broadcast</button>
          )}
        </div>
      </div>

      <div className="ems-card">
        <div className="ems-card-header">
          <div className="d-flex gap-2">
            <button className={`btn btn-sm ${filter === 'ALL' ? 'btn-navy' : 'btn-outline-navy'}`} onClick={() => setFilter('ALL')}>All ({items.length})</button>
            <button className={`btn btn-sm ${filter === 'UNREAD' ? 'btn-navy' : 'btn-outline-navy'}`} onClick={() => setFilter('UNREAD')}>Unread ({items.filter((i) => !i.read).length})</button>
          </div>
        </div>

        {loading ? <LoadingSpinner /> : filtered.length === 0 ? (
          <EmptyState icon={Bell} title="You're all caught up" description="No notifications to show here." />
        ) : (
          <div className="list-group list-group-flush">
            {filtered.map((n) => (
              <div
                key={n.id}
                className="list-group-item d-flex align-items-start gap-3 px-4 py-3"
                style={{ background: n.read ? '#fff' : '#f8fafc' }}
              >
                <div className="rounded-circle d-grid flex-shrink-0 mt-1" style={{ width: 38, height: 38, placeItems: 'center', background: n.read ? '#f1f5f9' : '#e8eef7', color: '#0f2544' }}>
                  <Bell size={17} />
                </div>
                <div className="flex-grow-1 min-w-0">
                  <div className="d-flex align-items-center gap-2 flex-wrap mb-1">
                    <span className="fw-bold small" style={{ color: 'var(--navy-900)' }}>{n.title}</span>
                    <span className={`status-badge ${statusBadgeClass(n.type === 'LEAVE_APPROVED' || n.type === 'PAYSLIP_READY' ? 'APPROVED' : n.type === 'LEAVE_REJECTED' ? 'REJECTED' : 'ON_LEAVE')}`} style={{ fontSize: 10 }}>
                      {n.type.replace(/_/g, ' ')}
                    </span>
                    {!n.read && <span className="badge bg-primary rounded-pill" style={{ fontSize: 9.5 }}>NEW</span>}
                  </div>
                  <div className="small text-secondary">{n.message}</div>
                  <div className="text-muted mt-1" style={{ fontSize: 11 }}>{formatDateTime(n.createdAt)}</div>
                </div>
                <div className="d-flex gap-1">
                  {!n.read && (
                    <button className="btn btn-sm btn-outline-navy" onClick={() => markRead(n.id)} title="Mark read">
                      <Check size={14} />
                    </button>
                  )}
                  <button className="btn btn-sm btn-light border text-danger" onClick={() => remove(n.id)} title="Delete">
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      <Modal show={showBroadcast} title="Send Company Announcement" size="sm" onClose={() => setShowBroadcast(false)}>
        <form onSubmit={sendBroadcast}>
          <div className="mb-3">
            <label className="form-label">Title *</label>
            <input className="form-control" value={announcement.title} onChange={(e) => setAnnouncement({ ...announcement, title: e.target.value })} required />
          </div>
          <div className="mb-3">
            <label className="form-label">Message *</label>
            <textarea className="form-control" rows={4} value={announcement.message} onChange={(e) => setAnnouncement({ ...announcement, message: e.target.value })} required />
          </div>
          <button type="submit" className="btn btn-navy w-100 justify-content-center">Send Broadcast</button>
        </form>
      </Modal>
    </div>
  );
}
