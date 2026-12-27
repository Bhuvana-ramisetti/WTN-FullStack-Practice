import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import api from '../api/client';
import { decodeJwtPayload, normalizeRole } from '../utils/auth';

const AuthContext = createContext(null);

const sanitizeUser = (rawUser, token) => {
  if (!rawUser) return null;
  const jwtRole = normalizeRole(decodeJwtPayload(token)?.role);
  const backendRole = normalizeRole(rawUser.role) || jwtRole;
  return {
    ...rawUser,
    role: backendRole,
  };
};

export const AuthProvider = ({ children }) => {
  const [token, setToken] = useState(() => localStorage.getItem('ems_token'));
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('ems_user');
      const savedToken = localStorage.getItem('ems_token');
      return saved ? sanitizeUser(JSON.parse(saved), savedToken) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(true);

  const clearSession = useCallback(() => {
    localStorage.removeItem('ems_token');
    localStorage.removeItem('ems_user');
    setToken(null);
    setUser(null);
  }, []);

  const persistSession = useCallback((newToken, rawUser) => {
    const normalizedUser = sanitizeUser(rawUser, newToken);
    if (!normalizedUser?.role) {
      clearSession();
      throw new Error('Unable to determine your account role from the server. Please contact HR.');
    }
    localStorage.setItem('ems_token', newToken);
    localStorage.setItem('ems_user', JSON.stringify(normalizedUser));
    setToken(newToken);
    setUser(normalizedUser);
    return normalizedUser;
  }, [clearSession]);

  const refreshMe = useCallback(async () => {
    const currentToken = localStorage.getItem('ems_token');
    if (!currentToken) {
      setLoading(false);
      return;
    }
    try {
      const { data } = await api.get('/auth/me');
      const normalizedUser = sanitizeUser(data, currentToken);
      if (!normalizedUser?.role) {
        clearSession();
      } else {
        setToken(currentToken);
        setUser(normalizedUser);
        localStorage.setItem('ems_user', JSON.stringify(normalizedUser));
      }
    } catch {
      clearSession();
    } finally {
      setLoading(false);
    }
  }, [clearSession]);

  useEffect(() => {
    refreshMe();
  }, [refreshMe]);

  const login = async (email, password, selectedRole) => {
    const payload = { email, password };
    if (selectedRole) {
      payload.role = normalizeRole(selectedRole) || selectedRole;
    }
    const { data } = await api.post('/auth/login', payload);
    return persistSession(data.token, data.user);
  };

  const register = async (payload) => {
    const { data } = await api.post('/auth/register', payload);
    return persistSession(data.token, data.user);
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // Proceed clearing local state even if token already expired
    }
    clearSession();
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        login,
        register,
        logout,
        refreshMe,
        isAuthenticated: Boolean(token && user && normalizeRole(user.role)),
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);
