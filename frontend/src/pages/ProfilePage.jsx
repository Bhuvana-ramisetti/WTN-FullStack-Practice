import React from 'react';
import { Shield, Mail, Building2, UserCircle, KeyRound } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user, token } = useAuth();

  return (
    <div style={{ maxWidth: 760, margin: '0 auto' }}>
      <div className="card">
        <div className="card-header">
          <h2 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <UserCircle size={20} color="var(--primary)" /> Account Profile &amp; Security
          </h2>
          <span className="badge badge-indigo">{user?.role}</span>
        </div>
        <div className="card-body" style={{ display: 'grid', gap: 18 }}>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', gap: 16 }}>
            <div style={{ padding: 16, borderRadius: 12, background: '#f8fafc', border: '1px solid var(--border-color)' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginBottom: 4 }}>Full Name</div>
              <div style={{ fontWeight: 700, fontSize: '1rem' }}>{user?.fullName}</div>
            </div>
            <div style={{ padding: 16, borderRadius: 12, background: '#f8fafc', border: '1px solid var(--border-color)' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginBottom: 4 }}>Username</div>
              <div style={{ fontWeight: 700, fontSize: '1rem' }}>@{user?.username}</div>
            </div>
            <div style={{ padding: 16, borderRadius: 12, background: '#f8fafc', border: '1px solid var(--border-color)' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginBottom: 4, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Mail size={14} /> Email
              </div>
              <div style={{ fontWeight: 600 }}>{user?.email}</div>
            </div>
            <div style={{ padding: 16, borderRadius: 12, background: '#f8fafc', border: '1px solid var(--border-color)' }}>
              <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginBottom: 4, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Building2 size={14} /> Department
              </div>
              <div style={{ fontWeight: 600 }}>{user?.department || 'General'}</div>
            </div>
          </div>

          <div style={{ padding: 16, borderRadius: 12, background: '#eef2ff', border: '1px solid #c7d2fe' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, color: '#3730a3', marginBottom: 6 }}>
              <Shield size={17} /> Role Permissions
            </div>
            <div style={{ fontSize: '0.88rem', color: '#312e81' }}>
              {user?.role === 'ADMIN' && 'Full Administrative Access: Manage Students, Courses, Marks, Departments, and Delete Records.'}
              {user?.role === 'FACULTY' && 'Faculty Access: Register & Update Students, Manage Courses & Marks, View Departments.'}
              {user?.role === 'STUDENT' && 'Student Read Access: View Dashboard, Student Directory, Courses, Marks, and Departments.'}
            </div>
          </div>

          <div style={{ padding: 16, borderRadius: 12, background: '#f8fafc', border: '1px solid var(--border-color)' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, marginBottom: 6 }}>
              <KeyRound size={16} /> Active JWT Bearer Token
            </div>
            <div style={{ fontSize: '0.75rem', fontFamily: 'monospace', wordBreak: 'break-all', color: 'var(--text-secondary)' }}>
              {token ? `${token.slice(0, 88)}...` : 'No active token'}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
