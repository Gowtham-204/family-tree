import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { apiRequest } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadCurrentUser = useCallback(async () => {
    try {
      await apiRequest('/api/auth/csrf', { method: 'GET' }, false).catch(() => null);
      const me = await apiRequest('/api/auth/me', { method: 'GET' }, true);
      setUser(me);
    } catch {
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCurrentUser();
  }, [loadCurrentUser]);

  const login = useCallback(async (email, password) => {
    const loggedIn = await apiRequest('/api/auth/login', {
      method: 'POST',
      body: { email, password }
    }, false);
    setUser(loggedIn);
    return loggedIn;
  }, []);

  const register = useCallback(async (payload) => {
    const registered = await apiRequest('/api/auth/register', {
      method: 'POST',
      body: payload
    }, false);
    setUser(registered);
    return registered;
  }, []);

  const logout = useCallback(async () => {
    try {
      await apiRequest('/api/auth/logout', { method: 'POST' }, false);
    } finally {
      setUser(null);
    }
  }, []);

  const updateUserState = useCallback((updated) => {
    setUser(updated);
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, updateUserState, reloadUser: loadCurrentUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
