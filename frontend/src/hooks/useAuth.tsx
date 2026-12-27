import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, TOKEN_KEYS } from '../lib/api';
import { queryClient } from '../lib/queryClient';
import type { ApiResponse, AuthPayload, Role, User } from '../types/api';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  isAuthenticated: boolean;
  login: (email: string, password: string) => Promise<User>;
  registerStudent: (payload: Record<string, unknown>) => Promise<User>;
  registerRecruiter: (payload: Record<string, unknown>) => Promise<User>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function getHomePathForRole(role?: Role): string {
  switch (role) {
    case 'STUDENT':
      return '/student/dashboard';
    case 'RECRUITER':
      return '/recruiter/dashboard';
    case 'ADMIN':
      return '/admin/dashboard';
    default:
      return '/login';
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const persistAuth = (payload: AuthPayload) => {
    localStorage.setItem(TOKEN_KEYS.access, payload.accessToken);
    localStorage.setItem(TOKEN_KEYS.refresh, payload.refreshToken);
    setUser(payload.user);
    queryClient.clear();
  };

  const clearAuth = useCallback(() => {
    localStorage.removeItem(TOKEN_KEYS.access);
    localStorage.removeItem(TOKEN_KEYS.refresh);
    setUser(null);
    queryClient.clear();
  }, []);

  const refreshUser = useCallback(async () => {
    const token = localStorage.getItem(TOKEN_KEYS.access);
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const res = await api.get<ApiResponse<User>>('/auth/me');
      setUser(res.data.data);
    } catch {
      clearAuth();
    } finally {
      setLoading(false);
    }
  }, [clearAuth]);

  useEffect(() => {
    refreshUser();
    const onExpired = () => clearAuth();
    window.addEventListener('cc:auth-expired', onExpired);
    return () => window.removeEventListener('cc:auth-expired', onExpired);
  }, [refreshUser, clearAuth]);

  const login = async (email: string, password: string) => {
    const res = await api.post<ApiResponse<AuthPayload>>('/auth/login', { email, password });
    persistAuth(res.data.data);
    return res.data.data.user;
  };

  const registerStudent = async (payload: Record<string, unknown>) => {
    const res = await api.post<ApiResponse<AuthPayload>>('/auth/register/student', payload);
    persistAuth(res.data.data);
    return res.data.data.user;
  };

  const registerRecruiter = async (payload: Record<string, unknown>) => {
    const res = await api.post<ApiResponse<AuthPayload>>('/auth/register/recruiter', payload);
    persistAuth(res.data.data);
    return res.data.data.user;
  };

  const logout = async () => {
    const refreshToken = localStorage.getItem(TOKEN_KEYS.refresh);
    try {
      await api.post('/auth/logout', { refreshToken });
    } catch {
      // Clear local session regardless of network outcome
    } finally {
      clearAuth();
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: !!user,
        login,
        registerStudent,
        registerRecruiter,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
