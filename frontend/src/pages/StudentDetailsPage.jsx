import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Mail, Phone, Building2, BookOpen, Award } from 'lucide-react';
import { studentApi } from '../api/apiClient';

export default function StudentDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [details, setDetails] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    studentApi.getFullDetails(id)
      .then((res) => setDetails(res.data))
      .catch((err) => setError(err.response?.data?.message || 'Student not found.'))
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) return <div className="card"><div className="card-body">Loading student profile...</div></div>;
  if (error) return <div className="alert alert-error">{error}</div>;

  const student = details?.student || {};
  const courses = details?.enrolledCourses || [];
  const marksSummary = details?.marksSummary || {};
  const markRecords = marksSummary?.records || [];

  return (
    <div>
      <div style={{ marginBottom: 18 }}>
        <button className="btn btn-secondary btn-sm" onClick={() => navigate('/students')}>
          <ArrowLeft size={15} /> Back to Student List
        </button>
      </div>

      <div className="card">
        <div className="card-body" style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 20 }}>
          <div>
            <span className="badge badge-indigo" style={{ marginBottom: 8 }}>{student.studentCode}</span>
            <h2 style={{ fontSize: '1.65rem', fontWeight: 800, marginBottom: 8 }}>{student.name}</h2>
            <div style={{ display: 'flex', gap: 18, flexWrap: 'wrap', color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
              <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}><Building2 size={16} /> {student.department}</span>
              <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}><Mail size={16} /> {student.email}</span>
              {student.phone && <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}><Phone size={16} /> {student.phone}</span>}
            </div>
          </div>

          <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
            <div style={{ textAlign: 'right' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', fontWeight: 600 }}>BASE SCORE</div>
              <div style={{ fontSize: '1.7rem', fontWeight: 800 }}>{student.marks}%</div>
            </div>
            <span className={`badge ${student.marks >= 40 ? 'badge-emerald' : 'badge-rose'}`} style={{ fontSize: '0.88rem', padding: '8px 14px' }}>
              {student.marks >= 40 ? 'PASS' : 'FAIL'}
            </span>
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card" style={{ marginBottom: 0 }}>
          <div className="card-header">
            <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <BookOpen size={18} color="var(--primary)" /> Enrolled Courses ({courses.length})
            </h3>
          </div>
          <div className="card-body">
            {courses.length === 0 ? (
              <p style={{ color: 'var(--text-muted)' }}>No courses assigned yet (or Course Service unavailable).</p>
            ) : (
              <div style={{ display: 'grid', gap: 12 }}>
                {courses.map((c) => (
                  <div key={c.id} style={{ padding: 14, borderRadius: 10, border: '1px solid var(--border-color)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <div>
                      <div style={{ fontWeight: 700 }}>{c.courseCode} - {c.courseName}</div>
                      <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                        {c.instructor} &bull; {c.credits} Credits
                      </div>
                    </div>
                    <span className="badge badge-emerald">{c.status}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        <div className="card" style={{ marginBottom: 0 }}>
          <div className="card-header">
            <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Award size={18} color="#059669" /> Marks Summary
            </h3>
            <span className={`badge ${marksSummary.overallStatus === 'PASS' ? 'badge-emerald' : marksSummary.overallStatus === 'FAIL' ? 'badge-rose' : 'badge-amber'}`}>
              {marksSummary.overallStatus || 'NO RECORDS'}
            </span>
          </div>
          <div className="card-body">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 12, marginBottom: 16 }}>
              <div style={{ padding: 12, borderRadius: 10, background: '#f8fafc', textAlign: 'center' }}>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Total Marks</div>
                <div style={{ fontSize: '1.2rem', fontWeight: 800 }}>{marksSummary.totalMarks ?? 0}</div>
              </div>
              <div style={{ padding: 12, borderRadius: 10, background: '#f8fafc', textAlign: 'center' }}>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Average</div>
                <div style={{ fontSize: '1.2rem', fontWeight: 800 }}>{marksSummary.averageMarks ?? 0}</div>
              </div>
              <div style={{ padding: 12, borderRadius: 10, background: '#f8fafc', textAlign: 'center' }}>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Grade</div>
                <div style={{ fontSize: '1.2rem', fontWeight: 800 }}>{marksSummary.overallGrade || '-'}</div>
              </div>
            </div>

            {markRecords.length === 0 ? (
              <p style={{ color: 'var(--text-muted)' }}>No exam marks recorded yet.</p>
            ) : (
              <div className="table-wrapper">
                <table>
                  <thead>
                    <tr>
                      <th>Course</th>
                      <th>Score</th>
                      <th>Grade</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {markRecords.map((m) => (
                      <tr key={m.id}>
                        <td style={{ fontWeight: 600 }}>{m.courseName}</td>
                        <td>{m.marksObtained} / {m.maxMarks}</td>
                        <td><span className="badge badge-indigo">{m.grade}</span></td>
                        <td>
                          <span className={`badge ${m.status === 'PASS' ? 'badge-emerald' : 'badge-rose'}`}>
                            {m.status}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
