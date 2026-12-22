import React, { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  UserPlus,
  BookOpen,
  FileText,
  Award,
  Building2,
  UserCircle,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import KLUniversityLogo from './KLUniversityLogo';

const PAGE_TITLES = {
  '/dashboard': 'KL University Dashboard',
  '/admin/dashboard': 'Admin Control Dashboard',
  '/faculty/dashboard': 'Faculty Academic Dashboard',
  '/student/dashboard': 'Student Learning Dashboard',
  '/students': 'Student Directory',
  '/students/register': 'Register New Student',
  '/courses': 'Course Management',
  '/marks': 'Marks & Gradebook',
  '/departments': 'Department Management',
  '/profile': 'My Profile',
  '/subject-materials': 'Subject Materials',
};

export function getDashboardPathByRole(role) {
  switch (role) {
    case 'ADMIN':
      return '/admin/dashboard';
    case 'FACULTY':
      return '/faculty/dashboard';
    case 'STUDENT':
      return '/student/dashboard';
    default:
      return '/dashboard';
  }
}

export default function Layout() {
  const { user, logout, canWrite } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const dashboardPath = getDashboardPathByRole(user?.role);
  const pageTitle =
    PAGE_TITLES[location.pathname] ||
    (location.pathname.startsWith('/students/') ? 'Student Details' : 'KL University Portal');

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const initials = (user?.fullName || user?.username || 'U')
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  return (
    <div className="app-shell">
      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <KLUniversityLogo size={40} light />
          <div>
            <div className="brand-title">KL University</div>
            <div className="brand-subtitle" style={{ color: '#fbcfe8' }}>Student Portal</div>
          </div>
          <button
            className="mobile-menu-btn"
            style={{ marginLeft: 'auto', color: '#f3dce5', borderColor: 'rgba(255,255,255,0.2)' }}
            onClick={() => setSidebarOpen(false)}
          >
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav" onClick={() => setSidebarOpen(false)}>
          <div className="nav-section-label" style={{ color: '#f9a8d4' }}>Overview</div>
          <NavLink to={dashboardPath} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <LayoutDashboard size={18} /> Dashboard
          </NavLink>

          <div className="nav-section-label" style={{ color: '#f9a8d4' }}>Academics</div>
          <NavLink to="/students" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <Users size={18} /> Student List
          </NavLink>
          {canWrite && (
            <NavLink to="/students/register" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <UserPlus size={18} /> Student Registration
            </NavLink>
          )}
          <NavLink to="/courses" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <BookOpen size={18} /> Courses
          </NavLink>
          <NavLink to="/subject-materials" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
          <FileText size={18} /> Subject Materials
          </NavLink>
          <NavLink to="/marks" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <Award size={18} /> Marks &amp; Results
          </NavLink>
          <NavLink to="/departments" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <Building2 size={18} /> Departments
          </NavLink>

          <div className="nav-section-label" style={{ color: '#f9a8d4' }}>Account</div>
          <NavLink to="/profile" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <UserCircle size={18} /> Profile
          </NavLink>
        </nav>

        <div className="sidebar-footer">
          <button
            onClick={handleLogout}
            className="nav-link"
            style={{ width: '100%', background: 'rgba(255, 255, 255, 0.1)', color: '#fecdd3', border: 'none', cursor: 'pointer' }}
          >
            <LogOut size={18} /> Sign Out
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button className="mobile-menu-btn" onClick={() => setSidebarOpen(true)}>
              <Menu size={20} />
            </button>
            <h1 className="topbar-title">{pageTitle}</h1>
          </div>

          <div className="topbar-right">
            <span className="badge badge-indigo">{user?.role || 'USER'}</span>
            <div className="user-chip" onClick={() => navigate('/profile')}>
              <div className="user-avatar">{initials}</div>
              <div style={{ fontSize: '0.84rem', fontWeight: 600 }}>
                {user?.fullName || user?.username}
              </div>
            </div>
          </div>
        </header>

        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
