import { useState, useEffect } from 'react';
import { NavLink, Outlet, useNavigate, useLocation } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  UserPlus,
  Building2,
  ShieldCheck,
  Clock,
  CalendarPlus,
  CheckSquare,
  Wallet,
  Calculator,
  FileText,
  BarChart3,
  Bell,
  UserCircle,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import api from '../api/client';
import { initials } from '../utils/format';
import { getDashboardPath, normalizeRole } from '../utils/auth';
import WiproLogo from './WiproLogo';

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  const role = normalizeRole(user?.role);

  useEffect(() => {
    setSidebarOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    let active = true;
    const fetchUnread = async () => {
      try {
        const { data } = await api.get('/notifications/unread-count');
        if (active) setUnreadCount(Number(data?.count || 0));
      } catch {
        // silent
      }
    };
    fetchUnread();
    const timer = setInterval(fetchUnread, 30000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [location.pathname]);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const dashboardPath = getDashboardPath(role);

  const navSections = [
    {
      label: 'Overview',
      items: [
        { to: dashboardPath, label: role === 'ADMIN' ? 'Admin Dashboard' : role === 'MANAGER' ? 'Manager Dashboard' : 'Employee Dashboard', icon: LayoutDashboard },
      ],
    },
    {
      label: 'Organization',
      items: [
        ...(role === 'ADMIN' || role === 'MANAGER' ? [{ to: '/employees', label: 'Employee List', icon: Users }] : []),
        ...(role === 'ADMIN' ? [{ to: '/employees/add', label: 'Add Employee', icon: UserPlus }] : []),
        ...(role === 'ADMIN' || role === 'MANAGER' ? [{ to: '/departments', label: 'Departments', icon: Building2 }] : []),
        ...(role === 'ADMIN' ? [{ to: '/roles', label: 'Roles & Managers', icon: ShieldCheck }] : []),
      ],
    },
    {
      label: 'Time & Leave',
      items: [
        { to: '/attendance', label: 'Attendance', icon: Clock },
        { to: '/leaves/apply', label: 'Leave Application', icon: CalendarPlus },
        ...(role === 'ADMIN' || role === 'MANAGER' ? [{ to: '/leaves/approvals', label: 'Leave Approval', icon: CheckSquare }] : []),
      ],
    },
    {
      label: 'Payroll & Growth',
      items: [
        ...(role === 'ADMIN' ? [{ to: '/salary-structures', label: 'Salary Structure', icon: Wallet }] : []),
        ...(role === 'ADMIN' ? [{ to: '/payroll/process', label: 'Payroll Processing', icon: Calculator }] : []),
        { to: '/payslips', label: 'Payslip History', icon: FileText },
        { to: '/performance', label: 'Performance Reports', icon: BarChart3 },
      ],
    },
    {
      label: 'Account',
      items: [
        { to: '/notifications', label: 'Notifications', icon: Bell, badge: unreadCount },
        { to: '/profile', label: 'User Profile', icon: UserCircle },
      ],
    },
  ].filter((sec) => sec.items.length > 0);

  return (
    <div className="app-shell">
      <div className={`sidebar-backdrop ${sidebarOpen ? 'open' : ''}`} onClick={() => setSidebarOpen(false)} />

      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <WiproLogo variant="light" subtitle="HR & Payroll Suite" size="md" />
          <button className="btn btn-sm text-white ms-auto d-lg-none p-1" onClick={() => setSidebarOpen(false)}>
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav">
          {navSections.map((section) => (
            <div key={section.label}>
              <div className="sidebar-section-label">{section.label}</div>
              {section.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/employees'}
                  className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
                >
                  <item.icon size={17} />
                  <span>{item.label}</span>
                  {item.badge > 0 && <span className="sidebar-badge">{item.badge}</span>}
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button className="sidebar-link text-danger-emphasis" style={{ color: '#fca5a5' }} onClick={handleLogout}>
            <LogOut size={17} />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="d-flex align-items-center gap-3">
            <button className="btn btn-light btn-sm d-lg-none" onClick={() => setSidebarOpen(true)}>
              <Menu size={20} />
            </button>
            <div className="d-none d-sm-flex align-items-center gap-3">
              <WiproLogo variant="dark" subtitle={null} size="sm" />
              <div className="ps-3 border-start">
                <div className="fw-semibold" style={{ fontSize: 13, color: 'var(--navy-900)' }}>
                  {new Date().toLocaleDateString('en-IN', { weekday: 'long', day: '2-digit', month: 'long', year: 'numeric' })}
                </div>
                <div className="text-muted" style={{ fontSize: 11 }}>Wipro Employee Management &amp; Payroll Portal</div>
              </div>
            </div>
          </div>

          <div className="d-flex align-items-center gap-3">
            <button
              className="btn btn-light position-relative rounded-circle p-2 border"
              onClick={() => navigate('/notifications')}
              title="Notifications"
            >
              <Bell size={17} color="#2e2678" />
              {unreadCount > 0 && (
                <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger" style={{ fontSize: 9.5 }}>
                  {unreadCount}
                </span>
              )}
            </button>

            <div className="d-flex align-items-center gap-2 ps-2 border-start" style={{ cursor: 'pointer' }} onClick={() => navigate('/profile')}>
              <div className="avatar-circle" style={{ background: 'linear-gradient(135deg, #2563eb 0%, #7c3aed 100%)' }}>
                {initials(user?.fullName)}
              </div>
              <div className="d-none d-md-block lh-sm">
                <div className="fw-bold" style={{ fontSize: 13, color: 'var(--navy-900)' }}>{user?.fullName}</div>
                <span className="status-badge status-navy mt-1" style={{ fontSize: 9.5, padding: '1px 7px' }}>{role}</span>
              </div>
            </div>
          </div>
        </header>

        <main className="content-wrapper">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
