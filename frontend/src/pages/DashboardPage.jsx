import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, BookOpen, Building2, Award, CheckCircle2, XCircle, ArrowRight, UserPlus } from 'lucide-react';
import { dashboardApi } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function DashboardPage() {
  const { user, canWrite } = useAuth();
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const roleHeadline =
    user?.role === 'ADMIN'
      ? 'KL University Admin Control Center'
      : user?.role === 'FACULTY'
      ? 'KL University Faculty Academic Portal'
      : 'KL University Student Learning Portal';

  useEffect(() => {
    dashboardApi.getStats()
      .then((res) => setStats(res.data))
      .catch((err) => setError(err.response?.data?.message || 'Unable to load dashboard analytics.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="card"><div className="card-body">Loading dashboard analytics...</div></div>;
  }

  if (error) {
    return <div className="alert alert-error">{error}</div>;
  }

  const totalStudents = stats?.totalStudents || 0;
  const passCount = stats?.passCount || 0;
  const failCount = stats?.failCount || 0;
  const passRate = totalStudents > 0 ? Math.round((passCount / totalStudents) * 100) : 0;
  const deptEntries = Object.entries(stats?.studentsByDepartment || {});

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 22, flexWrap: 'wrap', gap: 12 }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 4 }}>
            <h2 style={{ fontSize: '1.45rem', fontWeight: 800 }}>{roleHeadline}</h2>
            <span className="badge badge-indigo">{user?.role}</span>
          </div>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>
            Real-time metrics aggregated across KL University Student, Course, and Marks microservices.
          </p>
        </div>
        {canWrite && (
          <Link to="/students/register" className="btn btn-primary">
            <UserPlus size={16} /> Register Student
          </Link>
        )}
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <div>
            <div className="stat-label">Total Students</div>
            <div className="stat-value">{totalStudents}</div>
            <div className="stat-sub">Active campus enrollments</div>
          </div>
          <div className="stat-icon" style={{ background: '#eef2ff', color: '#4f46e5' }}>
            <Users size={24} />
          </div>
        </div>

        <div className="stat-card">
          <div>
            <div className="stat-label">Total Courses</div>
            <div className="stat-value">{stats?.totalCourses || 0}</div>
            <div className="stat-sub">
              {stats?.courseServiceAvailable ? 'Live from Course Service' : 'Fallback (Course Service offline)'}
            </div>
          </div>
          <div className="stat-icon" style={{ background: '#e0f2fe', color: '#0284c7' }}>
            <BookOpen size={24} />
          </div>
        </div>

        <div className="stat-card">
          <div>
            <div className="stat-label">Total Departments</div>
            <div className="stat-value">{stats?.totalDepartments || 0}</div>
            <div className="stat-sub">Academic faculties</div>
          </div>
          <div className="stat-icon" style={{ background: '#fef3c7', color: '#d97706' }}>
            <Building2 size={24} />
          </div>
        </div>

        <div className="stat-card">
          <div>
            <div className="stat-label">Average Marks</div>
            <div className="stat-value">{stats?.averageMarks ?? 0}%</div>
            <div className="stat-sub">Pass Rate: {passRate}%</div>
          </div>
          <div className="stat-icon" style={{ background: '#d1fae5', color: '#059669' }}>
            <Award size={24} />
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card" style={{ marginBottom: 0 }}>
          <div className="card-header">
            <h3 className="card-title">Student Statistics by Department</h3>
            <span className="badge badge-indigo">{deptEntries.length} Departments</span>
          </div>
          <div className="card-body" style={{ display: 'grid', gap: 16 }}>
            {deptEntries.length === 0 ? (
              <p style={{ color: 'var(--text-muted)' }}>No department data available yet.</p>
            ) : (
              deptEntries.map(([dept, count]) => {
                const pct = totalStudents > 0 ? Math.round((count / totalStudents) * 100) : 0;
                return (
                  <div key={dept}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.86rem', marginBottom: 6 }}>
                      <span style={{ fontWeight: 600 }}>{dept}</span>
                      <span style={{ color: 'var(--text-muted)' }}>{count} students ({pct}%)</span>
                    </div>
                    <div className="bar-track">
                      <div className="bar-fill" style={{ width: `${pct}%` }} />
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>

        <div className="card" style={{ marginBottom: 0 }}>
          <div className="card-header">
            <h3 className="card-title">Performance &amp; Microservice Health</h3>
            <span className="badge badge-emerald">{passRate}% Pass Rate</span>
          </div>
          <div className="card-body" style={{ display: 'grid', gap: 16 }}>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 14 }}>
              <div style={{ padding: 16, borderRadius: 12, background: '#ecfdf5', border: '1px solid #a7f3d0' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#065f46', fontWeight: 700, fontSize: '0.86rem' }}>
                  <CheckCircle2 size={18} /> Passing (&ge; 40%)
                </div>
                <div style={{ fontSize: '1.7rem', fontWeight: 800, color: '#047857', marginTop: 6 }}>{passCount}</div>
              </div>
              <div style={{ padding: 16, borderRadius: 12, background: '#fef2f2', border: '1px solid #fecaca' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#991b1b', fontWeight: 700, fontSize: '0.86rem' }}>
                  <XCircle size={18} /> Needs Review (&lt; 40%)
                </div>
                <div style={{ fontSize: '1.7rem', fontWeight: 800, color: '#dc2626', marginTop: 6 }}>{failCount}</div>
              </div>
            </div>

            <div style={{ padding: 16, borderRadius: 12, background: '#f8fafc', border: '1px solid var(--border-color)' }}>
              <div style={{ fontSize: '0.84rem', fontWeight: 700, marginBottom: 10 }}>Microservice Circuit Breaker Status</div>
              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                <span className="badge badge-emerald">Student Service: UP</span>
                <span className={`badge ${stats?.courseServiceAvailable ? 'badge-emerald' : 'badge-amber'}`}>
                  Course Service: {stats?.courseServiceAvailable ? 'UP' : 'CIRCUIT FALLBACK'}
                </span>
                <span className={`badge ${stats?.marksServiceAvailable ? 'badge-emerald' : 'badge-amber'}`}>
                  Marks Service: {stats?.marksServiceAvailable ? 'UP' : 'CIRCUIT FALLBACK'}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="card" style={{ marginTop: 24 }}>
        <div className="card-header">
          <h3 className="card-title">Recent Student Registrations</h3>
          <Link to="/students" className="btn btn-secondary btn-sm">
            View All Students <ArrowRight size={14} />
          </Link>
        </div>
        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Student ID</th>
                <th>Name</th>
                <th>Department</th>
                <th>Email</th>
                <th>Marks</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {(stats?.recentStudents || []).map((st) => (
                <tr key={st.id}>
                  <td><span className="badge badge-indigo">{st.studentCode}</span></td>
                  <td style={{ fontWeight: 600 }}>
                    <Link to={`/students/${st.id}`} style={{ color: 'var(--primary)' }}>{st.name}</Link>
                  </td>
                  <td>{st.department}</td>
                  <td>{st.email}</td>
                  <td style={{ fontWeight: 700 }}>{st.marks}%</td>
                  <td>
                    <span className={`badge ${st.marks >= 40 ? 'badge-emerald' : 'badge-rose'}`}>
                      {st.marks >= 40 ? 'PASS' : 'FAIL'}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
