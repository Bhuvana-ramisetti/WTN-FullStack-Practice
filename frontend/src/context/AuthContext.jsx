import React, { createContext, useContext, useState, useEffect } from 'react';
import { authApi } from '../api/apiClient';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('sms_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [token, setToken] = useState(() => localStorage.getItem('sms_token'));
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (token && !user) {
      authApi.profile()
        .then((res) => {
          setUser(res.data);
          localStorage.setItem('sms_user', JSON.stringify(res.data));
        })
        .catch(() => logout());
    }
  }, [token]);

  const saveSession = (authData) => {
    const { token: jwt, ...profile } = authData;
    localStorage.setItem('sms_token', jwt);
    localStorage.setItem('sms_user', JSON.stringify(profile));
    setToken(jwt);
    setUser(profile);
  };

  const login = async (credentials) => {
    setLoading(true);
    try {
      const res = await authApi.login(credentials);
      saveSession(res.data);
      return res.data;
    } finally {
      setLoading(false);
    }
  };

  const register = async (payload) => {
    setLoading(true);
    try {
      const res = await authApi.register(payload);
      return res.data;
    } finally {
      setLoading(false);
    }
  };

  const logout = () => {
    localStorage.removeItem('sms_token');
    localStorage.removeItem('sms_user');
    setToken(null);
    setUser(null);
  };

  const canWrite = user?.role === 'ADMIN' || user?.role === 'FACULTY';
  const isAdmin = user?.role === 'ADMIN';

  return (
    <AuthContext.Provider value={{ user, token, loading, login, register, logout, canWrite, isAdmin, isAuthenticated: !!token }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
