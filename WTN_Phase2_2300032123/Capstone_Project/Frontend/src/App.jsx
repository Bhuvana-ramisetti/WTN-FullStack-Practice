import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import Layout from './components/Layout';
import { LoadingSpinner } from './components/Common';
import { getDashboardPath, normalizeRole } from './utils/auth';

import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import AdminDashboard from './pages/AdminDashboard';
import ManagerDashboard from './pages/ManagerDashboard';
import EmployeeDashboard from './pages/EmployeeDashboard';
import EmployeeListPage from './pages/EmployeeListPage';
import AddEmployeePage from './pages/AddEmployeePage';
import EmployeeProfilePage from './pages/EmployeeProfilePage';
import DepartmentPage from './pages/DepartmentPage';
import AttendancePage from './pages/AttendancePage';
import LeaveApplicationPage from './pages/LeaveApplicationPage';
import LeaveApprovalPage from './pages/LeaveApprovalPage';
import SalaryStructurePage from './pages/SalaryStructurePage';
import PayrollProcessingPage from './pages/PayrollProcessingPage';
import PayslipHistoryPage from './pages/PayslipHistoryPage';
import PerformanceReportsPage from './pages/PerformanceReportsPage';
import NotificationsPage from './pages/NotificationsPage';
import UserProfilePage from './pages/UserProfilePage';
import RoleManagementPage from './pages/RoleManagementPage';

function ProtectedRoute({ children, roles }) {
  const { isAuthenticated, user, loading } = useAuth();
  if (loading) {
    return (
      <div className="min-vh-100 d-grid" style={{ placeItems: 'center' }}>
        <LoadingSpinner label="Verifying session..." />
      </div>
    );
  }
  const actualRole = normalizeRole(user?.role);
  if (!isAuthenticated || !actualRole) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(actualRole)) {
    return <Navigate to={getDashboardPath(actualRole)} replace />;
  }
  return children;
}

function HomeRedirect() {
  const { isAuthenticated, user, loading } = useAuth();
  if (loading) return <LoadingSpinner />;
  const actualRole = normalizeRole(user?.role);
  if (!isAuthenticated || !actualRole) return <Navigate to="/login" replace />;
  return <Navigate to={getDashboardPath(actualRole)} replace />;
}

export default function App() {
  return (
    <ToastProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            <Route path="/" element={<ProtectedRoute><Layout /></ProtectedRoute>}>
              <Route index element={<HomeRedirect />} />
              <Route path="admin/dashboard" element={<ProtectedRoute roles={['ADMIN']}><AdminDashboard /></ProtectedRoute>} />
              <Route path="manager/dashboard" element={<ProtectedRoute roles={['MANAGER', 'ADMIN']}><ManagerDashboard /></ProtectedRoute>} />
              <Route path="employee/dashboard" element={<ProtectedRoute roles={['EMPLOYEE', 'ADMIN']}><EmployeeDashboard /></ProtectedRoute>} />

              <Route path="employees" element={<ProtectedRoute roles={['ADMIN', 'MANAGER']}><EmployeeListPage /></ProtectedRoute>} />
              <Route path="employees/add" element={<ProtectedRoute roles={['ADMIN']}><AddEmployeePage /></ProtectedRoute>} />
              <Route path="employees/:id" element={<EmployeeProfilePage />} />
              <Route path="departments" element={<ProtectedRoute roles={['ADMIN', 'MANAGER']}><DepartmentPage /></ProtectedRoute>} />
              <Route path="roles" element={<ProtectedRoute roles={['ADMIN']}><RoleManagementPage /></ProtectedRoute>} />

              <Route path="attendance" element={<AttendancePage />} />
              <Route path="leaves/apply" element={<LeaveApplicationPage />} />
              <Route path="leaves/approvals" element={<ProtectedRoute roles={['ADMIN', 'MANAGER']}><LeaveApprovalPage /></ProtectedRoute>} />

              <Route path="salary-structures" element={<ProtectedRoute roles={['ADMIN']}><SalaryStructurePage /></ProtectedRoute>} />
              <Route path="payroll/process" element={<ProtectedRoute roles={['ADMIN']}><PayrollProcessingPage /></ProtectedRoute>} />
              <Route path="payslips" element={<PayslipHistoryPage />} />
              <Route path="performance" element={<PerformanceReportsPage />} />

              <Route path="notifications" element={<NotificationsPage />} />
              <Route path="profile" element={<UserProfilePage />} />
            </Route>

            <Route path="*" element={<HomeRedirect />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
  );
}
