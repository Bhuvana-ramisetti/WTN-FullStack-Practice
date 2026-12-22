import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import Layout, { getDashboardPathByRole } from './components/Layout';
import LoginPage from './pages/LoginPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import ResetPasswordPage from './pages/ResetPasswordPage';
import DashboardPage from './pages/DashboardPage';
import StudentListPage from './pages/StudentListPage';
import StudentRegisterPage from './pages/StudentRegisterPage';
import StudentDetailsPage from './pages/StudentDetailsPage';
import CoursesPage from './pages/CoursesPage';
import MarksPage from './pages/MarksPage';
import DepartmentsPage from './pages/DepartmentsPage';
import ProfilePage from './pages/ProfilePage';
import SubjectMaterialsPage from './pages/SubjectMaterialsPage';

function RoleDashboardRedirect() {
  const { user } = useAuth();
  return <Navigate to={getDashboardPathByRole(user?.role)} replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <Layout />
              </ProtectedRoute>
            }
          >
            <Route index element={<RoleDashboardRedirect />} />
            <Route path="dashboard" element={<RoleDashboardRedirect />} />
            <Route
              path="admin/dashboard"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="faculty/dashboard"
              element={
                <ProtectedRoute allowedRoles={['FACULTY']}>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="student/dashboard"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route path="students" element={<StudentListPage />} />
            <Route
              path="students/register"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'FACULTY']}>
                  <StudentRegisterPage />
                </ProtectedRoute>
              }
            />
            <Route path="students/:id" element={<StudentDetailsPage />} />
            <Route path="courses" element={<CoursesPage />} />
            <Route path="subject-materials" element={<SubjectMaterialsPage />} />
            <Route path="marks" element={<MarksPage />} />
            <Route path="departments" element={<DepartmentsPage />} />
            <Route path="profile" element={<ProfilePage />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>
          <Route path="*" element={<RoleDashboardRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
